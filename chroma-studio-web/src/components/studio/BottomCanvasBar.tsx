'use client';

import React from 'react';
import Link from 'next/link';
import {
  BookOpen,
  Columns3,
  Command,
  Compass,
  GraduationCap,
  Grid,
  Keyboard,
  Layers,
  Map as MapIcon,
  Maximize2,
  Minus,
  PenTool,
  Play,
  Plus,
  Redo2,
  Ruler,
  SlidersHorizontal,
  Undo2,
} from 'lucide-react';
import type { MobilePanel } from '@/lib/studio/types';

interface BottomCanvasBarProps {
  zoomPercent: number;
  snapToGrid: boolean;
  smartGuidesEnabled: boolean;
  layoutGridEnabled?: boolean;
  minimapOpen?: boolean;
  canUndo: boolean;
  canRedo: boolean;
  onUndo: () => void;
  onRedo: () => void;
  onToggleGridSnap: () => void;
  onToggleSmartGuides: () => void;
  onToggleLayoutGrid?: () => void;
  onToggleMinimap?: () => void;
  onZoomIn: () => void;
  onZoomOut: () => void;
  onZoomToFit: () => void;
  onOpenCommandPalette: () => void;
  onOpenShortcuts: () => void;
  onOpenTutorial: () => void;
  onOpenOnboardingTour: () => void;
  onOpenExportModal: () => void;
  onLaunchPrototype: () => void;
  mobilePanel: MobilePanel;
  onSelectMobilePanel: (panel: MobilePanel) => void;
}

export default function BottomCanvasBar({
  zoomPercent,
  snapToGrid,
  smartGuidesEnabled,
  layoutGridEnabled = false,
  minimapOpen = false,
  canUndo,
  canRedo,
  onUndo,
  onRedo,
  onToggleGridSnap,
  onToggleSmartGuides,
  onToggleLayoutGrid,
  onToggleMinimap,
  onZoomIn,
  onZoomOut,
  onZoomToFit,
  onOpenCommandPalette,
  onOpenShortcuts,
  onOpenTutorial,
  onOpenOnboardingTour,
  onLaunchPrototype,
  mobilePanel,
  onSelectMobilePanel,
}: BottomCanvasBarProps) {
  return (
    <>
      {/* Desktop Floating Canvas Controls (lg+) */}
      <div className="hidden lg:flex items-center justify-between pointer-events-none absolute bottom-4 left-4 right-4 z-30">
        <div className="pointer-events-auto flex items-center gap-1.5">
          <button
            type="button"
            data-guide-tool="commands"
            onClick={onOpenCommandPalette}
            aria-label="Open Command Palette"
            title="Command Palette (⌘K)"
            className="h-9 px-3 rounded-xl mac-glass-menu text-[#1D1D1F] dark:text-[#F5F5F7] hover:brightness-98 dark:hover:brightness-110 flex items-center gap-2 text-[12px] font-medium transition-all"
          >
            <Command className="w-3.5 h-3.5 text-[#86868B]" />
            <span>Commands</span>
            <span className="text-[11px] font-mono text-[#86868B]">⌘K</span>
          </button>

          <button
            type="button"
            data-guide-tool="shortcuts"
            onClick={onOpenShortcuts}
            data-testid="open-shortcuts-btn"
            aria-label="Open Keyboard Shortcuts Guide"
            title="Keyboard Shortcuts (?)"
            className="h-9 px-2.5 rounded-xl mac-glass-menu text-[#1D1D1F] dark:text-[#F5F5F7] hover:brightness-98 dark:hover:brightness-110 flex items-center gap-1.5 text-[12px] font-medium transition-all"
          >
            <Keyboard className="w-3.5 h-3.5 text-[#86868B]" />
            <span className="text-[11px] font-mono text-[#86868B]">?</span>
          </button>

          <button
            type="button"
            onClick={onOpenOnboardingTour}
            data-testid="bottom-open-onboarding-btn"
            aria-label="Open Workspace Onboarding Tour"
            title="Workspace Onboarding Tour"
            className="h-9 px-2.5 rounded-xl mac-glass-menu text-[#1D1D1F] dark:text-[#F5F5F7] hover:brightness-98 dark:hover:brightness-110 flex items-center gap-1.5 text-[12px] font-medium transition-all"
          >
            <Compass className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
            <span className="hidden xl:inline">Tour</span>
          </button>

          <button
            type="button"
            onClick={onOpenTutorial}
            data-testid="open-tutorial-btn"
            aria-label="Open Interactive Tutorial"
            title="Interactive Tutorial Walkthrough"
            className="h-9 px-2.5 rounded-xl mac-glass-menu text-[#1D1D1F] dark:text-[#F5F5F7] hover:brightness-98 dark:hover:brightness-110 flex items-center gap-1.5 text-[12px] font-medium transition-all"
          >
            <GraduationCap className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
            <span className="hidden xl:inline">Tutorial</span>
          </button>

          <Link
            href="/help"
            data-testid="open-help-link"
            aria-label="Open Complete User Guide"
            title="Complete User Guide (/help)"
            className="h-9 px-2.5 rounded-xl mac-glass-menu text-[#1D1D1F] dark:text-[#F5F5F7] hover:brightness-98 dark:hover:brightness-110 flex items-center gap-1.5 text-[12px] font-medium transition-all"
          >
            <BookOpen className="w-3.5 h-3.5 text-[#86868B]" />
            <span className="hidden xl:inline">Guide</span>
          </Link>
        </div>

        <div className="pointer-events-auto h-9 px-1.5 rounded-xl mac-glass-menu flex items-center gap-0.5">
          <button
            type="button"
            data-guide-tool="smart-guides"
            onClick={onToggleSmartGuides}
            aria-label="Toggle Smart Guides"
            aria-pressed={smartGuidesEnabled}
            title="Smart Guides (G)"
            className={`h-7 px-2 rounded-lg flex items-center gap-1.5 text-[12px] font-medium transition-colors ${
              smartGuidesEnabled
                ? 'bg-[#007AFF]/12 text-[#007AFF] dark:bg-[#0A84FF]/20 dark:text-[#0A84FF]'
                : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
            }`}
          >
            <Ruler className="w-3.5 h-3.5" />
            <span className="hidden xl:inline">Guides</span>
          </button>

          <button
            type="button"
            data-guide-tool="grid-snap"
            onClick={onToggleGridSnap}
            aria-label="Toggle 8pt Grid Snapping"
            aria-pressed={snapToGrid}
            title="8pt Grid Snap (⇧G)"
            className={`h-7 px-2 rounded-lg flex items-center gap-1.5 text-[12px] font-medium transition-colors ${
              snapToGrid
                ? 'bg-[#007AFF]/12 text-[#007AFF] dark:bg-[#0A84FF]/20 dark:text-[#0A84FF]'
                : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
            }`}
          >
            <Grid className="w-3.5 h-3.5" />
            <span className="hidden xl:inline">8pt Grid</span>
          </button>

          {onToggleLayoutGrid && (
            <button
              type="button"
              data-testid="toggle-layout-grid-btn"
              data-guide-tool="layout-grid"
              onClick={onToggleLayoutGrid}
              aria-label="Toggle Artboard Layout Grid and Safe Areas"
              aria-pressed={layoutGridEnabled}
              title="Artboard Layout Grid & Safe Areas (⇧L)"
              className={`h-7 px-2 rounded-lg flex items-center gap-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors ${
                layoutGridEnabled
                  ? 'bg-[#007AFF]/12 text-[#007AFF] dark:bg-[#0A84FF]/20 dark:text-[#0A84FF]'
                  : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
              }`}
            >
              <Columns3 className="w-3.5 h-3.5" />
              <span className="hidden xl:inline">Layout</span>
            </button>
          )}

          {onToggleMinimap && (
            <button
              type="button"
              data-testid="toggle-minimap-btn"
              data-guide-tool="minimap"
              onClick={onToggleMinimap}
              aria-label="Toggle Canvas Navigator Minimap"
              aria-pressed={minimapOpen}
              title="Canvas Navigator Minimap (⇧M)"
              className={`h-7 px-2 rounded-lg flex items-center gap-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors ${
                minimapOpen
                  ? 'bg-[#007AFF]/12 text-[#007AFF] dark:bg-[#0A84FF]/20 dark:text-[#0A84FF]'
                  : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
              }`}
            >
              <MapIcon className="w-3.5 h-3.5" />
              <span className="hidden xl:inline">Map</span>
            </button>
          )}

          <div className="w-px h-4 bg-[#D2D2D7] dark:bg-[#38383A] mx-1" />

          <button
            type="button"
            onClick={onZoomOut}
            aria-label="Zoom Out"
            title="Zoom Out"
            className="h-7 w-7 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white transition-colors"
          >
            <Minus className="w-3.5 h-3.5" />
          </button>

          <button
            type="button"
            data-guide-tool="zoom-fit"
            onClick={onZoomToFit}
            aria-label="Zoom to Fit"
            title="Zoom to Fit (⇧1)"
            className="h-7 px-2 rounded-lg text-[12px] font-mono tabular-nums font-medium text-[#1D1D1F] dark:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] min-w-[50px] text-center transition-colors"
          >
            {zoomPercent}%
          </button>

          <button
            type="button"
            onClick={onZoomIn}
            aria-label="Zoom In"
            title="Zoom In"
            className="h-7 w-7 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.08] hover:text-[#1D1D1F] dark:hover:text-white transition-colors"
          >
            <Plus className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* Tablet / Mobile Compact History & Zoom Controls Floating Above Bottom Dock */}
      {mobilePanel === 'canvas' && (
        <div className="lg:hidden pointer-events-none fixed bottom-[64px] inset-x-3 z-20 flex items-center justify-between">
          <div className="pointer-events-auto h-8 px-1 rounded-xl mac-glass-menu flex items-center gap-0.5">
            <button
              type="button"
              onClick={onUndo}
              disabled={!canUndo}
              aria-label="Mobile Undo"
              className="h-6 w-7 rounded-lg flex items-center justify-center text-[#1D1D1F] dark:text-white disabled:opacity-30"
            >
              <Undo2 className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              onClick={onRedo}
              disabled={!canRedo}
              aria-label="Mobile Redo"
              className="h-6 w-7 rounded-lg flex items-center justify-center text-[#1D1D1F] dark:text-white disabled:opacity-30"
            >
              <Redo2 className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="pointer-events-auto h-8 px-1 rounded-xl mac-glass-menu flex items-center gap-0.5">
            <button
              type="button"
              onClick={onZoomOut}
              aria-label="Zoom Out"
              className="h-6 w-6 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D]"
            >
              <Minus className="w-3 h-3" />
            </button>
            <button
              type="button"
              onClick={onZoomToFit}
              aria-label="Zoom to Fit"
              className="h-6 px-1.5 rounded-lg text-[11px] font-mono tabular-nums font-medium text-[#1D1D1F] dark:text-white min-w-[42px] text-center"
            >
              {zoomPercent}%
            </button>
            <button
              type="button"
              onClick={onZoomIn}
              aria-label="Zoom In"
              className="h-6 w-6 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D]"
            >
              <Plus className="w-3 h-3" />
            </button>
          </div>
        </div>
      )}

      {/* Mobile & Tablet Bottom Tab Bar (< 1024px) */}
      <nav
        aria-label="Responsive Studio Views"
        className="lg:hidden fixed bottom-0 inset-x-0 h-14 bg-white/86 dark:bg-[#1C1C1E]/86 backdrop-blur-2xl backdrop-saturate-180 border-t border-black/10 dark:border-white/12 grid grid-cols-5 items-center px-1.5 z-40"
      >
        {(
          [
            { id: 'tools' as const, label: 'Tools', Icon: PenTool },
            { id: 'left' as const, label: 'Library', Icon: Layers },
            { id: 'canvas' as const, label: 'Canvas', Icon: Maximize2 },
            { id: 'right' as const, label: 'Inspect', Icon: SlidersHorizontal },
          ]
        ).map(({ id, label, Icon }) => {
          const active = mobilePanel === id;
          return (
            <button
              key={id}
              type="button"
              data-testid={`mobile-dock-${id}`}
              onClick={() => onSelectMobilePanel(active && id !== 'canvas' ? 'canvas' : id)}
              aria-label={`${label} View`}
              aria-current={active ? 'page' : undefined}
              className={`h-11 rounded-xl flex flex-col items-center justify-center gap-0.5 transition-colors ${
                active
                  ? 'text-[#007AFF] dark:text-[#0A84FF]'
                  : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
              }`}
            >
              <Icon className="w-4 h-4" />
              <span className="text-[10px] font-medium">{label}</span>
            </button>
          );
        })}

        <button
          type="button"
          data-testid="mobile-dock-preview"
          onClick={onLaunchPrototype}
          aria-label="Open Live Preview Screen"
          className="h-11 rounded-xl flex flex-col items-center justify-center gap-0.5 text-[#007AFF] dark:text-[#0A84FF] transition-colors"
        >
          <Play className="w-4 h-4 fill-current" />
          <span className="text-[10px] font-semibold">Preview</span>
        </button>
      </nav>
    </>
  );
}
