package com.aqcs.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("acceptance_policy")
public class AcceptancePolicy extends BaseEntity {
    private String destProvince;
    /** 为空表示全省通用 */
    private String destCity;
    /** 为空表示所有动物种类 */
    private String animalCategory;
    private Integer allowed;
    private String noticeNo;
    private String requirement;
    private Integer effective;
    private String remark;
}
