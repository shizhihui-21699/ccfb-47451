package com.aqcs.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("farmer")
public class Farmer extends BaseEntity {
    private String name;
    private String idCard;
    private String phone;
    private String address;
    private String countyCode;
    private String countyName;
}
