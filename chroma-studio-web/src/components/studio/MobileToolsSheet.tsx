'use client';

import React, { useState } from 'react';
import Link from 'next/link';
import {
  AlignCenterHorizontal,
  AlignCenterVertical,
  AlignEndHorizontal,
  AlignEndVertical,
  AlignHorizontalSpaceAround,
  AlignStartHorizontal,
  AlignStartVertical,
  AlignVerticalSpaceAround,
  ArrowDown,
  ArrowRight,
  ArrowUp,
  Blend,
  BookOpen,
  Circle,
  CircleDot,
  Combine,
  Command,
  Compass,
  Copy,
  Download,
  Eraser,
  EyeOff,
  GitCommitHorizontal,
  GraduationCap,
  Grid,
  Hand,
  Hexagon,
  Image as ImageIcon,
  Keyboard,
  Layers,
  Layout,
  Lock,
  MessageSquarePlus,
  Minus,
  MousePointer2,
  Palette,
  PenTool,
  Pencil,
  Pipette,
  Play,
  RectangleHorizontal,
  RotateCcw,
  Ruler,
  Scaling,
  Scissors,
  SlidersHorizontal,
  Spline,
  Square,
  Star,
  Trash2,
  Triangle,
  Type,
  Ungroup,
  X,
  ZoomIn,
} from 'lucide-react';
import type {
  AlignDirection,
  DistributeAxis,
  MaskShapeType,
  ShapeType,
  StudioTool,
} from '@/lib/studio/types';

interface MobileToolsSheetProps {
  open: boolean;
  onClose: () => void;
  currentTool: StudioTool;
  onSelectTool: (tool: StudioTool) => void;
  onAddArtboard: () => void;
  onAddShape: (shape: ShapeType) => void;
  onAddText: () => void;
  onTriggerImageUpload: () => void;
  onTriggerFontUpload: () => void;
  selectionCount: number;
  isMasked: boolean;
  onAlign: (dir: AlignDirection) => void;
  onDistribute: (axis: DistributeAxis) => void;
  onMask: (source?: 'bottom' | 'top') => void;
  onShapeMask: (shape: MaskShapeType) => void;
  onReleaseMask: () => void;
  onToggleInvertMask: () => void;
  onDuplicate: () => void;
  onDelete: () => void;
  onGroup: () => void;
  onUngroup: () => void;
  onMergeLayers: () => void;
  onSelectAll: () => void;
  onBringForward: () => void;
  onSendBackward: () => void;
  onToggleLock: () => void;
  onToggleHide: () => void;
  snapToGrid: boolean;
  smartGuidesEnabled: boolean;
  onToggleGridSnap: () => void;
  onToggleSmartGuides: () => void;
  onOpenChromaStudio: () => void;
  onOpenStylesWindow: () => void;
  onOpenCommandPalette: () => void;
  onOpenOnboardingTour: () => void;
  onOpenTutorial: () => void;
  onOpenShortcuts: () => void;
  onOpenExportModal: () => void;
  onLaunchPrototype: () => void;
}

const CANVAS_TOOLS: Array<{
  id: StudioTool;
  label: string;
  key: string;
  Icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'select', label: 'Move / Select', key: 'V', Icon: MousePointer2 },
  { id: 'pan', label: 'Hand Pan', key: 'H', Icon: Hand },
  { id: 'pen', label: 'Vector Pen', key: 'B', Icon: PenTool },
  { id: 'point-edit', label: 'Vector Points', key: 'A', Icon: Spline },
  { id: 'draw', label: 'Pencil Draw', key: 'P', Icon: Pencil },
  { id: 'scale', label: 'Prop. Scale', key: 'U', Icon: Scaling },
  { id: 'eraser', label: 'Layer Eraser', key: 'E', Icon: Eraser },
  { id: 'eyedropper', label: 'Eyedropper', key: 'D', Icon: Pipette },
  { id: 'zoom', label: 'Zoom Tool', key: 'Z', Icon: ZoomIn },
  { id: 'comment', label: 'Comment Pin', key: 'M', Icon: MessageSquarePlus },
  { id: 'proto', label: 'Proto Link', key: 'K', Icon: GitCommitHorizontal },
];

const SHAPES_LIST: Array<{
  type: ShapeType;
  label: string;
  Icon: React.ComponentType<{ className?: string }>;
}> = [
  { type: 'rect', label: 'Rectangle', Icon: Square },
  { type: 'circle', label: 'Circle', Icon: Circle },
  { type: 'triangle', label: 'Triangle', Icon: Triangle },
  { type: 'star', label: 'Star', Icon: Star },
  { type: 'polygon', label: 'Hexagon', Icon: Hexagon },
  { type: 'pill', label: 'Capsule', Icon: RectangleHorizontal },
  { type: 'ring', label: 'Ring', Icon: CircleDot },
  { type: 'line', label: 'Line', Icon: Minus },
  { type: 'arrow', label: 'Arrow', Icon: ArrowRight },
];

const MASK_SHAPES: Array<{
  id: MaskShapeType;
  label: string;
  Icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'circle', label: 'Circle', Icon: Circle },
  { id: 'rounded', label: 'Rounded', Icon: Square },
  { id: 'pill', label: 'Capsule', Icon: RectangleHorizontal },
  { id: 'star', label: 'Star', Icon: Star },
  { id: 'hexagon', label: 'Hexagon', Icon: Hexagon },
  { id: 'triangle', label: 'Triangle', Icon: Triangle },
];

export default function MobileToolsSheet({
  open,
  onClose,
  currentTool,
  onSelectTool,
  onAddArtboard,
  onAddShape,
  onAddText,
  onTriggerImageUpload,
  onTriggerFontUpload,
  selectionCount,
  isMasked,
  onAlign,
  onDistribute,
  onMask,
  onShapeMask,
  onReleaseMask,
  onToggleInvertMask,
  onDuplicate,
  onDelete,
  onGroup,
  onUngroup,
  onMergeLayers,
  onSelectAll,
  onBringForward,
  onSendBackward,
  onToggleLock,
  onToggleHide,
  snapToGrid,
  smartGuidesEnabled,
  onToggleGridSnap,
  onToggleSmartGuides,
  onOpenChromaStudio,
  onOpenStylesWindow,
  onOpenCommandPalette,
  onOpenOnboardingTour,
  onOpenTutorial,
  onOpenShortcuts,
  onOpenExportModal,
  onLaunchPrototype,
}: MobileToolsSheetProps) {
  const [section, setSection] = useState<'tools' | 'insert' | 'arrange' | 'studio'>('tools');

  if (!open) return null;

  return (
    <aside
      aria-label="Mobile Tools & Actions Drawer"
      data-testid="mobile-tools-sheet"
      className="lg:hidden fixed inset-x-0 bottom-14 z-30 h-[72dvh] bg-white/95 dark:bg-[#1C1C1E]/95 backdrop-blur-2xl border-t border-[#D2D2D7] dark:border-[#38383A] rounded-t-3xl shadow-2xl flex flex-col select-none"
    >
      {/* Top Grab Handle & Section Switcher */}
      <div className="px-4 pt-2.5 pb-2.5 border-b border-[#D2D2D7]/80 dark:border-[#38383A] shrink-0 space-y-2.5">
        <div className="flex items-center justify-between">
          <div className="text-[13px] font-semibold text-[#1D1D1F] dark:text-white">
            All Tools, Insert & Actions
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Tools Drawer"
            data-testid="close-mobile-tools-sheet"
            className="h-8 w-8 rounded-lg flex items-center justify-center text-[#86868B] hover:bg-black/5 dark:hover:bg-white/10"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="grid grid-cols-4 p-0.5 rounded-xl bg-[#EDEDF0] dark:bg-[#2C2C2E]">
          {(
            [
              { id: 'tools' as const, label: '11 Tools' },
              { id: 'insert' as const, label: 'Shapes & Text' },
              { id: 'arrange' as const, label: 'Align & Mask' },
              { id: 'studio' as const, label: 'Labs & Help' },
            ]
          ).map((tab) => {
            const active = section === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => setSection(tab.id)}
                className={`h-8 rounded-lg text-[11px] font-medium transition-colors truncate px-1 ${
                  active
                    ? 'bg-white dark:bg-[#48484A] text-[#1D1D1F] dark:text-white shadow-xs'
                    : 'text-[#6E6E73] dark:text-[#98989D]'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Scrollable Sheet Content */}
      <div className="flex-1 overflow-y-auto p-3.5 space-y-4">
        {section === 'tools' && (
          <>
            <div className="space-y-2">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                All 11 Interactive Canvas Tools
              </div>
              <div className="grid grid-cols-3 gap-2">
                {CANVAS_TOOLS.map(({ id, label, key, Icon }) => {
                  const active = currentTool === id;
                  return (
                    <button
                      key={id}
                      type="button"
                      data-testid={`mobile-tool-${id}`}
                      onClick={() => {
                        onSelectTool(id);
                        onClose();
                      }}
                      className={`min-h-[58px] p-2.5 rounded-2xl border flex flex-col items-center justify-center gap-1 transition-all ${
                        active
                          ? 'bg-[#007AFF] border-[#007AFF] text-white shadow-sm'
                          : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-[#D2D2D7]/60 dark:border-[#38383A] text-[#1D1D1F] dark:text-white'
                      }`}
                    >
                      <Icon className="w-4 h-4" />
                      <span className="text-[11px] font-medium truncate max-w-full">{label}</span>
                      <span className="text-[9px] font-mono opacity-75">{key}</span>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="space-y-2 pt-2 border-t border-[#D2D2D7]/70 dark:border-[#38383A]">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                Canvas Snapping & Guides
              </div>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={onToggleSmartGuides}
                  className={`h-11 px-3 rounded-xl border text-[12px] font-medium flex items-center justify-center gap-2 ${
                    smartGuidesEnabled
                      ? 'bg-[#007AFF]/12 border-[#007AFF] text-[#007AFF] dark:text-[#0A84FF]'
                      : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white'
                  }`}
                >
                  <Ruler className="w-4 h-4" />
                  <span>Smart Guides</span>
                </button>
                <button
                  type="button"
                  onClick={onToggleGridSnap}
                  className={`h-11 px-3 rounded-xl border text-[12px] font-medium flex items-center justify-center gap-2 ${
                    snapToGrid
                      ? 'bg-[#007AFF]/12 border-[#007AFF] text-[#007AFF] dark:text-[#0A84FF]'
                      : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white'
                  }`}
                >
                  <Grid className="w-4 h-4" />
                  <span>8pt Grid Snap</span>
                </button>
              </div>
            </div>
          </>
        )}

        {section === 'insert' && (
          <>
            <div className="space-y-2">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                Frames, Text, Media & Custom Fonts
              </div>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => {
                    onAddArtboard();
                    onClose();
                  }}
                  className="h-12 px-3 rounded-xl bg-[#007AFF] text-white text-[12px] font-semibold flex items-center justify-center gap-2"
                >
                  <Layout className="w-4 h-4" />
                  <span>Add Screen Frame</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onAddText();
                    onClose();
                  }}
                  className="h-12 px-3 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center justify-center gap-2"
                >
                  <Type className="w-4 h-4 text-[#007AFF]" />
                  <span>Add Text Layer</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onTriggerImageUpload();
                    onClose();
                  }}
                  className="h-12 px-3 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center justify-center gap-2"
                >
                  <ImageIcon className="w-4 h-4 text-[#34C759]" />
                  <span>Import Image</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onTriggerFontUpload();
                    onClose();
                  }}
                  className="h-12 px-3 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center justify-center gap-2"
                >
                  <Type className="w-4 h-4 text-[#AF52DE]" />
                  <span>Import Font (.otf/.ttf)</span>
                </button>
              </div>
            </div>

            <div className="space-y-2 pt-2 border-t border-[#D2D2D7]/70 dark:border-[#38383A]">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                All 9 Parametric Vector Shapes
              </div>
              <div className="grid grid-cols-3 gap-2">
                {SHAPES_LIST.map(({ type, label, Icon }) => (
                  <button
                    key={type}
                    type="button"
                    onClick={() => {
                      onAddShape(type);
                      onClose();
                    }}
                    className="h-14 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[#1D1D1F] dark:text-white flex flex-col items-center justify-center gap-1 text-[11px] font-medium"
                  >
                    <Icon className="w-4 h-4 text-[#007AFF]" />
                    <span>{label}</span>
                  </button>
                ))}
              </div>
            </div>
          </>
        )}

        {section === 'arrange' && (
          <>
            {/* Layer Selection Actions (Replaces Right-Click on Touch Devices) */}
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                  Selection & Layer Actions
                </span>
                <span className="text-[11px] text-[#007AFF] font-medium">
                  {selectionCount} selected
                </span>
              </div>
              <div className="grid grid-cols-3 gap-2">
                <button
                  type="button"
                  onClick={() => {
                    onSelectAll();
                    onClose();
                  }}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5"
                >
                  <Layers className="w-3.5 h-3.5" />
                  <span>Select All</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount === 0}
                  onClick={() => {
                    onDuplicate();
                    onClose();
                  }}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <Copy className="w-3.5 h-3.5" />
                  <span>Duplicate</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount === 0}
                  onClick={() => {
                    onDelete();
                    onClose();
                  }}
                  className="h-11 rounded-xl bg-[#FF3B30]/12 text-[#FF3B30] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Delete</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount < 2}
                  onClick={() => {
                    onGroup();
                    onClose();
                  }}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <Layers className="w-3.5 h-3.5" />
                  <span>Group</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount === 0}
                  onClick={() => {
                    onUngroup();
                    onClose();
                  }}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <Ungroup className="w-3.5 h-3.5" />
                  <span>Ungroup</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount < 2}
                  onClick={() => {
                    onMergeLayers();
                    onClose();
                  }}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <Combine className="w-3.5 h-3.5" />
                  <span>Merge Layer</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount === 0}
                  onClick={onBringForward}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <ArrowUp className="w-3.5 h-3.5" />
                  <span>Forward</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount === 0}
                  onClick={onSendBackward}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <ArrowDown className="w-3.5 h-3.5" />
                  <span>Backward</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount === 0}
                  onClick={onToggleLock}
                  className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <Lock className="w-3.5 h-3.5" />
                  <span>Lock/Unlock</span>
                </button>
              </div>
            </div>

            {/* 6-Way Auto-Align & Distribute */}
            <div className="space-y-2 pt-2 border-t border-[#D2D2D7]/70 dark:border-[#38383A]">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                Auto-Align & Distribute
              </div>
              <div className="grid grid-cols-3 gap-1.5">
                {(
                  [
                    { dir: 'left' as const, label: 'Left', Icon: AlignStartVertical },
                    { dir: 'center' as const, label: 'Center', Icon: AlignCenterVertical },
                    { dir: 'right' as const, label: 'Right', Icon: AlignEndVertical },
                    { dir: 'top' as const, label: 'Top', Icon: AlignStartHorizontal },
                    { dir: 'middle' as const, label: 'Middle', Icon: AlignCenterHorizontal },
                    { dir: 'bottom' as const, label: 'Bottom', Icon: AlignEndHorizontal },
                  ]
                ).map(({ dir, label, Icon }) => (
                  <button
                    key={dir}
                    type="button"
                    disabled={selectionCount === 0}
                    onClick={() => onAlign(dir)}
                    className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                  >
                    <Icon className="w-3.5 h-3.5 text-[#007AFF]" />
                    <span>{label}</span>
                  </button>
                ))}
              </div>
              <div className="grid grid-cols-2 gap-1.5">
                <button
                  type="button"
                  disabled={selectionCount < 3}
                  onClick={() => onDistribute('horizontal')}
                  className="h-10 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <AlignHorizontalSpaceAround className="w-3.5 h-3.5" />
                  <span>Distribute H</span>
                </button>
                <button
                  type="button"
                  disabled={selectionCount < 3}
                  onClick={() => onDistribute('vertical')}
                  className="h-10 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                >
                  <AlignVerticalSpaceAround className="w-3.5 h-3.5" />
                  <span>Distribute V</span>
                </button>
              </div>
            </div>

            {/* Quick Shape Masks & Layer Clipping */}
            <div className="space-y-2 pt-2 border-t border-[#D2D2D7]/70 dark:border-[#38383A]">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                Masking & Shape Clipping
              </div>
              {isMasked && (
                <div className="grid grid-cols-2 gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      onReleaseMask();
                      onClose();
                    }}
                    className="h-10 rounded-xl bg-[#007AFF] text-white text-[11px] font-semibold flex items-center justify-center gap-1.5"
                  >
                    <RotateCcw className="w-3.5 h-3.5" />
                    <span>Release Mask</span>
                  </button>
                  <button
                    type="button"
                    onClick={onToggleInvertMask}
                    className="h-10 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5"
                  >
                    <Blend className="w-3.5 h-3.5" />
                    <span>Invert Mask</span>
                  </button>
                </div>
              )}
              {selectionCount >= 2 && (
                <button
                  type="button"
                  onClick={() => {
                    onMask('bottom');
                    onClose();
                  }}
                  className="w-full h-10 rounded-xl bg-[#007AFF] text-white text-[11px] font-semibold flex items-center justify-center gap-1.5"
                >
                  <Scissors className="w-3.5 h-3.5" />
                  <span>Mask Selection with Bottom Layer</span>
                </button>
              )}
              <div className="grid grid-cols-3 gap-1.5">
                {MASK_SHAPES.map(({ id, label, Icon }) => (
                  <button
                    key={id}
                    type="button"
                    disabled={selectionCount === 0}
                    onClick={() => {
                      onShapeMask(id);
                      onClose();
                    }}
                    className="h-11 rounded-xl bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[11px] font-medium flex items-center justify-center gap-1.5 disabled:opacity-35"
                  >
                    <Icon className="w-3.5 h-3.5 text-[#007AFF]" />
                    <span>{label}</span>
                  </button>
                ))}
              </div>
            </div>
          </>
        )}

        {section === 'studio' && (
          <div className="space-y-2.5">
            <div className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
              Pro Studio Modules, Preview & Onboarding
            </div>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onLaunchPrototype();
                }}
                className="h-12 px-3 rounded-2xl bg-[#007AFF] text-white text-[12px] font-semibold flex items-center justify-center gap-2"
              >
                <Play className="w-4 h-4 fill-current" />
                <span>Live Preview Player</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenChromaStudio();
                }}
                className="h-12 px-3 rounded-2xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[12px] font-semibold flex items-center justify-center gap-2"
              >
                <Palette className="w-4 h-4 text-[#007AFF]" />
                <span>Chroma Studio</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenStylesWindow();
                }}
                className="h-12 px-3 rounded-2xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[12px] font-medium flex items-center justify-center gap-2"
              >
                <SlidersHorizontal className="w-4 h-4 text-[#007AFF]" />
                <span>Blur & Styles Float</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenExportModal();
                }}
                className="h-12 px-3 rounded-2xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[12px] font-medium flex items-center justify-center gap-2"
              >
                <Download className="w-4 h-4 text-[#007AFF]" />
                <span>Export Assets/.oscln</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenCommandPalette();
                }}
                className="h-12 px-3 rounded-2xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[12px] font-medium flex items-center justify-center gap-2"
              >
                <Command className="w-4 h-4 text-[#86868B]" />
                <span>Command Palette</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenOnboardingTour();
                }}
                className="h-12 px-3 rounded-2xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[12px] font-medium flex items-center justify-center gap-2"
              >
                <Compass className="w-4 h-4 text-[#007AFF]" />
                <span>Onboarding Tour</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenTutorial();
                }}
                className="h-12 px-3 rounded-2xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[12px] font-medium flex items-center justify-center gap-2"
              >
                <GraduationCap className="w-4 h-4 text-[#007AFF]" />
                <span>4-Part Tutorial</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenShortcuts();
                }}
                className="h-12 px-3 rounded-2xl bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/70 dark:border-[#38383A] text-[12px] font-medium flex items-center justify-center gap-2"
              >
                <Keyboard className="w-4 h-4 text-[#86868B]" />
                <span>Shortcuts Guide</span>
              </button>
            </div>

            <Link
              href="/help"
              onClick={onClose}
              className="w-full h-11 rounded-2xl bg-[#007AFF]/12 text-[#007AFF] dark:text-[#0A84FF] text-[12px] font-semibold flex items-center justify-center gap-2"
            >
              <BookOpen className="w-4 h-4" />
              <span>Open Complete User Guide (/help)</span>
            </Link>
          </div>
        )}
      </div>
    </aside>
  );
}
