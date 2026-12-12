import { useState } from 'react';
import { AppShell, Container, Paper, Tabs } from '@mantine/core';
import {
  IconFileZip,
  IconFiles,
  IconLayoutGridAdd,
  IconPhoto,
  IconSignature, // 1. Added icon import
} from '@tabler/icons-react';
import { AppHeader } from './components/AppHeader';
import { ImageToPdfTab } from './components/ImageToPdfTab';
import { MergeCustomTab } from './components/MergeCustomTab';
import { MergeSimpleTab } from './components/MergeSimpleTab';
import { CompressTab } from './components/CompressTab';
import { AnnotatePdfTab } from './components/AnnotatePdfTab'; // 1. Added tab import
import { PdfPreviewPanel } from './components/PdfPreviewPanel';
import type { PdfDownloadResult } from './types/pdf';
import { AppFooter } from './components/AppFooter';

export function App() {
  const [previewResult, setPreviewResult] = useState<PdfDownloadResult | null>(null);

  return (
    <AppShell header={{ height: 64 }} footer={{ height: 48 }} padding="md">
      <AppShell.Header>
        <AppHeader />
      </AppShell.Header>

      <AppShell.Main bg="light-dark(var(--mantine-color-gray-0), var(--mantine-color-dark-8))">
        <Container size="md" py="md">
          <Paper withBorder shadow="xs" p="lg" radius="md">
            <Tabs defaultValue="image-to-pdf">
              <Tabs.List mb="lg">
                <Tabs.Tab value="image-to-pdf" leftSection={<IconPhoto size={16} />}>
                  Images to PDF
                </Tabs.Tab>
                <Tabs.Tab value="merge-custom" leftSection={<IconLayoutGridAdd size={16} />}>
                  Merge (Custom Size)
                </Tabs.Tab>
                <Tabs.Tab value="merge-simple" leftSection={<IconFiles size={16} />}>
                  Merge (Simple)
                </Tabs.Tab>
                <Tabs.Tab value="compress" leftSection={<IconFileZip size={16} />}>
                  Compress PDF
                </Tabs.Tab>
                {/* 2. Added Sign & Edit tab */}
                <Tabs.Tab value="annotate" leftSection={<IconSignature size={16} />}>
                  Sign & Edit PDF
                </Tabs.Tab>
              </Tabs.List>

              <Tabs.Panel value="image-to-pdf">
                <ImageToPdfTab onResult={setPreviewResult} />
              </Tabs.Panel>

              <Tabs.Panel value="merge-custom">
                <MergeCustomTab onResult={setPreviewResult} />
              </Tabs.Panel>

              <Tabs.Panel value="merge-simple">
                <MergeSimpleTab onResult={setPreviewResult} />
              </Tabs.Panel>

              <Tabs.Panel value="compress">
                <CompressTab onResult={setPreviewResult} />
              </Tabs.Panel>

              {/* 3. Added Sign & Edit panel */}
              <Tabs.Panel value="annotate">
                <AnnotatePdfTab onResult={setPreviewResult} />
              </Tabs.Panel>
            </Tabs>
          </Paper>

          <PdfPreviewPanel result={previewResult} onClear={() => setPreviewResult(null)} />
        </Container>
      </AppShell.Main>

      <AppShell.Footer>
        <AppFooter />
      </AppShell.Footer>
    </AppShell>
  );
}

export default App;
