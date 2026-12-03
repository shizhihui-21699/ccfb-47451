package org.ahsi.qcert.master;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegionRepository extends JpaRepository<Region, String> {
    List<Region> findByParentCodeOrderByCode(String parentCode);
    List<Region> findByLevelOrderByCode(String level);
}
