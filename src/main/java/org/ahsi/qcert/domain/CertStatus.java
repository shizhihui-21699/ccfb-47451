package org.ahsi.qcert.domain;

/** 检疫证明状态。EXPIRED 不持久化，由 validUntil 与当前时间动态推导。 */
public enum CertStatus {
    VALID("有效"),
    PARTIAL_SPLIT("部分拆分"),
    SPLIT("已全部分拆"),
    VOID("已作废");

    private final String label;

    CertStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
