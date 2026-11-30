package com.verifyoffer.repository;

import com.verifyoffer.entity.GhostJobLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GhostJobLogRepository extends JpaRepository<GhostJobLog, Long> {
    List<GhostJobLog> findAllByOrderByCreatedAtDesc();
    List<GhostJobLog> findByCompanyNameIgnoreCase(String companyName);
    List<GhostJobLog> findByUserIdOrderByCreatedAtDesc(Long userId);
}
