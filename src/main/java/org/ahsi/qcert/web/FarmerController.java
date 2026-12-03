package org.ahsi.qcert.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.auth.RequireRoles;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.common.BizException;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.master.Farmer;
import org.ahsi.qcert.master.FarmerRepository;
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

/** 养殖户 / 养殖场档案。 */
@RestController
@RequestMapping("/api/farmers")
@RequiredArgsConstructor
public class FarmerController {

    private final FarmerRepository repository;

    @GetMapping
    public ApiResponse<List<Farmer>> list() {
        return ApiResponse.ok(repository.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<Farmer> detail(@PathVariable Long id) {
        return ApiResponse.ok(repository.findById(id).orElseThrow(() -> new BizException(404, "养殖户不存在")));
    }

    @PostMapping
    @RequireRoles({Role.FARMER, Role.VET, Role.ADMIN})
    public ApiResponse<Farmer> create(@Valid @RequestBody Requests.FarmerRequest req) {
        Farmer farmer = new Farmer();
        apply(farmer, req);
        farmer.setCreatedAt(LocalDateTime.now());
        return ApiResponse.ok(repository.save(farmer));
    }

    @PutMapping("/{id}")
    @RequireRoles({Role.FARMER, Role.VET, Role.ADMIN})
    public ApiResponse<Farmer> update(@PathVariable Long id, @Valid @RequestBody Requests.FarmerRequest req) {
        Farmer farmer = repository.findById(id).orElseThrow(() -> new BizException(404, "养殖户不存在"));
        apply(farmer, req);
        return ApiResponse.ok(repository.save(farmer));
    }

    private void apply(Farmer f, Requests.FarmerRequest req) {
        f.setName(req.name());
        f.setFarmName(req.farmName());
        f.setFarmCode(req.farmCode());
        f.setContactPerson(req.contactPerson());
        f.setPhone(req.phone());
        f.setRegionCode(req.regionCode());
        f.setAddress(req.address());
        f.setAnimalTypes(req.animalTypes());
    }
}
