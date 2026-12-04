package com.aqcs.entity;

import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.CertStatus;
import com.aqcs.enums.CertType;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("animal_cert")
public class AnimalCert extends BaseEntity {
    private String certNo;
    private CertType certType;
    private Long applicationId;
    /** 拆分来源证明，首次出证为空 */
    private Long sourceCertId;
    private Long farmerId;
    private String originCountyCode;
    private String destinationProvince;
    private String destinationCity;
    private String destinationAddress;
    private String animalCategory;
    private Integer quantity;
    private String unit;
    private AnimalPurpose purpose;
    private String transportMode;
    private String carrier;
    private String vehicleNo;
    private Long issueVetId;
    private LocalDateTime issueTime;
    private LocalDateTime validFrom;
    private LocalDateTime validUntil;
    private Integer distanceKm;
    private CertStatus status;
    private String revokeReason;
}
