package com.app.pdf.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@Validated
public final class PdfController {

    @PostMapping(value = "/pdf/image-to-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> convertImagesToPdf() {
        // TODO: code implementation
        return null;
    }

    @PostMapping(value = "/pdf/merge", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> mergeSimple() {
        // TODO: code implementation
        return null;
    }

    @PostMapping(value = "/pdf/compress", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> compressPdf() {
        // TODO: code implementation
        return null;
    }
}