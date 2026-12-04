package com.aqcs.entity;

import com.aqcs.enums.ArrivalStatus;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("arrival_report")
public class ArrivalReport {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long certId;
    private LocalDateTime reportTime;
    private String arrivalAddress;
    private String reporter;
    private String contact;
    /** 规定报告时限（出证时算好） */
    private LocalDateTime deadline;
    private Integer overdue;
    private ArrivalStatus status;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
