package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ObservationRepository extends JpaRepository<Observation, Long> {
    List<Observation> findAllByOrderByStartDateDesc();
    List<Observation> findByStatusOrderByEndDateAsc(String status);
}
