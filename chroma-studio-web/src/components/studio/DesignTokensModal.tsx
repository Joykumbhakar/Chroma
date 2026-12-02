'use client';

import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Check,
  CheckCircle2,
  Code2,
  Copy,
  Download,
  Eye,
  Layers,
  Palette,
  Sparkles,
  SunMoon,
  Type,
  Wand2,
  X,
} from 'lucide-react';
import {
  APPLE_HIG_COLOR_TOKENS,
  APPLE_HIG_TYPOGRAPHY_TOKENS,
  CANVAS_THEME_PRESETS,
  exportDesignSystemTokens,
  type CanvasThemePreset,
  type DesignColorToken,
  type TextContrastAuditItem,
  type TokenExportFormat,
  type TypographyScaleToken,
} from '@/lib/studio/designTokens';

export type DesignTokensTab = 'themes' | 'typography' | 'contrast' | 'export';

interface DesignTokensModalProps {
  open: boolean;
  isDark: boolean;
  hasSelection: boolean;
  selectionIsText: boolean;
  selectionName?: string;
  activeFrameName?: string;
  contrastAuditItems: TextContrastAuditItem[];
  onClose: () => void;
  onApplyColorToken: (hex: string, target: 'fill' | 'stroke' | 'artboard', label: string) => void;
  onApplyCanvasTheme: (theme: CanvasThemePreset, remapAccents: boolean) => void;
  onApplyTypographyToken: (token: TypographyScaleToken, mode: 'apply' | 'insert') => void;
  onFixTextContrast: (item: TextContrastAuditItem, targetLevel: 'AA' | 'AAA') => void;
  onFixAllTextContrast: (targetLevel: 'AA' | 'AAA') => void;
  onSelectAuditedLayer: (layerId: string) => void;
  onToast: (message: string, variant?: 'info' | 'success' | 'error') => void;
}

const EXPORT_FORMATS: Array<{ id: TokenExportFormat; label: string; ext: string }> = [
  { id: 'css', label: 'CSS Variables (:root)', ext: 'css' },
  { id: 'tailwind', label: 'Tailwind v4 (@theme)', ext: 'css' },
  { id: 'w3c-json', label: 'W3C Design Tokens JSON', ext: 'json' },
  { id: 'swiftui', label: 'SwiftUI Color Extension', ext: 'swift' },
];

export default function DesignTokensModal({
  open,
  isDark,
  hasSelection,
  selectionIsText,
  selectionName,
  activeFrameName,
  contrastAuditItems,
  onClose,
  onApplyColorToken,
  onApplyCanvasTheme,
  onApplyTypographyToken,
  onFixTextContrast,
  onFixAllTextContrast,
  onSelectAuditedLayer,
  onToast,
}: DesignTokensModalProps) {
  const [activeTab, setActiveTab] = useState<DesignTokensTab>('themes');
  const [tokenMode, setTokenMode] = useState<'auto' | 'light' | 'dark'>('auto');
  const [categoryFilter, setCategoryFilter] = useState<'all' | 'accent' | 'surface' | 'text' | 'semantic'>('all');
  const [remapAccents, setRemapAccents] = useState<boolean>(false);
  const [exportFormat, setExportFormat] = useState<TokenExportFormat>('css');
  const [copiedTokenId, setCopiedTokenId] = useState<string | null>(null);
  const [copiedExport, setCopiedExport] = useState<boolean>(false);

  const useDarkTokens = tokenMode === 'auto' ? isDark : tokenMode === 'dark';

  const filteredTokens = useMemo(() => {
    if (categoryFilter === 'all') return APPLE_HIG_COLOR_TOKENS;
    return APPLE_HIG_COLOR_TOKENS.filter((t) => t.category === categoryFilter);
  }, [categoryFilter]);

  const auditStats = useMemo(() => {
    const total = contrastAuditItems.length;
    const aaaCount = contrastAuditItems.filter((i) => i.level === 'AAA').length;
    const aaCount = contrastAuditItems.filter((i) => i.level === 'AA').length;
    const failCount = contrastAuditItems.filter((i) => i.level === 'FAIL').length;
    const passPercent = total > 0 ? Math.round(((aaaCount + aaCount) / total) * 100) : 100;
    return { total, aaaCount, aaCount, failCount, passPercent };
  }, [contrastAuditItems]);

  const exportedCode = useMemo(
    () => exportDesignSystemTokens(exportFormat, APPLE_HIG_COLOR_TOKENS, APPLE_HIG_TYPOGRAPHY_TOKENS),
    [exportFormat]
  );

  if (!open) return null;

  const resolveHex = (token: DesignColorToken) =>
    useDarkTokens ? token.darkHex : token.lightHex;

  const handleCopyHex = (token: DesignColorToken) => {
    const hex = resolveHex(token);
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      navigator.clipboard.writeText(hex).catch(() => {});
    }
    setCopiedTokenId(token.id);
    setTimeout(() => setCopiedTokenId(null), 1400);
    onToast(`Copied ${token.name} (${hex})`, 'info');
  };

  const handleCopyExportCode = () => {
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      navigator.clipboard.writeText(exportedCode).catch(() => {});
    }
    setCopiedExport(true);
    setTimeout(() => setCopiedExport(false), 1600);
    onToast('Design tokens copied to clipboard', 'success');
  };

  const handleDownloadExportFile = () => {
    const meta = EXPORT_FORMATS.find((f) => f.id === exportFormat) || EXPORT_FORMATS[0];
    const blob = new Blob([exportedCode], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `nexgen-hig-tokens.${meta.ext}`;
    a.click();
    URL.revokeObjectURL(url);
    onToast(`Downloaded nexgen-hig-tokens.${meta.ext}`, 'success');
  };

  return (
    <div
      data-testid="design-tokens-modal"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 backdrop-blur-md p-2 sm:p-4 select-none"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Apple HIG Design System & Tokens Studio"
        className="w-full max-w-5xl max-h-[90vh] flex flex-col rounded-2xl bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7] dark:border-[#38383A] shadow-2xl overflow-hidden text-[#1D1D1F] dark:text-white"
      >
        {/* Top Modal Header */}
        <div className="px-4 sm:px-6 py-3.5 border-b border-[#D2D2D7]/80 dark:border-[#38383A] flex flex-wrap items-center justify-between gap-3 bg-[#F5F5F7]/80 dark:bg-[#242426]/90">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] flex items-center justify-center text-white shadow-xs">
              <SunMoon className="w-5 h-5" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-[15px] font-semibold tracking-tight">
                  Design System &amp; Tokens Studio
                </h2>
                <span className="px-2 py-0.5 rounded-md text-[10px] font-semibold bg-[#007AFF]/12 text-[#007AFF] dark:bg-[#0A84FF]/20 dark:text-[#0A84FF]">
                  Apple HIG
                </span>
              </div>
              <p className="text-[11px] text-[#86868B] dark:text-[#98989D]">
                Semantic iOS/macOS tokens, 1-click artboard retheming, Dynamic Type scale &amp; live WCAG 2.1 contrast audit
              </p>
            </div>
          </div>

          {/* Navigation Segmented Pill Bar */}
          <div className="flex items-center gap-2">
            <div
              role="tablist"
              aria-label="Design System Sections"
              className="flex items-center p-1 rounded-xl bg-[#EDEDF0] dark:bg-[#2C2C2E] border border-[#D2D2D7]/60 dark:border-[#38383A]"
            >
              {(
                [
                  { id: 'themes' as const, label: 'Themes & Colors', Icon: Palette },
                  { id: 'typography' as const, label: 'Dynamic Type', Icon: Type },
                  {
                    id: 'contrast' as const,
                    label: `WCAG Audit (${auditStats.failCount > 0 ? `${auditStats.failCount} issues` : '100%'})`,
                    Icon: CheckCircle2,
                  },
                  { id: 'export' as const, label: 'Export Tokens', Icon: Code2 },
                ]
              ).map(({ id, label, Icon }) => {
                const active = activeTab === id;
                return (
                  <button
                    key={id}
                    type="button"
                    role="tab"
                    data-testid={`tokens-tab-${id}`}
                    aria-selected={active}
                    onClick={() => setActiveTab(id)}
                    className={`h-7 px-2.5 sm:px-3 rounded-lg text-[11px] font-medium flex items-center gap-1.5 transition-all ${
                      active
                        ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                        : 'text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    <Icon className="w-3.5 h-3.5" />
                    <span>{label}</span>
                  </button>
                );
              })}
            </div>

            <button
              type="button"
              onClick={onClose}
              aria-label="Close Design Tokens Studio"
              className="w-8 h-8 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Body Content */}
        <div className="flex-1 overflow-y-auto p-4 sm:p-6 space-y-6">
          {/* TAB 1: THEMES & SEMANTIC COLORS */}
          {activeTab === 'themes' && (
            <div className="space-y-6">
              {/* 1-Click Artboard Theme Remapper */}
              <section className="rounded-2xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A] p-4 space-y-3.5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h3 className="text-[13px] font-semibold flex items-center gap-1.5">
                      <Wand2 className="w-4 h-4 text-[#007AFF] dark:text-[#0A84FF]" />
                      <span>1-Click Active Artboard Theme Remapper</span>
                    </h3>
                    <p className="text-[11px] text-[#86868B] dark:text-[#98989D]">
                      Non-destructively converts surfaces, cards, borders, and typography on{' '}
                      <span className="font-medium text-[#1D1D1F] dark:text-white">
                        {activeFrameName || 'Active Screen Frame'}
                      </span>{' '}
                      between Light, Dark, OLED, and Spatial palettes.
                    </p>
                  </div>

                  <label className="flex items-center gap-2 text-[11px] font-medium text-[#6E6E73] dark:text-[#98989D] cursor-pointer">
                    <input
                      type="checkbox"
                      checked={remapAccents}
                      onChange={(e) => setRemapAccents(e.target.checked)}
                      className="rounded border-[#D2D2D7] text-[#007AFF] focus:ring-[#007AFF]"
                    />
                    <span>Also unify brand accents</span>
                  </label>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-2.5">
                  {CANVAS_THEME_PRESETS.map((theme) => (
                    <button
                      key={theme.id}
                      type="button"
                      data-testid={`apply-canvas-theme-${theme.id}`}
                      onClick={() => onApplyCanvasTheme(theme, remapAccents)}
                      className="group text-left rounded-xl p-3 bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7]/80 dark:border-[#38383A] hover:border-[#007AFF] dark:hover:border-[#0A84FF] transition-all flex flex-col justify-between gap-2.5"
                    >
                      {/* Mini Theme Preview Card */}
                      <div
                        className="w-full h-14 rounded-lg p-2 flex flex-col justify-between border"
                        style={{
                          backgroundColor: theme.artboardBg,
                          borderColor: theme.separator,
                        }}
                      >
                        <div className="flex items-center justify-between">
                          <div
                            className="w-10 h-2 rounded-sm"
                            style={{ backgroundColor: theme.primaryText }}
                          />
                          <div
                            className="w-4 h-4 rounded-md"
                            style={{ backgroundColor: theme.primaryAccent }}
                          />
                        </div>
                        <div
                          className="w-full h-5 rounded-md px-1.5 flex items-center justify-between"
                          style={{ backgroundColor: theme.cardBg }}
                        >
                          <div
                            className="w-12 h-1.5 rounded-sm"
                            style={{ backgroundColor: theme.secondaryText }}
                          />
                          <div
                            className="w-3 h-1.5 rounded-sm"
                            style={{ backgroundColor: theme.secondaryAccent }}
                          />
                        </div>
                      </div>

                      <div>
                        <div className="flex items-center justify-between">
                          <span className="text-[12px] font-semibold group-hover:text-[#007AFF] dark:group-hover:text-[#0A84FF] transition-colors">
                            {theme.name}
                          </span>
                          <span className="text-[10px] font-mono text-[#86868B]">
                            {theme.isDark ? 'Dark' : 'Light'}
                          </span>
                        </div>
                        <p className="text-[10px] text-[#86868B] dark:text-[#98989D] line-clamp-2 mt-0.5">
                          {theme.subtitle}
                        </p>
                      </div>
                    </button>
                  ))}
                </div>
              </section>

              {/* Semantic Apple HIG Color Tokens Grid */}
              <section className="space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5">
                    {(
                      [
                        { id: 'all' as const, label: 'All Tokens (12)' },
                        { id: 'accent' as const, label: 'System Accents' },
                        { id: 'semantic' as const, label: 'Semantic Status' },
                        { id: 'surface' as const, label: 'Surfaces & Borders' },
                        { id: 'text' as const, label: 'Labels & Text' },
                      ]
                    ).map((cat) => (
                      <button
                        key={cat.id}
                        type="button"
                        onClick={() => setCategoryFilter(cat.id)}
                        className={`h-7 px-2.5 rounded-lg text-[11px] font-medium transition-colors ${
                          categoryFilter === cat.id
                            ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                            : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                        }`}
                      >
                        {cat.label}
                      </button>
                    ))}
                  </div>

                  {/* Appearance Mode Selector for Swatches */}
                  <div className="flex items-center gap-1 p-0.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/60 dark:border-[#38383A]">
                    {(
                      [
                        { id: 'auto' as const, label: 'Workspace Theme' },
                        { id: 'light' as const, label: 'iOS Light' },
                        { id: 'dark' as const, label: 'iOS Dark' },
                      ]
                    ).map((m) => (
                      <button
                        key={m.id}
                        type="button"
                        onClick={() => setTokenMode(m.id)}
                        className={`h-6 px-2 rounded-md text-[10px] font-medium transition-colors ${
                          tokenMode === m.id
                            ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                            : 'text-[#86868B]'
                        }`}
                      >
                        {m.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                  {filteredTokens.map((token) => {
                    const activeHex = resolveHex(token);
                    return (
                      <div
                        key={token.id}
                        data-testid={`color-token-card-${token.id}`}
                        className="rounded-xl p-3 bg-[#F5F5F7]/70 dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A] flex flex-col justify-between gap-2.5"
                      >
                        <div className="flex items-start justify-between gap-2.5">
                          <div className="flex items-center gap-2.5 min-w-0">
                            <button
                              type="button"
                              onClick={() => handleCopyHex(token)}
                              title={`Copy ${activeHex}`}
                              className="w-9 h-9 rounded-xl border border-black/15 dark:border-white/15 shrink-0 shadow-xs transition-transform active:scale-95"
                              style={{ backgroundColor: activeHex }}
                            />
                            <div className="min-w-0">
                              <div className="text-[12px] font-semibold truncate">
                                {token.name}
                              </div>
                              <div className="text-[10px] font-mono text-[#86868B] flex items-center gap-1.5">
                                <span>{activeHex}</span>
                                <span>·</span>
                                <span className="truncate">{token.cssVar}</span>
                              </div>
                            </div>
                          </div>

                          <button
                            type="button"
                            onClick={() => handleCopyHex(token)}
                            aria-label={`Copy ${token.name} Hex`}
                            className="h-6 px-1.5 rounded-md text-[10px] font-mono bg-black/[0.05] dark:bg-white/[0.08] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white flex items-center gap-1 shrink-0"
                          >
                            {copiedTokenId === token.id ? (
                              <Check className="w-3 h-3 text-[#34C759]" />
                            ) : (
                              <Copy className="w-3 h-3" />
                            )}
                          </button>
                        </div>

                        <p className="text-[11px] text-[#6E6E73] dark:text-[#98989D] leading-snug">
                          {token.description}
                        </p>

                        <div className="grid grid-cols-3 gap-1.5 pt-1">
                          <button
                            type="button"
                            disabled={!hasSelection}
                            data-testid={`token-apply-fill-${token.id}`}
                            onClick={() => onApplyColorToken(activeHex, 'fill', token.name)}
                            className="h-7 rounded-lg text-[11px] font-medium bg-[#007AFF] dark:bg-[#0A84FF] text-white hover:opacity-95 disabled:opacity-35 disabled:pointer-events-none transition-opacity"
                          >
                            Apply Fill
                          </button>
                          <button
                            type="button"
                            disabled={!hasSelection}
                            onClick={() => onApplyColorToken(activeHex, 'stroke', token.name)}
                            className="h-7 rounded-lg text-[11px] font-medium bg-black/[0.06] dark:bg-white/[0.08] text-[#1D1D1F] dark:text-white hover:bg-black/[0.1] dark:hover:bg-white/[0.14] disabled:opacity-35 disabled:pointer-events-none transition-colors"
                          >
                            Stroke
                          </button>
                          <button
                            type="button"
                            data-testid={`token-apply-frame-${token.id}`}
                            onClick={() => onApplyColorToken(activeHex, 'artboard', token.name)}
                            className="h-7 rounded-lg text-[11px] font-medium bg-black/[0.06] dark:bg-white/[0.08] text-[#1D1D1F] dark:text-white hover:bg-black/[0.1] dark:hover:bg-white/[0.14] transition-colors"
                          >
                            Frame BG
                          </button>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>
            </div>
          )}

          {/* TAB 2: APPLE HIG DYNAMIC TYPE SCALE */}
          {activeTab === 'typography' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] p-3.5 border border-[#D2D2D7]/70 dark:border-[#38383A]">
                <div>
                  <h3 className="text-[13px] font-semibold">
                    Apple SF Pro Dynamic Type Hierarchy
                  </h3>
                  <p className="text-[11px] text-[#86868B] dark:text-[#98989D]">
                    {selectionIsText
                      ? `Selected text layer "${selectionName || 'Text'}" is ready — click "Apply to Text" on any scale step.`
                      : 'Click "Insert Specimen" on any typographic scale role to place a formatted text layer on the active artboard.'}
                  </p>
                </div>
                <span className="text-[11px] font-mono px-2.5 py-1 rounded-lg bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[#6E6E73] dark:text-[#98989D]">
                  SF Pro Display / Text · 8 Roles
                </span>
              </div>

              <div className="divide-y divide-[#D2D2D7]/70 dark:divide-[#38383A] rounded-2xl border border-[#D2D2D7]/80 dark:border-[#38383A] bg-white dark:bg-[#242426] overflow-hidden">
                {APPLE_HIG_TYPOGRAPHY_TOKENS.map((token) => (
                  <div
                    key={token.id}
                    data-testid={`type-token-row-${token.id}`}
                    className="p-3.5 sm:px-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3 hover:bg-[#F5F5F7]/60 dark:hover:bg-white/[0.03] transition-colors"
                  >
                    <div className="space-y-1 min-w-0 flex-1">
                      <div className="flex items-center gap-2">
                        <span className="text-[12px] font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                          {token.name}
                        </span>
                        <span className="text-[11px] font-mono text-[#86868B]">
                          {token.fontSize}pt · Weight {token.fontWeight} · Line {token.lineHeight}
                        </span>
                        <span className="hidden md:inline text-[11px] text-[#86868B]">
                          — {token.role}
                        </span>
                      </div>
                      <div
                        className="truncate text-[#1D1D1F] dark:text-white"
                        style={{
                          fontSize: `${Math.min(28, token.fontSize)}px`,
                          fontWeight: Number(token.fontWeight),
                          lineHeight: token.lineHeight,
                        }}
                      >
                        {token.sampleText}
                      </div>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      {selectionIsText && (
                        <button
                          type="button"
                          data-testid={`apply-type-token-${token.id}`}
                          onClick={() => onApplyTypographyToken(token, 'apply')}
                          className="h-8 px-3 rounded-lg text-[11px] font-medium bg-[#007AFF] dark:bg-[#0A84FF] text-white hover:opacity-95 transition-opacity"
                        >
                          Apply to Text
                        </button>
                      )}
                      <button
                        type="button"
                        data-testid={`insert-type-token-${token.id}`}
                        onClick={() => onApplyTypographyToken(token, 'insert')}
                        className="h-8 px-3 rounded-lg text-[11px] font-medium bg-[#F5F5F7] dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white hover:bg-[#EDEDF0] dark:hover:bg-[#48484A] transition-colors"
                      >
                        Insert Specimen
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* TAB 3: WCAG 2.1 LIVE CANVAS CONTRAST AUDITOR */}
          {activeTab === 'contrast' && (
            <div className="space-y-4">
              {/* Summary Banner */}
              <div className="rounded-2xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/80 dark:border-[#38383A] p-4 flex flex-wrap items-center justify-between gap-4">
                <div className="flex items-center gap-3.5">
                  <div
                    className={`w-12 h-12 rounded-2xl flex items-center justify-center font-mono text-[15px] font-bold ${
                      auditStats.failCount === 0
                        ? 'bg-[#34C759]/15 text-[#34C759]'
                        : 'bg-[#FF9500]/15 text-[#FF9500]'
                    }`}
                  >
                    {auditStats.passPercent}%
                  </div>
                  <div>
                    <h3 className="text-[14px] font-semibold">
                      WCAG 2.1 Accessibility Contrast Report
                    </h3>
                    <p className="text-[11px] text-[#86868B] dark:text-[#98989D]">
                      Scanned {auditStats.total} text {auditStats.total === 1 ? 'layer' : 'layers'} on{' '}
                      <span className="font-medium text-[#1D1D1F] dark:text-white">
                        {activeFrameName || 'Canvas'}
                      </span>{' '}
                      · {auditStats.aaaCount} AAA · {auditStats.aaCount} AA · {auditStats.failCount} Failing
                    </p>
                  </div>
                </div>

                {auditStats.failCount > 0 && (
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      data-testid="wcag-autofix-all-aa"
                      onClick={() => onFixAllTextContrast('AA')}
                      className="h-8 px-3.5 rounded-xl text-[12px] font-semibold bg-[#007AFF] dark:bg-[#0A84FF] text-white hover:opacity-95 flex items-center gap-1.5 transition-opacity"
                    >
                      <Sparkles className="w-3.5 h-3.5" />
                      <span>Auto-Fix All to AA ({auditStats.failCount})</span>
                    </button>
                    <button
                      type="button"
                      data-testid="wcag-autofix-all-aaa"
                      onClick={() => onFixAllTextContrast('AAA')}
                      className="h-8 px-3 rounded-xl text-[12px] font-medium bg-black/[0.06] dark:bg-white/[0.08] text-[#1D1D1F] dark:text-white hover:bg-black/[0.1] dark:hover:bg-white/[0.14] transition-colors"
                    >
                      Fix All to AAA
                    </button>
                  </div>
                )}
              </div>

              {contrastAuditItems.length === 0 ? (
                <div className="rounded-2xl border border-dashed border-[#D2D2D7] dark:border-[#38383A] p-8 text-center space-y-2">
                  <Type className="w-7 h-7 mx-auto text-[#86868B]" />
                  <div className="text-[13px] font-semibold">
                    No Text Layers Found on Active Canvas
                  </div>
                  <p className="text-[11px] text-[#86868B] max-w-md mx-auto">
                    Add a text layer or insert a Dynamic Type specimen to inspect live foreground-to-background WCAG 2.1 contrast ratios.
                  </p>
                </div>
              ) : (
                <div className="divide-y divide-[#D2D2D7]/70 dark:divide-[#38383A] rounded-2xl border border-[#D2D2D7]/80 dark:border-[#38383A] bg-white dark:bg-[#242426] overflow-hidden">
                  {contrastAuditItems.map((item) => (
                    <div
                      key={item.id}
                      data-testid={`contrast-audit-row-${item.id}`}
                      className="p-3.5 sm:px-5 flex flex-wrap items-center justify-between gap-3 hover:bg-[#F5F5F7]/60 dark:hover:bg-white/[0.03] transition-colors"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        {/* Live Fore/Back Preview Chip */}
                        <div
                          className="w-10 h-10 rounded-xl border border-black/15 dark:border-white/15 flex items-center justify-center font-semibold text-[13px] shrink-0 shadow-xs"
                          style={{
                            backgroundColor: item.backgroundColor,
                            color: item.textColor,
                          }}
                          title={`Text ${item.textColor} on ${item.backgroundColor}`}
                        >
                          Aa
                        </div>

                        <div className="min-w-0">
                          <div className="flex items-center gap-2">
                            <span className="text-[12px] font-semibold truncate">
                              {item.textPreview}
                            </span>
                            <span
                              className={`px-2 py-0.5 rounded-md text-[10px] font-mono font-semibold ${
                                item.level === 'AAA'
                                  ? 'bg-[#34C759]/15 text-[#34C759]'
                                  : item.level === 'AA'
                                  ? 'bg-[#007AFF]/15 text-[#007AFF] dark:text-[#0A84FF]'
                                  : 'bg-[#FF3B30]/15 text-[#FF3B30]'
                              }`}
                            >
                              {item.contrastRatio}:1 · {item.level}
                            </span>
                          </div>
                          <div className="text-[11px] font-mono text-[#86868B] flex items-center gap-2 mt-0.5">
                            <span>FG {item.textColor}</span>
                            <span>on BG {item.backgroundColor}</span>
                            <span>·</span>
                            <span>{item.fontSize}px</span>
                          </div>
                        </div>
                      </div>

                      <div className="flex items-center gap-2 shrink-0">
                        <button
                          type="button"
                          onClick={() => onSelectAuditedLayer(item.groupId || item.id)}
                          className="h-7 px-2.5 rounded-lg text-[11px] font-medium bg-[#F5F5F7] dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white hover:bg-[#EDEDF0] flex items-center gap-1 transition-colors"
                        >
                          <Eye className="w-3 h-3" />
                          <span>Locate</span>
                        </button>

                        {item.level === 'FAIL' ? (
                          <button
                            type="button"
                            data-testid={`fix-contrast-btn-${item.id}`}
                            onClick={() => onFixTextContrast(item, 'AA')}
                            className="h-7 px-3 rounded-lg text-[11px] font-medium bg-[#007AFF] dark:bg-[#0A84FF] text-white hover:opacity-95 flex items-center gap-1.5 transition-opacity"
                          >
                            <AlertTriangle className="w-3 h-3" />
                            <span>Fix to {item.suggestedAaHex}</span>
                          </button>
                        ) : (
                          item.level === 'AA' && (
                            <button
                              type="button"
                              onClick={() => onFixTextContrast(item, 'AAA')}
                              className="h-7 px-2.5 rounded-lg text-[11px] font-medium bg-black/[0.05] dark:bg-white/[0.08] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white transition-colors"
                            >
                              Boost to AAA
                            </button>
                          )
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* TAB 4: MULTI-FORMAT DESIGN TOKENS EXPORT */}
          {activeTab === 'export' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-1.5">
                  {EXPORT_FORMATS.map((fmt) => (
                    <button
                      key={fmt.id}
                      type="button"
                      data-testid={`tokens-export-format-${fmt.id}`}
                      onClick={() => setExportFormat(fmt.id)}
                      className={`h-8 px-3 rounded-xl text-[11px] font-medium transition-colors ${
                        exportFormat === fmt.id
                          ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                          : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                      }`}
                    >
                      {fmt.label}
                    </button>
                  ))}
                </div>

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    data-testid="copy-design-tokens-btn"
                    onClick={handleCopyExportCode}
                    className="h-8 px-3.5 rounded-xl text-[12px] font-medium bg-[#007AFF] dark:bg-[#0A84FF] text-white hover:opacity-95 flex items-center gap-1.5 transition-opacity"
                  >
                    {copiedExport ? (
                      <>
                        <Check className="w-3.5 h-3.5" />
                        <span>Copied</span>
                      </>
                    ) : (
                      <>
                        <Copy className="w-3.5 h-3.5" />
                        <span>Copy Tokens</span>
                      </>
                    )}
                  </button>

                  <button
                    type="button"
                    data-testid="download-design-tokens-btn"
                    onClick={handleDownloadExportFile}
                    className="h-8 px-3 rounded-xl text-[12px] font-medium bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#1D1D1F] dark:text-white hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] flex items-center gap-1.5 transition-colors"
                  >
                    <Download className="w-3.5 h-3.5" />
                    <span>Download File</span>
                  </button>
                </div>
              </div>

              <pre
                data-testid="design-tokens-code-preview"
                className="w-full max-h-[420px] overflow-auto rounded-2xl p-4 bg-[#141416] text-[#F5F5F7] font-mono text-[12px] leading-relaxed border border-[#38383A]"
              >
                <code>{exportedCode}</code>
              </pre>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
