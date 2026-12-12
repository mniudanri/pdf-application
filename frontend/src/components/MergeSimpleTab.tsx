import { useState } from 'react';
import { Alert, Badge, Button, FileInput, Group, Stack, Switch, TextInput } from '@mantine/core';
import { IconEye, IconFiles } from '@tabler/icons-react';
import { mergeSimplePdfs } from '../api/pdfApi';
import type { PdfDownloadResult } from '../types/pdf';
import { FileQueueList } from './FileQueueList';

interface MergeSimpleTabProps {
  onResult: (result: PdfDownloadResult) => void;
}

export function MergeSimpleTab({ onResult }: MergeSimpleTabProps) {
  const [files, setFiles] = useState<File[]>([]);
  const [normalizeLengths, setNormalizeLengths] = useState(false);
  const [outputName, setOutputName] = useState('merged.pdf');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const handleSubmit = async () => {
    if (files.length < 2) {
      setError('Please select at least two PDF files.');
      return;
    }

    setLoading(true);
    setError(null);
    setSuccessMsg(null);

    try {
      const result = await mergeSimplePdfs({ files, normalizeLengths, outputName });
      onResult(result);
      setSuccessMsg(`Generated ${result.filename} (${(result.sizeBytes / 1024).toFixed(1)} KB) — preview ready below.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Merge failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Stack gap="md">
      <FileQueueList
        files={files}
        onChange={setFiles}
        accept="application/pdf"
        addButtonLabel={files.length === 0 ? 'Select PDFs' : 'Add Another PDF'}
        emptyLabel="No PDFs added yet. Click 'Select PDFs' to build your merge list."
      />
      <FileInput
        label="Select PDF Files"
        placeholder="Choose PDFs to concatenate"
        leftSection={<IconFiles size={16} />}
        accept="application/pdf"
        multiple
        value={files}
        onChange={setFiles}
      />

      {files.length > 0 && (
        <Group gap="xs">
          {files.map((f, i) => (
            <Badge key={`${f.name}-${i}`} variant="light">
              {i + 1}. {f.name}
            </Badge>
          ))}
        </Group>
      )}

      <Switch
        label="Normalize Lengths (Auto-crop & fit to smallest width)"
        checked={normalizeLengths}
        onChange={(e) => setNormalizeLengths(e.currentTarget.checked)}
      />

      <TextInput
        label="Output Filename"
        value={outputName}
        onChange={(e) => setOutputName(e.currentTarget.value)}
      />

      {error && <Alert color="red">{error}</Alert>}
      {successMsg && <Alert color="green">{successMsg}</Alert>}

      <Button leftSection={<IconEye size={16} />} loading={loading} onClick={handleSubmit}>
        Merge & Preview PDF
      </Button>
    </Stack>
  );
}
