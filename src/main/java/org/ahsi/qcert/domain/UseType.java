package org.ahsi.qcert.domain;

import lombok.Getter;

/** 动物用途：决定检测要求、证明类型与落地隔离期限。 */
@Getter
public enum UseType {

    SLAUGHTER("屠宰"),
    BREEDING("种用"),
    DAIRY("乳用"),
    FEEDING("继续饲养");

    private final String label;

    UseType(String label) {
        this.label = label;
    }

    public static UseType of(String code) {
        if (code == null || code.isBlank()) {
            return SLAUGHTER;
        }
        return UseType.valueOf(code.trim().toUpperCase());
    }

    /** 是否适用种用/乳用专项实验室检测要求。 */
    public boolean requiresLabTest() {
        return this == BREEDING || this == DAIRY;
    }
}
