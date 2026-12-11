package com.app.pdf.service;

import com.app.pdf.dto.TrimmedImage;
import com.app.pdf.dto.response.PdfStubResponse;
import com.app.pdf.shared.enums.SizeStrategy;
import com.app.pdf.shared.enums.VerticalAlign;
import com.app.pdf.shared.utils.PdfUtil;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfService {
    private final PdfUtil pdfUtil;

    public PdfService(PdfUtil pdfUtil) {
        this.pdfUtil = pdfUtil;
    }

    /**
     * Convert multiple images (png, jpg, etc.) into a pdf.
     * defaults: sizeStrategy = SMALLEST, verticalAlign = CENTER, trimWhitespace = true, adaptHeight = true.
     * see the defaults at {@link com.app.pdf.controller.PdfController#convertImagesToPdf(List, SizeStrategy, VerticalAlign, Float, Float, boolean, boolean, boolean, String)}
     */
    public PdfStubResponse convertImagesToPdf(List<MultipartFile> images, SizeStrategy sizeStrategy,
            VerticalAlign verticalAlign, Float customWidth, Float customHeight, boolean trimWhitespace,
            boolean adaptHeight, boolean forceStretch
    ) {
        // validate
        if (images == null || images.isEmpty()) {
            return PdfStubResponse.from(400, "application/pdf", "No image files provided".getBytes());
        }

        try (PDDocument document = new PDDocument()) {
            // list of captured error
            List<PdfStubResponse> listError = new ArrayList<>();
            List<TrimmedImage> processedImages = pdfUtil.generateTrimmedImage(images, trimWhitespace, listError);
            // return error founded
            if (!listError.isEmpty()) {
                return listError.getFirst();
            }

            // 2. Resolve target dimensions (defaults to SMALLEST)
            SizeStrategy effectiveStrategy = (sizeStrategy != null) ? sizeStrategy : SizeStrategy.SMALLEST;
            VerticalAlign align = (verticalAlign != null) ? verticalAlign : VerticalAlign.CENTER;
            PDRectangle targetSize = pdfUtil.resolveImageTargetSize(processedImages, effectiveStrategy, customWidth, customHeight);

            // 3. Draw each image onto its normalized PDF page
            for (TrimmedImage item : processedImages) {
                PDImageXObject pdImage = LosslessFactory.createFromImage(document, item.image());

                float targetWidth = targetSize.getWidth();
                float imgWidth = item.width();
                float imgHeight = item.height();

                float scaleX;
                float scaleY;
                float finalPageHeight;

                if (adaptHeight) {
                    float uniformScale = targetWidth / imgWidth;
                    scaleX = uniformScale;
                    scaleY = uniformScale;
                    finalPageHeight = imgHeight * uniformScale;
                } else {
                    float targetHeight = targetSize.getHeight();
                    scaleX = targetWidth / imgWidth;
                    scaleY = targetHeight / imgHeight;

                    if (!forceStretch) {
                        float uniformScale = Math.min(scaleX, scaleY);
                        scaleX = uniformScale;
                        scaleY = uniformScale;
                    }
                    finalPageHeight = targetHeight;
                }

                PDPage page = new PDPage(new PDRectangle(targetWidth, finalPageHeight));
                document.addPage(page);

                float drawWidth = imgWidth * scaleX;
                float drawHeight = imgHeight * scaleY;

                float x = (targetWidth - drawWidth) / 2f;
                float y = adaptHeight ? 0f : switch (align) {
                    case TOP -> finalPageHeight - drawHeight;
                    case CENTER -> (finalPageHeight - drawHeight) / 2f;
                    case BOTTOM -> 0f;
                };

                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    contentStream.drawImage(pdImage, x, y, drawWidth, drawHeight);
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);

            if (out.size() == 0) {
                return PdfStubResponse.from(500, "application/pdf", "Converted PDF is empty".getBytes());
            }

            return PdfStubResponse.from(200, "application/pdf", out.toByteArray());
        } catch (IOException e) {
            return PdfStubResponse.from(500, "application/pdf", ("Error: " + e.getMessage()).getBytes());
        }
    }
}