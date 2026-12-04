package com.aqcs.entity;

import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.AppStatus;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_application")
public class BizApplication extends BaseEntity {
    private String appNo;
    private Long farmerId;
    private String farmAddress;
    private String originCountyCode;
    private String originCountyName;
    private String animalCategory;
    private Integer quantity;
    private String unit;
    private AnimalPurpose purpose;
    private String destinationProvince;
    private String destinationCity;
    private String destinationAddress;
    private String transportMode;
    private LocalDate expectedShipDate;
    private AppStatus status;
    private String rejectReason;
    private Long applicantUserId;
}
