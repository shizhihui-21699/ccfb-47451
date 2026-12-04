package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 动物用途 */
public enum AnimalPurpose {
    COMMON("COMMON"),       // 普通(商品用)
    BREEDING("BREEDING"),   // 种用
    DAIRY("DAIRY");         // 乳用

    @EnumValue
    private final String code;

    AnimalPurpose(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
