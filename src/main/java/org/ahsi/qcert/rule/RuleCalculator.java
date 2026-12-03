package org.ahsi.qcert.rule;

import org.ahsi.qcert.config.QcertProperties;
import org.ahsi.qcert.domain.AnimalType;
import org.ahsi.qcert.domain.UseType;
import org.ahsi.qcert.master.AccessRule;
import org.ahsi.qcert.master.ValidityRule;
import org.ahsi.qcert.report.TestReport;
import org.ahsi.qcert.zone.EpidemicZone;
import org.ahsi.qcert.domain.ZoneMode;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 产地检疫出证规则引擎（按《动物检疫管理办法》及配套规程简化）。
 *
 * <p>包含六组规则：</p>
 * <ol>
 *   <li>R1 疫区/受威胁区封锁：按封锁范围与解除时间限制调出；</li>
 *   <li>R2 跨省目的地接收：准入规则 + 接收备案号核验；</li>
 *   <li>R3 种用/乳用动物实验室检测：项目齐全、报告在有效期内且合格；</li>
 *   <li>R4 官方兽医现场临床检查结论；</li>
 *   <li>R5 检疫证明有效期按运输距离分档核定；</li>
 *   <li>R6 证明种类（动物A跨省 / 动物B省内）与落地隔离观察期限。</li>
 * </ol>
 * 纯计算、无 Spring 依赖也可直接 new 出来做单元测试。
 */
@Component
public class RuleCalculator {

    /** 落地报告时限（小时），与 QcertProperties 默认值一致，供纯计算调用。 */
    public static final int DEFAULT_ARRIVAL_REPORT_HOURS = 24;

    public CheckReport evaluate(RuleContext ctx) {
        LocalDateTime now = ctx.getNow() == null ? LocalDateTime.now() : ctx.getNow();
        CheckReport report = new CheckReport();
        List<CheckItem> items = new ArrayList<>();

        boolean cross = ctx.getOriginProvinceCode() != null
                && !ctx.getOriginProvinceCode().equals(ctx.getDestProvinceCode());
        report.setCrossProvince(cross);
        report.setCertType(cross ? "A" : "B");

        double distance = ctx.getDistanceKm() == null ? 0 : ctx.getDistanceKm();
        report.setDistanceKm(round1(distance));
        int validDays = validityDays(distance, ctx.getValidityBands());
        report.setValidityDays(validDays);
        report.setValidUntilPreview(now.plusDays(validDays));
        UseType useType = UseType.of(ctx.getUseType());
        report.setObservationDays(observationDays(useType, cross,
                ctx.getObservationDaysBreedingDairy(), ctx.getObservationDaysFeeding()));

        // ---------- R1 疫区 / 受威胁区封锁 ----------
        items.addAll(checkZones(ctx, now, cross));

        // ---------- R2 目的地接收（仅跨省） ----------
        if (cross) {
            items.addAll(checkDestinationAccess(ctx, now));
        } else {
            items.add(CheckItem.info("ACCESS", "目的地接收核验",
                    "省内调运，使用《动物检疫合格证明（动物B）》，无需跨省目的地接收备案。"));
        }

        // ---------- R3 种用 / 乳用检测 ----------
        items.addAll(checkLabTests(ctx, now.toLocalDate()));

        // ---------- R4 现场临床检查 ----------
        if (ctx.getClinicalPass() == null) {
            items.add(CheckItem.block("CLINICAL", "现场检疫",
                    "官方兽医尚未录入现场临床检查结果，不能出证。"));
        } else if (!ctx.getClinicalPass()) {
            items.add(CheckItem.block("CLINICAL", "现场检疫",
                    "现场临床检查发现异常、结论为不合格，不予出证（"
                            + (ctx.getClinicalNote() == null ? "" : ctx.getClinicalNote()) + "）。"));
        } else {
            items.add(CheckItem.pass("CLINICAL", "现场检疫",
                    "官方兽医现场临床检查合格"
                            + (ctx.getClinicalNote() == null || ctx.getClinicalNote().isBlank()
                            ? "。" : "：" + ctx.getClinicalNote())));
        }

        // ---------- R5/R6 有效期与证种告知 ----------
        String bandLabel = validityBandLabel(distance, ctx.getValidityBands());
        items.add(CheckItem.info("VALIDITY", "证明有效期",
                "运输距离约 " + (long) distance + " 公里（" + bandLabel
                        + "），《动物检疫合格证明》有效期核定为 " + validDays
                        + " 天，预计至 " + report.getValidUntilPreview().toLocalDate() + " 24:00 前有效。"));
        items.add(CheckItem.info("CERT_TYPE", "证明种类",
                cross ? "跨省调运，出具《动物检疫合格证明（动物A）》，须经指定通道并接受目的地监管。"
                        : "省内调运，出具《动物检疫合格证明（动物B）》。"));
        if (cross && report.getObservationDays() > 0) {
            items.add(CheckItem.info("OBSERVATION", "落地隔离观察",
                    "跨省引进" + useType.getLabel() + "动物，到达后须在 "
                            + DEFAULT_ARRIVAL_REPORT_HOURS + " 小时内向目的地动物卫生监督机构报告，"
                            + "并隔离观察 " + report.getObservationDays() + " 天，期满合格方可混群/使用。"));
        } else if (cross) {
            items.add(CheckItem.info("ARRIVAL", "落地报告",
                    "跨省调运动物到达目的地后须在 " + DEFAULT_ARRIVAL_REPORT_HOURS
                            + " 小时内报告；用途为屠宰的，直接进入定点屠宰场凭证屠宰，不设隔离观察期。"));
        }

        report.setItems(items);
        boolean passed = items.stream().noneMatch(i -> "BLOCK".equals(i.level()));
        report.setPassed(passed);
        long blocks = items.stream().filter(i -> "BLOCK".equals(i.level())).count();
        long warns = items.stream().filter(i -> "WARN".equals(i.level())).count();
        report.setSummary(passed
                ? "规则校验通过" + (warns > 0 ? "（含 " + warns + " 项风险提示），可出证" : "，可出证")
                : "存在 " + blocks + " 项阻断规则，不能出证");
        return report;
    }

    // ================= R1 疫区 =================

    private List<CheckItem> checkZones(RuleContext ctx, LocalDateTime now, boolean cross) {
        List<CheckItem> result = new ArrayList<>();
        String originCode = ctx.getOriginRegionCode();
        if (originCode == null || ctx.getZones() == null) {
            return result;
        }
        List<EpidemicZone> matched = matchingZones(originCode, ctx.getZones());
        for (EpidemicZone zone : matched) {
            if (!isZoneActive(zone, now)) {
                continue;
            }
            if (!targetsAnimal(zone, ctx.getAnimalType())) {
                // 封锁令针对的易感畜种不含本次调运畜种（如非洲猪瘟管控不限制禽）
                continue;
            }
            String until = zone.getLockEnd() == null ? "以官方解除公告为准"
                    : zone.getLockEnd().toLocalDate() + "（" + zone.getLockEnd().toLocalTime().withNano(0) + "）";
            String scope = zone.getScopeDesc() == null ? zone.getRegionName() : zone.getScopeDesc();
            String order = zone.getZoneNo() == null ? "" : "（封锁令 " + zone.getZoneNo() + "）";
            ZoneMode mode;
            try {
                mode = ZoneMode.valueOf(zone.getMode());
            } catch (IllegalArgumentException e) {
                mode = ZoneMode.LOCK_ALL;
            }
            if (mode == ZoneMode.LOCK_ALL) {
                result.add(CheckItem.block("ZONE_LOCK", "疫区封锁",
                        "产地位于「" + zone.getName() + "」封锁范围" + order + "，范围：" + scope
                                + "；封锁期至 " + until + "。按《动物检疫管理办法》，疫区封锁期间禁止易感动物"
                                + "及其产品调出，系统不予出证；待封锁解除后自动恢复。"));
            } else {
                if (cross) {
                    result.add(CheckItem.block("ZONE_THREAT_CROSS", "受威胁区管控",
                            "产地位于「" + zone.getName() + "」受威胁区管控范围" + order + "，范围：" + scope
                                    + "；管控期至 " + until + "。管控期间暂停跨省调出，本次目的地为跨省，不能出证。"));
                } else {
                    result.add(CheckItem.warn("ZONE_THREAT_INTRA", "受威胁区管控",
                            "产地位于「" + zone.getName() + "」受威胁区管控范围" + order + "，管控期至 "
                                    + until + "。省内调运可出证，请严格按管控要求实施检疫并强化消毒。"));
                }
            }
        }
        if (result.isEmpty()) {
            result.add(CheckItem.pass("ZONE", "疫情管控区核验",
                    "产地当前不在生效的疫区/受威胁区封锁管控范围内（或管控已解除），调出不受封锁限制。"));
        }
        return result;
    }

    /** 封锁记录当前是否生效：状态 ACTIVE 且未到计划解除时间（无解除时间则持续有效至手工解除）。 */
    public boolean isZoneActive(EpidemicZone zone, LocalDateTime now) {
        if (!"ACTIVE".equals(zone.getStatus())) {
            return false;
        }
        return zone.getLockEnd() == null || now.isBefore(zone.getLockEnd());
    }

    /** 封锁范围对应的行政区划代码匹配（县码 6 位 / 乡镇码 9 位可互相覆盖）。 */
    public List<EpidemicZone> matchingZones(String originRegionCode, List<EpidemicZone> zones) {
        List<EpidemicZone> matched = new ArrayList<>();
        for (EpidemicZone z : zones) {
            String zc = z.getRegionCode();
            if (zc == null || zc.isBlank()) {
                continue;
            }
            if (originRegionCode.equals(zc)
                    || originRegionCode.startsWith(zc)
                    || zc.startsWith(originRegionCode)) {
                matched.add(z);
            }
        }
        return matched;
    }

    /** 管控区是否针对本次畜种：未限定畜种时视为针对所有易感动物。 */
    public boolean targetsAnimal(EpidemicZone zone, String animalType) {
        String targets = zone.getTargetAnimalTypes();
        if (targets == null || targets.isBlank()) {
            return true;
        }
        if (animalType == null) {
            return true;
        }
        for (String t : targets.split(",")) {
            if (animalType.equalsIgnoreCase(t.trim())) {
                return true;
            }
        }
        return false;
    }

    // ================= R2 目的地准入 =================

    private List<CheckItem> checkDestinationAccess(RuleContext ctx, LocalDateTime now) {
        List<CheckItem> result = new ArrayList<>();

        if (ctx.getDestConfirmNo() == null || ctx.getDestConfirmNo().isBlank()) {
            result.add(CheckItem.block("DEST_CONFIRM", "目的地接收确认",
                    "跨省调运必须先核验目的地是否接收，并录入目的地接收备案/确认号（如调入地动物卫生监督机构"
                            + "备案号、指定通道信息），否则不能出证。"));
        } else {
            result.add(CheckItem.pass("DEST_CONFIRM", "目的地接收确认",
                    "已登记目的地接收备案/确认号：" + ctx.getDestConfirmNo() + "。"));
        }

        AccessRule rule = matchAccessRule(ctx);
        if (rule == null) {
            result.add(CheckItem.info("ACCESS_RULE", "目的地准入规则",
                    "目的地 " + ctx.getDestProvinceName() + " 未配置限制性准入规则，按默认接收处理；"
                            + "请兽医人工核验调入地指定通道与接收条件。"));
            return result;
        }

        String target = "目的地 " + nz(rule.getDestProvinceName(), ctx.getDestProvinceName())
                + (rule.getDestRegionName() == null ? "" : " / " + rule.getDestRegionName())
                + "（" + animalLabel(rule.getAnimalType()) + " / " + useLabel(rule.getUseType()) + "）";
        switch (rule.getDecision()) {
            case "REJECT" -> {
                String msg = stripEndingPunctuation(rule.getMessage());
                result.add(CheckItem.block("ACCESS_REJECT", "目的地不予接收",
                        target + " 配置为准入拒绝：" + msg + "。请更换目的地或按规定办理审批。"));
            }
            case "TEST_REQUIRED" -> {
                List<String> missing = missingTestItems(ctx, now.toLocalDate());
                if (missing.isEmpty()) {
                    result.add(CheckItem.pass("ACCESS_TEST", "目的地附加检测要求",
                            target + " 要求附加实验室检测，已关联的合格报告覆盖全部项目（"
                                    + requiredItemsText(ctx) + "），满足接收条件。" + rule.getMessage()));
                } else {
                    result.add(CheckItem.block("ACCESS_TEST", "目的地附加检测要求",
                            target + " 要求附加检测且报告不全，缺少/过期/不合格项目："
                                    + String.join("、", missing) + "。" + rule.getMessage()));
                }
            }
            default -> result.add(CheckItem.pass("ACCESS_ACCEPT", "目的地接收",
                    target + " 准入规则为接收：" + rule.getMessage()));
        }
        return result;
    }

    /** 选择最具体的匹配规则：县级 > 省级，畜种/用途维度越全越优先。 */
    public AccessRule matchAccessRule(RuleContext ctx) {
        if (ctx.getAccessRules() == null) {
            return null;
        }
        AccessRule best = null;
        int bestScore = -1;
        for (AccessRule r : ctx.getAccessRules()) {
            if (!Boolean.TRUE.equals(r.getEnabled())) {
                continue;
            }
            if (r.getDestProvinceCode() == null
                    || !r.getDestProvinceCode().equals(ctx.getDestProvinceCode())) {
                continue;
            }
            if (r.getDestRegionCode() != null && !r.getDestRegionCode().isBlank()
                    && !r.getDestRegionCode().equals(ctx.getDestRegionCode())) {
                continue;
            }
            if (r.getAnimalType() != null && !r.getAnimalType().isBlank()
                    && !r.getAnimalType().equals(ctx.getAnimalType())) {
                continue;
            }
            if (r.getUseType() != null && !r.getUseType().isBlank()
                    && !r.getUseType().equals(ctx.getUseType())) {
                continue;
            }
            int score = (r.getDestRegionCode() != null && !r.getDestRegionCode().isBlank() ? 4 : 0)
                    + (r.getAnimalType() != null && !r.getAnimalType().isBlank() ? 2 : 0)
                    + (r.getUseType() != null && !r.getUseType().isBlank() ? 1 : 0);
            if (score > bestScore) {
                bestScore = score;
                best = r;
            }
        }
        return best;
    }

    // ================= R3 实验室检测 =================

    private List<CheckItem> checkLabTests(RuleContext ctx, LocalDate today) {
        UseType useType = UseType.of(ctx.getUseType());
        AnimalType animal = AnimalType.of(ctx.getAnimalType());
        if (!useType.requiresLabTest() || animal == null) {
            return List.of(CheckItem.pass("LAB_TEST", "实验室检测",
                    "用途为「" + useType.getLabel() + "」，按产地检疫规程以官方兽医临床检查为主，"
                            + "不强制种用/乳用专项实验室检测（目的地另有要求的从其要求）。"));
        }
        List<String> missing = missingTestItems(ctx, today);
        if (missing.isEmpty()) {
            List<TestReport> ok = ctx.getLinkedReports() == null ? List.of() : ctx.getLinkedReports().stream()
                    .filter(r -> "PASS".equals(r.getResult()))
                    .filter(r -> !r.getReportDate().isBefore(today.minusDays(ctx.getTestValidDays())))
                    .toList();
            String reportNos = ok.stream().map(TestReport::getReportNo).reduce((a, b) -> a + "、" + b).orElse("");
            return List.of(CheckItem.pass("LAB_TEST", "种用/乳用检测",
                    useType.getLabel() + " " + animal.getLabel() + " 按简化规程须检测 "
                            + String.join("、", animal.getRequiredTestItems())
                            + "，已关联 " + ok.size() + " 份有效期内（" + ctx.getTestValidDays()
                            + " 天）合格报告" + (reportNos.isBlank() ? "" : "：" + reportNos) + "。"));
        }
        return List.of(CheckItem.block("LAB_TEST", "种用/乳用检测",
                useType.getLabel() + " " + animal.getLabel()
                        + " 须提供 " + ctx.getTestValidDays() + " 天内的合格实验室检测报告，"
                        + "以下项目缺少合格报告或报告已过期/不合格：" + String.join("、", missing) + "。"));
    }

    /** 返回未被有效期内合格报告覆盖的必检项目。 */
    public List<String> missingTestItems(RuleContext ctx, LocalDate today) {
        AnimalType animal = AnimalType.of(ctx.getAnimalType());
        UseType useType = UseType.of(ctx.getUseType());
        if (animal == null || !useType.requiresLabTest()) {
            return List.of();
        }
        List<TestReport> reports = ctx.getLinkedReports() == null ? List.of() : ctx.getLinkedReports();
        List<String> missing = new ArrayList<>();
        for (String item : animal.getRequiredTestItems()) {
            boolean covered = reports.stream()
                    .filter(r -> "PASS".equals(r.getResult()))
                    .filter(r -> r.getReportDate() != null)
                    .filter(r -> !r.getReportDate().isBefore(today.minusDays(ctx.getTestValidDays())))
                    .anyMatch(r -> r.getItemList().contains(item));
            if (!covered) {
                missing.add(item);
            }
        }
        return missing;
    }

    private String requiredItemsText(RuleContext ctx) {
        AnimalType animal = AnimalType.of(ctx.getAnimalType());
        return animal == null ? "规定项目" : String.join("、", animal.getRequiredTestItems());
    }

    // ================= R5 有效期分档 =================

    /** 按运输距离匹配有效期天数：按 minKm 升序，取首个 km <= maxKm（maxKm 为空视为无穷大）的档位。 */
    public int validityDays(double distanceKm, List<ValidityRule> bands) {
        if (bands == null || bands.isEmpty()) {
            // 无规则表时的兜底：每 300 公里增加 1 天，基础 1 天
            return Math.max(1, (int) Math.ceil(distanceKm / 300.0) + 1);
        }
        List<ValidityRule> sorted = bands.stream()
                .sorted(Comparator.comparingDouble(b -> b.getMinKm() == null ? 0 : b.getMinKm()))
                .toList();
        for (ValidityRule band : sorted) {
            double max = band.getMaxKm() == null ? Double.MAX_VALUE : band.getMaxKm();
            if (distanceKm <= max) {
                return band.getValidDays() == null ? 1 : band.getValidDays();
            }
        }
        return sorted.get(sorted.size() - 1).getValidDays();
    }

    public String validityBandLabel(double distanceKm, List<ValidityRule> bands) {
        if (bands == null || bands.isEmpty()) {
            return "默认分档";
        }
        List<ValidityRule> sorted = bands.stream()
                .sorted(Comparator.comparingDouble(b -> b.getMinKm() == null ? 0 : b.getMinKm()))
                .toList();
        for (ValidityRule band : sorted) {
            double max = band.getMaxKm() == null ? Double.MAX_VALUE : band.getMaxKm();
            if (distanceKm <= max) {
                return band.getLabel() == null ? (band.getValidDays() + "天档") : band.getLabel();
            }
        }
        return "最远档";
    }

    // ================= R6 隔离期限 / 落地时限 =================

    /** 跨省调运落地隔离观察天数：种用/乳用 45 天、继续饲养 14 天、屠宰 0 天（进场屠宰）。 */
    public int observationDays(UseType useType, boolean crossProvince, int breedingDairyDays, int feedingDays) {
        if (!crossProvince) {
            return 0;
        }
        if (useType == UseType.BREEDING || useType == UseType.DAIRY) {
            return breedingDairyDays <= 0 ? 45 : breedingDairyDays;
        }
        if (useType == UseType.FEEDING) {
            return feedingDays <= 0 ? 14 : feedingDays;
        }
        return 0;
    }

    /** 落地报告截止时间 = 到达时间 + 规定时限。 */
    public LocalDateTime arrivalDeadline(LocalDateTime arrivalAt, int reportHours) {
        int hours = reportHours <= 0 ? DEFAULT_ARRIVAL_REPORT_HOURS : reportHours;
        return arrivalAt.plusHours(hours);
    }

    // ================= 小工具 =================

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static String nz(String a, String b) {
        return a != null && !a.isBlank() ? a : b;
    }

    private static String stripEndingPunctuation(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("[。；;，,\\s]+$", "");
    }

    private static String animalLabel(String code) {
        AnimalType t = AnimalType.of(code);
        return t == null ? "不限畜种" : t.getLabel();
    }

    private static String useLabel(String code) {
        if (code == null || code.isBlank()) {
            return "不限用途";
        }
        return UseType.of(code).getLabel();
    }

    /** 供配置类在无 QcertProperties 场景使用的便捷重载。 */
    public CheckReport evaluate(RuleContext ctx, QcertProperties props) {
        if (ctx.getTestValidDays() == 0) {
            ctx.setTestValidDays(props.getTestValidDays());
        }
        if (ctx.getObservationDaysBreedingDairy() == 0) {
            ctx.setObservationDaysBreedingDairy(props.getObservationDaysBreedingDairy());
        }
        if (ctx.getObservationDaysFeeding() == 0) {
            ctx.setObservationDaysFeeding(props.getObservationDaysFeeding());
        }
        return evaluate(ctx);
    }
}
