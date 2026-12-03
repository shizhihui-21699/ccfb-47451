package org.ahsi.qcert.domain;

/** 申报单状态机：
 * SUBMITTED 已申报 → ACCEPTED 已受理 → INSPECTED 现场检疫合格待出证 → ISSUED 已出证；
 * 检疫不合格/规则阻断 → REJECTED 不予出证；货主可 CANCELLED 撤销。 */
public enum AppStatus {
    SUBMITTED("已申报"),
    ACCEPTED("已受理"),
    INSPECTED("检疫合格待出证"),
    ISSUED("已出证"),
    REJECTED("不予出证"),
    CANCELLED("已撤销");

    private final String label;

    AppStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
