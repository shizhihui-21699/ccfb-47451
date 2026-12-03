package org.ahsi.qcert.master;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ValidityRuleRepository extends JpaRepository<ValidityRule, Long> {
    List<ValidityRule> findAllByOrderByMinKmAsc();
}
