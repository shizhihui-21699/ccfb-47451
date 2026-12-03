package org.ahsi.qcert.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** 实验室检测报告（种用/乳用动物检疫出证的前置材料）。 */
@Getter
@Setter
@Entity
@Table(name = "test_report")
public class TestReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 64)
    private String reportNo;

    /** 检测机构。 */
    @Column(length = 128)
    private String labName;

    /** AnimalType 枚举名。 */
    @Column(nullable = false, length = 16)
    private String animalType;

    /** 检测项目，逗号分隔，如 布鲁氏菌病,结核病,口蹄疫。 */
    @Column(nullable = false, length = 512)
    private String itemsCsv;

    @Column(nullable = false)
    private LocalDate reportDate;

    /** PASS 合格 / FAIL 不合格。 */
    @Column(nullable = false, length = 8)
    private String result;

    private Integer sampleCount;

    @Column(length = 256)
    private String remark;

    private LocalDateTime createdAt;

    public List<String> getItemList() {
        if (itemsCsv == null || itemsCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(itemsCsv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public void setItemList(List<String> items) {
        this.itemsCsv = items == null ? "" : String.join(",", items);
    }
}
