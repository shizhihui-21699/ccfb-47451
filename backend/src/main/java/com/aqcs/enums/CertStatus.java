package com.aqcs.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 证明状态 */
public enum CertStatus {
    NORMAL("NORMAL"),     // 正常有效
    REVOKED("REVOKED"),   // 已作废
    SPLIT("SPLIT"),       // 已拆分明细(原证)
    EXPIRED("EXPIRED");   // 已过期

    @EnumValue
    private final String code;

    CertStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
