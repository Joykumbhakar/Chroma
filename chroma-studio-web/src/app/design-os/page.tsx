import type { Metadata, Viewport } from 'next';
import DesignStudioClientShell from '@/components/studio/DesignStudioClientShell';

export const viewport: Viewport = {
  themeColor: '#007AFF',
  width: 'device-width',
  initialScale: 1,
};

export const metadata: Metadata = {
  title: 'NexGen Design OS — UI Design & Prototyping Studio',
  description:
    'Precision UI design and interactive prototyping studio with multi-screen artboards, vector tools, component libraries, and live prototype playback.',
  applicationName: 'NexGen Design OS',
  appleWebApp: {
    capable: true,
    statusBarStyle: 'black-translucent',
    title: 'NexGen OS',
  },
  icons: {
    icon: [
      { url: '/icon.svg', type: 'image/svg+xml' },
      { url: '/pwa-192x192.png', sizes: '192x192', type: 'image/png' },
      { url: '/pwa-512x512.png', sizes: '512x512', type: 'image/png' },
    ],
    apple: [{ url: '/apple-touch-icon.png', sizes: '180x180', type: 'image/png' }],
  },
};

export default function DesignOsPage() {
  return <DesignStudioClientShell />;
}
