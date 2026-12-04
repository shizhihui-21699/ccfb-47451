package com.aqcs.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class CertDtos {

    /** 首次出证 */
    public record IssueRequest(
            @NotNull Long applicationId,
            @NotNull Long vetId,
            @NotNull @Min(1) Integer distanceKm,
            String carrier,
            String vehicleNo) {
    }

    /** 中途换车/分批拆分出证：一笔拆出多张小证，数量之和须等于原证剩余数量 */
    public record SplitItem(
            @NotNull @Min(1) Integer quantity,
            String vehicleNo,
            String carrier,
            String destinationAddress) {
    }

    public record SplitRequest(
            @NotNull Long sourceCertId,
            @NotNull @Min(1) Integer distanceKm,
            @NotNull java.util.List<@NotNull SplitItem> items) {
    }

    public record RevokeRequest(String reason) {
    }
}
