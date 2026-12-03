package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.common.BizException;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.report.TestReport;
import org.ahsi.qcert.report.TestReportRepository;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/** 实验室检测报告台账（种用/乳用出证前置材料）。 */
@RestController
@RequestMapping("/api/test-reports")
@RequiredArgsConstructor
public class TestReportController {

    private final TestReportRepository repository;

    @GetMapping
    public ApiResponse<List<TestReport>> list() {
        return ApiResponse.ok(repository.findAllByOrderByReportDateDesc());
    }

    @PostMapping
    @RequireRoles({Role.VET, Role.ADMIN})
    public ApiResponse<TestReport> create(@Valid @RequestBody Requests.TestReportRequest req) {
        if (!req.result().equals("PASS") && !req.result().equals("FAIL")) {
            throw new BizException("检测结果只能是 PASS 或 FAIL");
        }
        TestReport report = new TestReport();
        report.setReportNo(req.reportNo());
        report.setLabName(req.labName());
        report.setAnimalType(req.animalType());
        report.setItemList(req.items());
        report.setReportDate(req.reportDate());
        report.setResult(req.result());
        report.setSampleCount(req.sampleCount());
        report.setRemark(req.remark());
        report.setCreatedAt(LocalDateTime.now());
        return ApiResponse.ok(repository.save(report));
    }

    @DeleteMapping("/{id}")
    @RequireRoles({Role.ADMIN})
    public ApiResponse<Void> delete(@PathVariable Long id) {
        repository.deleteById(id);
        return ApiResponse.ok();
    }
}
