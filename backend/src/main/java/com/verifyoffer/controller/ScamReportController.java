package com.verifyoffer.controller;

import com.verifyoffer.dto.ScamReportRequest;
import com.verifyoffer.dto.ScamReportResponse;
import com.verifyoffer.entity.ReportStatus;
import com.verifyoffer.entity.ScamType;
import com.verifyoffer.service.CrowdIntelligenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scams")
@RequiredArgsConstructor
public class ScamReportController {

    private final CrowdIntelligenceService crowdIntelligenceService;

    @GetMapping("/feed")
    public ResponseEntity<List<ScamReportResponse>> getFeed(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "scamType", required = false) ScamType scamType,
            @RequestParam(value = "status", required = false) ReportStatus status,
            Authentication authentication) {
        return ResponseEntity.ok(crowdIntelligenceService.getFeed(q, scamType, status, authentication));
    }

    @GetMapping("/search")
    public ResponseEntity<List<ScamReportResponse>> search(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "scamType", required = false) ScamType scamType,
            @RequestParam(value = "status", required = false) ReportStatus status,
            Authentication authentication) {
        return ResponseEntity.ok(crowdIntelligenceService.getFeed(q, scamType, status, authentication));
    }

    @PostMapping
    public ResponseEntity<ScamReportResponse> submitReport(
            @Valid @RequestBody ScamReportRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(crowdIntelligenceService.submitReport(request, authentication));
    }

    @PostMapping("/{id}/vote")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ScamReportResponse> upvoteReport(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(crowdIntelligenceService.upvoteReport(id, authentication));
    }
}
