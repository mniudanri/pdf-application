package com.app.pdf.service;

import com.app.pdf.dto.TrimmedImage;
import com.app.pdf.dto.response.PdfStubResponse;
import com.app.pdf.shared.enums.SizeStrategy;
import com.app.pdf.shared.enums.VerticalAlign;
import com.app.pdf.shared.utils.PdfUtil;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class PdfServiceTest {

    @InjectMocks
    private PdfService pdfService;

    @Mock
    PdfUtil pdfUtil;

    @Test
    void convertImagesToPdf_shouldTrimWhitespaceAndMatchSmallestWidth() throws IOException {
        // Image 1: 400x400 white canvas with a 100x200 red box in the center
        MockMultipartFile img1 = createMockImage("img1.png", "png", 400, 400, 150, 100, 100, 200, Color.RED);
        // Image 2: 800x600 white canvas with a 200x100 blue box in the center
        MockMultipartFile img2 = createMockImage("img2.png", "png", 800, 600, 300, 250, 200, 100, Color.BLUE);
        List<MultipartFile> images = List.of(img1, img2);

        // prepare returned image from util
        PdfUtil util = new PdfUtil();
        List<TrimmedImage> returnedImage = util.generateTrimmedImage(images, true, new ArrayList<>());
        PDRectangle returnedRectangle = util.resolveImageTargetSize(returnedImage, SizeStrategy.SMALLEST, null, null);

        Mockito.when(pdfUtil.generateTrimmedImage(eq(images), eq(true), anyList()))
                .thenReturn(returnedImage);
        Mockito.when(pdfUtil.resolveImageTargetSize(eq(returnedImage), eq(SizeStrategy.SMALLEST), isNull(), isNull()))
                .thenReturn(returnedRectangle);

        PdfStubResponse response = pdfService.convertImagesToPdf(
                images,
                SizeStrategy.SMALLEST,
                VerticalAlign.CENTER,
                null,
                null,
                true,
                true,
                false
        );

        assertEquals(200, response.httpCode());
        assertNotNull(response.content());
        verify(pdfUtil, times(1)).generateTrimmedImage(eq(images), eq(true), anyList());
        verify(pdfUtil, times(1))
                .resolveImageTargetSize(eq(returnedImage), eq(SizeStrategy.SMALLEST), isNull(), isNull());

        try (PDDocument resultDoc = Loader.loadPDF(response.content())) {
            assertEquals(2, resultDoc.getNumberOfPages());

            PDRectangle page1Box = resultDoc.getPage(0).getMediaBox();
            PDRectangle page2Box = resultDoc.getPage(1).getMediaBox();

            // Both pages must share the exact same trimmed width (100px + 8px padding = 108)
            assertEquals(page1Box.getWidth(), page2Box.getWidth(), 0.5f);
            // Page 1 is taller than wide; Page 2 is wider than tall (adapted heights)
            assertTrue(page1Box.getHeight() > page1Box.getWidth());
            assertTrue(page2Box.getHeight() < page2Box.getWidth());
        }
    }

    private MockMultipartFile createMockImage(String filename, String format, int canvasW, int canvasH,
                                              int boxX, int boxY, int boxW, int boxH, Color boxColor) throws IOException {

        BufferedImage img = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, canvasW, canvasH);
        g.setColor(boxColor);
        g.fillRect(boxX, boxY, boxW, boxH);
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, format.toUpperCase(), baos);
        return new MockMultipartFile("images", filename, "image/" + format, baos.toByteArray());
    }

    private MockMultipartFile createMockPdf(String filename, PDRectangle size, String text) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(size);
            doc.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, size.getHeight() - 60);
                cs.showText(text);
                cs.endText();
            }

            doc.save(baos);
            return new MockMultipartFile("files", filename, "application/pdf", baos.toByteArray());
        }
    }
}
