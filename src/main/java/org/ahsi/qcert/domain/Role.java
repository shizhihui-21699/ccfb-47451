package org.ahsi.qcert.domain;

/** 系统角色（演示用简化权限）。 */
public enum Role {
    FARMER("养殖户/货主"),
    VET("官方兽医"),
    ADMIN("监督所管理员"),
    RECEIVER("目的地接收方");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
