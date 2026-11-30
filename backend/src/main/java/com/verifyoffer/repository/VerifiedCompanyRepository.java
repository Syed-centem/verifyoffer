package com.verifyoffer.repository;

import com.verifyoffer.entity.VerifiedCompany;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VerifiedCompanyRepository extends JpaRepository<VerifiedCompany, Long> {
    Optional<VerifiedCompany> findByOfficialDomainIgnoreCase(String officialDomain);
    List<VerifiedCompany> findByCompanyNameContainingIgnoreCaseOrOfficialDomainContainingIgnoreCase(String name, String domain);
    List<VerifiedCompany> findByIsVerifiedTrue();
}
