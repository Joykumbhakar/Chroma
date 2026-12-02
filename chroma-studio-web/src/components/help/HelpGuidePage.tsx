'use client';

import React, { useEffect, useMemo, useState } from 'react';
import Link from 'next/link';
import {
  ArrowLeft,
  BookOpen,
  Command,
  Download,
  Eraser,
  GitCommitHorizontal,
  Hand,
  Keyboard,
  Layers,
  MessageSquarePlus,
  Moon,
  MousePointer2,
  Palette,
  PenTool,
  Pencil,
  Pipette,
  Scaling,
  Search,
  Sparkles,
  Spline,
  Sun,
  Type,
  ZoomIn,
} from 'lucide-react';
import {
  QUICK_START_STEPS,
  TOOL_GUIDE_ITEMS,
  filterToolGuideItems,
} from '@/lib/studio/guideData';
import {
  ALL_SHORTCUT_GROUPS,
  filterShortcutGroups,
} from '@/lib/studio/shortcuts';
import {
  ToolsAndBlurDemo,
  ChromaGradientDemo,
  AlignMaskProtoDemo,
  CommandExportDemo,
} from '@/components/help/StudioStageshowDemos';
import { OfflineIndicator, PWAInstallButton } from '@/components/pwa/PWAInstallButton';

const THEME_STORAGE_KEY = 'nexgen_studio_theme_v1';

const INDEX_SECTIONS = [
  { id: 'overview', label: 'Overview' },
  { id: 'quick-start', label: 'Quick Start' },
  { id: 'canvas-tools', label: '11 Canvas Tools' },
  { id: 'corners-blur', label: 'Corners, Blur & Fonts' },
  { id: 'chroma-studio', label: 'Chroma Gradient Studio' },
  { id: 'align-mask', label: 'Align, Mask & Flows' },
  { id: 'export-oscln', label: 'Export & .oscln' },
  { id: 'shortcuts', label: 'Keyboard Shortcuts' },
] as const;

const TOOL_ICON_MAP: Record<string, React.ComponentType<{ className?: string }>> = {
  select: MousePointer2,
  pan: Hand,
  scale: Scaling,
  'point-edit': Spline,
  pen: PenTool,
  draw: Pencil,
  eraser: Eraser,
  eyedropper: Pipette,
  zoom: ZoomIn,
  comment: MessageSquarePlus,
  proto: GitCommitHorizontal,
};

export default function HelpGuidePage() {
  const [isDark, setIsDark] = useState(false);
  const [activeSection, setActiveSection] = useState<string>('overview');
  const [toolQuery, setToolQuery] = useState('');
  const [shortcutQuery, setShortcutQuery] = useState('');

  useEffect(() => {
    const raf = window.requestAnimationFrame(() => {
      const saved = localStorage.getItem(THEME_STORAGE_KEY);
      const prefersDark =
        saved === 'dark' ||
        (!saved && window.matchMedia('(prefers-color-scheme: dark)').matches);
      setIsDark(prefersDark);
    });
    return () => window.cancelAnimationFrame(raf);
  }, []);

  useEffect(() => {
    const root = document.documentElement;
    if (isDark) {
      root.classList.add('dark');
      localStorage.setItem(THEME_STORAGE_KEY, 'dark');
    } else {
      root.classList.remove('dark');
      localStorage.setItem(THEME_STORAGE_KEY, 'light');
    }
  }, [isDark]);

  const filteredTools = useMemo(
    () => filterToolGuideItems(TOOL_GUIDE_ITEMS, toolQuery),
    [toolQuery]
  );

  const filteredShortcuts = useMemo(
    () => filterShortcutGroups(ALL_SHORTCUT_GROUPS, shortcutQuery, 'all'),
    [shortcutQuery]
  );

  const jumpTo = (id: string) => {
    setActiveSection(id);
    const el = document.getElementById(id);
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  return (
    <div
      suppressHydrationWarning
      data-testid="help-guide-page"
      className="h-screen w-screen overflow-y-auto overflow-x-hidden bg-[#FFFFFF] dark:bg-[#0D0D0F] text-[#1D1D1F] dark:text-[#F5F5F7] transition-colors"
    >
      {/* Apple Frosted Top Navigation Bar */}
      <header className="sticky top-0 z-40 h-14 px-4 sm:px-6 bg-white/80 dark:bg-[#141416]/82 backdrop-blur-2xl backdrop-saturate-180 border-b border-black/[0.07] dark:border-white/[0.09] flex items-center justify-between gap-3">
        <div className="flex items-center gap-3 min-w-0">
          <Link
            href="/design-os"
            data-testid="help-back-to-studio"
            className="h-8 px-3 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[12px] font-medium flex items-center gap-1.5 transition-colors shrink-0"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Back to Studio</span>
          </Link>

          <div className="hidden sm:flex items-center gap-2 min-w-0">
            <span className="w-6 h-6 rounded-md bg-[#007AFF] dark:bg-[#0A84FF] text-white flex items-center justify-center text-[11px] font-semibold">
              N
            </span>
            <span className="text-[13px] font-semibold tracking-tight truncate">
              NexGen Design OS · User Guide
            </span>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <PWAInstallButton compact />
          <button
            type="button"
            onClick={() => setIsDark((prev) => !prev)}
            aria-label="Toggle Light and Dark theme"
            data-testid="help-theme-toggle"
            className="w-8 h-8 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] flex items-center justify-center text-[#1D1D1F] dark:text-white transition-colors"
          >
            {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
          </button>

          <Link
            href="/design-os"
            className="h-8 px-3.5 rounded-lg bg-[#007AFF] dark:bg-[#0A84FF] hover:brightness-105 text-white text-[12px] font-medium flex items-center gap-1.5 transition-all"
          >
            <Sparkles className="w-3.5 h-3.5" />
            <span>Open Studio</span>
          </Link>
        </div>
      </header>

      {/* Editorial Body with Sticky Left Index Sidebar (Stageshow / Apple Docs Rhythm) */}
      <div className="max-w-[1160px] mx-auto px-4 sm:px-6 lg:px-10 py-10 lg:py-14 grid grid-cols-1 lg:grid-cols-[200px_minmax(0,760px)] gap-10 lg:gap-14 justify-center">
        {/* Sticky Left Index */}
        <aside className="hidden lg:block">
          <nav aria-label="Guide Sections" className="sticky top-24 space-y-4">
            <div className="flex items-center gap-1.5 text-[12px] font-medium text-[#86868B] dark:text-[#98989D]">
              <BookOpen className="w-3.5 h-3.5" />
              <span>Index</span>
            </div>
            <div className="space-y-1">
              {INDEX_SECTIONS.map((sec) => {
                const active = activeSection === sec.id;
                return (
                  <button
                    key={sec.id}
                    type="button"
                    onClick={() => jumpTo(sec.id)}
                    className={`w-full text-left px-2.5 py-1.5 rounded-lg text-[13px] transition-colors ${
                      active
                        ? 'font-semibold text-[#1D1D1F] dark:text-white bg-black/[0.05] dark:bg-white/[0.08]'
                        : 'text-[#86868B] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    {sec.label}
                  </button>
                );
              })}
            </div>
          </nav>
        </aside>

        {/* Main Editorial Content Column */}
        <main className="min-w-0 space-y-16 pb-20">
          {/* Mobile Section Pills */}
          <div className="lg:hidden flex items-center gap-1.5 overflow-x-auto pb-1 -mx-1 px-1">
            {INDEX_SECTIONS.map((sec) => (
              <button
                key={sec.id}
                type="button"
                onClick={() => jumpTo(sec.id)}
                className={`h-8 px-3 rounded-lg text-[12px] font-medium whitespace-nowrap transition-colors ${
                  activeSection === sec.id
                    ? 'bg-[#007AFF] text-white'
                    : 'bg-[#F5F5F7] dark:bg-[#1C1C1E] text-[#6E6E73] dark:text-[#98989D]'
                }`}
              >
                {sec.label}
              </button>
            ))}
          </div>

          {/* 1. OVERVIEW */}
          <section id="overview" className="scroll-mt-24 space-y-5">
            <div className="space-y-2">
              <p className="text-[12px] font-semibold tracking-wide uppercase text-[#007AFF] dark:text-[#0A84FF]">
                Complete Guide & Animated Walkthroughs
              </p>
              <h1 className="text-[32px] sm:text-[40px] font-semibold tracking-[-0.03em] leading-[1.12]">
                How to Run & Master NexGen Design OS
              </h1>
              <p className="text-[15px] sm:text-[16px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed max-w-[64ch]">
                A precision vector canvas, live iOS prototype builder, and multi-layer Chroma shader studio — built with Apple macOS fluidity. Explore every tool below with live interactive animations.
              </p>
            </div>

            <ToolsAndBlurDemo
              isDark={isDark}
              caption="Live interactive walkthrough: dragging any of the 4 corner handles adjusts border radius smoothly while the macOS Glass Blur slider applies real translucent vibrancy."
            />
          </section>

          {/* 2. QUICK START */}
          <section id="quick-start" className="scroll-mt-24 space-y-5">
            <div className="space-y-1.5">
              <h2 className="text-[22px] font-semibold tracking-tight">Quick Start</h2>
              <p className="text-[14px] text-[#6E6E73] dark:text-[#98989D]">
                Go from an empty canvas to an interactive prototype and production export in four steps.
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
              {QUICK_START_STEPS.map((item) => (
                <div
                  key={item.step}
                  className="p-4 rounded-2xl bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/60 dark:border-[#2C2C2E] flex flex-col gap-2"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-[11px] font-mono font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                      STEP {item.step}
                    </span>
                    {item.shortcut && (
                      <kbd className="h-5 px-1.5 rounded-md bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[10px] font-mono text-[#1D1D1F] dark:text-[#F5F5F7] inline-flex items-center">
                        {item.shortcut}
                      </kbd>
                    )}
                  </div>
                  <h3 className="text-[14px] font-semibold">{item.title}</h3>
                  <p className="text-[13px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                    {item.detail}
                  </p>
                </div>
              ))}
            </div>
          </section>

          {/* 3. ALL 11 CANVAS TOOLS */}
          <section id="canvas-tools" className="scroll-mt-24 space-y-5">
            <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-3">
              <div className="space-y-1.5">
                <h2 className="text-[22px] font-semibold tracking-tight">All 11 Canvas Tools</h2>
                <p className="text-[14px] text-[#6E6E73] dark:text-[#98989D]">
                  Move (V) and Hand (H) stay pinned side-by-side in the toolbar; open the Tools menu or press any single-key shortcut for instant switching.
                </p>
              </div>

              <div className="relative w-full sm:w-56 shrink-0">
                <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={toolQuery}
                  onChange={(e) => setToolQuery(e.target.value)}
                  placeholder="Filter tools…"
                  aria-label="Filter canvas tools"
                  className="w-full h-9 pl-8 pr-3 rounded-xl bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[13px] placeholder:text-[#86868B] focus:outline-none focus:ring-2 focus:ring-[#007AFF]/40"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {filteredTools.map((tool) => {
                const Icon = TOOL_ICON_MAP[tool.id] ?? MousePointer2;
                return (
                  <div
                    key={tool.id}
                    className="p-4 rounded-2xl bg-[#F5F5F7]/75 dark:bg-[#1C1C1E]/90 border border-[#D2D2D7]/60 dark:border-[#2C2C2E] flex flex-col gap-2"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <span className="w-7 h-7 rounded-lg bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] flex items-center justify-center">
                          <Icon className="w-3.5 h-3.5" />
                        </span>
                        <span className="text-[14px] font-semibold">{tool.name}</span>
                      </div>
                      <kbd className="min-w-[24px] h-6 px-1.5 rounded-md bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#48484A] text-[11px] font-mono font-semibold text-[#1D1D1F] dark:text-white inline-flex items-center justify-center">
                        {tool.shortcut}
                      </kbd>
                    </div>
                    <p className="text-[13px] text-[#48484A] dark:text-[#C7C7CC] leading-relaxed">
                      {tool.summary}
                    </p>
                    <p className="text-[12px] text-[#86868B] dark:text-[#98989D]">
                      Tip: {tool.tip}
                    </p>
                  </div>
                );
              })}
            </div>
          </section>

          {/* 4. CORNERS, BLUR & CUSTOM FONTS */}
          <section id="corners-blur" className="scroll-mt-24 space-y-5">
            <div className="space-y-1.5">
              <h2 className="text-[22px] font-semibold tracking-tight">
                4-Corner Handles, Real Blur & Custom Fonts
              </h2>
              <p className="text-[14px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                Every rectangle, image, UI card, and component exposes interactive corner drag dots on canvas. Select multiple layers (or press ⌘A for Select All) and drag any corner handle to adjust every corner radius simultaneously.
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div className="p-4 rounded-2xl bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/60 dark:border-[#2C2C2E] space-y-1.5">
                <div className="flex items-center gap-2 text-[13px] font-semibold">
                  <Layers className="w-4 h-4 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>4-Corner Radius Dots</span>
                </div>
                <p className="text-[12px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                  Drag any corner dot inward or outward on selected shapes, images, or grouped components.
                </p>
              </div>
              <div className="p-4 rounded-2xl bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/60 dark:border-[#2C2C2E] space-y-1.5">
                <div className="flex items-center gap-2 text-[13px] font-semibold">
                  <Sparkles className="w-4 h-4 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>Real Frosted Blur</span>
                </div>
                <p className="text-[12px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                  Adjust native macOS precision sliders for layer blur, opacity, shadow elevation, and translucent menus.
                </p>
              </div>
              <div className="p-4 rounded-2xl bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/60 dark:border-[#2C2C2E] space-y-1.5">
                <div className="flex items-center gap-2 text-[13px] font-semibold">
                  <Type className="w-4 h-4 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>Import .otf / .ttf Fonts</span>
                </div>
                <p className="text-[12px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                  Load custom desktop fonts via the NexGen menu or Typography Inspector and use them immediately on text layers.
                </p>
              </div>
            </div>
          </section>

          {/* 5. CHROMA GRADIENT STUDIO */}
          <section id="chroma-studio" className="scroll-mt-24 space-y-5">
            <div className="space-y-1.5">
              <div className="flex items-center gap-2">
                <Palette className="w-5 h-5 text-[#007AFF] dark:text-[#0A84FF]" />
                <h2 className="text-[22px] font-semibold tracking-tight">Chroma Gradient & Shader Studio</h2>
              </div>
              <p className="text-[14px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                Press <kbd className="px-1.5 py-0.5 rounded bg-[#F5F5F7] dark:bg-[#2C2C2E] font-mono text-[12px]">⇧C</kbd> or click <strong>Chroma</strong> in the top bar or Fill Inspector to launch the 7-engine multi-layer studio (Linear, Radial, Conic, Mesh, Blob, Aurora, Liquid) with Auto-Harmony, Prompt-to-Palette, Image Color Extraction, FX Grain/Halftone/Dither, WCAG Contrast Auto-Fix, and 14-platform code handoff.
              </p>
            </div>

            <ChromaGradientDemo
              isDark={isDark}
              caption="Switching Apple presets inside Chroma Studio and sending a crisp multi-layer gradient directly onto your active NexGen Design Frame."
            />
          </section>

          {/* 6. ALIGN, MASKING & PROTOTYPING */}
          <section id="align-mask" className="scroll-mt-24 space-y-5">
            <div className="space-y-1.5">
              <h2 className="text-[22px] font-semibold tracking-tight">
                Auto-Align, Masking & Live iOS Prototypes
              </h2>
              <p className="text-[14px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                Use the context-aware Align menu (or <kbd className="px-1.5 py-0.5 rounded bg-[#F5F5F7] dark:bg-[#2C2C2E] font-mono text-[12px]">⌥A/H/D/W/V/S</kbd>) to align layers to each other or to the active frame. Right-click selections to Merge, Ungroup, Mask into Circles/Capsules/Stars, or Connect to target artboards for live iPhone testing.
              </p>
            </div>

            <AlignMaskProtoDemo
              isDark={isDark}
              caption="Auto-aligning layers, clipping an avatar card with a Circle Mask, and previewing the connected screen transition inside the live iPhone device frame."
            />
          </section>

          {/* 7. COMMAND PALETTE & EXPORT (.OSCLN / PNG / SVG / JSON) */}
          <section id="export-oscln" className="scroll-mt-24 space-y-5">
            <div className="space-y-1.5">
              <div className="flex items-center gap-2">
                <Download className="w-5 h-5 text-[#007AFF] dark:text-[#0A84FF]" />
                <h2 className="text-[22px] font-semibold tracking-tight">
                  Command Palette & Export (.oscln, PNG, SVG, JSON)
                </h2>
              </div>
              <p className="text-[14px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                Open the Command Palette with <kbd className="px-1.5 py-0.5 rounded bg-[#F5F5F7] dark:bg-[#2C2C2E] font-mono text-[12px]">⌘K</kbd> or press <kbd className="px-1.5 py-0.5 rounded bg-[#F5F5F7] dark:bg-[#2C2C2E] font-mono text-[12px]">⇧⌘E</kbd> to export selected layers or entire frames at 1x–4x PNG, clean vector SVG, structured JSON, interactive HTML5, or native editable <strong>.oscln</strong> project files.
              </p>
            </div>

            <CommandExportDemo
              isDark={isDark}
              caption="Launching Command Palette with ⌘K, opening Export, selecting native .oscln format, and saving your project in seconds."
            />
          </section>

          {/* 8. COMPLETE KEYBOARD SHORTCUTS DIRECTORY */}
          <section id="shortcuts" className="scroll-mt-24 space-y-5">
            <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-3">
              <div className="space-y-1.5">
                <div className="flex items-center gap-2">
                  <Keyboard className="w-5 h-5 text-[#007AFF] dark:text-[#0A84FF]" />
                  <h2 className="text-[22px] font-semibold tracking-tight">Complete Keyboard Shortcuts</h2>
                </div>
                <p className="text-[14px] text-[#6E6E73] dark:text-[#98989D]">
                  Press <kbd className="px-1.5 py-0.5 rounded bg-[#F5F5F7] dark:bg-[#2C2C2E] font-mono text-[12px]">?</kbd> or <kbd className="px-1.5 py-0.5 rounded bg-[#F5F5F7] dark:bg-[#2C2C2E] font-mono text-[12px]">⌘/</kbd> inside the Studio at any time to open this searchable cheat sheet.
                </p>
              </div>

              <div className="relative w-full sm:w-56 shrink-0">
                <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={shortcutQuery}
                  onChange={(e) => setShortcutQuery(e.target.value)}
                  placeholder="Search shortcuts…"
                  aria-label="Search keyboard shortcuts"
                  className="w-full h-9 pl-8 pr-3 rounded-xl bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[13px] placeholder:text-[#86868B] focus:outline-none focus:ring-2 focus:ring-[#007AFF]/40"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {filteredShortcuts.map((group) => (
                <div
                  key={group.id}
                  className="rounded-2xl bg-[#F5F5F7]/75 dark:bg-[#1C1C1E]/90 border border-[#D2D2D7]/60 dark:border-[#2C2C2E] overflow-hidden"
                >
                  <div className="px-4 py-2.5 border-b border-[#D2D2D7]/60 dark:border-[#2C2C2E] flex items-center justify-between">
                    <span className="text-[12px] font-semibold text-[#1D1D1F] dark:text-white">
                      {group.title}
                    </span>
                    <span className="text-[10px] font-mono uppercase tracking-wider text-[#86868B]">
                      {group.scope}
                    </span>
                  </div>
                  <div className="divide-y divide-[#D2D2D7]/45 dark:divide-[#2C2C2E]">
                    {group.items.map((item) => (
                      <div
                        key={`${group.id}-${item.label}`}
                        className="px-4 py-2 flex items-center justify-between gap-3"
                      >
                        <span className="text-[12px] text-[#48484A] dark:text-[#D1D1D6]">
                          {item.label}
                        </span>
                        <div className="flex items-center gap-1 shrink-0">
                          {item.keys.map((k) => (
                            <kbd
                              key={k}
                              className="min-w-[22px] h-5 px-1.5 rounded-md bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#48484A] text-[10px] font-mono font-medium text-[#1D1D1F] dark:text-[#F5F5F7] inline-flex items-center justify-center"
                            >
                              {k}
                            </kbd>
                          ))}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              ))}
            </div>

            {/* Bottom Callout */}
            <div className="p-5 rounded-2xl bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/70 dark:border-[#2C2C2E] flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="text-[15px] font-semibold flex items-center gap-2">
                  <Command className="w-4 h-4 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>Ready to build your next interface?</span>
                </div>
                <p className="text-[13px] text-[#6E6E73] dark:text-[#98989D]">
                  Return to NexGen Design OS to launch a template, open Chroma Studio, or run the in-app interactive tutorial.
                </p>
              </div>
              <Link
                href="/design-os"
                className="h-10 px-5 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] hover:brightness-105 text-white text-[13px] font-medium inline-flex items-center justify-center gap-2 shrink-0 transition-all"
              >
                <span>Open Design Studio</span>
              </Link>
            </div>
          </section>
        </main>
      </div>
      <OfflineIndicator />
    </div>
  );
}
