package org.ahsi.qcert.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 行政区划（省/市/县/乡镇），带经纬度用于运输距离估算。 */
@Getter
@Setter
@Entity
@Table(name = "region")
public class Region {

    /** 行政区划代码（演示数据使用 6 位县码 + 3 位乡镇码）。 */
    @Id
    @Column(length = 12)
    private String code;

    @Column(nullable = false, length = 64)
    private String name;

    /** PROVINCE / CITY / COUNTY / TOWN */
    @Column(nullable = false, length = 16)
    private String level;

    @Column(length = 12)
    private String parentCode;

    private Double lng;

    private Double lat;
}
