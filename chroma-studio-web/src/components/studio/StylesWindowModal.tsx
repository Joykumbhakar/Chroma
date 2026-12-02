'use client';

import React, { useEffect, useRef, useState } from 'react';
import { Ban, GripHorizontal, Layers, Maximize2, Minimize2, Sparkles, X } from 'lucide-react';
import type {
  BorderSides,
  CornerRadii,
  SelectedObjectState,
  StrokeDashStyle,
} from '@/lib/studio/types';
import { isValidHexColor, normalizeHex } from '@/lib/studio/math';
import NumericOpacitySlider from './NumericOpacitySlider';
import StudioSlider from './StudioSlider';

const SWATCHES = [
  '#007AFF',
  '#5856D6',
  '#34C759',
  '#FF9500',
  '#FF3B30',
  '#1C1C1E',
  '#8E8E93',
  '#FFFFFF',
];

interface StylesWindowModalProps {
  open: boolean;
  onClose: () => void;
  selected: SelectedObjectState | null;
  onUpdateSolidFill: (color: string) => void;
  onUpdateGradientFill: (enabled: boolean, start: string, end: string, angle: number) => void;
  onUpdateStroke: (color: string, width: number, style: StrokeDashStyle) => void;
  onToggleIndependentBorders: (enabled: boolean) => void;
  onUpdateBorderSides: (sides: BorderSides) => void;
  onUpdateUniformRadius: (radius: number) => void;
  onToggleSplitRadius: (split: boolean) => void;
  onUpdateSplitRadii: (radii: CornerRadii) => void;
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
  onUpdateOpacity?: (percent: number) => void;
  onUpdateBackdropBlur: (blur: number) => void;
  onUpdateLayerBlur: (blur: number) => void;
  onUpdateGroupChildColor: (childIndex: number, prop: 'fill' | 'stroke', color: string) => void;
}

export default function StylesWindowModal({
  open,
  onClose,
  selected,
  onUpdateSolidFill,
  onUpdateGradientFill,
  onUpdateStroke,
  onToggleIndependentBorders,
  onUpdateBorderSides,
  onUpdateUniformRadius,
  onToggleSplitRadius,
  onUpdateSplitRadii,
  onUpdateShadow,
  onUpdateInsetShadow,
  onUpdateBevel,
  onUpdateOpacity,
  onUpdateBackdropBlur,
  onUpdateLayerBlur,
  onUpdateGroupChildColor,
}: StylesWindowModalProps) {
  const [pos, setPos] = useState({ x: 310, y: 74 });
  const [minimized, setMinimized] = useState(false);
  const [section, setSection] = useState<'effects' | 'border' | 'colors'>('effects');
  const dragRef = useRef<{ startX: number; startY: number; origX: number; origY: number } | null>(null);

  useEffect(() => {
    if (!open) return;
    const handleMove = (e: MouseEvent) => {
      if (!dragRef.current) return;
      const dx = e.clientX - dragRef.current.startX;
      const dy = e.clientY - dragRef.current.startY;
      setPos({
        x: Math.max(12, Math.min(window.innerWidth - 340, dragRef.current.origX + dx)),
        y: Math.max(54, Math.min(window.innerHeight - 160, dragRef.current.origY + dy)),
      });
    };
    const handleUp = () => {
      dragRef.current = null;
    };
    window.addEventListener('mousemove', handleMove);
    window.addEventListener('mouseup', handleUp);
    return () => {
      window.removeEventListener('mousemove', handleMove);
      window.removeEventListener('mouseup', handleUp);
    };
  }, [open]);

  if (!open) return null;

  const numInput =
    'w-full h-7 px-1.5 rounded-md bg-white/60 dark:bg-black/25 border border-black/10 dark:border-white/12 text-[11px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]';

  return (
    <div
      role="dialog"
      aria-label="Properties and Styles Window"
      style={{ left: pos.x, top: pos.y }}
      className={`fixed z-50 w-[332px] ${
        minimized ? 'h-auto' : 'max-h-[78vh]'
      } max-md:!left-2 max-md:!right-2 max-md:!top-auto max-md:bottom-16 max-md:!w-auto max-md:max-h-[70dvh] flex flex-col mac-glass-window rounded-2xl overflow-hidden select-none`}
    >
      {/* Draggable macOS Translucent Titlebar with Traffic Lights */}
      <div
        onMouseDown={(e) => {
          dragRef.current = { startX: e.clientX, startY: e.clientY, origX: pos.x, origY: pos.y };
        }}
        className="h-10 px-3 mac-glass-toolbar flex items-center justify-between cursor-grab active:cursor-grabbing shrink-0"
      >
        <div className="flex items-center gap-2 min-w-0">
          <div
            className="inline-flex items-center gap-1.5 shrink-0"
            onMouseDown={(e) => e.stopPropagation()}
          >
            <button
              type="button"
              onClick={onClose}
              aria-label="Close Styles Window"
              title="Close"
              className="w-3 h-3 rounded-full bg-[#FF5F56] border border-black/15 hover:brightness-95 active:scale-90 transition-transform"
            />
            <button
              type="button"
              onClick={() => setMinimized((m) => !m)}
              aria-label={minimized ? 'Expand Styles Window' : 'Minimize Styles Window'}
              title={minimized ? 'Expand' : 'Collapse'}
              className="w-3 h-3 rounded-full bg-[#FFBD2E] border border-black/15 hover:brightness-95 active:scale-90 transition-transform"
            />
            <button
              type="button"
              onClick={() => {
                setMinimized(false);
                setPos({ x: 310, y: 74 });
              }}
              aria-label="Reset Styles Window Position"
              title="Reset Position"
              className="w-3 h-3 rounded-full bg-[#27C93F] border border-black/15 hover:brightness-95 active:scale-90 transition-transform"
            />
          </div>
          <GripHorizontal className="w-3.5 h-3.5 text-[#86868B] shrink-0 hidden sm:block" />
          <span className="text-[12px] font-semibold text-[#1D1D1F] dark:text-white truncate">
            Styles &amp; Properties
          </span>
          {selected && (
            <span className="text-[10px] text-[#6E6E73] dark:text-[#98989D] truncate max-w-[90px]">
              · {selected.name}
            </span>
          )}
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close Styles Window Button"
          className="h-6 w-6 rounded-md flex items-center justify-center text-[#86868B] hover:bg-black/10 dark:hover:bg-white/10 hover:text-[#1D1D1F] dark:hover:text-white"
        >
          <X className="w-3.5 h-3.5" />
        </button>
      </div>
      {!minimized && (
        <>

      {/* Sub-navigation Tabs */}
      <div className="p-2 border-b border-[#D2D2D7]/70 dark:border-[#38383A] shrink-0">
        <div className="grid grid-cols-3 p-0.5 rounded-lg bg-[#EDEDF0] dark:bg-[#2C2C2E]">
          {(
            [
              { id: 'effects', label: 'Shadows & Bevel' },
              { id: 'border', label: 'Border & Radius' },
              { id: 'colors', label: 'Colors' },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setSection(tab.id)}
              className={`py-1 rounded-md text-[11px] font-medium transition-colors ${
                section === tab.id
                  ? 'bg-white dark:bg-[#48484A] text-[#1D1D1F] dark:text-white shadow-xs'
                  : 'text-[#6E6E73] dark:text-[#98989D]'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {/* Body */}
      <div className="flex-1 studio-scroll p-3 space-y-3.5">
        {!selected ? (
          <div className="py-10 text-center space-y-1.5">
            <Sparkles className="w-5 h-5 text-[#86868B] mx-auto" />
            <p className="text-[12px] font-medium text-[#1D1D1F] dark:text-white">
              Select any layer on canvas
            </p>
            <p className="text-[11px] text-[#86868B]">
              Customize outer/inset shadows, bevel edges, per-side borders, corner radii, and colors live.
            </p>
          </div>
        ) : (
          <>
            {section === 'effects' && (
              <>
                {/* Outer Drop Shadow */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                    <span>Outer Drop Shadow</span>
                    <button
                      type="button"
                      role="switch"
                      aria-checked={selected.shadowEnabled}
                      aria-label="Toggle Outer Drop Shadow"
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
                    <div className="space-y-2 pl-2 border-l-2 border-[#007AFF]/40">
                      <div className="grid grid-cols-3 gap-1.5">
                        {([
                          { label: 'X', val: selected.shadowX, key: 'x' },
                          { label: 'Y', val: selected.shadowY, key: 'y' },
                          { label: 'Blur', val: selected.shadowBlur, key: 'blur' },
                        ] as const).map((field) => (
                          <label key={field.key} className="space-y-0.5">
                            <span className="text-[10px] text-[#86868B]">{field.label}</span>
                            <input
                              type="number"
                              value={field.val}
                              onChange={(e) => {
                                const n = Number(e.target.value) || 0;
                                onUpdateShadow(
                                  true,
                                  field.key === 'x' ? n : selected.shadowX,
                                  field.key === 'y' ? n : selected.shadowY,
                                  field.key === 'blur' ? Math.max(0, n) : selected.shadowBlur,
                                  selected.shadowColor,
                                  selected.shadowOpacity
                                );
                              }}
                              className={numInput}
                            />
                          </label>
                        ))}
                      </div>
                      <div className="flex items-center gap-2">
                        <input
                          type="color"
                          aria-label="Outer Shadow Color"
                          value={isValidHexColor(selected.shadowColor) ? selected.shadowColor : '#000000'}
                          onChange={(e) =>
                            onUpdateShadow(
                              true,
                              selected.shadowX,
                              selected.shadowY,
                              selected.shadowBlur,
                              e.target.value,
                              selected.shadowOpacity
                            )
                          }
                          className="w-6 h-6 rounded border-0 bg-transparent cursor-pointer"
                        />
                        <StudioSlider
                          min={0}
                          max={100}
                          value={selected.shadowOpacity}
                          ariaLabel="Outer Shadow Opacity"
                          onChange={(val) =>
                            onUpdateShadow(
                              true,
                              selected.shadowX,
                              selected.shadowY,
                              selected.shadowBlur,
                              selected.shadowColor,
                              val
                            )
                          }
                          className="flex-1"
                        />
                        <span className="text-[10px] font-mono tabular-nums text-[#86868B] w-8 text-right">
                          {selected.shadowOpacity}%
                        </span>
                      </div>
                    </div>
                  )}
                </div>

                <div className="h-px bg-[#D2D2D7]/70 dark:bg-[#38383A]" />

                {/* Inset (Inner) Shadow */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                    <span>Inset (Inner) Shadow</span>
                    <button
                      type="button"
                      role="switch"
                      aria-checked={selected.insetShadowEnabled}
                      aria-label="Toggle Inset Shadow"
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
                    <div className="space-y-2 pl-2 border-l-2 border-[#007AFF]/40">
                      <div className="grid grid-cols-3 gap-1.5">
                        {([
                          { label: 'X', val: selected.insetShadowX, key: 'x' },
                          { label: 'Y', val: selected.insetShadowY, key: 'y' },
                          { label: 'Blur', val: selected.insetShadowBlur, key: 'blur' },
                        ] as const).map((field) => (
                          <label key={field.key} className="space-y-0.5">
                            <span className="text-[10px] text-[#86868B]">{field.label}</span>
                            <input
                              type="number"
                              value={field.val}
                              onChange={(e) => {
                                const n = Number(e.target.value) || 0;
                                onUpdateInsetShadow(
                                  true,
                                  field.key === 'x' ? n : selected.insetShadowX,
                                  field.key === 'y' ? n : selected.insetShadowY,
                                  field.key === 'blur' ? Math.max(0, n) : selected.insetShadowBlur,
                                  selected.insetShadowColor,
                                  selected.insetShadowOpacity
                                );
                              }}
                              className={numInput}
                            />
                          </label>
                        ))}
                      </div>
                      <div className="flex items-center gap-2">
                        <input
                          type="color"
                          aria-label="Inset Shadow Color"
                          value={
                            isValidHexColor(selected.insetShadowColor)
                              ? selected.insetShadowColor
                              : '#000000'
                          }
                          onChange={(e) =>
                            onUpdateInsetShadow(
                              true,
                              selected.insetShadowX,
                              selected.insetShadowY,
                              selected.insetShadowBlur,
                              e.target.value,
                              selected.insetShadowOpacity
                            )
                          }
                          className="w-6 h-6 rounded border-0 bg-transparent cursor-pointer"
                        />
                        <StudioSlider
                          min={0}
                          max={100}
                          value={selected.insetShadowOpacity}
                          ariaLabel="Inset Shadow Opacity"
                          onChange={(val) =>
                            onUpdateInsetShadow(
                              true,
                              selected.insetShadowX,
                              selected.insetShadowY,
                              selected.insetShadowBlur,
                              selected.insetShadowColor,
                              val
                            )
                          }
                          className="flex-1"
                        />
                        <span className="text-[10px] font-mono tabular-nums text-[#86868B] w-8 text-right">
                          {selected.insetShadowOpacity}%
                        </span>
                      </div>
                    </div>
                  )}
                </div>

                <div className="h-px bg-[#D2D2D7]/70 dark:bg-[#38383A]" />

                {/* Real Opacity & Canvas Blur (Glass Backdrop + Layer Gaussian Blur) */}
                <div className="space-y-2.5">
                  <div className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                    Opacity &amp; Frosted Glass
                  </div>
                  {onUpdateOpacity && (
                    <NumericOpacitySlider
                      value={selected.opacity}
                      objectKey={selected.id}
                      onChange={onUpdateOpacity}
                      sliderAriaLabel="Styles Window Opacity slider"
                      inputAriaLabel="Styles Window Opacity percentage"
                      compact
                    />
                  )}
                  <div className="space-y-1.5">
                    <div className="flex items-center gap-2">
                      <span className="text-[10px] text-[#86868B] w-16 shrink-0">Backdrop</span>
                      <StudioSlider
                        min={0}
                        max={40}
                        value={selected.backdropBlur}
                        ariaLabel="Backdrop Glass Blur"
                        onChange={onUpdateBackdropBlur}
                        className="flex-1"
                      />
                      <span className="text-[10px] font-mono tabular-nums text-[#86868B] w-8 text-right">
                        {selected.backdropBlur}px
                      </span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="text-[10px] text-[#86868B] w-16 shrink-0">Layer Blur</span>
                      <StudioSlider
                        min={0}
                        max={40}
                        value={selected.layerBlur}
                        ariaLabel="Layer Gaussian Blur"
                        onChange={onUpdateLayerBlur}
                        className="flex-1"
                      />
                      <span className="text-[10px] font-mono tabular-nums text-[#86868B] w-8 text-right">
                        {selected.layerBlur}px
                      </span>
                    </div>
                  </div>
                </div>

                <div className="h-px bg-[#D2D2D7]/70 dark:bg-[#38383A]" />

                {/* Bevel Edge */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                    <span>Bevel Edge (3D Rim)</span>
                    <button
                      type="button"
                      role="switch"
                      aria-checked={selected.bevelEnabled}
                      aria-label="Toggle Bevel Edge"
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
                    <div className="space-y-2 pl-2 border-l-2 border-[#007AFF]/40">
                      <div className="grid grid-cols-3 gap-1.5">
                        <label className="space-y-0.5">
                          <span className="text-[10px] text-[#86868B]">Size px</span>
                          <input
                            type="number"
                            min={1}
                            max={20}
                            value={selected.bevelSize}
                            onChange={(e) =>
                              onUpdateBevel(
                                true,
                                Math.max(1, Number(e.target.value) || 1),
                                selected.bevelAngle,
                                selected.bevelStrength,
                                selected.bevelHighlightColor,
                                selected.bevelShadowColor
                              )
                            }
                            className={numInput}
                          />
                        </label>
                        <label className="space-y-0.5">
                          <span className="text-[10px] text-[#86868B]">Angle °</span>
                          <input
                            type="number"
                            min={0}
                            max={360}
                            value={selected.bevelAngle}
                            onChange={(e) =>
                              onUpdateBevel(
                                true,
                                selected.bevelSize,
                                Number(e.target.value) || 0,
                                selected.bevelStrength,
                                selected.bevelHighlightColor,
                                selected.bevelShadowColor
                              )
                            }
                            className={numInput}
                          />
                        </label>
                        <label className="space-y-0.5">
                          <span className="text-[10px] text-[#86868B]">Strength %</span>
                          <input
                            type="number"
                            min={5}
                            max={100}
                            value={selected.bevelStrength}
                            onChange={(e) =>
                              onUpdateBevel(
                                true,
                                selected.bevelSize,
                                selected.bevelAngle,
                                Math.max(5, Math.min(100, Number(e.target.value) || 50)),
                                selected.bevelHighlightColor,
                                selected.bevelShadowColor
                              )
                            }
                            className={numInput}
                          />
                        </label>
                      </div>
                      <div className="grid grid-cols-2 gap-2">
                        <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] rounded-md px-2 h-7 border border-[#D2D2D7]/70 dark:border-[#38383A]">
                          <input
                            type="color"
                            aria-label="Bevel Highlight Color"
                            value={selected.bevelHighlightColor}
                            onChange={(e) =>
                              onUpdateBevel(
                                true,
                                selected.bevelSize,
                                selected.bevelAngle,
                                selected.bevelStrength,
                                e.target.value,
                                selected.bevelShadowColor
                              )
                            }
                            className="w-4 h-4 border-0 bg-transparent cursor-pointer"
                          />
                          <span className="text-[10px] text-[#86868B]">Highlight</span>
                        </label>
                        <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] rounded-md px-2 h-7 border border-[#D2D2D7]/70 dark:border-[#38383A]">
                          <input
                            type="color"
                            aria-label="Bevel Depth Color"
                            value={selected.bevelShadowColor}
                            onChange={(e) =>
                              onUpdateBevel(
                                true,
                                selected.bevelSize,
                                selected.bevelAngle,
                                selected.bevelStrength,
                                selected.bevelHighlightColor,
                                e.target.value
                              )
                            }
                            className="w-4 h-4 border-0 bg-transparent cursor-pointer"
                          />
                          <span className="text-[10px] text-[#86868B]">Depth</span>
                        </label>
                      </div>
                    </div>
                  )}
                </div>
              </>
            )}

            {section === 'border' && (
              <>
                {/* Border / Stroke */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                      Border &amp; Stroke
                    </span>
                    {selected.isRectOrImage && (
                      <button
                        type="button"
                        onClick={() => onToggleIndependentBorders(!selected.independentBorders)}
                        className={`text-[10px] px-1.5 py-0.5 rounded font-medium ${
                          selected.independentBorders
                            ? 'bg-[#007AFF]/15 text-[#007AFF] dark:text-[#0A84FF]'
                            : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                        }`}
                      >
                        {selected.independentBorders ? 'Per-Side On' : 'Split Sides'}
                      </button>
                    )}
                  </div>

                  <div className="grid grid-cols-[1fr_64px] gap-2">
                    <div className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                      <input
                        type="color"
                        aria-label="Styles Window Border Color"
                        value={isValidHexColor(selected.stroke) ? selected.stroke : '#007AFF'}
                        onChange={(e) =>
                          onUpdateStroke(
                            e.target.value,
                            Math.max(1, selected.strokeWidth || 1),
                            selected.strokeDashStyle
                          )
                        }
                        className="w-4 h-4 border-0 bg-transparent cursor-pointer"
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
                            onUpdateStroke(
                              norm,
                              Math.max(1, selected.strokeWidth || 1),
                              selected.strokeDashStyle
                            );
                          }
                        }}
                        className="flex-1 bg-transparent text-[11px] font-mono uppercase text-[#1D1D1F] dark:text-white focus:outline-none"
                      />
                      <button
                        type="button"
                        onClick={() => onUpdateStroke('transparent', 0, selected.strokeDashStyle)}
                        title="Remove Border"
                        className="text-[#86868B] hover:text-[#FF3B30]"
                      >
                        <Ban className="w-3 h-3" />
                      </button>
                    </div>
                    <input
                      type="number"
                      min={0}
                      max={64}
                      value={selected.strokeWidth}
                      onChange={(e) =>
                        onUpdateStroke(
                          selected.stroke === 'transparent' ? '#007AFF' : selected.stroke,
                          Math.max(0, Number(e.target.value) || 0),
                          selected.strokeDashStyle
                        )
                      }
                      className={numInput}
                      title="Stroke Width px"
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
                    <div className="grid grid-cols-4 gap-1.5 pt-1">
                      {(['top', 'right', 'bottom', 'left'] as const).map((side) => (
                        <label key={side} className="space-y-0.5 text-center">
                          <span className="text-[9px] uppercase font-semibold text-[#86868B]">
                            {side}
                          </span>
                          <input
                            type="number"
                            min={0}
                            max={48}
                            value={selected.borderSides[side]}
                            onChange={(e) =>
                              onUpdateBorderSides({
                                ...selected.borderSides,
                                [side]: Math.max(0, Number(e.target.value) || 0),
                              })
                            }
                            className={`${numInput} text-center`}
                          />
                        </label>
                      ))}
                    </div>
                  )}
                </div>

                <div className="h-px bg-[#D2D2D7]/70 dark:bg-[#38383A]" />

                {/* Corner Radii (All Components, Assets, Shapes, Images & Multi-Selections) */}
                {selected.supportsCornerRadius ? (
                  <div className="space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                        Corner Radius {selected.isMultiSelection ? `(${selected.selectionCount} layers)` : '(Each Corner)'}
                      </span>
                      <button
                        type="button"
                        onClick={() => onToggleSplitRadius(!selected.independentCorners)}
                        className="text-[10px] text-[#007AFF] dark:text-[#0A84FF] flex items-center gap-1"
                      >
                        {selected.independentCorners ? (
                          <>
                            <Minimize2 className="w-3 h-3" /> Uniform
                          </>
                        ) : (
                          <>
                            <Maximize2 className="w-3 h-3" /> 4 Corners
                          </>
                        )}
                      </button>
                    </div>

                    {!selected.independentCorners ? (
                      <div className="flex items-center gap-2">
                        <StudioSlider
                          min={0}
                          max={120}
                          value={Math.round(selected.rx)}
                          ariaLabel="Uniform Corner Radius"
                          onChange={onUpdateUniformRadius}
                          className="flex-1"
                        />
                        <input
                          type="number"
                          min={0}
                          value={Math.round(selected.rx)}
                          onChange={(e) =>
                            onUpdateUniformRadius(Math.max(0, Number(e.target.value) || 0))
                          }
                          className="w-16 h-7 px-1.5 rounded-md bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[11px] font-mono text-right text-[#1D1D1F] dark:text-white"
                        />
                      </div>
                    ) : (
                      <div className="grid grid-cols-4 gap-1.5">
                        {(['tl', 'tr', 'br', 'bl'] as const).map((corner) => (
                          <label key={corner} className="space-y-0.5 text-center">
                            <span className="text-[9px] uppercase font-semibold text-[#86868B]">
                              {corner}
                            </span>
                            <input
                              type="number"
                              min={0}
                              value={Math.round(selected.cornerRadii[corner])}
                              onChange={(e) =>
                                onUpdateSplitRadii({
                                  ...selected.cornerRadii,
                                  [corner]: Math.max(0, Number(e.target.value) || 0),
                                })
                              }
                              className={`${numInput} text-center`}
                            />
                          </label>
                        ))}
                      </div>
                    )}
                    <p className="text-[10px] text-[#86868B] leading-snug">
                      Drag any corner handle on canvas to curve that corner, or double-click / Select All to adjust all 4 corners simultaneously.
                    </p>
                  </div>
                ) : (
                  <p className="text-[11px] text-[#86868B]">
                    Corner radii apply to Rectangles, Images, Components, Assets, and multi-selections.
                  </p>
                )}
              </>
            )}

            {section === 'colors' && (
              <div className="space-y-3">
                {/* Main Fill / Gradient */}
                {(!selected.isGroup || selected.customType === 'icon') && !selected.isMultiSelection && (
                  <div className="space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                        Fill Color
                      </span>
                      {!selected.isText && selected.customType !== 'icon' && (
                        <div className="flex items-center gap-1 text-[10px]">
                          <button
                            type="button"
                            onClick={() =>
                              onUpdateSolidFill(
                                selected.fill === 'transparent' ? '#007AFF' : selected.fill
                              )
                            }
                            className={`px-1.5 py-0.5 rounded ${
                              !selected.gradientEnabled
                                ? 'bg-[#007AFF]/15 text-[#007AFF]'
                                : 'text-[#86868B]'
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
                              selected.gradientEnabled
                                ? 'bg-[#007AFF]/15 text-[#007AFF]'
                                : 'text-[#86868B]'
                            }`}
                          >
                            Gradient
                          </button>
                        </div>
                      )}
                    </div>

                    {!selected.gradientEnabled ? (
                      <>
                        <div className="flex items-center gap-2 bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] rounded-lg px-2 h-8">
                          <input
                            type="color"
                            value={isValidHexColor(selected.fill) ? selected.fill : '#007AFF'}
                            onChange={(e) => onUpdateSolidFill(e.target.value)}
                            className="w-5 h-5 border-0 bg-transparent cursor-pointer"
                          />
                          <input
                            type="text"
                            value={
                              selected.fill === 'transparent'
                                ? 'NONE'
                                : selected.fill.replace('#', '').toUpperCase()
                            }
                            onChange={(e) => {
                              const norm = normalizeHex(e.target.value);
                              if (isValidHexColor(norm)) onUpdateSolidFill(norm);
                            }}
                            className="flex-1 bg-transparent text-[11px] font-mono uppercase text-[#1D1D1F] dark:text-white focus:outline-none"
                          />
                        </div>
                        <div className="flex items-center justify-between">
                          {SWATCHES.map((hex) => (
                            <button
                              key={hex}
                              type="button"
                              onClick={() => onUpdateSolidFill(hex)}
                              style={{ backgroundColor: hex }}
                              className="w-6 h-6 rounded-md border border-black/15 dark:border-white/15"
                            />
                          ))}
                        </div>
                      </>
                    ) : (
                      <div className="space-y-2">
                        <div className="grid grid-cols-2 gap-2">
                          <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] rounded-lg px-2 h-8 border border-[#D2D2D7]/80 dark:border-[#38383A]">
                            <input
                              type="color"
                              value={selected.gradientStart}
                              onChange={(e) =>
                                onUpdateGradientFill(
                                  true,
                                  e.target.value,
                                  selected.gradientEnd,
                                  selected.gradientAngle
                                )
                              }
                              className="w-4 h-4 border-0 bg-transparent cursor-pointer"
                            />
                            <span className="text-[10px] font-mono text-[#86868B]">Start</span>
                          </label>
                          <label className="flex items-center gap-1.5 bg-[#F5F5F7] dark:bg-[#2C2C2E] rounded-lg px-2 h-8 border border-[#D2D2D7]/80 dark:border-[#38383A]">
                            <input
                              type="color"
                              value={selected.gradientEnd}
                              onChange={(e) =>
                                onUpdateGradientFill(
                                  true,
                                  selected.gradientStart,
                                  e.target.value,
                                  selected.gradientAngle
                                )
                              }
                              className="w-4 h-4 border-0 bg-transparent cursor-pointer"
                            />
                            <span className="text-[10px] font-mono text-[#86868B]">End</span>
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
                              onUpdateGradientFill(
                                true,
                                selected.gradientStart,
                                selected.gradientEnd,
                                val
                              )
                            }
                            className="flex-1"
                          />
                          <span className="text-[10px] font-mono w-8 text-right text-[#86868B]">
                            {selected.gradientAngle}°
                          </span>
                        </div>
                      </div>
                    )}
                  </div>
                )}

                {/* Direct Group Child Color Editor */}
                {selected.isGroup && selected.groupChildren.length > 0 && (
                  <div className="space-y-2">
                    <div className="flex items-center gap-1.5 text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                      <Layers className="w-3.5 h-3.5 text-[#007AFF]" />
                      <span>Component Sub-Layers ({selected.groupChildren.length})</span>
                    </div>
                    <div className="space-y-1.5 max-h-60 studio-scroll pr-1">
                      {selected.groupChildren.map((child) => {
                        const isStrokePrimary =
                          child.fill === 'transparent' || child.type === 'path' || child.type === 'line';
                        const activeHex = isStrokePrimary ? child.stroke : child.fill;
                        return (
                          <div
                            key={child.index}
                            className="flex items-center justify-between gap-2 px-2 py-1.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E]"
                          >
                            <span className="text-[11px] text-[#1D1D1F] dark:text-white truncate">
                              {child.name}
                            </span>
                            <div className="flex items-center gap-1.5 shrink-0">
                              <input
                                type="color"
                                aria-label={`Recolor ${child.name}`}
                                value={isValidHexColor(activeHex) ? activeHex : '#007AFF'}
                                onChange={(e) =>
                                  onUpdateGroupChildColor(
                                    child.index,
                                    isStrokePrimary ? 'stroke' : 'fill',
                                    e.target.value
                                  )
                                }
                                className="w-5 h-5 rounded border-0 bg-transparent cursor-pointer"
                              />
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}
              </div>
            )}
          </>
        )}
      </div>
        </>
      )}
    </div>
  );
}
