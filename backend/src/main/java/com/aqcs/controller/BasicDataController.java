package com.aqcs.controller;

import com.aqcs.common.R;
import com.aqcs.entity.AcceptancePolicy;
import com.aqcs.entity.EpidemicArea;
import com.aqcs.entity.Farmer;
import com.aqcs.entity.OfficialVet;
import com.aqcs.service.BasicDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/basic")
@RequiredArgsConstructor
public class BasicDataController {

    private final BasicDataService basicDataService;

    // ---- 养殖户 ----
    @GetMapping("/farmers")
    public R<List<Farmer>> farmers(@RequestParam(required = false) String keyword) {
        return R.ok(basicDataService.listFarmers(keyword));
    }

    @PostMapping("/farmers")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Farmer> saveFarmer(@RequestBody Farmer farmer) {
        return R.ok(basicDataService.saveFarmer(farmer));
    }

    @DeleteMapping("/farmers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Void> deleteFarmer(@PathVariable Long id) {
        basicDataService.deleteFarmer(id);
        return R.ok();
    }

    // ---- 官方兽医 ----
    @GetMapping("/vets")
    public R<List<OfficialVet>> vets() {
        return R.ok(basicDataService.listVets());
    }

    @PostMapping("/vets")
    @PreAuthorize("hasRole('ADMIN')")
    public R<OfficialVet> saveVet(@RequestBody OfficialVet vet) {
        return R.ok(basicDataService.saveVet(vet));
    }

    // ---- 疫区 ----
    @GetMapping("/areas")
    public R<List<EpidemicArea>> areas(@RequestParam(required = false) String status) {
        return R.ok(basicDataService.listAreas(status));
    }

    @PostMapping("/areas")
    @PreAuthorize("hasRole('ADMIN')")
    public R<EpidemicArea> saveArea(@RequestBody EpidemicArea area) {
        return R.ok(basicDataService.saveArea(area));
    }

    // ---- 准入政策 ----
    @GetMapping("/policies")
    public R<List<AcceptancePolicy>> policies() {
        return R.ok(basicDataService.listPolicies());
    }

    @PostMapping("/policies")
    @PreAuthorize("hasRole('ADMIN')")
    public R<AcceptancePolicy> savePolicy(@RequestBody AcceptancePolicy policy) {
        return R.ok(basicDataService.savePolicy(policy));
    }
}
