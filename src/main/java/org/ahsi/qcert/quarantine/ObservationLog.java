package org.ahsi.qcert.quarantine;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 隔离观察期间的每日/定期健康检查记录。 */
@Getter
@Setter
@Entity
@Table(name = "observation_log")
public class ObservationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long observationId;

    @Column(nullable = false)
    private LocalDate checkDate;

    /** NORMAL 健康正常 / ABNORMAL 异常。 */
    @Column(nullable = false, length = 16)
    private String healthStatus;

    private Double temperature;

    @Column(length = 32)
    private String inspectorName;

    @Column(length = 512)
    private String note;

    private LocalDateTime createdAt;
}
