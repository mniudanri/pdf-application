# PDF Application Server

HTTP service for manipulating PDFs and images: convert images to PDF, merge documents with page-size normalization and whitespace trimming, compress embedded images, and sign or annotate pages.

All PDF processing, rendering, coordinate mapping, and resource cleanup live here.

## Tech Stacks
- Java 21
- Spring Boot 3.5+ (Web, Actuator)
- Apache PDFBox 3.0.1
- Maven

## Set Up
Prepare environment variables,
```bash
# enable cors for frontend web
export PDF_APP_FRONTEND_URL="<FRONTEND_URL>"
```
Please see the complete variables in [application.yml](src/main/resources/application.yml)

## Quick start
```bash
# Run on http://localhost:8080
mvn spring-boot:run
```

Verify the service is up:
```bash
curl http://localhost:8080/actuator/health
```

## Endpoints
All endpoints accept `multipart/form-data` and return raw `application/pdf` (or `image/png` / `application/json` for preview helpers) with `Content-Disposition` filenames.

| Method | Path                       | Description | Key Form Parts / Query Params |
| :--- |:---------------------------| :--- | :--- |
| `POST` | `/api/v1/pdf/image-to-pdf` | Convert multiple images (`PNG`, `JPG`, `BMP`, `GIF`) into a single PDF | `images` (files), `sizeStrategy` (`SMALLEST`), `trimWhitespace` (`true`), `adaptHeight` (`true`), `verticalAlign` (`CENTER`), `outputName` |
| `POST` | `/api/v1/pdf/merge`           | Concatenate PDFs in order with optional length normalization | `files` (PDFs), `normalizeLengths` (`false`), `outputName` |
| `POST` | `/api/v1/pdf/merge-custom`    | Merge PDFs with auto-crop whitespace trimming, custom sizing, and alignment | `files` (PDFs), `sizeStrategy`, `verticalAlign`, `customWidth`, `customHeight`, `trimWhitespace`, `adaptHeight`, `forceStretch`, `outputName` |
| `POST` | `/api/v1/pdf/compress`        | Downsample and recompress raster images inside a PDF | `file` (PDF), `level` (`1` light, `2` medium, `3` aggressive), `outputName` |
| `POST` | `/api/v1/pdf/page-count`      | Return total page count of an uploaded PDF | `file` (PDF) |
| `POST` | `/api/v1/pdf/page-preview`    | Render a 0-based PDF page as a 144 DPI PNG preview | `file` (PDF), `pageIndex` (`0`) |
| `POST` | `/api/v1/pdf/annotate`        | Overlay text labels and transparent PNG hand signatures onto PDF pages | `file` (PDF), `annotations` (JSON array), `outputName` |
| `GET` | `/actuator/health`         | Service health check | — |

## Example `curl` requests

### Convert multiple images to a zero-margin PDF

```bash
curl -X POST "http://localhost:8080/api/v1/pdf/image-to-pdf?outputName=receipts.pdf" \
  -F "images=@page1.png" \
  -F "images=@page2.jpg" \
  --output receipts.pdf
```

### Merge PDFs with whitespace trimmed to the smallest page width

```bash
curl -X POST "http://localhost:8080/api/v1/pdf/merge-custom?sizeStrategy=SMALLEST&trimWhitespace=true&adaptHeight=true&outputName=merged.pdf" \
  -F "files=@doc1.pdf" \
  -F "files=@doc2.pdf" \
  --output merged.pdf
```

### Compress a PDF (Level 2 · Medium)

```bash
curl -X POST "http://localhost:8080/api/v1/pdf/compress?level=2&outputName=smaller.pdf" \
  -F "file=@large.pdf" \
  --output smaller.pdf
```

### Sign and add text to a PDF

```bash
curl -X POST "http://localhost:8080/api/v1/pdf/annotate?outputName=signed.pdf" \
  -F "file=@contract.pdf" \
  -F 'annotations=[{"type":"TEXT","pageIndex":0,"xRatio":0.15,"yRatio":0.20,"text":"Mohammad Niudanri","fontSize":14,"hexColor":"#111827"}]' \
  --output signed.pdf
```

## Design notes
- **Whitespace trimming.** Source PDF pages are rendered at 72 DPI to detect tight non-white content bounds (`CropBox`), and `BufferedImage` inputs are cropped by alpha/luminance before layout calculation.
- **Coordinate mapping.** Annotations accept normalized top-left ratios (`0.0` to `1.0`) so browser previews map accurately onto bottom-left PDF point coordinates regardless of screen DPI.
- **Compression safety.** 1-bit monochrome stencil masks are skipped and alpha channels are flattened onto white RGB canvases so transparent graphics do not invert to black boxes.
