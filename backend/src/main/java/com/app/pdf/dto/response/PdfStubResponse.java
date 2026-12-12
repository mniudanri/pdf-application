package com.app.pdf.dto.response;

public record PdfStubResponse(
        int httpCode,
        String contentType,
        byte[] content
) {
    public static PdfStubResponse from(int httpCode, String contentType, byte[] content) {
        return new PdfStubResponse(httpCode, contentType, content);
    }
}
