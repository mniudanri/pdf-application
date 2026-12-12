import { useState } from 'react';
import { Alert, Button, FileInput, SegmentedControl, Stack, Text, TextInput } from '@mantine/core';
import { IconEye, IconFileZip } from '@tabler/icons-react';
import { compressPdf } from '../api/pdfApi';
import type { PdfDownloadResult } from '../types/pdf';

interface CompressTabProps {
  onResult: (result: PdfDownloadResult) => void;
}

export function CompressTab({ onResult }: CompressTabProps) {
  const [file, setFile] = useState<File | null>(null);
  const [level, setLevel] = useState('2');
  const [outputName, setOutputName] = useState('compressed.pdf');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const handleSubmit = async () => {
    if (!file) {
      setError('Please select a PDF file to compress.');
      return;
    }

    setLoading(true);
    setError(null);
    setSuccessMsg(null);

    try {
      const result = await compressPdf({ file, level: Number(level), outputName });
      onResult(result);
      const savedPct = (((file.size - result.sizeBytes) / file.size) * 100).toFixed(1);
      setSuccessMsg(
        `Generated ${result.filename} (${(result.sizeBytes / 1024).toFixed(1)} KB, ${savedPct}% reduction) — preview ready below.`
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Compression failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Stack gap="md">
      <FileInput
        label="Select PDF File"
        placeholder="Choose a PDF to compress"
        leftSection={<IconFileZip size={16} />}
        accept="application/pdf"
        value={file}
        onChange={setFile}
      />

      <div>
        <Text size="sm" fw={500} mb={4}>
          Compression Level
        </Text>
        <SegmentedControl
          fullWidth
          value={level}
          onChange={setLevel}
          data={[
            { label: 'Level 1 · Light (85% quality)', value: '1' },
            { label: 'Level 2 · Medium (65% quality)', value: '2' },
            { label: 'Level 3 · Aggressive (45% quality)', value: '3' },
          ]}
        />
      </div>

      <TextInput
        label="Output Filename"
        value={outputName}
        onChange={(e) => setOutputName(e.currentTarget.value)}
      />

      {error && <Alert color="red">{error}</Alert>}
      {successMsg && <Alert color="green">{successMsg}</Alert>}

      <Button leftSection={<IconEye size={16} />} loading={loading} onClick={handleSubmit}>
        Compress & Preview PDF
      </Button>
    </Stack>
  );
}
