package com.aqcs.rule;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 规则评估结果 */
@Data
public class RuleResult {
    private List<RuleIssue> issues = new ArrayList<>();

    public void add(RuleIssue issue) {
        if (issue != null) {
            issues.add(issue);
        }
    }

    public boolean isBlocked() {
        return issues.stream().anyMatch(RuleIssue::isBlocking);
    }

    public List<RuleIssue> getBlockingIssues() {
        return issues.stream().filter(RuleIssue::isBlocking).toList();
    }
}
