import { useEffect, useState } from 'react';
import { ActionIcon, Badge, Container, Group, Text, Title, useMantineColorScheme } from '@mantine/core';
import { IconFileTypePdf, IconMoon, IconSun } from '@tabler/icons-react';
import { checkBackendHealth } from '../api/pdfApi';

export function AppHeader() {
  const [healthy, setHealthy] = useState<boolean | null>(null);
  const { colorScheme, toggleColorScheme } = useMantineColorScheme();

  useEffect(() => {
    let active = true;
    const poll = async () => {
      const ok = await checkBackendHealth();
      if (active) setHealthy(ok);
    };
    poll();
    const interval = setInterval(poll, 15000);
    return () => {
      active = false;
      clearInterval(interval);
    };
  }, []);

  return (
    <Container size="lg" h="100%">
      <Group justify="space-between" h="100%">
        <Group gap="xs">
          <IconFileTypePdf size={26} color="var(--mantine-color-red-6)" />
          <div>
            <Title order={4} lh={1.1}>
              PDF Application
            </Title>
            <Text size="xs" c="dimmed">
              Fast, simple PDF tools for everyday documents
            </Text>
          </div>
        </Group>

        <Group gap="sm">
          <Badge
            variant="dot"
            size="lg"
            color={healthy === null ? 'gray' : healthy ? 'green' : 'red'}
          >
            BACKEND {healthy === null ? 'connected' : healthy ? 'UP' : 'OFFLINE'}
          </Badge>

          <ActionIcon
            variant="default"
            size="lg"
            onClick={() => toggleColorScheme()}
            aria-label="Toggle color scheme"
          >
            {colorScheme === 'dark' ? <IconSun size={18} /> : <IconMoon size={18} />}
          </ActionIcon>
        </Group>
      </Group>
    </Container>
  );
}
