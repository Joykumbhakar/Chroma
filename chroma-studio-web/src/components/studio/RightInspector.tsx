'use client';

import React, { useMemo, useState } from 'react';
import {
  AlignCenter,
  AlignCenterHorizontal,
  AlignCenterVertical,
  AlignEndHorizontal,
  AlignEndVertical,
  AlignHorizontalSpaceAround,
  AlignLeft,
  AlignRight,
  AlignStartHorizontal,
  AlignStartVertical,
  AlignVerticalSpaceAround,
  Ban,
  ClipboardPaste,
  Code2,
  Columns3,
  Combine,
  Copy,
  Crop,
  Download,
  FileCode2,
  FileJson,
  FlipHorizontal2,
  FlipVertical2,
  GitCommitHorizontal,
  Image as ImageIcon,
  Layers,
  Link2,
  Maximize2,
  Minimize2,
  Minus,
  Package,
  Paintbrush,
  Palette,
  PenTool,
  Pipette,
  Plus,
  RotateCw,
  SlidersHorizontal,
  Sparkles,
  Spline,
  Strikethrough,
  Trash2,
  Underline,
  Upload,
  X,
} from 'lucide-react';
import type {
  AlignDirection,
  ArtboardSummary,
  BorderSides,
  CornerRadii,
  CustomFontEntry,
  DistributeAxis,
  ExportFormat,
  ExportScope,
  InspectorTab,
  ProtoTransition,
  SelectedObjectState,
  StrokeDashStyle,
  StudioTool,
} from '@/lib/studio/types';
import { computePolygonSegments, isValidHexColor, normalizeHex } from '@/lib/studio/math';
import {
  applyLayoutGridPreset,
  LAYOUT_GRID_PRESETS,
  type LayoutGridConfig,
} from '@/lib/studio/layoutGrid';
import NumericOpacitySlider from './NumericOpacitySlider';
import StudioSlider from './StudioSlider';

const APPLE_SWATCHES = [
  '#007AFF',
  '#5856D6',
  '#34C759',
  '#FF9500',
  '#FF3B30',
  '#1C1C1E',
  '#8E8E93',
  '#FFFFFF',
];

const DEVICE_PRESETS = [
  { label: 'Device Presets...', value: 'custom' },
  { label: 'iPhone 16 Pro (393 × 852)', value: '393x852' },
  { label: 'Android Pixel (412 × 915)', value: '412x915' },
  { label: 'Square Post (1080 × 1080)', value: '1080x1080' },
  { label: 'iPad Portrait (768 × 1024)', value: '768x1024' },
  { label: 'Desktop Web (1440 × 900)', value: '1440x900' },
];

interface RightInspectorProps {
  mobileOpen: boolean;
  onCloseMobile: () => void;
  currentTool: StudioTool;
  onSelectTool: (tool: StudioTool) => void;
  brushColor: string;
  brushWidth: number;
  onChangeBrushColor: (color: string) => void;
  onChangeBrushWidth: (width: number) => void;
  selected: SelectedObjectState | null;
  activeArtboard: ArtboardSummary | null;
  artboards: ArtboardSummary[];
  lockRatio: boolean;
  onToggleLockRatio: () => void;
  onOpenStylesWindow: () => void;
  onOpenChromaStudio?: () => void;
  onOpenDesignTokens?: () => void;
  layoutGridConfig?: LayoutGridConfig;
  onChangeLayoutGrid?: (next: LayoutGridConfig) => void;
  hasCopiedStyle?: boolean;
  copiedStyleSourceName?: string;
  onCopyStyle?: () => void;
  onPasteStyle?: () => void;
  onSelectSameFill?: () => void;
  onAutoLayout?: (mode: 'row' | 'column' | 'grid-2' | 'grid-3', gapPx: number) => void;
  onEqualizeDimensions?: (mode: 'width' | 'height' | 'both') => void;
  onRepeatGrid?: (preset: '2x1' | '1x3' | '2x2' | '3x2', gapPx: number) => void;
  onAlign: (dir: AlignDirection) => void;
  onDistribute: (axis: DistributeAxis) => void;
  onUpdateArtboard: (
    patch: Partial<Pick<ArtboardSummary, 'name' | 'width' | 'height' | 'fill' | 'rx'>>
  ) => void;
  onApplyDevicePreset: (preset: string) => void;
  onDuplicateArtboard: () => void;
  onDeleteArtboard: () => void;
  onUpdatePosition: (axis: 'left' | 'top', value: number) => void;
  onUpdateDimension: (axis: 'width' | 'height', value: number) => void;
  onUpdateAngle: (angle: number) => void;
  onFlipObject: (axis: 'x' | 'y') => void;
  onUpdateUniformRadius: (radius: number) => void;
  onToggleSplitRadius: (split: boolean) => void;
  onUpdateSplitRadii: (radii: CornerRadii) => void;
  onUpdatePolygonPoints: (points: number) => void;
  onConvertToEditablePoints: () => void;
  onUpdateVertexPoint: (index: number, x: number, y: number) => void;
  onUpdateSegmentLength: (segmentIndex: number, lengthPx: number) => void;
  onInsertMidpointVertex: (segmentIndex: number) => void;
  onDeleteVertexPoint: (index: number) => void;
  onUpdateTextProp: (prop: string, value: string | number | boolean) => void;
  customFonts: CustomFontEntry[];
  onTriggerFontUpload: () => void;
  onRemoveCustomFont: (fontId: string) => void;
  onUpdateOpacity: (percent: number) => void;
  onUpdateBlendMode: (mode: string) => void;
  onUpdateBackdropBlur: (blur: number) => void;
  onUpdateLayerBlur: (blur: number) => void;
  onUpdateSolidFill: (color: string) => void;
  onUpdateGradientFill: (enabled: boolean, start: string, end: string, angle: number) => void;
  onUpdateStroke: (color: string, width: number, style: StrokeDashStyle) => void;
  onToggleIndependentBorders: (enabled: boolean) => void;
  onUpdateBorderSides: (sides: BorderSides) => void;
  onUpdateShadow: (
    enabled: boolean,
    x: number,
    y: number,
    blur: number,
    color: string,
    opacity: number
  ) => void;
  onUpdateInsetShadow: (
    enabled: boolean,
    x: number,
    y: number,
    blur: number,
    color: string,
    opacity: number
  ) => void;
  onUpdateBevel: (
    enabled: boolean,
    size: number,
    angle: number,
    strength: number,
    highlightColor: string,
    shadowColor: string
  ) => void;
  onUpdateGroupChildColor: (childIndex: number, prop: 'fill' | 'stroke', color: string) => void;
  onAssignProto: (targetId: string, transition: ProtoTransition) => void;
  onStartPickProtoTarget: () => void;
  onGroup: () => void;
  onUngroup: () => void;
  onMask: (source?: 'bottom' | 'top') => void;
  onShapeMask: (shape: import('@/lib/studio/types').MaskShapeType) => void;
  onReleaseMask: () => void;
  onToggleInvertMask: () => void;
  onEnterCrop: () => void;
  onExportAsset: (format: ExportFormat, scope?: ExportScope) => void;
  onOpenExportModal: (scope?: ExportScope, format?: ExportFormat) => void;
  onCopyCss: () => void;
  cssPreview: string;
  onExportHtml: () => void;
}

export default function RightInspector({
  mobileOpen,
  onCloseMobile,
  currentTool,
  onSelectTool,
  brushColor,
  brushWidth,
  onChangeBrushColor,
  onChangeBrushWidth,
  selected,
  activeArtboard,
  artboards,
  lockRatio,
  onToggleLockRatio,
  onOpenStylesWindow,
  onOpenChromaStudio,
  onOpenDesignTokens,
  layoutGridConfig,
  onChangeLayoutGrid,
  hasCopiedStyle = false,
  copiedStyleSourceName,
  onCopyStyle,
  onPasteStyle,
  onSelectSameFill,
  onAutoLayout,
  onEqualizeDimensions,
  onRepeatGrid,
  onAlign,
  onDistribute,
  onUpdateArtboard,
  onApplyDevicePreset,
  onDuplicateArtboard,
  onDeleteArtboard,
  onUpdatePosition,
  onUpdateDimension,
  onUpdateAngle,
  onFlipObject,
  onUpdateUniformRadius,
  onToggleSplitRadius,
  onUpdateSplitRadii,
  onUpdatePolygonPoints,
  onConvertToEditablePoints,
  onUpdateVertexPoint,
  onUpdateSegmentLength,
  onInsertMidpointVertex,
  onDeleteVertexPoint,
  onUpdateTextProp,
  customFonts,
  onTriggerFontUpload,
  onRemoveCustomFont,
  onUpdateOpacity,
  onUpdateBlendMode,
  onUpdateBackdropBlur,
  onUpdateLayerBlur,
  onUpdateSolidFill,
  onUpdateGradientFill,
  onUpdateStroke,
  onToggleIndependentBorders,
  onUpdateBorderSides,
  onUpdateShadow,
  onUpdateInsetShadow,
  onUpdateBevel,
  onUpdateGroupChildColor,
  onAssignProto,
  onStartPickProtoTarget,
  onGroup,
  onUngroup,
  onMask,
  onShapeMask,
  onReleaseMask,
  onToggleInvertMask,
  onEnterCrop,
  onExportAsset,
  onOpenExportModal,
  onCopyCss,
  cssPreview,
  onExportHtml,
}: RightInspectorProps) {
  const [inspectorTab, setInspectorTab] = useState<InspectorTab>('style');
  const [showCssCode, setShowCssCode] = useState(false);
  const [layoutGap, setLayoutGap] = useState<number>(16);

  const segments = useMemo(() => {
    if (!selected || selected.points.length < 2) return [];
    return computePolygonSegments(selected.points, !selected.isLine);
  }, [selected]);

  const inputBase =
    'w-full h-7 px-1.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF] transition-colors';

  const sectionHeading =
    'text-[11px] font-semibold text-[#6E6E73] dark:text-[#98989D] flex items-center justify-between pt-3 mt-3 border-t border-[#D2D2D7]/70 dark:border-[#38383A]';

  const iconBtn =
    'h-7 w-7 rounded-md flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white disabled:opacity-30 transition-colors';

  const showFillAndStroke =
    selected &&
    (!selected.isGroup || selected.customType === 'icon') &&
    !selected.isMultiSelection;

  const renderNudgeField = (
    label: string,
    value: number,
    onChange: (next: number) => void,
    min?: number
  ) => (
    <div className="flex items-center bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg h-8 px-1.5 gap-1">
      <span className="text-[10px] font-semibold text-[#86868B] w-3 shrink-0">{label}</span>
      <input
        type="number"
        aria-label={`Field ${label}`}
        value={Math.round(value)}
        onChange={(e) => {
          const val = Number(e.target.value) || 0;
          onChange(min !== undefined ? Math.max(min, val) : val);
        }}
        className="w-full min-w-0 bg-transparent text-[12px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
      />
      <div className="flex items-center shrink-0">
        <button
          type="button"
          onClick={() => onChange(min !== undefined ? Math.max(min, Math.round(value) - 1) : Math.round(value) - 1)}
          aria-label={`Decrease ${label} by 1px`}
          className="w-4 h-5 rounded flex items-center justify-center text-[#86868B] hover:bg-black/10 dark:hover:bg-white/10"
        >
          <Minus className="w-2.5 h-2.5" />
        </button>
        <button
          type="button"
          onClick={() => onChange(Math.round(value) + 1)}
          aria-label={`Increase ${label} by 1px`}
          className="w-4 h-5 rounded flex items-center justify-center text-[#86868B] hover:bg-black/10 dark:hover:bg-white/10"
        >
          <Plus className="w-2.5 h-2.5" />
        </button>
      </div>
    </div>
  );

  return (
    <aside
      aria-label="Design Inspector"
      className={`fixed lg:relative inset-x-0 sm:inset-x-auto sm:right-0 lg:right-auto bottom-14 sm:top-12 lg:top-auto lg:bottom-auto z-30 w-full sm:w-[328px] lg:w-[276px] xl:w-[304px] h-[70dvh] sm:h-auto lg:h-full bg-white dark:bg-[#1C1C1E] border-t sm:border-t-0 sm:border-l border-[#D2D2D7] dark:border-[#38383A] rounded-t-2xl sm:rounded-none shadow-2xl lg:shadow-none flex flex-col shrink-0 transition-transform duration-200 ease-out ${
        mobileOpen
          ? 'translate-y-0 sm:translate-x-0'
          : 'translate-y-[115%] sm:translate-y-0 sm:translate-x-full lg:translate-x-0'
      }`}
    >
      {/* Alignment & Pop-out Styles Toolbar */}
      <div className="px-2.5 py-2 border-b border-[#D2D2D7] dark:border-[#38383A] flex items-center justify-between gap-1 shrink-0">
        <div className="flex items-center gap-0.5">
          <button type="button" onClick={() => onAlign('left')} disabled={!selected} aria-label="Align Left" title="Align Left" className={iconBtn}>
            <AlignStartVertical className="w-3.5 h-3.5" />
          </button>
          <button type="button" onClick={() => onAlign('center')} disabled={!selected} aria-label="Align Horizontal Center" title="Align Center" className={iconBtn}>
            <AlignCenterVertical className="w-3.5 h-3.5" />
          </button>
          <button type="button" onClick={() => onAlign('right')} disabled={!selected} aria-label="Align Right" title="Align Right" className={iconBtn}>
            <AlignEndVertical className="w-3.5 h-3.5" />
          </button>
          <button type="button" onClick={() => onAlign('top')} disabled={!selected} aria-label="Align Top" title="Align Top" className={iconBtn}>
            <AlignStartHorizontal className="w-3.5 h-3.5" />
          </button>
          <button type="button" onClick={() => onAlign('middle')} disabled={!selected} aria-label="Align Vertical Middle" title="Align Middle" className={iconBtn}>
            <AlignCenterHorizontal className="w-3.5 h-3.5" />
          </button>
          <button type="button" onClick={() => onAlign('bottom')} disabled={!selected} aria-label="Align Bottom" title="Align Bottom" className={iconBtn}>
            <AlignEndHorizontal className="w-3.5 h-3.5" />
          </button>
        </div>

        <div className="flex items-center gap-0.5">
          <button
            type="button"
            onClick={() => onDistribute('horizontal')}
            disabled={!selected?.isMultiSelection}
            aria-label="Distribute Horizontally"
            className={iconBtn}
          >
            <AlignHorizontalSpaceAround className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={() => onDistribute('vertical')}
            disabled={!selected?.isMultiSelection}
            aria-label="Distribute Vertically"
            className={iconBtn}
          >
            <AlignVerticalSpaceAround className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={onOpenStylesWindow}
            aria-label="Pop out Properties and Styles Window"
            title="Pop-out Styles Window"
            className="h-7 w-7 rounded-md flex items-center justify-center text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF]/12 transition-colors"
          >
            <SlidersHorizontal className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={onCloseMobile}
            aria-label="Close Inspector Panel"
            className="lg:hidden h-7 w-7 rounded-lg flex items-center justify-center text-[#86868B] hover:bg-black/5 dark:hover:bg-white/10"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Inspector Tabs when an object is selected */}
      {selected && (
        <div className="px-3 pt-2.5 pb-2 border-b border-[#D2D2D7]/70 dark:border-[#38383A] shrink-0">
          <div className="grid grid-cols-3 p-0.5 rounded-lg bg-[#EDEDF0] dark:bg-[#2C2C2E]">
            {(
              [
                { id: 'style' as const, label: 'Style' },
                { id: 'points' as const, label: 'Points & px' },
                { id: 'flow' as const, label: 'Flow' },
              ]
            ).map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setInspectorTab(t.id)}
                className={`py-1 rounded-md text-[11px] font-medium transition-colors ${
                  inspectorTab === t.id
                    ? 'bg-white dark:bg-[#48484A] text-[#1D1D1F] dark:text-white shadow-xs'
                    : 'text-[#6E6E73] dark:text-[#98989D]'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Scrollable Inspector Body */}
      <div className="flex-1 studio-scroll px-3.5 py-3 pb-8">
        {/* Pencil Brush Settings */}
        {currentTool === 'draw' && (
          <section className="mb-3 pb-3 border-b border-[#D2D2D7]/70 dark:border-[#38383A] space-y-2.5">
            <div className="flex items-center justify-between text-[11px] font-semibold text-[#007AFF] dark:text-[#0A84FF]">
              <span className="flex items-center gap-1.5">
                <PenTool className="w-3.5 h-3.5" /> Pencil Brush
              </span>
              <span className="font-mono tabular-nums">{brushWidth}px</span>
            </div>
            <StudioSlider
              min={1}
              max={24}
              value={brushWidth}
              ariaLabel="Brush Stroke Width"
              onChange={onChangeBrushWidth}
            />
            <div className="flex items-center justify-between gap-1.5">
              <input
                type="color"
                value={isValidHexColor(brushColor) ? brushColor : '#007AFF'}
                aria-label="Brush Color"
                onChange={(e) => onChangeBrushColor(e.target.value)}
                className="w-7 h-7 rounded-md border-0 bg-transparent cursor-pointer"
              />
              <div className="flex items-center gap-1.5">
                {APPLE_SWATCHES.slice(0, 6).map((hex) => (
                  <button
                    key={hex}
                    type="button"
                    aria-label={`Set brush color ${hex}`}
                    onClick={() => onChangeBrushColor(hex)}
                    style={{ backgroundColor: hex }}
                    className={`w-5 h-5 rounded-md border ${
                      brushColor.toLowerCase() === hex.toLowerCase()
                        ? 'ring-2 ring-[#007AFF] border-white'
                        : 'border-black/15 dark:border-white/15'
                    }`}
                  />
                ))}
              </div>
            </div>
          </section>
        )}

        {/* Screen Frame / Artboard Options (Nothing Selected) */}
        {!selected && activeArtboard && (
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-semibold text-[#6E6E73] dark:text-[#98989D]">
                Screen Frame
              </span>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={onDuplicateArtboard}
                  className="text-[11px] font-medium text-[#007AFF] dark:text-[#0A84FF] hover:underline"
                >
                  Duplicate
                </button>
                {activeArtboard.id !== 'artboard_1' && (
                  <button
                    type="button"
                    onClick={onDeleteArtboard}
                    className="text-[11px] font-medium text-[#FF3B30] dark:text-[#FF453A] hover:underline flex items-center gap-0.5"
                  >
                    <Trash2 className="w-3 h-3" /> Delete
                  </button>
                )}
              </div>
            </div>

            <input
              type="text"
              value={activeArtboard.name}
              aria-label="Screen Frame Name"
              onChange={(e) => onUpdateArtboard({ name: e.target.value })}
              placeholder="Screen Name"
              className="w-full h-8 px-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] font-medium text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
            />

            <select
              aria-label="Device Preset Size"
              defaultValue="custom"
              onChange={(e) => {
                if (e.target.value !== 'custom') {
                  onApplyDevicePreset(e.target.value);
                  e.target.value = 'custom';
                }
              }}
              className="w-full h-8 px-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
            >
              {DEVICE_PRESETS.map((p) => (
                <option key={p.value} value={p.value}>
                  {p.label}
                </option>
              ))}
            </select>

            <div className="grid grid-cols-2 gap-2">
              {renderNudgeField(
                'W',
                activeArtboard.width,
                (w) => onUpdateArtboard({ width: Math.max(100, w) }),
                100
              )}
              {renderNudgeField(
                'H',
                activeArtboard.height,
                (h) => onUpdateArtboard({ height: Math.max(100, h) }),
                100
              )}
            </div>

            <label className="flex items-center justify-between gap-2 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2.5 h-8">
              <span className="text-[11px] text-[#86868B]">Frame Radius</span>
              <input
                type="number"
                min={0}
                max={80}
                value={Math.round(activeArtboard.rx)}
                aria-label="Artboard Corner Radius"
                onChange={(e) => onUpdateArtboard({ rx: Math.max(0, Number(e.target.value) || 0) })}
                className="w-16 text-right bg-transparent text-[12px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
              />
            </label>

            <div className={sectionHeading}>
              <span>Background</span>
            </div>
            <div className="flex items-center gap-2 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
              <input
                type="color"
                aria-label="Artboard Background Color"
                value={isValidHexColor(activeArtboard.fill) ? activeArtboard.fill : '#1C1C1E'}
                onChange={(e) => onUpdateArtboard({ fill: e.target.value })}
                className="w-5 h-5 rounded cursor-pointer border-0 bg-transparent"
              />
              <input
                type="text"
                aria-label="Artboard Background Hex"
                value={activeArtboard.fill.replace('#', '').toUpperCase()}
                onChange={(e) => {
                  const norm = normalizeHex(e.target.value);
                  if (isValidHexColor(norm)) onUpdateArtboard({ fill: norm });
                }}
                className="flex-1 bg-transparent text-[12px] font-mono uppercase text-[#1D1D1F] dark:text-white focus:outline-none"
              />
            </div>

            {layoutGridConfig && onChangeLayoutGrid && (
              <div data-testid="artboard-layout-grid-panel" className="space-y-2">
                <div className={sectionHeading}>
                  <span className="flex items-center gap-1.5">
                    <Columns3 className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                    <span>Layout Grid &amp; Safe Areas</span>
                  </span>
                  <button
                    type="button"
                    data-testid="inspector-layout-grid-toggle"
                    onClick={() =>
                      onChangeLayoutGrid({
                        ...layoutGridConfig,
                        enabled: !layoutGridConfig.enabled,
                      })
                    }
                    className={`px-2 py-0.5 rounded-md text-[10px] font-semibold transition-colors ${
                      layoutGridConfig.enabled
                        ? 'bg-[#007AFF] text-white'
                        : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    {layoutGridConfig.enabled ? 'On' : 'Off'}
                  </button>
                </div>

                <div className="grid grid-cols-3 gap-1">
                  {LAYOUT_GRID_PRESETS.map((preset) => {
                    const active =
                      layoutGridConfig.enabled && layoutGridConfig.preset === preset.id;
                    return (
                      <button
                        key={preset.id}
                        type="button"
                        data-testid={`layout-grid-preset-${preset.id}`}
                        onClick={() =>
                          onChangeLayoutGrid(applyLayoutGridPreset(layoutGridConfig, preset.id))
                        }
                        title={preset.description}
                        className={`h-7 px-1.5 rounded-lg text-[10px] font-medium truncate transition-colors ${
                          active
                            ? 'bg-[#007AFF] text-white'
                            : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#1D1D1F] dark:text-white hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C]'
                        }`}
                      >
                        {preset.shortLabel}
                      </button>
                    );
                  })}
                </div>

                {layoutGridConfig.enabled && (
                  <div className="space-y-2 pt-1">
                    {layoutGridConfig.showColumns && (
                      <div className="grid grid-cols-3 gap-1.5">
                        <label className="bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 py-1 flex flex-col">
                          <span className="text-[9px] uppercase tracking-wider text-[#86868B]">
                            Cols
                          </span>
                          <input
                            type="number"
                            min={1}
                            max={24}
                            aria-label="Grid Columns"
                            value={layoutGridConfig.columns}
                            onChange={(e) =>
                              onChangeLayoutGrid({
                                ...layoutGridConfig,
                                columns: Math.max(1, Math.min(24, Number(e.target.value) || 4)),
                              })
                            }
                            className="w-full bg-transparent text-[11px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
                          />
                        </label>
                        <label className="bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 py-1 flex flex-col">
                          <span className="text-[9px] uppercase tracking-wider text-[#86868B]">
                            Margin
                          </span>
                          <input
                            type="number"
                            min={0}
                            max={120}
                            aria-label="Grid Margin"
                            value={layoutGridConfig.margin}
                            onChange={(e) =>
                              onChangeLayoutGrid({
                                ...layoutGridConfig,
                                margin: Math.max(0, Number(e.target.value) || 0),
                              })
                            }
                            className="w-full bg-transparent text-[11px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
                          />
                        </label>
                        <label className="bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 py-1 flex flex-col">
                          <span className="text-[9px] uppercase tracking-wider text-[#86868B]">
                            Gutter
                          </span>
                          <input
                            type="number"
                            min={0}
                            max={64}
                            aria-label="Grid Gutter"
                            value={layoutGridConfig.gutter}
                            onChange={(e) =>
                              onChangeLayoutGrid({
                                ...layoutGridConfig,
                                gutter: Math.max(0, Number(e.target.value) || 0),
                              })
                            }
                            className="w-full bg-transparent text-[11px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
                          />
                        </label>
                      </div>
                    )}

                    <div className="flex items-center justify-between gap-2">
                      <label className="flex items-center gap-1.5 text-[11px] text-[#6E6E73] dark:text-[#98989D] cursor-pointer">
                        <input
                          type="checkbox"
                          checked={layoutGridConfig.showSafeAreas}
                          onChange={(e) =>
                            onChangeLayoutGrid({
                              ...layoutGridConfig,
                              showSafeAreas: e.target.checked,
                            })
                          }
                          className="accent-[#007AFF]"
                        />
                        <span>iOS Safe Areas</span>
                      </label>
                      <label className="flex items-center gap-1.5 text-[11px] text-[#6E6E73] dark:text-[#98989D] cursor-pointer">
                        <input
                          type="checkbox"
                          checked={layoutGridConfig.showBaseline}
                          onChange={(e) =>
                            onChangeLayoutGrid({
                              ...layoutGridConfig,
                              showBaseline: e.target.checked,
                            })
                          }
                          className="accent-[#007AFF]"
                        />
                        <span>8pt Baseline</span>
                      </label>
                    </div>

                    <div className="flex items-center gap-2">
                      <span className="text-[10px] text-[#86868B] w-12 shrink-0">Opacity</span>
                      <StudioSlider
                        min={5}
                        max={35}
                        value={Math.round(layoutGridConfig.opacity * 100)}
                        ariaLabel="Layout Grid Opacity"
                        onChange={(val) =>
                          onChangeLayoutGrid({
                            ...layoutGridConfig,
                            opacity: Math.max(0.05, Math.min(0.35, val / 100)),
                          })
                        }
                        className="flex-1"
                      />
                      <span className="w-8 text-right text-[10px] font-mono tabular-nums text-[#86868B]">
                        {Math.round(layoutGridConfig.opacity * 100)}%
                      </span>
                    </div>
                  </div>
                )}
              </div>
            )}

            {onOpenDesignTokens && (
              <>
                <div className={sectionHeading}>
                  <span>Design System &amp; Themes</span>
                  <span className="text-[10px] font-mono text-[#86868B]">⇧T</span>
                </div>
                <button
                  type="button"
                  data-testid="inspector-open-tokens-btn"
                  onClick={onOpenDesignTokens}
                  className="w-full h-8 px-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-between transition-colors"
                >
                  <span className="flex items-center gap-1.5">
                    <Sparkles className="w-3.5 h-3.5 text-[#5856D6] dark:text-[#5E5CE6]" />
                    <span>Theme Remapper &amp; WCAG Audit</span>
                  </span>
                  <span className="text-[10px] font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                    Open
                  </span>
                </button>
              </>
            )}

            <div className={sectionHeading}>
              <span>Export Frame</span>
              <button
                type="button"
                onClick={() => onOpenExportModal('frame', 'png')}
                className="text-[10px] text-[#007AFF] dark:text-[#0A84FF] hover:underline"
              >
                Options…
              </button>
            </div>
            <div className="grid grid-cols-2 gap-1.5">
              <button
                type="button"
                onClick={() => onExportAsset('png', 'frame')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1.5"
              >
                <ImageIcon className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" /> PNG
              </button>
              <button
                type="button"
                onClick={() => onExportAsset('svg', 'frame')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1.5"
              >
                <FileCode2 className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" /> SVG
              </button>
              <button
                type="button"
                onClick={() => onExportAsset('json', 'frame')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1.5"
              >
                <FileJson className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" /> JSON
              </button>
              <button
                type="button"
                onClick={() => onExportAsset('oscellion', 'frame')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1.5"
              >
                <Package className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" /> .oscln
              </button>
            </div>

            <div className={sectionHeading}>
              <span>Export Prototype</span>
            </div>
            <button
              type="button"
              onClick={onExportHtml}
              className="w-full h-8 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white text-[12px] font-semibold flex items-center justify-center gap-1.5"
            >
              <Download className="w-3.5 h-3.5" /> Export Interactive HTML
            </button>
          </div>
        )}

        {/* SELECTED OBJECT: TAB 1 — STYLE */}
        {selected && inspectorTab === 'style' && (
          <div className="space-y-2.5">
            {/* Transform with ±1px Pixel Nudge */}
            <div className="flex items-center justify-between text-[11px] font-semibold text-[#6E6E73] dark:text-[#98989D]">
              <span>Pixel Geometry</span>
              <div className="flex items-center gap-0.5">
                <button
                  type="button"
                  onClick={() => onFlipObject('x')}
                  aria-label="Flip Horizontal"
                  className={iconBtn}
                >
                  <FlipHorizontal2 className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() => onFlipObject('y')}
                  aria-label="Flip Vertical"
                  className={iconBtn}
                >
                  <FlipVertical2 className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-1.5">
              {renderNudgeField('X', selected.left, (val) => onUpdatePosition('left', val))}
              {renderNudgeField('Y', selected.top, (val) => onUpdatePosition('top', val))}
            </div>

            {/* Smart Auto-Layout Stack / Grid Pack (2+ Selected) or Repeat Grid Cloner (1 Selected) */}
            {(onAutoLayout || onRepeatGrid) && (
              <div className="rounded-xl p-2 bg-[#F5F5F7]/80 dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A] space-y-1.5">
                <div className="flex items-center justify-between">
                  <span className="text-[10px] font-semibold text-[#6E6E73] dark:text-[#98989D]">
                    {selected.isMultiSelection
                      ? `Auto-Layout (${selected.selectionCount})`
                      : 'Repeat Grid Cloner'}
                  </span>
                  <div className="flex items-center gap-0.5">
                    {[8, 12, 16, 24].map((g) => (
                      <button
                        key={g}
                        type="button"
                        data-testid={`inspector-layout-gap-${g}`}
                        onClick={() => setLayoutGap(g)}
                        className={`px-1.5 py-0.5 rounded text-[9px] font-mono transition-colors ${
                          layoutGap === g
                            ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                            : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                        }`}
                      >
                        {g}
                      </button>
                    ))}
                  </div>
                </div>

                {selected.isMultiSelection && onAutoLayout ? (
                  <>
                    <div className="grid grid-cols-4 gap-1">
                      {(
                        [
                          { id: 'row' as const, label: 'Row' },
                          { id: 'column' as const, label: 'Stack' },
                          { id: 'grid-2' as const, label: '2×Grid' },
                          { id: 'grid-3' as const, label: '3×Grid' },
                        ]
                      ).map((m) => (
                        <button
                          key={m.id}
                          type="button"
                          data-testid={`inspector-autolayout-${m.id}`}
                          onClick={() => onAutoLayout(m.id, layoutGap)}
                          className="h-6 rounded-md text-[10px] font-medium bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white hover:border-[#007AFF] hover:text-[#007AFF] dark:hover:text-[#0A84FF] transition-colors"
                        >
                          {m.label}
                        </button>
                      ))}
                    </div>
                    {onEqualizeDimensions && (
                      <div className="grid grid-cols-3 gap-1 pt-0.5">
                        {(
                          [
                            { id: 'width' as const, label: 'Equal W' },
                            { id: 'height' as const, label: 'Equal H' },
                            { id: 'both' as const, label: 'Equal W×H' },
                          ]
                        ).map((eq) => (
                          <button
                            key={eq.id}
                            type="button"
                            data-testid={`inspector-equalize-${eq.id}`}
                            onClick={() => onEqualizeDimensions(eq.id)}
                            className="h-6 rounded-md text-[10px] font-medium bg-black/[0.04] dark:bg-white/[0.06] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white transition-colors"
                          >
                            {eq.label}
                          </button>
                        ))}
                      </div>
                    )}
                  </>
                ) : (
                  onRepeatGrid && (
                    <div className="grid grid-cols-4 gap-1">
                      {(
                        [
                          { id: '2x1' as const, label: '2×1' },
                          { id: '1x3' as const, label: '1×3' },
                          { id: '2x2' as const, label: '2×2' },
                          { id: '3x2' as const, label: '3×2' },
                        ]
                      ).map((p) => (
                        <button
                          key={p.id}
                          type="button"
                          data-testid={`inspector-repeat-grid-${p.id}`}
                          onClick={() => onRepeatGrid(p.id, layoutGap)}
                          className="h-6 rounded-md text-[10px] font-mono font-medium bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white hover:border-[#007AFF] hover:text-[#007AFF] dark:hover:text-[#0A84FF] transition-colors"
                        >
                          {p.label}
                        </button>
                      ))}
                    </div>
                  )
                )}
              </div>
            )}

            <div className="grid grid-cols-[1fr_1fr_28px] gap-1.5 items-center">
              {renderNudgeField('W', selected.width, (val) => onUpdateDimension('width', val), 1)}
              {renderNudgeField('H', selected.height, (val) => onUpdateDimension('height', val), 1)}
              <button
                type="button"
                onClick={onToggleLockRatio}
                aria-label="Lock Aspect Ratio"
                aria-pressed={lockRatio}
                className={`h-8 w-7 rounded-lg flex items-center justify-center transition-colors ${
                  lockRatio
                    ? 'bg-[#007AFF]/15 text-[#007AFF] dark:text-[#0A84FF]'
                    : 'text-[#86868B] hover:bg-black/5 dark:hover:bg-white/10'
                }`}
              >
                <Link2 className="w-3.5 h-3.5" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-1.5">
              <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                <RotateCw className="w-3 h-3 text-[#86868B] shrink-0" />
                <input
                  type="number"
                  aria-label="Rotation Angle"
                  value={Math.round(selected.angle)}
                  onChange={(e) => onUpdateAngle(Number(e.target.value) || 0)}
                  className="w-full bg-transparent text-[12px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
                />
              </label>

              {selected.supportsCornerRadius && !selected.independentCorners && (
                <div className="flex items-center gap-1 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                  <span className="text-[10px] font-semibold text-[#86868B]">R</span>
                  <input
                    type="number"
                    min={0}
                    aria-label="Corner Radius"
                    value={Math.round(selected.rx)}
                    onChange={(e) => onUpdateUniformRadius(Math.max(0, Number(e.target.value) || 0))}
                    className="w-full bg-transparent text-[12px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
                  />
                  <button
                    type="button"
                    onClick={() => onToggleSplitRadius(true)}
                    aria-label="Independent Corner Radii"
                    title="Radius for each corner"
                    className="text-[#86868B] hover:text-[#007AFF]"
                  >
                    <Maximize2 className="w-3 h-3" />
                  </button>
                </div>
              )}
            </div>

            {selected.supportsCornerRadius && selected.independentCorners && (
              <div className="space-y-1">
                <div className="flex items-center justify-between text-[10px] text-[#86868B]">
                  <span>Corners (TL / TR / BR / BL px)</span>
                  <button
                    type="button"
                    onClick={() => onToggleSplitRadius(false)}
                    className="text-[#007AFF] flex items-center gap-0.5"
                  >
                    <Minimize2 className="w-3 h-3" /> Uniform
                  </button>
                </div>
                <div className="grid grid-cols-4 gap-1">
                  {(['tl', 'tr', 'br', 'bl'] as const).map((corner) => (
                    <input
                      key={corner}
                      type="number"
                      min={0}
                      aria-label={`${corner.toUpperCase()} Corner Radius`}
                      value={Math.round(selected.cornerRadii[corner])}
                      onChange={(e) =>
                        onUpdateSplitRadii({
                          ...selected.cornerRadii,
                          [corner]: Math.max(0, Number(e.target.value) || 0),
                        })
                      }
                      className={`${inputBase} text-center px-1`}
                      title={corner.toUpperCase()}
                    />
                  ))}
                </div>
              </div>
            )}

            {/* Star / Regular Polygon Sides */}
            {(selected.customType === 'star' || selected.customType === 'polygon') && (
              <>
                <div className={sectionHeading}>
                  <span>{selected.customType === 'star' ? 'Star Points' : 'Polygon Sides'}</span>
                  <span className="font-mono tabular-nums">{selected.numPoints}</span>
                </div>
                <StudioSlider
                  min={3}
                  max={24}
                  value={selected.numPoints}
                  ariaLabel="Polygon Points"
                  onChange={onUpdatePolygonPoints}
                />
              </>
            )}

            {/* Typography + Custom Font Import (.otf / .ttf) */}
            {selected.isText && (
              <>
                <div className={sectionHeading}>
                  <span>Typography</span>
                  <button
                    type="button"
                    onClick={onTriggerFontUpload}
                    aria-label="Import Custom Font"
                    title="Import .otf or .ttf custom font file"
                    className="text-[10px] font-medium text-[#007AFF] dark:text-[#0A84FF] hover:underline flex items-center gap-1"
                  >
                    <Upload className="w-3 h-3" /> Import .OTF/.TTF
                  </button>
                </div>
                <select
                  aria-label="Font Family"
                  value={selected.fontFamily}
                  onChange={(e) => onUpdateTextProp('fontFamily', e.target.value)}
                  className="w-full h-8 px-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white"
                >
                  {customFonts.length > 0 && (
                    <optgroup label="Imported Custom Fonts">
                      {customFonts.map((font) => (
                        <option key={font.id} value={font.family}>
                          {font.family}
                        </option>
                      ))}
                    </optgroup>
                  )}
                  <optgroup label="Studio Fonts">
                    <option value='-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif'>
                      SF Pro System
                    </option>
                    <option value="Plus Jakarta Sans, sans-serif">Plus Jakarta Sans</option>
                    <option value="JetBrains Mono, ui-monospace, monospace">JetBrains Mono</option>
                    <option value="Georgia, serif">Georgia</option>
                  </optgroup>
                </select>
                {customFonts.length > 0 && (
                  <div className="flex flex-wrap gap-1 pt-0.5">
                    {customFonts.map((font) => (
                      <span
                        key={font.id}
                        className={`inline-flex items-center gap-1 pl-2 pr-1 py-0.5 rounded-md text-[10px] border transition-colors ${
                          selected.fontFamily === font.family
                            ? 'bg-[#007AFF]/15 border-[#007AFF]/40 text-[#007AFF] dark:text-[#0A84FF]'
                            : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-[#D2D2D7]/70 dark:border-[#38383A] text-[#6E6E73] dark:text-[#98989D]'
                        }`}
                      >
                        <button
                          type="button"
                          onClick={() => onUpdateTextProp('fontFamily', font.family)}
                          className="truncate max-w-[110px]"
                          style={{ fontFamily: `'${font.family}', sans-serif` }}
                        >
                          {font.family}
                        </button>
                        <button
                          type="button"
                          aria-label={`Remove ${font.family} font`}
                          onClick={() => onRemoveCustomFont(font.id)}
                          className="p-0.5 rounded hover:bg-black/10 dark:hover:bg-white/10"
                        >
                          <X className="w-2.5 h-2.5" />
                        </button>
                      </span>
                    ))}
                  </div>
                )}
                <div className="grid grid-cols-[1fr_76px] gap-2">
                  <select
                    aria-label="Font Weight"
                    value={String(selected.fontWeight)}
                    onChange={(e) => onUpdateTextProp('fontWeight', e.target.value)}
                    className="h-8 px-2 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white"
                  >
                    <option value="400">Regular</option>
                    <option value="500">Medium</option>
                    <option value="600">Semibold</option>
                    <option value="700">Bold</option>
                  </select>
                  <label className="flex items-center gap-1 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                    <span className="text-[10px] text-[#86868B]">Sz</span>
                    <input
                      type="number"
                      min={8}
                      max={240}
                      value={Math.round(selected.fontSize)}
                      onChange={(e) => onUpdateTextProp('fontSize', Math.max(8, Number(e.target.value) || 14))}
                      className="w-full bg-transparent text-[12px] font-mono text-[#1D1D1F] dark:text-white focus:outline-none"
                    />
                  </label>
                </div>
                <div className="grid grid-cols-5 gap-1 bg-[#F5F5F7] dark:bg-[#2C2C2E] p-1 rounded-lg border border-[#D2D2D7]/70 dark:border-[#38383A]">
                  {(
                    [
                      { val: 'left', Icon: AlignLeft, label: 'Align Text Left' },
                      { val: 'center', Icon: AlignCenter, label: 'Align Text Center' },
                      { val: 'right', Icon: AlignRight, label: 'Align Text Right' },
                    ]
                  ).map(({ val, Icon, label }) => (
                    <button
                      key={val}
                      type="button"
                      aria-label={label}
                      onClick={() => onUpdateTextProp('textAlign', val)}
                      className={`h-7 rounded-md flex items-center justify-center ${
                        selected.textAlign === val
                          ? 'bg-white dark:bg-[#48484A] text-[#007AFF]'
                          : 'text-[#86868B]'
                      }`}
                    >
                      <Icon className="w-3.5 h-3.5" />
                    </button>
                  ))}
                  <button
                    type="button"
                    aria-label="Toggle Underline"
                    onClick={() => onUpdateTextProp('underline', !selected.underline)}
                    className={`h-7 rounded-md flex items-center justify-center ${
                      selected.underline ? 'bg-white dark:bg-[#48484A] text-[#007AFF]' : 'text-[#86868B]'
                    }`}
                  >
                    <Underline className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    aria-label="Toggle Strikethrough"
                    onClick={() => onUpdateTextProp('linethrough', !selected.linethrough)}
                    className={`h-7 rounded-md flex items-center justify-center ${
                      selected.linethrough ? 'bg-white dark:bg-[#48484A] text-[#007AFF]' : 'text-[#86868B]'
                    }`}
                  >
                    <Strikethrough className="w-3.5 h-3.5" />
                  </button>
                </div>
              </>
            )}

            {/* Appearance */}
            <div className={sectionHeading}>
              <span>Appearance</span>
            </div>
            {(onCopyStyle || onPasteStyle || onSelectSameFill) && (
              <div className="grid grid-cols-3 gap-1">
                {onCopyStyle && (
                  <button
                    type="button"
                    data-testid="inspector-copy-style-btn"
                    onClick={onCopyStyle}
                    title="Copy visual style of selected layer (⌥⌘C)"
                    className="h-7 px-1.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[10px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1 whitespace-nowrap transition-colors"
                  >
                    <Paintbrush className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF] shrink-0" />
                    <span>Copy Style</span>
                  </button>
                )}
                {onPasteStyle && (
                  <button
                    type="button"
                    data-testid="inspector-paste-style-btn"
                    onClick={onPasteStyle}
                    disabled={!hasCopiedStyle}
                    title={
                      hasCopiedStyle
                        ? `Paste style from ${copiedStyleSourceName || 'clipboard'} (⌥⌘V)`
                        : 'Copy a layer style first (⌥⌘C)'
                    }
                    className={`h-7 px-1.5 rounded-lg border text-[10px] font-medium flex items-center justify-center gap-1 whitespace-nowrap transition-colors disabled:opacity-40 disabled:pointer-events-none ${
                      hasCopiedStyle
                        ? 'bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 border-[#007AFF]/30 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF] hover:text-white'
                        : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-[#D2D2D7]/70 dark:border-[#38383A] text-[#86868B]'
                    }`}
                  >
                    <ClipboardPaste className="w-3 h-3 shrink-0" />
                    <span>Paste Style</span>
                  </button>
                )}
                {onSelectSameFill && (
                  <button
                    type="button"
                    data-testid="inspector-select-same-fill-btn"
                    onClick={onSelectSameFill}
                    title="Select all layers with the same fill color"
                    className="h-7 px-1.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[10px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1 whitespace-nowrap transition-colors"
                  >
                    <Pipette className="w-3 h-3 text-[#5856D6] dark:text-[#5E5CE6] shrink-0" />
                    <span>Same Fill</span>
                  </button>
                )}
              </div>
            )}
            <div className="space-y-2.5">
              <NumericOpacitySlider
                value={selected.opacity}
                objectKey={selected.id}
                onChange={onUpdateOpacity}
              />
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] font-medium text-[#6E6E73] dark:text-[#98989D] shrink-0">
                  Blend Mode
                </span>
                <select
                  aria-label="Blend Mode"
                  value={selected.blendMode}
                  onChange={(e) => onUpdateBlendMode(e.target.value)}
                  className="w-[144px] h-7 px-2 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
                >
                  <option value="source-over">Normal</option>
                  <option value="multiply">Multiply</option>
                  <option value="screen">Screen</option>
                  <option value="overlay">Overlay</option>
                </select>
              </div>
            </div>

            {/* Real Blur Controls (Frosted Backdrop Glass Blur + Gaussian Layer Blur) */}
            <div className="space-y-1.5 pt-1">
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] text-[#86868B] w-16 shrink-0">Glass Blur</span>
                <StudioSlider
                  min={0}
                  max={40}
                  value={selected.backdropBlur}
                  ariaLabel="Backdrop Blur"
                  onChange={onUpdateBackdropBlur}
                  className="flex-1"
                />
                <span className="w-8 text-right text-[11px] font-mono tabular-nums text-[#86868B]">
                  {selected.backdropBlur}px
                </span>
              </div>
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] text-[#86868B] w-16 shrink-0">Layer Blur</span>
                <StudioSlider
                  min={0}
                  max={40}
                  value={selected.layerBlur}
                  ariaLabel="Layer Blur"
                  onChange={onUpdateLayerBlur}
                  className="flex-1"
                />
                <span className="w-8 text-right text-[11px] font-mono tabular-nums text-[#86868B]">
                  {selected.layerBlur}px
                </span>
              </div>
            </div>

            {showFillAndStroke && (
              <>

                {/* Fill */}
                <div className={sectionHeading}>
                  <span>Fill</span>
                  {!selected.isText && selected.customType !== 'icon' && (
                    <div className="flex items-center gap-1 text-[10px]">
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateSolidFill(selected.fill === 'transparent' ? '#007AFF' : selected.fill)
                        }
                        className={`px-1.5 py-0.5 rounded ${
                          !selected.gradientEnabled ? 'bg-[#007AFF]/15 text-[#007AFF]' : 'text-[#86868B]'
                        }`}
                      >
                        Solid
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateGradientFill(
                            true,
                            selected.gradientStart,
                            selected.gradientEnd,
                            selected.gradientAngle
                          )
                        }
                        className={`px-1.5 py-0.5 rounded ${
                          selected.gradientEnabled ? 'bg-[#007AFF]/15 text-[#007AFF]' : 'text-[#86868B]'
                        }`}
                      >
                        Gradient
                      </button>
                      {onOpenChromaStudio && (
                        <button
                          type="button"
                          onClick={onOpenChromaStudio}
                          title="Open Chroma Gradient Studio (⇧C)"
                          className="px-1.5 py-0.5 rounded text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF]/15 flex items-center gap-0.5 transition-colors"
                        >
                          <Palette className="w-3 h-3" />
                          <span>Chroma</span>
                        </button>
                      )}
                    </div>
                  )}
                </div>

                {!selected.gradientEnabled ? (
                  <div className="space-y-2">
                    <div className="flex items-center gap-2 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                      <input
                        type="color"
                        aria-label="Fill Color Picker"
                        value={isValidHexColor(selected.fill) ? selected.fill : '#007AFF'}
                        onChange={(e) => onUpdateSolidFill(e.target.value)}
                        className="w-5 h-5 rounded cursor-pointer border-0 bg-transparent"
                      />
                      <input
                        type="text"
                        aria-label="Fill Hex Value"
                        value={
                          selected.fill === 'transparent'
                            ? 'NONE'
                            : selected.fill.replace('#', '').toUpperCase()
                        }
                        onChange={(e) => {
                          const norm = normalizeHex(e.target.value);
                          if (isValidHexColor(norm)) onUpdateSolidFill(norm);
                        }}
                        className="flex-1 bg-transparent text-[12px] font-mono uppercase text-[#1D1D1F] dark:text-white focus:outline-none"
                      />
                      <button
                        type="button"
                        onClick={() => onUpdateSolidFill('transparent')}
                        aria-label="Clear Fill"
                        className="text-[#86868B] hover:text-[#FF3B30]"
                      >
                        <Ban className="w-3.5 h-3.5" />
                      </button>
                    </div>
                    <div className="flex items-center justify-between px-0.5">
                      {APPLE_SWATCHES.map((hex) => (
                        <button
                          key={hex}
                          type="button"
                          onClick={() => onUpdateSolidFill(hex)}
                          style={{ backgroundColor: hex }}
                          className="w-5 h-5 rounded-md border border-black/15 dark:border-white/15 hover:scale-110 transition-transform"
                        />
                      ))}
                    </div>
                  </div>
                ) : (
                  <div className="space-y-2">
                    {/* Live Gradient Preview Swatch Bar */}
                    <div
                      className="h-6 w-full rounded-lg border border-black/15 dark:border-white/15 shadow-inner"
                      style={{
                        backgroundImage: `linear-gradient(${selected.gradientAngle}deg, ${selected.gradientStart}, ${selected.gradientEnd})`,
                      }}
                    />

                    <div className="grid grid-cols-[1fr_28px_1fr] gap-1.5 items-center">
                      <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                        <input
                          type="color"
                          aria-label="Gradient Start Color"
                          value={selected.gradientStart}
                          onChange={(e) =>
                            onUpdateGradientFill(true, e.target.value, selected.gradientEnd, selected.gradientAngle)
                          }
                          className="w-4 h-4 border-0 bg-transparent cursor-pointer shrink-0"
                        />
                        <span className="text-[10px] font-mono text-[#86868B] uppercase truncate">
                          {selected.gradientStart}
                        </span>
                      </label>

                      <button
                        type="button"
                        data-testid="inspector-swap-gradient-btn"
                        title="Swap Start & End Gradient Colors"
                        onClick={() =>
                          onUpdateGradientFill(
                            true,
                            selected.gradientEnd,
                            selected.gradientStart,
                            selected.gradientAngle
                          )
                        }
                        className="h-8 w-7 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] hover:border-[#007AFF] text-[11px] font-semibold text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white flex items-center justify-center transition-colors"
                      >
                        ⇄
                      </button>

                      <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                        <input
                          type="color"
                          aria-label="Gradient End Color"
                          value={selected.gradientEnd}
                          onChange={(e) =>
                            onUpdateGradientFill(true, selected.gradientStart, e.target.value, selected.gradientAngle)
                          }
                          className="w-4 h-4 border-0 bg-transparent cursor-pointer shrink-0"
                        />
                        <span className="text-[10px] font-mono text-[#86868B] uppercase truncate">
                          {selected.gradientEnd}
                        </span>
                      </label>
                    </div>

                    <div className="flex items-center gap-2">
                      <span className="text-[10px] text-[#86868B]">Angle</span>
                      <StudioSlider
                        min={0}
                        max={360}
                        value={selected.gradientAngle}
                        ariaLabel="Gradient Angle"
                        onChange={(val) =>
                          onUpdateGradientFill(true, selected.gradientStart, selected.gradientEnd, val)
                        }
                        className="flex-1"
                      />
                      <span className="text-[10px] font-mono w-8 text-right text-[#86868B]">
                        {selected.gradientAngle}°
                      </span>
                    </div>

                    {/* Quick Angle Pills */}
                    <div className="grid grid-cols-6 gap-1">
                      {[0, 45, 90, 135, 180, 270].map((deg) => (
                        <button
                          key={deg}
                          type="button"
                          onClick={() =>
                            onUpdateGradientFill(
                              true,
                              selected.gradientStart,
                              selected.gradientEnd,
                              deg
                            )
                          }
                          className={`h-6 rounded-md text-[10px] font-mono tabular-nums transition-colors ${
                            selected.gradientAngle === deg
                              ? 'bg-[#007AFF] text-white font-semibold'
                              : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                          }`}
                        >
                          {deg}°
                        </button>
                      ))}
                    </div>
                  </div>
                )}

                {/* Border / Stroke + Per-Side Widths */}
                <div className={sectionHeading}>
                  <span>Border / Stroke</span>
                  {selected.isRectOrImage && (
                    <button
                      type="button"
                      onClick={() => onToggleIndependentBorders(!selected.independentBorders)}
                      className={`text-[10px] px-1.5 py-0.5 rounded font-medium ${
                        selected.independentBorders
                          ? 'bg-[#007AFF]/15 text-[#007AFF] dark:text-[#0A84FF]'
                          : 'text-[#86868B]'
                      }`}
                    >
                      {selected.independentBorders ? '4 Sides' : 'Split Sides'}
                    </button>
                  )}
                </div>
                <div className="grid grid-cols-[minmax(0,1fr)_58px] gap-2">
                  <div className="flex items-center gap-1.5 min-w-0 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                    <input
                      type="color"
                      aria-label="Border Color"
                      value={isValidHexColor(selected.stroke) ? selected.stroke : '#007AFF'}
                      onChange={(e) =>
                        onUpdateStroke(e.target.value, Math.max(1, selected.strokeWidth || 1), selected.strokeDashStyle)
                      }
                      className="w-4 h-4 shrink-0 border-0 bg-transparent cursor-pointer"
                    />
                    <input
                      type="text"
                      value={
                        selected.stroke === 'transparent'
                          ? 'NONE'
                          : selected.stroke.replace('#', '').toUpperCase()
                      }
                      onChange={(e) => {
                        const norm = normalizeHex(e.target.value);
                        if (isValidHexColor(norm)) {
                          onUpdateStroke(norm, Math.max(1, selected.strokeWidth || 1), selected.strokeDashStyle);
                        }
                      }}
                      className="flex-1 min-w-0 w-full bg-transparent text-[11px] font-mono uppercase text-[#1D1D1F] dark:text-white focus:outline-none"
                    />
                    <button
                      type="button"
                      onClick={() => onUpdateStroke('transparent', 0, selected.strokeDashStyle)}
                      aria-label="Remove Stroke"
                      className="text-[#86868B] hover:text-[#FF3B30]"
                    >
                      <Ban className="w-3 h-3" />
                    </button>
                  </div>
                  <input
                    type="number"
                    min={0}
                    max={64}
                    aria-label="Stroke Width"
                    value={selected.strokeWidth}
                    onChange={(e) =>
                      onUpdateStroke(
                        selected.stroke === 'transparent' ? '#007AFF' : selected.stroke,
                        Math.max(0, Number(e.target.value) || 0),
                        selected.strokeDashStyle
                      )
                    }
                    className={inputBase}
                  />
                </div>
                <div className="grid grid-cols-3 gap-1">
                  {(['solid', 'dashed', 'dotted'] as const).map((style) => (
                    <button
                      key={style}
                      type="button"
                      onClick={() =>
                        onUpdateStroke(
                          selected.stroke === 'transparent' ? '#007AFF' : selected.stroke,
                          Math.max(1, selected.strokeWidth || 1),
                          style
                        )
                      }
                      className={`h-7 rounded-md text-[11px] capitalize font-medium border ${
                        selected.strokeDashStyle === style
                          ? 'bg-[#007AFF]/15 border-[#007AFF] text-[#007AFF] dark:text-[#0A84FF]'
                          : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-transparent text-[#6E6E73] dark:text-[#98989D]'
                      }`}
                    >
                      {style}
                    </button>
                  ))}
                </div>
                {selected.isRectOrImage && selected.independentBorders && (
                  <div className="grid grid-cols-4 gap-1">
                    {(['top', 'right', 'bottom', 'left'] as const).map((side) => (
                      <label key={side} className="space-y-0.5 text-center">
                        <span className="text-[9px] uppercase text-[#86868B]">{side[0]}</span>
                        <input
                          type="number"
                          min={0}
                          max={48}
                          aria-label={`Border ${side}`}
                          value={selected.borderSides[side]}
                          onChange={(e) =>
                            onUpdateBorderSides({
                              ...selected.borderSides,
                              [side]: Math.max(0, Number(e.target.value) || 0),
                            })
                          }
                          className={`${inputBase} text-center`}
                        />
                      </label>
                    ))}
                  </div>
                )}
              </>
            )}

            {/* Direct Group Sub-layer Recolor */}
            {selected.isGroup && selected.groupChildren.length > 0 && (
              <>
                <div className={sectionHeading}>
                  <span>Component Colors ({selected.groupChildren.length})</span>
                </div>
                <div className="space-y-1 max-h-40 studio-scroll pr-1">
                  {selected.groupChildren.map((child) => {
                    const isStrokePrimary =
                      child.fill === 'transparent' || child.type === 'path' || child.type === 'line';
                    const hexVal = isStrokePrimary ? child.stroke : child.fill;
                    return (
                      <div
                        key={child.index}
                        className="flex items-center justify-between px-2 py-1 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E]"
                      >
                        <span className="text-[11px] text-[#1D1D1F] dark:text-white truncate">
                          {child.name}
                        </span>
                        <input
                          type="color"
                          aria-label={`Color ${child.name}`}
                          value={isValidHexColor(hexVal) ? hexVal : '#007AFF'}
                          onChange={(e) =>
                            onUpdateGroupChildColor(
                              child.index,
                              isStrokePrimary ? 'stroke' : 'fill',
                              e.target.value
                            )
                          }
                          className="w-5 h-5 border-0 bg-transparent cursor-pointer shrink-0"
                        />
                      </div>
                    );
                  })}
                </div>
              </>
            )}

            {/* Outer Drop Shadow */}
            <div className={sectionHeading}>
              <span>Outer Shadow</span>
              <button
                type="button"
                role="switch"
                aria-checked={selected.shadowEnabled}
                aria-label="Enable Outer Shadow"
                onClick={() =>
                  onUpdateShadow(
                    !selected.shadowEnabled,
                    selected.shadowX,
                    selected.shadowY,
                    selected.shadowBlur,
                    selected.shadowColor,
                    selected.shadowOpacity
                  )
                }
                className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition-colors ${
                  selected.shadowEnabled ? 'bg-[#34C759]' : 'bg-[#D2D2D7] dark:bg-[#3A3A3C]'
                }`}
              >
                <span
                  className={`inline-block h-4 w-4 rounded-full bg-white shadow-xs transition-transform ${
                    selected.shadowEnabled ? 'translate-x-4.5' : 'translate-x-0.5'
                  }`}
                />
              </button>
            </div>
            {selected.shadowEnabled && (
              <div className="space-y-2">
                <div className="grid grid-cols-3 gap-1.5">
                  <input
                    type="number"
                    aria-label="Outer Shadow X"
                    value={selected.shadowX}
                    onChange={(e) =>
                      onUpdateShadow(true, Number(e.target.value) || 0, selected.shadowY, selected.shadowBlur, selected.shadowColor, selected.shadowOpacity)
                    }
                    className={inputBase}
                    title="X offset"
                  />
                  <input
                    type="number"
                    aria-label="Outer Shadow Y"
                    value={selected.shadowY}
                    onChange={(e) =>
                      onUpdateShadow(true, selected.shadowX, Number(e.target.value) || 0, selected.shadowBlur, selected.shadowColor, selected.shadowOpacity)
                    }
                    className={inputBase}
                    title="Y offset"
                  />
                  <input
                    type="number"
                    min={0}
                    aria-label="Outer Shadow Blur"
                    value={selected.shadowBlur}
                    onChange={(e) =>
                      onUpdateShadow(true, selected.shadowX, selected.shadowY, Math.max(0, Number(e.target.value) || 0), selected.shadowColor, selected.shadowOpacity)
                    }
                    className={inputBase}
                    title="Blur"
                  />
                </div>
                <div className="flex items-center gap-2">
                  <input
                    type="color"
                    aria-label="Outer Shadow Color"
                    value={selected.shadowColor}
                    onChange={(e) =>
                      onUpdateShadow(true, selected.shadowX, selected.shadowY, selected.shadowBlur, e.target.value, selected.shadowOpacity)
                    }
                    className="w-6 h-6 border-0 bg-transparent cursor-pointer"
                  />
                  <StudioSlider
                    min={0}
                    max={100}
                    value={selected.shadowOpacity}
                    ariaLabel="Outer Shadow Opacity"
                    onChange={(val) =>
                      onUpdateShadow(true, selected.shadowX, selected.shadowY, selected.shadowBlur, selected.shadowColor, val)
                    }
                    className="flex-1"
                  />
                  <span className="text-[10px] font-mono w-8 text-right text-[#86868B]">
                    {selected.shadowOpacity}%
                  </span>
                </div>
              </div>
            )}

            {/* Inset (Inner) Shadow */}
            <div className={sectionHeading}>
              <span>Inset Shadow</span>
              <button
                type="button"
                role="switch"
                aria-checked={selected.insetShadowEnabled}
                aria-label="Enable Inset Shadow"
                onClick={() =>
                  onUpdateInsetShadow(
                    !selected.insetShadowEnabled,
                    selected.insetShadowX,
                    selected.insetShadowY,
                    selected.insetShadowBlur,
                    selected.insetShadowColor,
                    selected.insetShadowOpacity
                  )
                }
                className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition-colors ${
                  selected.insetShadowEnabled ? 'bg-[#34C759]' : 'bg-[#D2D2D7] dark:bg-[#3A3A3C]'
                }`}
              >
                <span
                  className={`inline-block h-4 w-4 rounded-full bg-white shadow-xs transition-transform ${
                    selected.insetShadowEnabled ? 'translate-x-4.5' : 'translate-x-0.5'
                  }`}
                />
              </button>
            </div>
            {selected.insetShadowEnabled && (
              <div className="space-y-2">
                <div className="grid grid-cols-3 gap-1.5">
                  <input
                    type="number"
                    aria-label="Inset Shadow X"
                    value={selected.insetShadowX}
                    onChange={(e) =>
                      onUpdateInsetShadow(true, Number(e.target.value) || 0, selected.insetShadowY, selected.insetShadowBlur, selected.insetShadowColor, selected.insetShadowOpacity)
                    }
                    className={inputBase}
                    title="Inset X"
                  />
                  <input
                    type="number"
                    aria-label="Inset Shadow Y"
                    value={selected.insetShadowY}
                    onChange={(e) =>
                      onUpdateInsetShadow(true, selected.insetShadowX, Number(e.target.value) || 0, selected.insetShadowBlur, selected.insetShadowColor, selected.insetShadowOpacity)
                    }
                    className={inputBase}
                    title="Inset Y"
                  />
                  <input
                    type="number"
                    min={0}
                    aria-label="Inset Shadow Blur"
                    value={selected.insetShadowBlur}
                    onChange={(e) =>
                      onUpdateInsetShadow(true, selected.insetShadowX, selected.insetShadowY, Math.max(0, Number(e.target.value) || 0), selected.insetShadowColor, selected.insetShadowOpacity)
                    }
                    className={inputBase}
                    title="Inset Blur"
                  />
                </div>
                <div className="flex items-center gap-2">
                  <input
                    type="color"
                    aria-label="Inset Shadow Color"
                    value={selected.insetShadowColor}
                    onChange={(e) =>
                      onUpdateInsetShadow(true, selected.insetShadowX, selected.insetShadowY, selected.insetShadowBlur, e.target.value, selected.insetShadowOpacity)
                    }
                    className="w-6 h-6 border-0 bg-transparent cursor-pointer"
                  />
                  <StudioSlider
                    min={0}
                    max={100}
                    value={selected.insetShadowOpacity}
                    ariaLabel="Inset Shadow Opacity"
                    onChange={(val) =>
                      onUpdateInsetShadow(true, selected.insetShadowX, selected.insetShadowY, selected.insetShadowBlur, selected.insetShadowColor, val)
                    }
                    className="flex-1"
                  />
                  <span className="text-[10px] font-mono w-8 text-right text-[#86868B]">
                    {selected.insetShadowOpacity}%
                  </span>
                </div>
              </div>
            )}

            {/* Bevel Edge */}
            <div className={sectionHeading}>
              <span>Bevel Edge</span>
              <button
                type="button"
                role="switch"
                aria-checked={selected.bevelEnabled}
                aria-label="Enable Bevel Edge"
                onClick={() =>
                  onUpdateBevel(
                    !selected.bevelEnabled,
                    selected.bevelSize,
                    selected.bevelAngle,
                    selected.bevelStrength,
                    selected.bevelHighlightColor,
                    selected.bevelShadowColor
                  )
                }
                className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition-colors ${
                  selected.bevelEnabled ? 'bg-[#34C759]' : 'bg-[#D2D2D7] dark:bg-[#3A3A3C]'
                }`}
              >
                <span
                  className={`inline-block h-4 w-4 rounded-full bg-white shadow-xs transition-transform ${
                    selected.bevelEnabled ? 'translate-x-4.5' : 'translate-x-0.5'
                  }`}
                />
              </button>
            </div>
            {selected.bevelEnabled && (
              <div className="space-y-2">
                <div className="grid grid-cols-3 gap-1.5">
                  <input
                    type="number"
                    min={1}
                    max={20}
                    aria-label="Bevel Size"
                    value={selected.bevelSize}
                    onChange={(e) =>
                      onUpdateBevel(true, Math.max(1, Number(e.target.value) || 1), selected.bevelAngle, selected.bevelStrength, selected.bevelHighlightColor, selected.bevelShadowColor)
                    }
                    className={inputBase}
                    title="Bevel Size px"
                  />
                  <input
                    type="number"
                    min={0}
                    max={360}
                    aria-label="Bevel Angle"
                    value={selected.bevelAngle}
                    onChange={(e) =>
                      onUpdateBevel(true, selected.bevelSize, Number(e.target.value) || 0, selected.bevelStrength, selected.bevelHighlightColor, selected.bevelShadowColor)
                    }
                    className={inputBase}
                    title="Light Angle °"
                  />
                  <input
                    type="number"
                    min={5}
                    max={100}
                    aria-label="Bevel Strength"
                    value={selected.bevelStrength}
                    onChange={(e) =>
                      onUpdateBevel(true, selected.bevelSize, selected.bevelAngle, Math.max(5, Math.min(100, Number(e.target.value) || 50)), selected.bevelHighlightColor, selected.bevelShadowColor)
                    }
                    className={inputBase}
                    title="Strength %"
                  />
                </div>
                <div className="grid grid-cols-2 gap-1.5">
                  <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] rounded-lg px-2 h-7 border border-[#D2D2D7]/70 dark:border-[#38383A]">
                    <input
                      type="color"
                      aria-label="Bevel Highlight Color"
                      value={selected.bevelHighlightColor}
                      onChange={(e) =>
                        onUpdateBevel(true, selected.bevelSize, selected.bevelAngle, selected.bevelStrength, e.target.value, selected.bevelShadowColor)
                      }
                      className="w-4 h-4 border-0 bg-transparent cursor-pointer"
                    />
                    <span className="text-[10px] text-[#86868B]">Light</span>
                  </label>
                  <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] rounded-lg px-2 h-7 border border-[#D2D2D7]/70 dark:border-[#38383A]">
                    <input
                      type="color"
                      aria-label="Bevel Depth Color"
                      value={selected.bevelShadowColor}
                      onChange={(e) =>
                        onUpdateBevel(true, selected.bevelSize, selected.bevelAngle, selected.bevelStrength, selected.bevelHighlightColor, e.target.value)
                      }
                      className="w-4 h-4 border-0 bg-transparent cursor-pointer"
                    />
                    <span className="text-[10px] text-[#86868B]">Depth</span>
                  </label>
                </div>
              </div>
            )}

            {/* Export & CSS */}
            <div className={sectionHeading}>
              <span>Export Layer &amp; Code</span>
              <button
                type="button"
                onClick={() => setShowCssCode((v) => !v)}
                className="text-[10px] text-[#007AFF] dark:text-[#0A84FF] flex items-center gap-1"
              >
                <Code2 className="w-3 h-3" /> {showCssCode ? 'Hide CSS' : 'Inspect CSS'}
              </button>
            </div>
            <div className="grid grid-cols-2 gap-1.5">
              <button
                type="button"
                onClick={() => onExportAsset('png', 'selection')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1"
              >
                <ImageIcon className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF]" /> PNG
              </button>
              <button
                type="button"
                onClick={() => onExportAsset('svg', 'selection')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1"
              >
                <FileCode2 className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF]" /> SVG
              </button>
              <button
                type="button"
                onClick={() => onExportAsset('json', 'selection')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1"
              >
                <FileJson className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF]" /> JSON
              </button>
              <button
                type="button"
                onClick={() => onExportAsset('oscellion', 'selection')}
                className="h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1"
              >
                <Package className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF]" /> .oscln
              </button>
            </div>
            <div className="grid grid-cols-2 gap-1.5">
              <button
                type="button"
                onClick={() => onOpenExportModal('selection', 'png')}
                className="h-8 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-[11px] font-semibold text-white flex items-center justify-center gap-1"
              >
                <Download className="w-3 h-3" /> Export…
              </button>
              <button
                type="button"
                onClick={onCopyCss}
                className="h-8 rounded-lg bg-[#007AFF]/12 hover:bg-[#007AFF]/20 text-[11px] font-semibold text-[#007AFF] dark:text-[#0A84FF] flex items-center justify-center gap-1"
              >
                <Copy className="w-3 h-3" /> Copy CSS
              </button>
            </div>
            {showCssCode && (
              <pre className="p-2.5 rounded-xl bg-[#141416] text-[#E5E5EA] text-[10px] font-mono overflow-x-auto leading-relaxed">
                {cssPreview}
              </pre>
            )}
          </div>
        )}

        {/* SELECTED OBJECT: TAB 2 — POINTS, LINES & PIXEL GEOMETRY */}
        {selected && inspectorTab === 'points' && (
          <div className="space-y-3">
            <div className="space-y-2">
              <div className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                Vector Points &amp; Line Segments
              </div>
              <p className="text-[11px] text-[#86868B] leading-relaxed">
                Adjust every corner vertex coordinate, drag handles directly on canvas, or set exact pixel lengths for each line segment.
              </p>

              {selected.points.length > 0 ? (
                <button
                  type="button"
                  onClick={() =>
                    onSelectTool(currentTool === 'point-edit' ? 'select' : 'point-edit')
                  }
                  className={`w-full h-8 rounded-lg text-[12px] font-semibold flex items-center justify-center gap-1.5 transition-colors ${
                    currentTool === 'point-edit'
                      ? 'bg-[#007AFF] text-white'
                      : 'bg-[#007AFF]/12 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF]/20'
                  }`}
                >
                  <Spline className="w-3.5 h-3.5" />
                  {currentTool === 'point-edit'
                    ? 'Exit On-Canvas Point Editing'
                    : 'Edit Points on Canvas'}
                </button>
              ) : selected.canConvertToPoints ? (
                <button
                  type="button"
                  onClick={onConvertToEditablePoints}
                  className="w-full h-8 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white text-[12px] font-semibold flex items-center justify-center gap-1.5"
                >
                  <Spline className="w-3.5 h-3.5" /> Convert to Editable Points
                </button>
              ) : (
                <div className="p-2.5 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] text-[#86868B]">
                  Select a Rectangle, Triangle, Polygon, Star, or Line (or ungroup a component) to edit individual points &amp; line segments.
                </div>
              )}
            </div>

            {/* Vertices (X, Y) Coordinate Table */}
            {selected.points.length > 0 && (
              <>
                <div className={sectionHeading}>
                  <span>Vertices ({selected.points.length} Points)</span>
                  <span className="text-[10px] font-mono">X / Y px</span>
                </div>
                <div className="space-y-1.5 max-h-48 studio-scroll pr-0.5">
                  {selected.points.map((pt, idx) => (
                    <div
                      key={idx}
                      className="grid grid-cols-[26px_1fr_1fr_24px] gap-1 items-center"
                    >
                      <span className="text-[10px] font-mono font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                        P{idx + 1}
                      </span>
                      <input
                        type="number"
                        aria-label={`Point ${idx + 1} X`}
                        value={Math.round(pt.x)}
                        onChange={(e) => onUpdateVertexPoint(idx, Number(e.target.value) || 0, pt.y)}
                        className={inputBase}
                      />
                      <input
                        type="number"
                        aria-label={`Point ${idx + 1} Y`}
                        value={Math.round(pt.y)}
                        onChange={(e) => onUpdateVertexPoint(idx, pt.x, Number(e.target.value) || 0)}
                        className={inputBase}
                      />
                      <button
                        type="button"
                        disabled={selected.points.length <= (selected.isLine ? 2 : 3)}
                        onClick={() => onDeleteVertexPoint(idx)}
                        aria-label={`Delete point ${idx + 1}`}
                        className="h-7 w-6 rounded flex items-center justify-center text-[#86868B] hover:text-[#FF3B30] disabled:opacity-25"
                      >
                        <Trash2 className="w-3 h-3" />
                      </button>
                    </div>
                  ))}
                </div>

                {/* Line Segments Table */}
                <div className={sectionHeading}>
                  <span>Line Segments ({segments.length})</span>
                  <span className="text-[10px] font-mono">Length px</span>
                </div>
                <div className="space-y-1.5 max-h-48 studio-scroll pr-0.5">
                  {segments.map((seg) => (
                    <div
                      key={seg.index}
                      className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] rounded-lg px-2 py-1"
                    >
                      <span className="text-[10px] font-mono text-[#86868B] w-14 shrink-0">
                        L{seg.fromIndex + 1}→{seg.toIndex + 1}
                      </span>
                      <input
                        type="number"
                        min={1}
                        aria-label={`Line segment ${seg.index + 1} length`}
                        value={Math.round(seg.length)}
                        onChange={(e) =>
                          onUpdateSegmentLength(seg.index, Math.max(1, Number(e.target.value) || 1))
                        }
                        className="w-16 h-6 px-1.5 rounded bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[11px] font-mono text-[#1D1D1F] dark:text-white"
                      />
                      <span className="text-[10px] font-mono text-[#86868B] flex-1 text-right">
                        {seg.angleDeg}°
                      </span>
                      {!selected.isLine && (
                        <button
                          type="button"
                          onClick={() => onInsertMidpointVertex(seg.index)}
                          title="Insert midpoint vertex on this line"
                          className="h-6 px-1.5 rounded bg-[#007AFF]/12 text-[#007AFF] dark:text-[#0A84FF] text-[10px] font-semibold hover:bg-[#007AFF]/20"
                        >
                          +Pt
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              </>
            )}
          </div>
        )}

        {/* SELECTED OBJECT: TAB 3 — PROTOTYPE FLOW & GROUP ACTIONS */}
        {selected && inspectorTab === 'flow' && (
          <div className="space-y-3">
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                  Prototype Interaction
                </span>
                <span className="text-[11px] text-[#86868B] truncate max-w-[110px]">
                  {selected.protoTargetId
                    ? artboards.find((a) => a.id === selected.protoTargetId)?.name || 'Linked'
                    : 'Static'}
                </span>
              </div>

              <select
                aria-label="On Click Navigate To"
                value={selected.protoTargetId}
                onChange={(e) => onAssignProto(e.target.value, selected.protoTransition)}
                className="w-full h-8 px-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white"
              >
                <option value="">No Action (Static)</option>
                {artboards.map((ab) => (
                  <option key={ab.id} value={ab.id}>
                    Navigate to: {ab.name}
                  </option>
                ))}
              </select>

              {selected.protoTargetId && (
                <select
                  aria-label="Transition Animation"
                  value={selected.protoTransition}
                  onChange={(e) =>
                    onAssignProto(selected.protoTargetId, e.target.value as ProtoTransition)
                  }
                  className="w-full h-8 px-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white"
                >
                  <option value="slide-left">Transition: Slide Left</option>
                  <option value="slide-up">Transition: Slide Up</option>
                  <option value="fade">Transition: Cross Fade</option>
                  <option value="instant">Transition: Instant</option>
                </select>
              )}

              <button
                type="button"
                onClick={onStartPickProtoTarget}
                className="w-full h-8 rounded-lg bg-[#007AFF]/12 hover:bg-[#007AFF]/20 text-[#007AFF] dark:text-[#0A84FF] text-[12px] font-medium flex items-center justify-center gap-1.5"
              >
                <GitCommitHorizontal className="w-3.5 h-3.5" /> Pick Target on Canvas
              </button>
            </div>

            <div className={sectionHeading}>
              <span>Structure &amp; Masking</span>
            </div>
            <div className="space-y-1.5">
              {selected.isGroup && (
                <button
                  type="button"
                  onClick={onUngroup}
                  className="w-full h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center justify-center gap-1.5"
                >
                  <Layers className="w-3.5 h-3.5" /> Ungroup Component
                </button>
              )}
              {selected.isMasked && (
                <div className="grid grid-cols-2 gap-1.5">
                  <button
                    type="button"
                    onClick={onReleaseMask}
                    className="h-8 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white text-[12px] font-medium flex items-center justify-center gap-1.5"
                  >
                    <Crop className="w-3.5 h-3.5" /> Release Mask
                  </button>
                  <button
                    type="button"
                    onClick={onToggleInvertMask}
                    className={`h-8 rounded-lg text-[12px] font-medium flex items-center justify-center gap-1.5 border ${
                      selected.maskInverted
                        ? 'bg-[#007AFF]/15 border-[#007AFF] text-[#007AFF] dark:text-[#0A84FF]'
                        : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-transparent text-[#1D1D1F] dark:text-white hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C]'
                    }`}
                  >
                    {selected.maskInverted ? 'Inverted' : 'Invert Mask'}
                  </button>
                </div>
              )}
              {selected.isMultiSelection && (
                <>
                  <button
                    type="button"
                    onClick={onGroup}
                    className="w-full h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center justify-center gap-1.5"
                  >
                    <Combine className="w-3.5 h-3.5" /> Group Selection
                  </button>
                  <button
                    type="button"
                    onClick={() => onMask('bottom')}
                    className="w-full h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center justify-center gap-1.5"
                  >
                    <Crop className="w-3.5 h-3.5" /> Mask with Bottom Layer
                  </button>
                </>
              )}
              {!selected.isMasked && !selected.isMultiSelection && (
                <div className="space-y-1">
                  <div className="text-[11px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                    Quick Shape Mask
                  </div>
                  <div className="grid grid-cols-3 gap-1">
                    {(['circle', 'rounded', 'star'] as const).map((shape) => (
                      <button
                        key={shape}
                        type="button"
                        onClick={() => onShapeMask(shape)}
                        className="h-7 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#007AFF] hover:text-white text-[#1D1D1F] dark:text-white text-[11px] font-medium capitalize transition-colors"
                      >
                        {shape}
                      </button>
                    ))}
                  </div>
                </div>
              )}
              {selected.isImage && (
                <button
                  type="button"
                  onClick={onEnterCrop}
                  className="w-full h-8 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center justify-center gap-1.5"
                >
                  <Crop className="w-3.5 h-3.5" /> Crop Image Mask
                </button>
              )}
            </div>
          </div>
        )}
      </div>
    </aside>
  );
}
