package org.ahsi.qcert.rule;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 一次检疫规则校验的完整报告，可序列化持久化到申报单。 */
@Data
public class CheckReport {

    private List<CheckItem> items = new ArrayList<>();

    /** 是否存在 BLOCK 项。 */
    private boolean passed;

    /** 建议证明种类：A / B。 */
    private String certType;

    private boolean crossProvince;

    private double distanceKm;

    /** 按距离分档核定的有效期天数。 */
    private int validityDays;

    /** 按当前时间预览的有效期截止时间。 */
    private LocalDateTime validUntilPreview;

    /** 落地后建议/要求的隔离观察天数（0 表示不设隔离期，如屠宰调入定点场）。 */
    private int observationDays;

    private String summary;
}
