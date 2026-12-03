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

/** 中途换车登记：证明本身继续有效，车辆信息变更留痕。 */
@Getter
@Setter
@Entity
@Table(name = "vehicle_change")
public class VehicleChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long certId;
    @Column(length = 40)
    private String certNo;

    @Column(length = 32)
    private String oldPlate;
    @Column(length = 32)
    private String newPlate;
    @Column(length = 32)
    private String driverName;

    private LocalDateTime changeAt;
    @Column(length = 256)
    private String reason;
    @Column(length = 32)
    private String operatorName;

    private LocalDateTime createdAt;
}
