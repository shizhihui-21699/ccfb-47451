package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CertLogRepository extends JpaRepository<CertLog, Long> {
    List<CertLog> findByCertIdOrderByCreatedAtDesc(Long certId);
}
