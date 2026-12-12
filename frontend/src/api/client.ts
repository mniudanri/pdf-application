import type { PdfDownloadResult } from '../types/pdf';

const API_BASE_URL = (import.meta.env.PDF_BACKEND_API_BASE_URL || '').replace(/\/$/, '');
const TIMEOUT_MS = Number(import.meta.env.PDF_BACKEND_REQUEST_TIMEOUT_MS || 30000);
const MAX_UPLOAD_BYTES = Number(import.meta.env.PDF_MAX_UPLOAD_BYTES || 52428800);

export function validateUploadSize(files: File[]): void {
  const totalBytes = files.reduce((sum, file) => sum + file.size, 0);
  if (totalBytes > MAX_UPLOAD_BYTES) {
    const maxMb = (MAX_UPLOAD_BYTES / (1024 * 1024)).toFixed(1);
    const actualMb = (totalBytes / (1024 * 1024)).toFixed(1);
    throw new Error(`Total upload size (${actualMb} MB) exceeds the ${maxMb} MB limit.`);
  }
}

function extractFilename(contentDisposition: string | null, fallback: string): string {
  if (!contentDisposition) return fallback;
  const match = contentDisposition.match(/filename\*?=(?:UTF-8'')?"?([^";\n]+)"?/i);
  return match?.[1] ? decodeURIComponent(match[1].trim()) : fallback;
}

export async function postMultipartForPdf(
  path: string,
  formData: FormData,
  fallbackFilename: string
): Promise<PdfDownloadResult> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);

  try {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      method: 'POST',
      body: formData,
      signal: controller.signal,
    });

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(errorText || `Request failed with status ${response.status}`);
    }

    const blob = await response.blob();
    const filename = extractFilename(response.headers.get('Content-Disposition'), fallbackFilename);

    return {
      blob,
      filename,
      sizeBytes: blob.size,
    };
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw new Error(`Backend request timed out after ${TIMEOUT_MS / 1000}s.`);
    }
    throw err;
  } finally {
    clearTimeout(timer);
  }
}

export function triggerBrowserDownload(result: PdfDownloadResult): void {
  const objectUrl = URL.createObjectURL(result.blob);
  const link = document.createElement('a');
  link.href = objectUrl;
  link.download = result.filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(objectUrl);
}
