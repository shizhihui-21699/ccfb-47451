package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 检测结果/检疫结论 */
public enum QualifiedResult {
    QUALIFIED("QUALIFIED"),
    UNQUALIFIED("UNQUALIFIED");

    @EnumValue
    private final String code;

    QualifiedResult(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
