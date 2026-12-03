package org.ahsi.qcert.quarantine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SplitRecordRepository extends JpaRepository<SplitRecord, Long> {
    List<SplitRecord> findByParentCertIdOrderBySplitAtDesc(Long parentCertId);
}
