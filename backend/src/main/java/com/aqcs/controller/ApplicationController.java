package com.aqcs.controller;

import com.aqcs.common.R;
import com.aqcs.dto.AppDtos;
import com.aqcs.entity.BizApplication;
import com.aqcs.entity.QuarantineRecord;
import com.aqcs.entity.TestReport;
import com.aqcs.rule.RuleResult;
import com.aqcs.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    /** 养殖户申报，管理员也可代录 */
    @PostMapping
    @PreAuthorize("hasAnyRole('FARMER','ADMIN')")
    public R<BizApplication> create(@Valid @RequestBody AppDtos.AppCreateRequest req) {
        return R.ok(applicationService.create(req));
    }

    @GetMapping
    public R<List<BizApplication>> list(@RequestParam(required = false) String status) {
        return R.ok(applicationService.list(status));
    }

    @GetMapping("/{id}")
    public R<BizApplication> get(@PathVariable Long id) {
        return R.ok(applicationService.get(id));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<BizApplication> accept(@PathVariable Long id) {
        return R.ok(applicationService.accept(id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<BizApplication> reject(@PathVariable Long id,
                                    @Valid @RequestBody AppDtos.RejectRequest req) {
        return R.ok(applicationService.reject(id, req));
    }

    /** 现场检疫登记 */
    @PostMapping("/{id}/quarantine")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<QuarantineRecord> quarantine(@PathVariable Long id,
                                          @Valid @RequestBody AppDtos.QuarantineRequest req) {
        return R.ok(applicationService.registerQuarantine(id, req));
    }

    @GetMapping("/{id}/quarantine")
    public R<List<QuarantineRecord>> quarantineList(@PathVariable Long id) {
        return R.ok(applicationService.listQuarantineRecords(id));
    }

    /** 种用/乳用检测报告登记 */
    @PostMapping("/{id}/test-reports")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<TestReport> addTestReport(@PathVariable Long id,
                                       @Valid @RequestBody AppDtos.TestReportRequest req) {
        return R.ok(applicationService.addTestReport(id, req));
    }

    @GetMapping("/{id}/test-reports")
    public R<List<TestReport>> testReports(@PathVariable Long id) {
        return R.ok(applicationService.listTestReports(id));
    }

    /** 出证前规则预检（不落库） */
    @GetMapping("/{id}/precheck")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<RuleResult> precheck(@PathVariable Long id,
                                  @RequestParam(required = false) Integer distanceKm) {
        return R.ok(applicationService.precheck(id, distanceKm));
    }
}
