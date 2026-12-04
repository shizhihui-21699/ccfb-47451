package com.aqcs.service;

import com.aqcs.entity.AcceptancePolicy;
import com.aqcs.entity.EpidemicArea;
import com.aqcs.entity.Farmer;
import com.aqcs.entity.OfficialVet;
import com.aqcs.mapper.AcceptancePolicyMapper;
import com.aqcs.mapper.EpidemicAreaMapper;
import com.aqcs.mapper.FarmerMapper;
import com.aqcs.mapper.OfficialVetMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 基础数据维护：养殖户、官方兽医、疫区、准入政策 */
@Service
@RequiredArgsConstructor
public class BasicDataService {

    private final FarmerMapper farmerMapper;
    private final OfficialVetMapper vetMapper;
    private final EpidemicAreaMapper areaMapper;
    private final AcceptancePolicyMapper policyMapper;

    // ---- 养殖户 ----
    public List<Farmer> listFarmers(String keyword) {
        return farmerMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Farmer>()
                .like(keyword != null && !keyword.isBlank(), Farmer::getName, keyword)
                .orderByDesc(Farmer::getId));
    }

    public Farmer saveFarmer(Farmer farmer) {
        if (farmer.getId() == null) {
            farmerMapper.insert(farmer);
        } else {
            farmerMapper.updateById(farmer);
        }
        return farmer;
    }

    public void deleteFarmer(Long id) {
        farmerMapper.deleteById(id);
    }

    // ---- 官方兽医 ----
    public List<OfficialVet> listVets() {
        return vetMapper.selectList(null);
    }

    public OfficialVet saveVet(OfficialVet vet) {
        if (vet.getId() == null) {
            vetMapper.insert(vet);
        } else {
            vetMapper.updateById(vet);
        }
        return vet;
    }

    // ---- 疫区 ----
    public List<EpidemicArea> listAreas(String status) {
        var wrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<EpidemicArea>()
                .orderByDesc(EpidemicArea::getId);
        if (status != null && !status.isBlank()) {
            wrapper.eq(EpidemicArea::getStatus, status);
        }
        return areaMapper.selectList(wrapper);
    }

    public EpidemicArea saveArea(EpidemicArea area) {
        if (area.getId() == null) {
            areaMapper.insert(area);
        } else {
            areaMapper.updateById(area);
        }
        return area;
    }

    // ---- 准入政策 ----
    public List<AcceptancePolicy> listPolicies() {
        return policyMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AcceptancePolicy>()
                        .orderByDesc(AcceptancePolicy::getId));
    }

    public AcceptancePolicy savePolicy(AcceptancePolicy policy) {
        if (policy.getId() == null) {
            policyMapper.insert(policy);
        } else {
            policyMapper.updateById(policy);
        }
        return policy;
    }
}
