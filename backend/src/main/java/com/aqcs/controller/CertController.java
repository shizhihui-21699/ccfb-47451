package com.aqcs.controller;

import com.aqcs.common.R;
import com.aqcs.dto.CertDtos;
import com.aqcs.entity.AnimalCert;
import com.aqcs.service.CertService;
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
@RequestMapping("/api/certs")
@RequiredArgsConstructor
public class CertController {

    private final CertService certService;

    /** 首次出证，规则引擎把关 */
    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<AnimalCert> issue(@Valid @RequestBody CertDtos.IssueRequest req) {
        return R.ok(certService.issue(req));
    }

    /** 中途换车/分批拆分 */
    @PostMapping("/split")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<List<AnimalCert>> split(@Valid @RequestBody CertDtos.SplitRequest req) {
        return R.ok(certService.split(req));
    }

    @PostMapping("/{id}/revoke")
    @PreAuthorize("hasAnyRole('VET','ADMIN')")
    public R<AnimalCert> revoke(@PathVariable Long id, @RequestBody(required = false) CertDtos.RevokeRequest req) {
        return R.ok(certService.revoke(id, req == null ? null : req.reason()));
    }

    @GetMapping
    public R<List<AnimalCert>> list(@RequestParam(required = false) String status,
                                    @RequestParam(required = false) String certNo) {
        return R.ok(certService.list(status, certNo));
    }

    @GetMapping("/{id}")
    public R<AnimalCert> get(@PathVariable Long id) {
        return R.ok(certService.get(id));
    }

    @GetMapping("/by-application/{appId}")
    public R<List<AnimalCert>> byApplication(@PathVariable Long appId) {
        return R.ok(certService.listByApplication(appId));
    }
}
