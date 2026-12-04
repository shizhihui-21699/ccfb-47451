package com.aqcs.rule;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单条规则的检查结果。
 * blocking=true 表示硬性阻断，不允许出证；false 为提示/警告。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleIssue {
    private String ruleCode;
    private String ruleName;
    private boolean blocking;
    private String message;

    public static RuleIssue block(String code, String name, String message) {
        return new RuleIssue(code, name, true, message);
    }

    public static RuleIssue warn(String code, String name, String message) {
        return new RuleIssue(code, name, false, message);
    }
}
