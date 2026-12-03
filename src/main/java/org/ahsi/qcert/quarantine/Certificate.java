package org.ahsi.qcert.quarantine;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 《动物检疫合格证明》（动物A/动物B）。拆证产生的子证通过 parentCertId 关联原证。 */
@Getter
@Setter
@Entity
@Table(name = "certificate")
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 证明编号，如 A371327260001 / B371327260001。 */
    @Column(unique = true, nullable = false, length = 40)
    private String certNo;

    /** CertType 枚举名：A / B。 */
    @Column(nullable = false, length = 4)
    private String certType;

    private Long applicationId;
    @Column(length = 32)
    private String applyNo;

    private Long farmerId;
    @Column(length = 128)
    private String farmerName;
    @Column(length = 128)
    private String farmName;

    @Column(nullable = false, length = 16)
    private String animalType;
    @Column(nullable = false)
    private Integer animalCount;
    @Column(length = 8)
    private String unit;
    @Column(nullable = false, length = 16)
    private String useType;

    // ---- 起运地 / 目的地快照 ----
    @Column(length = 12)
    private String originRegionCode;
    @Column(length = 64)
    private String originRegionName;
    @Column(length = 32)
    private String originProvinceName;
    @Column(length = 256)
    private String originAddress;

    @Column(length = 12)
    private String destRegionCode;
    @Column(length = 64)
    private String destRegionName;
    @Column(length = 32)
    private String destProvinceName;
    @Column(length = 256)
    private String destAddress;

    private Double distanceKm;
    private Integer validityDays;

    @Column(nullable = false)
    private LocalDateTime issuedAt;
    @Column(nullable = false)
    private LocalDateTime validFrom;
    @Column(nullable = false)
    private LocalDateTime validUntil;

    // ---- 承运信息（换车时更新当前车牌，变更历史见 VehicleChange） ----
    @Column(length = 16)
    private String transportMode;
    @Column(length = 32)
    private String vehiclePlate;
    @Column(length = 32)
    private String driverName;
    @Column(length = 64)
    private String carrierName;
    @Column(length = 64)
    private String destConfirmNo;

    /** CertStatus 枚举名：VALID / PARTIAL_SPLIT / SPLIT / VOID。 */
    @Column(nullable = false, length = 16)
    private String status = "VALID";

    // ---- 拆证关系 ----
    /** 直接父证 ID（拆出本证的那张证）。 */
    private Long parentCertId;
    /** 根原证 ID。 */
    private Long rootCertId;
    /** 同一批次拆出的序号。 */
    private Integer splitSeq;
    /** 本证已拆出的数量累计（仅父证使用）。 */
    private Integer splitOutCount = 0;

    private Long issuedVetId;
    @Column(length = 32)
    private String issuedVetName;

    /** 二维码核验内容。 */
    @Column(length = 256)
    private String qrPayload;

    @Column(length = 512)
    private String voidReason;
    private LocalDateTime voidedAt;

    private LocalDateTime createdAt;
}
