package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehicleChangeRepository extends JpaRepository<VehicleChange, Long> {
    List<VehicleChange> findByCertIdOrderByChangeAtDesc(Long certId);
}
