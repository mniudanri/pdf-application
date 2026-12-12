export type SizeStrategy = 'SMALLEST' | 'LARGEST' | 'FIRST_PAGE' | 'CUSTOM';
export type VerticalAlign = 'TOP' | 'CENTER' | 'BOTTOM';

export interface PdfDownloadResult {
  blob: Blob;
  filename: string;
  sizeBytes: number;
}

export interface PdfAnnotationItem {
  id: string;
  type: 'TEXT' | 'SIGNATURE';
  pageIndex: number;
  xRatio: number;
  yRatio: number;
  widthRatio: number;
  heightRatio: number;
  text?: string;
  fontSize?: number;
  hexColor?: string;
  signatureBase64?: string;
}