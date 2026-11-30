package com.verifyoffer.dto;

import lombok.*;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAnalyticsResponse {
    private long totalUsers;
    private long totalScans;
    private long highRiskScans;
    private long suspiciousScans;
    private long verifiedScans;
    private long totalReports;
    private long pendingReports;
    private long verifiedScamReports;
    private long verifiedCompaniesCount;
    private long totalGhostLogs;
    private Map<String, Long> scamsByType;
    private List<ScamReportResponse> moderationQueue;
}
