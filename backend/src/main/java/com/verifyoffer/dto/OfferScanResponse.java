package com.verifyoffer.dto;

import com.verifyoffer.entity.Verdict;
import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfferScanResponse {
    private Long id;
    private String companyNameInput;
    private String recruiterEmail;
    private String jobUrl;
    private String offerTextHash;
    private String extractedTextPreview;
    private String fullExtractedText;
    private Integer authenticityScore;
    private Verdict verdict;
    private boolean dnsValid;
    private boolean mxValid;
    private String lookalikeTarget;
    private DnsCheckResult dnsDetails;
    private List<ForensicFinding> findings;
    private List<String> safetyAdvice;
    private Instant createdAt;
}
