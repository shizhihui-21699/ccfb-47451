package com.aqcs.rule;

import com.aqcs.entity.BizApplication;
import com.aqcs.entity.TestReport;
import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.QualifiedResult;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BreedingDairyTestRuleTest {

    private final BreedingDairyTestRule rule = new BreedingDairyTestRule();

    private RuleContext ctx(AnimalPurpose purpose, List<TestReport> reports) {
        BizApplication app = new BizApplication();
        app.setPurpose(purpose);
        return RuleContext.builder().application(app).testReports(reports).build();
    }

    @Test
    void commonPurpose_skipped() {
        assertNull(rule.evaluate(ctx(AnimalPurpose.COMMON, Collections.emptyList())));
    }

    @Test
    void breedingWithoutReport_blocked() {
        RuleIssue issue = rule.evaluate(ctx(AnimalPurpose.BREEDING, Collections.emptyList()));
        assertNotNull(issue);
        assertTrue(issue.isBlocking());
    }

    @Test
    void breedingWithQualifiedReport_pass() {
        TestReport r = new TestReport();
        r.setResult(QualifiedResult.QUALIFIED);
        assertNull(rule.evaluate(ctx(AnimalPurpose.BREEDING, List.of(r))));
    }

    @Test
    void dairyWithOnlyUnqualified_blocked() {
        TestReport r = new TestReport();
        r.setResult(QualifiedResult.UNQUALIFIED);
        RuleIssue issue = rule.evaluate(ctx(AnimalPurpose.DAIRY, List.of(r)));
        assertNotNull(issue);
        assertTrue(issue.isBlocking());
    }

    @Test
    void issueCodeStable() {
        assertFalse(rule.code().isBlank());
        assertFalse(rule.name().isBlank());
    }
}
