package org.ahsi.qcert.domain;

import lombok.Getter;

import java.util.List;

/** 动物畜种。requiredTestItems 为种用/乳用动物按简化规程要求的实验室检测项目。 */
@Getter
public enum AnimalType {

    PIG("猪", "头", List.of("非洲猪瘟", "口蹄疫", "猪瘟", "布鲁氏菌病")),
    CATTLE("牛", "头", List.of("布鲁氏菌病", "结核病", "口蹄疫")),
    SHEEP("羊", "只", List.of("布鲁氏菌病", "口蹄疫")),
    POULTRY("禽", "只", List.of("禽流感", "新城疫"));

    private final String label;
    private final String unit;
    private final List<String> requiredTestItems;

    AnimalType(String label, String unit, List<String> requiredTestItems) {
        this.label = label;
        this.unit = unit;
        this.requiredTestItems = requiredTestItems;
    }

    public static AnimalType of(String code) {
        if (code == null) {
            return null;
        }
        return AnimalType.valueOf(code.trim().toUpperCase());
    }
}
