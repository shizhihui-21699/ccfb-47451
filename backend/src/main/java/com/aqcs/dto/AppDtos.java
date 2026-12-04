package com.aqcs.dto;

import com.aqcs.enums.AnimalPurpose;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class AppDtos {

    public record AppCreateRequest(
            @NotNull Long farmerId,
            String farmAddress,
            @NotBlank String originCountyCode,
            String originCountyName,
            @NotBlank String animalCategory,
            @NotNull @Min(1) Integer quantity,
            String unit,
            @NotNull AnimalPurpose purpose,
            String destinationProvince,
            String destinationCity,
            String destinationAddress,
            String transportMode,
            LocalDate expectedShipDate) {
    }

    public record AcceptRequest(@NotBlank String remark) {
    }

    public record RejectRequest(@NotBlank String reason) {
    }

    /** 现场检疫登记请求 */
    public record QuarantineRequest(
            @NotNull Long vetId,
            String quarantinePlace,
            @NotBlank String clinicalResult,
            boolean labRequired,
            @NotBlank String conclusion,
            String checkItems,
            String remark) {
    }

    /** 种用/乳用检测报告登记 */
    public record TestReportRequest(
            @NotBlank String reportNo,
            @NotNull AnimalPurpose animalPurpose,
            String testItems,
            String labName,
            LocalDate reportDate,
            @NotBlank String result,
            String fileNo) {
    }

    /** 出证前规则预检（可带预估距离，不产生证明） */
    public record PrecheckRequest(Integer distanceKm) {
    }
}
