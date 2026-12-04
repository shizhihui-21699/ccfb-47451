package com.aqcs.controller;

import com.aqcs.common.R;
import com.aqcs.entity.SysConfig;
import com.aqcs.mapper.SysConfigMapper;
import com.aqcs.rule.QuarantineRule;
import com.aqcs.rule.RuleEngineService;
import com.aqcs.service.SysConfigService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 规则中心：查看已注册规则清单、维护规则参数。
 */
@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleEngineService ruleEngine;
    private final SysConfigService configService;
    private final SysConfigMapper configMapper;

    @GetMapping
    public R<List<Map<String, String>>> rules() {
        return R.ok(ruleEngine.listRules().stream()
                .map(r -> Map.of("code", r.code(), "name", r.name()))
                .toList());
    }

    @GetMapping("/configs")
    public R<List<SysConfig>> configs() {
        return R.ok(configMapper.selectList(
                new LambdaQueryWrapper<SysConfig>().orderByAsc(SysConfig::getConfigKey)));
    }

    @PostMapping("/configs")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Void> updateConfig(@RequestBody SysConfig config) {
        configService.set(config.getConfigKey(), config.getConfigValue());
        return R.ok();
    }
}
