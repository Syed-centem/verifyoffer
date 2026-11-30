package com.verifyoffer.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PdfInspectionResponse {
    private int pageCount;
    private String nativeText;
    private int embeddedImageCount;
    private boolean ocrRecommended;
    private List<ExtractedPdfImage> images;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExtractedPdfImage {
        private int pageNumber;
        private String sourceType; // SCANNED_PAGE or EMBEDDED_IMAGE
        private int width;
        private int height;
        private String dataUrl;
    }
}
