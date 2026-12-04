package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 落地报告状态 */
public enum ArrivalStatus {
    REPORTED("REPORTED"),       // 已报告(待确认)
    OVERDUE("OVERDUE"),         // 逾期未报告(系统判定)
    CONFIRMED("CONFIRMED"),     // 已确认进入隔离
    ISOLATING("ISOLATING"),     // 隔离观察中
    COMPLETED("COMPLETED");     // 隔离期满结束

    @EnumValue
    private final String code;

    ArrivalStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
