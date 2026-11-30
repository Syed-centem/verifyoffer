package com.verifyoffer.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyGhostStatsResponse {
    private String companyName;
    private String officialDomain;
    private String industry;
    private boolean isVerified;
    private long totalApplications;
    private long ghostedCount;
    private double ghostJobRate;
    private double responseRate;
    private double avgDaysOpen;
    private String topPortal;
}
