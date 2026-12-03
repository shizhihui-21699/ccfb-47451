package org.ahsi.qcert.bootstrap;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ahsi.qcert.auth.AuthTokenRepository;
import org.ahsi.qcert.auth.Passwords;
import org.ahsi.qcert.auth.User;
import org.ahsi.qcert.auth.UserRepository;
import org.ahsi.qcert.config.QcertProperties;
import org.ahsi.qcert.master.AccessRule;
import org.ahsi.qcert.master.AccessRuleRepository;
import org.ahsi.qcert.master.Farmer;
import org.ahsi.qcert.master.FarmerRepository;
import org.ahsi.qcert.master.Region;
import org.ahsi.qcert.master.RegionRepository;
import org.ahsi.qcert.master.ValidityRule;
import org.ahsi.qcert.master.ValidityRuleRepository;
import org.ahsi.qcert.quarantine.ArrivalReport;
import org.ahsi.qcert.quarantine.ArrivalReportRepository;
import org.ahsi.qcert.quarantine.CertLog;
import org.ahsi.qcert.quarantine.CertLogRepository;
import org.ahsi.qcert.quarantine.Certificate;
import org.ahsi.qcert.quarantine.CertificateRepository;
import org.ahsi.qcert.quarantine.NumberGenerator;
import org.ahsi.qcert.quarantine.Observation;
import org.ahsi.qcert.quarantine.ObservationLog;
import org.ahsi.qcert.quarantine.ObservationLogRepository;
import org.ahsi.qcert.quarantine.ObservationRepository;
import org.ahsi.qcert.quarantine.QuarantineApplication;
import org.ahsi.qcert.quarantine.ApplicationRepository;
import org.ahsi.qcert.quarantine.SplitRecord;
import org.ahsi.qcert.quarantine.SplitRecordRepository;
import org.ahsi.qcert.quarantine.VehicleChange;
import org.ahsi.qcert.quarantine.VehicleChangeRepository;
import org.ahsi.qcert.report.TestReport;
import org.ahsi.qcert.report.TestReportRepository;
import org.ahsi.qcert.rule.CheckReport;
import org.ahsi.qcert.rule.GeoUtil;
import org.ahsi.qcert.rule.RuleCalculator;
import org.ahsi.qcert.rule.RuleContext;
import org.ahsi.qcert.zone.EpidemicZone;
import org.ahsi.qcert.zone.EpidemicZoneRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 首次启动时写入一套贴近业务的演示数据（日期相对当前时间生成，保证各类预警始终可见）。
 * 已有用户数据时跳过；清空 ./data 目录可重新初始化。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AuthTokenRepository tokenRepository;
    private final RegionRepository regionRepository;
    private final FarmerRepository farmerRepository;
    private final ValidityRuleRepository validityRuleRepository;
    private final AccessRuleRepository accessRuleRepository;
    private final EpidemicZoneRepository zoneRepository;
    private final TestReportRepository testReportRepository;
    private final ApplicationRepository applicationRepository;
    private final CertificateRepository certificateRepository;
    private final VehicleChangeRepository vehicleChangeRepository;
    private final SplitRecordRepository splitRecordRepository;
    private final CertLogRepository certLogRepository;
    private final ArrivalReportRepository arrivalReportRepository;
    private final ObservationRepository observationRepository;
    private final ObservationLogRepository observationLogRepository;
    private final NumberGenerator numberGenerator;
    private final RuleCalculator ruleCalculator;
    private final QcertProperties props;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("检测到已有演示数据，跳过初始化（删除 ./data 目录可重置）");
            return;
        }
        log.info("首次启动，开始初始化产地检疫演示数据...");
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();

        seedUsers(now);
        Map<String, Region> regions = seedRegions();
        Map<String, Farmer> farmers = seedFarmers(now);
        seedValidityRules();
        seedAccessRules(now);
        seedZones(now);
        Map<String, TestReport> reports = seedTestReports(today, now);
        seedBusinessData(now, today, regions, farmers, reports);
        log.info("演示数据初始化完成。登录账号：admin/vet/farmer/receiver，密码均为 123456");
    }

    // ==================== 用户 ====================

    private void seedUsers(LocalDateTime now) {
        createUser("admin", "123456", "周监督", "ADMIN", "莒南县动物卫生监督所", "0539-12345");
        createUser("vet", "123456", "王建国", "VET", "莒南县动物卫生监督所", "13905390001");
        createUser("farmer", "123456", "李长顺", "FARMER", "长顺生猪养殖场", "13805390001");
        createUser("receiver", "123456", "陈海", "RECEIVER", "浦东新区畜禽接收服务站", "13700000001");
    }

    private void createUser(String username, String rawPwd, String realName, String role,
                            String org, String phone) {
        User u = new User();
        u.setUsername(username);
        String salt = Passwords.newSalt();
        u.setSalt(salt);
        u.setPasswordHash(Passwords.hash(rawPwd, salt));
        u.setRealName(realName);
        u.setRole(role);
        u.setOrgName(org);
        u.setPhone(phone);
        u.setEnabled(true);
        u.setCreatedAt(LocalDateTime.now());
        userRepository.save(u);
    }

    // ==================== 区划 ====================

    private Map<String, Region> seedRegions() {
        saveRegion("110000", "北京市", "PROVINCE", null, 116.4074, 39.9042);
        saveRegion("310000", "上海市", "PROVINCE", null, 121.4737, 31.2304);
        saveRegion("320000", "江苏省", "PROVINCE", null, 118.7632, 32.0617);
        saveRegion("330000", "浙江省", "PROVINCE", null, 120.1551, 30.2741);
        saveRegion("370000", "山东省", "PROVINCE", null, 117.0009, 36.6758);
        saveRegion("410000", "河南省", "PROVINCE", null, 113.6254, 34.7466);

        saveRegion("371300", "临沂市", "CITY", "370000", 118.3564, 35.1047);
        saveRegion("371321", "沂南县", "COUNTY", "371300", 118.4687, 35.5475);
        saveRegion("371327", "莒南县", "COUNTY", "371300", 118.8376, 35.1738);
        saveRegion("371312", "河东区", "COUNTY", "371300", 118.4030, 35.0860);
        saveRegion("371327001", "十字路街道", "TOWN", "371327", 118.8420, 35.1720);
        saveRegion("371327101", "大店镇", "TOWN", "371327", 118.6180, 35.3180);
        saveRegion("371327102", "坪上镇", "TOWN", "371327", 119.0520, 35.2230);
        saveRegion("371327103", "板泉镇", "TOWN", "371327", 118.7180, 35.0480);

        saveRegion("320100", "南京市", "CITY", "320000", 118.7969, 32.0603);
        saveRegion("320116", "六合区", "COUNTY", "320100", 118.8420, 32.3420);
        saveRegion("320700", "连云港市", "CITY", "320000", 119.2220, 34.5960);
        saveRegion("320721", "赣榆区", "COUNTY", "320700", 119.1230, 34.9030);
        saveRegion("330400", "嘉兴市", "CITY", "330000", 120.7555, 30.7461);
        saveRegion("330402", "南湖区", "COUNTY", "330400", 120.7620, 30.7330);
        saveRegion("410100", "郑州市", "CITY", "410000", 113.6254, 34.7466);
        saveRegion("110105", "朝阳区", "COUNTY", "110000", 116.4430, 39.9210);

        Map<String, Region> map = new java.util.HashMap<>();
        regionRepository.findAll().forEach(r -> map.put(r.getCode(), r));
        return map;
    }

    private void saveRegion(String code, String name, String level, String parent, Double lng, Double lat) {
        Region r = new Region();
        r.setCode(code);
        r.setName(name);
        r.setLevel(level);
        r.setParentCode(parent);
        r.setLng(lng);
        r.setLat(lat);
        regionRepository.save(r);
    }

    // ==================== 养殖户 ====================

    private Map<String, Farmer> seedFarmers(LocalDateTime now) {
        Map<String, Farmer> map = new java.util.HashMap<>();
        map.put("changshun", saveFarmer("李长顺", "长顺生猪养殖场", "SD-LY-JN-371327-001",
                "李长顺", "13805390001", "371327001", "莒南县十字路街道兴隆村12号", "PIG", now));
        map.put("xiulan", saveFarmer("王秀兰", "秀兰奶牛养殖合作社", "SD-LY-JN-371327-002",
                "王秀兰", "13805390002", "371327103", "莒南县板泉镇东庄村奶牛小区", "CATTLE", now));
        map.put("dashan", saveFarmer("张大山", "大山种羊场", "SD-LY-JN-371327-003",
                "张大山", "13805390003", "371327001", "莒南县十字路街道牧羊岭", "SHEEP", now));
        map.put("mancang", saveFarmer("刘满仓", "满仓生猪养殖场", "SD-LY-JN-371327-004",
                "刘满仓", "13805390004", "371327101", "莒南县大店镇工业园养殖区", "PIG", now));
        map.put("tieniu", saveFarmer("赵铁牛", "铁牛牛业养殖场", "SD-LY-JN-371327-005",
                "赵铁牛", "13805390005", "371327102", "莒南县坪上镇铁牛村", "CATTLE", now));
        return map;
    }

    private Farmer saveFarmer(String name, String farm, String code, String contact, String phone,
                               String region, String address, String types, LocalDateTime now) {
        Farmer f = new Farmer();
        f.setName(name);
        f.setFarmName(farm);
        f.setFarmCode(code);
        f.setContactPerson(contact);
        f.setPhone(phone);
        f.setRegionCode(region);
        f.setAddress(address);
        f.setAnimalTypes(types);
        f.setCreatedAt(now);
        return farmerRepository.save(f);
    }

    // ==================== 规则表 ====================

    private void seedValidityRules() {
        saveBand(0.0, 150.0, 1, "150公里以内 · 有效期1天");
        saveBand(150.0, 400.0, 2, "150–400公里 · 有效期2天");
        saveBand(400.0, 1000.0, 3, "400–1000公里 · 有效期3天");
        saveBand(1000.0, 2000.0, 5, "1000–2000公里 · 有效期5天");
        saveBand(2000.0, null, 7, "2000公里以上 · 有效期7天");
    }

    private void saveBand(Double min, Double max, int days, String label) {
        ValidityRule r = new ValidityRule();
        r.setMinKm(min);
        r.setMaxKm(max);
        r.setValidDays(days);
        r.setLabel(label);
        validityRuleRepository.save(r);
    }

    private void seedAccessRules(LocalDateTime now) {
        saveAccess("310000", "上海市", null, null, "PIG", "SLAUGHTER", "ACCEPT",
                "经上海指定通道入沪，凭证进入定点屠宰场；须随车携带检疫证明与养殖档案。", now);
        saveAccess("310000", "上海市", null, null, "SHEEP", "BREEDING", "TEST_REQUIRED",
                "入沪种羊须提供布鲁氏菌病、口蹄疫有效期内合格检测报告，并提前3天向调入地报备。", now);
        saveAccess("330000", "浙江省", null, null, "CATTLE", "DAIRY", "TEST_REQUIRED",
                "入浙乳用牛须布鲁氏菌病、结核病、口蹄疫检测合格，到达后按规定隔离观察。", now);
        saveAccess("110000", "北京市", null, null, "PIG", "BREEDING", "REJECT",
                "北京市暂停接收外省调运种猪（演示规则，实际以两地最新防控公告为准）。", now);
        saveAccess("320000", "江苏省", null, null, "PIG", "SLAUGHTER", "ACCEPT",
                "江苏接收生猪屠宰调运，经指定通道查验检疫证明后入场。", now);
        saveAccess("410000", "河南省", null, null, "PIG", "SLAUGHTER", "ACCEPT",
                "河南接收生猪屠宰调运，落地后向当地动物卫生监督机构报告。", now);
        saveAccess("320000", "江苏省", null, null, "POULTRY", "SLAUGHTER", "ACCEPT",
                "江苏接收禽只屠宰调运，须来自非疫区并临床检查合格。", now);
    }

    private void saveAccess(String provCode, String provName, String regionCode, String regionName,
                            String animal, String use, String decision, String message, LocalDateTime now) {
        AccessRule r = new AccessRule();
        r.setDestProvinceCode(provCode);
        r.setDestProvinceName(provName);
        r.setDestRegionCode(regionCode);
        r.setDestRegionName(regionName);
        r.setAnimalType(animal);
        r.setUseType(use);
        r.setDecision(decision);
        r.setMessage(message);
        r.setRequireConfirm(true);
        r.setEnabled(true);
        r.setUpdatedAt(now);
        accessRuleRepository.save(r);
    }

    // ==================== 疫区 ====================

    private void seedZones(LocalDateTime now) {
        EpidemicZone z1 = new EpidemicZone();
        z1.setZoneNo("莒防指〔2026〕8号");
        z1.setName("坪上镇口蹄疫疫区");
        z1.setDisease("口蹄疫");
        z1.setRegionCode("371327102");
        z1.setRegionName("莒南县坪上镇");
        z1.setScopeDesc("坪上镇行政区域全域及与疫点相连的3个行政村，封锁范围以封锁令附图为准");
        z1.setMode("LOCK_ALL");
        z1.setTargetAnimalTypes("PIG,CATTLE,SHEEP");
        z1.setStatus("ACTIVE");
        z1.setLockStart(now.minusDays(3).withHour(8).withMinute(0).withSecond(0).withNano(0));
        z1.setLockEnd(now.plusDays(27).withHour(8).withMinute(0).withSecond(0).withNano(0));
        z1.setCreatedAt(now);
        zoneRepository.save(z1);

        EpidemicZone z2 = new EpidemicZone();
        z2.setZoneNo("莒防指〔2026〕7号");
        z2.setName("大店镇非洲猪瘟受威胁区");
        z2.setDisease("非洲猪瘟");
        z2.setRegionCode("371327101");
        z2.setRegionName("莒南县大店镇");
        z2.setScopeDesc("大店镇全域划定为受威胁区（疫区边缘外延约10公里），设置临时消毒检查站");
        z2.setMode("CROSS_ONLY");
        z2.setTargetAnimalTypes("PIG");
        z2.setStatus("ACTIVE");
        z2.setLockStart(now.minusDays(10).withHour(9).withMinute(0).withSecond(0).withNano(0));
        z2.setLockEnd(now.plusDays(20).withHour(9).withMinute(0).withSecond(0).withNano(0));
        z2.setCreatedAt(now);
        zoneRepository.save(z2);

        EpidemicZone z3 = new EpidemicZone();
        z3.setZoneNo("莒政〔2026〕12号解除");
        z3.setName("板泉镇猪瘟疫区（已解除）");
        z3.setDisease("猪瘟");
        z3.setRegionCode("371327103");
        z3.setRegionName("莒南县板泉镇");
        z3.setScopeDesc("板泉镇原疫区范围");
        z3.setMode("LOCK_ALL");
        z3.setTargetAnimalTypes("PIG");
        z3.setStatus("LIFTED");
        z3.setLockStart(now.minusDays(40));
        z3.setLockEnd(now.minusDays(5));
        z3.setLiftedAt(now.minusDays(5));
        z3.setLiftNote("经连续监测与评估验收合格，县政府发布解除封锁令，自解除之日起恢复正常调运。");
        z3.setCreatedAt(now.minusDays(40));
        zoneRepository.save(z3);
    }

    // ==================== 检测报告 ====================

    private Map<String, TestReport> seedTestReports(LocalDate today, LocalDateTime now) {
        Map<String, TestReport> map = new java.util.HashMap<>();
        map.put("sheep", saveReport("JC20261118001", "临沂市动物疫病预防控制中心实验室", "SHEEP",
                List.of("布鲁氏菌病", "口蹄疫"), today.minusDays(16), "PASS", 30, "大山种羊场种羊抽检", now));
        map.put("cow", saveReport("JC20261120002", "临沂市动物疫病预防控制中心实验室", "CATTLE",
                List.of("布鲁氏菌病", "结核病", "口蹄疫"), today.minusDays(14), "PASS", 8, "秀兰奶牛合作社乳用牛", now));
        map.put("pig", saveReport("JC20261012003", "山东省动物疫病预防控制中心", "PIG",
                List.of("非洲猪瘟", "口蹄疫", "猪瘟", "布鲁氏菌病"), today.minusDays(53), "PASS", 20, "长顺养殖场生猪抽检", now));
        map.put("bad", saveReport("JC20260801004", "临沂市动物疫病预防控制中心实验室", "CATTLE",
                List.of("口蹄疫"), today.minusDays(125), "FAIL", 10, "铁牛牛业牛只检测不合格且报告已超有效期", now));
        return map;
    }

    private TestReport saveReport(String no, String lab, String animal, List<String> items,
                                  LocalDate date, String result, int samples, String remark, LocalDateTime now) {
        TestReport r = new TestReport();
        r.setReportNo(no);
        r.setLabName(lab);
        r.setAnimalType(animal);
        r.setItemList(items);
        r.setReportDate(date);
        r.setResult(result);
        r.setSampleCount(samples);
        r.setRemark(remark);
        r.setCreatedAt(now);
        return testReportRepository.save(r);
    }

    // ==================== 业务单据 ====================

    private void seedBusinessData(LocalDateTime now, LocalDate today,
                                  Map<String, Region> regions, Map<String, Farmer> farmers,
                                  Map<String, TestReport> reports) {
        Farmer changshun = farmers.get("changshun");
        Farmer xiulan = farmers.get("xiulan");
        Farmer dashan = farmers.get("dashan");
        Farmer mangcang = farmers.get("mancang");
        Farmer tieniu = farmers.get("tieniu");
        TestReport sheepReport = reports.get("sheep");
        TestReport cowReport = reports.get("cow");

        // ---------- A1：李长顺 生猪120头 屠宰 → 江苏赣榆，已出证 + 按时落地（证明临期） ----------
        QuarantineApplication a1 = buildApp("SB-DEMO-001", changshun, "PIG", 120, "SLAUGHTER",
                "371327001", "十字路街道", "370000", "山东省",
                "320721", "赣榆区", "320000", "江苏省",
                95.0, "公路", "鲁QD8821", "孙师傅", "莒南顺达运输有限公司",
                "JS-LY-2026-1188", now.minusHours(6), now.minusHours(6));
        a1.setStatus("ISSUED");
        a1.setAcceptedAt(now.minusHours(5).minusMinutes(30));
        a1.setAcceptUserName("王建国");
        a1.setInspectedAt(now.minusHours(5));
        a1.setInspectUserName("王建国");
        a1.setClinicalPass(true);
        a1.setClinicalNote("群体精神、采食正常，体温抽检正常，未见疫病症状。");
        applicationRepository.save(a1);

        Certificate c1 = buildCert(a1, "A", numberGenerator.certNo("A", "371327"), 120,
                now.minusHours(6), 1, "鲁QD8821", "孙师傅", "莒南顺达运输有限公司",
                "JS-LY-2026-1188", "VALID", now);
        certificateRepository.save(c1);
        linkCert(a1, c1);
        writeCertLog(c1, "ISSUE", "出具《动物检疫合格证明（动物A）》，数量 120 头，有效期 1 天", "王建国", now.minusHours(6));

        ArrivalReport ar1 = buildArrival(c1, "陈海", "13700000001", "连云港赣榆区定点屠宰场",
                now.minusHours(3), now.minusHours(2), now);
        arrivalReportRepository.save(ar1);
        Observation o1 = buildObservation(ar1, c1, 0, now.toLocalDate().minusDays(0), "连云港赣榆区定点屠宰场", now);
        observationRepository.save(o1);
        writeCertLog(c1, "ARRIVAL", "到达目的地并按时完成落地报告；屠宰用途直接进场，不设隔离观察期", "陈海", now.minusHours(2));

        // ---------- A2：王秀兰 奶牛8头 乳用 → 浙江嘉兴，已出证 + 落地隔离45天（观察中） ----------
        QuarantineApplication a2 = buildApp("SB-DEMO-002", xiulan, "CATTLE", 8, "DAIRY",
                "371327103", "板泉镇", "370000", "山东省",
                "330402", "南湖区", "330000", "浙江省",
                620.0, "公路", "鲁QC6608", "周强", "秀兰合作社自有车辆",
                "ZJ-JX-RY-2026-077", now.minusDays(4), now.minusDays(4));
        a2.setStatus("ISSUED");
        a2.setAcceptedAt(now.minusDays(4).plusHours(1));
        a2.setAcceptUserName("王建国");
        a2.setInspectedAt(now.minusDays(4).plusHours(2));
        a2.setInspectUserName("王建国");
        a2.setClinicalPass(true);
        a2.setClinicalNote("8头奶牛临床检查健康，乳房、体表未见异常。");
        a2.setTestReportIdsCsv(String.valueOf(cowReport.getId()));
        a2.setCheckReport(evaluateSeed(a2, List.of(cowReport), props));
        applicationRepository.save(a2);

        Certificate c2 = buildCert(a2, "A", numberGenerator.certNo("A", "371327"), 8,
                now.minusDays(4).plusHours(2), 3, "鲁QC6608", "周强", "秀兰合作社自有车辆",
                "ZJ-JX-RY-2026-077", "VALID", now);
        certificateRepository.save(c2);
        linkCert(a2, c2);
        writeCertLog(c2, "ISSUE", "出具《动物检疫合格证明（动物A）》，乳用牛 8 头，检测齐全，有效期 3 天", "王建国", now.minusDays(4).plusHours(2));

        ArrivalReport ar2 = buildArrival(c2, "吴敏", "13600000002", "嘉兴南湖区奶牛隔离场",
                now.minusDays(3).plusHours(2), now.minusDays(3).plusHours(4), now);
        arrivalReportRepository.save(ar2);
        Observation o2 = buildObservation(ar2, c2, 45, today.minusDays(3), "嘉兴南湖区奶牛隔离场", now);
        o2.setStatus("OBSERVING");
        observationRepository.save(o2);
        saveObsLog(o2.getId(), today.minusDays(3), "NORMAL", 38.4, "吴敏", "入场隔离，逐头临床检查正常，已建立观察档案。", now.minusDays(3));
        saveObsLog(o2.getId(), today.minusDays(1), "NORMAL", 38.6, "吴敏", "第2次巡查，采食、反刍正常，未见异常。", now.minusDays(1));
        writeCertLog(c2, "ARRIVAL", "到达嘉兴并按时落地报告，启动跨省乳用动物隔离观察 45 天", "吴敏", now.minusDays(3).plusHours(4));

        // ---------- A3：张大山 种羊30只 → 上海浦东，检疫通过待出证（供现场操作演示） ----------
        QuarantineApplication a3 = buildApp("SB-DEMO-003", dashan, "SHEEP", 30, "BREEDING",
                "371327001", "十字路街道", "370000", "山东省",
                "310115", "浦东新区", "310000", "上海市",
                560.0, "公路", "鲁QS2233", "郑师傅", "大山种羊场专车",
                "SH-PD-ZY-2026-0332", now.minusHours(3), now.minusHours(3));
        a3.setStatus("INSPECTED");
        a3.setAcceptedAt(now.minusHours(2));
        a3.setAcceptUserId(1L);
        a3.setAcceptUserName("王建国");
        a3.setInspectedAt(now.minusMinutes(40));
        a3.setInspectUserId(2L);
        a3.setInspectUserName("王建国");
        a3.setClinicalPass(true);
        a3.setClinicalNote("30只种羊精神良好，步履稳健，体温正常，符合种用健康要求。");
        a3.setTestReportIdsCsv(String.valueOf(sheepReport.getId()));
        a3.setCheckReport(evaluateSeed(a3, List.of(sheepReport), props));
        applicationRepository.save(a3);

        // ---------- A4：刘满仓 生猪300头 → 临沂河东区（省内），大店镇受威胁区，已申报待受理 ----------
        QuarantineApplication a4 = buildApp("SB-DEMO-004", mangcang, "PIG", 300, "SLAUGHTER",
                "371327101", "大店镇", "370000", "山东省",
                "371312", "河东区", "370000", "山东省",
                55.0, "公路", "鲁QK9921", "钱师傅", "满仓养殖场车辆",
                null, now.minusHours(1), now.minusHours(1));
        a4.setStatus("SUBMITTED");
        applicationRepository.save(a4);

        // ---------- A5：赵铁牛 肉牛20头 → 南京六合，坪上镇口蹄瘟疫区 + 缺接收号，检疫阻断 ----------
        QuarantineApplication a5 = buildApp("SB-DEMO-005", tieniu, "CATTLE", 20, "SLAUGHTER",
                "371327102", "坪上镇", "370000", "山东省",
                "320116", "六合区", "320000", "江苏省",
                640.0, "公路", "鲁QT7788", "冯师傅", "铁牛牧业运输",
                null, now.minusHours(6), now.minusHours(6));
        a5.setStatus("ACCEPTED");
        a5.setAcceptedAt(now.minusHours(5));
        a5.setAcceptUserName("王建国");
        a5.setInspectedAt(now.minusHours(4));
        a5.setInspectUserName("王建国");
        a5.setClinicalPass(true);
        a5.setClinicalNote("临床检查未见明显异常。");
        a5.setCheckReport(evaluateSeed(a5, List.of(), props));
        applicationRepository.save(a5);

        // ---------- A6：赵铁牛 肉牛15头 → 北京朝阳，疫区封锁，已不予出证（历史） ----------
        QuarantineApplication a6 = buildApp("SB-DEMO-006", tieniu, "CATTLE", 15, "SLAUGHTER",
                "371327102", "坪上镇", "370000", "山东省",
                "110105", "朝阳区", "110000", "北京市",
                660.0, "公路", "鲁QT6655", "冯师傅", "铁牛牧业运输",
                "BJ-CY-2026-090", now.minusDays(9), now.minusDays(9));
        a6.setStatus("REJECTED");
        a6.setAcceptedAt(now.minusDays(9).plusHours(1));
        a6.setAcceptUserName("王建国");
        a6.setInspectedAt(now.minusDays(9).plusHours(2));
        a6.setInspectUserName("王建国");
        a6.setClinicalPass(false);
        a6.setClinicalNote("申报产地处于口蹄瘟疫区封锁范围。");
        a6.setRejectReason("坪上镇为口蹄瘟疫区且在封锁期内，按封锁范围与解除时间限制调出，不予出证。");
        a6.setCheckReport(evaluateSeed(a6, List.of(), props));
        applicationRepository.save(a6);

        // ---------- A7：李长顺 生猪300头 → 沂南（省内B证），已拆出2张分证（120+80），余100 ----------
        QuarantineApplication a7 = buildApp("SB-DEMO-007", changshun, "PIG", 300, "SLAUGHTER",
                "371327001", "十字路街道", "370000", "山东省",
                "371321", "沂南县", "370000", "山东省",
                48.0, "公路", "鲁QD5566", "马军", "莒南顺达运输有限公司",
                null, now.minusDays(1), now.minusDays(1));
        a7.setStatus("ISSUED");
        a7.setAcceptedAt(now.minusDays(1).plusHours(2));
        a7.setAcceptUserName("王建国");
        a7.setInspectedAt(now.minusHours(3));
        a7.setInspectUserName("王建国");
        a7.setClinicalPass(true);
        a7.setClinicalNote("300头生猪临床检查合格，检疫申报数量与养殖档案一致。");
        applicationRepository.save(a7);

        Certificate p7 = buildCert(a7, "B", numberGenerator.certNo("B", "371327"), 300,
                now.minusHours(3), 1, "鲁QD5566", "马军", "莒南顺达运输有限公司",
                null, "PARTIAL_SPLIT", now);
        p7.setSplitOutCount(200);
        certificateRepository.save(p7);
        linkCert(a7, p7);
        writeCertLog(p7, "ISSUE", "出具《动物检疫合格证明（动物B）》，数量 300 头，有效期 1 天", "王建国", now.minusHours(3));

        Certificate ch1 = buildChild(p7, "B", numberGenerator.certNo("B", "371327"), 120, 1,
                now.minusHours(2), 1, "鲁QD7788", "马军", "莒南顺达运输有限公司",
                "371321", "沂南县", now);
        certificateRepository.save(ch1);
        writeCertLog(ch1, "SPLIT_CHILD", "由原证 " + p7.getCertNo() + " 拆分生成 120 头，承运车辆鲁QD7788，目的地沂南县",
                "王建国（拆证）", now.minusHours(2));

        // 分证1 中途换车
        VehicleChange vc = new VehicleChange();
        vc.setCertId(ch1.getId());
        vc.setCertNo(ch1.getCertNo());
        vc.setOldPlate("鲁QD7788");
        vc.setNewPlate("鲁QD9900");
        vc.setDriverName("马军");
        vc.setChangeAt(now.minusHours(1));
        vc.setReason("原承运车辆途中故障，就近换车继续运输，货主与兽医站电话报备");
        vc.setOperatorName("王建国");
        vc.setCreatedAt(now.minusHours(1));
        vehicleChangeRepository.save(vc);
        ch1.setVehiclePlate("鲁QD9900");
        certificateRepository.save(ch1);
        writeCertLog(ch1, "VEHICLE_CHANGE", "中途换车：鲁QD7788 → 鲁QD9900；原因：原车辆故障", "王建国", now.minusHours(1));

        Certificate ch2 = buildChild(p7, "B", numberGenerator.certNo("B", "371327"), 80, 2,
                now.minusHours(2), 1, "鲁QD6677", "冯涛", "个体承运",
                "371312", "河东区", now);
        ch2.setDestProvinceName("山东省");
        ch2.setDistanceKm(39.0);
        certificateRepository.save(ch2);
        writeCertLog(ch2, "SPLIT_CHILD", "由原证 " + p7.getCertNo() + " 拆分生成 80 头，承运车辆鲁QD6677，目的地河东区",
                "王建国（拆证）", now.minusHours(2));

        SplitRecord sr = new SplitRecord();
        sr.setParentCertId(p7.getId());
        sr.setParentCertNo(p7.getCertNo());
        sr.setOperatorName("王建国");
        sr.setSplitAt(now.minusHours(2));
        sr.setItemCount(2);
        sr.setTotalCount(200);
        try {
            sr.setDetailJson(objectMapper.writeValueAsString(List.of(
                    Map.of("certNo", ch1.getCertNo(), "count", 120, "unit", "头",
                            "vehiclePlate", "鲁QD7788", "dest", "山东省沂南县"),
                    Map.of("certNo", ch2.getCertNo(), "count", 80, "unit", "头",
                            "vehiclePlate", "鲁QD6677", "dest", "山东省河东区"))));
        } catch (Exception e) {
            sr.setDetailJson("[]");
        }
        sr.setCreatedAt(now.minusHours(2));
        splitRecordRepository.save(sr);
        writeCertLog(p7, "SPLIT", "分批拆证：拆出 2 张分证共 200 头；原证累计拆出 200/300，剩余可承运 100 头",
                "王建国", now.minusHours(2));

        // ---------- A8：李长顺 生猪80头 → 河南郑州，已出证，落地报告逾期 ----------
        QuarantineApplication a8 = buildApp("SB-DEMO-008", changshun, "PIG", 80, "SLAUGHTER",
                "371327001", "十字路街道", "370000", "山东省",
                "410100", "郑州市", "410000", "河南省",
                520.0, "公路", "鲁QD3344", "许师傅", "莒南顺达运输有限公司",
                "HA-ZZ-2026-0512", now.minusDays(6), now.minusDays(6));
        a8.setStatus("ISSUED");
        a8.setAcceptedAt(now.minusDays(6).plusHours(1));
        a8.setAcceptUserName("王建国");
        a8.setInspectedAt(now.minusDays(6).plusHours(2));
        a8.setInspectUserName("王建国");
        a8.setClinicalPass(true);
        a8.setClinicalNote("80头生猪临床检查合格。");
        applicationRepository.save(a8);

        Certificate c8 = buildCert(a8, "A", numberGenerator.certNo("A", "371327"), 80,
                now.minusDays(6).plusHours(2), 3, "鲁QD3344", "许师傅", "莒南顺达运输有限公司",
                "HA-ZZ-2026-0512", "VALID", now);
        c8.setValidUntil(now.minusDays(3).plusHours(2));
        certificateRepository.save(c8);
        linkCert(a8, c8);
        writeCertLog(c8, "ISSUE", "出具《动物检疫合格证明（动物A）》，数量 80 头，有效期 3 天", "王建国", now.minusDays(6).plusHours(2));

        ArrivalReport ar8 = buildArrival(c8, "赵刚", "13500000003", "郑州某生猪定点屠宰厂",
                now.minusHours(30), now.minusHours(5), now);
        // buildArrival 按 now 计算时限，这里手工校正为逾期 1 小时
        ar8.setDeadlineAt(now.minusHours(6));
        ar8.setOverdue(true);
        ar8.setOverdueHours(1.0);
        arrivalReportRepository.save(ar8);
        Observation o8 = buildObservation(ar8, c8, 0, today.minusDays(1), "郑州某生猪定点屠宰厂", now);
        observationRepository.save(o8);
        writeCertLog(c8, "ARRIVAL", "到达郑州后落地报告逾期 1 小时（时限24小时），已提示监管督办", "赵刚", now.minusHours(5));
    }

    // ==================== 实体构造辅助 ====================

    private QuarantineApplication buildApp(String applyNo, Farmer farmer, String animal, int count, String use,
                                           String oc, String on, String opc, String opn,
                                           String dc, String dn, String dpc, String dpn,
                                           Double distance, String mode, String plate, String driver,
                                           String carrier, String confirmNo,
                                           LocalDateTime createdAt, LocalDateTime updatedAt) {
        QuarantineApplication a = new QuarantineApplication();
        a.setApplyNo(applyNo);
        a.setFarmerId(farmer.getId());
        a.setFarmerName(farmer.getName());
        a.setFarmName(farmer.getFarmName());
        a.setAnimalType(animal);
        a.setAnimalCount(count);
        a.setUnit("PIG".equals(animal) || "CATTLE".equals(animal) ? "头" : "只");
        a.setUseType(use);
        a.setOriginRegionCode(oc);
        a.setOriginRegionName(on);
        a.setOriginProvinceCode(opc);
        a.setOriginProvinceName(opn);
        a.setOriginAddress(farmer.getAddress());
        a.setDestRegionCode(dc);
        a.setDestRegionName(dn);
        a.setDestProvinceCode(dpc);
        a.setDestProvinceName(dpn);
        a.setDistanceKm(distance);
        a.setTransportMode(mode);
        a.setVehiclePlate(plate);
        a.setDriverName(driver);
        a.setCarrierName(carrier);
        a.setDestConfirmNo(confirmNo);
        a.setStatus("SUBMITTED");
        a.setCreatedBy("farmer");
        a.setCreatedAt(createdAt);
        a.setUpdatedAt(updatedAt);
        return a;
    }

    private Certificate buildCert(QuarantineApplication app, String type, String no, int count,
                                   LocalDateTime issuedAt, int days, String plate, String driver,
                                   String carrier, String confirmNo, String status, LocalDateTime now) {
        Certificate c = new Certificate();
        c.setCertNo(no);
        c.setCertType(type);
        c.setApplicationId(app.getId());
        c.setApplyNo(app.getApplyNo());
        c.setFarmerId(app.getFarmerId());
        c.setFarmerName(app.getFarmerName());
        c.setFarmName(app.getFarmName());
        c.setAnimalType(app.getAnimalType());
        c.setAnimalCount(count);
        c.setUnit(app.getUnit());
        c.setUseType(app.getUseType());
        c.setOriginRegionCode(app.getOriginRegionCode());
        c.setOriginRegionName(app.getOriginRegionName());
        c.setOriginProvinceName(app.getOriginProvinceName());
        c.setOriginAddress(app.getOriginAddress());
        c.setDestRegionCode(app.getDestRegionCode());
        c.setDestRegionName(app.getDestRegionName());
        c.setDestProvinceName(app.getDestProvinceName());
        c.setDestAddress(app.getDestAddress());
        c.setDistanceKm(app.getDistanceKm());
        c.setValidityDays(days);
        c.setIssuedAt(issuedAt);
        c.setValidFrom(issuedAt);
        c.setValidUntil(issuedAt.plusDays(days));
        c.setTransportMode(app.getTransportMode());
        c.setVehiclePlate(plate);
        c.setDriverName(driver);
        c.setCarrierName(carrier);
        c.setDestConfirmNo(confirmNo);
        c.setStatus(status);
        c.setSplitOutCount(0);
        c.setIssuedVetId(2L);
        c.setIssuedVetName("王建国");
        c.setQrPayload("QCERT|" + no + "|" + app.getApplyNo() + "|" + count);
        c.setCreatedAt(now);
        return c;
    }

    private Certificate buildChild(Certificate parent, String type, String no, int count, int seq,
                                   LocalDateTime issuedAt, int days, String plate, String driver,
                                   String carrier, String destCode, String destName, LocalDateTime now) {
        Certificate c = new Certificate();
        c.setCertNo(no);
        c.setCertType(type);
        c.setApplicationId(parent.getApplicationId());
        c.setApplyNo(parent.getApplyNo());
        c.setFarmerId(parent.getFarmerId());
        c.setFarmerName(parent.getFarmerName());
        c.setFarmName(parent.getFarmName());
        c.setAnimalType(parent.getAnimalType());
        c.setAnimalCount(count);
        c.setUnit(parent.getUnit());
        c.setUseType(parent.getUseType());
        c.setOriginRegionCode(parent.getOriginRegionCode());
        c.setOriginRegionName(parent.getOriginRegionName());
        c.setOriginProvinceName(parent.getOriginProvinceName());
        c.setOriginAddress(parent.getOriginAddress());
        c.setDestRegionCode(destCode);
        c.setDestRegionName(destName);
        c.setDestProvinceName(parent.getOriginProvinceName());
        c.setDestAddress(parent.getDestAddress());
        c.setDistanceKm(parent.getDistanceKm());
        c.setValidityDays(days);
        c.setIssuedAt(issuedAt);
        c.setValidFrom(issuedAt);
        c.setValidUntil(issuedAt.plusDays(days));
        c.setTransportMode(parent.getTransportMode());
        c.setVehiclePlate(plate);
        c.setDriverName(driver);
        c.setCarrierName(carrier);
        c.setDestConfirmNo(parent.getDestConfirmNo());
        c.setStatus("VALID");
        c.setParentCertId(parent.getId());
        c.setRootCertId(parent.getId());
        c.setSplitSeq(seq);
        c.setSplitOutCount(0);
        c.setIssuedVetId(2L);
        c.setIssuedVetName("王建国（拆证）");
        c.setQrPayload("QCERT|" + no + "|SPLIT-FROM|" + parent.getCertNo());
        c.setCreatedAt(now);
        return c;
    }

    private ArrivalReport buildArrival(Certificate cert, String reporter, String phone, String org,
                                       LocalDateTime arrivalAt, LocalDateTime reportAt, LocalDateTime now) {
        ArrivalReport ar = new ArrivalReport();
        ar.setCertId(cert.getId());
        ar.setCertNo(cert.getCertNo());
        ar.setReporterName(reporter);
        ar.setReporterPhone(phone);
        ar.setReceiveOrg(org);
        ar.setArrivalAt(arrivalAt);
        ar.setReportAt(reportAt);
        ar.setDeadlineAt(ruleCalculator.arrivalDeadline(arrivalAt, props.getArrivalReportHours()));
        boolean overdue = reportAt.isAfter(ar.getDeadlineAt());
        ar.setOverdue(overdue);
        ar.setOverdueHours(overdue
                ? Math.round(java.time.Duration.between(ar.getDeadlineAt(), reportAt).toMinutes() / 60.0 * 10) / 10.0 : 0.0);
        ar.setDestRegionName(cert.getDestProvinceName() + cert.getDestRegionName());
        ar.setCreatedAt(now);
        return ar;
    }

    private Observation buildObservation(ArrivalReport ar, Certificate cert, int days,
                                          LocalDate startDate, String site, LocalDateTime now) {
        Observation o = new Observation();
        o.setArrivalId(ar.getId());
        o.setCertId(cert.getId());
        o.setCertNo(cert.getCertNo());
        o.setAnimalType(cert.getAnimalType());
        o.setAnimalCount(cert.getAnimalCount());
        o.setUseType(cert.getUseType());
        o.setOriginName(cert.getOriginProvinceName() + cert.getOriginRegionName());
        o.setDestName(cert.getDestProvinceName() + cert.getDestRegionName());
        o.setIsolationSite(site);
        o.setStartDate(startDate);
        o.setRequiredDays(days);
        o.setEndDate(startDate.plusDays(days));
        o.setStatus(days == 0 ? "RELEASED" : "OBSERVING");
        if (days == 0) {
            o.setReleasedAt(now);
            o.setReleaseNote("用途为屠宰，调入定点屠宰场凭证屠宰，按规定不设隔离观察期。");
        }
        o.setCreatedAt(now);
        return o;
    }

    private void saveObsLog(Long obsId, LocalDate date, String status, Double temp, String inspector,
                            String note, LocalDateTime now) {
        ObservationLog l = new ObservationLog();
        l.setObservationId(obsId);
        l.setCheckDate(date);
        l.setHealthStatus(status);
        l.setTemperature(temp);
        l.setInspectorName(inspector);
        l.setNote(note);
        l.setCreatedAt(now);
        observationLogRepository.save(l);
    }

    private void linkCert(QuarantineApplication app, Certificate cert) {
        app.setCertId(cert.getId());
        app.setCertNo(cert.getCertNo());
        applicationRepository.save(app);
    }

    private void writeCertLog(Certificate cert, String action, String detail, String operator, LocalDateTime at) {
        CertLog log = new CertLog();
        log.setCertId(cert.getId());
        log.setCertNo(cert.getCertNo());
        log.setAction(action);
        log.setDetail(detail);
        log.setOperatorName(operator);
        log.setCreatedAt(at);
        certLogRepository.save(log);
    }

    /** 种子单据的规则报告（与运行时同一引擎）。 */
    private CheckReport evaluateSeed(QuarantineApplication app, List<TestReport> reports, QcertProperties props) {
        RuleContext ctx = RuleContext.builder()
                .now(LocalDateTime.now())
                .originRegionCode(app.getOriginRegionCode())
                .originProvinceCode(app.getOriginProvinceCode())
                .originProvinceName(app.getOriginProvinceName())
                .destRegionCode(app.getDestRegionCode())
                .destProvinceCode(app.getDestProvinceCode())
                .destProvinceName(app.getDestProvinceName())
                .animalType(app.getAnimalType())
                .useType(app.getUseType())
                .distanceKm(app.getDistanceKm())
                .clinicalPass(app.getClinicalPass())
                .clinicalNote(app.getClinicalNote())
                .destConfirmNo(app.getDestConfirmNo())
                .zones(zoneRepository.findAll())
                .accessRules(accessRuleRepository.findByEnabledTrue())
                .linkedReports(reports)
                .validityBands(validityRuleRepository.findAllByOrderByMinKmAsc())
                .testValidDays(props.getTestValidDays())
                .observationDaysBreedingDairy(props.getObservationDaysBreedingDairy())
                .observationDaysFeeding(props.getObservationDaysFeeding())
                .build();
        return ruleCalculator.evaluate(ctx);
    }
}
