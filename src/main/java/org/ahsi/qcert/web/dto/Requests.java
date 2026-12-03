package org.ahsi.qcert.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 各接口请求体集合（紧凑放置）。 */
public final class Requests {

    private Requests() {
    }

    public record ApplicationCreate(
            @NotNull Long farmerId,
            @NotBlank String animalType,
            @NotNull @Min(1) Integer animalCount,
            @NotBlank String useType,
            @NotBlank String originRegionCode,
            @NotBlank String destRegionCode,
            Double distanceKm,
            String transportMode,
            String vehiclePlate,
            String driverName,
            String carrierName,
            String destConfirmNo,
            String destAddress,
            LocalDateTime plannedDepartAt,
            String applyRemark) {
    }

    public record InspectRequest(
            @NotNull Boolean clinicalPass,
            String clinicalNote,
            List<Long> testReportIds) {
    }

    public record RejectRequest(@NotBlank String reason) {
    }

    public record VehicleChangeRequest(
            @NotBlank String newPlate,
            String driverName,
            @NotBlank String reason,
            LocalDateTime changeAt) {
    }

    public record SplitItemRequest(
            @NotNull @Min(1) Integer count,
            String vehiclePlate,
            String driverName,
            String carrierName,
            String transportMode,
            String destRegionCode,
            String destRegionName,
            String destProvinceCode,
            String destProvinceName,
            String destAddress,
            Double distanceKm) {
    }

    public record SplitRequest(@NotEmpty @Valid List<SplitItemRequest> items) {
    }

    public record VoidCertRequest(@NotBlank String reason) {
    }

    public record ArrivalRequest(
            @NotNull Long certId,
            @NotNull LocalDateTime arrivalAt,
            @NotBlank String reporterName,
            String reporterPhone,
            String receiveOrg,
            String remark) {
    }

    public record ObsLogRequest(
            @NotNull LocalDate checkDate,
            @NotBlank String healthStatus,
            Double temperature,
            String note) {
    }

    public record ReleaseRequest(String note) {
    }

    public record ZoneRequest(
            String zoneNo,
            @NotBlank String name,
            String disease,
            @NotBlank String regionCode,
            String regionName,
            String scopeDesc,
            @NotBlank String mode,
            String targetAnimalTypes,
            @NotNull LocalDateTime lockStart,
            LocalDateTime lockEnd) {
    }

    public record ZoneLiftRequest(@NotBlank String note) {
    }

    public record AccessRuleRequest(
            @NotBlank String destProvinceCode,
            @NotBlank String destProvinceName,
            String destRegionCode,
            String destRegionName,
            String animalType,
            String useType,
            @NotBlank String decision,
            String message,
            Boolean requireConfirm,
            Boolean enabled) {
    }

    public record TestReportRequest(
            @NotBlank String reportNo,
            String labName,
            @NotBlank String animalType,
            @NotEmpty List<String> items,
            @NotNull LocalDate reportDate,
            @NotBlank String result,
            Integer sampleCount,
            String remark) {
    }

    public record FarmerRequest(
            @NotBlank String name,
            String farmName,
            String farmCode,
            String contactPerson,
            String phone,
            @NotBlank String regionCode,
            String address,
            String animalTypes) {
    }

    public record AccessCheckRequest(
            String originRegionCode,
            @NotBlank String destProvinceCode,
            String destRegionCode,
            String destProvinceName,
            @NotBlank String animalType,
            @NotBlank String useType,
            String destConfirmNo) {
    }
}
