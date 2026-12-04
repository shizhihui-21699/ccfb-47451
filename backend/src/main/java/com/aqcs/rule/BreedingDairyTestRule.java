package com.aqcs.rule;

import com.aqcs.entity.TestReport;
import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.QualifiedResult;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * R3 种用、乳用动物检测要求：
 * 种用/乳用动物调运前须附规定的实验室检测合格报告，
 * 无报告或报告不合格 → 阻断；检测项由检测报告台账登记，本规则校验“有且合格”。
 */
@Component
public class BreedingDairyTestRule implements QuarantineRule {

    @Override
    public String code() {
        return "R3_BREEDING_DAIRY_TEST";
    }

    @Override
    public String name() {
        return "种用乳用检测";
    }

    @Override
    public RuleIssue evaluate(RuleContext ctx) {
        AnimalPurpose purpose = ctx.getApplication().getPurpose();
        if (purpose != AnimalPurpose.BREEDING && purpose != AnimalPurpose.DAIRY) {
            return null;
        }
        String purposeText = purpose == AnimalPurpose.BREEDING ? "种用" : "乳用";
        List<TestReport> reports = ctx.getTestReports();
        if (reports == null || reports.isEmpty()) {
            return RuleIssue.block(code(), name(),
                    purposeText + "动物须附实验室检测合格报告，当前未登记任何检测报告");
        }
        boolean hasQualified = reports.stream()
                .anyMatch(r -> r.getResult() == QualifiedResult.QUALIFIED);
        if (!hasQualified) {
            return RuleIssue.block(code(), name(),
                    purposeText + "动物检测报告均非合格结论，不符合调出条件");
        }
        long unqualified = reports.stream()
                .filter(r -> r.getResult() == QualifiedResult.UNQUALIFIED).count();
        if (unqualified > 0) {
            return RuleIssue.warn(code(), name(),
                    "存在 " + unqualified + " 份不合格检测报告，请确认最新合格报告覆盖全部规定检测项");
        }
        return null;
    }
}
