package com.aqcs.service;

import com.aqcs.common.BizException;
import com.aqcs.dto.CertDtos;
import com.aqcs.entity.AnimalCert;
import com.aqcs.entity.BizApplication;
import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.AppStatus;
import com.aqcs.enums.CertStatus;
import com.aqcs.enums.CertType;
import com.aqcs.mapper.AnimalCertMapper;
import com.aqcs.mapper.BizApplicationMapper;
import com.aqcs.rule.RuleContext;
import com.aqcs.rule.RuleEngineService;
import com.aqcs.rule.RuleResult;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CertService {

    private final AnimalCertMapper certMapper;
    private final BizApplicationMapper appMapper;
    private final ApplicationService applicationService;
    private final RuleEngineService ruleEngine;
    private final CertValidityService validityService;
    private final CertNoGenerator noGenerator;

    /**
     * 首次出证：规则引擎全量评估，存在阻断项则拒绝出证并返回命中规则。
     */
    @Transactional
    public AnimalCert issue(CertDtos.IssueRequest req) {
        BizApplication app = appMapper.selectById(req.applicationId());
        if (app == null) {
            throw new BizException("申报单不存在: " + req.applicationId());
        }
        if (app.getStatus() != AppStatus.QUARANTINED) {
            throw new BizException("仅检疫合格待出证的申报单可以出证，当前状态: " + app.getStatus());
        }
        RuleContext ctx = applicationService.buildContext(app, req.distanceKm());
        RuleResult result = ruleEngine.evaluate(ctx);
        if (result.isBlocked()) {
            throw new BizException(409, "规则校验不通过，禁止出证: "
                    + String.join("; ", result.getBlockingIssues().stream()
                    .map(i -> "[" + i.getRuleName() + "] " + i.getMessage()).toList()));
        }

        CertType type = ctx.isCrossProvince() ? CertType.ANIMAL_A : CertType.ANIMAL_B;
        LocalDateTime now = LocalDateTime.now();
        AnimalCert cert = new AnimalCert();
        cert.setCertNo(noGenerator.next(type, app.getOriginCountyCode()));
        cert.setCertType(type);
        cert.setApplicationId(app.getId());
        cert.setFarmerId(app.getFarmerId());
        cert.setOriginCountyCode(app.getOriginCountyCode());
        cert.setDestinationProvince(app.getDestinationProvince());
        cert.setDestinationCity(app.getDestinationCity());
        cert.setDestinationAddress(app.getDestinationAddress());
        cert.setAnimalCategory(app.getAnimalCategory());
        cert.setQuantity(app.getQuantity());
        cert.setUnit(app.getUnit());
        cert.setPurpose(app.getPurpose() == null ? AnimalPurpose.COMMON : app.getPurpose());
        cert.setTransportMode(app.getTransportMode());
        cert.setCarrier(req.carrier());
        cert.setVehicleNo(req.vehicleNo());
        cert.setIssueVetId(req.vetId());
        cert.setIssueTime(now);
        cert.setValidFrom(now);
        cert.setDistanceKm(req.distanceKm());
        cert.setValidUntil(validityService.calcValidUntil(now, req.distanceKm()));
        cert.setStatus(CertStatus.NORMAL);
        certMapper.insert(cert);

        app.setStatus(AppStatus.CERTIFIED);
        appMapper.updateById(app);
        return cert;
    }

    /**
     * 中途换车/分批拆分：
     * 1) 原证须为正常有效且在有效期内；
     * 2) 各小证数量之和必须等于原证数量（全量拆分，防止体外循环）；
     * 3) 小证继承原证核心要素，重新编号、按剩余运输距离核定有效期；
     * 4) 原证置为“已拆分”，凭小证继续调运和落地报告。
     */
    @Transactional
    public List<AnimalCert> split(CertDtos.SplitRequest req) {
        AnimalCert source = certMapper.selectById(req.sourceCertId());
        if (source == null) {
            throw new BizException("原证明不存在: " + req.sourceCertId());
        }
        if (source.getStatus() != CertStatus.NORMAL) {
            throw new BizException("仅正常状态的证明可以拆分，当前状态: " + source.getStatus());
        }
        if (source.getValidUntil().isBefore(LocalDateTime.now())) {
            throw new BizException("原证明已超过有效期，不能拆分");
        }
        int itemTotal = req.items().stream().mapToInt(CertDtos.SplitItem::quantity).sum();
        if (itemTotal != source.getQuantity()) {
            throw new BizException(String.format(
                    "拆分数量之和(%d)必须等于原证数量(%d)，不允许部分拆分", itemTotal, source.getQuantity()));
        }

        LocalDateTime now = LocalDateTime.now();
        List<AnimalCert> generated = new ArrayList<>();
        for (CertDtos.SplitItem item : req.items()) {
            AnimalCert sub = new AnimalCert();
            sub.setCertNo(noGenerator.next(source.getCertType(), source.getOriginCountyCode()));
            sub.setCertType(source.getCertType());
            sub.setApplicationId(source.getApplicationId());
            sub.setSourceCertId(source.getId());
            sub.setFarmerId(source.getFarmerId());
            sub.setOriginCountyCode(source.getOriginCountyCode());
            sub.setDestinationProvince(source.getDestinationProvince());
            sub.setDestinationCity(source.getDestinationCity());
            sub.setDestinationAddress(item.destinationAddress() != null
                    ? item.destinationAddress() : source.getDestinationAddress());
            sub.setAnimalCategory(source.getAnimalCategory());
            sub.setQuantity(item.quantity());
            sub.setUnit(source.getUnit());
            sub.setPurpose(source.getPurpose());
            sub.setTransportMode(source.getTransportMode());
            sub.setCarrier(item.carrier() != null ? item.carrier() : source.getCarrier());
            sub.setVehicleNo(item.vehicleNo());
            sub.setIssueVetId(source.getIssueVetId());
            sub.setIssueTime(now);
            sub.setValidFrom(now);
            sub.setDistanceKm(req.distanceKm());
            sub.setValidUntil(validityService.calcValidUntil(now, req.distanceKm()));
            sub.setStatus(CertStatus.NORMAL);
            certMapper.insert(sub);
            generated.add(sub);
        }

        source.setStatus(CertStatus.SPLIT);
        certMapper.updateById(source);
        return generated;
    }

    @Transactional
    public AnimalCert revoke(Long id, String reason) {
        AnimalCert cert = get(id);
        if (cert.getStatus() == CertStatus.REVOKED) {
            throw new BizException("证明已作废，无需重复操作");
        }
        cert.setStatus(CertStatus.REVOKED);
        cert.setRevokeReason(reason == null || reason.isBlank() ? "手动作废" : reason);
        certMapper.updateById(cert);
        return cert;
    }

    public AnimalCert get(Long id) {
        AnimalCert cert = certMapper.selectById(id);
        if (cert == null) {
            throw new BizException("检疫证明不存在: " + id);
        }
        return cert;
    }

    public List<AnimalCert> list(String status, String certNo) {
        LambdaQueryWrapper<AnimalCert> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(AnimalCert::getStatus, CertStatus.valueOf(status));
        }
        if (certNo != null && !certNo.isBlank()) {
            wrapper.like(AnimalCert::getCertNo, certNo);
        }
        wrapper.orderByDesc(AnimalCert::getId);
        return certMapper.selectList(wrapper);
    }

    public List<AnimalCert> listByApplication(Long appId) {
        return certMapper.selectList(new LambdaQueryWrapper<AnimalCert>()
                .eq(AnimalCert::getApplicationId, appId)
                .orderByAsc(AnimalCert::getId));
    }
}
