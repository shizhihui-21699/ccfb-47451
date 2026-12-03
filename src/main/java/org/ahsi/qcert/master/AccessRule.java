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

/**
 * 跨省调运目的地接收准入规则（简化的"目的地是否接收"核验依据）。
 * 维度可空：destRegionCode/animalType/useType 为空表示该维度不限；
 * 匹配时维度越具体优先级越高。
 */
@Getter
@Setter
@Entity
@Table(name = "access_rule")
public class AccessRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 目的地省级代码（必填）。 */
    @Column(nullable = false, length = 12)
    private String destProvinceCode;

    @Column(nullable = false, length = 32)
    private String destProvinceName;

    /** 目的地县级代码（可空，空=全省规则）。 */
    @Column(length = 12)
    private String destRegionCode;

    @Column(length = 64)
    private String destRegionName;

    /** AnimalType 名，可空。 */
    @Column(length = 16)
    private String animalType;

    /** UseType 名，可空。 */
    @Column(length = 16)
    private String useType;

    /** ACCEPT 接收 / REJECT 不予接收 / TEST_REQUIRED 接收但须附加检测。 */
    @Column(nullable = false, length = 16)
    private String decision;

    @Column(length = 512)
    private String message;

    /** 跨省调运是否必须录入目的地接收备案/确认号。 */
    @Column(nullable = false)
    private Boolean requireConfirm = true;

    @Column(nullable = false)
    private Boolean enabled = true;

    private LocalDateTime updatedAt;
}
