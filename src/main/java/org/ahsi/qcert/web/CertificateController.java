package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.quarantine.ArrivalReportRepository;
import org.ahsi.qcert.quarantine.CertLogRepository;
import org.ahsi.qcert.quarantine.Certificate;
import org.ahsi.qcert.quarantine.CertificateRepository;
import org.ahsi.qcert.quarantine.ObservationRepository;
import org.ahsi.qcert.quarantine.QuarantineService;
import org.ahsi.qcert.quarantine.SplitRecordRepository;
import org.ahsi.qcert.quarantine.VehicleChangeRepository;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 检疫证明：列表、详情聚合、换车、拆证、作废。 */
@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateRepository certificateRepository;
    private final VehicleChangeRepository vehicleChangeRepository;
    private final SplitRecordRepository splitRecordRepository;
    private final CertLogRepository certLogRepository;
    private final ArrivalReportRepository arrivalReportRepository;
    private final ObservationRepository observationRepository;
    private final QuarantineService service;

    @GetMapping
    public ApiResponse<List<Certificate>> list(@RequestParam(required = false) String status,
                                               @RequestParam(required = false) String keyword) {
        List<Certificate> all = certificateRepository.findAllByOrderByIssuedAtDesc();
        if (status != null && !status.isBlank()) {
            all = all.stream().filter(c -> status.equals(c.getStatus())).toList();
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            all = all.stream().filter(c -> contains(c.getCertNo(), kw)
                    || contains(c.getFarmerName(), kw) || contains(c.getVehiclePlate(), kw)
                    || contains(c.getDestRegionName(), kw) || contains(c.getApplyNo(), kw)).toList();
        }
        return ApiResponse.ok(all);
    }

    /** 证明详情聚合：证明本体 + 子证 + 换车记录 + 拆证记录 + 日志 + 落地/隔离。 */
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        Certificate cert = service.getCert(id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("cert", cert);
        data.put("children", certificateRepository.findByParentCertIdOrderBySplitSeqAsc(id));
        data.put("vehicleChanges", vehicleChangeRepository.findByCertIdOrderByChangeAtDesc(id));
        data.put("splitRecords", splitRecordRepository.findByParentCertIdOrderBySplitAtDesc(id));
        data.put("logs", certLogRepository.findByCertIdOrderByCreatedAtDesc(id));
        arrivalReportRepository.findByCertId(id).ifPresent(a -> {
            data.put("arrival", a);
            observationRepository.findAll().stream()
                    .filter(o -> id.equals(o.getCertId()))
                    .findFirst()
                    .ifPresent(o -> data.put("observation", o));
        });
        return ApiResponse.ok(data);
    }

    @PostMapping("/{id}/vehicle-change")
    @RequireRoles({Role.VET, Role.ADMIN, Role.RECEIVER})
    public ApiResponse<?> vehicleChange(@PathVariable Long id,
                                        @Valid @RequestBody Requests.VehicleChangeRequest req) {
        return ApiResponse.ok(service.changeVehicle(id, req));
    }

    @PostMapping("/{id}/split")
    @RequireRoles({Role.VET, Role.ADMIN})
    public ApiResponse<List<Certificate>> split(@PathVariable Long id,
                                                @Valid @RequestBody Requests.SplitRequest req) {
        return ApiResponse.ok(service.split(id, req));
    }

    @PostMapping("/{id}/void")
    @RequireRoles({Role.VET, Role.ADMIN})
    public ApiResponse<Certificate> voidCert(@PathVariable Long id,
                                             @Valid @RequestBody Requests.VoidCertRequest req) {
        return ApiResponse.ok(service.voidCert(id, req.reason()));
    }

    private static boolean contains(String value, String kw) {
        return value != null && value.contains(kw);
    }
}
