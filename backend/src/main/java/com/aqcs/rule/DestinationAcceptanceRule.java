package com.aqcs.rule;

import com.aqcs.entity.AcceptancePolicy;
import com.aqcs.mapper.AcceptancePolicyMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * R2 跨省调运目的地准入检查：
 * 按目的地省/市 + 动物种类匹配准入政策（越具体优先级越高）。
 * 明确禁入 → 阻断；允许但有附加要求 → 提示；查无政策 → 警示人工核实。
 */
@Component
@RequiredArgsConstructor
public class DestinationAcceptanceRule implements QuarantineRule {

    private final AcceptancePolicyMapper policyMapper;

    @Override
    public String code() {
        return "R2_DEST_ACCEPTANCE";
    }

    @Override
    public String name() {
        return "跨省目的地准入";
    }

    @Override
    public RuleIssue evaluate(RuleContext ctx) {
        if (!ctx.isCrossProvince()) {
            return null;
        }
        var app = ctx.getApplication();
        if (app.getDestinationProvince() == null || app.getDestinationProvince().isBlank()) {
            return RuleIssue.block(code(), name(), "跨省调运必须填写目的省份");
        }
        List<AcceptancePolicy> policies = policyMapper.selectList(
                new LambdaQueryWrapper<AcceptancePolicy>()
                        .eq(AcceptancePolicy::getDestProvince, app.getDestinationProvince())
                        .eq(AcceptancePolicy::getEffective, 1));
        if (policies.isEmpty()) {
            return RuleIssue.warn(code(), name(),
                    "未查询到目的地省的准入政策，请人工核实接收条件后再出证");
        }
        // 匹配：省+市+种类 > 省+种类 > 省+市 > 省级通用
        AcceptancePolicy best = policies.stream()
                .filter(p -> matchCity(p, app.getDestinationCity()))
                .filter(p -> matchCategory(p, app.getAnimalCategory()))
                .min(Comparator.comparingInt(this::specificity))
                .orElse(null);
        if (best == null) {
            return RuleIssue.warn(code(), name(),
                    "目的地省有准入政策但无匹配本动物种类的条款，请人工核实");
        }
        if (best.getAllowed() == 0) {
            return RuleIssue.block(code(), name(), String.format(
                    "目的地%s%s明确暂停接收该类动物（文号：%s）。要求：%s",
                    best.getDestProvince(),
                    best.getDestCity() == null ? "" : best.getDestCity(),
                    best.getNoticeNo() == null ? "无" : best.getNoticeNo(),
                    best.getRequirement() == null ? "无" : best.getRequirement()));
        }
        return RuleIssue.warn(code(), name(),
                "目的地允许接收，附加要求：" + (best.getRequirement() == null ? "无" : best.getRequirement()));
    }

    private boolean matchCity(AcceptancePolicy p, String city) {
        return p.getDestCity() == null || p.getDestCity().isBlank()
                || p.getDestCity().equals(city);
    }

    private boolean matchCategory(AcceptancePolicy p, String category) {
        return p.getAnimalCategory() == null || p.getAnimalCategory().isBlank()
                || p.getAnimalCategory().equals(category);
    }

    /** 数值越小越具体 */
    private int specificity(AcceptancePolicy p) {
        int score = 0;
        if (p.getDestCity() != null && !p.getDestCity().isBlank()) {
            score -= 2;
        }
        if (p.getAnimalCategory() != null && !p.getAnimalCategory().isBlank()) {
            score -= 1;
        }
        return score;
    }
}
