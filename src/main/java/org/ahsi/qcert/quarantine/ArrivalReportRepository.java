package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArrivalReportRepository extends JpaRepository<ArrivalReport, Long> {
    Optional<ArrivalReport> findByCertId(Long certId);
    List<ArrivalReport> findAllByOrderByReportAtDesc();
    List<ArrivalReport> findByOverdueTrue();
}
