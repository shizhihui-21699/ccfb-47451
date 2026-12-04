package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 疫区等级 */
public enum AreaLevel {
    EPIDEMIC("EPIDEMIC"),       // 疫区(封锁区)
    THREATENED("THREATENED");   // 受威胁区

    @EnumValue
    private final String code;

    AreaLevel(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
