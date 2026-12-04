package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 疫区状态 */
public enum AreaStatus {
    ACTIVE("ACTIVE"),
    LIFTED("LIFTED");

    @EnumValue
    private final String code;

    AreaStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
