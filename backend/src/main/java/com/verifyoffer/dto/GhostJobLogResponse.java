package com.verifyoffer.dto;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GhostJobLogResponse {
    private Long id;
    private String companyName;
    private String jobTitle;
    private String jobPortal;
    private Integer daysOpen;
    private Boolean gotResponse;
    private Instant createdAt;
}
