package com.verifyoffer.engine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.verifyoffer.dto.DnsCheckResult;
import com.verifyoffer.dto.ForensicFinding;
import com.verifyoffer.dto.PdfInspectionResponse;
import com.verifyoffer.entity.ReportStatus;
import com.verifyoffer.entity.ScamReport;
import com.verifyoffer.entity.Verdict;
import com.verifyoffer.entity.VerifiedCompany;
import com.verifyoffer.exception.BadRequestException;
import com.verifyoffer.repository.ScamReportRepository;
import com.verifyoffer.repository.VerifiedCompanyRepository;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.naming.Context;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
@Slf4j
public class OfferForensicEngine {

    private final VerifiedCompanyRepository verifiedCompanyRepository;
    private final ScamReportRepository scamReportRepository;
    private final ObjectMapper objectMapper;

    private static final Set<String> FREE_WEBMAIL_DOMAINS = Set.of(
            "gmail.com", "yahoo.com", "yahoo.co.in", "outlook.com", "hotmail.com",
            "live.com", "aol.com", "rediffmail.com", "protonmail.com", "proton.me",
            "yandex.com", "icloud.com", "zohomail.in", "gmx.com", "mail.com"
    );

    private static final Set<String> JOB_PORTAL_DOMAINS = Set.of(
            "linkedin.com", "naukri.com", "indeed.com", "internshala.com",
            "wellfound.com", "glassdoor.com", "foundit.in", "instahyre.com",
            "unstop.com", "cutshort.io", "greenhouse.io", "lever.co", "myworkdayjobs.com"
    );

    private static final List<String> SCAM_SUBDOMAIN_TOKENS = List.of(
            "-careers", "-career", "-hiring", "-jobs", "-recruitment", "-recruit",
            "-india", "-hr", "-onboarding", "-portal", "-offer", "-official", "-tech"
    );

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[a-zA-Z0-9._%+\\-]+@([a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,})");

    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://([a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,})");

    private static final Pattern CTC_LPA_PATTERN =
            Pattern.compile("(?i)(?:₹|rs\\.?|inr)?\\s*(\\d+(?:\\.\\d+)?)\\s*(?:lpa|lakhs?\\s+per\\s+annum|l\\.p\\.a)");

    private static final Pattern MONTHLY_STIPEND_PATTERN =
            Pattern.compile("(?i)(?:₹|rs\\.?|inr)\\s*([\\d,]+)\\s*(?:/|\\s*per\\s*)?(?:month|mo|pm|week|day)");

    @Getter
    @Builder
    public static class ForensicReport {
        private final String extractedText;
        private final String offerTextHash;
        private final int authenticityScore;
        private final Verdict verdict;
        private final DnsCheckResult dnsDetails;
        private final List<ForensicFinding> findings;
        private final String findingsJson;
        private final List<String> safetyAdvice;
    }

    public String extractPdfText(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new BadRequestException("Uploaded PDF file is empty");
        }
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            if (text == null || text.isBlank()) {
                throw new BadRequestException("Could not extract selectable text from the PDF; use OCR inspection to read scanned images.");
            }
            return text.trim();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Invalid or corrupted PDF file: " + e.getMessage());
        }
    }

    /**
     * Inspects a PDF for both selectable text and scanned/embedded raster images.
     * Pages with little/no selectable text are rendered at 220 DPI for OCR;
     * hybrid pages yield their embedded PDImageXObject images for OCR.
     */
    public PdfInspectionResponse inspectPdfForOcr(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new BadRequestException("Uploaded PDF file is empty");
        }
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            int totalPages = document.getNumberOfPages();
            int pagesToInspect = Math.min(totalPages, 6);

            PDFTextStripper fullStripper = new PDFTextStripper();
            String nativeText = fullStripper.getText(document);
            nativeText = nativeText == null ? "" : nativeText.trim();

            PDFRenderer renderer = new PDFRenderer(document);
            List<PdfInspectionResponse.ExtractedPdfImage> images = new ArrayList<>();
            int embeddedCount = 0;

            for (int pageIdx = 0; pageIdx < pagesToInspect; pageIdx++) {
                PDFTextStripper pageStripper = new PDFTextStripper();
                pageStripper.setStartPage(pageIdx + 1);
                pageStripper.setEndPage(pageIdx + 1);
                String pageText = pageStripper.getText(document);
                int pageTextLen = pageText == null ? 0 : pageText.trim().length();

                PDPage page = document.getPage(pageIdx);
                List<BufferedImage> embeddedPageImages = collectImagesFromResources(page.getResources());
                embeddedCount += embeddedPageImages.size();

                if (pageTextLen < 60) {
                    // Purely scanned / image-only page: render full page cleanly at 220 DPI
                    BufferedImage rendered = renderer.renderImageWithDPI(pageIdx, 220, ImageType.RGB);
                    images.add(PdfInspectionResponse.ExtractedPdfImage.builder()
                            .pageNumber(pageIdx + 1)
                            .sourceType("SCANNED_PAGE")
                            .width(rendered.getWidth())
                            .height(rendered.getHeight())
                            .dataUrl(toPngDataUrl(rendered))
                            .build());
                } else if (!embeddedPageImages.isEmpty()) {
                    // Hybrid page: extract embedded scanned images inside the page
                    for (BufferedImage img : embeddedPageImages) {
                        images.add(PdfInspectionResponse.ExtractedPdfImage.builder()
                                .pageNumber(pageIdx + 1)
                                .sourceType("EMBEDDED_IMAGE")
                                .width(img.getWidth())
                                .height(img.getHeight())
                                .dataUrl(toPngDataUrl(img))
                                .build());
                    }
                }
            }

            boolean ocrRecommended = !images.isEmpty() || nativeText.length() < 80;
            return PdfInspectionResponse.builder()
                    .pageCount(totalPages)
                    .nativeText(nativeText)
                    .embeddedImageCount(embeddedCount)
                    .ocrRecommended(ocrRecommended)
                    .images(images)
                    .build();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Invalid or corrupted PDF file: " + e.getMessage());
        }
    }

    /**
     * Generates a realistic image-only scanned scam offer PDF (zero selectable text)
     * so users can test the scanned-image OCR pipeline in one click.
     */
    public byte[] generateSampleScannedOfferPdf() {
        try {
            int width = 1240;
            int height = 1650;
            BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = canvas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(248, 249, 252));
            g.fillRect(0, 0, width, height);

            // Border & header simulating a scanned corporate offer letter
            g.setColor(new Color(25, 45, 90));
            g.fillRect(60, 60, width - 120, 120);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 34));
            g.drawString("INFOSYS CAREERS INDIA - PROVISIONAL OFFER LETTER", 95, 132);

            g.setColor(new Color(25, 25, 35));
            g.setFont(new Font("SansSerif", Font.PLAIN, 25));
            List<String> lines = List.of(
                    "Ref: INF-IND/2026/SCANNED-OFFER-8841          Date: 30 Nov 2026",
                    "From: hr@infosys-careers-india.com",
                    "",
                    "Dear Candidate,",
                    "",
                    "CONGRATULATIONS! You have been selected for the role of",
                    "Software Engineer (Work From Home) with no technical interview.",
                    "",
                    "Compensation Package: Rs. 24 LPA Work From Home",
                    "",
                    "MANDATORY ONBOARDING STEP:",
                    "To dispatch your corporate laptop and ID card, you must pay a",
                    "refundable security deposit and laptop fee of Rs. 15,000",
                    "within 2 hours via UPI to infosys.onboarding@ybl.",
                    "",
                    "Offer expires tonight! Limited slots remaining - pay immediately",
                    "and send your payment screenshot on WhatsApp only.",
                    "",
                    "Authorized Signatory,",
                    "Recruitment Desk - Infosys Careers India"
            );

            int y = 260;
            for (String line : lines) {
                if (line.startsWith("MANDATORY") || line.startsWith("CONGRATULATIONS")) {
                    g.setFont(new Font("SansSerif", Font.BOLD, 26));
                } else {
                    g.setFont(new Font("SansSerif", Font.PLAIN, 24));
                }
                g.drawString(line, 90, y);
                y += 52;
            }
            g.dispose();

            try (PDDocument doc = new PDDocument();
                 ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                PDImageXObject pdImage = LosslessFactory.createFromImage(doc, canvas);
                try (PDPageContentStream content = new PDPageContentStream(doc, page)) {
                    content.drawImage(pdImage, 0, 0, PDRectangle.A4.getWidth(), PDRectangle.A4.getHeight());
                }
                doc.save(baos);
                return baos.toByteArray();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate sample scanned PDF", e);
        }
    }

    private List<BufferedImage> collectImagesFromResources(PDResources resources) {
        List<BufferedImage> results = new ArrayList<>();
        if (resources == null) return results;
        for (COSName name : resources.getXObjectNames()) {
            try {
                PDXObject xObject = resources.getXObject(name);
                if (xObject instanceof PDImageXObject imageObj) {
                    if (imageObj.getWidth() >= 100 && imageObj.getHeight() >= 40) {
                        BufferedImage bImg = imageObj.getImage();
                        if (bImg != null) results.add(bImg);
                    }
                } else if (xObject instanceof PDFormXObject formObj) {
                    results.addAll(collectImagesFromResources(formObj.getResources()));
                }
            } catch (Exception ex) {
                log.debug("Skipping unreadable PDF XObject {}: {}", name, ex.getMessage());
            }
        }
        return results;
    }

    private String toPngDataUrl(BufferedImage image) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        String b64 = Base64.getEncoder().encodeToString(baos.toByteArray());
        return "data:image/png;base64," + b64;
    }

    public String computeSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((input == null ? "" : input).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public ForensicReport analyze(String companyNameInput, String recruiterEmail, String jobUrl, String offerText) {
        String normalizedText = offerText == null ? "" : offerText.trim();
        if (normalizedText.isBlank() && isBlank(recruiterEmail) && isBlank(jobUrl)) {
            throw new BadRequestException("Please provide offer text, recruiter email, job URL, or upload a PDF");
        }

        String hashSource = String.join("|",
                nullToEmpty(companyNameInput).trim().toLowerCase(),
                nullToEmpty(recruiterEmail).trim().toLowerCase(),
                nullToEmpty(jobUrl).trim().toLowerCase(),
                normalizedText);
        String offerTextHash = computeSha256(hashSource);

        List<ForensicFinding> findings = new ArrayList<>();
        int score = 70; // Neutral calibrated baseline

        // 1. Domain extraction (Recruiter email takes highest priority, then job URL, then text)
        String emailDomain = extractDomainFromEmail(recruiterEmail);
        if (emailDomain == null) {
            emailDomain = extractFirstEmailDomainFromText(normalizedText);
        }
        String urlDomain = extractDomainFromUrl(jobUrl);
        if (urlDomain == null) {
            urlDomain = extractFirstUrlDomainFromText(normalizedText);
        }

        String primaryDomain = emailDomain != null ? emailDomain : urlDomain;
        List<VerifiedCompany> knownCompanies = verifiedCompanyRepository.findAll();

        // 2. DNS + MX + Typosquatting Forensics
        DnsCheckResult dnsResult = inspectDomainAndDns(primaryDomain, urlDomain, knownCompanies);

        if (primaryDomain != null) {
            if (dnsResult.isFreeWebmail()) {
                score -= 28;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("DNS_MX")
                        .title("Free Webmail Recruiter Address")
                        .detail("Recruiter domain '" + primaryDomain + "' is a public webmail provider. Legitimate enterprises send official offers from corporate domains.")
                        .weightDelta(-28)
                        .build());
            } else {
                if (dnsResult.isMxValid() && dnsResult.isDnsValid()) {
                    score += 10;
                    findings.add(ForensicFinding.builder()
                            .type("GREEN_FLAG")
                            .category("DNS_MX")
                            .title("Valid Corporate DNS & MX Mail Servers")
                            .detail("Domain '" + primaryDomain + "' resolved valid DNS A-records and active MX mail exchangers (" +
                                    String.join(", ", dnsResult.getMxRecords().stream().limit(2).toList()) + ").")
                            .weightDelta(10)
                            .build());
                } else if (!dnsResult.isDnsValid()) {
                    score -= 22;
                    findings.add(ForensicFinding.builder()
                            .type("RED_FLAG")
                            .category("DNS_MX")
                            .title("Unresolvable or Non-Existent Domain")
                            .detail("Domain '" + primaryDomain + "' failed DNS A-record resolution, indicating a dead, spoofed, or newly fabricated domain.")
                            .weightDelta(-22)
                            .build());
                } else {
                    score -= 14;
                    findings.add(ForensicFinding.builder()
                            .type("RED_FLAG")
                            .category("DNS_MX")
                            .title("Missing Mail Exchanger (MX) Records")
                            .detail("Domain '" + primaryDomain + "' has no configured MX records to receive legitimate corporate email.")
                            .weightDelta(-14)
                            .build());
                }
            }

            // Lookalike / Typosquatting check
            if (dnsResult.getLookalikeTarget() != null) {
                score -= 32;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("TYPOSQUATTING")
                        .title("Lookalike / Typosquatting Domain Detected")
                        .detail("Domain '" + primaryDomain + "' closely mimics verified corporate domain '" +
                                dnsResult.getLookalikeTarget() + "' (edit distance: " + dnsResult.getLookalikeDistance() + "). Classic impersonation vector.")
                        .weightDelta(-32)
                        .build());
            } else if (!dnsResult.isFreeWebmail()) {
                Optional<VerifiedCompany> exactMatch = verifiedCompanyRepository.findByOfficialDomainIgnoreCase(primaryDomain);
                if (exactMatch.isPresent()) {
                    VerifiedCompany company = exactMatch.get();
                    if (Boolean.TRUE.equals(company.getCommunityFlagged())) {
                        score -= 20;
                        findings.add(ForensicFinding.builder()
                                .type("RED_FLAG")
                                .category("CROWD_LEDGER")
                                .title("Domain Flagged by Community Consensus")
                                .detail("Multiple verified community reports have flagged '" + primaryDomain + "' for suspicious recruitment activity.")
                                .weightDelta(-20)
                                .build());
                    } else if (Boolean.TRUE.equals(company.getIsVerified())) {
                        score += 18;
                        findings.add(ForensicFinding.builder()
                                .type("GREEN_FLAG")
                                .category("DNS_MX")
                                .title("Verified Official Corporate Domain")
                                .detail("Matches verified employer registry for " + company.getCompanyName() +
                                        (company.getCinNumber() != null ? " (CIN: " + company.getCinNumber() + ")" : "") + ".")
                                .weightDelta(18)
                                .build());
                    }
                }
            }

            // Check Crowd-Verified Scam Ledger for verified scam reports against this domain
            List<ScamReport> verifiedDomainScams = scamReportRepository.findByTargetDomainIgnoreCaseAndStatus(primaryDomain, ReportStatus.VERIFIED_SCAM);
            if (!verifiedDomainScams.isEmpty()) {
                int totalReports = verifiedDomainScams.stream().mapToInt(ScamReport::getReportCount).sum();
                score -= 35;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("CROWD_LEDGER")
                        .title("Confirmed in VerifyOffer Scam Ledger")
                        .detail("'" + primaryDomain + "' has " + totalReports + " confirmed scam report(s) verified by moderators.")
                        .weightDelta(-35)
                        .build());
            }
        } else {
            score -= 8;
            findings.add(ForensicFinding.builder()
                    .type("INFO")
                    .category("DNS_MX")
                    .title("No Sender Domain Provided")
                    .detail("No recruiter email or company domain URL was provided to run DNS/MX authenticity checks.")
                    .weightDelta(-8)
                    .build());
        }

        // Check if companyNameInput impersonates a verified company while using a mismatched/free domain
        if (!isBlank(companyNameInput) && primaryDomain != null && dnsResult.getLookalikeTarget() == null) {
            String normalizedCompany = companyNameInput.trim().toLowerCase();
            for (VerifiedCompany vc : knownCompanies) {
                String vcName = vc.getCompanyName().toLowerCase();
                if ((normalizedCompany.contains(vcName) || vcName.contains(normalizedCompany))
                        && normalizedCompany.length() >= 3
                        && !primaryDomain.equalsIgnoreCase(vc.getOfficialDomain())
                        && !JOB_PORTAL_DOMAINS.contains(primaryDomain)) {
                    score -= 22;
                    findings.add(ForensicFinding.builder()
                            .type("RED_FLAG")
                            .category("TYPOSQUATTING")
                            .title("Employer-Domain Mismatch")
                            .detail("Claims to represent '" + companyNameInput.trim() + "' (official domain: " + vc.getOfficialDomain() +
                                    "), but communication originates from '" + primaryDomain + "'.")
                            .weightDelta(-22)
                            .build());
                    break;
                }
            }
        }

        // 3. Weighted NLP / Keyword & Financial Trap Analyzer
        if (!normalizedText.isBlank()) {
            String lower = normalizedText.toLowerCase();

            // 3a. Upfront Payment / Fee Traps
            List<String> feeHits = matchPhrases(lower, List.of(
                    "security deposit", "laptop fee", "laptop deposit", "registration fee",
                    "registration charge", "training fee", "refundable bond", "bond fee",
                    "document verification fee", "verification charge", "id card fee",
                    "processing fee", "onboarding fee", "kit fee", "uniform fee",
                    "caution deposit", "software license fee"
            ));
            boolean mentionsPaymentRail = containsAny(lower, List.of(
                    "upi", "paytm", "phonepe", "gpay", "google pay", "qr code",
                    "neft", "imps", "pay ₹", "pay rs", "transfer rs", "transfer ₹"
            ));

            if (!feeHits.isEmpty()) {
                int delta = mentionsPaymentRail ? -42 : -34;
                score += delta;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("PAYMENT_TRAP")
                        .title("Upfront Fee / Financial Deposit Demand")
                        .detail("Detected high-risk fee demand keywords: " + String.join(", ", feeHits) +
                                (mentionsPaymentRail ? " alongside direct UPI/instant transfer instructions." : ". Legitimate employers never charge candidates for laptops, onboarding, or training."))
                        .weightDelta(delta)
                        .build());
            } else if (mentionsPaymentRail && containsAny(lower, List.of("deposit", "refundable", "charge", "fee", "amount"))) {
                score -= 28;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("PAYMENT_TRAP")
                        .title("Suspicious Payment Transfer Request")
                        .detail("Message references instant payment rails (UPI/Paytm/NEFT) in conjunction with fees or deposits.")
                        .weightDelta(-28)
                        .build());
            }

            // 3b. Urgency Coercion
            List<String> urgencyHits = matchPhrases(lower, List.of(
                    "pay within", "within 2 hours", "within 24 hours", "offer expires tonight",
                    "expires today", "limited slots", "pay immediately", "urgent payment",
                    "final reminder", "slot will be cancelled", "seat will be forfeited",
                    "respond within 1 hour", "pay before"
            ));
            if (!urgencyHits.isEmpty()) {
                score -= 18;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("URGENCY")
                        .title("Artificial Urgency & Coercion Pressure")
                        .detail("Detected high-pressure deadline tactics (" + String.join(", ", urgencyHits) +
                                ") commonly used to prevent candidates from verifying the offer.")
                        .weightDelta(-18)
                        .build());
            }

            // 3c. Unrealistic Fresher CTC Outliers & No-Interview Traps
            boolean lowBarrierRole = containsAny(lower, List.of(
                    "data entry", "copy paste", "typing job", "form filling", "whatsapp job",
                    "no interview", "without interview", "direct joining", "no technical round",
                    "part time", "daily payout"
            ));
            Double detectedLpa = extractMaxLpa(normalizedText);
            Double detectedMonthly = extractMaxMonthlyPay(normalizedText);

            if ((detectedLpa != null && detectedLpa >= 18.0 && (lowBarrierRole || lower.contains("work from home") || lower.contains("fresher")))
                    || (detectedMonthly != null && detectedMonthly >= 75000 && lowBarrierRole)) {
                score -= 25;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("CTC_OUTLIER")
                        .title("Unrealistic Compensation Outlier")
                        .detail("Promises unusually high compensation (" +
                                (detectedLpa != null ? detectedLpa + " LPA" : "₹" + detectedMonthly.intValue() + "/month") +
                                ") for a no-interview, WFH, or clerical/data-entry role.")
                        .weightDelta(-25)
                        .build());
            } else if (lowBarrierRole && containsAny(lower, List.of("selected", "congratulations", "offer letter"))) {
                score -= 15;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("CTC_OUTLIER")
                        .title("Direct Selection Without Interview")
                        .detail("Claims immediate selection or offer issuance without standard technical or HR interview rounds.")
                        .weightDelta(-15)
                        .build());
            }

            // 3d. Corporate Identifiers vs Informal Channels
            boolean hasCorporateIds = containsAny(lower, List.of("cin:", "cin ", "gstin", "registered office", "corporate office", "llpin"))
                    || Pattern.compile("(?i)[LU]\\d{5}[A-Z]{2}\\d{4}[A-Z]{3}\\d{6}").matcher(normalizedText).find();
            boolean whatsappOnly = containsAny(lower, List.of("whatsapp only", "message on whatsapp", "telegram", "t.me/"))
                    && !hasCorporateIds;

            if (hasCorporateIds) {
                score += 10;
                findings.add(ForensicFinding.builder()
                        .type("GREEN_FLAG")
                        .category("CORP_ID")
                        .title("Corporate Registration Identifiers Present")
                        .detail("Document includes verifiable corporate identifiers (CIN/GSTIN or registered office details).")
                        .weightDelta(10)
                        .build());
            } else if (normalizedText.length() > 180) {
                score -= 8;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("CORP_ID")
                        .title("Missing Corporate Identifiers")
                        .detail("Offer text omits statutory identifiers such as CIN, GSTIN, or a verifiable registered office address.")
                        .weightDelta(-8)
                        .build());
            }

            if (whatsappOnly) {
                score -= 14;
                findings.add(ForensicFinding.builder()
                        .type("RED_FLAG")
                        .category("CORP_ID")
                        .title("Informal Messaging Channel (WhatsApp/Telegram)")
                        .detail("Directs candidate exclusively to WhatsApp or Telegram rather than an official ATS or corporate email.")
                        .weightDelta(-14)
                        .build());
            }

            // 3e. Positive Legitimate Offer Signals
            List<String> legitSignals = matchPhrases(lower, List.of(
                    "background verification", "does not charge any fee", "never ask for money",
                    "equal opportunity employer", "probation period", "notice period",
                    "provident fund", "epf", "gratuity", "reporting manager"
            ));
            if (legitSignals.size() >= 2 && feeHits.isEmpty()) {
                score += 12;
                findings.add(ForensicFinding.builder()
                        .type("GREEN_FLAG")
                        .category("CORP_ID")
                        .title("Standard Enterprise HR Compliance Clauses")
                        .detail("Contains standard corporate onboarding clauses (" + String.join(", ", legitSignals.stream().limit(3).toList()) + ").")
                        .weightDelta(12)
                        .build());
            }
        }

        int finalScore = Math.max(0, Math.min(100, score));
        Verdict verdict = finalScore >= 75
                ? Verdict.VERIFIED_LEGITIMATE
                : (finalScore >= 40 ? Verdict.SUSPICIOUS_REVIEW_NEEDED : Verdict.HIGH_RISK_SCAM);

        List<String> safetyAdvice = buildSafetyAdvice(verdict, findings, dnsResult);
        String findingsJson = serializeFindings(findings);

        return ForensicReport.builder()
                .extractedText(normalizedText)
                .offerTextHash(offerTextHash)
                .authenticityScore(finalScore)
                .verdict(verdict)
                .dnsDetails(dnsResult)
                .findings(findings)
                .findingsJson(findingsJson)
                .safetyAdvice(safetyAdvice)
                .build();
    }

    public DnsCheckResult inspectDomainAndDns(String primaryDomain, String secondaryUrlDomain, List<VerifiedCompany> knownCompanies) {
        String domainToCheck = primaryDomain != null ? primaryDomain : secondaryUrlDomain;
        if (domainToCheck == null || domainToCheck.isBlank()) {
            return DnsCheckResult.builder()
                    .extractedDomain(null)
                    .dnsValid(false)
                    .mxValid(false)
                    .mxRecords(List.of())
                    .ipAddresses(List.of())
                    .freeWebmail(false)
                    .build();
        }

        String normalized = normalizeDomain(domainToCheck);
        boolean freeWebmail = FREE_WEBMAIL_DOMAINS.contains(normalized);

        List<String> ipAddresses = new ArrayList<>();
        boolean dnsValid = false;
        List<String> mxRecords = List.of();

        if (!freeWebmail) {
            CompletableFuture<List<String>> aFuture = CompletableFuture.supplyAsync(() -> {
                List<String> ips = new ArrayList<>();
                try {
                    InetAddress[] addresses = InetAddress.getAllByName(normalized);
                    for (InetAddress addr : addresses) {
                        ips.add(addr.getHostAddress());
                    }
                } catch (Exception ex) {
                    log.debug("DNS A-record lookup failed for {}: {}", normalized, ex.getMessage());
                }
                return ips;
            });

            CompletableFuture<List<String>> mxFuture = CompletableFuture.supplyAsync(() -> lookupMxRecords(normalized));

            try {
                ipAddresses = aFuture.get(1500, TimeUnit.MILLISECONDS);
                dnsValid = !ipAddresses.isEmpty();
            } catch (Exception ex) {
                log.debug("DNS A-record lookup timed out for {}", normalized);
                aFuture.cancel(true);
            }

            try {
                mxRecords = mxFuture.get(1500, TimeUnit.MILLISECONDS);
            } catch (Exception ex) {
                log.debug("MX lookup timed out for {}", normalized);
                mxFuture.cancel(true);
            }
        } else {
            dnsValid = true;
            mxRecords = List.of("public-webmail-mx");
        }
        boolean mxValid = !mxRecords.isEmpty();

        // Typosquatting / lookalike check against verified corporate domains
        String lookalikeTarget = null;
        Integer lookalikeDistance = null;

        if (!freeWebmail && !JOB_PORTAL_DOMAINS.contains(normalized)) {
            boolean exactVerified = knownCompanies.stream()
                    .anyMatch(c -> c.getOfficialDomain().equalsIgnoreCase(normalized));

            if (!exactVerified) {
                LookalikeMatch match = findBestLookalike(normalized, knownCompanies);
                if (match != null) {
                    lookalikeTarget = match.targetDomain;
                    lookalikeDistance = match.distance;
                }
            }
        }

        return DnsCheckResult.builder()
                .extractedDomain(normalized)
                .dnsValid(dnsValid)
                .mxValid(mxValid)
                .mxRecords(mxRecords)
                .ipAddresses(ipAddresses)
                .freeWebmail(freeWebmail)
                .lookalikeTarget(lookalikeTarget)
                .lookalikeDistance(lookalikeDistance)
                .build();
    }

    private List<String> lookupMxRecords(String domain) {
        List<String> mxList = new ArrayList<>();
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.dns.DnsContextFactory");
            env.put("com.sun.jndi.dns.timeout.initial", "1500");
            env.put("com.sun.jndi.dns.timeout.retries", "1");

            DirContext ctx = new InitialDirContext(env);
            Attributes attrs = ctx.getAttributes(domain, new String[]{"MX"});
            Attribute mxAttr = attrs.get("MX");
            if (mxAttr != null) {
                for (int i = 0; i < mxAttr.size(); i++) {
                    mxList.add(String.valueOf(mxAttr.get(i)));
                }
            }
            ctx.close();
        } catch (Exception ex) {
            log.debug("MX lookup failed for {}: {}", domain, ex.getMessage());
        }
        return mxList;
    }

    private record LookalikeMatch(String targetDomain, int distance) {}

    private LookalikeMatch findBestLookalike(String suspectDomain, List<VerifiedCompany> knownCompanies) {
        String suspectLabel = stripTld(suspectDomain);
        String strippedScamTokens = suspectLabel;
        for (String token : SCAM_SUBDOMAIN_TOKENS) {
            strippedScamTokens = strippedScamTokens.replace(token, "");
        }

        LookalikeMatch best = null;
        for (VerifiedCompany vc : knownCompanies) {
            String official = vc.getOfficialDomain().toLowerCase();
            String officialLabel = stripTld(official);

            // 1. Direct Levenshtein on full domain (e.g. inf0sys.com vs infosys.com, or tcs.co vs tcs.com)
            int fullDist = levenshtein(suspectDomain, official);
            if (fullDist >= 1 && fullDist <= 2) {
                if (best == null || fullDist < best.distance) {
                    best = new LookalikeMatch(official, fullDist);
                }
                continue;
            }

            // 2. Hyphenated / suffix-stuffed impersonation (e.g. infosys-careers-india.com, tcs-hiring.in)
            if (!strippedScamTokens.equals(suspectLabel) && officialLabel.length() >= 3) {
                int tokenDist = levenshtein(strippedScamTokens, officialLabel);
                if (tokenDist <= 1 || strippedScamTokens.equals(officialLabel)) {
                    int reportedDist = Math.max(1, levenshtein(suspectLabel, officialLabel));
                    if (best == null || reportedDist < best.distance) {
                        best = new LookalikeMatch(official, reportedDist);
                    }
                    continue;
                }
            }

            // 3. Brand label contained inside suspicious multi-word domain (e.g. wiprorecruitment.in)
            if (officialLabel.length() >= 4 && suspectLabel.contains(officialLabel)
                    && !suspectDomain.equals(official) && suspectLabel.length() > officialLabel.length()) {
                int labelDiff = suspectLabel.length() - officialLabel.length();
                if (best == null || labelDiff < best.distance) {
                    best = new LookalikeMatch(official, labelDiff);
                }
            }
        }
        return best;
    }

    public int levenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }
        return dp[a.length()][b.length()];
    }

    public String extractDomainFromEmail(String email) {
        if (isBlank(email)) return null;
        String trimmed = email.trim().toLowerCase();
        int atIdx = trimmed.lastIndexOf('@');
        if (atIdx < 0 || atIdx == trimmed.length() - 1) return null;
        return normalizeDomain(trimmed.substring(atIdx + 1));
    }

    public String extractDomainFromUrl(String url) {
        if (isBlank(url)) return null;
        String candidate = url.trim();
        if (!candidate.startsWith("http://") && !candidate.startsWith("https://")) {
            candidate = "https://" + candidate;
        }
        try {
            URI uri = URI.create(candidate);
            if (uri.getHost() != null) {
                return normalizeDomain(uri.getHost());
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String extractFirstEmailDomainFromText(String text) {
        if (isBlank(text)) return null;
        Matcher m = EMAIL_PATTERN.matcher(text);
        return m.find() ? normalizeDomain(m.group(1)) : null;
    }

    private String extractFirstUrlDomainFromText(String text) {
        if (isBlank(text)) return null;
        Matcher m = URL_PATTERN.matcher(text);
        return m.find() ? normalizeDomain(m.group(1)) : null;
    }

    public String normalizeDomain(String domain) {
        String d = domain.trim().toLowerCase();
        if (d.startsWith("www.")) d = d.substring(4);
        int slash = d.indexOf('/');
        if (slash > 0) d = d.substring(0, slash);
        int colon = d.indexOf(':');
        if (colon > 0) d = d.substring(0, colon);
        return d;
    }

    private String stripTld(String domain) {
        int dot = domain.indexOf('.');
        return dot > 0 ? domain.substring(0, dot) : domain;
    }

    private List<String> matchPhrases(String lowerText, List<String> phrases) {
        List<String> matched = new ArrayList<>();
        for (String phrase : phrases) {
            if (lowerText.contains(phrase)) {
                matched.add(phrase);
            }
        }
        return matched;
    }

    private boolean containsAny(String lowerText, List<String> tokens) {
        for (String token : tokens) {
            if (lowerText.contains(token)) return true;
        }
        return false;
    }

    private Double extractMaxLpa(String text) {
        Matcher m = CTC_LPA_PATTERN.matcher(text);
        Double max = null;
        while (m.find()) {
            try {
                double val = Double.parseDouble(m.group(1));
                if (max == null || val > max) max = val;
            } catch (NumberFormatException ignored) {
            }
        }
        return max;
    }

    private Double extractMaxMonthlyPay(String text) {
        Matcher m = MONTHLY_STIPEND_PATTERN.matcher(text);
        Double max = null;
        while (m.find()) {
            try {
                double val = Double.parseDouble(m.group(1).replace(",", ""));
                if (max == null || val > max) max = val;
            } catch (NumberFormatException ignored) {
            }
        }
        return max;
    }

    private List<String> buildSafetyAdvice(Verdict verdict, List<ForensicFinding> findings, DnsCheckResult dns) {
        List<String> advice = new ArrayList<>();
        if (verdict == Verdict.HIGH_RISK_SCAM) {
            advice.add("DO NOT pay any registration, laptop, training, or security deposit fee via UPI, bank transfer, or QR code.");
            advice.add("Do not share Aadhaar, PAN, passport scans, or banking OTPs with this sender.");
            if (dns.getLookalikeTarget() != null) {
                advice.add("Verify the opening directly on the official careers portal of " + dns.getLookalikeTarget() + ".");
            }
            advice.add("Report this recruiter contact and domain to the VerifyOffer Scam Ledger to warn other students.");
        } else if (verdict == Verdict.SUSPICIOUS_REVIEW_NEEDED) {
            advice.add("Cross-check the job requisition ID on the employer's official careers page before sharing personal documents.");
            advice.add("Request an official interview invite sent from the company's verified corporate domain.");
            advice.add("Walk away immediately if the recruiter introduces any refundable fee or training deposit later.");
        } else {
            advice.add("Domain, DNS/MX mail configuration, and offer clauses align with legitimate hiring standards.");
            advice.add("Still confirm your offer reference number inside the company's official candidate onboarding portal.");
        }
        return advice;
    }

    public String serializeFindings(List<ForensicFinding> findings) {
        try {
            return objectMapper.writeValueAsString(findings);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    public List<ForensicFinding> deserializeFindings(String json) {
        if (isBlank(json)) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
