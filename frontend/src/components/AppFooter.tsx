import { ActionIcon, Anchor, Container, Group, Text } from '@mantine/core';
import {
  IconBrandGithub,
  IconBrandLinkedin,
  IconBrandWhatsapp,
  IconCoffee,
  IconMail,
  IconPhone,
} from '@tabler/icons-react';

function whatsappLink(internationalDigits: string, message?: string): string {
  const base = `https://wa.me/${internationalDigits.replace(/\D/g, '')}`;
  return message ? `${base}?text=${encodeURIComponent(message)}` : base;
}

export function AppFooter() {
  return (
    <Container size="lg" h="100%">
      <Group justify="space-between" h="100%" wrap="nowrap">
        <Group gap={6} wrap="nowrap">
          <IconCoffee size={15} color="var(--mantine-color-dimmed)" />
          <Text size="xs" c="dimmed">
            Built by{' '}
            <Anchor
              href="https://github.com/mniudanri/pdf-application"
              target="_blank"
              rel="noopener noreferrer"
              size="xs"
              fw={500}
            >
              Mohammad Niudanri
            </Anchor>{' '}
            · Builds things for fun, one cup of coffee at a time
          </Text>
        </Group>

        <Group gap="xs" wrap="nowrap">
          <ActionIcon
            component="a"
            href="https://github.com/mniudanri/pdf-application/tree/master/frontend"
            target="_blank"
            rel="noopener noreferrer"
            variant="subtle"
            color="gray"
            size="sm"
            aria-label="GitHub Source"
            title="GitHub Source"
          >
            <IconBrandGithub size={16} stroke={1.5} />
          </ActionIcon>

          <ActionIcon
            component="a"
            href="https://www.linkedin.com/in/mohammad-niudanri-732b06131"
            target="_blank"
            rel="noopener noreferrer"
            variant="subtle"
            color="gray"
            size="sm"
            aria-label="LinkedIn Mohammad Niudanri"
            title="LinkedIn Mohammad Niudanri"
          >
            <IconBrandLinkedin size={16} stroke={1.5} />
          </ActionIcon>

          <ActionIcon
            component="a"
            href="mailto:niudanri12@gmail.com"
            target="_blank"
            rel="noopener noreferrer"
            variant="subtle"
            color="gray"
            size="sm"
            aria-label="niudanri12@gmail.com"
            title="niudanri12@gmail.com"
          >
            <IconMail size={16} stroke={1.5} />
          </ActionIcon>

          <ActionIcon
            component="a"
            href={whatsappLink('+6289620143582', 'Hello!')}
            target="_blank"
            rel="noopener noreferrer"
            variant="subtle"
            color="gray"
            size="sm"
            aria-label="WhatsApp Chat"
            title="WhatsApp Chat"
          >
            <IconBrandWhatsapp size={16} stroke={1.5} />
          </ActionIcon>

          <ActionIcon
            component="a"
            href="tel:+6289620143582"
            target="_blank"
            rel="noopener noreferrer"
            variant="subtle"
            color="gray"
            size="sm"
            aria-label="Mobile Number"
            title="Mobile Number"
          >
            <IconPhone size={16} stroke={1.5} />
          </ActionIcon>
        </Group>
      </Group>
    </Container>
  );
}
