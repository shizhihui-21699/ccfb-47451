package org.ahsi.qcert.domain;

import lombok.Getter;

/** 疫区管控限制模式（按封锁范围与解除时间控制调出）。 */
@Getter
public enum ZoneMode {

    LOCK_ALL("疫区封锁", "封锁期间禁止封锁范围内易感动物调出"),
    CROSS_ONLY("受威胁区管控", "管控期间禁止跨省调出，省内凭检疫证明调出");

    private final String label;
    private final String description;

    ZoneMode(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
