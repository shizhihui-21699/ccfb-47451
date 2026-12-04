package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 检疫证明类型：动物A=跨省，动物B=省内 */
public enum CertType {
    ANIMAL_A("ANIMAL_A"),
    ANIMAL_B("ANIMAL_B");

    @EnumValue
    private final String code;

    CertType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
