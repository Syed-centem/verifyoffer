package com.verifyoffer.service;

import com.verifyoffer.dto.ScamReportRequest;
import com.verifyoffer.dto.ScamReportResponse;
import com.verifyoffer.engine.OfferForensicEngine;
import com.verifyoffer.entity.*;
import com.verifyoffer.exception.BadRequestException;
import com.verifyoffer.exception.ResourceNotFoundException;
import com.verifyoffer.repository.ScamReportRepository;
import com.verifyoffer.repository.ScamReportVoteRepository;
import com.verifyoffer.repository.UserRepository;
import com.verifyoffer.repository.VerifiedCompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CrowdIntelligenceService {

    private static final int CONSENSUS_MIN_REPORTS = 3;
    private static final int CONSENSUS_MIN_WEIGHT = 150;

    private final ScamReportRepository scamReportRepository;
    private final ScamReportVoteRepository voteRepository;
    private final UserRepository userRepository;
    private final VerifiedCompanyRepository verifiedCompanyRepository;
    private final OfferForensicEngine forensicEngine;
    private final AuthService authService;

    @Transactional
    public ScamReportResponse submitReport(ScamReportRequest request, Authentication authentication) {
        User reporter = authService.getCurrentUser(authentication);
        Long reporterId = reporter != null ? reporter.getId() : 0L;

        String normalizedDomain = normalizeTarget(request.getTargetDomain());
        String evidenceSource = String.join("|",
                normalizedDomain,
                request.getRecruiterContact().trim().toLowerCase(),
                request.getScamType().name(),
                request.getRedactedEvidenceText() != null && !request.getRedactedEvidenceText().isBlank()
                        ? request.getRedactedEvidenceText().trim()
                        : request.getDescription().trim()
        );
        String evidenceHash = forensicEngine.computeSha256(evidenceSource);

        // SHA-256 Deduplication: increment reportCount instead of flooding database
        Optional<ScamReport> existingOpt = scamReportRepository.findByEvidenceHash(evidenceHash);
        if (existingOpt.isPresent()) {
            ScamReport existing = existingOpt.get();
            existing.setReportCount(existing.getReportCount() + 1);
            if (reporter != null && !voteRepository.existsByReportIdAndUserId(existing.getId(), reporter.getId())) {
                existing.setUpvotes(existing.getUpvotes() + 1);
                voteRepository.save(ScamReportVote.builder()
                        .reportId(existing.getId())
                        .userId(reporter.getId())
                        .build());
            }
            ScamReport saved = scamReportRepository.save(existing);
            evaluateConsensusForDomain(normalizedDomain);
            return toResponse(saved, reporter != null ? reporter.getId() : null);
        }

        ReportStatus initialStatus = reporter != null && (reporter.getRole() == Role.ADMIN || reporter.getRole() == Role.VERIFIED_REVIEWER)
                ? ReportStatus.VERIFIED_SCAM
                : ReportStatus.PENDING;

        ScamReport report = ScamReport.builder()
                .userId(reporterId)
                .targetDomain(normalizedDomain)
                .recruiterContact(request.getRecruiterContact().trim())
                .scamType(request.getScamType())
                .description(request.getDescription().trim())
                .evidenceHash(evidenceHash)
                .upvotes(1)
                .reportCount(1)
                .status(initialStatus)
                .build();

        ScamReport saved = scamReportRepository.save(report);

        if (reporter != null) {
            voteRepository.save(ScamReportVote.builder()
                    .reportId(saved.getId())
                    .userId(reporter.getId())
                    .build());

            // Reward trust score for contributing intelligence
            reporter.setTrustScore(reporter.getTrustScore() + 10);
            userRepository.save(reporter);
        }

        evaluateConsensusForDomain(normalizedDomain);
        return toResponse(saved, reporter != null ? reporter.getId() : null);
    }

    @Transactional
    public ScamReportResponse upvoteReport(Long reportId, Authentication authentication) {
        User voter = authService.getCurrentUser(authentication);
        if (voter == null) {
            throw new BadRequestException("Please sign in to confirm scam reports");
        }

        ScamReport report = scamReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Scam report not found: " + reportId));

        if (voteRepository.existsByReportIdAndUserId(reportId, voter.getId())) {
            throw new BadRequestException("You have already confirmed this scam report");
        }

        voteRepository.save(ScamReportVote.builder()
                .reportId(reportId)
                .userId(voter.getId())
                .build());

        report.setUpvotes(report.getUpvotes() + 1);
        ScamReport saved = scamReportRepository.save(report);

        // Increase trust score of original reporter slightly upon confirmation
        userRepository.findById(report.getUserId()).ifPresent(author -> {
            author.setTrustScore(author.getTrustScore() + 2);
            userRepository.save(author);
        });

        evaluateConsensusForDomain(report.getTargetDomain());
        return toResponse(saved, voter.getId());
    }

    public List<ScamReportResponse> getFeed(String query, ScamType scamType, ReportStatus status, Authentication auth) {
        User current = authService.getCurrentUser(auth);
        Long currentUserId = current != null ? current.getId() : null;
        List<ScamReport> reports = scamReportRepository.searchReports(
                query == null ? "" : query.trim(),
                scamType,
                status
        );
        return mapToResponses(reports, currentUserId);
    }

    public List<ScamReportResponse> getReportsByUser(Long userId) {
        List<ScamReport> reports = scamReportRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return mapToResponses(reports, userId);
    }

    /**
     * Weighted Trust Consensus (Anti-Brigading):
     * Requires multiple independent users and sufficient cumulative trust weight
     * before auto-escalating a domain to VERIFIED_SCAM / communityFlagged.
     */
    @Transactional
    public void evaluateConsensusForDomain(String targetDomain) {
        List<ScamReport> domainReports = scamReportRepository.findByTargetDomainIgnoreCase(targetDomain);
        if (domainReports.isEmpty()) return;

        Set<Long> uniqueReporters = new HashSet<>();
        int weightedScore = 0;

        Map<Long, User> userCache = userRepository.findAllById(
                domainReports.stream().map(ScamReport::getUserId).collect(Collectors.toSet())
        ).stream().collect(Collectors.toMap(User::getId, u -> u));

        for (ScamReport r : domainReports) {
            if (r.getStatus() == ReportStatus.REJECTED) continue;
            if (r.getUserId() == null || r.getUserId() <= 0L) continue; // Guest reports await moderator review and cannot trigger consensus
            uniqueReporters.add(r.getUserId());
            User reporter = userCache.get(r.getUserId());
            int reporterTrust = reporter != null ? reporter.getTrustScore() : 25;
            weightedScore += reporterTrust + (r.getUpvotes() * 10);
        }

        boolean meetsConsensus = uniqueReporters.size() >= CONSENSUS_MIN_REPORTS && weightedScore >= CONSENSUS_MIN_WEIGHT;
        if (meetsConsensus) {
            for (ScamReport r : domainReports) {
                if (r.getStatus() == ReportStatus.PENDING) {
                    r.setStatus(ReportStatus.VERIFIED_SCAM);
                    scamReportRepository.save(r);
                }
            }
            verifiedCompanyRepository.findByOfficialDomainIgnoreCase(targetDomain).ifPresent(company -> {
                company.setCommunityFlagged(true);
                verifiedCompanyRepository.save(company);
            });
        }
    }

    public List<ScamReportResponse> mapToResponses(List<ScamReport> reports, Long currentUserId) {
        Set<Long> userIds = reports.stream().map(ScamReport::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return reports.stream().map(r -> {
            User author = userMap.get(r.getUserId());
            boolean voted = currentUserId != null && voteRepository.existsByReportIdAndUserId(r.getId(), currentUserId);
            return ScamReportResponse.builder()
                    .id(r.getId())
                    .userId(r.getUserId())
                    .reporterName(author != null ? author.getFullName() : "Anonymous Sentinel")
                    .reporterTrustScore(author != null ? author.getTrustScore() : 25)
                    .targetDomain(r.getTargetDomain())
                    .recruiterContact(r.getRecruiterContact())
                    .scamType(r.getScamType())
                    .description(r.getDescription())
                    .evidenceHash(r.getEvidenceHash())
                    .upvotes(r.getUpvotes())
                    .reportCount(r.getReportCount())
                    .status(r.getStatus())
                    .alreadyVoted(voted)
                    .createdAt(r.getCreatedAt())
                    .build();
        }).toList();
    }

    public ScamReportResponse toResponse(ScamReport report, Long currentUserId) {
        return mapToResponses(List.of(report), currentUserId).get(0);
    }

    private String normalizeTarget(String target) {
        String cleaned = target.trim().toLowerCase();
        if (cleaned.contains("@")) {
            return forensicEngine.extractDomainFromEmail(cleaned);
        }
        if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
            String host = forensicEngine.extractDomainFromUrl(cleaned);
            return host != null ? host : cleaned;
        }
        return forensicEngine.normalizeDomain(cleaned);
    }
}
