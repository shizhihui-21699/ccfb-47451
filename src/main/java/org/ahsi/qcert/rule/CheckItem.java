package org.ahsi.qcert.rule;

/** 单条规则校验结果。level：BLOCK 阻断出证 / WARN 风险提示 / PASS 通过 / INFO 告知。 */
public record CheckItem(String code, String name, String level, boolean passed, String message) {

    public static CheckItem block(String code, String name, String message) {
        return new CheckItem(code, name, "BLOCK", false, message);
    }

    public static CheckItem warn(String code, String name, String message) {
        return new CheckItem(code, name, "WARN", true, message);
    }

    public static CheckItem pass(String code, String name, String message) {
        return new CheckItem(code, name, "PASS", true, message);
    }

    public static CheckItem info(String code, String name, String message) {
        return new CheckItem(code, name, "INFO", true, message);
    }
}
