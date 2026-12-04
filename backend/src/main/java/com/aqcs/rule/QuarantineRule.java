package com.aqcs.rule;

/**
 * 检疫规则接口。每条规则一个 Spring 组件，规则引擎自动收集，
 * 新增规则只需新增一个实现类，无需改引擎代码（开闭原则）。
 */
public interface QuarantineRule {

    /** 规则编码 */
    String code();

    /** 规则名称（页面展示） */
    String name();

    /** 评估，返回 null 表示通过，返回 RuleIssue 表示命中问题 */
    RuleIssue evaluate(RuleContext ctx);
}
