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
import org.apache.pdfbox.pdmodel.PDResources;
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
import static org.mockito.Mockito.*;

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

        // mock util response
        Mockito.when(pdfUtil.generateTrimmedImage(eq(images), eq(true), anyList()))
                .thenReturn(returnedImage);
        Mockito.when(pdfUtil.resolveImageTargetSize(eq(returnedImage), eq(SizeStrategy.SMALLEST), isNull(), isNull()))
                .thenReturn(returnedRectangle);

        PdfStubResponse response = pdfService.convertImagesToPdf(images, SizeStrategy.SMALLEST, VerticalAlign.CENTER,
                null, null, true, true, false);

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

    @Test
    void mergeWithSize_shouldNormalizePageSizesAndTrimMargins() throws IOException {
        MockMultipartFile smallPdf = createMockPdf("small.pdf", new PDRectangle(300, 400), "Small Doc");
        MockMultipartFile largePdf = createMockPdf("large.pdf", PDRectangle.A4, "Large Doc");
        List<MultipartFile> files = List.of(smallPdf, largePdf);

        // mock merge actions
        this.mockAndGenerateActualMergeRectangle(files, true, SizeStrategy.SMALLEST, null, null);

        PdfStubResponse response = pdfService.mergeWithSize(List.of(smallPdf, largePdf), SizeStrategy.SMALLEST, VerticalAlign.TOP,
                null, null, true, true, false);

        assertEquals(200, response.httpCode());

        try (PDDocument merged = Loader.loadPDF(response.content())) {
            assertEquals(2, merged.getNumberOfPages());
            float w1 = merged.getPage(0).getMediaBox().getWidth();
            float w2 = merged.getPage(1).getMediaBox().getWidth();

            assertEquals(w1, w2, 0.5f);
        }
    }

    @Test
    void compress_shouldReturnValidPdfAndRejectEmptyFile() throws IOException {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        PdfStubResponse badResponse = pdfService.compress(emptyFile, 2);
        assertEquals(400, badResponse.httpCode());
        // verify empty PDF did not call compress util
        verify(pdfUtil, times(0))
                .compressResources(any(PDDocument.class), any(PDResources.class), anyFloat(), anyFloat());


        MockMultipartFile validPdf = createMockPdf("doc.pdf", PDRectangle.A4, "Compressible Document");
        PdfStubResponse okResponse = pdfService.compress(validPdf, 2);
        assertEquals(200, okResponse.httpCode());
        // verify valid PDF processed in compress util 1 times
        verify(pdfUtil, times(1))
                .compressResources(any(PDDocument.class), any(PDResources.class), anyFloat(), anyFloat());

        try (PDDocument doc = Loader.loadPDF(okResponse.content())) {
            assertEquals(1, doc.getNumberOfPages());
        }
    }

    @Test
    void renderPagePreview_shouldReturnPngImageBytes() throws IOException {
        MockMultipartFile pdf = createMockPdf("preview.pdf", PDRectangle.A4, "Preview Page");

        PdfStubResponse response = pdfService.renderPagePreview(pdf, 0);

        assertEquals(200, response.httpCode());
        assertEquals("image/png", response.contentType());
        assertTrue(response.content().length > 100);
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

    private PDRectangle mockAndGenerateActualMergeRectangle(List<MultipartFile> files, boolean trimWhitespace, SizeStrategy sizeStrategy,
                      Float customWidth, Float customHeight) throws IOException {

        PdfUtil util = new PdfUtil();

        List<PDDocument> openSources = new ArrayList<>();
        try (PDDocument merged = new PDDocument()) {
            for (MultipartFile file : files) {
                if (file.isEmpty()) {
                    return null;
                }
                openSources.add(Loader.loadPDF(file.getBytes()));
            }

            // crop whitespace on all pages if requested so size resolution uses actual content bounds
            List<List<PDRectangle>> croppedBoxesPerDoc = new ArrayList<>();
            for (PDDocument doc : openSources) {
                List<PDRectangle> docBoxes = new ArrayList<>();
                for (int i = 0; i < doc.getNumberOfPages(); i++) {
                    PDRectangle box = trimWhitespace
                            ? this.mockAndGenerateDetectContentBoundingBox(util, doc, i)
                            : this.mockAndGenerateGetEffectivePageBox(util, doc.getPage(i));
                    docBoxes.add(box);
                }
                croppedBoxesPerDoc.add(docBoxes);
            }

            return this.mockAndGenerateResolveTargetSize(util, croppedBoxesPerDoc, sizeStrategy, customWidth, customHeight);
        }
    }

    // mock method PdfUtil#detectContentBoundingBox
    private PDRectangle mockAndGenerateDetectContentBoundingBox(PdfUtil util, PDDocument doc, int i) throws IOException {
        PDRectangle rec = util.detectContentBoundingBox(doc, i, 4f);
        lenient().doReturn(rec).when(pdfUtil).detectContentBoundingBox(any(PDDocument.class), eq(i), eq(4f));
//        Mockito.when(pdfUtil.detectContentBoundingBox(eq(doc), eq(i), eq(4f)))
//                        .thenReturn(rec);

        return rec;
    }

    // mock method PdfUtil#getEffectivePageBox
    private PDRectangle mockAndGenerateGetEffectivePageBox(PdfUtil util, PDPage page) throws IOException {
        PDRectangle rec = util.getEffectivePageBox(page);
        lenient().doReturn(rec).when(pdfUtil).getEffectivePageBox(eq(page));

        return rec;
    }

    // mock method PdfUtil#getEffectivePageBox
    private PDRectangle mockAndGenerateResolveTargetSize(PdfUtil util, List<List<PDRectangle>> boxesPerDoc, SizeStrategy strategy,
                                                         Float customWidth, Float customHeight) throws IOException {
        PDRectangle rec = util.resolveTargetSize(boxesPerDoc, strategy, customWidth, customHeight);
        lenient().doReturn(rec).when(pdfUtil).resolveTargetSize(anyList(), eq(strategy), eq(customWidth), eq(customHeight));

        return rec;
    }
}
