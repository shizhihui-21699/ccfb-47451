package com.aqcs.config;

import com.aqcs.entity.AcceptancePolicy;
import com.aqcs.entity.EpidemicArea;
import com.aqcs.entity.Farmer;
import com.aqcs.entity.OfficialVet;
import com.aqcs.entity.SysConfig;
import com.aqcs.entity.SysUser;
import com.aqcs.enums.AreaLevel;
import com.aqcs.enums.AreaStatus;
import com.aqcs.mapper.AcceptancePolicyMapper;
import com.aqcs.mapper.EpidemicAreaMapper;
import com.aqcs.mapper.FarmerMapper;
import com.aqcs.mapper.OfficialVetMapper;
import com.aqcs.mapper.SysConfigMapper;
import com.aqcs.mapper.SysUserMapper;
import com.aqcs.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 首次启动种子数据：默认账号、规则参数、演示基础数据。
 * 全部按“表为空才插入”处理，重复启动不产生脏数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysUserMapper userMapper;
    private final OfficialVetMapper vetMapper;
    private final FarmerMapper farmerMapper;
    private final EpidemicAreaMapper areaMapper;
    private final AcceptancePolicyMapper policyMapper;
    private final SysConfigMapper configMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUsers();
        seedConfigs();
        seedVetsAndFarmers();
        seedAreasAndPolicies();
    }

    private void seedUsers() {
        if (userMapper.selectCount(null) > 0) {
            return;
        }
        createUser("admin", "admin123", "系统管理员", "ADMIN", "13800000001");
        createUser("vet", "vet123", "王兽医", "VET", "13800000002");
        createUser("farmer", "farmer123", "养殖户老李", "FARMER", "13800000003");
        log.info("默认账号已创建: admin/admin123, vet/vet123, farmer/farmer123");
    }

    private void createUser(String username, String rawPwd, String realName, String role, String phone) {
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPwd));
        user.setRealName(realName);
        user.setRole(role);
        user.setPhone(phone);
        user.setEnabled(1);
        userMapper.insert(user);
    }

    private void seedConfigs() {
        SysConfigService.DEFAULTS.forEach((key, value) -> {
            if (configMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysConfig>()
                    .eq(SysConfig::getConfigKey, key)) == 0) {
                SysConfig config = new SysConfig();
                config.setConfigKey(key);
                config.setConfigValue(value);
                config.setConfigDesc(descOf(key));
                configMapper.insert(config);
            }
        });
    }

    private String descOf(String key) {
        return switch (key) {
            case "validity.max.days" -> "证明有效期上限(天)";
            case "validity.min.days" -> "证明有效期下限(天)";
            case "validity.km.per.day" -> "每日可运输里程(公里/天)";
            case "arrival.report.hours" -> "落地报告时限(小时)";
            case "isolation.common.days" -> "普通动物隔离观察天数";
            case "isolation.breeding.days" -> "种用动物隔离观察天数";
            case "threatened.area.blocked" -> "受威胁区是否阻断调出(true/false)";
            case "cert.no.prefix.animalA" -> "动物A证编号前缀";
            case "cert.no.prefix.animalB" -> "动物B证编号前缀";
            default -> key;
        };
    }

    private void seedVetsAndFarmers() {
        if (vetMapper.selectCount(null) == 0) {
            OfficialVet vet = new OfficialVet();
            vet.setName("王兽医");
            vet.setCertNo("GFSY20240001");
            vet.setOrgName("县动物卫生监督所");
            vet.setPhone("13800000002");
            vetMapper.insert(vet);
        }
        if (farmerMapper.selectCount(null) == 0) {
            Farmer f1 = new Farmer();
            f1.setName("老李养殖场");
            f1.setIdCard("340123198001011234");
            f1.setPhone("13800000003");
            f1.setAddress("本县幸福镇养殖小区8号");
            f1.setCountyCode("340121");
            f1.setCountyName("示例县长丰县");
            farmerMapper.insert(f1);

            Farmer f2 = new Farmer();
            f2.setName("张庄合作社");
            f2.setPhone("13800000004");
            f2.setAddress("本县张庄镇");
            f2.setCountyCode("340121");
            f2.setCountyName("示例县长丰县");
            farmerMapper.insert(f2);
        }
    }

    private void seedAreasAndPolicies() {
        if (areaMapper.selectCount(null) == 0) {
            EpidemicArea area = new EpidemicArea();
            area.setCountyCode("340122");
            area.setCountyName("示例县肥东县");
            area.setLevel(AreaLevel.EPIDEMIC);
            area.setDiseaseName("口蹄疫");
            area.setBlockScope("全县范围");
            area.setBlockStartTime(LocalDateTime.now().minusDays(10));
            area.setExpectedLiftTime(LocalDateTime.now().plusDays(20));
            area.setStatus(AreaStatus.ACTIVE);
            area.setRemark("演示数据：封锁中，调出应被规则阻断");
            areaMapper.insert(area);

            EpidemicArea threatened = new EpidemicArea();
            threatened.setCountyCode("340123");
            threatened.setCountyName("示例县肥西县");
            threatened.setLevel(AreaLevel.THREATENED);
            threatened.setDiseaseName("口蹄疫");
            threatened.setBlockScope("沿界乡镇");
            threatened.setBlockStartTime(LocalDateTime.now().minusDays(10));
            threatened.setExpectedLiftTime(LocalDateTime.now().plusDays(20));
            threatened.setStatus(AreaStatus.ACTIVE);
            threatened.setRemark("演示数据：受威胁区，默认警示不阻断");
            areaMapper.insert(threatened);
        }
        if (policyMapper.selectCount(null) == 0) {
            AcceptancePolicy allowed = new AcceptancePolicy();
            allowed.setDestProvince("32");
            allowed.setDestCity(null);
            allowed.setAnimalCategory(null);
            allowed.setAllowed(1);
            allowed.setNoticeNo("苏农牧〔演示〕1号");
            allowed.setRequirement("须附检疫证明并提前24小时向目的地报告");
            allowed.setEffective(1);
            policyMapper.insert(allowed);

            AcceptancePolicy blocked = new AcceptancePolicy();
            blocked.setDestProvince("33");
            blocked.setDestCity(null);
            blocked.setAnimalCategory("生猪");
            blocked.setAllowed(0);
            blocked.setNoticeNo("浙农牧〔演示〕2号");
            blocked.setRequirement("暂停省外生猪调入");
            blocked.setEffective(1);
            policyMapper.insert(blocked);
        }
    }
}
