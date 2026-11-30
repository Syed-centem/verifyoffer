package com.verifyoffer.controller;

import com.verifyoffer.entity.VerifiedCompany;
import com.verifyoffer.repository.VerifiedCompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class CompanyController {

    private final VerifiedCompanyRepository companyRepository;

    @GetMapping("/api/companies")
    public ResponseEntity<List<VerifiedCompany>> listCompanies(
            @RequestParam(value = "q", required = false) String q) {
        if (q == null || q.isBlank()) {
            return ResponseEntity.ok(companyRepository.findAll());
        }
        String term = q.trim();
        return ResponseEntity.ok(
                companyRepository.findByCompanyNameContainingIgnoreCaseOrOfficialDomainContainingIgnoreCase(term, term));
    }

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "VerifyOffer Forensic Engine"));
    }
}
