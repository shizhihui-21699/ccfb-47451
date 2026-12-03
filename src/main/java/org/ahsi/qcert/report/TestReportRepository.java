package org.ahsi.qcert.report;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestReportRepository extends JpaRepository<TestReport, Long> {
    List<TestReport> findAllByOrderByReportDateDesc();
}
