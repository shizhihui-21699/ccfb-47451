package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.CurrentUser;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.quarantine.ApplicationRepository;
import org.ahsi.qcert.quarantine.QuarantineApplication;
import org.ahsi.qcert.quarantine.QuarantineService;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/** 检疫申报单与检疫流程接口。 */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final QuarantineService service;
    private final ApplicationRepository repository;

    @GetMapping
    public ApiResponse<List<QuarantineApplication>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        List<QuarantineApplication> all = repository.findAllByOrderByCreatedAtDesc();
        if (status != null && !status.isBlank()) {
            all = all.stream().filter(a -> status.equals(a.getStatus())).toList();
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            all = all.stream().filter(a -> contains(a.getApplyNo(), kw)
                    || contains(a.getFarmerName(), kw) || contains(a.getFarmName(), kw)
                    || contains(a.getCertNo(), kw) || contains(a.getOriginRegionName(), kw)
                    || contains(a.getDestRegionName(), kw)).collect(Collectors.toList());
        }
        return ApiResponse.ok(all);
    }

    @GetMapping("/{id}")
    public ApiResponse<QuarantineApplication> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.getApp(id));
    }

    @PostMapping
    @RequireRoles({Role.FARMER, Role.VET, Role.ADMIN})
    public ApiResponse<QuarantineApplication> create(@Valid @RequestBody Requests.ApplicationCreate req) {
        return ApiResponse.ok(service.createApplication(req, CurrentUser.username()));
    }

    @PutMapping("/{id}")
    @RequireRoles({Role.FARMER, Role.ADMIN})
    public ApiResponse<QuarantineApplication> update(@PathVariable Long id,
                                                     @Valid @RequestBody Requests.ApplicationCreate req) {
        return ApiResponse.ok(service.updateApplication(id, req));
    }

    @PostMapping("/{id}/cancel")
    @RequireRoles({Role.FARMER, Role.ADMIN})
    public ApiResponse<Void> cancel(@PathVariable Long id) {
        service.cancelApplication(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/accept")
    @RequireRoles({Role.VET, Role.ADMIN})
    public ApiResponse<QuarantineApplication> accept(@PathVariable Long id) {
        return ApiResponse.ok(service.accept(id));
    }

    @PostMapping("/{id}/inspect")
    @RequireRoles({Role.VET, Role.ADMIN})
    public ApiResponse<QuarantineApplication> inspect(@PathVariable Long id,
                                                      @Valid @RequestBody Requests.InspectRequest req) {
        return ApiResponse.ok(service.inspect(id, req));
    }

    @PostMapping("/{id}/reject")
    @RequireRoles({Role.VET, Role.ADMIN})
    public ApiResponse<QuarantineApplication> reject(@PathVariable Long id,
                                                     @Valid @RequestBody Requests.RejectRequest req) {
        return ApiResponse.ok(service.reject(id, req.reason()));
    }

    @PostMapping("/{id}/issue")
    @RequireRoles({Role.VET, Role.ADMIN})
    public ApiResponse<org.ahsi.qcert.quarantine.Certificate> issue(@PathVariable Long id) {
        return ApiResponse.ok(service.issue(id));
    }

    private static boolean contains(String value, String kw) {
        return value != null && value.contains(kw);
    }
}
