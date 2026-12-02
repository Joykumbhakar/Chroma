'use client';

import React, { useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { Compass, X } from 'lucide-react';
import {
  computeHoverGuidePosition,
  computeTourProgress,
  getHoverGuideTool,
  type HoverGuideToolEntry,
  type HoverRect,
} from '@/lib/studio/hoverGuideTour';
import HoverGuideStageshow from '@/components/studio/HoverGuideStageshow';

interface HoverGuideTourOverlayProps {
  enabled: boolean;
  isDark?: boolean;
  suppressed: boolean;
  tourHudOpen: boolean;
  onToggleEnabled: () => void;
  onCloseTourHud: () => void;
  onOpenFullWalkthrough: () => void;
}

const CARD_WIDTH = 352;
const CARD_ESTIMATED_HEIGHT = 328;
const HOVER_INTENT_DELAY_MS = 110;

export default function HoverGuideTourOverlay({
  enabled,
  isDark = true,
  suppressed,
  tourHudOpen,
  onToggleEnabled,
  onCloseTourHud,
  onOpenFullWalkthrough,
}: HoverGuideTourOverlayProps) {
  const [activeState, setActiveState] = useState<{
    tool: HoverGuideToolEntry;
    rect: HoverRect;
    viewport: { width: number; height: number };
  } | null>(null);
  const [exploredIds, setExploredIds] = useState<string[]>([]);

  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const currentElRef = useRef<HTMLElement | null>(null);

  useEffect(() => {
    const clearPending = () => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
        timerRef.current = null;
      }
    };

    if (!enabled || suppressed) {
      clearPending();
      currentElRef.current = null;
      const raf = requestAnimationFrame(() => setActiveState(null));
      return () => cancelAnimationFrame(raf);
    }

    const showForElement = (el: HTMLElement) => {
      const toolId = el.getAttribute('data-guide-tool');
      const entry = getHoverGuideTool(toolId);
      if (!entry) return;
      if (el.getAttribute('aria-expanded') === 'true') return;
      const domRect = el.getBoundingClientRect();
      if (domRect.width === 0 || domRect.height === 0) return;

      setActiveState({
        tool: entry,
        rect: {
          left: domRect.left,
          top: domRect.top,
          width: domRect.width,
          height: domRect.height,
        },
        viewport: {
          width: window.innerWidth,
          height: window.innerHeight,
        },
      });
      setExploredIds((prev) => (prev.includes(entry.id) ? prev : [...prev, entry.id]));
    };

    const handlePointerOver = (e: PointerEvent) => {
      if (e.pointerType === 'touch') return;
      const target = e.target as HTMLElement | null;
      const toolEl = target?.closest('[data-guide-tool]') as HTMLElement | null;
      if (!toolEl) return;
      if (toolEl === currentElRef.current) return;

      clearPending();
      currentElRef.current = toolEl;

      // Instant switch if a card is already visible, gentle intent delay for the first hover
      const delay = activeState ? 35 : HOVER_INTENT_DELAY_MS;
      timerRef.current = setTimeout(() => {
        if (currentElRef.current === toolEl) {
          showForElement(toolEl);
        }
      }, delay);
    };

    const handlePointerOut = (e: PointerEvent) => {
      const current = currentElRef.current;
      if (!current) return;
      const related = e.relatedTarget as HTMLElement | null;
      if (related && current.contains(related)) return;

      const nextTool = related?.closest('[data-guide-tool]') as HTMLElement | null;
      if (nextTool) return;

      clearPending();
      currentElRef.current = null;
      setActiveState(null);
    };

    const handleDismiss = () => {
      clearPending();
      currentElRef.current = null;
      setActiveState(null);
    };

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        handleDismiss();
      }
    };

    document.addEventListener('pointerover', handlePointerOver, true);
    document.addEventListener('pointerout', handlePointerOut, true);
    document.addEventListener('pointerdown', handleDismiss, true);
    window.addEventListener('blur', handleDismiss);
    window.addEventListener('keydown', handleKeyDown);

    return () => {
      clearPending();
      document.removeEventListener('pointerover', handlePointerOver, true);
      document.removeEventListener('pointerout', handlePointerOut, true);
      document.removeEventListener('pointerdown', handleDismiss, true);
      window.removeEventListener('blur', handleDismiss);
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [enabled, suppressed, activeState]);

  const progress = useMemo(() => computeTourProgress(exploredIds), [exploredIds]);

  const position = useMemo(() => {
    if (!activeState) return null;
    return computeHoverGuidePosition(
      activeState.rect,
      { width: CARD_WIDTH, height: CARD_ESTIMATED_HEIGHT },
      activeState.viewport,
      12
    );
  }, [activeState]);

  return (
    <>
      {/* Optional Non-Blocking Interactive Tour HUD Bar on Main Screen */}
      <AnimatePresence>
        {tourHudOpen && !suppressed && (
          <motion.div
            key="live-guide-tour-hud"
            data-testid="live-guide-tour-hud"
            initial={{ opacity: 0, y: -10, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: -8, scale: 0.98 }}
            transition={{ duration: 0.16, ease: 'easeOut' }}
            className="fixed top-14 left-1/2 -translate-x-1/2 z-[84] max-w-[94vw] mac-glass-menu rounded-2xl border border-[#007AFF]/30 dark:border-[#0A84FF]/35 px-3 py-1.5 shadow-xl flex items-center gap-2.5 select-none"
          >
            <div className="flex items-center gap-1.5 min-w-0">
              <Compass className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF] shrink-0" />
              <span className="text-[12px] font-semibold text-[#1D1D1F] dark:text-white whitespace-nowrap">
                Interactive Guide Tour
              </span>
              <span className="hidden sm:inline text-[11px] text-[#6E6E73] dark:text-[#98989D] truncate">
                {enabled
                  ? 'Hover any tool on screen to watch its live demo'
                  : 'Hover overlays paused'}
              </span>
            </div>

            <span className="text-[10px] font-mono tabular-nums font-semibold px-1.5 py-0.5 rounded-md bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] shrink-0">
              {progress.explored}/{progress.total}
            </span>

            <button
              type="button"
              data-testid="toggle-hover-guide-btn"
              onClick={onToggleEnabled}
              className={`h-6 px-2 rounded-md text-[11px] font-semibold whitespace-nowrap shrink-0 transition-colors ${
                enabled
                  ? 'bg-[#007AFF] text-white hover:bg-[#0066D6]'
                  : 'bg-black/[0.06] dark:bg-white/[0.1] text-[#1D1D1F] dark:text-white'
              }`}
            >
              {enabled ? 'Hover On' : 'Hover Off'}
            </button>

            <button
              type="button"
              data-testid="open-stageshow-walkthrough-btn"
              onClick={onOpenFullWalkthrough}
              className="h-6 px-2 rounded-md bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[11px] font-medium text-[#1D1D1F] dark:text-white whitespace-nowrap shrink-0 transition-colors"
            >
              4-Step Demo
            </button>

            <button
              type="button"
              onClick={onCloseTourHud}
              aria-label="Close Interactive Guide Tour Bar"
              className="h-6 w-6 rounded-md flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] shrink-0 transition-colors"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Direct On-Screen Hover Guide Tour Spotlight + Anchored Stageshow Overlay Card */}
      <div
        aria-live="polite"
        className="fixed inset-0 pointer-events-none z-[85] overflow-hidden"
      >
        <AnimatePresence>
          {enabled && !suppressed && activeState && position && (
            <React.Fragment key="hover-guide-active-layer">
              {/* Precision Spotlight Ring Around Hovered Tool */}
              <motion.div
                key={`spotlight-${activeState.tool.id}`}
                data-testid="hover-guide-spotlight"
                initial={{ opacity: 0, scale: 0.92 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0, scale: 0.96 }}
                transition={{ duration: 0.14, ease: 'easeOut' }}
                style={{
                  left: activeState.rect.left - 3,
                  top: activeState.rect.top - 3,
                  width: activeState.rect.width + 6,
                  height: activeState.rect.height + 6,
                }}
                className="fixed rounded-[11px] border-2 border-[#007AFF] dark:border-[#0A84FF] shadow-[0_0_0_4px_rgba(10,132,255,0.18)]"
              />

              {/* Direct On-Screen Guide Tour Popover Card with Live Stageshow Stage */}
              <motion.aside
                key="hover-guide-card"
                role="tooltip"
                data-testid="hover-guide-overlay"
                data-guide-active-tool={activeState.tool.id}
                initial={{
                  opacity: 0,
                  y: position.placement === 'bottom' ? -6 : 6,
                  scale: 0.97,
                }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{
                  opacity: 0,
                  y: position.placement === 'bottom' ? -4 : 4,
                  scale: 0.98,
                }}
                transition={{ duration: 0.16, ease: 'easeOut' }}
                style={{
                  left: position.left,
                  top: position.top,
                  width: CARD_WIDTH,
                }}
                className="fixed mac-glass-menu rounded-2xl border border-black/12 dark:border-white/14 shadow-2xl p-3 text-[#1D1D1F] dark:text-white"
              >
                {/* Directional Anchor Caret Pointing Straight at the Hovered Tool */}
                <span
                  aria-hidden="true"
                  style={{ left: position.arrowX - 6 }}
                  className={`absolute w-3 h-3 rotate-45 bg-white/95 dark:bg-[#242426]/95 border-black/12 dark:border-white/14 ${
                    position.placement === 'bottom'
                      ? '-top-[7px] border-l border-t'
                      : '-bottom-[7px] border-r border-b'
                  }`}
                />

                {/* Top Meta Row */}
                <div className="flex items-center justify-between gap-2 mb-1">
                  <div className="flex items-center gap-1.5 min-w-0">
                    <Compass className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF] shrink-0" />
                    <span className="text-[10px] font-semibold uppercase tracking-wider text-[#007AFF] dark:text-[#0A84FF] truncate">
                      Guide Tour · {activeState.tool.category}
                    </span>
                  </div>
                  <div className="flex items-center gap-1.5 shrink-0">
                    {activeState.tool.shortcut && (
                      <kbd className="px-1.5 py-0.5 rounded-md bg-black/[0.06] dark:bg-white/[0.1] border border-black/10 dark:border-white/12 text-[10px] font-mono font-semibold text-[#1D1D1F] dark:text-white">
                        {activeState.tool.shortcut}
                      </kbd>
                    )}
                    <span className="text-[10px] font-mono tabular-nums text-[#86868B]">
                      {progress.explored}/{progress.total}
                    </span>
                  </div>
                </div>

                {/* Tool Name */}
                <div className="text-[13px] font-semibold tracking-tight text-[#1D1D1F] dark:text-white mb-2">
                  {activeState.tool.name}
                </div>

                {/* Live Stageshow Animated Product UI Stage with Cursor Walkthrough */}
                <div className="mb-2.5">
                  <HoverGuideStageshow
                    kind={activeState.tool.demoKind}
                    toolId={activeState.tool.id}
                    isDark={isDark}
                  />
                </div>

                {/* Summary + Pro Tip */}
                <p className="text-[11.5px] leading-snug text-[#3A3A3C] dark:text-[#E5E5EA] mb-1">
                  {activeState.tool.summary}
                </p>
                <p className="text-[10.5px] leading-snug text-[#6E6E73] dark:text-[#98989D]">
                  <span className="font-semibold text-[#007AFF] dark:text-[#0A84FF]">Tip: </span>
                  {activeState.tool.tip}
                </p>

                {/* Subtle Exploration Progress Bar */}
                <div className="mt-2 pt-2 border-t border-black/[0.07] dark:border-white/[0.08] flex items-center justify-between gap-2">
                  <span className="text-[10px] text-[#86868B] whitespace-nowrap">
                    Live Stageshow demo · Click tool to use
                  </span>
                  <div className="flex items-center gap-1.5 min-w-[76px]">
                    <div className="flex-1 h-1 rounded-full bg-black/[0.08] dark:bg-white/[0.1] overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#007AFF] dark:bg-[#0A84FF] transition-all duration-300"
                        style={{ width: `${Math.max(8, progress.percent)}%` }}
                      />
                    </div>
                    <span className="text-[9.5px] font-mono tabular-nums text-[#86868B]">
                      {progress.percent}%
                    </span>
                  </div>
                </div>
              </motion.aside>
            </React.Fragment>
          )}
        </AnimatePresence>
      </div>
    </>
  );
}

