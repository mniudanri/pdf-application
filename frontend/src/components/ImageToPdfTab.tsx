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
import { IconEye, IconPhoto } from '@tabler/icons-react';
import { convertImagesToPdf } from '../api/pdfApi';
import type { PdfDownloadResult, SizeStrategy, VerticalAlign } from '../types/pdf';
import { FileQueueList } from './FileQueueList';

interface ImageToPdfTabProps {
  onResult: (result: PdfDownloadResult) => void;
}

export function ImageToPdfTab({ onResult }: ImageToPdfTabProps) {
  const [images, setImages] = useState<File[]>([]);
  const [sizeStrategy, setSizeStrategy] = useState<SizeStrategy>('SMALLEST');
  const [verticalAlign, setVerticalAlign] = useState<VerticalAlign>('CENTER');
  const [customWidth, setCustomWidth] = useState<number | string>(595);
  const [customHeight, setCustomHeight] = useState<number | string>(842);
  const [trimWhitespace, setTrimWhitespace] = useState(true);
  const [adaptHeight, setAdaptHeight] = useState(true);
  const [forceStretch, setForceStretch] = useState(false);
  const [outputName, setOutputName] = useState('images-converted.pdf');

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const handleSubmit = async () => {
    if (images.length === 0) {
      setError('Please select at least one image (PNG, JPG, etc.).');
      return;
    }

    setLoading(true);
    setError(null);
    setSuccessMsg(null);

    try {
      const result = await convertImagesToPdf({
        images,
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
      setError(err instanceof Error ? err.message : 'Conversion failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Stack gap="md">
      <FileQueueList
        files={images}
        onChange={setImages}
        accept="image/*"
        addButtonLabel={images.length === 0 ? 'Select Images' : 'Add Another Image'}
        emptyLabel="No images added yet. Click 'Select Images' to add PNG, JPG, BMP, or GIF files."
      />
      <FileInput
        label="Select Images (PNG, JPG, JPEG, BMP, GIF)"
        placeholder="Choose one or more images"
        leftSection={<IconPhoto size={16} />}
        accept="image/*"
        multiple
        value={images}
        onChange={setImages}
      />

      {images.length > 0 && (
        <Group gap="xs">
          {images.map((img, i) => (
            <Badge key={`${img.name}-${i}`} variant="light">
              {i + 1}. {img.name}
            </Badge>
          ))}
        </Group>
      )}

      <SimpleGrid cols={{ base: 1, sm: 2 }}>
        <Select
          label="Size Strategy"
          value={sizeStrategy}
          onChange={(val) => setSizeStrategy((val as SizeStrategy) || 'SMALLEST')}
          data={[
            { value: 'SMALLEST', label: 'SMALLEST (Default)' },
            { value: 'LARGEST', label: 'LARGEST' },
            { value: 'FIRST_PAGE', label: 'FIRST_PAGE' },
            { value: 'CUSTOM', label: 'CUSTOM (Points)' },
          ]}
        />

        <Select
          label="Vertical Alignment (when Adapt Height is off)"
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
        placeholder="images-converted.pdf"
      />

      {error && <Alert color="red">{error}</Alert>}
      {successMsg && <Alert color="green">{successMsg}</Alert>}

      <Button leftSection={<IconEye size={16} />} loading={loading} onClick={handleSubmit}>
        Generate & Preview PDF
      </Button>
    </Stack>
  );
}
