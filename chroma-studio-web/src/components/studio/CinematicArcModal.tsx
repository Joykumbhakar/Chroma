'use client';

import React, { useMemo, useState } from 'react';
import { Check, Code2, Copy, Moon, Plus, Sun, X } from 'lucide-react';
import CinematicArcTabBar from '@/components/ui/CinematicArcTabBar';
import {
  CINEMATIC_ARC_ACCENT_LIST,
  CINEMATIC_ARC_DEFAULT_TABS,
  type CinematicArcAccent,
  generateCinematicArcReactCode,
} from '@/lib/studio/cinematicArcConfig';

export interface CinematicArcInsertOptions {
  accent: CinematicArcAccent;
  activeIndex: number;
  showLabels: boolean;
  surface: 'light' | 'dark';
}

interface CinematicArcModalProps {
  open: boolean;
  defaultDark: boolean;
  onClose: () => void;
  onInsertToCanvas: (options: CinematicArcInsertOptions) => void;
}

const TAB_DESCRIPTIONS: Record<string, { heading: string; detail: string; count: string }> = {
  'all-posts': {
    heading: 'All Posts',
    detail: 'Unified profile feed across published designs, loops, and visual snapshots.',
    count: '48 items',
  },
  posts: {
    heading: 'Posts',
    detail: 'Curated gallery shots, case studies, and full-bleed interface boards.',
    count: '24 items',
  },
  flash: {
    heading: 'Flash',
    detail: 'Rapid micro-interactions, shader experiments, and motion snippets.',
    count: '9 snippets',
  },
  remixes: {
    heading: 'Remixes',
    detail: 'Collaborative iterations forked and co-authored with the community.',
    count: '15 remixes',
  },
  saved: {
    heading: 'Saved',
    detail: 'Bookmarked references, color systems, and reusable UI primitives.',
    count: '31 saved',
  },
};

export default function CinematicArcModal({
  open,
  defaultDark,
  onClose,
  onInsertToCanvas,
}: CinematicArcModalProps) {
  const [activeIndex, setActiveIndex] = useState(0);
  const [accent, setAccent] = useState<CinematicArcAccent>('blue');
  const [surface, setSurface] = useState<'light' | 'dark'>(defaultDark ? 'dark' : 'light');
  const [showLabels, setShowLabels] = useState(false);
  const [showBadges, setShowBadges] = useState(false);
  const [glowIntensity, setGlowIntensity] = useState(1);
  const [showCode, setShowCode] = useState(false);
  const [copied, setCopied] = useState(false);

  const codeSnippet = useMemo(
    () =>
      generateCinematicArcReactCode({
        accent,
        surface,
        showLabels,
        showBadges,
        glowIntensity,
        activeIndex,
      }),
    [accent, activeIndex, glowIntensity, showBadges, showLabels, surface]
  );

  if (!open) return null;

  const activeTab = CINEMATIC_ARC_DEFAULT_TABS[activeIndex] ?? CINEMATIC_ARC_DEFAULT_TABS[0];
  const tabMeta = TAB_DESCRIPTIONS[activeTab.id] ?? TAB_DESCRIPTIONS['all-posts'];

  const handleCopyCode = async () => {
    try {
      await navigator.clipboard.writeText(codeSnippet);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Cinematic Arc Light Navigation Studio"
      data-testid="cinematic-arc-modal"
      className="fixed inset-0 z-[72] flex items-center justify-center p-3 sm:p-6 bg-black/60"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="w-full max-w-2xl rounded-[22px] bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7] dark:border-[#38383A] shadow-2xl overflow-hidden flex flex-col max-h-[90vh]">
        {/* Header */}
        <div className="px-5 py-4 border-b border-[#D2D2D7]/80 dark:border-[#38383A] flex items-center justify-between gap-3">
          <div className="min-w-0">
            <h2 className="text-[16px] font-semibold text-[#1D1D1F] dark:text-white tracking-tight truncate">
              Cinematic Arc Light Navigation
            </h2>
            <p className="text-[12px] text-[#86868B] mt-0.5 truncate">
              Airbrushed clay icons, corner glass highlights & volumetric gliding arc beam
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Cinematic Arc Studio"
            className="w-8 h-8 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Scrollable Body */}
        <div className="flex-1 overflow-y-auto studio-scroll p-5 space-y-5">
          {/* Interactive Live Stage */}
          <div
            style={{
              backgroundColor: surface === 'dark' ? '#0B0C0F' : '#FFFFFF',
            }}
            className="relative rounded-2xl border border-[#D2D2D7]/80 dark:border-[#38383A] px-4 sm:px-8 pt-6 pb-5 transition-colors duration-300"
          >
            <div className="flex items-center justify-between gap-2 mb-6">
              <div className="min-w-0">
                <p
                  className={`text-[14px] font-semibold tracking-tight ${
                    surface === 'dark' ? 'text-white' : 'text-[#1D1D1F]'
                  }`}
                >
                  {tabMeta.heading}
                </p>
                <p
                  className={`text-[12px] mt-0.5 ${
                    surface === 'dark' ? 'text-[#98989D]' : 'text-[#6E6E73]'
                  }`}
                >
                  {tabMeta.detail} · <span className="tabular-nums">{tabMeta.count}</span>
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSurface((s) => (s === 'dark' ? 'light' : 'dark'))}
                aria-label="Toggle Stage Surface"
                className={`w-9 h-9 rounded-full flex items-center justify-center border transition-colors shrink-0 ${
                  surface === 'dark'
                    ? 'bg-[#171920] border-white/10 text-[#CBD5E1] hover:bg-[#222530]'
                    : 'bg-[#F8FAFC] border-slate-900/10 text-[#475569] hover:bg-[#F1F5F9]'
                }`}
              >
                {surface === 'dark' ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
              </button>
            </div>

            <div className="max-w-[440px] mx-auto">
              <CinematicArcTabBar
                activeIndex={activeIndex}
                onChange={(idx) => setActiveIndex(idx)}
                accent={accent}
                surface={surface}
                showLabels={showLabels}
                showBadges={showBadges}
                glowIntensity={glowIntensity}
                ariaLabel="Cinematic Arc Preview Navigation"
              />
            </div>

            <p
              className={`mt-4 text-center text-[11px] ${
                surface === 'dark' ? 'text-[#64748B]' : 'text-[#94A3B8]'
              }`}
            >
              Click any icon or press Left / Right arrows to glide the volumetric arc beam
            </p>
          </div>

          {/* Controls Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {/* Clay Material Palette */}
            <div className="space-y-2">
              <span className="text-[12px] font-medium text-[#1D1D1F] dark:text-[#F5F5F7]">
                Clay Material Palette
              </span>
              <div className="flex items-center gap-2 flex-wrap">
                {CINEMATIC_ARC_ACCENT_LIST.map((item) => {
                  const selected = accent === item.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setAccent(item.id)}
                      aria-label={item.name}
                      aria-pressed={selected}
                      className={`h-9 px-2.5 rounded-xl text-[12px] font-medium flex items-center gap-1.5 border transition-colors ${
                        selected
                          ? 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-[#007AFF] dark:border-[#0A84FF] text-[#1D1D1F] dark:text-white'
                          : 'bg-transparent border-[#D2D2D7]/80 dark:border-[#38383A] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                      }`}
                    >
                      <span
                        style={{ backgroundColor: item.swatch }}
                        className="w-3 h-3 rounded-full shrink-0"
                      />
                      <span className="whitespace-nowrap">{item.name.replace(' Clay', '')}</span>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Behavior & Appearance */}
            <div className="space-y-2.5">
              <span className="text-[12px] font-medium text-[#1D1D1F] dark:text-[#F5F5F7]">
                Display Options
              </span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setShowLabels((v) => !v)}
                  aria-pressed={showLabels}
                  className={`flex-1 h-9 px-3 rounded-xl text-[12px] font-medium border transition-colors ${
                    showLabels
                      ? 'bg-[#007AFF]/12 border-[#007AFF] text-[#007AFF] dark:text-[#0A84FF]'
                      : 'border-[#D2D2D7]/80 dark:border-[#38383A] text-[#6E6E73] dark:text-[#98989D]'
                  }`}
                >
                  Tab Labels
                </button>
                <button
                  type="button"
                  onClick={() => setShowBadges((v) => !v)}
                  aria-pressed={showBadges}
                  className={`flex-1 h-9 px-3 rounded-xl text-[12px] font-medium border transition-colors ${
                    showBadges
                      ? 'bg-[#007AFF]/12 border-[#007AFF] text-[#007AFF] dark:text-[#0A84FF]'
                      : 'border-[#D2D2D7]/80 dark:border-[#38383A] text-[#6E6E73] dark:text-[#98989D]'
                  }`}
                >
                  Badges
                </button>
              </div>
              <label className="block pt-1">
                <div className="flex items-center justify-between text-[11px] text-[#86868B] mb-1">
                  <span>Arc Light Intensity</span>
                  <span className="font-mono tabular-nums">{Math.round(glowIntensity * 100)}%</span>
                </div>
                <input
                  type="range"
                  min={0.5}
                  max={1.3}
                  step={0.05}
                  value={glowIntensity}
                  onChange={(e) => setGlowIntensity(Number(e.target.value))}
                  aria-label="Arc Light Intensity"
                  className="w-full accent-[#007AFF]"
                />
              </label>
            </div>
          </div>

          {/* Collapsible React Code Preview */}
          {showCode && (
            <div className="rounded-xl bg-[#0D1117] border border-[#38383A] overflow-hidden">
              <div className="px-3.5 py-2 border-b border-[#2C2C2E] flex items-center justify-between">
                <span className="text-[11px] font-mono text-[#98989D]">
                  CinematicArcTabBar.tsx
                </span>
                <button
                  type="button"
                  onClick={handleCopyCode}
                  className="h-7 px-2.5 rounded-lg bg-[#2C2C2E] hover:bg-[#3A3A3C] text-[11px] font-medium text-white flex items-center gap-1.5 transition-colors"
                >
                  {copied ? <Check className="w-3.5 h-3.5 text-[#30D158]" /> : <Copy className="w-3.5 h-3.5" />}
                  {copied ? 'Copied' : 'Copy'}
                </button>
              </div>
              <pre className="p-3.5 text-[11px] leading-relaxed font-mono text-[#E2E8F0] overflow-x-auto">
                {codeSnippet}
              </pre>
            </div>
          )}
        </div>

        {/* Footer Actions */}
        <div className="px-5 py-3.5 border-t border-[#D2D2D7]/80 dark:border-[#38383A] bg-[#F5F5F7]/70 dark:bg-[#161618] flex items-center justify-between gap-2 flex-wrap">
          <button
            type="button"
            onClick={() => setShowCode((v) => !v)}
            className="h-9 px-3.5 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12px] font-medium text-[#1D1D1F] dark:text-white flex items-center gap-1.5 hover:border-[#007AFF] transition-colors"
          >
            <Code2 className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
            {showCode ? 'Hide React Code' : 'View React Code'}
          </button>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onClose}
              className="h-9 px-3.5 rounded-xl text-[12px] font-medium text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.05] dark:hover:bg-white/[0.07] transition-colors"
            >
              Close
            </button>
            <button
              type="button"
              onClick={() => {
                onInsertToCanvas({ accent, activeIndex, showLabels, surface });
                onClose();
              }}
              className="h-9 px-4 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] hover:opacity-95 text-white text-[12px] font-semibold flex items-center gap-1.5 transition-opacity"
            >
              <Plus className="w-3.5 h-3.5" />
              Insert onto Canvas
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
