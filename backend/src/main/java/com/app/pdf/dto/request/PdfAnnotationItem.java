package com.app.pdf.dto.request;

public record PdfAnnotationItem(
        String type,           // "TEXT" or "SIGNATURE"
        int pageIndex,         // 0-based page number
        float xRatio,          // 0.0 to 1.0 from left edge
        float yRatio,          // 0.0 to 1.0 from top edge
        float widthRatio,      // 0.0 to 1.0 (used for signature width)
        float heightRatio,     // 0.0 to 1.0 (used for signature height)
        String text,           // text content when type == "TEXT"
        Float fontSize,        // font size in PDF points (default 12f)
        String hexColor,       // e.g. "#000000" or "#1A365D"
        String signatureBase64 // data URL or raw Base64 PNG when type == "SIGNATURE"
) {}
