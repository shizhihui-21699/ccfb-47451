package com.aqcs.entity;

import com.aqcs.enums.QualifiedResult;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("quarantine_record")
public class QuarantineRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applicationId;
    private Long vetId;
    private LocalDateTime quarantineTime;
    private String quarantinePlace;
    /** 临床检查结论：QUALIFIED/UNQUALIFIED */
    private String clinicalResult;
    private Integer labRequired;
    /** 检疫结论：QUALIFIED/UNQUALIFIED */
    private QualifiedResult conclusion;
    private String checkItems;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
