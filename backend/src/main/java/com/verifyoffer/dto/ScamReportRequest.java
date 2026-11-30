package com.verifyoffer.dto;

import com.verifyoffer.entity.ScamType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ScamReportRequest {
    @NotBlank(message = "Target domain or company identifier is required")
    @Size(max = 180)
    private String targetDomain;

    @NotBlank(message = "Recruiter contact (email, phone, UPI ID, or job URL) is required")
    @Size(max = 220)
    private String recruiterContact;

    @NotNull(message = "Scam type is required")
    private ScamType scamType;

    @NotBlank(message = "Description is required")
    @Size(min = 15, max = 2000, message = "Description must be between 15 and 2000 characters")
    private String description;

    private String redactedEvidenceText;
}
