package com.verifyoffer.controller;

import com.verifyoffer.dto.OfferScanRequest;
import com.verifyoffer.dto.OfferScanResponse;
import com.verifyoffer.dto.PdfInspectionResponse;
import com.verifyoffer.service.OfferScanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/scans")
@RequiredArgsConstructor
public class OfferScanController {

    private final OfferScanService offerScanService;

    @PostMapping("/analyze")
    public ResponseEntity<OfferScanResponse> analyzeOffer(
            @RequestBody OfferScanRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(offerScanService.analyzeOffer(request, authentication));
    }

    @PostMapping(value = "/analyze-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<OfferScanResponse> analyzePdfOffer(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "companyNameInput", required = false) String companyNameInput,
            @RequestParam(value = "recruiterEmail", required = false) String recruiterEmail,
            @RequestParam(value = "jobUrl", required = false) String jobUrl,
            Authentication authentication) throws IOException {
        return ResponseEntity.ok(offerScanService.analyzePdfOffer(
                file, companyNameInput, recruiterEmail, jobUrl, authentication));
    }

    @PostMapping(value = "/inspect-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PdfInspectionResponse> inspectPdf(
            @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(offerScanService.inspectPdfForOcr(file));
    }

    @GetMapping(value = "/sample-scanned-pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadSampleScannedPdf() {
        byte[] pdfBytes = offerScanService.generateSampleScannedOfferPdf();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"scanned-scam-offer-sample.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/recent-stats")
    public ResponseEntity<Map<String, Object>> getRecentStats() {
        return ResponseEntity.ok(offerScanService.getPublicRecentStats());
    }
}
