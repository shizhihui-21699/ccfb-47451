package org.ahsi.qcert.quarantine;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 分批拆证记录（一次拆证动作的汇总，明细为生成的子证）。 */
@Getter
@Setter
@Entity
@Table(name = "split_record")
public class SplitRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long parentCertId;
    @Column(length = 40)
    private String parentCertNo;

    @Column(length = 32)
    private String operatorName;

    private LocalDateTime splitAt;
    private Integer itemCount;
    private Integer totalCount;

    /** 拆分明细 JSON：[{certNo, count, vehiclePlate, destRegionName}]。 */
    @Column(length = 4096)
    private String detailJson;

    private LocalDateTime createdAt;
}
