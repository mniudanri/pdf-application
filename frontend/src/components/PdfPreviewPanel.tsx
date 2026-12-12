import { useEffect, useState } from 'react';
import { ActionIcon, Badge, Box, Button, Group, Paper, Stack, Text, Title } from '@mantine/core';
import { IconDownload, IconEye, IconX } from '@tabler/icons-react';
import type { PdfDownloadResult } from '../types/pdf';
import { triggerBrowserDownload } from '../api/client';

interface PdfPreviewPanelProps {
  result: PdfDownloadResult | null;
  onClear: () => void;
}

export function PdfPreviewPanel({ result, onClear }: PdfPreviewPanelProps) {
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!result) {
      setPreviewUrl(null);
      return;
    }

    const objectUrl = URL.createObjectURL(result.blob);
    setPreviewUrl(objectUrl);

    return () => {
      URL.revokeObjectURL(objectUrl);
    };
  }, [result]);

  if (!result || !previewUrl) {
    return null;
  }

  const sizeKb = (result.sizeBytes / 1024).toFixed(1);

  return (
    <Paper withBorder shadow="xs" p="lg" radius="md" mt="lg">
      <Stack gap="md">
        <Group justify="space-between" wrap="wrap">
          <Group gap="xs">
            <IconEye size={20} color="var(--mantine-color-blue-6)" />
            <Title order={5}>Live PDF Preview</Title>
            <Badge variant="light" color="blue">
              {result.filename}
            </Badge>
            <Badge variant="outline" color="gray">
              {sizeKb} KB
            </Badge>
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

        <Box
          style={{
            border: '1px solid var(--mantine-color-default-border)',
            borderRadius: 'var(--mantine-radius-sm)',
            overflow: 'hidden',
            height: '640px',
            backgroundColor: 'var(--mantine-color-dark-7)',
          }}
        >
          <iframe
            src={previewUrl}
            title={`Preview of ${result.filename}`}
            width="100%"
            height="100%"
            style={{ border: 'none', display: 'block' }}
          />
        </Box>

        <Text size="xs" c="dimmed">
          Inspect page alignment, trimmed margins, and compression quality above before downloading.
        </Text>
      </Stack>
    </Paper>
  );
}
