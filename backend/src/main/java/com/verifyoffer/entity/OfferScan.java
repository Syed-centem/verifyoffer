package com.verifyoffer.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "offer_scans", indexes = {
        @Index(name = "idx_offer_text_hash", columnList = "offerTextHash"),
        @Index(name = "idx_offer_scans_user", columnList = "userId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfferScan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private Long userId;

    @Column(length = 160)
    private String companyNameInput;

    @Column(length = 180)
    private String recruiterEmail;

    @Column(length = 500)
    private String jobUrl;

    @Column(nullable = false, length = 64)
    private String offerTextHash;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String extractedText;

    @Column(nullable = false)
    private Integer authenticityScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Verdict verdict;

    @Column(nullable = false)
    @Builder.Default
    private Boolean dnsValid = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean mxValid = false;

    @Column(length = 160)
    private String lookalikeTarget;

    @Lob
    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String findingsJson;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }
}
