package com.aqcs.controller;

import com.aqcs.common.R;
import com.aqcs.dto.ArrivalDtos;
import com.aqcs.entity.AnimalCert;
import com.aqcs.entity.ArrivalReport;
import com.aqcs.entity.IsolationRecord;
import com.aqcs.service.ArrivalService;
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
@RequestMapping("/api/arrivals")
@RequiredArgsConstructor
public class ArrivalController {

    private final ArrivalService arrivalService;

    /** 落地报告（货主/管理员可报） */
    @PostMapping
    @PreAuthorize("hasAnyRole('FARMER','ADMIN','VET')")
    public R<ArrivalReport> report(@Valid @RequestBody ArrivalDtos.ArrivalReportRequest req) {
        return R.ok(arrivalService.report(req));
    }

    @GetMapping
    public R<List<ArrivalReport>> list(@RequestParam(required = false) String status) {
        return R.ok(arrivalService.listArrivals(status));
    }

    @GetMapping("/isolations")
    public R<List<IsolationRecord>> isolations(@RequestParam(required = false) String status) {
        return R.ok(arrivalService.listIsolations(status));
    }

    /** 隔离期满确认 */
    @PostMapping("/isolations/{id}/finish")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<IsolationRecord> finish(@PathVariable Long id,
                                     @Valid @RequestBody ArrivalDtos.IsolationFinishRequest req) {
        // 隔离记录ID取自路径，避免与请求体字段重复校验
        ArrivalDtos.IsolationFinishRequest merged =
                new ArrivalDtos.IsolationFinishRequest(id, req.result(), req.remark());
        return R.ok(arrivalService.finishIsolation(merged));
    }

    /** 逾期未报告待办 */
    @GetMapping("/overdue")
    public R<List<AnimalCert>> overdue() {
        return R.ok(arrivalService.overdueCertList());
    }
}
