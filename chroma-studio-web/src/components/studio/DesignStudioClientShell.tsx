'use client';

import React, { useEffect, useState } from 'react';
import DesignStudio from '@/components/studio/DesignStudio';

export default function DesignStudioClientShell() {
  const [mounted, setMounted] = useState(false);

  useEffect(() => {
    const raf = requestAnimationFrame(() => {
      setMounted(true);
    });
    return () => cancelAnimationFrame(raf);
  }, []);

  if (!mounted) {
    return (
      <div
        suppressHydrationWarning
        className="h-screen w-screen overflow-hidden flex flex-col bg-[#F5F5F7] dark:bg-[#141416] text-[#1D1D1F] dark:text-[#F5F5F7]"
      />
    );
  }

  return <DesignStudio />;
}
