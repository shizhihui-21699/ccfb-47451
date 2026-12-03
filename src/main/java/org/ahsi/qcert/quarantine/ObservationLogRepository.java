package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ObservationLogRepository extends JpaRepository<ObservationLog, Long> {
    List<ObservationLog> findByObservationIdOrderByCheckDateDesc(Long observationId);
}
