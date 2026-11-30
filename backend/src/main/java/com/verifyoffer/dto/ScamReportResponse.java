package com.verifyoffer.dto;

import com.verifyoffer.entity.ReportStatus;
import com.verifyoffer.entity.ScamType;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScamReportResponse {
    private Long id;
    private Long userId;
    private String reporterName;
    private Integer reporterTrustScore;
    private String targetDomain;
    private String recruiterContact;
    private ScamType scamType;
    private String description;
    private String evidenceHash;
    private Integer upvotes;
    private Integer reportCount;
    private ReportStatus status;
    private boolean alreadyVoted;
    private Instant createdAt;
}
