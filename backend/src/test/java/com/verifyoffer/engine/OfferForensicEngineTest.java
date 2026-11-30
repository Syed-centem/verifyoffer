package com.verifyoffer.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.verifyoffer.dto.PdfInspectionResponse;
import com.verifyoffer.entity.Verdict;
import com.verifyoffer.entity.VerifiedCompany;
import com.verifyoffer.repository.ScamReportRepository;
import com.verifyoffer.repository.VerifiedCompanyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferForensicEngineTest {

    @Mock
    private VerifiedCompanyRepository verifiedCompanyRepository;

    @Mock
    private ScamReportRepository scamReportRepository;

    private OfferForensicEngine engine;

    @BeforeEach
    void setUp() {
        engine = new OfferForensicEngine(verifiedCompanyRepository, scamReportRepository, new ObjectMapper());
    }

    private void stubKnownCompanies() {
        VerifiedCompany infosys = VerifiedCompany.builder()
                .companyName("Infosys Limited")
                .officialDomain("infosys.com")
                .cinNumber("L85110KA1981PLC013115")
                .isVerified(true)
                .communityFlagged(false)
                .build();

        VerifiedCompany zoho = VerifiedCompany.builder()
                .companyName("Zoho Corporation")
                .officialDomain("zoho.com")
                .cinNumber("U72900TN2010PTC074527")
                .isVerified(true)
                .communityFlagged(false)
                .build();

        when(verifiedCompanyRepository.findAll()).thenReturn(List.of(infosys, zoho));
        when(scamReportRepository.findByTargetDomainIgnoreCaseAndStatus(anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());
    }

    @Test
    void detectsUpfrontLaptopFeeAndLookalikeDomainAsHighRiskScam() {
        stubKnownCompanies();
        String scamText = """
                CONGRATULATIONS! Package ₹24 LPA Work From Home, no technical interview.
                Please pay a refundable security deposit and laptop fee of ₹15,000 within 2 hours via UPI to test@ybl.
                Offer expires tonight! WhatsApp only.
                """;

        OfferForensicEngine.ForensicReport report = engine.analyze(
                "Infosys Limited",
                "hr@infosys-careers-india.com",
                "https://infosys-careers-india.com/offer",
                scamText
        );

        assertEquals(Verdict.HIGH_RISK_SCAM, report.getVerdict());
        assertTrue(report.getAuthenticityScore() < 40, "Expected score < 40, got " + report.getAuthenticityScore());
        assertEquals("infosys.com", report.getDnsDetails().getLookalikeTarget());
        assertNotNull(report.getOfferTextHash());
        assertEquals(64, report.getOfferTextHash().length());
    }

    @Test
    void detectsFreeWebmailImpersonation() {
        stubKnownCompanies();
        OfferForensicEngine.ForensicReport report = engine.analyze(
                "Infosys Limited",
                "hr.infosys.2026@gmail.com",
                null,
                "Please pay registration fee of ₹2500 immediately to confirm your slot."
        );

        assertTrue(report.getDnsDetails().isFreeWebmail());
        assertEquals(Verdict.HIGH_RISK_SCAM, report.getVerdict());
    }

    @Test
    void scoresGenuineCorporateOfferWithComplianceClausesHigh() {
        stubKnownCompanies();
        when(verifiedCompanyRepository.findByOfficialDomainIgnoreCase("zoho.com"))
                .thenReturn(Optional.of(VerifiedCompany.builder()
                        .companyName("Zoho Corporation")
                        .officialDomain("zoho.com")
                        .cinNumber("U72900TN2010PTC074527")
                        .isVerified(true)
                        .communityFlagged(false)
                        .build()));

        String legitText = """
                Zoho Corporation Pvt. Ltd. (CIN: U72900TN2010PTC074527)
                Registered Office: Estancia IT Park, Chennai.
                Offer for Member Technical Staff with standard probation period, EPF, gratuity, and reporting manager details.
                Subject to background verification. Zoho is an equal opportunity employer and does not charge any fee.
                """;

        OfferForensicEngine.ForensicReport report = engine.analyze(
                "Zoho Corporation",
                "careers@zoho.com",
                "https://zoho.com/careers",
                legitText
        );

        assertNull(report.getDnsDetails().getLookalikeTarget());
        assertTrue(report.getAuthenticityScore() >= 75,
                "Expected legitimate score >= 75, got " + report.getAuthenticityScore());
        assertEquals(Verdict.VERIFIED_LEGITIMATE, report.getVerdict());
    }

    @Test
    void inspectsImageOnlyScannedPdfForOcr() {
        byte[] samplePdf = engine.generateSampleScannedOfferPdf();
        assertTrue(samplePdf.length > 1000);

        PdfInspectionResponse inspection = engine.inspectPdfForOcr(samplePdf);
        assertEquals(1, inspection.getPageCount());
        assertTrue(inspection.getNativeText().isBlank(), "Scanned PDF should have no selectable text");
        assertTrue(inspection.isOcrRecommended());
        assertEquals(1, inspection.getImages().size());
        assertTrue(inspection.getImages().get(0).getDataUrl().startsWith("data:image/png;base64,"));
    }
}
