package org.ahsi.qcert.domain;

import lombok.Getter;

/**
 * 检疫证明种类。
 * 动物A：跨省境调运使用；动物B：本省境内调运使用（依据《动物检疫管理办法》配套证章样式简化）。
 */
@Getter
public enum CertType {

    A("动物A", "跨省调运"),
    B("动物B", "省内调运");

    private final String label;
    private final String scope;

    CertType(String label, String scope) {
        this.label = label;
        this.scope = scope;
    }

    public static CertType byCrossProvince(boolean crossProvince) {
        return crossProvince ? A : B;
    }
}
