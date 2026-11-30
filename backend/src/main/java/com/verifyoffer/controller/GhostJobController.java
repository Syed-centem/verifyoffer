package com.verifyoffer.controller;

import com.verifyoffer.dto.CompanyGhostStatsResponse;
import com.verifyoffer.dto.GhostJobLogRequest;
import com.verifyoffer.dto.GhostJobLogResponse;
import com.verifyoffer.service.GhostJobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ghost-jobs")
@RequiredArgsConstructor
public class GhostJobController {

    private final GhostJobService ghostJobService;

    @GetMapping("/leaderboard")
    public ResponseEntity<List<CompanyGhostStatsResponse>> getLeaderboard(
            @RequestParam(value = "q", required = false) String q) {
        return ResponseEntity.ok(ghostJobService.getCompanyLeaderboard(q));
    }

    @GetMapping("/logs")
    public ResponseEntity<List<GhostJobLogResponse>> getLogs(
            @RequestParam(value = "company", required = false) String company) {
        return ResponseEntity.ok(ghostJobService.getRecentLogs(company));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<GhostJobLogResponse> logOutcome(
            @Valid @RequestBody GhostJobLogRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ghostJobService.logOutcome(request, authentication));
    }
}
