package com.aqcs.entity;

import com.aqcs.enums.ArrivalStatus;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("isolation_record")
public class IsolationRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long arrivalId;
    private Long certId;
    private LocalDate beginDate;
    private LocalDate plannedEndDate;
    private LocalDate actualEndDate;
    /** QUALIFIED/UNQUALIFIED，期满填写 */
    private String result;
    private ArrivalStatus status;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
