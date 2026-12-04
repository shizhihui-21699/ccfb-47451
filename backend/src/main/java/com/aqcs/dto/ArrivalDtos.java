package com.aqcs.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ArrivalDtos {

    /** 落地报告 */
    public record ArrivalReportRequest(
            @NotNull Long certId,
            String arrivalAddress,
            @NotBlank String reporter,
            String contact,
            String remark) {
    }

    /** 隔离期满确认（isolationId 由路径变量提供并在控制器合并） */
    public record IsolationFinishRequest(
            Long isolationId,
            @NotBlank String result,
            String remark) {
    }
}
