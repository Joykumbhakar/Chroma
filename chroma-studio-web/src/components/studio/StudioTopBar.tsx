'use client';

import React, { useEffect, useRef, useState } from 'react';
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
  ArrowRight,
  Blend,
  BookOpen,
  GraduationCap,
  Check,
  ChevronDown,
  Circle,
  CircleDot,
  CircleHelp,
  Compass,
  Download,
  Eraser,
  FilePlus,
  FolderOpen,
  GitCommitHorizontal,
  Hand,
  Hexagon,
  History,
  Image as ImageIcon,
  Keyboard,
  Layout,
  MessageSquarePlus,
  Minus,
  Moon,
  MousePointer2,
  Palette,
  PenTool,
  Pencil,
  Pipette,
  Play,
  RectangleHorizontal,
  Redo2,
  RotateCcw,
  Save,
  Scaling,
  Scissors,
  SlidersHorizontal,
  Sparkles,
  Spline,
  Square,
  Star,
  Sun,
  Trash2,
  Triangle,
  Type,
  Undo2,
  ZoomIn,
} from 'lucide-react';
import type {
  AlignDirection,
  AlignTargetMode,
  DistributeAxis,
  MaskShapeType,
  ShapeType,
  StudioTool,
  TemplateId,
} from '@/lib/studio/types';
import { STARTER_TEMPLATES } from '@/lib/studio/uiKitFactory';
import { PWAInstallButton } from '@/components/pwa/PWAInstallButton';

interface StudioTopBarProps {
  projectTitle: string;
  onChangeTitle: (value: string) => void;
  currentTool: StudioTool;
  onSelectTool: (tool: StudioTool) => void;
  onAddArtboard: () => void;
  onAddShape: (shape: ShapeType) => void;
  onAddText: () => void;
  onTriggerImageUpload: () => void;
  selectionCount: number;
  isMasked: boolean;
  maskInverted: boolean;
  activeFrameName: string;
  onAlign: (dir: AlignDirection, targetMode?: AlignTargetMode) => void;
  onDistribute: (axis: DistributeAxis) => void;
  onMask: (source?: 'bottom' | 'top') => void;
  onShapeMask: (shape: MaskShapeType) => void;
  onReleaseMask: () => void;
  onToggleInvertMask: () => void;
  stylesWindowOpen: boolean;
  onToggleStylesWindow: () => void;
  chromaOpen: boolean;
  onOpenChromaStudio: () => void;
  tokensOpen?: boolean;
  onOpenDesignTokens?: () => void;
  onAutoLayout?: (mode: 'row' | 'column' | 'grid-2' | 'grid-3', gapPx: number) => void;
  onRepeatGrid?: (preset: '2x1' | '1x3' | '2x2' | '3x2', gapPx: number) => void;
  onOpenShortcuts: () => void;
  onOpenTutorial: () => void;
  onOpenOnboardingTour: () => void;
  versionCount?: number;
  artboardCount?: number;
  layerCount?: number;
  lastSavedAt?: number | null;
  onForceSave?: () => void;
  onOpenVersionHistory?: () => void;
  canUndo: boolean;
  canRedo: boolean;
  onUndo: () => void;
  onRedo: () => void;
  isDark: boolean;
  onToggleTheme: () => void;
  onLaunchPrototype: () => void;
  onNewProject: () => void;
  onLoadTemplate: (templateId: TemplateId) => void;
  onTriggerOpenProject: () => void;
  onTriggerFontUpload: () => void;
  onOpenExportModal: () => void;
  onExportProject: () => void;
  onExportHtml: () => void;
  onClearWorkspace: () => void;
}

const ALL_CANVAS_TOOLS: Array<{
  id: StudioTool;
  label: string;
  shortcut: string;
  Icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'select', label: 'Move / Select', shortcut: 'V', Icon: MousePointer2 },
  { id: 'pan', label: 'Hand Tool (Pan)', shortcut: 'H', Icon: Hand },
  { id: 'scale', label: 'Proportional Scale', shortcut: 'U', Icon: Scaling },
  { id: 'point-edit', label: 'Vector Points', shortcut: 'A', Icon: Spline },
  { id: 'pen', label: 'Vector Pen', shortcut: 'B', Icon: PenTool },
  { id: 'draw', label: 'Freehand Pencil', shortcut: 'P', Icon: Pencil },
  { id: 'eraser', label: 'Layer Eraser', shortcut: 'E', Icon: Eraser },
  { id: 'eyedropper', label: 'Color Eyedropper', shortcut: 'D', Icon: Pipette },
  { id: 'zoom', label: 'Zoom Tool', shortcut: 'Z', Icon: ZoomIn },
  { id: 'comment', label: 'Comment Pin', shortcut: 'M', Icon: MessageSquarePlus },
  { id: 'proto', label: 'Prototype Link', shortcut: 'K', Icon: GitCommitHorizontal },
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

const EXTRA_SHAPES: Array<{ type: ShapeType; label: string; Icon: React.ComponentType<{ className?: string }> }> = [
  { type: 'rect', label: 'Rectangle (R)', Icon: Square },
  { type: 'circle', label: 'Circle (C)', Icon: Circle },
  { type: 'triangle', label: 'Triangle', Icon: Triangle },
  { type: 'star', label: 'Star', Icon: Star },
  { type: 'polygon', label: 'Hexagon / Polygon', Icon: Hexagon },
  { type: 'pill', label: 'Capsule / Pill', Icon: RectangleHorizontal },
  { type: 'ring', label: 'Ring / Donut', Icon: CircleDot },
  { type: 'line', label: 'Line Segment (L)', Icon: Minus },
  { type: 'arrow', label: 'Arrow Vector', Icon: ArrowRight },
];

export default function StudioTopBar({
  projectTitle,
  onChangeTitle,
  currentTool,
  onSelectTool,
  onAddArtboard,
  onAddShape,
  onAddText,
  onTriggerImageUpload,
  selectionCount,
  isMasked,
  maskInverted,
  activeFrameName,
  onAlign,
  onDistribute,
  onMask,
  onShapeMask,
  onReleaseMask,
  onToggleInvertMask,
  stylesWindowOpen,
  onToggleStylesWindow,
  chromaOpen,
  onOpenChromaStudio,
  tokensOpen = false,
  onOpenDesignTokens,
  onAutoLayout,
  onRepeatGrid,
  onOpenShortcuts,
  onOpenTutorial,
  onOpenOnboardingTour,
  versionCount = 0,
  artboardCount = 2,
  layerCount = 0,
  lastSavedAt = null,
  onForceSave,
  onOpenVersionHistory,
  canUndo,
  canRedo,
  onUndo,
  onRedo,
  isDark,
  onToggleTheme,
  onLaunchPrototype,
  onNewProject,
  onLoadTemplate,
  onTriggerOpenProject,
  onTriggerFontUpload,
  onOpenExportModal,
  onExportProject,
  onExportHtml,
  onClearWorkspace,
}: StudioTopBarProps) {
  const [menuOpen, setMenuOpen] = useState(false);
  const [templatesOpen, setTemplatesOpen] = useState(false);
  const [toolsOpen, setToolsOpen] = useState(false);
  const [shapesOpen, setShapesOpen] = useState(false);
  const [alignOpen, setAlignOpen] = useState(false);
  const [alignTarget, setAlignTarget] = useState<'selection' | 'frame'>('selection');
  const [autoLayoutGap, setAutoLayoutGap] = useState<number>(16);
  const [maskOpen, setMaskOpen] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);
  const toolsRef = useRef<HTMLDivElement>(null);
  const shapesRef = useRef<HTMLDivElement>(null);
  const alignRef = useRef<HTMLDivElement>(null);
  const maskRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleOutside = (e: MouseEvent) => {
      const target = e.target as Node;
      if (menuRef.current && !menuRef.current.contains(target)) {
        setMenuOpen(false);
        setTemplatesOpen(false);
      }
      if (toolsRef.current && !toolsRef.current.contains(target)) {
        setToolsOpen(false);
      }
      if (shapesRef.current && !shapesRef.current.contains(target)) {
        setShapesOpen(false);
      }
      if (alignRef.current && !alignRef.current.contains(target)) {
        setAlignOpen(false);
      }
      if (maskRef.current && !maskRef.current.contains(target)) {
        setMaskOpen(false);
      }
    };
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setMenuOpen(false);
        setTemplatesOpen(false);
        setToolsOpen(false);
        setShapesOpen(false);
        setAlignOpen(false);
        setMaskOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    document.addEventListener('keydown', handleEsc);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      document.removeEventListener('keydown', handleEsc);
    };
  }, []);

  const activeSpecialTool =
    ALL_CANVAS_TOOLS.find(
      (t) => t.id === currentTool && t.id !== 'select' && t.id !== 'pan'
    ) || null;
  const ToolsMenuIcon = activeSpecialTool ? activeSpecialTool.Icon : PenTool;

  const effectiveAlignMode: AlignTargetMode =
    selectionCount >= 2 ? alignTarget : 'frame';

  const toolBtnClass = (active: boolean, isAccent = false) =>
    `h-8 w-8 rounded-lg flex items-center justify-center transition-colors shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#007AFF] ${
      active
        ? isAccent
          ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
          : 'bg-[#1D1D1F] dark:bg-white text-white dark:text-[#1D1D1F]'
        : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white'
    }`;

  return (
    <header className="h-12 w-full bg-white/80 dark:bg-[#1C1C1E]/78 backdrop-blur-2xl backdrop-saturate-150 border-b border-[#D2D2D7]/80 dark:border-[#38383A] px-2 sm:px-3 flex items-center justify-between gap-1.5 sm:gap-2 z-40 shrink-0 select-none">
      {/* Left Zone: App Menu & Document Title */}
      <div className="flex items-center gap-2 min-w-0 shrink-0" ref={menuRef}>
        <div className="relative">
          <button
            type="button"
            onClick={() => {
              setMenuOpen((prev) => !prev);
              setTemplatesOpen(false);
            }}
            aria-label="Project Menu"
            aria-expanded={menuOpen}
            className="h-8 px-2 rounded-lg flex items-center gap-1.5 text-[#1D1D1F] dark:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors whitespace-nowrap shrink-0"
          >
            <span className="w-5 h-5 rounded-md bg-[#007AFF] dark:bg-[#0A84FF] flex items-center justify-center text-white font-bold text-[11px] tracking-tight">
              N
            </span>
            <span className="hidden lg:inline text-[13px] font-semibold tracking-tight">
              NexGen
            </span>
            <ChevronDown className="w-3.5 h-3.5 text-[#86868B]" />
          </button>

          {menuOpen && (
            <div
              role="menu"
              className="absolute left-0 top-10 w-64 mac-glass-menu rounded-xl p-1.5 z-50"
            >
              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onNewProject();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <FilePlus className="w-3.5 h-3.5" /> New Project...
                </span>
                <span className="text-[11px] font-mono opacity-60">⌘N</span>
              </button>

              <button
                type="button"
                role="menuitem"
                onClick={() => setTemplatesOpen((prev) => !prev)}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Sparkles className="w-3.5 h-3.5" /> Starter Templates
                </span>
                <ChevronDown
                  className={`w-3.5 h-3.5 transition-transform ${templatesOpen ? 'rotate-180' : ''}`}
                />
              </button>

              {templatesOpen && (
                <div className="mx-2 my-1 p-1 rounded-lg bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-[#D2D2D7]/70 dark:border-[#38383A] flex flex-col gap-0.5">
                  {STARTER_TEMPLATES.map((tpl) => (
                    <button
                      key={tpl.id}
                      type="button"
                      onClick={() => {
                        onLoadTemplate(tpl.id);
                        setMenuOpen(false);
                        setTemplatesOpen(false);
                      }}
                      className="w-full px-2.5 py-1.5 text-left rounded-md hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors"
                    >
                      <div className="text-[12px] font-medium text-[#1D1D1F] dark:text-white">
                        {tpl.name}
                      </div>
                      <div className="text-[11px] text-[#86868B] line-clamp-1">
                        {tpl.screensCount} {tpl.screensCount === 1 ? 'screen' : 'screens'} · {tpl.description}
                      </div>
                    </button>
                  ))}
                </div>
              )}

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onTriggerOpenProject();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <FolderOpen className="w-3.5 h-3.5" /> Open (.oscln / .json)
                </span>
                <span className="text-[11px] font-mono opacity-60">⌘O</span>
              </button>

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onTriggerFontUpload();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Type className="w-3.5 h-3.5" /> Import Font (.otf / .ttf)
                </span>
              </button>

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onOpenChromaStudio();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Palette className="w-3.5 h-3.5" /> Chroma Gradient Studio
                </span>
                <span className="text-[11px] font-mono opacity-60">⇧C</span>
              </button>

              {onOpenDesignTokens && (
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => {
                    onOpenDesignTokens();
                    setMenuOpen(false);
                  }}
                  className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
                >
                  <span className="flex items-center gap-2">
                    <Sparkles className="w-3.5 h-3.5" /> Design Tokens &amp; WCAG Audit
                  </span>
                  <span className="text-[11px] font-mono opacity-60">⇧T</span>
                </button>
              )}

              {onOpenVersionHistory && (
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => {
                    onOpenVersionHistory();
                    setMenuOpen(false);
                  }}
                  className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
                >
                  <span className="flex items-center gap-2">
                    <History className="w-3.5 h-3.5" /> Version Checkpoints
                  </span>
                  <span className="text-[11px] font-mono opacity-60">⇧S</span>
                </button>
              )}

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onOpenShortcuts();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Keyboard className="w-3.5 h-3.5" /> Keyboard Shortcuts
                </span>
                <span className="text-[11px] font-mono opacity-60">?</span>
              </button>

              <button
                type="button"
                role="menuitem"
                data-testid="menu-open-onboarding-tour"
                onClick={() => {
                  onOpenOnboardingTour();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Compass className="w-3.5 h-3.5" /> Workspace Onboarding Tour
                </span>
                <span className="text-[11px] font-mono opacity-60">Help</span>
              </button>

              <button
                type="button"
                role="menuitem"
                data-testid="menu-open-tutorial"
                onClick={() => {
                  onOpenTutorial();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <GraduationCap className="w-3.5 h-3.5" /> Interactive Tutorial
                </span>
              </button>

              <Link
                href="/help"
                role="menuitem"
                data-testid="menu-open-help-page"
                onClick={() => setMenuOpen(false)}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <BookOpen className="w-3.5 h-3.5" /> User Guide & Help
                </span>
                <span className="text-[11px] font-mono opacity-60">/help</span>
              </Link>

              <Link
                href="/"
                role="menuitem"
                onClick={() => setMenuOpen(false)}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Palette className="w-3.5 h-3.5" /> ChromaStudio Home
                </span>
                <span className="text-[11px] font-mono opacity-60">/</span>
              </Link>

              <div className="h-px bg-[#D2D2D7] dark:bg-[#38383A] my-1.5" />

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onOpenExportModal();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Download className="w-3.5 h-3.5" /> Export Assets / Frame…
                </span>
                <span className="text-[11px] font-mono opacity-60">⇧⌘E</span>
              </button>

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onExportProject();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#1D1D1F] dark:text-white hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Save className="w-3.5 h-3.5" /> Save Project (.oscln)
                </span>
                <span className="text-[11px] font-mono opacity-60">⌘S</span>
              </button>

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onExportHtml();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center justify-between text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF] hover:text-white transition-colors"
              >
                <span className="flex items-center gap-2 font-medium">
                  <Download className="w-3.5 h-3.5" /> Export App (.html)
                </span>
                <span className="text-[11px] font-mono opacity-70">⌘E</span>
              </button>

              <div className="h-px bg-[#D2D2D7] dark:bg-[#38383A] my-1.5" />

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  onClearWorkspace();
                  setMenuOpen(false);
                }}
                className="w-full px-3 py-2 text-left text-[13px] flex items-center gap-2 text-[#FF3B30] dark:text-[#FF453A] hover:bg-[#FF3B30] hover:text-white transition-colors"
              >
                <Trash2 className="w-3.5 h-3.5" /> Clear Workspace
              </button>
            </div>
          )}
        </div>

        <div className="h-4 w-px bg-[#D2D2D7] dark:bg-[#38383A] hidden sm:block" />

        <input
          type="text"
          value={projectTitle}
          onChange={(e) => onChangeTitle(e.target.value)}
          aria-label="Project Name"
          className="hidden sm:block w-24 lg:w-40 h-8 px-2 rounded-lg text-[13px] font-medium bg-transparent text-[#1D1D1F] dark:text-white hover:bg-black/[0.04] dark:hover:bg-white/[0.06] focus:bg-[#F5F5F7] dark:focus:bg-[#2C2C2E] focus:outline-none focus:ring-1 focus:ring-[#007AFF] truncate transition-colors"
        />
      </div>

      {/* Center Zone: Tool Strip */}
      <nav
        aria-label="Canvas Tools"
        className="flex items-center gap-0.5 px-1 py-1 bg-[#F5F5F7] dark:bg-[#2C2C2E]/80 rounded-xl border border-[#D2D2D7]/70 dark:border-[#38383A]/80"
      >
        {/* Primary Navigation Tools: Move (V) + Hand (H) + All Tools Menu */}
        <button
          type="button"
          data-guide-tool="select"
          onClick={() => onSelectTool('select')}
          aria-label="Move / Select Tool (V)"
          title="Move / Select (V)"
          className={toolBtnClass(currentTool === 'select')}
        >
          <MousePointer2 className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="pan"
          onClick={() => onSelectTool('pan')}
          aria-label="Hand Pan Tool (H)"
          title="Hand Tool — Pan Canvas (H or hold Space)"
          className={toolBtnClass(currentTool === 'pan', true)}
        >
          <Hand className="w-4 h-4" />
        </button>

        {/* Unified All-Tools Dropdown (Scale, Vector Points, Pen, Pencil, Eraser, Eyedropper, Zoom, Comment, Proto) */}
        <div className="relative" ref={toolsRef}>
          <button
            type="button"
            data-testid="all-tools-menu-btn"
            data-guide-tool="all-tools"
            onClick={() => {
              setToolsOpen((prev) => !prev);
              setShapesOpen(false);
              setAlignOpen(false);
              setMaskOpen(false);
            }}
            aria-label="All Design Tools Menu"
            aria-expanded={toolsOpen}
            title={
              activeSpecialTool
                ? `${activeSpecialTool.label} (${activeSpecialTool.shortcut}) — Click for all tools`
                : 'All Tools (Scale, Pen, Pencil, Eraser, Eyedropper, Zoom, Comment, Prototype)'
            }
            className={`h-8 px-1.5 rounded-lg flex items-center gap-0.5 transition-colors shrink-0 ${
              activeSpecialTool || toolsOpen
                ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white'
            }`}
          >
            <ToolsMenuIcon className="w-3.5 h-3.5" />
            <ChevronDown className="w-3 h-3" />
          </button>

          {toolsOpen && (
            <div
              role="menu"
              aria-label="All Canvas Tools"
              className="absolute left-0 top-10 w-56 mac-glass-menu rounded-xl p-1.5 z-50 space-y-0.5"
            >
              <div className="px-2 py-1 text-[10px] font-semibold uppercase tracking-wider text-[#86868B]">
                Canvas Tools
              </div>
              {ALL_CANVAS_TOOLS.map(({ id, label, shortcut, Icon }) => {
                const active = currentTool === id;
                return (
                  <button
                    key={id}
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      onSelectTool(id);
                      setToolsOpen(false);
                    }}
                    className={`w-full px-2.5 py-1.5 rounded-lg text-left text-[12px] flex items-center justify-between transition-colors ${
                      active
                        ? 'bg-[#007AFF] text-white font-medium'
                        : 'text-[#1D1D1F] dark:text-white hover:bg-[#0062e2] hover:text-white'
                    }`}
                  >
                    <span className="flex items-center gap-2">
                      <Icon className="w-3.5 h-3.5" />
                      <span>{label}</span>
                    </span>
                    <span className="text-[10px] font-mono opacity-75">{shortcut}</span>
                  </button>
                );
              })}
            </div>
          )}
        </div>

        {/* Direct Quick Tools on Desktop (xl+) */}
        <button
          type="button"
          data-guide-tool="pen"
          onClick={() => onSelectTool('pen')}
          aria-label="Vector Pen Tool (B)"
          title="Vector Pen Tool (B)"
          className={`${toolBtnClass(currentTool === 'pen', true)} hidden xl:flex`}
        >
          <PenTool className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="draw"
          onClick={() => onSelectTool('draw')}
          aria-label="Freehand Pencil Tool (P)"
          title="Freehand Pencil (P)"
          className={`${toolBtnClass(currentTool === 'draw', true)} hidden xl:flex`}
        >
          <Pencil className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="eyedropper"
          onClick={() => onSelectTool('eyedropper')}
          aria-label="Color Eyedropper Tool (D)"
          title="Color Eyedropper (D)"
          className={`${toolBtnClass(currentTool === 'eyedropper', true)} hidden xl:flex`}
        >
          <Pipette className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="eraser"
          onClick={() => onSelectTool('eraser')}
          aria-label="Layer Eraser Tool (E)"
          title="Eraser Tool (E)"
          className={`${toolBtnClass(currentTool === 'eraser', true)} hidden 2xl:flex`}
        >
          <Eraser className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="zoom"
          onClick={() => onSelectTool('zoom')}
          aria-label="Zoom Tool (Z)"
          title="Zoom Tool (Z — Click / ⌥Click)"
          className={`${toolBtnClass(currentTool === 'zoom', true)} hidden 2xl:flex`}
        >
          <ZoomIn className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="proto"
          onClick={() => onSelectTool('proto')}
          aria-label="Prototype Link Mode (K)"
          title="Prototype Links (K)"
          className={`${toolBtnClass(currentTool === 'proto', true)} hidden lg:flex`}
        >
          <GitCommitHorizontal className="w-4 h-4" />
        </button>

        <div className="w-px h-4 bg-[#D2D2D7] dark:bg-[#38383A] mx-0.5 sm:mx-1 shrink-0" />

        <button
          type="button"
          data-guide-tool="artboard"
          onClick={onAddArtboard}
          aria-label="Add Screen Frame (F)"
          title="Add Screen Frame (F)"
          className={`${toolBtnClass(false)} hidden sm:flex`}
        >
          <Layout className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="rect"
          onClick={() => onAddShape('rect')}
          aria-label="Add Rectangle (R)"
          title="Rectangle (R)"
          className={toolBtnClass(false)}
        >
          <Square className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="circle"
          onClick={() => onAddShape('circle')}
          aria-label="Add Circle (C)"
          title="Circle (C)"
          className={`${toolBtnClass(false)} hidden xl:flex`}
        >
          <Circle className="w-4 h-4" />
        </button>

        {/* All Shapes Picker Dropdown */}
        <div className="relative hidden sm:block" ref={shapesRef}>
          <button
            type="button"
            data-guide-tool="more-shapes"
            onClick={() => {
              setShapesOpen((prev) => !prev);
              setToolsOpen(false);
              setAlignOpen(false);
              setMaskOpen(false);
            }}
            aria-label="More Shapes"
            title="More Shapes (Triangle, Star, Polygon, Line, Arrow, Pill, Ring)"
            className="h-8 px-1.5 rounded-lg flex items-center gap-0.5 text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white transition-colors shrink-0"
          >
            <Hexagon className="w-3.5 h-3.5" />
            <ChevronDown className="w-3 h-3" />
          </button>

          {shapesOpen && (
            <div className="absolute left-0 top-10 w-48 mac-glass-menu rounded-xl p-1 z-50">
              {EXTRA_SHAPES.map(({ type, label, Icon }) => (
                <button
                  key={type}
                  type="button"
                  onClick={() => {
                    onAddShape(type);
                    setShapesOpen(false);
                  }}
                  className="w-full px-2.5 py-1.5 rounded-lg text-left text-[12px] flex items-center gap-2 text-[#1D1D1F] dark:text-white hover:bg-[#0062e2] hover:text-white transition-colors"
                >
                  <Icon className="w-3.5 h-3.5" />
                  <span>{label}</span>
                </button>
              ))}
            </div>
          )}
        </div>

        <button
          type="button"
          data-guide-tool="text"
          onClick={onAddText}
          aria-label="Add Text (T)"
          title="Text (T)"
          className={toolBtnClass(false)}
        >
          <Type className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-guide-tool="image"
          onClick={onTriggerImageUpload}
          aria-label="Import Image (I)"
          title="Import Image (I)"
          className={`${toolBtnClass(false)} hidden lg:flex`}
        >
          <ImageIcon className="w-4 h-4" />
        </button>

        <div className="w-px h-4 bg-[#D2D2D7] dark:bg-[#38383A] mx-0.5 sm:mx-1 hidden sm:block shrink-0" />

        {/* Context-Aware Alignment Tool */}
        <div className="relative hidden sm:block" ref={alignRef}>
          <button
            type="button"
            data-guide-tool="align"
            onClick={() => {
              setAlignOpen((prev) => !prev);
              setMaskOpen(false);
              setShapesOpen(false);
            }}
            aria-label="Align Elements Menu"
            aria-expanded={alignOpen}
            title="Auto-Align Elements (Left, Center, Right, Top, Middle, Bottom)"
            className={`h-8 px-1.5 rounded-lg flex items-center gap-0.5 transition-colors shrink-0 ${
              alignOpen
                ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                : selectionCount > 0
                ? 'text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF]/10'
                : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white'
            }`}
          >
            <AlignStartVertical className="w-4 h-4" />
            <ChevronDown className="w-3 h-3" />
          </button>

          {alignOpen && (
            <div
              role="menu"
              aria-label="Context-Aware Alignment Menu"
              className="absolute right-0 sm:left-1/2 sm:-translate-x-1/2 top-10 w-64 mac-glass-menu rounded-2xl p-2.5 z-50 space-y-2.5"
            >
              {/* Context Status Header */}
              <div className="flex items-center justify-between gap-2 px-1">
                <span className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white truncate">
                  {selectionCount === 0
                    ? 'Align Elements'
                    : selectionCount === 1
                    ? `Align to ${activeFrameName || 'Frame'}`
                    : `Align ${selectionCount} Selected`}
                </span>
                <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-md bg-black/[0.06] dark:bg-white/[0.1] text-[#6E6E73] dark:text-[#98989D] shrink-0">
                  {selectionCount === 0
                    ? '0 selected'
                    : selectionCount === 1
                    ? 'Frame'
                    : alignTarget === 'selection'
                    ? 'Selection'
                    : 'Frame'}
                </span>
              </div>

              {/* Target Scope Toggle when 2+ elements are selected */}
              {selectionCount >= 2 && (
                <div className="grid grid-cols-2 p-0.5 rounded-lg bg-black/[0.06] dark:bg-white/[0.08]">
                  <button
                    type="button"
                    onClick={() => setAlignTarget('selection')}
                    className={`h-6 rounded-md text-[11px] font-medium transition-colors ${
                      alignTarget === 'selection'
                        ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                        : 'text-[#6E6E73] dark:text-[#98989D]'
                    }`}
                  >
                    To Selection
                  </button>
                  <button
                    type="button"
                    onClick={() => setAlignTarget('frame')}
                    className={`h-6 rounded-md text-[11px] font-medium transition-colors ${
                      alignTarget === 'frame'
                        ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                        : 'text-[#6E6E73] dark:text-[#98989D]'
                    }`}
                  >
                    To Frame
                  </button>
                </div>
              )}

              {selectionCount === 0 && (
                <p className="px-1 text-[11px] text-[#86868B] dark:text-[#98989D] leading-snug">
                  Select 1 layer to align to the active Screen Frame, or 2+ layers to align to each other.
                </p>
              )}

              {/* Horizontal & Vertical 6-Way Align Grid */}
              <div className="grid grid-cols-3 gap-1">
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
                    role="menuitem"
                    disabled={selectionCount === 0}
                    onClick={() => {
                      onAlign(dir, effectiveAlignMode);
                    }}
                    className="h-12 rounded-xl flex flex-col items-center justify-center gap-1 text-[11px] font-medium text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#0062e2] hover:text-white disabled:opacity-35 disabled:pointer-events-none transition-colors"
                  >
                    <Icon className="w-4 h-4" />
                    <span>{label}</span>
                  </button>
                ))}
              </div>

              {/* Distribute Row (3+ layers) */}
              <div className="pt-1 border-t border-black/10 dark:border-white/10 grid grid-cols-2 gap-1">
                <button
                  type="button"
                  role="menuitem"
                  disabled={selectionCount < 3}
                  onClick={() => onDistribute('horizontal')}
                  className="h-8 px-2 rounded-lg flex items-center justify-center gap-1.5 text-[11px] font-medium text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#0062e2] hover:text-white disabled:opacity-35 disabled:pointer-events-none transition-colors"
                >
                  <AlignHorizontalSpaceAround className="w-3.5 h-3.5" />
                  <span>Distribute H</span>
                </button>
                <button
                  type="button"
                  role="menuitem"
                  disabled={selectionCount < 3}
                  onClick={() => onDistribute('vertical')}
                  className="h-8 px-2 rounded-lg flex items-center justify-center gap-1.5 text-[11px] font-medium text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#0062e2] hover:text-white disabled:opacity-35 disabled:pointer-events-none transition-colors"
                >
                  <AlignVerticalSpaceAround className="w-3.5 h-3.5" />
                  <span>Distribute V</span>
                </button>
              </div>

              {/* Smart Auto-Layout Stack / Grid or Repeat Grid Cloner */}
              {(onAutoLayout || onRepeatGrid) && selectionCount > 0 && (
                <div className="pt-2 border-t border-black/10 dark:border-white/10 space-y-1.5">
                  <div className="flex items-center justify-between px-1">
                    <span className="text-[10px] font-semibold uppercase tracking-wider text-[#86868B] dark:text-[#98989D]">
                      {selectionCount >= 2 ? 'Smart Auto-Layout Pack' : 'Repeat Grid Cloner'}
                    </span>
                    <div className="flex items-center gap-0.5">
                      {[8, 16, 24].map((g) => (
                        <button
                          key={g}
                          type="button"
                          onClick={() => setAutoLayoutGap(g)}
                          className={`px-1.5 py-0.5 rounded text-[9px] font-mono ${
                            autoLayoutGap === g
                              ? 'bg-[#007AFF] text-white'
                              : 'bg-black/[0.05] dark:bg-white/[0.08] text-[#86868B]'
                          }`}
                        >
                          {g}px
                        </button>
                      ))}
                    </div>
                  </div>

                  {selectionCount >= 2 && onAutoLayout ? (
                    <div className="grid grid-cols-2 gap-1">
                      {(
                        [
                          { id: 'row' as const, label: 'Tidy Row' },
                          { id: 'column' as const, label: 'Tidy Stack' },
                          { id: 'grid-2' as const, label: '2-Col Grid' },
                          { id: 'grid-3' as const, label: '3-Col Grid' },
                        ]
                      ).map((m) => (
                        <button
                          key={m.id}
                          type="button"
                          role="menuitem"
                          onClick={() => {
                            onAutoLayout(m.id, autoLayoutGap);
                            setAlignOpen(false);
                          }}
                          className="h-7 px-2 rounded-lg text-[11px] font-medium text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#007AFF] hover:text-white transition-colors"
                        >
                          {m.label}
                        </button>
                      ))}
                    </div>
                  ) : (
                    selectionCount === 1 &&
                    onRepeatGrid && (
                      <div className="grid grid-cols-2 gap-1">
                        {(
                          [
                            { id: '2x1' as const, label: 'Clone 2×1 Row' },
                            { id: '1x3' as const, label: 'Clone 1×3 Stack' },
                            { id: '2x2' as const, label: 'Clone 2×2 Grid' },
                            { id: '3x2' as const, label: 'Clone 3×2 Grid' },
                          ]
                        ).map((p) => (
                          <button
                            key={p.id}
                            type="button"
                            role="menuitem"
                            onClick={() => {
                              onRepeatGrid(p.id, autoLayoutGap);
                              setAlignOpen(false);
                            }}
                            className="h-7 px-2 rounded-lg text-[11px] font-medium text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#007AFF] hover:text-white transition-colors"
                          >
                            {p.label}
                          </button>
                        ))}
                      </div>
                    )
                  )}
                </div>
              )}
            </div>
          )}
        </div>

        {/* Context-Aware Mask Tool */}
        <div className="relative hidden sm:block" ref={maskRef}>
          <button
            type="button"
            data-guide-tool="mask"
            onClick={() => {
              setMaskOpen((prev) => !prev);
              setAlignOpen(false);
              setShapesOpen(false);
            }}
            aria-label="Mask Tool Menu"
            aria-expanded={maskOpen}
            title="Mask Layer / Quick Shape Mask / Release Mask (⌘M)"
            className={`h-8 px-1.5 rounded-lg flex items-center gap-0.5 transition-colors shrink-0 ${
              maskOpen || isMasked
                ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                : selectionCount >= 1
                ? 'text-[#1D1D1F] dark:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08]'
                : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white'
            }`}
          >
            <Blend className="w-4 h-4" />
            <ChevronDown className="w-3 h-3" />
          </button>

          {maskOpen && (
            <div
              role="menu"
              aria-label="Context-Aware Mask Menu"
              className="absolute right-0 sm:left-1/2 sm:-translate-x-1/2 top-10 w-64 mac-glass-menu rounded-2xl p-2.5 z-50 space-y-2"
            >
              <div className="flex items-center justify-between px-1">
                <span className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                  {isMasked
                    ? 'Active Mask Controls'
                    : selectionCount >= 2
                    ? `Mask ${selectionCount} Layers`
                    : selectionCount === 1
                    ? 'Shape Mask Layer'
                    : 'Mask Tool'}
                </span>
                {isMasked && (
                  <span className="text-[10px] font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                    Masked
                  </span>
                )}
              </div>

              {selectionCount === 0 && (
                <p className="px-1 text-[11px] text-[#86868B] dark:text-[#98989D] leading-snug">
                  Select 1 layer for a quick shape mask, or select 2+ layers to clip with a custom shape.
                </p>
              )}

              {/* Active Masked Group Controls */}
              {isMasked && (
                <div className="space-y-1">
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      onReleaseMask();
                      setMaskOpen(false);
                    }}
                    className="w-full px-2.5 py-1.5 rounded-lg text-left text-[12px] font-medium flex items-center justify-between bg-[#007AFF] text-white hover:bg-[#0066D6] transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <RotateCcw className="w-3.5 h-3.5" />
                      <span>Release Mask</span>
                    </span>
                    <span className="text-[10px] font-mono opacity-80">⇧⌘M</span>
                  </button>
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      onToggleInvertMask();
                    }}
                    className="w-full px-2.5 py-1.5 rounded-lg text-left text-[12px] flex items-center justify-between text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#0062e2] hover:text-white transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <Blend className="w-3.5 h-3.5" />
                      <span>Invert Mask Cutout</span>
                    </span>
                    {maskInverted && <Check className="w-3.5 h-3.5" />}
                  </button>
                </div>
              )}

              {/* Multi-Layer Custom Masking */}
              {selectionCount >= 2 && (
                <div className="space-y-1">
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      onMask('bottom');
                      setMaskOpen(false);
                    }}
                    className="w-full px-2.5 py-1.5 rounded-lg text-left text-[12px] font-medium flex items-center justify-between bg-[#007AFF] text-white hover:bg-[#0066D6] transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <Scissors className="w-3.5 h-3.5" />
                      <span>Mask with Bottom Layer</span>
                    </span>
                    <span className="text-[10px] font-mono opacity-80">⌘M</span>
                  </button>
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      onMask('top');
                      setMaskOpen(false);
                    }}
                    className="w-full px-2.5 py-1.5 rounded-lg text-left text-[12px] flex items-center justify-between text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#0062e2] hover:text-white transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <Scissors className="w-3.5 h-3.5" />
                      <span>Mask with Top Layer</span>
                    </span>
                  </button>
                </div>
              )}

              {/* Quick Shape Mask Grid */}
              <div className="pt-1 border-t border-black/10 dark:border-white/10 space-y-1.5">
                <div className="px-1 text-[10px] font-semibold uppercase tracking-wider text-[#86868B] dark:text-[#98989D]">
                  {isMasked ? 'Swap Mask Shape' : 'Quick Shape Mask'}
                </div>
                <div className="grid grid-cols-3 gap-1">
                  {MASK_SHAPES.map(({ id, label, Icon }) => (
                    <button
                      key={id}
                      type="button"
                      role="menuitem"
                      disabled={selectionCount === 0}
                      onClick={() => {
                        onShapeMask(id);
                        setMaskOpen(false);
                      }}
                      className="h-12 rounded-xl flex flex-col items-center justify-center gap-1 text-[11px] font-medium text-[#1D1D1F] dark:text-white bg-black/[0.04] dark:bg-white/[0.06] hover:bg-[#0062e2] hover:text-white disabled:opacity-35 disabled:pointer-events-none transition-colors"
                    >
                      <Icon className="w-4 h-4" />
                      <span>{label}</span>
                    </button>
                  ))}
                </div>
              </div>
            </div>
          )}
        </div>
      </nav>

      {/* Right Zone: Chroma Studio, Design Tokens, Styles Window, History, Theme, Export, Play Prototype */}
      <div className="flex items-center gap-1 sm:gap-1.5 shrink-0">
        <button
          type="button"
          onClick={onOpenChromaStudio}
          data-testid="open-chroma-btn"
          data-guide-tool="chroma"
          aria-label="Open Chroma Gradient Studio (⇧C)"
          aria-pressed={chromaOpen}
          title="Chroma Gradient Studio (⇧C)"
          className={`h-8 px-2 xl:px-2.5 rounded-lg text-[12px] font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0 ${
            chromaOpen
              ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
              : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white'
          }`}
        >
          <Palette className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
          <span className="hidden xl:inline">Chroma</span>
        </button>

        {onOpenDesignTokens && (
          <button
            type="button"
            onClick={onOpenDesignTokens}
            data-testid="open-design-tokens-btn"
            data-guide-tool="tokens"
            aria-label="Open Design Tokens & WCAG Studio (⇧T)"
            aria-pressed={tokensOpen}
            title="Apple HIG Design Tokens, Theme Remapper & WCAG Contrast Audit (⇧T)"
            className={`h-8 px-2 xl:px-2.5 rounded-lg text-[12px] font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0 ${
              tokensOpen
                ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white'
            }`}
          >
            <Sparkles className="w-3.5 h-3.5 text-[#5856D6] dark:text-[#5E5CE6]" />
            <span className="hidden xl:inline">Tokens</span>
          </button>
        )}

        <button
          type="button"
          data-guide-tool="styles"
          onClick={onToggleStylesWindow}
          aria-label="Toggle Floating Styles Window (S)"
          aria-pressed={stylesWindowOpen}
          title="Properties & Styles Window (S)"
          className={`hidden lg:flex h-8 px-2 xl:px-2.5 rounded-lg text-[12px] font-medium items-center gap-1.5 transition-colors whitespace-nowrap shrink-0 ${
            stylesWindowOpen
              ? 'bg-[#007AFF]/15 text-[#007AFF] dark:text-[#0A84FF]'
              : 'text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white'
          }`}
        >
          <SlidersHorizontal className="w-3.5 h-3.5" />
          <span className="hidden xl:inline">Styles</span>
        </button>

        <div className="hidden lg:flex items-center gap-0.5">
          <button
            type="button"
            data-guide-tool="undo"
            onClick={onUndo}
            disabled={!canUndo}
            aria-label="Undo"
            title="Undo (⌘Z)"
            className="h-8 w-8 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white disabled:opacity-30 disabled:pointer-events-none transition-colors"
          >
            <Undo2 className="w-4 h-4" />
          </button>
          <button
            type="button"
            data-guide-tool="redo"
            onClick={onRedo}
            disabled={!canRedo}
            aria-label="Redo"
            title="Redo (⇧⌘Z)"
            className="h-8 w-8 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white disabled:opacity-30 disabled:pointer-events-none transition-colors"
          >
            <Redo2 className="w-4 h-4" />
          </button>
          {onOpenVersionHistory && (
            <button
              type="button"
              data-testid="open-version-history-btn"
              data-guide-tool="version-history"
              onClick={onOpenVersionHistory}
              aria-label="Workspace Version Checkpoints (⇧S)"
              title="Workspace Version Checkpoints (⇧S)"
              className="h-8 px-2 rounded-lg flex items-center gap-1 text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              <History className="w-3.5 h-3.5" />
              {versionCount > 0 && (
                <span className="text-[10px] font-mono tabular-nums font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                  {versionCount}
                </span>
              )}
            </button>
          )}
        </div>

        <button
          type="button"
          onClick={onOpenOnboardingTour}
          data-testid="header-help-tour-btn"
          aria-label="Help & Onboarding Tour"
          title="Help — Toggle Live Hover Guide Tour & Walkthrough"
          className="h-8 px-2 xl:px-2.5 rounded-lg bg-[#007AFF]/10 dark:bg-[#0A84FF]/18 hover:bg-[#007AFF]/18 dark:hover:bg-[#0A84FF]/28 text-[#007AFF] dark:text-[#0A84FF] text-[12px] font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
        >
          <CircleHelp className="w-3.5 h-3.5 shrink-0" />
          <span className="hidden md:inline">Help</span>
        </button>

        <PWAInstallButton
          screens={Array.from({ length: Math.max(1, artboardCount) }, (_, idx) => ({
            elements:
              idx === 0
                ? Array.from({ length: Math.max(0, layerCount) })
                : [],
          }))}
          checkpointCount={versionCount}
          lastSavedAt={lastSavedAt}
          onForceSave={onForceSave}
          onExportBackup={onExportProject}
        />

        <button
          type="button"
          data-guide-tool="theme"
          onClick={onToggleTheme}
          aria-label={isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
          title={isDark ? 'Light Mode' : 'Dark Mode'}
          className="hidden sm:flex h-8 w-8 rounded-lg items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white transition-colors"
        >
          {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
        </button>

        <button
          type="button"
          data-guide-tool="export"
          onClick={onOpenExportModal}
          aria-label="Export Assets"
          title="Export PNG, SVG, JSON, or .oscln (⇧⌘E)"
          className="hidden sm:flex h-8 px-2 xl:px-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[#1D1D1F] dark:text-white text-[12px] font-medium items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
        >
          <Download className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
          <span className="hidden xl:inline">Export</span>
        </button>

        <button
          type="button"
          data-guide-tool="play"
          onClick={onLaunchPrototype}
          aria-label="Play Prototype"
          className="hidden sm:flex h-8 px-2.5 sm:px-3 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] dark:bg-[#0A84FF] dark:hover:bg-[#0071E3] text-white text-[12px] sm:text-[13px] font-semibold items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
        >
          <Play className="w-3.5 h-3.5 fill-current" />
          <span>Play</span>
        </button>
      </div>
    </header>
  );
}
