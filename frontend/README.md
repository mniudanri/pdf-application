# PDF Application

Web interface for the PDF Application Service built with React 19, Vite, TypeScript, and Mantine.

## Setup & Run

```bash
# Configure environment variables (or copy .env.example)
cp .env.example .env

export PDF_APP_BACKEND_API_BASE_URL=<BACKEND_URL>
export PDF_BACKEND_HEALTH_URL=/actuator/health
export PDF_BACKEND_REQUEST_TIMEOUT_MS=30000
export PDF_MAX_UPLOAD_BYTES=52428800

# Install packages
npm install

# Launch local dev server
npm run dev
```

Visit `http://localhost:5175`. Look at the top header for the **backend** status indicator—a green dot confirms the app successfully reached `http://localhost:8080/actuator/health`.

## Scripts

- `npm run dev` — Launches the local development server on port `5175` and forwards `/api` and `/actuator` calls to `:8080`.
- `npm run build` — Runs TypeScript checks and outputs the optimized bundle into `dist/`.
- `npm run preview` — Serves the compiled `dist/` bundle locally for verification.
- `npm run lint` — Runs ESLint checks, including module boundary rules (`types` -> `api` -> `components` -> `App`).

## Requirements

- Node.js v22 or newer
- npm
- Running `PDF Application Server` instance on port `8080`
