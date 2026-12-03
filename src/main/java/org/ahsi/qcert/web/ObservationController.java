package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.quarantine.Observation;
import org.ahsi.qcert.quarantine.ObservationLog;
import org.ahsi.qcert.quarantine.ObservationLogRepository;
import org.ahsi.qcert.quarantine.ObservationRepository;
import org.ahsi.qcert.quarantine.QuarantineService;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 落地隔离观察台账与检查记录。 */
@RestController
@RequestMapping("/api/observations")
@RequiredArgsConstructor
public class ObservationController {

    private final ObservationRepository repository;
    private final ObservationLogRepository logRepository;
    private final QuarantineService service;

    @GetMapping
    public ApiResponse<List<Observation>> list() {
        return ApiResponse.ok(repository.findAllByOrderByStartDateDesc());
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        Observation obs = repository.findById(id).orElseThrow(() ->
                new org.ahsi.qcert.common.BizException(404, "隔离观察记录不存在"));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("observation", obs);
        data.put("logs", logRepository.findByObservationIdOrderByCheckDateDesc(id));
        return ApiResponse.ok(data);
    }

    @PostMapping("/{id}/logs")
    @RequireRoles({Role.RECEIVER, Role.VET, Role.ADMIN})
    public ApiResponse<ObservationLog> addLog(@PathVariable Long id,
                                              @Valid @RequestBody Requests.ObsLogRequest req) {
        return ApiResponse.ok(service.addObservationLog(id, req));
    }

    @PostMapping("/{id}/release")
    @RequireRoles({Role.RECEIVER, Role.VET, Role.ADMIN})
    public ApiResponse<Observation> release(@PathVariable Long id,
                                            @RequestBody(required = false) Requests.ReleaseRequest req) {
        return ApiResponse.ok(service.releaseObservation(id, req == null ? null : req.note()));
    }
}
