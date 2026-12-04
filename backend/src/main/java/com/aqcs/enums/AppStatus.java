package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 申报单状态 */
public enum AppStatus {
    SUBMITTED("SUBMITTED"),       // 已申报待受理
    ACCEPTED("ACCEPTED"),         // 已受理待检疫
    REJECTED("REJECTED"),         // 不予受理
    QUARANTINED("QUARANTINED"),   // 已检疫合格待出证
    CERTIFIED("CERTIFIED"),       // 已出证
    CLOSED("CLOSED");             // 流程终结(不合格/作废)

    @EnumValue
    private final String code;

    AppStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
