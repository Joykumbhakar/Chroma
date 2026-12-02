'use client';

import React, { useEffect, useMemo, useState } from 'react';
import {
  Check,
  Code2,
  Copy,
  Download,
  FileCode2,
  FileJson,
  Image as ImageIcon,
  Layers,
  Package,
  X,
} from 'lucide-react';
import type {
  ExportAssetOptions,
  ExportFormat,
  ExportPreviewInfo,
  ExportScale,
  ExportScope,
} from '@/lib/studio/types';
import { getExportExtension, sanitizeExportFilename } from '@/lib/studio/assetExport';

interface ExportAssetModalProps {
  open: boolean;
  onClose: () => void;
  hasSelection: boolean;
  selectionName: string;
  hasActiveFrame: boolean;
  activeFrameName: string;
  projectTitle: string;
  frameCount: number;
  initialScope?: ExportScope;
  initialFormat?: ExportFormat;
  getPreview: (scope: ExportScope, transparentBg: boolean, format: ExportFormat) => ExportPreviewInfo;
  onDownload: (options: ExportAssetOptions) => void;
  onCopyCode: (options: ExportAssetOptions) => Promise<void>;
}

const FORMAT_OPTIONS: Array<{
  id: ExportFormat;
  label: string;
  ext: string;
  hint: string;
  Icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'png', label: 'PNG', ext: '.png', hint: 'Raster image', Icon: ImageIcon },
  { id: 'svg', label: 'SVG', ext: '.svg', hint: 'Vector graphic', Icon: FileCode2 },
  { id: 'json', label: 'JSON', ext: '.json', hint: 'Asset data', Icon: FileJson },
  { id: 'oscellion', label: 'Oscellion', ext: '.oscln', hint: 'Native studio', Icon: Package },
];

export default function ExportAssetModal(props: ExportAssetModalProps) {
  if (!props.open) return null;
  const resolvedScope: ExportScope =
    props.initialScope === 'selection' && props.hasSelection
      ? 'selection'
      : props.initialScope === 'frame' && props.hasActiveFrame
      ? 'frame'
      : props.initialScope === 'project'
      ? 'project'
      : props.hasSelection
      ? 'selection'
      : props.hasActiveFrame
      ? 'frame'
      : 'project';

  return (
    <ExportAssetModalInner
      key={`${resolvedScope}-${props.initialFormat || 'png'}-${props.selectionName}-${props.activeFrameName}`}
      {...props}
      resolvedScope={resolvedScope}
    />
  );
}

function ExportAssetModalInner({
  onClose,
  hasSelection,
  selectionName,
  hasActiveFrame,
  activeFrameName,
  projectTitle,
  frameCount,
  initialFormat = 'png',
  resolvedScope,
  getPreview,
  onDownload,
  onCopyCode,
}: ExportAssetModalProps & { resolvedScope: ExportScope }) {
  const [scope, setScope] = useState<ExportScope>(resolvedScope);
  const [format, setFormat] = useState<ExportFormat>(initialFormat);
  const [scale, setScale] = useState<ExportScale>(2);
  const [transparentBg, setTransparentBg] = useState(true);
  const [includeCss, setIncludeCss] = useState(true);
  const [showCodePreview, setShowCodePreview] = useState(false);
  const [copied, setCopied] = useState(false);

  const defaultNameForScope = (targetScope: ExportScope) => {
    if (targetScope === 'selection' && selectionName) {
      return sanitizeExportFilename(selectionName, 'selected_layer');
    }
    if (targetScope === 'frame' && activeFrameName) {
      return sanitizeExportFilename(activeFrameName, 'screen_frame');
    }
    return sanitizeExportFilename(projectTitle, 'nexgen_project');
  };

  const [filename, setFilename] = useState<string>(() => defaultNameForScope(resolvedScope));

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown, true);
    return () => window.removeEventListener('keydown', onKeyDown, true);
  }, [onClose]);

  const effectiveFormat: ExportFormat =
    scope === 'project' && (format === 'png' || format === 'svg') ? 'oscellion' : format;

  const preview = useMemo(
    () => getPreview(scope, transparentBg, effectiveFormat),
    [getPreview, scope, transparentBg, effectiveFormat]
  );

  const handleScopeChange = (nextScope: ExportScope) => {
    setScope(nextScope);
    setFilename(defaultNameForScope(nextScope));
    if (nextScope === 'project' && (format === 'png' || format === 'svg')) {
      setFormat('oscellion');
    }
  };

  const currentOptions: ExportAssetOptions = {
    format: effectiveFormat,
    scope,
    scale,
    transparentBg,
    includeCss,
    filename: sanitizeExportFilename(filename, defaultNameForScope(scope)),
  };

  const ext = getExportExtension(effectiveFormat);
  const outputWidth = effectiveFormat === 'png' ? Math.round(preview.width * scale) : preview.width;
  const outputHeight = effectiveFormat === 'png' ? Math.round(preview.height * scale) : preview.height;
  const canCopyText =
    effectiveFormat === 'svg' || effectiveFormat === 'json' || effectiveFormat === 'oscellion';

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center sm:p-4 bg-black/45 backdrop-blur-[3px]"
      onMouseDown={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Export Asset or Frame"
        onMouseDown={(e) => e.stopPropagation()}
        className="w-full sm:max-w-[460px] max-h-[90dvh] flex flex-col mac-glass-window rounded-t-2xl sm:rounded-2xl overflow-hidden"
      >
        {/* Header */}
        <div className="px-4 py-3 mac-glass-toolbar flex items-center justify-between shrink-0">
          <div className="flex items-center gap-2 min-w-0">
            <span className="w-7 h-7 rounded-lg bg-[#007AFF]/12 dark:bg-[#0A84FF]/18 text-[#007AFF] dark:text-[#0A84FF] flex items-center justify-center shrink-0">
              <Download className="w-4 h-4" />
            </span>
            <div className="min-w-0">
              <h2 className="text-[14px] font-semibold text-[#1D1D1F] dark:text-white leading-tight truncate">
                Export Assets &amp; Frames
              </h2>
              <p className="text-[11px] text-[#86868B] truncate">
                PNG, SVG, JSON, or native .oscln bundle
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close Export Dialog"
            className="h-8 w-8 rounded-lg flex items-center justify-center text-[#86868B] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Scrollable Content */}
        <div className="flex-1 studio-scroll p-4 space-y-4">
          {/* Scope Segmented Control */}
          <div className="space-y-1.5">
            <div className="text-[11px] font-semibold text-[#6E6E73] dark:text-[#98989D]">
              Export Scope
            </div>
            <div
              role="radiogroup"
              aria-label="Export scope"
              className="grid grid-cols-3 p-0.5 rounded-xl bg-[#EDEDF0] dark:bg-[#2C2C2E]"
            >
              {(
                [
                  {
                    id: 'selection' as const,
                    label: 'Selected Layer',
                    disabled: !hasSelection,
                  },
                  {
                    id: 'frame' as const,
                    label: 'Active Frame',
                    disabled: !hasActiveFrame,
                  },
                  {
                    id: 'project' as const,
                    label: `All (${frameCount})`,
                    disabled: false,
                  },
                ]
              ).map((item) => {
                const active = scope === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    role="radio"
                    aria-checked={active}
                    disabled={item.disabled}
                    onClick={() => handleScopeChange(item.id)}
                    className={`py-1.5 px-2 rounded-lg text-[11px] font-medium transition-colors truncate disabled:opacity-40 disabled:pointer-events-none ${
                      active
                        ? 'bg-white dark:bg-[#48484A] text-[#1D1D1F] dark:text-white shadow-xs'
                        : 'text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Live Preview Surface */}
          <div className="rounded-xl border border-[#D2D2D7]/80 dark:border-[#38383A] bg-[#F5F5F7] dark:bg-[#141416] p-3 flex items-center gap-3">
            <div
              className="w-20 h-20 rounded-lg border border-[#D2D2D7]/70 dark:border-[#38383A] flex items-center justify-center overflow-hidden shrink-0"
              style={{
                backgroundImage:
                  'linear-gradient(45deg, rgba(134,134,139,0.14) 25%, transparent 25%), linear-gradient(-45deg, rgba(134,134,139,0.14) 25%, transparent 25%), linear-gradient(45deg, transparent 75%, rgba(134,134,139,0.14) 75%), linear-gradient(-45deg, transparent 75%, rgba(134,134,139,0.14) 75%)',
                backgroundSize: '12px 12px',
                backgroundPosition: '0 0, 0 6px, 6px -6px, -6px 0px',
              }}
            >
              {preview.dataUrl ? (
                // eslint-disable-next-line @next/next/no-img-element
                <img
                  src={preview.dataUrl}
                  alt={preview.label}
                  className="max-w-full max-h-full object-contain"
                />
              ) : (
                <Layers className="w-6 h-6 text-[#86868B]" />
              )}
            </div>

            <div className="min-w-0 flex-1 space-y-1">
              <div className="text-[13px] font-semibold text-[#1D1D1F] dark:text-white truncate">
                {preview.label}
              </div>
              <div className="text-[11px] font-mono tabular-nums text-[#6E6E73] dark:text-[#98989D]">
                {outputWidth} × {outputHeight} px
                {effectiveFormat === 'png' ? ` (${scale}×)` : ''}
              </div>
              <div className="text-[11px] text-[#86868B]">
                {preview.objectCount} {preview.objectCount === 1 ? 'object' : 'objects'} included
              </div>
            </div>
          </div>

          {/* Format Grid */}
          <div className="space-y-1.5">
            <div className="text-[11px] font-semibold text-[#6E6E73] dark:text-[#98989D]">
              File Format
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
              {FORMAT_OPTIONS.map(({ id, label, ext: badgeExt, hint, Icon }) => {
                const disabled = scope === 'project' && (id === 'png' || id === 'svg');
                const active = effectiveFormat === id;
                return (
                  <button
                    key={id}
                    type="button"
                    disabled={disabled}
                    onClick={() => setFormat(id)}
                    aria-pressed={active}
                    className={`p-2.5 rounded-xl border text-left transition-colors disabled:opacity-35 disabled:pointer-events-none ${
                      active
                        ? 'bg-[#007AFF]/10 dark:bg-[#0A84FF]/16 border-[#007AFF] dark:border-[#0A84FF] text-[#007AFF] dark:text-[#0A84FF]'
                        : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-transparent hover:border-[#D2D2D7] dark:hover:border-[#48484A] text-[#1D1D1F] dark:text-white'
                    }`}
                  >
                    <div className="flex items-center justify-between mb-1">
                      <Icon className="w-4 h-4" />
                      <span className="text-[10px] font-mono opacity-75">{badgeExt}</span>
                    </div>
                    <div className="text-[12px] font-semibold leading-tight">{label}</div>
                    <div className="text-[10px] text-[#86868B] mt-0.5 truncate">{hint}</div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Format-Specific Controls */}
          {effectiveFormat === 'png' && (
            <div className="space-y-2.5 p-3 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E]/75 border border-[#D2D2D7]/60 dark:border-[#38383A]">
              <div className="flex items-center justify-between gap-3">
                <span className="text-[12px] font-medium text-[#1D1D1F] dark:text-white">
                  Resolution Scale
                </span>
                <div className="inline-flex p-0.5 rounded-lg bg-[#EDEDF0] dark:bg-[#1C1C1E]">
                  {([1, 2, 3] as const).map((s) => (
                    <button
                      key={s}
                      type="button"
                      onClick={() => setScale(s)}
                      className={`px-2.5 py-1 rounded-md text-[11px] font-mono font-medium transition-colors ${
                        scale === s
                          ? 'bg-white dark:bg-[#48484A] text-[#1D1D1F] dark:text-white shadow-xs'
                          : 'text-[#6E6E73] dark:text-[#98989D]'
                      }`}
                    >
                      {s}×
                    </button>
                  ))}
                </div>
              </div>

              {scope === 'selection' && (
                <div className="flex items-center justify-between gap-3 pt-1 border-t border-[#D2D2D7]/60 dark:border-[#38383A]">
                  <span className="text-[12px] font-medium text-[#1D1D1F] dark:text-white">
                    Transparent Background
                  </span>
                  <button
                    type="button"
                    role="switch"
                    aria-checked={transparentBg}
                    aria-label="Toggle Transparent Background"
                    onClick={() => setTransparentBg((v) => !v)}
                    className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition-colors ${
                      transparentBg ? 'bg-[#34C759]' : 'bg-[#D2D2D7] dark:bg-[#3A3A3C]'
                    }`}
                  >
                    <span
                      className={`inline-block h-4 w-4 rounded-full bg-white shadow-xs transition-transform ${
                        transparentBg ? 'translate-x-4.5' : 'translate-x-0.5'
                      }`}
                    />
                  </button>
                </div>
              )}
            </div>
          )}

          {effectiveFormat === 'json' && (
            <div className="p-3 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E]/75 border border-[#D2D2D7]/60 dark:border-[#38383A] flex items-center justify-between gap-3">
              <div>
                <div className="text-[12px] font-medium text-[#1D1D1F] dark:text-white">
                  Include Generated CSS
                </div>
                <div className="text-[11px] text-[#86868B]">
                  Attach style tokens &amp; CSS rules inside the JSON asset
                </div>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={includeCss}
                aria-label="Include Generated CSS in JSON"
                onClick={() => setIncludeCss((v) => !v)}
                className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition-colors ${
                  includeCss ? 'bg-[#34C759]' : 'bg-[#D2D2D7] dark:bg-[#3A3A3C]'
                }`}
              >
                <span
                  className={`inline-block h-4 w-4 rounded-full bg-white shadow-xs transition-transform ${
                    includeCss ? 'translate-x-4.5' : 'translate-x-0.5'
                  }`}
                />
              </button>
            </div>
          )}

          {effectiveFormat === 'oscellion' && (
            <div className="p-3 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E]/75 border border-[#D2D2D7]/60 dark:border-[#38383A] text-[11px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
              Exports a portable <span className="font-mono text-[#1D1D1F] dark:text-white">.oscln</span> studio package preserving layers, groups, bevels, inset shadows, corner radii, and prototype links. Re-open anytime via <span className="font-medium text-[#1D1D1F] dark:text-white">Project Menu → Open</span>.
            </div>
          )}

          {/* Optional Text / Code Preview */}
          {canCopyText && preview.codeSnippet && (
            <div className="space-y-1.5">
              <button
                type="button"
                onClick={() => setShowCodePreview((v) => !v)}
                className="text-[11px] font-medium text-[#007AFF] dark:text-[#0A84FF] flex items-center gap-1 hover:underline"
              >
                <Code2 className="w-3.5 h-3.5" />
                <span>{showCodePreview ? 'Hide Output Preview' : 'Preview Output Payload'}</span>
              </button>
              {showCodePreview && (
                <pre className="p-2.5 rounded-xl bg-[#141416] text-[#E5E5EA] text-[10px] font-mono max-h-36 overflow-auto leading-relaxed">
                  {preview.codeSnippet}
                </pre>
              )}
            </div>
          )}

          {/* Filename Input */}
          <div className="space-y-1.5">
            <label
              htmlFor="export-filename-input"
              className="text-[11px] font-semibold text-[#6E6E73] dark:text-[#98989D] block"
            >
              File Name
            </label>
            <div className="flex items-center rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] focus-within:border-[#007AFF] overflow-hidden">
              <input
                id="export-filename-input"
                type="text"
                value={filename}
                onChange={(e) => setFilename(e.target.value)}
                placeholder="design_asset"
                className="flex-1 min-w-0 h-9 px-3 bg-transparent text-[13px] font-medium text-[#1D1D1F] dark:text-white focus:outline-none"
              />
              <span className="px-3 h-9 flex items-center bg-[#EDEDF0] dark:bg-[#3A3A3C] text-[12px] font-mono text-[#6E6E73] dark:text-[#E5E5EA] shrink-0">
                .{ext}
              </span>
            </div>
          </div>
        </div>

        {/* Footer Actions */}
        <div className="px-4 py-3 border-t border-[#D2D2D7] dark:border-[#38383A] bg-[#F5F5F7]/70 dark:bg-[#242426]/80 flex items-center justify-between gap-2 shrink-0">
          {canCopyText ? (
            <button
              type="button"
              onClick={async () => {
                await onCopyCode(currentOptions);
                setCopied(true);
                window.setTimeout(() => setCopied(false), 1800);
              }}
              className="h-9 px-3 rounded-xl bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[12px] font-medium text-[#1D1D1F] dark:text-white flex items-center gap-1.5 transition-colors shrink-0"
            >
              {copied ? <Check className="w-3.5 h-3.5 text-[#34C759]" /> : <Copy className="w-3.5 h-3.5" />}
              <span>{copied ? 'Copied' : `Copy ${effectiveFormat.toUpperCase()}`}</span>
            </button>
          ) : (
            <span className="text-[11px] text-[#86868B] hidden sm:inline">
              High-DPI raster export
            </span>
          )}

          <button
            type="button"
            onClick={() => {
              onDownload(currentOptions);
              onClose();
            }}
            className="flex-1 sm:flex-none h-9 px-4 rounded-xl bg-[#007AFF] hover:bg-[#0066D6] dark:bg-[#0A84FF] dark:hover:bg-[#0071E3] text-white text-[13px] font-semibold flex items-center justify-center gap-1.5 transition-colors truncate"
          >
            <Download className="w-3.5 h-3.5 shrink-0" />
            <span className="truncate">
              Download .{ext}
            </span>
          </button>
        </div>
      </div>
    </div>
  );
}
