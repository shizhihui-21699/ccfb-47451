package org.ahsi.qcert.rule;

import org.ahsi.qcert.domain.UseType;
import org.ahsi.qcert.master.AccessRule;
import org.ahsi.qcert.master.ValidityRule;
import org.ahsi.qcert.report.TestReport;
import org.ahsi.qcert.zone.EpidemicZone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 规则引擎核心规则单元测试（不启动 Spring）。 */
class RuleCalculatorTest {

    private RuleCalculator calculator;
    private List<ValidityRule> bands;

    @BeforeEach
    void setUp() {
        calculator = new RuleCalculator();
        bands = List.of(band(0.0, 150.0, 1), band(150.0, 400.0, 2), band(400.0, 1000.0, 3),
                band(1000.0, 2000.0, 5), band(2000.0, null, 7));
    }

    private ValidityRule band(double min, Double max, int days) {
        ValidityRule r = new ValidityRule();
        r.setMinKm(min);
        r.setMaxKm(max);
        r.setValidDays(days);
        r.setLabel(days + "天档");
        return r;
    }

    @Test
    void validityDays_followsDistanceBands() {
        assertEquals(1, calculator.validityDays(50, bands));
        assertEquals(1, calculator.validityDays(150, bands));
        assertEquals(2, calculator.validityDays(151, bands));
        assertEquals(2, calculator.validityDays(400, bands));
        assertEquals(3, calculator.validityDays(401, bands));
        assertEquals(3, calculator.validityDays(1000, bands));
        assertEquals(5, calculator.validityDays(1001, bands));
        assertEquals(5, calculator.validityDays(2000, bands));
        assertEquals(7, calculator.validityDays(2001, bands));
        assertEquals(7, calculator.validityDays(5000, bands));
    }

    @Test
    void observationDays_byUseAndCrossProvince() {
        assertEquals(45, calculator.observationDays(UseType.BREEDING, true, 45, 14));
        assertEquals(45, calculator.observationDays(UseType.DAIRY, true, 45, 14));
        assertEquals(14, calculator.observationDays(UseType.FEEDING, true, 45, 14));
        assertEquals(0, calculator.observationDays(UseType.SLAUGHTER, true, 45, 14));
        assertEquals(0, calculator.observationDays(UseType.BREEDING, false, 45, 14));
    }

    @Test
    void arrivalDeadline_is24Hours() {
        LocalDateTime arrival = LocalDateTime.of(2026, 12, 4, 8, 0);
        assertEquals(LocalDateTime.of(2026, 12, 5, 8, 0),
                calculator.arrivalDeadline(arrival, 24));
    }

    @Test
    void lockZone_activeBlocksAllOutbound() {
        EpidemicZone zone = zone("371327102", "LOCK_ALL", "ACTIVE",
                LocalDateTime.now().minusDays(3), LocalDateTime.now().plusDays(27), null);
        RuleContext ctx = baseCtx("371327102", "320116", "PIG", "SLAUGHTER");
        ctx.setZones(List.of(zone));
        ctx.setClinicalPass(true);
        ctx.setDestConfirmNo("CONFIRM-1");

        CheckReport report = calculator.evaluate(ctx);
        assertFalse(report.isPassed(), "疫区封锁期内必须阻断出证");
        assertTrue(report.getItems().stream().anyMatch(i -> "ZONE_LOCK".equals(i.code()) && "BLOCK".equals(i.level())));
    }

    @Test
    void lockZone_expiredEndTime_noLongerBlocks() {
        EpidemicZone zone = zone("371327103", "LOCK_ALL", "ACTIVE",
                LocalDateTime.now().minusDays(40), LocalDateTime.now().minusDays(5), null);
        RuleContext ctx = baseCtx("371327103", "330402", "CATTLE", "DAIRY");
        ctx.setZones(List.of(zone));
        ctx.setClinicalPass(true);
        ctx.setDestConfirmNo("ZJ-1");
        ctx.setLinkedReports(List.of(cowReport(LocalDate.now().minusDays(2))));

        CheckReport report = calculator.evaluate(ctx);
        assertTrue(report.isPassed(), "封锁到期自动恢复，且检测齐全应通过: " + report.getSummary());
    }

    @Test
    void liftedZone_doesNotBlock() {
        EpidemicZone zone = zone("371327103", "LOCK_ALL", "LIFTED",
                LocalDateTime.now().minusDays(40), LocalDateTime.now().minusDays(5), null);
        zone.setLiftedAt(LocalDateTime.now().minusDays(5));
        RuleContext ctx = baseCtx("371327103", "371321", "PIG", "SLAUGHTER");
        ctx.setZones(List.of(zone));
        ctx.setClinicalPass(true);
        CheckReport report = calculator.evaluate(ctx);
        assertTrue(report.isPassed());
        assertTrue(report.getItems().stream().noneMatch(i -> "ZONE_LOCK".equals(i.code())));
    }

    @Test
    void threatenedZone_blocksCrossProvinceButWarnsIntra() {
        EpidemicZone zone = zone("371327101", "CROSS_ONLY", "ACTIVE",
                LocalDateTime.now().minusDays(10), LocalDateTime.now().plusDays(20), "PIG");

        RuleContext cross = baseCtx("371327101", "320721", "PIG", "SLAUGHTER");
        cross.setZones(List.of(zone));
        cross.setClinicalPass(true);
        cross.setDestConfirmNo("C1");
        CheckReport crossReport = calculator.evaluate(cross);
        assertFalse(crossReport.isPassed(), "受威胁区管控期禁止跨省调出");
        assertTrue(crossReport.getItems().stream()
                .anyMatch(i -> "ZONE_THREAT_CROSS".equals(i.code()) && "BLOCK".equals(i.level())));

        RuleContext intra = baseCtx("371327101", "371312", "PIG", "SLAUGHTER");
        intra.setZones(List.of(zone));
        intra.setClinicalPass(true);
        CheckReport intraReport = calculator.evaluate(intra);
        assertTrue(intraReport.isPassed(), "受威胁区省内调运仅提示不阻断");
        assertTrue(intraReport.getItems().stream()
                .anyMatch(i -> "ZONE_THREAT_INTRA".equals(i.code()) && "WARN".equals(i.level())));
    }

    @Test
    void zone_targetAnimalFilter_skipsOtherSpecies() {
        EpidemicZone pigOnly = zone("371327101", "CROSS_ONLY", "ACTIVE",
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(10), "PIG");
        RuleContext poultry = baseCtx("371327101", "371312", "POULTRY", "SLAUGHTER");
        poultry.setZones(List.of(pigOnly));
        poultry.setClinicalPass(true);
        CheckReport report = calculator.evaluate(poultry);
        assertTrue(report.isPassed(), "针对生猪的管控不应限制禽只");
        assertTrue(report.getItems().stream().noneMatch(i -> i.code().startsWith("ZONE_")));
    }

    @Test
    void breedingCattle_requiresAllValidReports() {
        RuleContext missing = baseCtx("371327001", "330402", "CATTLE", "DAIRY");
        missing.setClinicalPass(true);
        missing.setDestConfirmNo("ZJ-1");
        CheckReport missingReport = calculator.evaluate(missing);
        assertFalse(missingReport.isPassed());
        CheckItem labBlock = missingReport.getItems().stream()
                .filter(i -> "LAB_TEST".equals(i.code())).findFirst().orElseThrow();
        assertTrue(labBlock.message().contains("布鲁氏菌病") && labBlock.message().contains("结核病"));

        // 只有布病合格报告，缺结核、口蹄疫
        TestReport onlyBru = report("R1", "CATTLE", List.of("布鲁氏菌病"), LocalDate.now().minusDays(5), "PASS");
        RuleContext partial = baseCtx("371327001", "330402", "CATTLE", "DAIRY");
        partial.setClinicalPass(true);
        partial.setDestConfirmNo("ZJ-1");
        partial.setLinkedReports(List.of(onlyBru));
        assertFalse(calculator.evaluate(partial).isPassed());

        // 报告过期（超过 90 天）
        TestReport expired = report("R2", "CATTLE",
                List.of("布鲁氏菌病", "结核病", "口蹄疫"), LocalDate.now().minusDays(100), "PASS");
        RuleContext expiredCtx = baseCtx("371327001", "330402", "CATTLE", "DAIRY");
        expiredCtx.setClinicalPass(true);
        expiredCtx.setDestConfirmNo("ZJ-1");
        expiredCtx.setLinkedReports(List.of(expired));
        assertFalse(calculator.evaluate(expiredCtx).isPassed(), "超过有效期的检测报告不能作为出证依据");

        // 全部齐全且在有效期
        RuleContext okCtx = baseCtx("371327001", "330402", "CATTLE", "DAIRY");
        okCtx.setDistanceKm(620.0);
        okCtx.setClinicalPass(true);
        okCtx.setDestConfirmNo("ZJ-1");
        okCtx.setLinkedReports(List.of(cowReport(LocalDate.now().minusDays(14))));
        CheckReport ok = calculator.evaluate(okCtx);
        assertTrue(ok.isPassed(), "检测齐全应通过: " + ok.getSummary());
        assertEquals(3, ok.getValidityDays(), "620 公里应命中 400–1000 公里 3 天档");
    }

    @Test
    void crossProvince_requiresConfirmAndHonorsRejectRule() {
        AccessRule reject = new AccessRule();
        reject.setDestProvinceCode("110000");
        reject.setDestProvinceName("北京市");
        reject.setAnimalType("PIG");
        reject.setUseType("BREEDING");
        reject.setDecision("REJECT");
        reject.setMessage("暂停接收外省种猪");
        reject.setEnabled(true);

        // 缺接收号 + 命中拒绝规则 + 检测齐全
        RuleContext ctx = baseCtx("371327001", "110105", "PIG", "BREEDING");
        ctx.setAccessRules(List.of(reject));
        ctx.setClinicalPass(true);
        ctx.setLinkedReports(List.of(pigReports()));
        CheckReport report = calculator.evaluate(ctx);
        assertFalse(report.isPassed());
        assertTrue(report.getItems().stream().anyMatch(i -> "DEST_CONFIRM".equals(i.code()) && "BLOCK".equals(i.level())));
        assertTrue(report.getItems().stream().anyMatch(i -> "ACCESS_REJECT".equals(i.code()) && "BLOCK".equals(i.level())));
    }

    @Test
    void happyPath_crossProvinceBreedingSheep_passesAndIssuesA() {
        AccessRule testRequired = new AccessRule();
        testRequired.setDestProvinceCode("310000");
        testRequired.setDestProvinceName("上海市");
        testRequired.setAnimalType("SHEEP");
        testRequired.setUseType("BREEDING");
        testRequired.setDecision("TEST_REQUIRED");
        testRequired.setMessage("须提供布病、口蹄疫报告");
        testRequired.setEnabled(true);

        RuleContext ctx = baseCtx("371327001", "310115", "SHEEP", "BREEDING");
        ctx.setDistanceKm(560.0);
        ctx.setClinicalPass(true);
        ctx.setDestConfirmNo("SH-PD-001");
        ctx.setAccessRules(List.of(testRequired));
        ctx.setLinkedReports(List.of(
                report("S1", "SHEEP", List.of("布鲁氏菌病", "口蹄疫"), LocalDate.now().minusDays(16), "PASS")));
        CheckReport ok = calculator.evaluate(ctx);
        assertTrue(ok.isPassed(), "种羊跨省入沪且检测/备案齐全应通过: " + ok.getSummary());
        assertEquals("A", ok.getCertType());
        assertTrue(ok.isCrossProvince());
        assertEquals(3, ok.getValidityDays());
        assertEquals(45, ok.getObservationDays());
    }

    @Test
    void clinicalFailure_blocksIssue() {
        RuleContext ctx = baseCtx("371327001", "371321", "PIG", "SLAUGHTER");
        ctx.setClinicalPass(false);
        ctx.setClinicalNote("体温升高、皮肤红斑");
        CheckReport report = calculator.evaluate(ctx);
        assertFalse(report.isPassed());
        assertTrue(report.getItems().stream().anyMatch(i -> "CLINICAL".equals(i.code()) && "BLOCK".equals(i.level())));
    }

    // ---------------- 测试夹具 ----------------

    private RuleContext baseCtx(String originCode, String destCode, String animal, String use) {
        return RuleContext.builder()
                .now(LocalDateTime.now())
                .originRegionCode(originCode)
                .originProvinceCode(GeoUtil.provinceCode(originCode))
                .originProvinceName("山东省")
                .destRegionCode(destCode)
                .destProvinceCode(GeoUtil.provinceCode(destCode))
                .destProvinceName("目的地省")
                .animalType(animal)
                .useType(use)
                .distanceKm(60.0)
                .zones(List.of())
                .accessRules(List.of())
                .linkedReports(List.of())
                .validityBands(bands)
                .testValidDays(90)
                .observationDaysBreedingDairy(45)
                .observationDaysFeeding(14)
                .build();
    }

    private EpidemicZone zone(String code, String mode, String status, LocalDateTime start,
                              LocalDateTime end, String targetAnimals) {
        EpidemicZone z = new EpidemicZone();
        z.setRegionCode(code);
        z.setRegionName("测试区域");
        z.setMode(mode);
        z.setStatus(status);
        z.setLockStart(start);
        z.setLockEnd(end);
        z.setTargetAnimalTypes(targetAnimals);
        z.setName("测试管控区");
        return z;
    }

    private TestReport cowReport(LocalDate date) {
        return report("COW", "CATTLE", List.of("布鲁氏菌病", "结核病", "口蹄疫"), date, "PASS");
    }

    private TestReport pigReports() {
        return report("PIG-R", "PIG", List.of("非洲猪瘟", "口蹄疫", "猪瘟", "布鲁氏菌病"),
                LocalDate.now().minusDays(10), "PASS");
    }

    private TestReport report(String no, String animal, List<String> items, LocalDate date, String result) {
        TestReport r = new TestReport();
        r.setReportNo(no);
        r.setAnimalType(animal);
        r.setItemList(items);
        r.setReportDate(date);
        r.setResult(result);
        return r;
    }
}
