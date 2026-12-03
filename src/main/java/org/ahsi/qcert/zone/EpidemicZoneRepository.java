package org.ahsi.qcert.zone;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EpidemicZoneRepository extends JpaRepository<EpidemicZone, Long> {
    List<EpidemicZone> findAllByOrderByLockStartDesc();
    List<EpidemicZone> findByStatus(String status);
}
