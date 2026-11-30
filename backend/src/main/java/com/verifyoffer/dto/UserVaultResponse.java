package com.verifyoffer.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserVaultResponse {
    private UserProfileResponse profile;
    private long totalScans;
    private long highRiskCaught;
    private long verifiedSafeCount;
    private List<OfferScanResponse> scanHistory;
    private List<ScamReportResponse> submittedReports;
    private List<GhostJobLogResponse> ghostLogs;
}
