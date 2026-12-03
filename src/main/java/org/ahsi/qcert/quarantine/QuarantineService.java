package org.ahsi.qcert.quarantine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.CurrentUser;
import org.ahsi.qcert.common.BizException;
import org.ahsi.qcert.config.QcertProperties;
import org.ahsi.qcert.domain.AnimalType;
import org.ahsi.qcert.domain.AppStatus;
import org.ahsi.qcert.domain.CertStatus;
import org.ahsi.qcert.domain.UseType;
import org.ahsi.qcert.master.AccessRule;
import org.ahsi.qcert.master.AccessRuleRepository;
import org.ahsi.qcert.master.Farmer;
import org.ahsi.qcert.master.FarmerRepository;
import org.ahsi.qcert.master.Region;
import org.ahsi.qcert.master.RegionRepository;
import org.ahsi.qcert.master.ValidityRule;
import org.ahsi.qcert.master.ValidityRuleRepository;
import org.ahsi.qcert.report.TestReport;
import org.ahsi.qcert.report.TestReportRepository;
import org.ahsi.qcert.rule.CheckReport;
import org.ahsi.qcert.rule.GeoUtil;
import org.ahsi.qcert.rule.RuleCalculator;
import org.ahsi.qcert.rule.RuleContext;
import org.ahsi.qcert.zone.EpidemicZone;
import org.ahsi.qcert.zone.EpidemicZoneRepository;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 检疫出证核心业务编排：申报、受理、现场检疫规则校验、出证、
 * 换车登记、分批拆证、作废、落地报告与隔离观察。
 */
@Service
@RequiredArgsConstructor
public class QuarantineService {

    private final ApplicationRepository applicationRepository;
    private final CertificateRepository certificateRepository;
    private final FarmerRepository farmerRepository;
    private final RegionRepository regionRepository;
    private final EpidemicZoneRepository zoneRepository;
    private final AccessRuleRepository accessRuleRepository;
    private final ValidityRuleRepository validityRuleRepository;
    private final TestReportRepository testReportRepository;
    private final VehicleChangeRepository vehicleChangeRepository;
    private final SplitRecordRepository splitRecordRepository;
    private final CertLogRepository certLogRepository;
    private final ArrivalReportRepository arrivalReportRepository;
    private final ObservationRepository observationRepository;
    private final ObservationLogRepository observationLogRepository;
    private final NumberGenerator numberGenerator;
    private final RuleCalculator ruleCalculator;
    private final QcertProperties properties;
    private final ObjectMapper objectMapper;

    // ==================== 申报 ====================

    @Transactional
    public QuarantineApplication createApplication(Requests.ApplicationCreate req, String username) {
        LocalDateTime now = LocalDateTime.now();
        QuarantineApplication app = new QuarantineApplication();
        app.setApplyNo(numberGenerator.applyNo());
        app.setStatus(AppStatus.SUBMITTED.name());
        app.setCreatedBy(username);
        app.setCreatedAt(now);
        app.setUpdatedAt(now);
        fillApplication(app, req);
        return applicationRepository.save(app);
    }

    @Transactional
    public QuarantineApplication updateApplication(Long id, Requests.ApplicationCreate req) {
        QuarantineApplication app = getApp(id);
        if (!AppStatus.SUBMITTED.name().equals(app.getStatus())) {
            throw new BizException("申报已受理，不能修改；如需变更请联系官方兽医");
        }
        fillApplication(app, req);
        app.setUpdatedAt(LocalDateTime.now());
        return applicationRepository.save(app);
    }

    /** 解析区划/养殖户并把申报字段装配到实体（不负责单号、状态与持久化）。 */
    private void fillApplication(QuarantineApplication app, Requests.ApplicationCreate req) {
        Farmer farmer = farmerRepository.findById(req.farmerId())
                .orElseThrow(() -> new BizException("养殖户不存在，请先选择或新建养殖户"));
        Region origin = regionRepository.findById(req.originRegionCode())
                .orElseThrow(() -> new BizException("产地行政区划不存在: " + req.originRegionCode()));
        Region dest = regionRepository.findById(req.destRegionCode())
                .orElseThrow(() -> new BizException("目的地行政区划不存在: " + req.destRegionCode()));

        AnimalType animal = AnimalType.of(req.animalType());
        if (animal == null) {
            throw new BizException("畜种无效: " + req.animalType());
        }
        UseType useType = UseType.of(req.useType());

        String originProvCode = GeoUtil.provinceCode(origin.getCode());
        String destProvCode = GeoUtil.provinceCode(dest.getCode());
        String originProvName = regionRepository.findById(originProvCode).map(Region::getName).orElse(originProvCode);
        String destProvName = regionRepository.findById(destProvCode).map(Region::getName).orElse(destProvCode);

        Double distance = req.distanceKm();
        if (distance == null || distance <= 0) {
            distance = (origin.getLng() != null && origin.getLat() != null
                    && dest.getLng() != null && dest.getLat() != null)
                    ? Math.round(GeoUtil.haversineKm(origin.getLng(), origin.getLat(), dest.getLng(), dest.getLat()) * 10) / 10.0
                    : 0.0;
        }

        app.setFarmerId(farmer.getId());
        app.setFarmerName(farmer.getName());
        app.setFarmName(farmer.getFarmName());
        app.setAnimalType(animal.name());
        app.setAnimalCount(req.animalCount());
        app.setUnit(animal.getUnit());
        app.setUseType(useType.name());
        app.setOriginRegionCode(origin.getCode());
        app.setOriginRegionName(origin.getName());
        app.setOriginProvinceCode(originProvCode);
        app.setOriginProvinceName(originProvName);
        app.setOriginAddress(farmer.getAddress());
        app.setDestRegionCode(dest.getCode());
        app.setDestRegionName(dest.getName());
        app.setDestProvinceCode(destProvCode);
        app.setDestProvinceName(destProvName);
        app.setDestAddress(blankToNull(req.destAddress()));
        app.setDistanceKm(distance);
        app.setTransportMode(blankToNull(req.transportMode()));
        app.setVehiclePlate(blankToNull(req.vehiclePlate()));
        app.setDriverName(blankToNull(req.driverName()));
        app.setCarrierName(blankToNull(req.carrierName()));
        app.setDestConfirmNo(blankToNull(req.destConfirmNo()));
        app.setPlannedDepartAt(req.plannedDepartAt());
        app.setApplyRemark(blankToNull(req.applyRemark()));
    }

    @Transactional
    public void cancelApplication(Long id) {
        QuarantineApplication app = getApp(id);
        if (AppStatus.ISSUED.name().equals(app.getStatus())) {
            throw new BizException("已出证申报不能撤销，请按作废证明流程处理");
        }
        app.setStatus(AppStatus.CANCELLED.name());
        app.setUpdatedAt(LocalDateTime.now());
    }

    // ==================== 受理 / 检疫 ====================

    @Transactional
    public QuarantineApplication accept(Long id) {
        QuarantineApplication app = getApp(id);
        if (!AppStatus.SUBMITTED.name().equals(app.getStatus())) {
            throw new BizException("仅「已申报」状态可受理，当前状态: " + statusLabel(app.getStatus()));
        }
        app.setStatus(AppStatus.ACCEPTED.name());
        app.setAcceptUserId(CurrentUser.id());
        app.setAcceptUserName(CurrentUser.displayName());
        app.setAcceptedAt(LocalDateTime.now());
        app.setUpdatedAt(LocalDateTime.now());
        return app;
    }

    /** 官方兽医录入现场检疫结果并运行规则引擎；通过则进入待出证。 */
    @Transactional
    public QuarantineApplication inspect(Long id, Requests.InspectRequest req) {
        QuarantineApplication app = getApp(id);
        if (AppStatus.ISSUED.name().equals(app.getStatus()) || AppStatus.CANCELLED.name().equals(app.getStatus())) {
            throw new BizException("当前状态不能录入检疫结果: " + statusLabel(app.getStatus()));
        }
        if (AppStatus.SUBMITTED.name().equals(app.getStatus())) {
            // 兼容未显式受理直接检疫
            app.setStatus(AppStatus.ACCEPTED.name());
            app.setAcceptUserId(CurrentUser.id());
            app.setAcceptUserName(CurrentUser.displayName());
            app.setAcceptedAt(LocalDateTime.now());
        }
        app.setClinicalPass(req.clinicalPass());
        app.setClinicalNote(blankToNull(req.clinicalNote()));
        app.setTestReportIdsCsv(idsToCsv(req.testReportIds()));
        app.setInspectUserId(CurrentUser.id());
        app.setInspectUserName(CurrentUser.displayName());
        app.setInspectedAt(LocalDateTime.now());

        CheckReport report = runEngine(app, LocalDateTime.now(), req.testReportIds());
        app.setCheckReport(report);
        if (report.isPassed()) {
            app.setStatus(AppStatus.INSPECTED.name());
            app.setRejectReason(null);
        } else {
            // 仍停留在已受理，兽医可补录检测报告/修正结论后重新提交
            app.setStatus(AppStatus.ACCEPTED.name());
        }
        app.setUpdatedAt(LocalDateTime.now());
        return app;
    }

    @Transactional
    public QuarantineApplication reject(Long id, String reason) {
        QuarantineApplication app = getApp(id);
        if (AppStatus.ISSUED.name().equals(app.getStatus())) {
            throw new BizException("已出证不能直接不予出证，请作废证明");
        }
        app.setStatus(AppStatus.REJECTED.name());
        app.setRejectReason(reason);
        app.setUpdatedAt(LocalDateTime.now());
        return app;
    }

    /** 出证：再次实时运行规则（疫情/时限可能变化），通过后生成证明。 */
    @Transactional
    public Certificate issue(Long id) {
        QuarantineApplication app = getApp(id);
        if (AppStatus.ISSUED.name().equals(app.getStatus()) && app.getCertId() != null) {
            return certificateRepository.findById(app.getCertId())
                    .orElseThrow(() -> new BizException("原证明不存在"));
        }
        if (!AppStatus.INSPECTED.name().equals(app.getStatus())) {
            throw new BizException("请先完成现场检疫且规则校验通过，当前状态: " + statusLabel(app.getStatus()));
        }
        LocalDateTime now = LocalDateTime.now();
        CheckReport report = runEngine(app, now, parseIds(app.getTestReportIdsCsv()));
        app.setCheckReport(report);
        if (!report.isPassed()) {
            app.setStatus(AppStatus.ACCEPTED.name());
            app.setUpdatedAt(now);
            throw new BizException("规则校验未通过，不能出证：" + report.getSummary());
        }

        String certType = report.getCertType();
        String countyCode = GeoUtil.countyCode(app.getOriginRegionCode());
        Certificate cert = new Certificate();
        cert.setCertNo(numberGenerator.certNo(certType, countyCode));
        cert.setCertType(certType);
        cert.setApplicationId(app.getId());
        cert.setApplyNo(app.getApplyNo());
        cert.setFarmerId(app.getFarmerId());
        cert.setFarmerName(app.getFarmerName());
        cert.setFarmName(app.getFarmName());
        cert.setAnimalType(app.getAnimalType());
        cert.setAnimalCount(app.getAnimalCount());
        cert.setUnit(app.getUnit());
        cert.setUseType(app.getUseType());
        cert.setOriginRegionCode(app.getOriginRegionCode());
        cert.setOriginRegionName(app.getOriginRegionName());
        cert.setOriginProvinceName(app.getOriginProvinceName());
        cert.setOriginAddress(app.getOriginAddress());
        cert.setDestRegionCode(app.getDestRegionCode());
        cert.setDestRegionName(app.getDestRegionName());
        cert.setDestProvinceName(app.getDestProvinceName());
        cert.setDestAddress(app.getDestAddress());
        cert.setDistanceKm(app.getDistanceKm());
        cert.setValidityDays(report.getValidityDays());
        cert.setIssuedAt(now);
        cert.setValidFrom(now);
        cert.setValidUntil(now.plusDays(report.getValidityDays()));
        cert.setTransportMode(app.getTransportMode());
        cert.setVehiclePlate(app.getVehiclePlate());
        cert.setDriverName(app.getDriverName());
        cert.setCarrierName(app.getCarrierName());
        cert.setDestConfirmNo(app.getDestConfirmNo());
        cert.setStatus(CertStatus.VALID.name());
        cert.setSplitOutCount(0);
        cert.setIssuedVetId(CurrentUser.id());
        cert.setIssuedVetName(CurrentUser.displayName());
        cert.setQrPayload("QCERT|" + cert.getCertNo() + "|" + app.getApplyNo() + "|" + app.getAnimalCount());
        cert.setCreatedAt(now);
        certificateRepository.save(cert);

        app.setStatus(AppStatus.ISSUED.name());
        app.setCertId(cert.getId());
        app.setCertNo(cert.getCertNo());
        app.setUpdatedAt(now);

        writeLog(cert.getId(), cert.getCertNo(), "ISSUE",
                "出具《动物检疫合格证明（" + ("A".equals(certType) ? "动物A" : "动物B")
                        + "）》，数量 " + cert.getAnimalCount() + cert.getUnit()
                        + "，有效期 " + cert.getValidityDays() + " 天（至 " + cert.getValidUntil().toLocalDate() + "）",
                CurrentUser.displayName());
        return cert;
    }

    // ==================== 换车 / 拆证 / 作废 ====================

    @Transactional
    public VehicleChange changeVehicle(Long certId, Requests.VehicleChangeRequest req) {
        Certificate cert = getCert(certId);
        ensureCertActive(cert);
        LocalDateTime changeAt = req.changeAt() == null ? LocalDateTime.now() : req.changeAt();
        VehicleChange vc = new VehicleChange();
        vc.setCertId(cert.getId());
        vc.setCertNo(cert.getCertNo());
        vc.setOldPlate(cert.getVehiclePlate());
        vc.setNewPlate(req.newPlate().trim());
        vc.setDriverName(blankToNull(req.driverName()));
        vc.setChangeAt(changeAt);
        vc.setReason(req.reason());
        vc.setOperatorName(CurrentUser.displayName());
        vc.setCreatedAt(LocalDateTime.now());
        vehicleChangeRepository.save(vc);

        cert.setVehiclePlate(req.newPlate().trim());
        if (req.driverName() != null && !req.driverName().isBlank()) {
            cert.setDriverName(req.driverName().trim());
        }
        writeLog(cert.getId(), cert.getCertNo(), "VEHICLE_CHANGE",
                "中途换车：" + nz(vc.getOldPlate(), "未登记") + " → " + vc.getNewPlate()
                        + (vc.getDriverName() == null ? "" : "，驾驶员 " + vc.getDriverName())
                        + "；原因：" + req.reason(), CurrentUser.displayName());
        return vc;
    }

    /** 分批拆证：按拆分明细生成若干子证，数量合计不得超过可拆余量。 */
    @Transactional
    public List<Certificate> split(Long certId, Requests.SplitRequest req) {
        Certificate parent = getCert(certId);
        ensureCertActive(parent);
        int alreadySplit = parent.getSplitOutCount() == null ? 0 : parent.getSplitOutCount();
        int available = parent.getAnimalCount() - alreadySplit;

        int total = req.items().stream().mapToInt(Requests.SplitItemRequest::count).sum();
        if (total <= 0) {
            throw new BizException("拆证数量必须大于 0");
        }
        if (total > available) {
            throw new BizException("拆出数量合计 " + total + parent.getUnit()
                    + " 超过可拆数量 " + available + parent.getUnit()
                    + "（原证 " + parent.getAnimalCount() + parent.getUnit()
                    + "，已拆出 " + alreadySplit + parent.getUnit() + "）");
        }

        long existingChildren = certificateRepository.findByParentCertIdOrderBySplitSeqAsc(parent.getId()).size();
        Long rootId = parent.getRootCertId() != null ? parent.getRootCertId() : parent.getId();
        LocalDateTime now = LocalDateTime.now();
        List<Certificate> children = new ArrayList<>();
        List<Map<String, Object>> detail = new ArrayList<>();
        int seq = (int) existingChildren;

        for (Requests.SplitItemRequest item : req.items()) {
            seq++;
            Region dest = null;
            String destCode = item.destRegionCode();
            if (destCode != null && !destCode.isBlank()) {
                dest = regionRepository.findById(destCode).orElse(null);
            }
            String dRegionCode = dest != null ? dest.getCode() : parent.getDestRegionCode();
            String dRegionName = dest != null ? dest.getName() : nz(item.destRegionName(), parent.getDestRegionName());
            String dProvCode = GeoUtil.provinceCode(dRegionCode);
            String dProvName = item.destProvinceName() != null && !item.destProvinceName().isBlank()
                    ? item.destProvinceName()
                    : regionRepository.findById(dProvCode).map(Region::getName).orElse(parent.getDestProvinceName());

            double distance = item.distanceKm() != null && item.distanceKm() > 0 ? item.distanceKm()
                    : distanceBetween(parent.getOriginRegionCode(), dRegionCode, parent.getDistanceKm());
            List<ValidityRule> bands = validityRuleRepository.findAllByOrderByMinKmAsc();
            int days = ruleCalculator.validityDays(distance, bands);
            boolean cross = !GeoUtil.provinceCode(parent.getOriginRegionCode()).equals(dProvCode);
            String childType = cross ? "A" : "B";
            String childNo = numberGenerator.certNo(childType, GeoUtil.countyCode(parent.getOriginRegionCode()));

            Certificate child = new Certificate();
            child.setCertNo(childNo);
            child.setCertType(childType);
            child.setApplicationId(parent.getApplicationId());
            child.setApplyNo(parent.getApplyNo());
            child.setFarmerId(parent.getFarmerId());
            child.setFarmerName(parent.getFarmerName());
            child.setFarmName(parent.getFarmName());
            child.setAnimalType(parent.getAnimalType());
            child.setAnimalCount(item.count());
            child.setUnit(parent.getUnit());
            child.setUseType(parent.getUseType());
            child.setOriginRegionCode(parent.getOriginRegionCode());
            child.setOriginRegionName(parent.getOriginRegionName());
            child.setOriginProvinceName(parent.getOriginProvinceName());
            child.setOriginAddress(parent.getOriginAddress());
            child.setDestRegionCode(dRegionCode);
            child.setDestRegionName(dRegionName);
            child.setDestProvinceName(dProvName);
            child.setDestAddress(item.destAddress() != null ? item.destAddress() : parent.getDestAddress());
            child.setDistanceKm(Math.round(distance * 10) / 10.0);
            child.setValidityDays(days);
            child.setIssuedAt(now);
            child.setValidFrom(now);
            child.setValidUntil(now.plusDays(days));
            child.setTransportMode(nz(item.transportMode(), parent.getTransportMode()));
            child.setVehiclePlate(item.vehiclePlate());
            child.setDriverName(item.driverName());
            child.setCarrierName(nz(item.carrierName(), parent.getCarrierName()));
            child.setDestConfirmNo(parent.getDestConfirmNo());
            child.setStatus(CertStatus.VALID.name());
            child.setParentCertId(parent.getId());
            child.setRootCertId(rootId);
            child.setSplitSeq(seq);
            child.setSplitOutCount(0);
            child.setIssuedVetId(CurrentUser.id());
            child.setIssuedVetName(CurrentUser.displayName() + "（拆证）");
            child.setQrPayload("QCERT|" + childNo + "|SPLIT-FROM|" + parent.getCertNo());
            child.setCreatedAt(now);
            certificateRepository.save(child);
            children.add(child);

            writeLog(child.getId(), childNo, "SPLIT_CHILD",
                    "由原证 " + parent.getCertNo() + " 拆分生成，数量 " + item.count() + parent.getUnit()
                            + "，承运车辆 " + nz(item.vehiclePlate(), "待登记") + "，目的地 " + dProvName + dRegionName
                            + "，有效期 " + days + " 天", CurrentUser.displayName());

            Map<String, Object> d = new LinkedHashMap<>();
            d.put("certNo", childNo);
            d.put("count", item.count());
            d.put("unit", parent.getUnit());
            d.put("vehiclePlate", item.vehiclePlate());
            d.put("dest", dProvName + dRegionName);
            detail.add(d);
        }

        parent.setSplitOutCount(alreadySplit + total);
        parent.setStatus(parent.getSplitOutCount() >= parent.getAnimalCount()
                ? CertStatus.SPLIT.name() : CertStatus.PARTIAL_SPLIT.name());

        SplitRecord record = new SplitRecord();
        record.setParentCertId(parent.getId());
        record.setParentCertNo(parent.getCertNo());
        record.setOperatorName(CurrentUser.displayName());
        record.setSplitAt(now);
        record.setItemCount(req.items().size());
        record.setTotalCount(total);
        try {
            record.setDetailJson(objectMapper.writeValueAsString(detail));
        } catch (JsonProcessingException e) {
            record.setDetailJson("[]");
        }
        record.setCreatedAt(now);
        splitRecordRepository.save(record);

        writeLog(parent.getId(), parent.getCertNo(), "SPLIT",
                "分批拆证：拆出 " + req.items().size() + " 张分证共 " + total + parent.getUnit()
                        + "；原证累计拆出 " + parent.getSplitOutCount() + "/" + parent.getAnimalCount()
                        + "，剩余可承运 " + (parent.getAnimalCount() - parent.getSplitOutCount()) + parent.getUnit()
                        + (CertStatus.SPLIT.name().equals(parent.getStatus()) ? "；原证已全部分拆，停止凭原证承运" : ""),
                CurrentUser.displayName());
        return children;
    }

    @Transactional
    public Certificate voidCert(Long certId, String reason) {
        Certificate cert = getCert(certId);
        if (CertStatus.VOID.name().equals(cert.getStatus())) {
            throw new BizException("证明已作废");
        }
        List<Certificate> kids = certificateRepository.findByParentCertIdOrderBySplitSeqAsc(cert.getId());
        boolean activeKid = kids.stream().anyMatch(c -> !CertStatus.VOID.name().equals(c.getStatus()));
        if (activeKid) {
            throw new BizException("该证明已拆出有效分证，请先作废或处理分证后再作废原证");
        }
        cert.setStatus(CertStatus.VOID.name());
        cert.setVoidReason(reason);
        cert.setVoidedAt(LocalDateTime.now());
        writeLog(cert.getId(), cert.getCertNo(), "VOID", "作废证明，原因：" + reason, CurrentUser.displayName());

        // 若作废的是申报单主证且无拆分关系，申报单回到待出证，允许重新出证
        if (cert.getParentCertId() == null && cert.getApplicationId() != null) {
            applicationRepository.findById(cert.getApplicationId()).ifPresent(app -> {
                if (cert.getId().equals(app.getCertId())) {
                    app.setStatus(AppStatus.INSPECTED.name());
                    app.setUpdatedAt(LocalDateTime.now());
                }
            });
        }
        return cert;
    }

    // ==================== 落地报告 / 隔离观察 ====================

    @Transactional
    public Map<String, Object> createArrival(Requests.ArrivalRequest req) {
        Certificate cert = getCert(req.certId());
        if (arrivalReportRepository.findByCertId(cert.getId()).isPresent()) {
            throw new BizException("证明 " + cert.getCertNo() + " 已登记落地报告，不能重复登记");
        }
        LocalDateTime reportAt = LocalDateTime.now();
        LocalDateTime deadline = ruleCalculator.arrivalDeadline(req.arrivalAt(), properties.getArrivalReportHours());
        boolean overdue = reportAt.isAfter(deadline);
        double overdueHours = overdue ? Math.round(java.time.Duration.between(deadline, reportAt).toMinutes() / 60.0 * 10) / 10.0 : 0.0;

        ArrivalReport arrival = new ArrivalReport();
        arrival.setCertId(cert.getId());
        arrival.setCertNo(cert.getCertNo());
        arrival.setReporterName(req.reporterName());
        arrival.setReporterPhone(blankToNull(req.reporterPhone()));
        arrival.setReceiveOrg(blankToNull(req.receiveOrg()));
        arrival.setArrivalAt(req.arrivalAt());
        arrival.setReportAt(reportAt);
        arrival.setDeadlineAt(deadline);
        arrival.setOverdue(overdue);
        arrival.setOverdueHours(overdueHours);
        arrival.setDestRegionName(cert.getDestProvinceName() + cert.getDestRegionName());
        arrival.setRemark(blankToNull(req.remark()));
        arrival.setCreatedAt(reportAt);
        arrivalReportRepository.save(arrival);

        boolean cross = !GeoUtil.provinceCode(cert.getOriginRegionCode())
                .equals(GeoUtil.provinceCode(cert.getDestRegionCode()));
        UseType useType = UseType.of(cert.getUseType());
        int days = ruleCalculator.observationDays(useType, cross,
                properties.getObservationDaysBreedingDairy(), properties.getObservationDaysFeeding());

        Observation obs = new Observation();
        obs.setArrivalId(arrival.getId());
        obs.setCertId(cert.getId());
        obs.setCertNo(cert.getCertNo());
        obs.setAnimalType(cert.getAnimalType());
        obs.setAnimalCount(cert.getAnimalCount());
        obs.setUseType(cert.getUseType());
        obs.setOriginName(cert.getOriginProvinceName() + cert.getOriginRegionName());
        obs.setDestName(cert.getDestProvinceName() + cert.getDestRegionName());
        obs.setIsolationSite(blankToNull(req.receiveOrg()));
        obs.setStartDate(req.arrivalAt().toLocalDate());
        obs.setRequiredDays(days);
        obs.setEndDate(req.arrivalAt().toLocalDate().plusDays(days));
        obs.setCreatedAt(reportAt);
        if (days == 0) {
            obs.setStatus("RELEASED");
            obs.setReleasedAt(reportAt);
            obs.setReleaseNote("用途为屠宰，调入定点屠宰场凭证屠宰，按规定不设隔离观察期。");
        } else {
            obs.setStatus("OBSERVING");
        }
        observationRepository.save(obs);

        writeLog(cert.getId(), cert.getCertNo(), "ARRIVAL",
                "到达目的地并完成落地报告（到达 " + req.arrivalAt() + "，时限截止 " + deadline
                        + (overdue ? "，已逾期 " + overdueHours + " 小时" : "，按时报告")
                        + "）；" + (days > 0 ? "启动隔离观察 " + days + " 天" : "屠宰用途免隔离"),
                CurrentUser.displayName());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("arrival", arrival);
        result.put("observation", obs);
        return result;
    }

    @Transactional
    public ObservationLog addObservationLog(Long observationId, Requests.ObsLogRequest req) {
        Observation obs = observationRepository.findById(observationId)
                .orElseThrow(() -> new BizException("隔离观察台账不存在"));
        if ("RELEASED".equals(obs.getStatus())) {
            throw new BizException("该批次已解除隔离，不能再添加检查记录");
        }
        ObservationLog log = new ObservationLog();
        log.setObservationId(obs.getId());
        log.setCheckDate(req.checkDate());
        log.setHealthStatus(req.healthStatus());
        log.setTemperature(req.temperature());
        log.setInspectorName(CurrentUser.displayName());
        log.setNote(blankToNull(req.note()));
        log.setCreatedAt(LocalDateTime.now());
        return observationLogRepository.save(log);
    }

    @Transactional
    public Observation releaseObservation(Long observationId, String note) {
        Observation obs = observationRepository.findById(observationId)
                .orElseThrow(() -> new BizException("隔离观察台账不存在"));
        if ("RELEASED".equals(obs.getStatus())) {
            throw new BizException("该批次已解除隔离");
        }
        obs.setStatus("RELEASED");
        obs.setReleasedAt(LocalDateTime.now());
        obs.setReleaseNote(blankToNull(note));
        ObservationLog finalLog = new ObservationLog();
        finalLog.setObservationId(obs.getId());
        finalLog.setCheckDate(LocalDateTime.now().toLocalDate());
        finalLog.setHealthStatus("NORMAL");
        finalLog.setInspectorName(CurrentUser.displayName());
        finalLog.setNote("隔离期满，临床检查无异常，同意解除隔离。" + (note == null ? "" : note));
        finalLog.setCreatedAt(LocalDateTime.now());
        observationLogRepository.save(finalLog);
        return obs;
    }

    // ==================== 预校验（申报表单/准入页） ====================

    public CheckReport previewCheck(Requests.AccessCheckRequest req) {
        String originCode = req.originRegionCode() == null ? "371327001" : req.originRegionCode();
        String originProv = GeoUtil.provinceCode(originCode);
        String destProv = req.destProvinceCode();
        RuleContext ctx = RuleContext.builder()
                .now(LocalDateTime.now())
                .originRegionCode(originCode)
                .originProvinceCode(originProv)
                .originProvinceName(regionRepository.findById(originProv).map(Region::getName).orElse(originProv))
                .destRegionCode(req.destRegionCode())
                .destProvinceCode(destProv)
                .destProvinceName(req.destProvinceName())
                .animalType(req.animalType())
                .useType(req.useType())
                .distanceKm(0.0)
                .clinicalPass(true)
                .destConfirmNo(req.destConfirmNo())
                .zones(zoneRepository.findAll())
                .accessRules(accessRuleRepository.findByEnabledTrue())
                .linkedReports(List.of())
                .validityBands(validityRuleRepository.findAllByOrderByMinKmAsc())
                .testValidDays(properties.getTestValidDays())
                .observationDaysBreedingDairy(properties.getObservationDaysBreedingDairy())
                .observationDaysFeeding(properties.getObservationDaysFeeding())
                .build();
        return ruleCalculator.evaluate(ctx);
    }

    // ==================== 上下文装配 ====================

    private CheckReport runEngine(QuarantineApplication app, LocalDateTime now, List<Long> reportIds) {
        List<TestReport> reports;
        if (reportIds == null) {
            reports = parseIds(app.getTestReportIdsCsv()).stream()
                    .map(id -> testReportRepository.findById(id).orElse(null))
                    .filter(java.util.Objects::nonNull)
                    .toList();
        } else {
            reports = reportIds.stream()
                    .map(id -> testReportRepository.findById(id).orElseThrow(() -> new BizException("检测报告不存在: " + id)))
                    .toList();
        }
        Double distance = app.getDistanceKm();
        if (distance == null || distance <= 0) {
            distance = distanceBetween(app.getOriginRegionCode(), app.getDestRegionCode(), null);
            app.setDistanceKm(distance);
        }
        RuleContext ctx = RuleContext.builder()
                .now(now)
                .originRegionCode(app.getOriginRegionCode())
                .originProvinceCode(app.getOriginProvinceCode())
                .originProvinceName(app.getOriginProvinceName())
                .destRegionCode(app.getDestRegionCode())
                .destProvinceCode(app.getDestProvinceCode())
                .destProvinceName(app.getDestProvinceName())
                .animalType(app.getAnimalType())
                .useType(app.getUseType())
                .distanceKm(distance)
                .clinicalPass(app.getClinicalPass())
                .clinicalNote(app.getClinicalNote())
                .destConfirmNo(app.getDestConfirmNo())
                .zones(zoneRepository.findAll())
                .accessRules(accessRuleRepository.findByEnabledTrue())
                .linkedReports(reports)
                .validityBands(validityRuleRepository.findAllByOrderByMinKmAsc())
                .testValidDays(properties.getTestValidDays())
                .observationDaysBreedingDairy(properties.getObservationDaysBreedingDairy())
                .observationDaysFeeding(properties.getObservationDaysFeeding())
                .build();
        return ruleCalculator.evaluate(ctx);
    }

    private double distanceBetween(String originCode, String destCode, Double fallback) {
        Region o = regionRepository.findById(originCode).orElse(null);
        Region d = regionRepository.findById(destCode).orElse(null);
        if (o != null && d != null && o.getLng() != null && o.getLat() != null
                && d.getLng() != null && d.getLat() != null) {
            return Math.round(GeoUtil.haversineKm(o.getLng(), o.getLat(), d.getLng(), d.getLat()) * 10) / 10.0;
        }
        return fallback == null ? 0.0 : fallback;
    }

    // ==================== 查询辅助 ====================

    public QuarantineApplication getApp(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new BizException(404, "申报单不存在: " + id));
    }

    public Certificate getCert(Long id) {
        return certificateRepository.findById(id)
                .orElseThrow(() -> new BizException(404, "检疫证明不存在: " + id));
    }

    private void ensureCertActive(Certificate cert) {
        if (CertStatus.VOID.name().equals(cert.getStatus())) {
            throw new BizException("证明已作废，不能操作");
        }
        if (CertStatus.SPLIT.name().equals(cert.getStatus())) {
            throw new BizException("原证已全部分拆，请对具体分证操作");
        }
    }

    private void writeLog(Long certId, String certNo, String action, String detail, String operator) {
        CertLog log = new CertLog();
        log.setCertId(certId);
        log.setCertNo(certNo);
        log.setAction(action);
        log.setDetail(detail);
        log.setOperatorName(operator);
        log.setCreatedAt(LocalDateTime.now());
        certLogRepository.save(log);
    }

    private static String idsToCsv(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return null;
        }
        return ids.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse(null);
    }

    private static List<Long> parseIds(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (String s : csv.split(",")) {
            try {
                ids.add(Long.parseLong(s.trim()));
            } catch (NumberFormatException ignored) {
                // 跳过非法片段
            }
        }
        return ids;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String nz(String a, String b) {
        return a != null && !a.isBlank() ? a : b;
    }

    public static String statusLabel(String status) {
        try {
            return AppStatus.valueOf(status).getLabel();
        } catch (Exception e) {
            return status;
        }
    }
}
