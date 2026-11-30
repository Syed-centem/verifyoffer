package com.verifyoffer.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ForensicFinding {
    private String type;       // RED_FLAG, GREEN_FLAG, INFO
    private String category;   // DNS_MX, TYPOSQUATTING, PAYMENT_TRAP, URGENCY, CTC_OUTLIER, CORP_ID, CROWD_LEDGER
    private String title;
    private String detail;
    private int weightDelta;
}
