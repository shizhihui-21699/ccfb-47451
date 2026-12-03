package org.ahsi.qcert.rule;

import lombok.Builder;
import lombok.Data;
import org.ahsi.qcert.master.AccessRule;
import org.ahsi.qcert.master.ValidityRule;
import org.ahsi.qcert.report.TestReport;
import org.ahsi.qcert.zone.EpidemicZone;

import java.time.LocalDateTime;
import java.util.List;

/** 规则引擎输入上下文（由业务服务从实体装配）。 */
@Data
@Builder
public class RuleContext {

    private LocalDateTime now;

    private String originRegionCode;
    private String originProvinceCode;
    private String originProvinceName;

    private String destRegionCode;
    private String destProvinceCode;
    private String destProvinceName;

    /** AnimalType 枚举名。 */
    private String animalType;
    /** UseType 枚举名。 */
    private String useType;

    private Double distanceKm;

    /** 官方兽医现场临床检查结论。 */
    private Boolean clinicalPass;
    private String clinicalNote;

    /** 目的地接收备案/确认号（跨省必填）。 */
    private String destConfirmNo;

    private List<EpidemicZone> zones;
    private List<AccessRule> accessRules;
    private List<TestReport> linkedReports;
    private List<ValidityRule> validityBands;

    private int testValidDays;
    private int observationDaysBreedingDairy;
    private int observationDaysFeeding;
}
