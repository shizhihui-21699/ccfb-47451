package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByCertNo(String certNo);
    List<Certificate> findAllByOrderByIssuedAtDesc();
    List<Certificate> findByParentCertIdOrderBySplitSeqAsc(Long parentCertId);
    List<Certificate> findByRootCertIdOrderBySplitSeqAsc(Long rootCertId);
    List<Certificate> findByStatus(String status);
    long countByStatus(String status);
}
