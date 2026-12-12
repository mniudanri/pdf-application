import { postMultipartForPdf, validateUploadSize } from './client';
import type { PdfAnnotationItem, PdfDownloadResult, SizeStrategy, VerticalAlign } from '../types/pdf';

const API_BASE_URL = (import.meta.env.PDF_BACKEND_API_BASE_URL || '').replace(/\/$/, '');
const HEALTH_URL = import.meta.env.PDF_BACKEND_HEALTH_URL || '/actuator/health';

export async function checkBackendHealth(): Promise<boolean> {
  try {
    const res = await fetch(`${API_BASE_URL}${HEALTH_URL}`);
    return res.ok;
  } catch {
    return false;
  }
}

export function convertImagesToPdf(params: {
  images: File[];
  sizeStrategy: SizeStrategy;
  verticalAlign: VerticalAlign;
  customWidth?: number;
  customHeight?: number;
  trimWhitespace: boolean;
  adaptHeight: boolean;
  forceStretch: boolean;
  outputName: string;
}): Promise<PdfDownloadResult> {
  validateUploadSize(params.images);

  const formData = new FormData();
  params.images.forEach((img) => formData.append('images', img));

  const query = new URLSearchParams({
    sizeStrategy: params.sizeStrategy,
    verticalAlign: params.verticalAlign,
    trimWhitespace: String(params.trimWhitespace),
    adaptHeight: String(params.adaptHeight),
    forceStretch: String(params.forceStretch),
    outputName: params.outputName || 'images-converted.pdf',
  });

  if (params.sizeStrategy === 'CUSTOM') {
    if (params.customWidth) query.set('customWidth', String(params.customWidth));
    if (params.customHeight) query.set('customHeight', String(params.customHeight));
  }

  return postMultipartForPdf(
    `/api/v1/pdf/image-to-pdf?${query.toString()}`,
    formData,
    params.outputName || 'images-converted.pdf'
  );
}

export function mergeSimplePdfs(params: {
  files: File[];
  normalizeLengths: boolean;
  outputName: string;
}): Promise<PdfDownloadResult> {
  validateUploadSize(params.files);

  const formData = new FormData();
  params.files.forEach((f) => formData.append('files', f));

  const query = new URLSearchParams({
    normalizeLengths: String(params.normalizeLengths),
    outputName: params.outputName || 'merged.pdf',
  });

  return postMultipartForPdf(
    `/api/v1/pdf/merge?${query.toString()}`,
    formData,
    params.outputName || 'merged.pdf'
  );
}

export function mergeCustomPdfs(params: {
  files: File[];
  sizeStrategy: SizeStrategy;
  verticalAlign: VerticalAlign;
  customWidth?: number;
  customHeight?: number;
  trimWhitespace: boolean;
  adaptHeight: boolean;
  forceStretch: boolean;
  outputName: string;
}): Promise<PdfDownloadResult> {
  validateUploadSize(params.files);

  const formData = new FormData();
  params.files.forEach((f) => formData.append('files', f));

  const query = new URLSearchParams({
    sizeStrategy: params.sizeStrategy,
    verticalAlign: params.verticalAlign,
    trimWhitespace: String(params.trimWhitespace),
    adaptHeight: String(params.adaptHeight),
    forceStretch: String(params.forceStretch),
    outputName: params.outputName || 'merged-custom.pdf',
  });

  if (params.sizeStrategy === 'CUSTOM') {
    if (params.customWidth) query.set('customWidth', String(params.customWidth));
    if (params.customHeight) query.set('customHeight', String(params.customHeight));
  }

  return postMultipartForPdf(
    `/api/v1/pdf/merge-custom?${query.toString()}`,
    formData,
    params.outputName || 'merged-custom.pdf'
  );
}

export function compressPdf(params: {
  file: File;
  level: number;
  outputName: string;
}): Promise<PdfDownloadResult> {
  validateUploadSize([params.file]);

  const formData = new FormData();
  formData.append('file', params.file);

  const query = new URLSearchParams({
    level: String(params.level),
    outputName: params.outputName || 'compressed.pdf',
  });

  return postMultipartForPdf(
    `/api/v1/pdf/compress?${query.toString()}`,
    formData,
    params.outputName || 'compressed.pdf'
  );
}

export async function fetchPdfPageCount(file: File): Promise<number> {
  const formData = new FormData();
  formData.append('file', file);
  const res = await fetch(`${API_BASE_URL}/api/v1/pdf/page-count`, { method: 'POST', body: formData });
  if (!res.ok) throw new Error(await res.text());
  const data = (await res.json()) as { pageCount: number };
  return data.pageCount;
}

export async function fetchPdfPagePreviewUrl(file: File, pageIndex: number): Promise<string> {
  const formData = new FormData();
  formData.append('file', file);
  const res = await fetch(`${API_BASE_URL}/api/v1/pdf/page-preview?pageIndex=${pageIndex}`, {
    method: 'POST',
    body: formData,
  });
  if (!res.ok) throw new Error(await res.text());
  const blob = await res.blob();
  return URL.createObjectURL(blob);
}

export function annotatePdf(params: {
  file: File;
  annotations: PdfAnnotationItem[];
  outputName: string;
}): Promise<PdfDownloadResult> {
  const formData = new FormData();
  formData.append('file', params.file);
  formData.append('annotations', JSON.stringify(params.annotations));

  const query = new URLSearchParams({
    outputName: params.outputName || 'signed.pdf',
  });

  return postMultipartForPdf(
    `/api/v1/pdf/annotate?${query.toString()}`,
    formData,
    params.outputName || 'signed.pdf'
  );
}
