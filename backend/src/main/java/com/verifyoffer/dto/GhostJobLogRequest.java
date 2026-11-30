package com.verifyoffer.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GhostJobLogRequest {
    @NotBlank(message = "Company name is required")
    private String companyName;

    @NotBlank(message = "Job title is required")
    private String jobTitle;

    @NotBlank(message = "Job portal is required")
    private String jobPortal;

    @NotNull(message = "Days open is required")
    @Min(value = 1, message = "Days open must be at least 1")
    @Max(value = 1000, message = "Days open must be under 1000")
    private Integer daysOpen;

    @NotNull(message = "Please specify whether you received any response")
    private Boolean gotResponse;
}
