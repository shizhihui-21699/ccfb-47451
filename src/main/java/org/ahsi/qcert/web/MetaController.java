package org.ahsi.qcert.web;

import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.domain.AnimalType;
import org.ahsi.qcert.domain.CertType;
import org.ahsi.qcert.domain.Role;
import org.ahsi.qcert.domain.UseType;
import org.ahsi.qcert.domain.ZoneMode;
import org.ahsi.qcert.master.Region;
import org.ahsi.qcert.master.RegionRepository;
import org.ahsi.qcert.master.ValidityRuleRepository;
import org.ahsi.qcert.rule.GeoUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 基础字典与行政区划、里程估算。 */
@RestController
@RequestMapping("/api/meta")
@RequiredArgsConstructor
public class MetaController {

    private final RegionRepository regionRepository;
    private final ValidityRuleRepository validityRuleRepository;

    @GetMapping("/regions")
    public ApiResponse<List<Region>> regions() {
        return ApiResponse.ok(regionRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(Region::getCode))
                .toList());
    }

    @GetMapping("/options")
    public ApiResponse<Map<String, Object>> options() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("animalTypes", java.util.Arrays.stream(AnimalType.values())
                .map(a -> Map.of("code", a.name(), "label", a.getLabel(), "unit", a.getUnit(),
                        "requiredItems", a.getRequiredTestItems()))
                .toList());
        data.put("useTypes", java.util.Arrays.stream(UseType.values())
                .map(u -> Map.of("code", u.name(), "label", u.getLabel()))
                .toList());
        data.put("certTypes", java.util.Arrays.stream(CertType.values())
                .map(c -> Map.of("code", c.name(), "label", c.getLabel(), "scope", c.getScope()))
                .toList());
        data.put("zoneModes", java.util.Arrays.stream(ZoneMode.values())
                .map(z -> Map.of("code", z.name(), "label", z.getLabel(), "description", z.getDescription()))
                .toList());
        data.put("roles", java.util.Arrays.stream(Role.values())
                .map(r -> Map.of("code", r.name(), "label", r.getLabel()))
                .toList());
        data.put("validityBands", validityRuleRepository.findAllByOrderByMinKmAsc());
        return ApiResponse.ok(data);
    }

    /** 按起终点经纬度估算里程：返回大圆距离与公路建议里程（×1.3）。 */
    @GetMapping("/distance")
    public ApiResponse<Map<String, Object>> distance(@RequestParam String originCode, @RequestParam String destCode) {
        Region o = regionRepository.findById(originCode).orElseThrow(() -> new IllegalArgumentException("产地代码不存在"));
        Region d = regionRepository.findById(destCode).orElseThrow(() -> new IllegalArgumentException("目的地代码不存在"));
        Map<String, Object> result = new LinkedHashMap<>();
        if (o.getLng() != null && o.getLat() != null && d.getLng() != null && d.getLat() != null) {
            double straight = GeoUtil.haversineKm(o.getLng(), o.getLat(), d.getLng(), d.getLat());
            result.put("haversineKm", Math.round(straight * 10) / 10.0);
            result.put("suggestedKm", (int) Math.round(straight * 1.3));
        } else {
            result.put("haversineKm", null);
            result.put("suggestedKm", null);
        }
        result.put("crossProvince", !GeoUtil.provinceCode(o.getCode()).equals(GeoUtil.provinceCode(d.getCode())));
        return ApiResponse.ok(result);
    }
}
