package com.verifyoffer.controller;

import com.verifyoffer.dto.AdminAnalyticsResponse;
import com.verifyoffer.dto.ScamModerationRequest;
import com.verifyoffer.dto.ScamReportResponse;
import com.verifyoffer.dto.VerifyCompanyRequest;
import com.verifyoffer.entity.VerifiedCompany;
import com.verifyoffer.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/analytics")
    public ResponseEntity<AdminAnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(adminService.getDashboardAnalytics());
    }

    @PatchMapping("/reports/{id}/moderate")
    public ResponseEntity<ScamReportResponse> moderateReport(
            @PathVariable Long id,
            @Valid @RequestBody ScamModerationRequest request) {
        return ResponseEntity.ok(adminService.moderateReport(id, request.getStatus()));
    }

    @PostMapping("/companies/whitelist")
    public ResponseEntity<VerifiedCompany> whitelistCompany(
            @Valid @RequestBody VerifyCompanyRequest request) {
        return ResponseEntity.ok(adminService.whitelistCompany(request));
    }
}
