'use client';

import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeftRight,
  Check,
  HelpCircle,
  Image as ImageIcon,
  Layers,
  RefreshCw,
  Search,
  Sparkles,
  X,
} from 'lucide-react';
import {
  NEW_PROJECT_CATEGORIES,
  NEW_PROJECT_PRESETS,
  NEW_PROJECT_TEMPLATES,
  computePresetWireframeSize,
  convertDimensionToPixels,
  convertPixelsToUnit,
  filterProjectTemplates,
  resolveNewProjectBackgroundFill,
  type NewProjectBackgroundMode,
  type NewProjectBitDepth,
  type NewProjectCategory,
  type NewProjectColorMode,
  type NewProjectColorProfile,
  type NewProjectDpiUnit,
  type NewProjectPreset,
  type NewProjectSpec,
  type NewProjectTemplateCard,
  type NewProjectUnit,
} from '@/lib/studio/newProjectConfig';

interface NewProjectModalProps {
  open: boolean;
  onClose: () => void;
  onCreateProject: (spec: NewProjectSpec) => void;
}

const UNIT_OPTIONS: Array<{ value: NewProjectUnit; label: string }> = [
  { value: 'px', label: 'Pixels' },
  { value: 'percent', label: 'Percent' },
  { value: 'in', label: 'Inches' },
  { value: 'cm', label: 'Centimeters' },
  { value: 'mm', label: 'Millimeters' },
];

const BACKGROUND_OPTIONS: Array<{ value: NewProjectBackgroundMode; label: string }> = [
  { value: 'white', label: 'White' },
  { value: 'dark', label: 'Dark' },
  { value: 'transparent', label: 'Transparent' },
  { value: 'custom', label: 'Custom' },
];

const COLOR_MODES: NewProjectColorMode[] = ['RGB', 'CMYK', 'Grayscale'];
const BIT_DEPTHS: NewProjectBitDepth[] = ['8 bit', '16 bit', '32 bit'];
const COLOR_PROFILES: NewProjectColorProfile[] = ['sRGB', 'Display P3', 'Adobe RGB', 'Linear sRGB'];

export default function NewProjectModal({
  open,
  onClose,
  onCreateProject,
}: NewProjectModalProps) {
  // Left pane: template gallery filters
  const [withSymbols, setWithSymbols] = useState(true);
  const [withPhoto, setWithPhoto] = useState(true);
  const [showFilterTip, setShowFilterTip] = useState(false);
  const [keywords, setKeywords] = useState('');
  const [shuffleSeed, setShuffleSeed] = useState(0);
  const [selectedTemplateId, setSelectedTemplateId] = useState<string | null>(null);

  // Center pane: preset categories
  const [category, setCategory] = useState<NewProjectCategory>('Social');
  const [selectedPresetId, setSelectedPresetId] = useState<string>('youtube-thumbnail');

  // Right pane: document dimensions & settings (defaults match reference: 1280 x 720, 72 PPI, White, RGB 8 bit sRGB)
  const [projectName, setProjectName] = useState('New Project');
  const [widthPx, setWidthPx] = useState(1280);
  const [heightPx, setHeightPx] = useState(720);
  const [unit, setUnit] = useState<NewProjectUnit>('px');
  const [dpi, setDpi] = useState(72);
  const [dpiUnit, setDpiUnit] = useState<NewProjectDpiUnit>('ppi');
  const [backgroundMode, setBackgroundMode] = useState<NewProjectBackgroundMode>('white');
  const [customBgHex, setCustomBgHex] = useState('#FFFFFF');
  const [artboards, setArtboards] = useState(false);
  const [colorMode, setColorMode] = useState<NewProjectColorMode>('RGB');
  const [bitDepth, setBitDepth] = useState<NewProjectBitDepth>('8 bit');
  const [colorProfile, setColorProfile] = useState<NewProjectColorProfile>('sRGB');

  // Mobile pane switcher so all 3 columns work cleanly at 390px
  const [mobilePane, setMobilePane] = useState<'presets' | 'setup' | 'templates'>('presets');

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onClose();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  const filteredTemplates = useMemo(() => {
    const list = filterProjectTemplates(NEW_PROJECT_TEMPLATES, {
      withSymbols,
      withPhoto,
      keywords,
    });
    if (shuffleSeed === 0 || list.length <= 1) return list;
    const offset = shuffleSeed % list.length;
    return [...list.slice(offset), ...list.slice(0, offset)];
  }, [withSymbols, withPhoto, keywords, shuffleSeed]);

  const categoryPresets = useMemo(
    () => NEW_PROJECT_PRESETS.filter((p) => p.category === category),
    [category]
  );

  const selectedTemplate = useMemo(
    () => NEW_PROJECT_TEMPLATES.find((t) => t.id === selectedTemplateId) || null,
    [selectedTemplateId]
  );

  if (!open) return null;

  const displayWidth = convertPixelsToUnit(widthPx, unit, dpi, dpiUnit, 1280);
  const displayHeight = convertPixelsToUnit(heightPx, unit, dpi, dpiUnit, 720);
  const resolvedSwatchHex =
    backgroundMode === 'transparent'
      ? 'transparent'
      : resolveNewProjectBackgroundFill(backgroundMode, customBgHex);

  const handleSelectPreset = (preset: NewProjectPreset) => {
    setSelectedPresetId(preset.id);
    setSelectedTemplateId(null);
    setWidthPx(preset.width);
    setHeightPx(preset.height);
    setDpi(preset.dpi);
    setDpiUnit('ppi');
    if (preset.category === 'Print') {
      setColorMode('CMYK');
    } else if (colorMode === 'CMYK') {
      setColorMode('RGB');
    }
  };

  const handleSelectTemplate = (tpl: NewProjectTemplateCard) => {
    if (selectedTemplateId === tpl.id) {
      setSelectedTemplateId(null);
      return;
    }
    setSelectedTemplateId(tpl.id);
    setSelectedPresetId('');
    setProjectName(tpl.title);
    setWidthPx(tpl.width);
    setHeightPx(tpl.height);
    setDpi(tpl.dpi);
    setBackgroundMode(tpl.backgroundMode);
    if (tpl.customBgHex) setCustomBgHex(tpl.customBgHex);
    setArtboards(tpl.artboards);
    setCategory(tpl.category);
  };

  const handleSwapDimensions = () => {
    setWidthPx(heightPx);
    setHeightPx(widthPx);
    setSelectedPresetId('');
  };

  const handleWidthInput = (raw: string) => {
    const val = Number(raw);
    if (!Number.isFinite(val) || val <= 0) return;
    setWidthPx(Math.min(8192, convertDimensionToPixels(val, unit, dpi, dpiUnit, 1280)));
    setSelectedPresetId('');
  };

  const handleHeightInput = (raw: string) => {
    const val = Number(raw);
    if (!Number.isFinite(val) || val <= 0) return;
    setHeightPx(Math.min(8192, convertDimensionToPixels(val, unit, dpi, dpiUnit, 720)));
    setSelectedPresetId('');
  };

  const handleCreate = (e?: React.FormEvent) => {
    e?.preventDefault();
    const safeName = projectName.trim() || 'New Project';
    onCreateProject({
      name: safeName,
      widthPx: Math.max(64, Math.min(8192, Math.round(widthPx))),
      heightPx: Math.max(64, Math.min(8192, Math.round(heightPx))),
      dpi: Math.max(36, Math.min(1200, Math.round(dpi))),
      dpiUnit,
      unit,
      backgroundMode,
      customBgHex,
      artboards,
      colorMode,
      bitDepth,
      colorProfile,
      selectedTemplateId: selectedTemplate?.id,
      starterTemplateId: selectedTemplate?.starterTemplateId,
      scaffoldKind: selectedTemplate?.scaffoldKind,
    });
    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="New Project"
      data-testid="new-project-modal"
      className="fixed inset-0 z-[74] flex items-center justify-center p-2 sm:p-5 bg-black/60"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="w-full max-w-[1060px] max-h-[90vh] rounded-[20px] bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7] dark:border-[#38383A] shadow-2xl overflow-hidden flex flex-col text-[#1D1D1F] dark:text-[#F5F5F7]">
        {/* Top Modal Title Bar */}
        <div className="h-12 px-4 sm:px-5 border-b border-[#D2D2D7]/80 dark:border-[#38383A] flex items-center justify-between gap-3 shrink-0 bg-[#F5F5F7]/75 dark:bg-[#242426]">
          <div className="flex items-center gap-2.5 min-w-0">
            <h2 className="text-[14px] font-semibold tracking-tight text-[#1D1D1F] dark:text-white">
              New Project
            </h2>
            <span className="hidden sm:inline text-[11px] text-[#86868B] font-mono tabular-nums">
              {widthPx} × {heightPx} px · {dpi} {dpiUnit === 'ppi' ? 'PPI' : 'PPCM'}
            </span>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close New Project"
            className="w-7 h-7 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Mobile Segmented Navigation (< lg) */}
        <div className="lg:hidden px-3 py-2 border-b border-[#D2D2D7]/80 dark:border-[#38383A] bg-[#F5F5F7]/60 dark:bg-[#1C1C1E] shrink-0">
          <div className="grid grid-cols-3 gap-1 p-0.5 rounded-xl bg-black/[0.06] dark:bg-white/[0.08]">
            {(
              [
                { id: 'presets', label: 'Presets' },
                { id: 'setup', label: 'Document' },
                { id: 'templates', label: 'Templates' },
              ] as const
            ).map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => setMobilePane(tab.id)}
                className={`h-8 rounded-lg text-[12px] font-medium transition-colors ${
                  mobilePane === tab.id
                    ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                    : 'text-[#6E6E73] dark:text-[#98989D]'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        {/* 3-Column Studio Body (Left Templates | Center Presets | Right Document Setup) */}
        <div className="flex-1 min-h-0 grid grid-cols-1 lg:grid-cols-[276px_minmax(0,1fr)_292px] overflow-hidden">
          {/* COLUMN 1: Starter Template Browser (With Symbols / With Photo / Keywords) */}
          <section
            aria-label="Template Gallery"
            className={`${
              mobilePane === 'templates' ? 'flex' : 'hidden lg:flex'
            } flex-col min-h-0 border-r border-[#D2D2D7]/70 dark:border-[#38383A] bg-[#F5F5F7]/50 dark:bg-[#18181A]`}
          >
            <div className="p-3.5 space-y-2.5 border-b border-[#D2D2D7]/60 dark:border-[#38383A]/80 shrink-0">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-3 flex-wrap">
                  <label className="inline-flex items-center gap-1.5 text-[12px] text-[#1D1D1F] dark:text-[#E5E5EA] cursor-pointer select-none">
                    <input
                      type="checkbox"
                      checked={withSymbols}
                      onChange={(e) => setWithSymbols(e.target.checked)}
                      className="w-3.5 h-3.5 rounded accent-[#007AFF]"
                    />
                    <span>With Symbols</span>
                  </label>
                  <label className="inline-flex items-center gap-1.5 text-[12px] text-[#1D1D1F] dark:text-[#E5E5EA] cursor-pointer select-none">
                    <input
                      type="checkbox"
                      checked={withPhoto}
                      onChange={(e) => setWithPhoto(e.target.checked)}
                      className="w-3.5 h-3.5 rounded accent-[#007AFF]"
                    />
                    <span>With Photo</span>
                  </label>
                </div>

                <button
                  type="button"
                  onClick={() => setShowFilterTip((v) => !v)}
                  aria-label="Template Filter Info"
                  className="w-6 h-6 rounded-md bg-black/[0.06] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[#6E6E73] dark:text-[#98989D] flex items-center justify-center transition-colors shrink-0"
                >
                  <HelpCircle className="w-3.5 h-3.5" />
                </button>
              </div>

              {showFilterTip && (
                <p className="text-[11px] leading-snug text-[#6E6E73] dark:text-[#98989D] bg-white dark:bg-[#242426] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2.5 py-2">
                  Filter starter layouts containing reusable UI symbols or visual artwork. Click any card to pre-fill dimensions and starter layers.
                </p>
              )}

              <div className="flex items-center gap-1.5">
                <label className="relative flex-1">
                  <span className="sr-only">Keywords</span>
                  <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={keywords}
                    onChange={(e) => setKeywords(e.target.value)}
                    placeholder="Keywords..."
                    aria-label="Keywords"
                    className="w-full h-8 pl-8 pr-2.5 rounded-lg bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
                  />
                </label>
                <button
                  type="button"
                  onClick={() => setShuffleSeed((s) => s + 1)}
                  aria-label="Refresh Templates"
                  title="Shuffle starter templates"
                  className="w-8 h-8 rounded-lg bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] hover:border-[#007AFF] text-[#6E6E73] dark:text-[#E5E5EA] flex items-center justify-center transition-colors shrink-0"
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>

            {/* Scrollable Visual Template Cards */}
            <div className="flex-1 overflow-y-auto studio-scroll p-3 space-y-2.5">
              {filteredTemplates.length === 0 ? (
                <div className="py-10 px-4 text-center text-[12px] text-[#86868B]">
                  No starter templates match &ldquo;{keywords}&rdquo;.
                </div>
              ) : (
                filteredTemplates.map((tpl) => {
                  const active = selectedTemplateId === tpl.id;
                  return (
                    <button
                      key={tpl.id}
                      type="button"
                      onClick={() => handleSelectTemplate(tpl)}
                      className={`w-full text-left rounded-xl p-2 border transition-colors ${
                        active
                          ? 'bg-[#007AFF]/10 dark:bg-[#0A84FF]/15 border-[#007AFF] dark:border-[#0A84FF]'
                          : 'bg-white dark:bg-[#242426] border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF]/60'
                      }`}
                    >
                      <div
                        style={{
                          backgroundImage: `linear-gradient(135deg, ${tpl.accentFrom}, ${tpl.accentTo})`,
                        }}
                        className="h-16 rounded-lg relative overflow-hidden p-2 flex flex-col justify-between"
                      >
                        <div className="flex items-center justify-between">
                          <span className="text-[9.5px] font-semibold text-white/95 bg-black/25 px-1.5 py-0.5 rounded-md">
                            {tpl.category}
                          </span>
                          <div className="flex items-center gap-1 text-white/90">
                            {tpl.hasSymbols && <Layers className="w-3 h-3" />}
                            {tpl.hasPhoto && <ImageIcon className="w-3 h-3" />}
                          </div>
                        </div>
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-[10px] font-mono text-white/90 tabular-nums">
                            {tpl.width} × {tpl.height}
                          </span>
                          {active && (
                            <span className="w-4 h-4 rounded-full bg-white text-[#007AFF] flex items-center justify-center">
                              <Check className="w-2.5 h-2.5" />
                            </span>
                          )}
                        </div>
                      </div>
                      <div className="mt-2 px-0.5">
                        <div className="text-[12px] font-medium text-[#1D1D1F] dark:text-white truncate">
                          {tpl.title}
                        </div>
                        <div className="text-[10.5px] text-[#86868B] truncate mt-0.5">
                          {tpl.subtitle}
                        </div>
                      </div>
                    </button>
                  );
                })
              )}
            </div>
          </section>

          {/* COLUMN 2: Canvas Size Presets (Social / Print / Photo / Screen / Mobile / Ads / 2ⁿ) */}
          <section
            aria-label="Canvas Presets"
            className={`${
              mobilePane === 'presets' ? 'flex' : 'hidden lg:flex'
            } flex-col min-h-0 border-r border-[#D2D2D7]/70 dark:border-[#38383A] bg-white dark:bg-[#1C1C1E]`}
          >
            {/* Category Tabs */}
            <div
              role="tablist"
              aria-label="Preset categories"
              className="px-3.5 pt-3 pb-2 border-b border-[#D2D2D7]/70 dark:border-[#38383A] flex items-center gap-1 overflow-x-auto no-scrollbar shrink-0"
            >
              {NEW_PROJECT_CATEGORIES.map((cat) => {
                const selected = category === cat.id;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    role="tab"
                    aria-selected={selected}
                    onClick={() => setCategory(cat.id)}
                    className={`h-7 px-2.5 rounded-lg text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors ${
                      selected
                        ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                        : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.05] dark:hover:bg-white/[0.07] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    {cat.label}
                  </button>
                );
              })}
            </div>

            {/* Proportional Aspect-Ratio Wireframe Preset Grid */}
            <div className="flex-1 overflow-y-auto studio-scroll p-3.5">
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                {categoryPresets.map((preset) => {
                  const isSelected = selectedPresetId === preset.id;
                  const box = computePresetWireframeSize(preset.width, preset.height, 64, 46);
                  return (
                    <button
                      key={preset.id}
                      type="button"
                      onClick={() => handleSelectPreset(preset)}
                      onDoubleClick={() => {
                        handleSelectPreset(preset);
                        onCreateProject({
                          name: projectName.trim() || preset.name,
                          widthPx: preset.width,
                          heightPx: preset.height,
                          dpi: preset.dpi,
                          dpiUnit: 'ppi',
                          unit: 'px',
                          backgroundMode,
                          customBgHex,
                          artboards,
                          colorMode: preset.category === 'Print' ? 'CMYK' : colorMode,
                          bitDepth,
                          colorProfile,
                        });
                        onClose();
                      }}
                      className={`group rounded-xl p-3 border text-center flex flex-col items-center justify-between gap-2.5 transition-colors ${
                        isSelected
                          ? 'bg-[#007AFF]/10 dark:bg-[#0A84FF]/14 border-[#007AFF] dark:border-[#0A84FF]'
                          : 'bg-[#F5F5F7]/70 dark:bg-[#242426] border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF]/60'
                      }`}
                    >
                      <div className="h-[52px] w-full flex items-center justify-center">
                        <div
                          style={{ width: box.w, height: box.h }}
                          className={`rounded-[3px] border transition-colors ${
                            isSelected
                              ? 'border-[#007AFF] dark:border-[#0A84FF] bg-[#007AFF]/12 dark:bg-[#0A84FF]/15'
                              : 'border-[#86868B]/70 dark:border-[#98989D]/70 bg-white/60 dark:bg-white/[0.03] group-hover:border-[#007AFF]/80'
                          }`}
                        />
                      </div>
                      <div className="w-full min-w-0">
                        <div className="text-[11.5px] font-semibold text-[#1D1D1F] dark:text-white leading-tight truncate">
                          {preset.name}
                        </div>
                        <div className="text-[10.5px] text-[#86868B] font-mono tabular-nums mt-0.5">
                          {preset.width} × {preset.height} px
                        </div>
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>
          </section>

          {/* COLUMN 3: Document Properties & Create Action */}
          <form
            onSubmit={handleCreate}
            aria-label="Document Setup"
            className={`${
              mobilePane === 'setup' ? 'flex' : 'hidden lg:flex'
            } flex-col min-h-0 bg-[#F5F5F7]/45 dark:bg-[#1C1C1E]`}
          >
            <div className="flex-1 overflow-y-auto studio-scroll p-4 space-y-4">
              {/* Name */}
              <label className="block space-y-1.5">
                <span className="text-[11.5px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                  Name
                </span>
                <input
                  type="text"
                  value={projectName}
                  onChange={(e) => setProjectName(e.target.value)}
                  aria-label="Project Name Input"
                  placeholder="New Project"
                  className="w-full h-9 px-3 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[13px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                />
              </label>

              {/* Width ⇄ Height + Units */}
              <div className="space-y-1.5">
                <div className="grid grid-cols-[1fr_28px_1fr] items-end gap-1.5">
                  <label className="block space-y-1">
                    <span className="text-[11.5px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                      Width
                    </span>
                    <input
                      type="number"
                      min={1}
                      step={unit === 'px' ? 1 : 0.1}
                      value={displayWidth}
                      onChange={(e) => handleWidthInput(e.target.value)}
                      aria-label="Document Width"
                      className="w-full h-9 px-2.5 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12.5px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                    />
                  </label>

                  <button
                    type="button"
                    onClick={handleSwapDimensions}
                    aria-label="Swap Width and Height"
                    title="Swap Width and Height"
                    className="h-9 w-7 rounded-lg bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] hover:border-[#007AFF] text-[#6E6E73] dark:text-[#E5E5EA] flex items-center justify-center transition-colors"
                  >
                    <ArrowLeftRight className="w-3.5 h-3.5" />
                  </button>

                  <label className="block space-y-1">
                    <span className="text-[11.5px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                      Height
                    </span>
                    <input
                      type="number"
                      min={1}
                      step={unit === 'px' ? 1 : 0.1}
                      value={displayHeight}
                      onChange={(e) => handleHeightInput(e.target.value)}
                      aria-label="Document Height"
                      className="w-full h-9 px-2.5 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12.5px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                    />
                  </label>
                </div>

                <label className="block">
                  <span className="sr-only">Dimension Unit</span>
                  <select
                    value={unit}
                    onChange={(e) => setUnit(e.target.value as NewProjectUnit)}
                    aria-label="Dimension Unit"
                    className="w-full h-9 px-2.5 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12.5px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                  >
                    {UNIT_OPTIONS.map((u) => (
                      <option key={u.value} value={u.value}>
                        {u.label}
                      </option>
                    ))}
                  </select>
                </label>
              </div>

              {/* DPI + Resolution Unit */}
              <div className="space-y-1.5">
                <span className="text-[11.5px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                  DPI
                </span>
                <div className="grid grid-cols-[84px_1fr] gap-2">
                  <input
                    type="number"
                    min={36}
                    max={1200}
                    value={dpi}
                    onChange={(e) => setDpi(Math.max(1, Number(e.target.value) || 72))}
                    aria-label="Document DPI"
                    className="w-full h-9 px-2.5 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12.5px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                  />
                  <select
                    value={dpiUnit}
                    onChange={(e) => setDpiUnit(e.target.value as NewProjectDpiUnit)}
                    aria-label="DPI Unit"
                    className="w-full h-9 px-2.5 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12.5px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                  >
                    <option value="ppi">Pixels / Inch</option>
                    <option value="ppcm">Pixels / cm</option>
                  </select>
                </div>
              </div>

              {/* Background + Swatch + Artboards */}
              <div className="space-y-1.5">
                <span className="text-[11.5px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                  Background
                </span>
                <div className="flex items-center gap-2">
                  <select
                    value={backgroundMode}
                    onChange={(e) => {
                      const nextMode = e.target.value as NewProjectBackgroundMode;
                      setBackgroundMode(nextMode);
                      if (nextMode === 'white') setCustomBgHex('#FFFFFF');
                      if (nextMode === 'dark') setCustomBgHex('#1C1C1E');
                    }}
                    aria-label="Document Background"
                    className="flex-1 h-9 px-2.5 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12.5px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                  >
                    {BACKGROUND_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>
                        {opt.label}
                      </option>
                    ))}
                  </select>

                  <label
                    title="Custom background color"
                    className="relative w-9 h-9 rounded-xl border border-[#D2D2D7] dark:border-[#48484A] overflow-hidden shrink-0 cursor-pointer"
                    style={{
                      backgroundColor: resolvedSwatchHex === 'transparent' ? '#2C2C2E' : resolvedSwatchHex,
                      backgroundImage:
                        resolvedSwatchHex === 'transparent'
                          ? 'repeating-conic-gradient(#8E8E93 0% 25%, #3A3A3C 0% 50%)'
                          : undefined,
                      backgroundSize: resolvedSwatchHex === 'transparent' ? '10px 10px' : undefined,
                    }}
                  >
                    <input
                      type="color"
                      value={customBgHex}
                      onChange={(e) => {
                        setCustomBgHex(e.target.value.toUpperCase());
                        setBackgroundMode('custom');
                      }}
                      aria-label="Background Color Swatch"
                      className="opacity-0 absolute inset-0 w-full h-full cursor-pointer"
                    />
                  </label>
                </div>

                <label className="inline-flex items-center gap-2 pt-1 text-[12px] text-[#1D1D1F] dark:text-[#E5E5EA] cursor-pointer select-none">
                  <input
                    type="checkbox"
                    checked={artboards}
                    onChange={(e) => setArtboards(e.target.checked)}
                    className="w-3.5 h-3.5 rounded accent-[#007AFF]"
                  />
                  <span>Artboards</span>
                  <span className="text-[10.5px] text-[#86868B]">
                    {artboards ? '(2 linked screens)' : '(single canvas)'}
                  </span>
                </label>
              </div>

              {/* Mode + Bit Depth + Profile */}
              <div className="space-y-1.5">
                <div className="grid grid-cols-2 gap-2">
                  <span className="text-[11.5px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                    Mode
                  </span>
                  <span className="text-[11.5px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                    Profile
                  </span>
                </div>
                <div className="grid grid-cols-[1fr_1fr_1.2fr] gap-1.5">
                  <select
                    value={colorMode}
                    onChange={(e) => setColorMode(e.target.value as NewProjectColorMode)}
                    aria-label="Color Mode"
                    className="h-9 px-2 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                  >
                    {COLOR_MODES.map((m) => (
                      <option key={m} value={m}>
                        {m}
                      </option>
                    ))}
                  </select>
                  <select
                    value={bitDepth}
                    onChange={(e) => setBitDepth(e.target.value as NewProjectBitDepth)}
                    aria-label="Bit Depth"
                    className="h-9 px-2 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                  >
                    {BIT_DEPTHS.map((d) => (
                      <option key={d} value={d}>
                        {d}
                      </option>
                    ))}
                  </select>
                  <select
                    value={colorProfile}
                    onChange={(e) => setColorProfile(e.target.value as NewProjectColorProfile)}
                    aria-label="Color Profile"
                    className="h-9 px-2 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                  >
                    {COLOR_PROFILES.map((p) => (
                      <option key={p} value={p}>
                        {p}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {selectedTemplate && (
                <div className="rounded-xl px-3 py-2 bg-[#007AFF]/10 dark:bg-[#0A84FF]/14 border border-[#007AFF]/30 flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 min-w-0">
                    <Sparkles className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF] shrink-0" />
                    <span className="text-[11.5px] font-medium text-[#1D1D1F] dark:text-white truncate">
                      Template: {selectedTemplate.title}
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => setSelectedTemplateId(null)}
                    aria-label="Clear selected template"
                    className="text-[10.5px] font-medium text-[#007AFF] dark:text-[#0A84FF] hover:underline shrink-0"
                  >
                    Clear
                  </button>
                </div>
              )}
            </div>

            {/* Sticky Bottom Create Action */}
            <div className="p-4 border-t border-[#D2D2D7]/70 dark:border-[#38383A] bg-white/80 dark:bg-[#242426] space-y-2 shrink-0">
              <div className="text-[11px] text-[#86868B] font-mono tabular-nums flex items-center justify-between">
                <span>
                  {widthPx} × {heightPx} px
                </span>
                <span>
                  {colorMode} · {bitDepth} · {colorProfile}
                </span>
              </div>
              <button
                type="submit"
                className="w-full h-10 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] hover:opacity-95 text-white text-[13px] font-semibold transition-opacity cursor-pointer"
              >
                Create
              </button>
            </div>
          </form>
        </div>

        {/* Mobile Sticky Create Bar when viewing Presets/Templates (< lg) */}
        {mobilePane !== 'setup' && (
          <div className="lg:hidden px-3 py-2.5 border-t border-[#D2D2D7]/80 dark:border-[#38383A] bg-[#F5F5F7] dark:bg-[#242426] flex items-center justify-between gap-2 shrink-0">
            <div className="text-[11px] text-[#6E6E73] dark:text-[#98989D] font-mono tabular-nums truncate">
              {projectName || 'New Project'} · {widthPx}×{heightPx}px
            </div>
            <button
              type="button"
              onClick={() => handleCreate()}
              className="h-9 px-4 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] text-white text-[12.5px] font-semibold shrink-0"
            >
              Create
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
