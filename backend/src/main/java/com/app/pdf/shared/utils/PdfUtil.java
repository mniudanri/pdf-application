package com.app.pdf.shared.utils;

import com.app.pdf.dto.TrimmedImage;
import com.app.pdf.dto.response.PdfStubResponse;
import com.app.pdf.shared.enums.SizeStrategy;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class PdfUtil {
    public List<TrimmedImage> generateTrimmedImage(List<MultipartFile> images, boolean trimWhitespace, List<PdfStubResponse> responseOutput) throws IOException {
        List<TrimmedImage> trimmedImages = new ArrayList<>();
        // read and trim blank whitespace from every uploaded image
        for (MultipartFile file : images) {
            if (file.isEmpty()) {
                // add error file empty and return null
                responseOutput.add(
                        PdfStubResponse.from(400, "application/pdf",
                                ("Image file is empty: " + file.getOriginalFilename()).getBytes()));
                return null;
            }

            BufferedImage rawImage = ImageIO.read(file.getInputStream());
            if (rawImage == null) {
                // add error file invalid/corrupted and return null
                responseOutput.add(
                    PdfStubResponse.from(400, "application/pdf",
                            ("Unsupported or unreadable image format: " + file.getOriginalFilename()).getBytes()));
                return null;
            }

            BufferedImage finalImg = trimWhitespace ? trimImageWhitespace(rawImage, 4) : rawImage;
            trimmedImages.add(new TrimmedImage(finalImg, finalImg.getWidth(), finalImg.getHeight()));
        }
        return trimmedImages;
    }

    /**
     * generate pdf rectangle based on targeted sizes
     * @param images, trimmed image
     * @param strategy, strategy (smallest, largest, etc.)
     * @param customWidth, target width, for custom strategy only
     * @param customHeight, target height, for custom strategy only
     * @return rectangle
     */
    public PDRectangle resolveImageTargetSize(List<TrimmedImage> images, SizeStrategy strategy,
                                               Float customWidth, Float customHeight) {
        if (strategy == SizeStrategy.CUSTOM) {
            float width = (customWidth != null && customWidth > 0) ? customWidth : PDRectangle.A4.getWidth();
            float height = (customHeight != null && customHeight > 0) ? customHeight : PDRectangle.A4.getHeight();
            return new PDRectangle(width, height);
        }

        PDRectangle chosen = null;

        for (TrimmedImage img : images) {
            if (strategy == SizeStrategy.FIRST_PAGE) {
                return new PDRectangle(img.width(), img.height());
            }

            if (chosen == null) {
                chosen = new PDRectangle(img.width(), img.height());
                continue;
            }

            float currentArea = (float) img.width() * img.height();
            float chosenArea = chosen.getWidth() * chosen.getHeight();

            if (strategy == SizeStrategy.SMALLEST && currentArea < chosenArea) {
                chosen = new PDRectangle(img.width(), img.height());
            } else if (strategy == SizeStrategy.LARGEST && currentArea > chosenArea) {
                chosen = new PDRectangle(img.width(), img.height());
            }
        }

        return (chosen != null) ? chosen : PDRectangle.A4;
    }

    /**
     * re-create box rectangle based on given strategy
     * @param boxesPerDoc, list page/rectangle per input images
     * @param strategy, strategy
     * @param customWidth, width used for CUSTOM strategy
     * @param customHeight, width used for CUSTOM strategy
     * @return rectangle
     */
    public PDRectangle resolveTargetSize(
            List<List<PDRectangle>> boxesPerDoc,
            SizeStrategy strategy,
            Float customWidth,
            Float customHeight
    ) {
        SizeStrategy effectiveStrategy = (strategy != null) ? strategy : SizeStrategy.SMALLEST;

        if (effectiveStrategy == SizeStrategy.CUSTOM) {
            float width = (customWidth != null && customWidth > 0) ? customWidth : PDRectangle.A4.getWidth();
            float height = (customHeight != null && customHeight > 0) ? customHeight : PDRectangle.A4.getHeight();
            return new PDRectangle(width, height);
        }

        PDRectangle chosen = null;

        for (List<PDRectangle> docBoxes : boxesPerDoc) {
            for (PDRectangle box : docBoxes) {
                if (effectiveStrategy == SizeStrategy.FIRST_PAGE) {
                    return new PDRectangle(box.getWidth(), box.getHeight());
                }

                if (chosen == null) {
                    chosen = new PDRectangle(box.getWidth(), box.getHeight());
                    continue;
                }

                float currentArea = box.getWidth() * box.getHeight();
                float chosenArea = chosen.getWidth() * chosen.getHeight();

                if (effectiveStrategy == SizeStrategy.SMALLEST && currentArea < chosenArea) {
                    chosen = new PDRectangle(box.getWidth(), box.getHeight());
                } else if (effectiveStrategy == SizeStrategy.LARGEST && currentArea > chosenArea) {
                    chosen = new PDRectangle(box.getWidth(), box.getHeight());
                }
            }
        }

        return (chosen != null) ? chosen : PDRectangle.A4;
    }

    /**
     * crop blank space margin when trimming pages
     *
     * @param doc, document contains pages
     * @param pageIndex, cursor index page
     * @param paddingPts, padding to crop
     * @return return pdf rectangle
     */
    public PDRectangle detectContentBoundingBox(PDDocument doc, int pageIndex, float paddingPts) throws IOException {
        PDPage page = doc.getPage(pageIndex);
        PDRectangle mediaBox = getEffectivePageBox(page);
        PDFRenderer renderer = new PDFRenderer(doc);
        BufferedImage image = renderer.renderImageWithDPI(pageIndex, 72f);
        int width = image.getWidth();
        int height = image.getHeight();
        int minX = width;
        int minY = height;
        int maxX = 0;
        int maxY = 0;
        boolean hasContent = false;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                if (r < 250 || g < 250 || b < 250) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                    hasContent = true;
                }
            }
        }
        if (!hasContent) {
            return mediaBox;
        }

        float cropX = Math.max(mediaBox.getLowerLeftX(), mediaBox.getLowerLeftX() + minX - paddingPts);
        float cropY = Math.max(mediaBox.getLowerLeftY(), mediaBox.getLowerLeftY() + (height - maxY - 1) - paddingPts);
        float cropWidth = Math.min(mediaBox.getWidth() - (cropX - mediaBox.getLowerLeftX()), (maxX - minX + 1) + (paddingPts * 2));
        float cropHeight = Math.min(mediaBox.getHeight() - (cropY - mediaBox.getLowerLeftY()), (maxY - minY + 1) + (paddingPts * 2));

        PDRectangle croppedBox = new PDRectangle(cropX, cropY, cropWidth, cropHeight);
        page.setCropBox(croppedBox);

        return croppedBox;
    }

    /**
     * get optimal rectangle based on crop size
     * @param page, page contain crop location indexes
     * @return rectangle
     */
    public PDRectangle getEffectivePageBox(PDPage page) {
        PDRectangle box = (page.getCropBox() != null) ? page.getCropBox() : page.getMediaBox();
        int rotation = page.getRotation();
        if (rotation == 90 || rotation == 270) {
            return new PDRectangle(box.getLowerLeftY(), box.getLowerLeftX(), box.getHeight(), box.getWidth());
        }
        return box;
    }

    /**
     * Compress document resource based on multiple scale factor
     * this function calling recursive per each PDF page
     * @param document, document
     * @param resources, resource pdf compressed
     * @param jpegQuality, percentage jpg to be compressed
     * @param scaleFactor, multiply factor
     */
    public void compressResources(PDDocument document, PDResources resources, float jpegQuality, float scaleFactor) throws IOException {
        if (resources == null) {
            return;
        }
        for (COSName xObjectName : resources.getXObjectNames()) {
            PDXObject xObject = resources.getXObject(xObjectName);
            if (xObject instanceof PDImageXObject imageXObject) {
                if (imageXObject.isStencil() || imageXObject.getBitsPerComponent() == 1) {
                    continue;
                }
                BufferedImage originalImage = imageXObject.getImage();
                if (originalImage == null) {
                    continue;
                }
                int newWidth = Math.max(1, Math.round(originalImage.getWidth() * scaleFactor));
                int newHeight = Math.max(1, Math.round(originalImage.getHeight() * scaleFactor));
                BufferedImage resizedImage = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
                Graphics2D g2d = resizedImage.createGraphics();
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2d.setColor(Color.WHITE);
                g2d.fillRect(0, 0, newWidth, newHeight);
                g2d.drawImage(originalImage, 0, 0, newWidth, newHeight, null);
                g2d.dispose();
                PDImageXObject compressedImage = JPEGFactory.createFromImage(document, resizedImage, jpegQuality);
                resources.put(xObjectName, compressedImage);
            } else if (xObject instanceof PDFormXObject formXObject) {
                compressResources(document, formXObject.getResources(), jpegQuality, scaleFactor);
            }
        }
    }

    /**
     * get color from hex format
     * @param hex, string
     * @return Color
     */
    public Color parseHexColor(String hex) {
        if (hex == null || hex.isBlank()) {
            return Color.BLACK;
        }
        try {
            return Color.decode(hex.startsWith("#") ? hex : "#" + hex);
        } catch (NumberFormatException e) {
            return Color.BLACK;
        }
    }

    /**
     * Trims white or fully transparent outer margins from a BufferedImage.
     *
     * @param image, original buffered image (png, jpg, etc.)
     * @param paddingPx, padding length
     * @return trimmed buffered image
     */
    private BufferedImage trimImageWhitespace(BufferedImage image, int paddingPx) {
        int width = image.getWidth();
        int height = image.getHeight();

        int minX = width;
        int minY = height;
        int maxX = 0;
        int maxY = 0;
        boolean hasContent = false;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x, y);
                int alpha = (argb >> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;

                // Treat transparent pixels or near-white pixels (>= 250) as empty margin
                boolean isTransparent = alpha < 10;
                boolean isWhite = (r >= 250 && g >= 250 && b >= 250);

                if (!isTransparent && !isWhite) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                    hasContent = true;
                }
            }
        }

        if (!hasContent) {
            return image;
        }

        int cropX = Math.max(0, minX - paddingPx);
        int cropY = Math.max(0, minY - paddingPx);
        int cropRight = Math.min(width - 1, maxX + paddingPx);
        int cropBottom = Math.min(height - 1, maxY + paddingPx);

        int cropWidth = cropRight - cropX + 1;
        int cropHeight = cropBottom - cropY + 1;

        return image.getSubimage(cropX, cropY, cropWidth, cropHeight);
    }
}
