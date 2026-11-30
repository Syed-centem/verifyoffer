package com.verifyoffer.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "verified_companies", indexes = {
        @Index(name = "idx_company_domain", columnList = "officialDomain", unique = true),
        @Index(name = "idx_company_name", columnList = "companyName")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerifiedCompany {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String companyName;

    @Column(nullable = false, unique = true, length = 160)
    private String officialDomain;

    @Column(length = 40)
    private String cinNumber;

    @Column(length = 100)
    private String industry;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isVerified = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean communityFlagged = false;

    @Column(nullable = false)
    @Builder.Default
    private Double ghostJobRate = 0.0;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = Instant.now();
        if (this.isVerified == null) this.isVerified = true;
        if (this.communityFlagged == null) this.communityFlagged = false;
        if (this.ghostJobRate == null) this.ghostJobRate = 0.0;
    }
}
