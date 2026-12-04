package com.aqcs.entity;

import com.aqcs.enums.AnimalPurpose;
import com.aqcs.enums.QualifiedResult;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("test_report")
public class TestReport {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applicationId;
    private String reportNo;
    /** 对应动物用途：BREEDING/DAIRY */
    private AnimalPurpose animalPurpose;
    private String testItems;
    private String labName;
    private LocalDate reportDate;
    private QualifiedResult result;
    private String fileNo;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
