package org.ahsi.qcert.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 养殖户 / 养殖场（检疫申报货主）。 */
@Getter
@Setter
@Entity
@Table(name = "farmer")
public class Farmer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 养殖户姓名或养殖场名称。 */
    @Column(nullable = false, length = 128)
    private String name;

    /** 养殖场名称。 */
    @Column(length = 128)
    private String farmName;

    /** 养殖档案 / 畜禽标识代码。 */
    @Column(length = 64)
    private String farmCode;

    @Column(length = 32)
    private String contactPerson;

    @Column(length = 32)
    private String phone;

    /** 产地所在乡镇/县行政区划代码。 */
    @Column(nullable = false, length = 12)
    private String regionCode;

    @Column(length = 256)
    private String address;

    /** 常养畜种（AnimalType 名，逗号分隔，可空）。 */
    @Column(length = 128)
    private String animalTypes;

    private LocalDateTime createdAt;
}
