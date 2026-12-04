package com.aqcs.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("official_vet")
public class OfficialVet extends BaseEntity {
    private Long userId;
    private String name;
    /** 官方兽医证号 */
    private String certNo;
    private String orgName;
    private String phone;
}
