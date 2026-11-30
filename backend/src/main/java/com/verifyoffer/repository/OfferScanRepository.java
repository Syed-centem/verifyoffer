package com.verifyoffer.repository;

import com.verifyoffer.entity.OfferScan;
import com.verifyoffer.entity.Verdict;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OfferScanRepository extends JpaRepository<OfferScan, Long> {
    List<OfferScan> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<OfferScan> findTop20ByOrderByCreatedAtDesc();
    long countByVerdict(Verdict verdict);
    long countByUserId(Long userId);
}
