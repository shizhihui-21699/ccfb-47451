package com.aqcs.rule;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 规则引擎：Spring 自动注入全部 QuarantineRule 实现，
 * 按顺序评估并汇总。新增规则只需新增实现类。
 */
@Service
@RequiredArgsConstructor
public class RuleEngineService {

    private final List<QuarantineRule> rules;

    public RuleResult evaluate(RuleContext ctx) {
        RuleResult result = new RuleResult();
        for (QuarantineRule rule : rules) {
            result.add(rule.evaluate(ctx));
        }
        return result;
    }

    public List<QuarantineRule> listRules() {
        return rules;
    }
}
