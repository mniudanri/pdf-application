import { useEffect, useRef, useState } from 'react';
import {
  ActionIcon,
  Alert,
  Badge,
  Box,
  Button,
  ColorInput,
  FileInput,
  Group,
  NumberInput,
  Paper,
  Stack,
  Text,
  TextInput,
} from '@mantine/core';
import {
  IconChevronLeft,
  IconChevronRight,
  IconEye,
  IconFilePencil,
  IconSignature,
  IconTextPlus,
  IconTrash,
} from '@tabler/icons-react';
import { annotatePdf, fetchPdfPageCount, fetchPdfPagePreviewUrl } from '../api/pdfApi';
import { SignaturePadModal } from './SignaturePadModal';
import type { PdfAnnotationItem, PdfDownloadResult } from '../types/pdf';

interface AnnotatePdfTabProps {
  onResult: (result: PdfDownloadResult) => void;
}

export function AnnotatePdfTab({ onResult }: AnnotatePdfTabProps) {
  const [file, setFile] = useState<File | null>(null);
  const [pageCount, setPageCount] = useState(0);
  const [currentPage, setCurrentPage] = useState(0);
  const [previewImgUrl, setPreviewImgUrl] = useState<string | null>(null);

  const [annotations, setAnnotations] = useState<PdfAnnotationItem[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [sigModalOpen, setSigModalOpen] = useState(false);

  const [textDraft, setTextDraft] = useState('Mohammad Niudanri');
  const [fontSize, setFontSize] = useState<number | string>(14);
  const [hexColor, setHexColor] = useState('#111827');
  const [outputName, setOutputName] = useState('signed-document.pdf');

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const stageRef = useRef<HTMLDivElement | null>(null);
  const [draggingId, setDraggingId] = useState<string | null>(null);

  useEffect(() => {
    if (!file) {
      setPageCount(0);
      setPreviewImgUrl(null);
      setAnnotations([]);
      return;
    }

    let cancelled = false;
    (async () => {
      try {
        const count = await fetchPdfPageCount(file);
        if (!cancelled) {
          setPageCount(count);
          setCurrentPage(0);
        }
      } catch (err) {
        if (!cancelled) setError(err instanceof Error ? err.message : 'Failed to load PDF');
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [file]);

  useEffect(() => {
    if (!file || pageCount === 0) return;

    let activeUrl: string | null = null;
    let cancelled = false;

    (async () => {
      try {
        const url = await fetchPdfPagePreviewUrl(file, currentPage);
        if (cancelled) {
          URL.revokeObjectURL(url);
          return;
        }
        activeUrl = url;
        setPreviewImgUrl(url);
      } catch (err) {
        if (!cancelled) setError(err instanceof Error ? err.message : 'Failed to render page preview');
      }
    })();

    return () => {
      cancelled = true;
      if (activeUrl) URL.revokeObjectURL(activeUrl);
    };
  }, [file, pageCount, currentPage]);

  const addTextAnnotation = () => {
    if (!textDraft.trim()) return;
    const newItem: PdfAnnotationItem = {
      id: crypto.randomUUID(),
      type: 'TEXT',
      pageIndex: currentPage,
      xRatio: 0.15,
      yRatio: 0.2,
      widthRatio: 0.3,
      heightRatio: 0.05,
      text: textDraft.trim(),
      fontSize: Number(fontSize) || 14,
      hexColor,
    };
    setAnnotations((prev) => [...prev, newItem]);
    setSelectedId(newItem.id);
  };

  const addSignatureAnnotation = (base64Png: string) => {
    const newItem: PdfAnnotationItem = {
      id: crypto.randomUUID(),
      type: 'SIGNATURE',
      pageIndex: currentPage,
      xRatio: 0.55,
      yRatio: 0.72,
      widthRatio: 0.25,
      heightRatio: 0.1,
      signatureBase64: base64Png,
    };
    setAnnotations((prev) => [...prev, newItem]);
    setSelectedId(newItem.id);
  };

  const handleStagePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!draggingId || !stageRef.current) return;
    const rect = stageRef.current.getBoundingClientRect();
    const xRatio = Math.min(0.95, Math.max(0, (e.clientX - rect.left) / rect.width));
    const yRatio = Math.min(0.95, Math.max(0, (e.clientY - rect.top) / rect.height));

    setAnnotations((prev) =>
      prev.map((item) => (item.id === draggingId ? { ...item, xRatio, yRatio } : item))
    );
  };

  const handleApplyAndPreview = async () => {
    if (!file) {
      setError('Please select a PDF file first.');
      return;
    }
    if (annotations.length === 0) {
      setError('Add at least one text field or signature onto the page.');
      return;
    }

    setLoading(true);
    setError(null);
    setSuccessMsg(null);

    try {
      const result = await annotatePdf({ file, annotations, outputName });
      onResult(result);
      setSuccessMsg(`Generated ${result.filename} (${(result.sizeBytes / 1024).toFixed(1)} KB) — preview ready below.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to apply annotations');
    } finally {
      setLoading(false);
    }
  };

  const pageAnnotations = annotations.filter((a) => a.pageIndex === currentPage);

  return (
    <Stack gap="md">
      <FileInput
        label="Select PDF to Sign or Edit"
        placeholder="Choose a PDF file"
        leftSection={<IconFilePencil size={16} />}
        accept="application/pdf"
        value={file}
        onChange={setFile}
      />

      {file && pageCount > 0 && (
        <>
          <Paper withBorder p="sm" radius="sm">
            <Group align="flex-end" wrap="wrap" gap="sm">
              <TextInput
                label="Text Label / Name"
                value={textDraft}
                onChange={(e) => setTextDraft(e.currentTarget.value)}
                style={{ flex: 1, minWidth: 180 }}
              />
              <NumberInput
                label="Font Size"
                value={fontSize}
                onChange={setFontSize}
                min={8}
                max={72}
                w={90}
              />
              <ColorInput label="Color" value={hexColor} onChange={setHexColor} w={120} />
              <Button leftSection={<IconTextPlus size={16} />} variant="light" onClick={addTextAnnotation}>
                Add Text
              </Button>
              <Button
                leftSection={<IconSignature size={16} />}
                variant="filled"
                color="indigo"
                onClick={() => setSigModalOpen(true)}
              >
                Draw Signature
              </Button>
            </Group>
          </Paper>

          <Group justify="space-between">
            <Group gap="xs">
              <ActionIcon
                variant="default"
                disabled={currentPage <= 0}
                onClick={() => setCurrentPage((p) => p - 1)}
              >
                <IconChevronLeft size={16} />
              </ActionIcon>
              <Text size="sm" fw={500}>
                Page {currentPage + 1} of {pageCount}
              </Text>
              <ActionIcon
                variant="default"
                disabled={currentPage >= pageCount - 1}
                onClick={() => setCurrentPage((p) => p + 1)}
              >
                <IconChevronRight size={16} />
              </ActionIcon>
            </Group>

            <Badge variant="light">
              {pageAnnotations.length} item(s) on this page · Drag items to position
            </Badge>
          </Group>

          {previewImgUrl && (
            <Box
              ref={stageRef}
              onPointerMove={handleStagePointerMove}
              onPointerUp={() => setDraggingId(null)}
              onPointerLeave={() => setDraggingId(null)}
              style={{
                position: 'relative',
                width: '100%',
                border: '1px solid var(--mantine-color-default-border)',
                borderRadius: 'var(--mantine-radius-sm)',
                overflow: 'hidden',
                userSelect: 'none',
              }}
            >
              <img
                src={previewImgUrl}
                alt={`Page ${currentPage + 1}`}
                draggable={false}
                style={{ width: '100%', height: 'auto', display: 'block' }}
              />

              {pageAnnotations.map((item) => (
                <div
                  key={item.id}
                  onPointerDown={(e) => {
                    e.stopPropagation();
                    setSelectedId(item.id);
                    setDraggingId(item.id);
                  }}
                  style={{
                    position: 'absolute',
                    left: `${item.xRatio * 100}%`,
                    top: `${item.yRatio * 100}%`,
                    width: item.type === 'SIGNATURE' ? `${item.widthRatio * 100}%` : 'auto',
                    height: item.type === 'SIGNATURE' ? `${item.heightRatio * 100}%` : 'auto',
                    border:
                      selectedId === item.id
                        ? '2px dashed var(--mantine-color-blue-6)'
                        : '1px dashed rgba(37, 99, 235, 0.5)',
                    backgroundColor: 'rgba(255, 255, 255, 0.35)',
                    padding: '2px 4px',
                    cursor: 'move',
                  }}
                >
                  {item.type === 'TEXT' ? (
                    <span
                      style={{
                        color: item.hexColor || '#111827',
                        fontSize: `${item.fontSize || 14}px`,
                        fontFamily: 'Helvetica, Arial, sans-serif',
                        whiteSpace: 'nowrap',
                      }}
                    >
                      {item.text}
                    </span>
                  ) : (
                    <img
                      src={item.signatureBase64}
                      alt="Signature"
                      draggable={false}
                      style={{ width: '100%', height: '100%', objectFit: 'contain' }}
                    />
                  )}

                  {selectedId === item.id && (
                    <ActionIcon
                      size="xs"
                      color="red"
                      variant="filled"
                      onClick={(e) => {
                        e.stopPropagation();
                        setAnnotations((prev) => prev.filter((a) => a.id !== item.id));
                      }}
                      style={{ position: 'absolute', top: -10, right: -10 }}
                    >
                      <IconTrash size={12} />
                    </ActionIcon>
                  )}
                </div>
              ))}
            </Box>
          )}
        </>
      )}

      <TextInput
        label="Output Filename"
        value={outputName}
        onChange={(e) => setOutputName(e.currentTarget.value)}
      />

      {error && <Alert color="red">{error}</Alert>}
      {successMsg && <Alert color="green">{successMsg}</Alert>}

      <Button leftSection={<IconEye size={16} />} loading={loading} onClick={handleApplyAndPreview}>
        Apply Signatures & Preview PDF
      </Button>

      <SignaturePadModal
        opened={sigModalOpen}
        onClose={() => setSigModalOpen(false)}
        onSaveSignature={addSignatureAnnotation}
      />
    </Stack>
  );
}