package com.verifyoffer.dto;

import com.verifyoffer.entity.Role;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileResponse {
    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private Integer trustScore;
    private Instant createdAt;
}
