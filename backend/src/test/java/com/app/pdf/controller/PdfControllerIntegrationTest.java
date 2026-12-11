package com.app.pdf.controller;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PdfControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void imageToPdfEndpoint_shouldConvertMultipleImagesAndSetCleanFilename() throws Exception {
        MockMultipartFile img1 = createPngPart("images", "receipt1.png", 200, 300, Color.DARK_GRAY);
        MockMultipartFile img2 = createPngPart("images", "receipt2.png", 300, 200, Color.BLUE);

        MvcResult result = mockMvc.perform(multipart("/api/v1/pdf/image-to-pdf")
                        .file(img1)
                        .file(img2)
                        .param("outputName", "combined-receipts"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"combined-receipts.pdf\""))
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            assertEquals(2, doc.getNumberOfPages());
        }
    }

    @Test
    void mergeCustomEndpoint_shouldMergePdfsAndReturnPdfStream() throws Exception {
        MockMultipartFile pdf1 = createPdfPart("files", "part1.pdf", "First Document");
        MockMultipartFile pdf2 = createPdfPart("files", "part2.pdf", "Second Document");

        MvcResult result = mockMvc.perform(multipart("/api/v1/pdf/merge-custom")
                        .file(pdf1)
                        .file(pdf2)
                        .param("sizeStrategy", "SMALLEST")
                        .param("trimWhitespace", "true")
                        .param("adaptHeight", "true")
                        .param("outputName", "final-merged.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"final-merged.pdf\""))
                .andReturn();

        try (PDDocument doc = Loader.loadPDF(result.getResponse().getContentAsByteArray())) {
            assertEquals(2, doc.getNumberOfPages());
        }
    }

    private MockMultipartFile createPngPart(String partName, String filename, int w, int h, Color color) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "PNG", baos);
        return new MockMultipartFile(partName, filename, MediaType.IMAGE_PNG_VALUE, baos.toByteArray());
    }

    private MockMultipartFile createPdfPart(String partName, String filename, String text) throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 750);
                cs.showText(text);
                cs.endText();
            }

            doc.save(baos);
            return new MockMultipartFile(partName, filename, MediaType.APPLICATION_PDF_VALUE, baos.toByteArray());
        }
    }

    @Test
    void compressEndpoint_shouldReturnBadRequestOnEmptyFile() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", MediaType.APPLICATION_PDF_VALUE, new byte[0]);

        mockMvc.perform(multipart("/api/v1/pdf/compress").file(empty).param("level", "2"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pageCountAndAnnotateEndpoints_shouldInspectAndSignPdf() throws Exception {
        MockMultipartFile pdf = createPdfPart("file", "form.pdf", "Applicant Name:");

        // verify /api/v1/pdf/page-count
        mockMvc.perform(multipart("/api/v1/pdf/page-count").file(pdf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageCount").value(1));

        // verify /api/v1/pdf/page-preview returns png bytes
        mockMvc.perform(multipart("/api/v1/pdf/page-preview").file(pdf).param("pageIndex", "0"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        // verify /api/v1/pdf/annotate applies JSON text overlay
        String annotationsJson = """
                [
                  {
                    "type": "TEXT",
                    "pageIndex": 0,
                    "xRatio": 0.35,
                    "yRatio": 0.15,
                    "widthRatio": 0.3,
                    "heightRatio": 0.05,
                    "text": "Test text",
                    "fontSize": 14,
                    "hexColor": "#000000"
                  }
                ]
                """;

        MockMultipartFile annotationsPart = new MockMultipartFile("annotations", "", MediaType.APPLICATION_JSON_VALUE, annotationsJson.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/pdf/annotate").file(pdf).file(annotationsPart).param("outputName", "signed-form.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"signed-form.pdf\""));
    }
}
