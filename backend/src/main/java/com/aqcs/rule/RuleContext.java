package com.aqcs.rule;

import com.aqcs.entity.BizApplication;
import com.aqcs.entity.Farmer;
import com.aqcs.entity.OfficialVet;
import com.aqcs.entity.QuarantineRecord;
import com.aqcs.entity.TestReport;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 规则评估上下文：一次出证/预检所需的全部事实数据。
 */
@Data
@Builder
public class RuleContext {
    /** 申报单 */
    private BizApplication application;
    /** 养殖户信息（可能为空） */
    private Farmer farmer;
    /** 当前出证兽医 */
    private OfficialVet vet;
    /** 现场检疫记录（可能为空） */
    private QuarantineRecord quarantineRecord;
    /** 检测报告列表（种用/乳用规则使用） */
    private List<TestReport> testReports;
    /** 是否种用/乳用（规则便捷字段） */
    private boolean breedingOrDairy;
    /** 是否跨省调运 */
    private boolean crossProvince;
    /** 预估运输距离(公里)，为空时规则不校验距离 */
    private Integer distanceKm;
}
