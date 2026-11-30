package com.verifyoffer.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfferScanRequest {
    private String companyNameInput;
    private String recruiterEmail;
    private String jobUrl;
    private String offerText;
}
