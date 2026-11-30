package com.verifyoffer.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "scam_reports", indexes = {
        @Index(name = "idx_scam_target_domain", columnList = "targetDomain"),
        @Index(name = "idx_scam_evidence_hash", columnList = "evidenceHash"),
        @Index(name = "idx_scam_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScamReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 180)
    private String targetDomain;

    @Column(nullable = false, length = 220)
    private String recruiterContact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ScamType scamType;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 64)
    private String evidenceHash;

    @Column(nullable = false)
    @Builder.Default
    private Integer upvotes = 1;

    @Column(nullable = false)
    @Builder.Default
    private Integer reportCount = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    @Builder.Default
    private ReportStatus status = ReportStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.upvotes == null) this.upvotes = 1;
        if (this.reportCount == null) this.reportCount = 1;
        if (this.status == null) this.status = ReportStatus.PENDING;
    }
}
