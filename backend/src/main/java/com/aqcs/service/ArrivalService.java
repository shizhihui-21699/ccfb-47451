package com.aqcs.service;

import com.aqcs.common.BizException;
import com.aqcs.dto.ArrivalDtos;
import com.aqcs.entity.AnimalCert;
import com.aqcs.entity.ArrivalReport;
import com.aqcs.entity.IsolationRecord;
import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.ArrivalStatus;
import com.aqcs.enums.CertStatus;
import com.aqcs.mapper.AnimalCertMapper;
import com.aqcs.mapper.ArrivalReportMapper;
import com.aqcs.mapper.IsolationRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 落地报告与隔离观察：
 * - 货主须在规定时限内（参数 arrival.report.hours，默认24小时）报告；
 * - 跨省种用/乳用动物自动建立隔离观察计划（种用30天、其他7天，可配置）；
 * - 定时任务巡检：超时未报告标记逾期；隔离到期提示结束。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArrivalService {

    private final ArrivalReportMapper arrivalMapper;
    private final IsolationRecordMapper isolationMapper;
    private final AnimalCertMapper certMapper;
    private final SysConfigService configService;

    @Transactional
    public ArrivalReport report(ArrivalDtos.ArrivalReportRequest req) {
        AnimalCert cert = certMapper.selectById(req.certId());
        if (cert == null) {
            throw new BizException("检疫证明不存在: " + req.certId());
        }
        if (cert.getStatus() == CertStatus.REVOKED) {
            throw new BizException("证明已作废，不能办理落地报告");
        }
        Long exists = arrivalMapper.selectCount(new LambdaQueryWrapper<ArrivalReport>()
                .eq(ArrivalReport::getCertId, req.certId()));
        if (exists != null && exists > 0) {
            throw new BizException("该证明已办理过落地报告");
        }

        int reportHours = configService.getInt("arrival.report.hours");
        LocalDateTime deadline = cert.getValidFrom().plus(reportHours, ChronoUnit.HOURS);
        LocalDateTime now = LocalDateTime.now();

        ArrivalReport report = new ArrivalReport();
        report.setCertId(cert.getId());
        report.setReportTime(now);
        report.setArrivalAddress(req.arrivalAddress() != null
                ? req.arrivalAddress() : cert.getDestinationAddress());
        report.setReporter(req.reporter());
        report.setContact(req.contact());
        report.setDeadline(deadline);
        report.setOverdue(now.isAfter(deadline) ? 1 : 0);
        report.setStatus(now.isAfter(deadline) ? ArrivalStatus.OVERDUE : ArrivalStatus.REPORTED);
        report.setRemark(req.remark());
        arrivalMapper.insert(report);

        createIsolationPlanIfNeeded(cert, report, now.toLocalDate());
        return report;
    }

    private void createIsolationPlanIfNeeded(AnimalCert cert, ArrivalReport report, LocalDate begin) {
        // 跨省调运动物落地后一律隔离观察：种用按种用天数，其余按普通天数（天数均可配置）
        boolean cross = ApplicationService.isCrossProvince(
                cert.getOriginCountyCode(), cert.getDestinationProvince());
        if (!cross) {
            return;
        }
        int days = cert.getPurpose() == AnimalPurpose.BREEDING
                ? configService.getInt("isolation.breeding.days")
                : configService.getInt("isolation.common.days");
        IsolationRecord record = new IsolationRecord();
        record.setArrivalId(report.getId());
        record.setCertId(cert.getId());
        record.setBeginDate(begin);
        record.setPlannedEndDate(begin.plusDays(days));
        record.setStatus(ArrivalStatus.ISOLATING);
        isolationMapper.insert(record);
    }

    @Transactional
    public IsolationRecord finishIsolation(ArrivalDtos.IsolationFinishRequest req) {
        IsolationRecord record = isolationMapper.selectById(req.isolationId());
        if (record == null) {
            throw new BizException("隔离记录不存在: " + req.isolationId());
        }
        if (record.getStatus() == ArrivalStatus.COMPLETED) {
            throw new BizException("隔离已结束");
        }
        record.setActualEndDate(LocalDate.now());
        record.setResult(req.result());
        record.setStatus(ArrivalStatus.COMPLETED);
        record.setRemark(req.remark());
        isolationMapper.updateById(record);

        ArrivalReport report = arrivalMapper.selectById(record.getArrivalId());
        if (report != null && report.getStatus() != ArrivalStatus.OVERDUE) {
            report.setStatus(ArrivalStatus.COMPLETED);
            arrivalMapper.updateById(report);
        }
        return record;
    }

    public List<ArrivalReport> listArrivals(String status) {
        LambdaQueryWrapper<ArrivalReport> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(ArrivalReport::getStatus, ArrivalStatus.valueOf(status));
        }
        wrapper.orderByDesc(ArrivalReport::getId);
        return arrivalMapper.selectList(wrapper);
    }

    public List<IsolationRecord> listIsolations(String status) {
        LambdaQueryWrapper<IsolationRecord> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(IsolationRecord::getStatus, ArrivalStatus.valueOf(status));
        }
        wrapper.orderByDesc(IsolationRecord::getId);
        return isolationMapper.selectList(wrapper);
    }

    /**
     * 每小时巡检：统计超过报告时限仍未办理落地报告的证明数量并留痕，
     * 明细通过 /api/arrivals/overdue 待办接口查询。
     */
    @Scheduled(fixedDelay = 3600_000)
    public void scanOverdue() {
        List<AnimalCert> overdue = overdueCertList();
        if (!overdue.isEmpty()) {
            log.warn("落地报告巡检：{} 份证明已超过报告时限仍未报告，证明号: {}",
                    overdue.size(),
                    overdue.stream().map(AnimalCert::getCertNo).toList());
        }
    }

    /** 待办：超过报告时限仍未报告的证明 */
    public List<AnimalCert> overdueCertList() {
        int reportHours = configService.getInt("arrival.report.hours");
        LocalDateTime cutoff = LocalDateTime.now().minus(reportHours, ChronoUnit.HOURS);
        List<AnimalCert> certs = certMapper.selectList(new LambdaQueryWrapper<AnimalCert>()
                .eq(AnimalCert::getStatus, CertStatus.NORMAL)
                .le(AnimalCert::getValidFrom, cutoff)
                .orderByAsc(AnimalCert::getValidFrom));
        return certs.stream().filter(c -> {
            Long count = arrivalMapper.selectCount(new LambdaQueryWrapper<ArrivalReport>()
                    .eq(ArrivalReport::getCertId, c.getId()));
            return count == null || count == 0;
        }).toList();
    }
}
