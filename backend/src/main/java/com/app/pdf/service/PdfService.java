package com.app.pdf.service;

import com.app.pdf.dto.TrimmedImage;
import com.app.pdf.dto.response.PdfStubResponse;
import com.app.pdf.shared.enums.SizeStrategy;
import com.app.pdf.shared.enums.VerticalAlign;
import com.app.pdf.shared.utils.PdfUtil;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.LayerUtility;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.util.Matrix;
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
     * Convert multiple images (png, jpg, etc.) into a PDF.
     * defaults: sizeStrategy = SMALLEST, verticalAlign = CENTER, trimWhitespace = true, adaptHeight = true.
     * see the defaults at {@link com.app.pdf.controller.PdfController#convertImagesToPdf(List, SizeStrategy, VerticalAlign, Float, Float, boolean, boolean, boolean, String)}
     */
    public PdfStubResponse convertImagesToPdf(List<MultipartFile> images, SizeStrategy sizeStrategy,
            VerticalAlign verticalAlign, Float customWidth, Float customHeight, boolean trimWhitespace,
            boolean adaptHeight, boolean forceStretch) {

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

    /**
     * Merges PDFs keeping original page dimensions unless normalizeLengths is true
     * @param files, request files
     * @param normalizeLengths, normalize length of all pages
     * @return return dto response
     */
    public PdfStubResponse mergeWithoutSize(List<MultipartFile> files, boolean normalizeLengths) {
        if (files == null || files.isEmpty()) {
            return PdfStubResponse.from(400, "application/pdf", "No files provided".getBytes());
        }

        if (normalizeLengths) {
            return mergeWithSize(files, SizeStrategy.SMALLEST, VerticalAlign.CENTER, null, null, true, true, false);
        }

        List<PDDocument> openSources = new ArrayList<>();
        try (PDDocument merged = new PDDocument()) {
            PDFMergerUtility merger = new PDFMergerUtility();

            for (MultipartFile file : files) {
                if (file.isEmpty()) {
                    return PdfStubResponse.from(400, "application/pdf", ("File is empty: " + file.getOriginalFilename()).getBytes());
                }

                byte[] fileBytes = file.getBytes();
                if (fileBytes.length == 0) {
                    return PdfStubResponse.from(400, "application/pdf", "File content length is 0".getBytes());
                }

                PDDocument source = Loader.loadPDF(fileBytes);
                openSources.add(source);
                merger.appendDocument(merged, source);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            merged.save(out);

            if (out.size() == 0) {
                return PdfStubResponse.from(500, "application/pdf", "Merged result is empty".getBytes());
            }

            return PdfStubResponse.from(200, "application/pdf", out.toByteArray());
        } catch (IOException e) {
            return PdfStubResponse.from(500, "application/pdf", ("Error: " + e.getMessage()).getBytes());
        } finally {
            closeAll(openSources);
        }
    }

    /**
     * merges PDF with full control over page sizing, whitespace trimming, dynamic height, and alignment.
     *
     * @param files           list of PDF files to merge
     * @param sizeStrategy    SMALLEST, LARGEST, FIRST_PAGE, or CUSTOM
     * @param verticalAlign   TOP, CENTER, or BOTTOM
     * @param customWidth     requested width, used for CUSTOM strategy
     * @param customHeight    requested height, used for CUSTOM strategy
     * @param trimWhitespace  decision whether to crop blank white margins around each source page's content
     * @param adaptHeight     decision whether to match target width and adjusts each page's height to leave zero blank margin
     * @param forceStretch    when forceStretch & adaptHeight are true, stretches content to fill target width and height
     */
    public PdfStubResponse mergeWithSize(List<MultipartFile> files, SizeStrategy sizeStrategy, VerticalAlign verticalAlign,
                                         Float customWidth, Float customHeight, boolean trimWhitespace,
                                         boolean adaptHeight, boolean forceStretch) {

        if (files == null || files.isEmpty()) {
            return PdfStubResponse.from(400, "application/pdf", "No files provided".getBytes());
        }

        List<PDDocument> openSources = new ArrayList<>();
        try (PDDocument merged = new PDDocument()) {
            for (MultipartFile file : files) {
                if (file.isEmpty()) {
                    return PdfStubResponse.from(400, "application/pdf", ("File is empty: " + file.getOriginalFilename()).getBytes());
                }
                openSources.add(Loader.loadPDF(file.getBytes()));
            }

            // crop whitespace on all pages if requested so size resolution uses actual content bounds
            List<List<PDRectangle>> croppedBoxesPerDoc = new ArrayList<>();
            for (PDDocument doc : openSources) {
                List<PDRectangle> docBoxes = new ArrayList<>();
                for (int i = 0; i < doc.getNumberOfPages(); i++) {
                    PDRectangle box = trimWhitespace
                            ? pdfUtil.detectContentBoundingBox(doc, i, 4f) // 4pt clean safety margin
                            : pdfUtil.getEffectivePageBox(doc.getPage(i));
                    docBoxes.add(box);
                }
                croppedBoxesPerDoc.add(docBoxes);
            }

            // resolve target dimensions
            PDRectangle targetSize = pdfUtil.resolveTargetSize(croppedBoxesPerDoc, sizeStrategy, customWidth, customHeight);
            VerticalAlign align = (verticalAlign != null) ? verticalAlign : VerticalAlign.CENTER;

            LayerUtility layerUtility = new LayerUtility(merged);

            // render each page onto the normalized canvas
            for (int docIdx = 0; docIdx < openSources.size(); docIdx++) {
                PDDocument source = openSources.get(docIdx);
                List<PDRectangle> docBoxes = croppedBoxesPerDoc.get(docIdx);

                for (int pageIdx = 0; pageIdx < source.getNumberOfPages(); pageIdx++) {
                    PDRectangle sourceBox = docBoxes.get(pageIdx);
                    PDFormXObject formXObject = layerUtility.importPageAsForm(source, pageIdx);

                    float targetWidth = targetSize.getWidth();
                    float sourceWidth = sourceBox.getWidth();
                    float sourceHeight = sourceBox.getHeight();

                    float scaleX;
                    float scaleY;
                    float finalPageHeight;

                    if (adaptHeight) {
                        // fit width uniformly and adapt page height so there is zero vertical whitespace
                        float uniformScale = targetWidth / sourceWidth;
                        scaleX = uniformScale;
                        scaleY = uniformScale;

                        finalPageHeight = sourceHeight * uniformScale;
                    } else {
                        // fit inside fixed targetWidth x targetHeight
                        float targetHeight = targetSize.getHeight();
                        scaleX = targetWidth / sourceWidth;
                        scaleY = targetHeight / sourceHeight;

                        if (!forceStretch) {
                            float uniformScale = Math.min(scaleX, scaleY);
                            scaleX = uniformScale;
                            scaleY = uniformScale;
                        }
                        finalPageHeight = targetHeight;
                    }
                    PDPage newPage = new PDPage(new PDRectangle(targetWidth, finalPageHeight));
                    merged.addPage(newPage);
                    float scaledWidth = sourceWidth * scaleX;
                    float scaledHeight = sourceHeight * scaleY;
                    float offsetX = (targetWidth - scaledWidth) / 2f;
                    float offsetY = adaptHeight ? 0f : switch (align) {
                        case TOP -> finalPageHeight - scaledHeight;
                        case CENTER -> (finalPageHeight - scaledHeight) / 2f;
                        case BOTTOM -> 0f;
                    };

                    // compensate for cropped lower-left coordinates
                    float translateX = offsetX - (sourceBox.getLowerLeftX() * scaleX);
                    float translateY = offsetY - (sourceBox.getLowerLeftY() * scaleY);
                    try (PDPageContentStream contentStream = new PDPageContentStream(merged, newPage)) {
                        Matrix matrix = new Matrix(scaleX, 0, 0, scaleY, translateX, translateY);
                        contentStream.transform(matrix);
                        contentStream.drawForm(formXObject);
                    }
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            merged.save(out);
            if (out.size() == 0) {
                return PdfStubResponse.from(500, "application/pdf", "Merged result is empty".getBytes());
            }
            return PdfStubResponse.from(200, "application/pdf", out.toByteArray());
        } catch (IOException e) {
            return PdfStubResponse.from(500, "application/pdf", ("Error: " + e.getMessage()).getBytes());
        } finally {
            closeAll(openSources);
        }
    }

    /**
     * Compresses embedded images inside a PDF based on compression level (1 = light, 2 = medium, 3+ = aggressive)
     *
     * @param file, file to be compressed
     * @param level, level compressing
     * @return dto response
     */
    public PdfStubResponse compress(MultipartFile file, int level) {
        if (file == null || file.isEmpty()) {
            return PdfStubResponse.from(400, "application/pdf", "File is empty".getBytes());
        }
        float jpegQuality = switch (level) {
            case 1 -> 0.85f;
            case 2 -> 0.65f;
            default -> 0.45f;
        };
        float scaleFactor = switch (level) {
            case 1 -> 0.90f;
            case 2 -> 0.75f;
            default -> 0.50f;
        };
        try (PDDocument document = Loader.loadPDF(file.getBytes());
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (PDPage page : document.getPages()) {
                pdfUtil.compressResources(document, page.getResources(), jpegQuality, scaleFactor);
            }
            document.save(out);
            if (out.size() == 0) {
                return PdfStubResponse.from(500, "application/pdf", "Compressed result is empty".getBytes());
            }
            return PdfStubResponse.from(200, "application/pdf", out.toByteArray());
        } catch (IOException e) {
            return PdfStubResponse.from(500, "application/pdf", ("Error: " + e.getMessage()).getBytes());
        }
    }

    /**
     * close all documents
     * @param documents list of document
     */
    public void closeAll(List<PDDocument> documents) {
        for (PDDocument doc : documents) {
            try {
                doc.close();
            } catch (IOException ignored) {
            }
        }
    }
}