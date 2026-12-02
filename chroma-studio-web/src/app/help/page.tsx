import type { Metadata } from 'next';
import HelpGuidePage from '@/components/help/HelpGuidePage';

export const metadata: Metadata = {
  title: 'User Guide & Tutorials — NexGen Design OS',
  description:
    'Complete interactive guide and animated walkthroughs for NexGen Design OS: 11 canvas tools, 4-corner handles, glass blur, Chroma Gradient Studio, prototyping, .oscln export, and keyboard shortcuts.',
};

export default function HelpPage() {
  return <HelpGuidePage />;
}
