package com.verifyoffer.dto;

import com.verifyoffer.entity.ReportStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ScamModerationRequest {
    @NotNull(message = "Moderation status is required")
    private ReportStatus status;
}
