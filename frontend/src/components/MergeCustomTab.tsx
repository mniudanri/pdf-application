import { useState } from 'react';
import {
  Alert,
  Badge,
  Button,
  FileInput,
  Group,
  NumberInput,
  Select,
  SimpleGrid,
  Stack,
  Switch,
  TextInput,
} from '@mantine/core';
import { IconEye, IconFiles } from '@tabler/icons-react';
import { mergeCustomPdfs } from '../api/pdfApi';
import type { PdfDownloadResult, SizeStrategy, VerticalAlign } from '../types/pdf';
import { FileQueueList } from './FileQueueList';

interface MergeCustomTabProps {
  onResult: (result: PdfDownloadResult) => void;
}

export function MergeCustomTab({ onResult }: MergeCustomTabProps) {
  const [files, setFiles] = useState<File[]>([]);
  const [sizeStrategy, setSizeStrategy] = useState<SizeStrategy>('SMALLEST');
  const [verticalAlign, setVerticalAlign] = useState<VerticalAlign>('CENTER');
  const [customWidth, setCustomWidth] = useState<number | string>(595);
  const [customHeight, setCustomHeight] = useState<number | string>(842);
  const [trimWhitespace, setTrimWhitespace] = useState(true);
  const [adaptHeight, setAdaptHeight] = useState(true);
  const [forceStretch, setForceStretch] = useState(false);
  const [outputName, setOutputName] = useState('merged-custom.pdf');

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const handleSubmit = async () => {
    if (files.length < 2) {
      setError('Please select at least two PDF files to merge.');
      return;
    }

    setLoading(true);
    setError(null);
    setSuccessMsg(null);

    try {
      const result = await mergeCustomPdfs({
        files,
        sizeStrategy,
        verticalAlign,
        customWidth: Number(customWidth) || undefined,
        customHeight: Number(customHeight) || undefined,
        trimWhitespace,
        adaptHeight,
        forceStretch,
        outputName,
      });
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
        placeholder="Choose PDFs in merge order"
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

      <SimpleGrid cols={{ base: 1, sm: 2 }}>
        <Select
          label="Page Size Strategy"
          value={sizeStrategy}
          onChange={(val) => setSizeStrategy((val as SizeStrategy) || 'SMALLEST')}
          data={[
            { value: 'SMALLEST', label: 'SMALLEST (Match smallest page)' },
            { value: 'LARGEST', label: 'LARGEST (Match largest page)' },
            { value: 'FIRST_PAGE', label: 'FIRST_PAGE (Match 1st page)' },
            { value: 'CUSTOM', label: 'CUSTOM (Specify points)' },
          ]}
        />

        <Select
          label="Vertical Alignment"
          disabled={adaptHeight}
          value={verticalAlign}
          onChange={(val) => setVerticalAlign((val as VerticalAlign) || 'CENTER')}
          data={[
            { value: 'CENTER', label: 'CENTER' },
            { value: 'TOP', label: 'TOP' },
            { value: 'BOTTOM', label: 'BOTTOM' },
          ]}
        />
      </SimpleGrid>

      {sizeStrategy === 'CUSTOM' && (
        <SimpleGrid cols={2}>
          <NumberInput label="Custom Width (pts)" value={customWidth} onChange={setCustomWidth} min={50} />
          <NumberInput label="Custom Height (pts)" value={customHeight} onChange={setCustomHeight} min={50} />
        </SimpleGrid>
      )}

      <Group gap="lg">
        <Switch
          label="Trim Whitespace"
          checked={trimWhitespace}
          onChange={(e) => setTrimWhitespace(e.currentTarget.checked)}
        />
        <Switch
          label="Adapt Height (Zero Margin)"
          checked={adaptHeight}
          onChange={(e) => setAdaptHeight(e.currentTarget.checked)}
        />
        <Switch
          label="Force Stretch"
          disabled={adaptHeight}
          checked={forceStretch}
          onChange={(e) => setForceStretch(e.currentTarget.checked)}
        />
      </Group>

      <TextInput
        label="Output Filename"
        value={outputName}
        onChange={(e) => setOutputName(e.currentTarget.value)}
        placeholder="merged-custom.pdf"
      />

      {error && <Alert color="red">{error}</Alert>}
      {successMsg && <Alert color="green">{successMsg}</Alert>}

      <Button leftSection={<IconEye size={16} />} loading={loading} onClick={handleSubmit}>
        Merge & Preview PDF
      </Button>
    </Stack>
  );
}
