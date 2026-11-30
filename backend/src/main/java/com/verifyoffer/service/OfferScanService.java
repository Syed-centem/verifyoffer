package com.verifyoffer.service;

import com.verifyoffer.dto.DnsCheckResult;
import com.verifyoffer.dto.ForensicFinding;
import com.verifyoffer.dto.OfferScanRequest;
import com.verifyoffer.dto.OfferScanResponse;
import com.verifyoffer.dto.PdfInspectionResponse;
import com.verifyoffer.engine.OfferForensicEngine;
import com.verifyoffer.entity.OfferScan;
import com.verifyoffer.entity.User;
import com.verifyoffer.entity.Verdict;
import com.verifyoffer.repository.OfferScanRepository;
import com.verifyoffer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OfferScanService {

    private final OfferForensicEngine forensicEngine;
    private final OfferScanRepository offerScanRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    @Transactional
    public OfferScanResponse analyzeOffer(OfferScanRequest request, Authentication authentication) {
        User currentUser = authService.getCurrentUser(authentication);
        OfferForensicEngine.ForensicReport report = forensicEngine.analyze(
                request.getCompanyNameInput(),
                request.getRecruiterEmail(),
                request.getJobUrl(),
                request.getOfferText()
        );

        OfferScan saved = persistScan(
                currentUser,
                request.getCompanyNameInput(),
                request.getRecruiterEmail(),
                request.getJobUrl(),
                report
        );

        return toResponse(saved, report.getDnsDetails(), report.getFindings(), report.getSafetyAdvice());
    }

    @Transactional
    public OfferScanResponse analyzePdfOffer(MultipartFile file,
                                             String companyNameInput,
                                             String recruiterEmail,
                                             String jobUrl,
                                             Authentication authentication) throws IOException {
        User currentUser = authService.getCurrentUser(authentication);
        String extractedText = forensicEngine.extractPdfText(file.getBytes());

        OfferForensicEngine.ForensicReport report = forensicEngine.analyze(
                companyNameInput,
                recruiterEmail,
                jobUrl,
                extractedText
        );

        OfferScan saved = persistScan(currentUser, companyNameInput, recruiterEmail, jobUrl, report);
        return toResponse(saved, report.getDnsDetails(), report.getFindings(), report.getSafetyAdvice());
    }

    public PdfInspectionResponse inspectPdfForOcr(MultipartFile file) throws IOException {
        return forensicEngine.inspectPdfForOcr(file.getBytes());
    }

    public byte[] generateSampleScannedOfferPdf() {
        return forensicEngine.generateSampleScannedOfferPdf();
    }

    public List<OfferScanResponse> getScansForUser(Long userId) {
        return offerScanRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    public Map<String, Object> getPublicRecentStats() {
        long total = offerScanRepository.count();
        long highRisk = offerScanRepository.countByVerdict(Verdict.HIGH_RISK_SCAM);
        long suspicious = offerScanRepository.countByVerdict(Verdict.SUSPICIOUS_REVIEW_NEEDED);
        long verified = offerScanRepository.countByVerdict(Verdict.VERIFIED_LEGITIMATE);
        return Map.of(
                "totalScans", total,
                "highRiskCaught", highRisk,
                "suspiciousFlagged", suspicious,
                "verifiedLegitimate", verified
        );
    }

    private OfferScan persistScan(User user,
                                  String companyNameInput,
                                  String recruiterEmail,
                                  String jobUrl,
                                  OfferForensicEngine.ForensicReport report) {
        OfferScan scan = OfferScan.builder()
                .userId(user != null ? user.getId() : null)
                .companyNameInput(trimToNull(companyNameInput))
                .recruiterEmail(trimToNull(recruiterEmail))
                .jobUrl(trimToNull(jobUrl))
                .offerTextHash(report.getOfferTextHash())
                .extractedText(report.getExtractedText())
                .authenticityScore(report.getAuthenticityScore())
                .verdict(report.getVerdict())
                .dnsValid(report.getDnsDetails().isDnsValid())
                .mxValid(report.getDnsDetails().isMxValid())
                .lookalikeTarget(report.getDnsDetails().getLookalikeTarget())
                .findingsJson(report.getFindingsJson())
                .build();

        OfferScan saved = offerScanRepository.save(scan);

        if (user != null) {
            user.setTrustScore(user.getTrustScore() + 3);
            userRepository.save(user);
        }
        return saved;
    }

    public OfferScanResponse toSummaryResponse(OfferScan scan) {
        List<ForensicFinding> findings = forensicEngine.deserializeFindings(scan.getFindingsJson());
        DnsCheckResult dns = DnsCheckResult.builder()
                .extractedDomain(forensicEngine.extractDomainFromEmail(scan.getRecruiterEmail()) != null
                        ? forensicEngine.extractDomainFromEmail(scan.getRecruiterEmail())
                        : forensicEngine.extractDomainFromUrl(scan.getJobUrl()))
                .dnsValid(Boolean.TRUE.equals(scan.getDnsValid()))
                .mxValid(Boolean.TRUE.equals(scan.getMxValid()))
                .lookalikeTarget(scan.getLookalikeTarget())
                .mxRecords(List.of())
                .ipAddresses(List.of())
                .build();

        return toResponse(scan, dns, findings, List.of());
    }

    private OfferScanResponse toResponse(OfferScan scan,
                                         DnsCheckResult dns,
                                         List<ForensicFinding> findings,
                                         List<String> safetyAdvice) {
        String preview = scan.getExtractedText() == null ? "" :
                (scan.getExtractedText().length() > 360
                        ? scan.getExtractedText().substring(0, 360) + "..."
                        : scan.getExtractedText());

        return OfferScanResponse.builder()
                .id(scan.getId())
                .companyNameInput(scan.getCompanyNameInput())
                .recruiterEmail(scan.getRecruiterEmail())
                .jobUrl(scan.getJobUrl())
                .offerTextHash(scan.getOfferTextHash())
                .extractedTextPreview(preview)
                .fullExtractedText(scan.getExtractedText())
                .authenticityScore(scan.getAuthenticityScore())
                .verdict(scan.getVerdict())
                .dnsValid(Boolean.TRUE.equals(scan.getDnsValid()))
                .mxValid(Boolean.TRUE.equals(scan.getMxValid()))
                .lookalikeTarget(scan.getLookalikeTarget())
                .dnsDetails(dns)
                .findings(findings)
                .safetyAdvice(safetyAdvice)
                .createdAt(scan.getCreatedAt())
                .build();
    }

    private String trimToNull(String val) {
        if (val == null || val.isBlank()) return null;
        return val.trim();
    }
}
