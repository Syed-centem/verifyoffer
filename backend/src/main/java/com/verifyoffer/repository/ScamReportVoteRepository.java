package com.verifyoffer.repository;

import com.verifyoffer.entity.ScamReportVote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScamReportVoteRepository extends JpaRepository<ScamReportVote, Long> {
    boolean existsByReportIdAndUserId(Long reportId, Long userId);
}
