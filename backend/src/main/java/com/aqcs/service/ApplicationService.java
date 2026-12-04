package com.aqcs.service;

import com.aqcs.common.BizException;
import com.aqcs.dto.AppDtos;
import com.aqcs.entity.BizApplication;
import com.aqcs.entity.Farmer;
import com.aqcs.entity.OfficialVet;
import com.aqcs.entity.QuarantineRecord;
import com.aqcs.entity.TestReport;
import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.AppStatus;
import com.aqcs.enums.QualifiedResult;
import com.aqcs.mapper.BizApplicationMapper;
import com.aqcs.mapper.FarmerMapper;
import com.aqcs.mapper.OfficialVetMapper;
import com.aqcs.mapper.QuarantineRecordMapper;
import com.aqcs.mapper.TestReportMapper;
import com.aqcs.rule.RuleContext;
import com.aqcs.rule.RuleEngineService;
import com.aqcs.rule.RuleResult;
import com.aqcs.security.SecurityUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final BizApplicationMapper appMapper;
    private final FarmerMapper farmerMapper;
    private final OfficialVetMapper vetMapper;
    private final QuarantineRecordMapper quarantineMapper;
    private final TestReportMapper testReportMapper;
    private final RuleEngineService ruleEngine;

    /** 行政区划代码前两位为省级代码，用于判断跨省 */
    public static boolean isCrossProvince(String originCountyCode, String destProvince) {
        if (destProvince == null || destProvince.isBlank() || originCountyCode == null
                || originCountyCode.length() < 2) {
            return false;
        }
        return !originCountyCode.substring(0, 2).equals(destProvince.trim());
    }

    @Transactional
    public BizApplication create(AppDtos.AppCreateRequest req) {
        Farmer farmer = farmerMapper.selectById(req.farmerId());
        if (farmer == null) {
            throw new BizException("养殖户不存在: " + req.farmerId());
        }
        BizApplication app = new BizApplication();
        app.setAppNo(generateAppNo());
        app.setFarmerId(req.farmerId());
        app.setFarmAddress(req.farmAddress() != null ? req.farmAddress() : farmer.getAddress());
        app.setOriginCountyCode(req.originCountyCode());
        app.setOriginCountyName(req.originCountyName());
        app.setAnimalCategory(req.animalCategory());
        app.setQuantity(req.quantity());
        app.setUnit(req.unit() == null ? "头" : req.unit());
        app.setPurpose(req.purpose() == null ? AnimalPurpose.COMMON : req.purpose());
        app.setDestinationProvince(req.destinationProvince());
        app.setDestinationCity(req.destinationCity());
        app.setDestinationAddress(req.destinationAddress());
        app.setTransportMode(req.transportMode());
        app.setExpectedShipDate(req.expectedShipDate());
        app.setStatus(AppStatus.SUBMITTED);
        app.setApplicantUserId(SecurityUtil.currentUserId());
        appMapper.insert(app);
        return app;
    }

    public List<BizApplication> list(String status) {
        LambdaQueryWrapper<BizApplication> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(BizApplication::getStatus, AppStatus.valueOf(status));
        }
        wrapper.orderByDesc(BizApplication::getId);
        return appMapper.selectList(wrapper);
    }

    public BizApplication get(Long id) {
        BizApplication app = appMapper.selectById(id);
        if (app == null) {
            throw new BizException("申报单不存在: " + id);
        }
        return app;
    }

    @Transactional
    public BizApplication accept(Long id) {
        BizApplication app = get(id);
        if (app.getStatus() != AppStatus.SUBMITTED) {
            throw new BizException("当前状态(" + app.getStatus() + ")不允许受理");
        }
        app.setStatus(AppStatus.ACCEPTED);
        appMapper.updateById(app);
        return app;
    }

    @Transactional
    public BizApplication reject(Long id, AppDtos.RejectRequest req) {
        BizApplication app = get(id);
        if (app.getStatus() != AppStatus.SUBMITTED) {
            throw new BizException("当前状态不允许驳回");
        }
        app.setStatus(AppStatus.REJECTED);
        app.setRejectReason(req.reason());
        appMapper.updateById(app);
        return app;
    }

    /**
     * 现场检疫登记：合格 → 待出证；不合格 → 流程关闭。
     */
    @Transactional
    public QuarantineRecord registerQuarantine(Long appId, AppDtos.QuarantineRequest req) {
        BizApplication app = get(appId);
        if (app.getStatus() != AppStatus.ACCEPTED) {
            throw new BizException("仅已受理的申报单可以登记检疫，当前状态: " + app.getStatus());
        }
        OfficialVet vet = vetMapper.selectById(req.vetId());
        if (vet == null) {
            throw new BizException("官方兽医不存在: " + req.vetId());
        }
        QuarantineRecord record = new QuarantineRecord();
        record.setApplicationId(appId);
        record.setVetId(req.vetId());
        record.setQuarantineTime(LocalDateTime.now());
        record.setQuarantinePlace(req.quarantinePlace() != null ? req.quarantinePlace() : app.getFarmAddress());
        record.setClinicalResult(req.clinicalResult());
        record.setLabRequired(req.labRequired() ? 1 : 0);
        QualifiedResult conclusion = QualifiedResult.valueOf(req.conclusion());
        record.setConclusion(conclusion);
        record.setCheckItems(req.checkItems());
        record.setRemark(req.remark());
        quarantineMapper.insert(record);

        app.setStatus(conclusion == QualifiedResult.QUALIFIED
                ? AppStatus.QUARANTINED : AppStatus.CLOSED);
        appMapper.updateById(app);
        return record;
    }

    @Transactional
    public TestReport addTestReport(Long appId, AppDtos.TestReportRequest req) {
        BizApplication app = get(appId);
        TestReport report = new TestReport();
        report.setApplicationId(appId);
        report.setReportNo(req.reportNo());
        report.setAnimalPurpose(req.animalPurpose());
        report.setTestItems(req.testItems());
        report.setLabName(req.labName());
        report.setReportDate(req.reportDate());
        report.setResult(QualifiedResult.valueOf(req.result()));
        report.setFileNo(req.fileNo());
        testReportMapper.insert(report);
        return report;
    }

    public List<TestReport> listTestReports(Long appId) {
        return testReportMapper.selectList(new LambdaQueryWrapper<TestReport>()
                .eq(TestReport::getApplicationId, appId)
                .orderByDesc(TestReport::getId));
    }

    public List<QuarantineRecord> listQuarantineRecords(Long appId) {
        return quarantineMapper.selectList(new LambdaQueryWrapper<QuarantineRecord>()
                .eq(QuarantineRecord::getApplicationId, appId)
                .orderByDesc(QuarantineRecord::getId));
    }

    /** 规则预检：不落库，返回全部命中的规则及是否阻断 */
    public RuleResult precheck(Long appId, Integer distanceKm) {
        BizApplication app = get(appId);
        return ruleEngine.evaluate(buildContext(app, distanceKm));
    }

    /** 出证服务复用：构建完整规则上下文 */
    public RuleContext buildContext(BizApplication app, Integer distanceKm) {
        Farmer farmer = farmerMapper.selectById(app.getFarmerId());
        List<QuarantineRecord> qRecords = listQuarantineRecords(app.getId());
        QuarantineRecord latest = qRecords.isEmpty() ? null : qRecords.get(0);
        OfficialVet vet = latest == null ? null : vetMapper.selectById(latest.getVetId());
        List<TestReport> reports = listTestReports(app.getId());
        boolean cross = isCrossProvince(app.getOriginCountyCode(), app.getDestinationProvince());
        boolean bd = app.getPurpose() == AnimalPurpose.BREEDING
                || app.getPurpose() == AnimalPurpose.DAIRY;
        return RuleContext.builder()
                .application(app)
                .farmer(farmer)
                .vet(vet)
                .quarantineRecord(latest)
                .testReports(reports)
                .breedingOrDairy(bd)
                .crossProvince(cross)
                .distanceKm(distanceKm)
                .build();
    }

    private synchronized String generateAppNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = appMapper.selectCount(new LambdaQueryWrapper<>()) + 1;
        return "SB" + datePart + String.format("%04d", count);
    }
}
