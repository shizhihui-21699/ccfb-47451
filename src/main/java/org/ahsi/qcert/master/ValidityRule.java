package org.ahsi.qcert.master;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 检疫证明有效期距离分档规则（简化：按运输里程核定有效天数）。
 * 匹配规则：按 minKm 升序，取首个 distanceKm <= maxKm（maxKm 为空表示无上限）的档位。
 */
@Getter
@Setter
@Entity
@Table(name = "validity_rule")
public class ValidityRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double minKm;

    /** 上限公里数；null 表示以上不限。 */
    private Double maxKm;

    /** 有效天数。 */
    private Integer validDays;

    private String label;
}
