package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<QuarantineApplication, Long> {
    Optional<QuarantineApplication> findByApplyNo(String applyNo);
    List<QuarantineApplication> findAllByOrderByCreatedAtDesc();
    List<QuarantineApplication> findByStatusOrderByCreatedAtDesc(String status);
    long countByStatus(String status);
}
