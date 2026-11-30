package com.verifyoffer.controller;

import com.verifyoffer.dto.GhostJobLogResponse;
import com.verifyoffer.dto.OfferScanResponse;
import com.verifyoffer.dto.ScamReportResponse;
import com.verifyoffer.dto.UserVaultResponse;
import com.verifyoffer.entity.User;
import com.verifyoffer.entity.Verdict;
import com.verifyoffer.service.AuthService;
import com.verifyoffer.service.CrowdIntelligenceService;
import com.verifyoffer.service.GhostJobService;
import com.verifyoffer.service.OfferScanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vault")
@RequiredArgsConstructor
public class VaultController {

    private final AuthService authService;
    private final OfferScanService offerScanService;
    private final CrowdIntelligenceService crowdIntelligenceService;
    private final GhostJobService ghostJobService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserVaultResponse> getMyVault(Authentication authentication) {
        User user = authService.getCurrentUser(authentication);
        List<OfferScanResponse> scans = offerScanService.getScansForUser(user.getId());
        List<ScamReportResponse> reports = crowdIntelligenceService.getReportsByUser(user.getId());
        List<GhostJobLogResponse> ghostLogs = ghostJobService.getLogsByUser(user.getId());

        long highRisk = scans.stream().filter(s -> s.getVerdict() == Verdict.HIGH_RISK_SCAM).count();
        long safe = scans.stream().filter(s -> s.getVerdict() == Verdict.VERIFIED_LEGITIMATE).count();

        return ResponseEntity.ok(UserVaultResponse.builder()
                .profile(authService.toProfile(user))
                .totalScans(scans.size())
                .highRiskCaught(highRisk)
                .verifiedSafeCount(safe)
                .scanHistory(scans)
                .submittedReports(reports)
                .ghostLogs(ghostLogs)
                .build());
    }
}
