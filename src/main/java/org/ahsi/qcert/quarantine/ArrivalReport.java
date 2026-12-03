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

/** 跨省调运动物到达目的地后的落地报告记录（须在规定时限内报告）。 */
@Getter
@Setter
@Entity
@Table(name = "arrival_report")
public class ArrivalReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long certId;
    @Column(length = 40)
    private String certNo;

    @Column(length = 32)
    private String reporterName;
    @Column(length = 32)
    private String reporterPhone;

    /** 接收单位 / 接收场（屠宰场、养殖场、隔离场）。 */
    @Column(length = 128)
    private String receiveOrg;

    @Column(nullable = false)
    private LocalDateTime arrivalAt;

    /** 实际报告时间（服务端登记时刻）。 */
    @Column(nullable = false)
    private LocalDateTime reportAt;

    /** 时限截止 = arrivalAt + 规定小时数。 */
    @Column(nullable = false)
    private LocalDateTime deadlineAt;

    /** 是否逾期报告。 */
    @Column(nullable = false)
    private Boolean overdue;

    /** 逾期小时数（未逾期为 0）。 */
    private Double overdueHours;

    @Column(length = 64)
    private String destRegionName;

    @Column(length = 256)
    private String remark;

    private LocalDateTime createdAt;
}
