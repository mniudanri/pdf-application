package com.app.pdf.controller;

import com.app.pdf.dto.response.PdfStubResponse;
import com.app.pdf.service.PdfService;
import com.app.pdf.shared.enums.SizeStrategy;
import com.app.pdf.shared.enums.VerticalAlign;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Validated
public final class PdfController {
    private final PdfService pdfService;

    public PdfController(PdfService pdfService) {
        this.pdfService = pdfService;
    }

    @PostMapping(value = "/pdf/image-to-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> convertImagesToPdf(
            @RequestPart("images") List<MultipartFile> images,
            @RequestParam(value = "sizeStrategy", defaultValue = "SMALLEST") SizeStrategy sizeStrategy,
            @RequestParam(value = "verticalAlign", defaultValue = "CENTER") VerticalAlign verticalAlign,
            @RequestParam(value = "customWidth", required = false) Float customWidth,
            @RequestParam(value = "customHeight", required = false) Float customHeight,
            @RequestParam(value = "trimWhitespace", defaultValue = "true") boolean trimWhitespace,
            @RequestParam(value = "adaptHeight", defaultValue = "true") boolean adaptHeight,
            @RequestParam(value = "forceStretch", defaultValue = "false") boolean forceStretch,
            @RequestParam(value = "outputName", defaultValue = "images-converted.pdf") String outputName
    ) {
        PdfStubResponse result = pdfService.convertImagesToPdf(images, sizeStrategy, verticalAlign, customWidth,
                customHeight, trimWhitespace, adaptHeight, forceStretch);

        return buildPdfResponse(result, outputName, "images-converted.pdf");
    }

    @PostMapping(value = "/pdf/merge", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> mergeSimple(
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam(value = "normalizeLengths", defaultValue = "false") boolean normalizeLengths,
            @RequestParam(value = "outputName", defaultValue = "merged.pdf") String outputName
    ) {
        PdfStubResponse result = pdfService.mergeWithoutSize(files, normalizeLengths);
        return buildPdfResponse(result, outputName, "merged.pdf");
    }

    @PostMapping(value = "/pdf/merge-custom", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> mergeCustom(
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam(value = "sizeStrategy", defaultValue = "SMALLEST") SizeStrategy sizeStrategy,
            @RequestParam(value = "verticalAlign", defaultValue = "CENTER") VerticalAlign verticalAlign,
            @RequestParam(value = "customWidth", required = false) Float customWidth,
            @RequestParam(value = "customHeight", required = false) Float customHeight,
            @RequestParam(value = "trimWhitespace", defaultValue = "true") boolean trimWhitespace,
            @RequestParam(value = "adaptHeight", defaultValue = "true") boolean adaptHeight,
            @RequestParam(value = "forceStretch", defaultValue = "false") boolean forceStretch,
            @RequestParam(value = "outputName", defaultValue = "merged-custom.pdf") String outputName
    ) {
        PdfStubResponse result = pdfService.mergeWithSize(files, sizeStrategy, verticalAlign, customWidth,
                customHeight, trimWhitespace, adaptHeight, forceStretch);

        return buildPdfResponse(result, outputName, "merged-custom.pdf");
    }

    @PostMapping(value = "/pdf/compress", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> compressPdf(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "level", defaultValue = "2") int level,
            @RequestParam(value = "outputName", defaultValue = "compressed.pdf") String outputName
    ) {
        PdfStubResponse result = pdfService.compress(file, level);
        return buildPdfResponse(result, outputName, "compressed.pdf");
    }

    @PostMapping(value = "/pdf/page-count", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestPart("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(Map.of("pageCount", pdfService.getPageCount(file)));
    }

    @PostMapping(value = "/pdf/page-preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> getPagePreview(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "pageIndex", defaultValue = "0") int pageIndex
    ) {
        PdfStubResponse result = pdfService.renderPagePreview(file, pageIndex);
        if (result.httpCode() != 200) {
            return ResponseEntity.status(result.httpCode()).contentType(MediaType.TEXT_PLAIN).body(result.content());
        }

        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(result.content());
    }

    @PostMapping(value = "/pdf/annotate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> annotatePdf(
            @RequestPart("file") MultipartFile file,
            @RequestPart("annotations") String annotationsJson,
            @RequestParam(value = "outputName", defaultValue = "signed.pdf") String outputName
    ) throws IOException {
        PdfStubResponse result = pdfService.applyAnnotations(file, annotationsJson);

        return buildPdfResponse(result, outputName, "signed.pdf");
    }

    /**
     * convert object response to array of byte
     * @param result, result from service
     * @param requestedName, requested file name
     * @param fallbackName, default file name
     * @return array of byte
     */
    private ResponseEntity<byte[]> buildPdfResponse(PdfStubResponse result, String requestedName, String fallbackName) {
        if (result.httpCode() != 200) {
            return ResponseEntity.status(result.httpCode()).contentType(MediaType.TEXT_PLAIN)
                    .body(result.content());
        }

        String baseName = (requestedName == null || requestedName.isBlank()) ? fallbackName : requestedName.trim();
        // strip invalid characters
        baseName = baseName.replaceAll("[\\\\/:*?\"<>|]", "_");
        String safeFilename = baseName.toLowerCase().endsWith(".pdf") ? baseName : baseName + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);

        // check encoder, otherwise convert to utf-8 characters
        boolean isAscii = StandardCharsets.US_ASCII.newEncoder().canEncode(safeFilename);
        ContentDisposition disposition = isAscii
                ? ContentDisposition.attachment().filename(safeFilename).build()
                : ContentDisposition.attachment().filename(safeFilename, StandardCharsets.UTF_8).build();

        headers.setContentDisposition(disposition);

        return ResponseEntity.ok().headers(headers).body(result.content());
    }
}