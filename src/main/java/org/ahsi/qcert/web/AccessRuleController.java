package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.common.BizException;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.master.AccessRule;
import org.ahsi.qcert.master.AccessRuleRepository;
import org.ahsi.qcert.quarantine.QuarantineService;
import org.ahsi.qcert.rule.CheckReport;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/** 跨省目的地接收准入规则 + 准入预校验。 */
@RestController
@RequestMapping("/api/access-rules")
@RequiredArgsConstructor
public class AccessRuleController {

    private final AccessRuleRepository repository;
    private final QuarantineService service;

    @GetMapping
    public ApiResponse<List<AccessRule>> list() {
        return ApiResponse.ok(repository.findAllByOrderByUpdatedAtDesc());
    }

    @PostMapping
    @RequireRoles({Role.ADMIN})
    public ApiResponse<AccessRule> create(@Valid @RequestBody Requests.AccessRuleRequest req) {
        AccessRule rule = new AccessRule();
        apply(rule, req);
        rule.setUpdatedAt(LocalDateTime.now());
        return ApiResponse.ok(repository.save(rule));
    }

    @PutMapping("/{id}")
    @RequireRoles({Role.ADMIN})
    public ApiResponse<AccessRule> update(@PathVariable Long id,
                                           @Valid @RequestBody Requests.AccessRuleRequest req) {
        AccessRule rule = repository.findById(id).orElseThrow(() -> new BizException(404, "准入规则不存在"));
        apply(rule, req);
        rule.setUpdatedAt(LocalDateTime.now());
        return ApiResponse.ok(repository.save(rule));
    }

    @DeleteMapping("/{id}")
    @RequireRoles({Role.ADMIN})
    public ApiResponse<Void> delete(@PathVariable Long id) {
        repository.deleteById(id);
        return ApiResponse.ok();
    }

    /** 不落地单据的准入预校验（申报表单/规则页"试一试"）。 */
    @PostMapping("/check")
    public ApiResponse<CheckReport> check(@RequestBody Requests.AccessCheckRequest req) {
        return ApiResponse.ok(service.previewCheck(req));
    }

    private void apply(AccessRule rule, Requests.AccessRuleRequest req) {
        rule.setDestProvinceCode(req.destProvinceCode());
        rule.setDestProvinceName(req.destProvinceName());
        rule.setDestRegionCode(blank(req.destRegionCode()));
        rule.setDestRegionName(blank(req.destRegionName()));
        rule.setAnimalType(blank(req.animalType()));
        rule.setUseType(blank(req.useType()));
        rule.setDecision(req.decision());
        rule.setMessage(req.message());
        rule.setRequireConfirm(req.requireConfirm() == null ? true : req.requireConfirm());
        rule.setEnabled(req.enabled() == null ? true : req.enabled());
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
