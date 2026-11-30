package com.verifyoffer.repository;

import com.verifyoffer.entity.ReportStatus;
import com.verifyoffer.entity.ScamReport;
import com.verifyoffer.entity.ScamType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ScamReportRepository extends JpaRepository<ScamReport, Long> {
    Optional<ScamReport> findByEvidenceHash(String evidenceHash);
    List<ScamReport> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<ScamReport> findByStatusOrderByCreatedAtDesc(ReportStatus status);
    List<ScamReport> findAllByOrderByUpvotesDescCreatedAtDesc();
    List<ScamReport> findByTargetDomainIgnoreCaseAndStatus(String targetDomain, ReportStatus status);
    List<ScamReport> findByTargetDomainIgnoreCase(String targetDomain);
    long countByStatus(ReportStatus status);

    @Query("""
            SELECT s FROM ScamReport s
            WHERE (:q IS NULL OR :q = '' OR
                   LOWER(s.targetDomain) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(s.recruiterContact) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(s.description) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:scamType IS NULL OR s.scamType = :scamType)
              AND (:status IS NULL OR s.status = :status)
            ORDER BY s.upvotes DESC, s.createdAt DESC
            """)
    List<ScamReport> searchReports(@Param("q") String q,
                                   @Param("scamType") ScamType scamType,
                                   @Param("status") ReportStatus status);
}
