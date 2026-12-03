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

/** 证明全生命周期操作日志（出证/换车/拆证/作废/落地）。 */
@Getter
@Setter
@Entity
@Table(name = "cert_log")
public class CertLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long certId;
    @Column(length = 40)
    private String certNo;

    /** ISSUE / VEHICLE_CHANGE / SPLIT / VOID / ARRIVAL 等。 */
    @Column(length = 24)
    private String action;

    @Column(length = 1024)
    private String detail;

    @Column(length = 32)
    private String operatorName;

    private LocalDateTime createdAt;
}
