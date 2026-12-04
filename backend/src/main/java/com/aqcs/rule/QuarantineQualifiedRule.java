package com.aqcs.rule;

import com.aqcs.entity.QuarantineRecord;
import com.aqcs.enums.QualifiedResult;
import org.springframework.stereotype.Component;

/**
 * R4 检疫合格前置：
 * 出证前必须完成现场检疫且结论为合格；不合格或未检疫 → 阻断。
 */
@Component
public class QuarantineQualifiedRule implements QuarantineRule {

    @Override
    public String code() {
        return "R4_QUARANTINE_QUALIFIED";
    }

    @Override
    public String name() {
        return "检疫合格前置";
    }

    @Override
    public RuleIssue evaluate(RuleContext ctx) {
        QuarantineRecord record = ctx.getQuarantineRecord();
        if (record == null) {
            return RuleIssue.block(code(), name(), "尚未登记现场检疫记录，不能出证");
        }
        if (record.getConclusion() != QualifiedResult.QUALIFIED) {
            return RuleIssue.block(code(), name(), "现场检疫结论为不合格，不予出证，按规定进行无害化处理");
        }
        return null;
    }
}
