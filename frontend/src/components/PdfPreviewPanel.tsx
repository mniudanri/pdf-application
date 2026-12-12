import { useEffect, useRef, useState } from 'react';
import {
  ActionIcon,
  Alert,
  Badge,
  Box,
  Button,
  Center,
  Group,
  Loader,
  Paper,
  Stack,
  Text,
  Title,
} from '@mantine/core';
import { IconDownload, IconEye, IconX } from '@tabler/icons-react';
import * as pdfjsLib from 'pdfjs-dist';
import pdfjsWorker from 'pdfjs-dist/build/pdf.worker.min.mjs?url';
import type { PdfDownloadResult } from '../types/pdf';
import { triggerBrowserDownload } from '../api/client';

// Configure PDF.js worker for Vite
pdfjsLib.GlobalWorkerOptions.workerSrc = pdfjsWorker;

interface PdfPreviewPanelProps {
  result: PdfDownloadResult | null;
  onClear: () => void;
}

export function PdfPreviewPanel({ result, onClear }: PdfPreviewPanelProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const [rendering, setRendering] = useState(false);
  const [pageCount, setPageCount] = useState(0);
  const [renderError, setRenderError] = useState<string | null>(null);

  useEffect(() => {
    if (!result || !containerRef.current) {
      setPageCount(0);
      setRenderError(null);
      return;
    }

    let cancelled = false;
    const container = containerRef.current;

    (async () => {
      setRendering(true);
      setRenderError(null);
      container.innerHTML = '';

      try {
        const arrayBuffer = await result.blob.arrayBuffer();
        const loadingTask = pdfjsLib.getDocument({ data: arrayBuffer });
        const pdfDoc = await loadingTask.promise;

        if (cancelled) return;
        setPageCount(pdfDoc.numPages);

        const availableWidth = Math.max(260, container.clientWidth - 24);
        const devicePixelRatio = window.devicePixelRatio || 1;

        for (let pageNum = 1; pageNum <= pdfDoc.numPages; pageNum++) {
          if (cancelled) return;

          const page = await pdfDoc.getPage(pageNum);
          const unscaledViewport = page.getViewport({ scale: 1 });
          const fitScale = availableWidth / unscaledViewport.width;
          const viewport = page.getViewport({ scale: fitScale * devicePixelRatio });

          const canvas = document.createElement('canvas');
          canvas.width = viewport.width;
          canvas.height = viewport.height;
          canvas.style.width = `${Math.floor(viewport.width / devicePixelRatio)}px`;
          canvas.style.height = `${Math.floor(viewport.height / devicePixelRatio)}px`;
          canvas.style.display = 'block';
          canvas.style.margin = '0 auto 12px auto';
          canvas.style.backgroundColor = '#ffffff';
          canvas.style.borderRadius = '4px';
          canvas.style.boxShadow = '0 1px 4px rgba(0, 0, 0, 0.25)';

          const context = canvas.getContext('2d');
          if (context) {
            await page.render({ canvas, canvasContext: context, viewport }).promise;
          }

          if (!cancelled) {
            container.appendChild(canvas);
          }
        }
      } catch (err) {
        if (!cancelled) {
          setRenderError(err instanceof Error ? err.message : 'Unable to render PDF preview');
        }
      } finally {
        if (!cancelled) {
          setRendering(false);
        }
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [result]);

  if (!result) {
    return null;
  }

  const sizeKb = (result.sizeBytes / 1024).toFixed(1);

  return (
    <Paper withBorder shadow="xs" p="md" radius="md" mt="lg">
      <Stack gap="md">
        <Group justify="space-between" wrap="wrap" gap="xs">
          <Group gap="xs" wrap="wrap">
            <IconEye size={20} color="var(--mantine-color-blue-6)" />
            <Title order={5}>Live PDF Preview</Title>
            <Badge variant="light" color="blue">
              {result.filename}
            </Badge>
            <Badge variant="outline" color="gray">
              {sizeKb} KB
            </Badge>
            {pageCount > 0 && (
              <Badge variant="light" color="teal">
                {pageCount} {pageCount === 1 ? 'page' : 'pages'}
              </Badge>
            )}
          </Group>

          <Group gap="xs">
            <Button
              size="xs"
              leftSection={<IconDownload size={14} />}
              onClick={() => triggerBrowserDownload(result)}
            >
              Download PDF
            </Button>
            <ActionIcon
              variant="subtle"
              color="gray"
              onClick={onClear}
              aria-label="Close preview"
              title="Close preview"
            >
              <IconX size={16} />
            </ActionIcon>
          </Group>
        </Group>

        {renderError && (
          <Alert color="red">
            Preview failed: {renderError}. You can still tap Download PDF above.
          </Alert>
        )}

        <Box
          style={{
            border: '1px solid var(--mantine-color-default-border)',
            borderRadius: 'var(--mantine-radius-sm)',
            maxHeight: '72vh',
            overflowY: 'auto',
            padding: '12px',
            backgroundColor: 'light-dark(var(--mantine-color-gray-2), var(--mantine-color-dark-7))',
          }}
        >
          {rendering && (
            <Center py="xl">
              <Group gap="xs">
                <Loader size="sm" />
                <Text size="sm" c="dimmed">
                  Rendering pages...
                </Text>
              </Group>
            </Center>
          )}
          <div ref={containerRef} />
        </Box>

        <Text size="xs" c="dimmed">
          Scroll to inspect all pages on mobile or desktop before downloading.
        </Text>
      </Stack>
    </Paper>
  );
}