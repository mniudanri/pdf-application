import { ActionIcon, Badge, Button, FileButton, Group, Paper, Stack, Text } from '@mantine/core';
import { IconArrowDown, IconArrowUp, IconPlus, IconTrash, IconX } from '@tabler/icons-react';

interface FileQueueListProps {
  files: File[];
  onChange: (files: File[]) => void;
  accept: string;
  addButtonLabel: string;
  emptyLabel: string;
}

export function FileQueueList({
  files,
  onChange,
  accept,
  addButtonLabel,
  emptyLabel,
}: FileQueueListProps) {
  const handleAddFiles = (incoming: File[]) => {
    if (!incoming || incoming.length === 0) return;
    onChange([...files, ...incoming]);
  };

  const handleRemoveAt = (index: number) => {
    onChange(files.filter((_, i) => i !== index));
  };

  const handleMove = (index: number, direction: -1 | 1) => {
    const target = index + direction;
    if (target < 0 || target >= files.length) return;
    const updated = [...files];
    const [moved] = updated.splice(index, 1);
    updated.splice(target, 0, moved);
    onChange(updated);
  };

  return (
    <Stack gap="xs">
      <Group justify="space-between" wrap="wrap">
        <Group gap="xs">
          <FileButton onChange={handleAddFiles} accept={accept} multiple>
            {(props) => (
              <Button {...props} size="xs" variant="light" leftSection={<IconPlus size={14} />}>
                {addButtonLabel}
              </Button>
            )}
          </FileButton>

          {files.length > 0 && (
            <Button
              size="xs"
              variant="subtle"
              color="red"
              leftSection={<IconTrash size={14} />}
              onClick={() => onChange([])}
            >
              Clear All ({files.length})
            </Button>
          )}
        </Group>

        {files.length > 0 && (
          <Text size="xs" c="dimmed">
            Total: {(files.reduce((sum, f) => sum + f.size, 0) / 1024).toFixed(1)} KB
          </Text>
        )}
      </Group>

      {files.length === 0 ? (
        <Paper withBorder p="md" radius="sm" style={{ borderStyle: 'dashed' }}>
          <Text size="xs" c="dimmed" ta="center">
            {emptyLabel}
          </Text>
        </Paper>
      ) : (
        <Stack gap={6}>
          {files.map((file, index) => (
            <Paper key={`${file.name}-${file.lastModified}-${index}`} withBorder px="sm" py={6} radius="sm">
              <Group justify="space-between" wrap="nowrap">
                <Group gap="xs" wrap="nowrap" style={{ overflow: 'hidden' }}>
                  <Badge size="sm" variant="light" circle>
                    {index + 1}
                  </Badge>
                  <Text size="sm" truncate>
                    {file.name}
                  </Text>
                  <Text size="xs" c="dimmed" style={{ flexShrink: 0 }}>
                    ({(file.size / 1024).toFixed(1)} KB)
                  </Text>
                </Group>

                <Group gap={4} wrap="nowrap">
                  <ActionIcon
                    size="xs"
                    variant="subtle"
                    color="gray"
                    disabled={index === 0}
                    onClick={() => handleMove(index, -1)}
                    title="Move up"
                    aria-label="Move up"
                  >
                    <IconArrowUp size={13} />
                  </ActionIcon>
                  <ActionIcon
                    size="xs"
                    variant="subtle"
                    color="gray"
                    disabled={index === files.length - 1}
                    onClick={() => handleMove(index, 1)}
                    title="Move down"
                    aria-label="Move down"
                  >
                    <IconArrowDown size={13} />
                  </ActionIcon>
                  <ActionIcon
                    size="xs"
                    variant="subtle"
                    color="red"
                    onClick={() => handleRemoveAt(index)}
                    title="Remove file"
                    aria-label="Remove file"
                  >
                    <IconX size={13} />
                  </ActionIcon>
                </Group>
              </Group>
            </Paper>
          ))}
        </Stack>
      )}
    </Stack>
  );
}
