package com.verifyoffer.service;

import com.verifyoffer.dto.AdminAnalyticsResponse;
import com.verifyoffer.dto.ScamReportResponse;
import com.verifyoffer.dto.VerifyCompanyRequest;
import com.verifyoffer.engine.OfferForensicEngine;
import com.verifyoffer.entity.*;
import com.verifyoffer.exception.ResourceNotFoundException;
import com.verifyoffer.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final OfferScanRepository offerScanRepository;
    private final ScamReportRepository scamReportRepository;
    private final VerifiedCompanyRepository verifiedCompanyRepository;
    private final GhostJobLogRepository ghostJobLogRepository;
    private final CrowdIntelligenceService crowdIntelligenceService;
    private final OfferForensicEngine forensicEngine;

    public AdminAnalyticsResponse getDashboardAnalytics() {
        List<ScamReport> allReports = scamReportRepository.findAll();
        Map<String, Long> scamsByType = new LinkedHashMap<>();
        for (ScamType type : ScamType.values()) {
            long count = allReports.stream().filter(r -> r.getScamType() == type).count();
            scamsByType.put(type.name(), count);
        }

        List<ScamReport> pendingQueue = scamReportRepository.findByStatusOrderByCreatedAtDesc(ReportStatus.PENDING);

        return AdminAnalyticsResponse.builder()
                .totalUsers(userRepository.count())
                .totalScans(offerScanRepository.count())
                .highRiskScans(offerScanRepository.countByVerdict(Verdict.HIGH_RISK_SCAM))
                .suspiciousScans(offerScanRepository.countByVerdict(Verdict.SUSPICIOUS_REVIEW_NEEDED))
                .verifiedScans(offerScanRepository.countByVerdict(Verdict.VERIFIED_LEGITIMATE))
                .totalReports(allReports.size())
                .pendingReports(scamReportRepository.countByStatus(ReportStatus.PENDING))
                .verifiedScamReports(scamReportRepository.countByStatus(ReportStatus.VERIFIED_SCAM))
                .verifiedCompaniesCount(verifiedCompanyRepository.findByIsVerifiedTrue().size())
                .totalGhostLogs(ghostJobLogRepository.count())
                .scamsByType(scamsByType)
                .moderationQueue(crowdIntelligenceService.mapToResponses(pendingQueue, null))
                .build();
    }

    @Transactional
    public ScamReportResponse moderateReport(Long reportId, ReportStatus newStatus) {
        ScamReport report = scamReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Scam report not found: " + reportId));

        report.setStatus(newStatus);
        ScamReport saved = scamReportRepository.save(report);

        // Adjust reporter trust score based on moderator decision
        userRepository.findById(report.getUserId()).ifPresent(reporter -> {
            if (newStatus == ReportStatus.VERIFIED_SCAM) {
                reporter.setTrustScore(reporter.getTrustScore() + 15);
            } else if (newStatus == ReportStatus.REJECTED) {
                reporter.setTrustScore(Math.max(0, reporter.getTrustScore() - 10));
            }
            userRepository.save(reporter);
        });

        if (newStatus == ReportStatus.VERIFIED_SCAM) {
            verifiedCompanyRepository.findByOfficialDomainIgnoreCase(report.getTargetDomain())
                    .ifPresent(c -> {
                        c.setCommunityFlagged(true);
                        verifiedCompanyRepository.save(c);
                    });
        }

        return crowdIntelligenceService.toResponse(saved, null);
    }

    @Transactional
    public VerifiedCompany whitelistCompany(VerifyCompanyRequest request) {
        String domain = forensicEngine.normalizeDomain(request.getOfficialDomain());
        VerifiedCompany company = verifiedCompanyRepository.findByOfficialDomainIgnoreCase(domain)
                .orElseGet(VerifiedCompany::new);

        company.setCompanyName(request.getCompanyName().trim());
        company.setOfficialDomain(domain);
        company.setCinNumber(request.getCinNumber() != null ? request.getCinNumber().trim() : null);
        company.setIndustry(request.getIndustry() != null ? request.getIndustry().trim() : "Technology");
        company.setIsVerified(true);
        company.setCommunityFlagged(false);

        return verifiedCompanyRepository.save(company);
    }
}
