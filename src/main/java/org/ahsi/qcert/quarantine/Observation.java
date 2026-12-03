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

/** 落地隔离观察台账（种用/乳用 45 天、继续饲养 14 天；屠宰用途 0 天直接进场）。 */
@Getter
@Setter
@Entity
@Table(name = "observation")
public class Observation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long arrivalId;
    private Long certId;
    @Column(length = 40)
    private String certNo;

    @Column(length = 16)
    private String animalType;
    private Integer animalCount;
    @Column(length = 16)
    private String useType;

    @Column(length = 128)
    private String originName;
    @Column(length = 128)
    private String destName;
    @Column(length = 128)
    private String isolationSite;

    @Column(nullable = false)
    private LocalDate startDate;
    @Column(nullable = false)
    private Integer requiredDays;
    private LocalDate endDate;

    /** OBSERVING / RELEASED。 */
    @Column(nullable = false, length = 16)
    private String status = "OBSERVING";

    private LocalDateTime releasedAt;
    @Column(length = 512)
    private String releaseNote;

    private LocalDateTime createdAt;
}
