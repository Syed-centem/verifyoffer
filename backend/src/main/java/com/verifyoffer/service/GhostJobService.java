package com.verifyoffer.service;

import com.verifyoffer.dto.CompanyGhostStatsResponse;
import com.verifyoffer.dto.GhostJobLogRequest;
import com.verifyoffer.dto.GhostJobLogResponse;
import com.verifyoffer.entity.GhostJobLog;
import com.verifyoffer.entity.User;
import com.verifyoffer.entity.VerifiedCompany;
import com.verifyoffer.repository.GhostJobLogRepository;
import com.verifyoffer.repository.UserRepository;
import com.verifyoffer.repository.VerifiedCompanyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GhostJobService {

    private final GhostJobLogRepository ghostJobLogRepository;
    private final VerifiedCompanyRepository verifiedCompanyRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    @Transactional
    public GhostJobLogResponse logOutcome(GhostJobLogRequest request, Authentication authentication) {
        User user = authService.getCurrentUser(authentication);

        GhostJobLog entry = GhostJobLog.builder()
                .companyName(request.getCompanyName().trim())
                .jobTitle(request.getJobTitle().trim())
                .jobPortal(request.getJobPortal().trim())
                .daysOpen(request.getDaysOpen())
                .gotResponse(request.getGotResponse())
                .userId(user != null ? user.getId() : null)
                .build();

        GhostJobLog saved = ghostJobLogRepository.save(entry);

        if (user != null) {
            user.setTrustScore(user.getTrustScore() + 5);
            userRepository.save(user);
        }

        recalculateCompanyGhostRates();
        return toResponse(saved);
    }

    public List<GhostJobLogResponse> getRecentLogs(String companyFilter) {
        List<GhostJobLog> logs = (companyFilter == null || companyFilter.isBlank())
                ? ghostJobLogRepository.findAllByOrderByCreatedAtDesc()
                : ghostJobLogRepository.findByCompanyNameIgnoreCase(companyFilter.trim());
        return logs.stream().map(this::toResponse).toList();
    }

    public List<GhostJobLogResponse> getLogsByUser(Long userId) {
        return ghostJobLogRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    public List<CompanyGhostStatsResponse> getCompanyLeaderboard(String search) {
        List<GhostJobLog> allLogs = ghostJobLogRepository.findAll();
        Map<String, List<GhostJobLog>> grouped = allLogs.stream()
                .collect(Collectors.groupingBy(g -> g.getCompanyName().trim().toLowerCase()));

        Map<String, VerifiedCompany> companyByLowerName = new HashMap<>();
        for (VerifiedCompany vc : verifiedCompanyRepository.findAll()) {
            companyByLowerName.put(vc.getCompanyName().trim().toLowerCase(), vc);
        }

        List<CompanyGhostStatsResponse> leaderboard = new ArrayList<>();
        for (Map.Entry<String, List<GhostJobLog>> entry : grouped.entrySet()) {
            List<GhostJobLog> logs = entry.getValue();
            String displayName = logs.get(0).getCompanyName();
            if (search != null && !search.isBlank()
                    && !displayName.toLowerCase().contains(search.trim().toLowerCase())) {
                continue;
            }

            long total = logs.size();
            long ghosted = logs.stream()
                    .filter(l -> Boolean.FALSE.equals(l.getGotResponse()) && l.getDaysOpen() >= 30)
                    .count();
            long responded = logs.stream()
                    .filter(l -> Boolean.TRUE.equals(l.getGotResponse()))
                    .count();

            double ghostRate = total > 0 ? Math.round((ghosted * 1000.0) / total) / 10.0 : 0.0;
            double responseRate = total > 0 ? Math.round((responded * 1000.0) / total) / 10.0 : 0.0;
            double avgDays = Math.round(logs.stream().mapToInt(GhostJobLog::getDaysOpen).average().orElse(0) * 10.0) / 10.0;

            String topPortal = logs.stream()
                    .collect(Collectors.groupingBy(GhostJobLog::getJobPortal, Collectors.counting()))
                    .entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("LinkedIn");

            VerifiedCompany vc = companyByLowerName.get(entry.getKey());
            leaderboard.add(CompanyGhostStatsResponse.builder()
                    .companyName(vc != null ? vc.getCompanyName() : displayName)
                    .officialDomain(vc != null ? vc.getOfficialDomain() : "unverified")
                    .industry(vc != null ? vc.getIndustry() : "Technology / Services")
                    .isVerified(vc != null && Boolean.TRUE.equals(vc.getIsVerified()))
                    .totalApplications(total)
                    .ghostedCount(ghosted)
                    .ghostJobRate(ghostRate)
                    .responseRate(responseRate)
                    .avgDaysOpen(avgDays)
                    .topPortal(topPortal)
                    .build());
        }

        leaderboard.sort(
                Comparator.comparingDouble(CompanyGhostStatsResponse::getGhostJobRate).reversed()
                        .thenComparing(Comparator.comparingLong(CompanyGhostStatsResponse::getTotalApplications).reversed())
        );
        return leaderboard;
    }

    @Scheduled(fixedDelay = 300000)
    @Transactional
    public void recalculateCompanyGhostRates() {
        List<GhostJobLog> allLogs = ghostJobLogRepository.findAll();
        if (allLogs.isEmpty()) return;

        Map<String, List<GhostJobLog>> grouped = allLogs.stream()
                .collect(Collectors.groupingBy(g -> g.getCompanyName().trim().toLowerCase()));

        List<VerifiedCompany> companies = verifiedCompanyRepository.findAll();
        for (VerifiedCompany company : companies) {
            List<GhostJobLog> logs = grouped.get(company.getCompanyName().trim().toLowerCase());
            if (logs != null && !logs.isEmpty()) {
                long ghosted = logs.stream()
                        .filter(l -> Boolean.FALSE.equals(l.getGotResponse()) && l.getDaysOpen() >= 30)
                        .count();
                double rate = Math.round((ghosted * 1000.0) / logs.size()) / 10.0;
                if (Double.compare(company.getGhostJobRate(), rate) != 0) {
                    company.setGhostJobRate(rate);
                    verifiedCompanyRepository.save(company);
                }
            }
        }
    }

    private GhostJobLogResponse toResponse(GhostJobLog logItem) {
        return GhostJobLogResponse.builder()
                .id(logItem.getId())
                .companyName(logItem.getCompanyName())
                .jobTitle(logItem.getJobTitle())
                .jobPortal(logItem.getJobPortal())
                .daysOpen(logItem.getDaysOpen())
                .gotResponse(logItem.getGotResponse())
                .createdAt(logItem.getCreatedAt())
                .build();
    }
}
