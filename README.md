# PDF Application

Convert images to PDF, merge documents with automatic margin trimming, compress embedded graphics, and place text or hand-drawn signatures onto pages.

This repository contains two subprojects built and run side by side:

- **`backend/`** — Java 21 and Spring Boot REST API powered by Apache PDFBox 3.0.1 (`backend/README.md`).
- **`frontend/`** — React 19, Vite, TypeScript, and Mantine browser interface (`frontend/README.md`).

The backend works independently as a plain HTTP API for `curl` or Postman; the frontend acts as a visual workspace without holding PDF logic itself.

## Quick start

Run the backend first, then start the frontend in a second terminal:

```bash
# Terminal 1: API service (http://localhost:8080)
cd backend
mvn spring-boot:run

# Terminal 2: Web console (http://localhost:5175)
cd frontend
npm install
npm run dev
```

Open `http://localhost:5175` and check the **backend** badge in the top bar—green indicates a healthy connection to `/actuator/health`.

## Request flow

```mermaid
flowchart LR
  UI["frontend/ (React + Mantine)"] -- "multipart files / JSON" --> API["backend/ (PdfController)"]
  API --> SVC["PdfService + PdfUtil (PDFBox 3)"]
  SVC -- "PDF bytes / PNG preview" --> UI
```

## Capabilities

- **Images to PDF:** Combines PNG, JPG, BMP, or GIF uploads, crops outer whitespace, normalizes widths, and adapts page heights.
- **Custom & Simple Merge:** Joins multiple PDFs while trimming blank margins and aligning content (`TOP`, `CENTER`, `BOTTOM`).
- **Compression:** Downsamples and re-encodes embedded raster images across three quality levels.
- **Sign & Annotate:** Renders page previews and overlays custom text labels plus transparent hand-drawn signatures.
