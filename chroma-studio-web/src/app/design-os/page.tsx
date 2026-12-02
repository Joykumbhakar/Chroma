import type { Metadata } from 'next';
import DesignStudio from '@/components/studio/DesignStudio';

export const metadata: Metadata = {
  title: 'NexGen Design OS — UI Design & Prototyping Studio',
  description:
    'Precision UI design and interactive prototyping studio with multi-screen artboards, vector tools, component libraries, and live prototype playback.',
};

export default function DesignOsPage() {
  return <DesignStudio />;
}
