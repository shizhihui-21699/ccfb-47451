package org.ahsi.qcert.quarantine;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.ahsi.qcert.rule.CheckReport;
import org.ahsi.qcert.rule.CheckReportConverter;

import java.time.LocalDateTime;

/** 产地检疫申报单（养殖户申报出栏 → 受理 → 现场检疫 → 出证的主线单据）。 */
@Getter
@Setter
@Entity
@Table(name = "quarantine_application")
public class QuarantineApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 申报号，如 SB202612040001。 */
    @Column(unique = true, nullable = false, length = 32)
    private String applyNo;

    private Long farmerId;
    @Column(length = 128)
    private String farmerName;
    @Column(length = 128)
    private String farmName;

    /** AnimalType 名。 */
    @Column(nullable = false, length = 16)
    private String animalType;

    @Column(nullable = false)
    private Integer animalCount;

    /** 计量单位（头/只），冗余自畜种。 */
    @Column(length = 8)
    private String unit;

    /** UseType 名。 */
    @Column(nullable = false, length = 16)
    private String useType;

    // ---- 产地 ----
    @Column(nullable = false, length = 12)
    private String originRegionCode;
    @Column(length = 64)
    private String originRegionName;
    @Column(length = 12)
    private String originProvinceCode;
    @Column(length = 32)
    private String originProvinceName;
    @Column(length = 256)
    private String originAddress;

    // ---- 目的地 ----
    @Column(nullable = false, length = 12)
    private String destRegionCode;
    @Column(length = 64)
    private String destRegionName;
    @Column(length = 12)
    private String destProvinceCode;
    @Column(length = 32)
    private String destProvinceName;
    @Column(length = 256)
    private String destAddress;

    private Double distanceKm;

    // ---- 运输与车辆 ----
    @Column(length = 16)
    private String transportMode;
    @Column(length = 32)
    private String vehiclePlate;
    @Column(length = 32)
    private String driverName;
    @Column(length = 64)
    private String carrierName;

    /** 目的地接收备案/确认号（跨省）。 */
    @Column(length = 64)
    private String destConfirmNo;

    private LocalDateTime plannedDepartAt;

    /** AppStatus 枚举名。 */
    @Column(nullable = false, length = 16)
    private String status;

    @Column(length = 512)
    private String applyRemark;

    // ---- 受理 ----
    private Long acceptUserId;
    @Column(length = 32)
    private String acceptUserName;
    private LocalDateTime acceptedAt;

    // ---- 现场检疫 ----
    private Long inspectUserId;
    @Column(length = 32)
    private String inspectUserName;
    private LocalDateTime inspectedAt;
    private Boolean clinicalPass;
    @Column(length = 512)
    private String clinicalNote;

    /** 关联检测报告 ID，逗号分隔。 */
    @Column(length = 512)
    private String testReportIdsCsv;

    /** 最近一次规则校验报告。 */
    @Convert(converter = CheckReportConverter.class)
    @Column(length = 8192)
    private CheckReport checkReport;

    @Column(length = 512)
    private String rejectReason;

    // ---- 出证后回写 ----
    private Long certId;
    @Column(length = 40)
    private String certNo;

    @Column(length = 64)
    private String createdBy;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
