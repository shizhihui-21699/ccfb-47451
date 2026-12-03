package org.ahsi.qcert.master;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccessRuleRepository extends JpaRepository<AccessRule, Long> {
    List<AccessRule> findByEnabledTrue();
    List<AccessRule> findAllByOrderByUpdatedAtDesc();
}
