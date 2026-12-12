import { useRef, useState } from 'react';
import { Button, Group, Modal, Stack, Text } from '@mantine/core';
import { IconCheck, IconEraser } from '@tabler/icons-react';

interface SignaturePadModalProps {
  opened: boolean;
  onClose: () => void;
  onSaveSignature: (base64Png: string) => void;
}

export function SignaturePadModal({ opened, onClose, onSaveSignature }: SignaturePadModalProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const [drawing, setDrawing] = useState(false);

  const getCoords = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current!;
    const rect = canvas.getBoundingClientRect();
    return {
      x: ((e.clientX - rect.left) / rect.width) * canvas.width,
      y: ((e.clientY - rect.top) / rect.height) * canvas.height,
    };
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const ctx = canvasRef.current?.getContext('2d');
    if (!ctx) return;
    const { x, y } = getCoords(e);
    ctx.strokeStyle = '#111827';
    ctx.lineWidth = 3;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.beginPath();
    ctx.moveTo(x, y);
    setDrawing(true);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!drawing) return;
    const ctx = canvasRef.current?.getContext('2d');
    if (!ctx) return;
    const { x, y } = getCoords(e);
    ctx.lineTo(x, y);
    ctx.stroke();
  };

  const handlePointerUp = () => setDrawing(false);

  const clearCanvas = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    ctx?.clearRect(0, 0, canvas.width, canvas.height);
  };

  const handleSave = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    onSaveSignature(canvas.toDataURL('image/png'));
    clearCanvas();
    onClose();
  };

  return (
    <Modal opened={opened} onClose={onClose} title="Draw Hand Signature" size="md">
      <Stack gap="sm">
        <Text size="xs" c="dimmed">
          Draw your signature below using your mouse, trackpad, or touch screen.
        </Text>
        <canvas
          ref={canvasRef}
          width={460}
          height={180}
          onPointerDown={handlePointerDown}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerLeave={handlePointerUp}
          style={{
            width: '100%',
            height: '180px',
            border: '1px dashed var(--mantine-color-gray-5)',
            borderRadius: 'var(--mantine-radius-sm)',
            backgroundColor: '#ffffff',
            touchAction: 'none',
            cursor: 'crosshair',
          }}
        />
        <Group justify="space-between">
          <Button variant="subtle" color="gray" leftSection={<IconEraser size={16} />} onClick={clearCanvas}>
            Clear
          </Button>
          <Button leftSection={<IconCheck size={16} />} onClick={handleSave}>
            Place Signature on Page
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
