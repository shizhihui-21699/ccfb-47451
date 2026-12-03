package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.CurrentUser;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.common.BizException;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.zone.EpidemicZone;
import org.ahsi.qcert.zone.EpidemicZoneRepository;
import org.ahsi.qcert.web.dto.Requests;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/** 疫区 / 受威胁区封锁管控管理。 */
@RestController
@RequestMapping("/api/zones")
@RequiredArgsConstructor
public class ZoneController {

    private final EpidemicZoneRepository repository;

    @GetMapping
    public ApiResponse<List<EpidemicZone>> list() {
        return ApiResponse.ok(repository.findAllByOrderByLockStartDesc());
    }

    @PostMapping
    @RequireRoles({Role.ADMIN})
    public ApiResponse<EpidemicZone> create(@Valid @RequestBody Requests.ZoneRequest req) {
        EpidemicZone zone = new EpidemicZone();
        apply(zone, req);
        zone.setStatus("ACTIVE");
        zone.setCreatedAt(LocalDateTime.now());
        return ApiResponse.ok(repository.save(zone));
    }

    @PutMapping("/{id}")
    @RequireRoles({Role.ADMIN})
    public ApiResponse<EpidemicZone> update(@PathVariable Long id,
                                             @Valid @RequestBody Requests.ZoneRequest req) {
        EpidemicZone zone = repository.findById(id).orElseThrow(() -> new BizException(404, "管控区不存在"));
        apply(zone, req);
        return ApiResponse.ok(repository.save(zone));
    }

    /** 手工解除封锁（按官方解除公告）。 */
    @PostMapping("/{id}/lift")
    @RequireRoles({Role.ADMIN})
    public ApiResponse<EpidemicZone> lift(@PathVariable Long id,
                                          @Valid @RequestBody Requests.ZoneLiftRequest req) {
        EpidemicZone zone = repository.findById(id).orElseThrow(() -> new BizException(404, "管控区不存在"));
        zone.setStatus("LIFTED");
        zone.setLiftedAt(LocalDateTime.now());
        zone.setLiftNote(req.note());
        return ApiResponse.ok(repository.save(zone));
    }

    private void apply(EpidemicZone zone, Requests.ZoneRequest req) {
        zone.setZoneNo(req.zoneNo());
        zone.setName(req.name());
        zone.setDisease(req.disease());
        zone.setRegionCode(req.regionCode());
        zone.setRegionName(req.regionName());
        zone.setScopeDesc(req.scopeDesc());
        zone.setMode(req.mode());
        zone.setTargetAnimalTypes(req.targetAnimalTypes());
        zone.setLockStart(req.lockStart());
        zone.setLockEnd(req.lockEnd());
    }
}
