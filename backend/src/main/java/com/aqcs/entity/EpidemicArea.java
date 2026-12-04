package com.aqcs.entity;

import com.aqcs.enums.AreaLevel;
import com.aqcs.enums.AreaStatus;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("epidemic_area")
public class EpidemicArea extends BaseEntity {
    private String countyCode;
    private String countyName;
    private AreaLevel level;
    private String diseaseName;
    /** 封锁范围描述 */
    private String blockScope;
    private LocalDateTime blockStartTime;
    /** 预计解除时间，未解除时作为放行判断依据 */
    private LocalDateTime expectedLiftTime;
    private LocalDateTime actualLiftTime;
    private AreaStatus status;
    private String remark;
}
