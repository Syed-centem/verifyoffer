package com.verifyoffer.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "ghost_job_logs", indexes = {
        @Index(name = "idx_ghost_company", columnList = "companyName")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GhostJobLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String companyName;

    @Column(nullable = false, length = 160)
    private String jobTitle;

    @Column(nullable = false, length = 80)
    private String jobPortal;

    @Column(nullable = false)
    private Integer daysOpen;

    @Column(nullable = false)
    private Boolean gotResponse;

    @Column
    private Long userId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }
}
