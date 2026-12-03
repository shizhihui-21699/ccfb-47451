package org.ahsi.qcert.web;

import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.config.QcertProperties;
import org.ahsi.qcert.domain.AppStatus;
import org.ahsi.qcert.domain.CertStatus;
import org.ahsi.qcert.quarantine.ApplicationRepository;
import org.ahsi.qcert.quarantine.ArrivalReportRepository;
import org.ahsi.qcert.quarantine.Certificate;
import org.ahsi.qcert.quarantine.CertificateRepository;
import org.ahsi.qcert.quarantine.Observation;
import org.ahsi.qcert.quarantine.ObservationRepository;
import org.ahsi.qcert.zone.EpidemicZone;
import org.ahsi.qcert.zone.EpidemicZoneRepository;
import org.ahsi.qcert.rule.RuleCalculator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 工作台统计与待办预警。 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final ApplicationRepository applicationRepository;
    private final CertificateRepository certificateRepository;
    private final ArrivalReportRepository arrivalReportRepository;
    private final ObservationRepository observationRepository;
    private final EpidemicZoneRepository zoneRepository;
    private final RuleCalculator ruleCalculator;
    private final QcertProperties properties;

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> data = new LinkedHashMap<>();

        data.put("appSubmitted", applicationRepository.countByStatus(AppStatus.SUBMITTED.name()));
        data.put("appAccepted", applicationRepository.countByStatus(AppStatus.ACCEPTED.name()));
        data.put("appInspected", applicationRepository.countByStatus(AppStatus.INSPECTED.name()));
        data.put("appIssued", applicationRepository.countByStatus(AppStatus.ISSUED.name()));
        data.put("appRejected", applicationRepository.countByStatus(AppStatus.REJECTED.name()));
        data.put("certValid", certificateRepository.countByStatus(CertStatus.VALID.name())
                + certificateRepository.countByStatus(CertStatus.PARTIAL_SPLIT.name()));
        data.put("overdueArrivals", arrivalReportRepository.findByOverdueTrue().size());
        data.put("observing", observationRepository.findByStatusOrderByEndDateAsc("OBSERVING").size());

        List<EpidemicZone> activeZones = zoneRepository.findAll().stream()
                .filter(z -> ruleCalculator.isZoneActive(z, now))
                .toList();
        data.put("activeZones", activeZones.size());

        // 待办：待受理 / 检疫中（含校验未过）/ 待出证
        data.put("pendingAccept", applicationRepository.findByStatusOrderByCreatedAtDesc(AppStatus.SUBMITTED.name())
                .stream().limit(6).toList());
        data.put("pendingInspect", applicationRepository.findByStatusOrderByCreatedAtDesc(AppStatus.ACCEPTED.name())
                .stream().limit(6).toList());
        data.put("readyIssue", applicationRepository.findByStatusOrderByCreatedAtDesc(AppStatus.INSPECTED.name())
                .stream().limit(6).toList());

        // 预警：逾期落地报告
        data.put("overdueArrivalList", arrivalReportRepository.findByOverdueTrue().stream().limit(6).toList());

        // 预警：隔离观察临近到期（3 天内）或已超期未解除
        List<Observation> obsList = observationRepository.findByStatusOrderByEndDateAsc("OBSERVING");
        data.put("observationTodos", obsList.stream().limit(8).map(o -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("certNo", o.getCertNo());
            m.put("destName", o.getDestName());
            m.put("requiredDays", o.getRequiredDays());
            m.put("endDate", o.getEndDate());
            long remain = java.time.temporal.ChronoUnit.DAYS.between(now.toLocalDate(), o.getEndDate());
            m.put("remainDays", remain);
            return m;
        }).toList());

        // 预警：证明临期（N 天内到期且未作废/全拆分）
        LocalDateTime soon = now.plusDays(properties.getCertExpiringSoonDays());
        List<Certificate> expiring = certificateRepository.findAllByOrderByIssuedAtDesc().stream()
                .filter(c -> !CertStatus.VOID.name().equals(c.getStatus())
                        && !CertStatus.SPLIT.name().equals(c.getStatus()))
                .filter(c -> c.getValidUntil().isAfter(now) && c.getValidUntil().isBefore(soon))
                .limit(8)
                .toList();
        data.put("expiringCerts", expiring);

        // 生效中的管控区
        data.put("activeZoneList", activeZones.stream().limit(6).toList());
        return ApiResponse.ok(data);
    }
}
