package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.quarantine.ArrivalReport;
import org.ahsi.qcert.quarantine.ArrivalReportRepository;
import org.ahsi.qcert.quarantine.QuarantineService;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 目的地落地报告。 */
@RestController
@RequestMapping("/api/arrivals")
@RequiredArgsConstructor
public class ArrivalController {

    private final ArrivalReportRepository repository;
    private final QuarantineService service;

    @GetMapping
    public ApiResponse<List<ArrivalReport>> list() {
        return ApiResponse.ok(repository.findAllByOrderByReportAtDesc());
    }

    @PostMapping
    @RequireRoles({Role.RECEIVER, Role.VET, Role.ADMIN})
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody Requests.ArrivalRequest req) {
        return ApiResponse.ok(service.createArrival(req));
    }
}
