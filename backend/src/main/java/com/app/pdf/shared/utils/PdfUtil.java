package com.app.pdf.shared.utils;

import com.app.pdf.dto.TrimmedImage;
import com.app.pdf.dto.response.PdfStubResponse;
import com.app.pdf.shared.enums.SizeStrategy;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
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
