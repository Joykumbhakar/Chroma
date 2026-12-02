'use client';

import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import {
  ArrowLeft,
  ChevronLeft,
  ChevronRight,
  Eye,
  Maximize2,
  Minus,
  Plus,
  RotateCcw,
  Smartphone,
  X,
} from 'lucide-react';
import type { ExportedScreen } from '@/lib/studio/cssExport';
import type { ProtoTransition } from '@/lib/studio/types';
import { computePreviewFitScale, type PreviewFitMode } from '@/lib/studio/math';

interface PrototypePlayerModalProps {
  open: boolean;
  screens: ExportedScreen[];
  initialScreenId: string;
  onClose: () => void;
}

export default function PrototypePlayerModal({
  open,
  screens,
  initialScreenId,
  onClose,
}: PrototypePlayerModalProps) {
  if (!open || screens.length === 0) return null;
  const startId = screens.some((s) => s.id === initialScreenId)
    ? initialScreenId
    : screens[0]?.id || '';
  return (
    <PrototypePlayerInner
      key={`${startId}-${screens.length}`}
      screens={screens}
      startId={startId}
      onClose={onClose}
    />
  );
}

function PrototypePlayerInner({
  screens,
  startId,
  onClose,
}: {
  screens: ExportedScreen[];
  startId: string;
  onClose: () => void;
}) {
  const [history, setHistory] = useState<string[]>(() => (startId ? [startId] : []));
  const [transition, setTransition] = useState<ProtoTransition>('instant');
  const [showHotspots, setShowHotspots] = useState(false);
  const [fitMode, setFitMode] = useState<PreviewFitMode>('fit');
  const [showFrame, setShowFrame] = useState(true);
  const [zoomMult, setZoomMult] = useState(1);
  const [viewportSize, setViewportSize] = useState(() => ({
    w: typeof window !== 'undefined' ? window.innerWidth : 1200,
    h: typeof window !== 'undefined' ? window.innerHeight : 800,
  }));

  useEffect(() => {
    const updateSize = () =>
      setViewportSize({ w: window.innerWidth, h: window.innerHeight });
    window.addEventListener('resize', updateSize);
    return () => window.removeEventListener('resize', updateSize);
  }, []);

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

  const currentId = history[history.length - 1] || screens[0].id;
  const activeIndex = Math.max(
    0,
    screens.findIndex((s) => s.id === currentId)
  );
  const activeScreen = screens[activeIndex] || screens[0];

  const { scale, displayWidth, displayHeight } = computePreviewFitScale({
    screenWidth: activeScreen.width,
    screenHeight: activeScreen.height,
    viewportWidth: viewportSize.w,
    viewportHeight: viewportSize.h,
    mode: fitMode,
    zoomMultiplier: zoomMult,
    showFrame,
  });

  const navigateTo = (targetId: string, nextTransition: ProtoTransition) => {
    if (!screens.some((s) => s.id === targetId)) return;
    setTransition(nextTransition);
    setHistory((prev) =>
      prev[prev.length - 1] === targetId ? prev : [...prev, targetId]
    );
  };

  const goBack = () => {
    if (history.length <= 1) return;
    setTransition('fade');
    setHistory((prev) => prev.slice(0, -1));
  };

  const restart = () => {
    setTransition('fade');
    setHistory([screens[0].id]);
  };

  const stepScreen = (delta: number) => {
    if (screens.length <= 1) return;
    const nextIdx = (activeIndex + delta + screens.length) % screens.length;
    navigateTo(screens[nextIdx].id, delta > 0 ? 'slide-left' : 'fade');
  };

  const motionVariants = {
    initial:
      transition === 'slide-left'
        ? { opacity: 0.25, x: 40 }
        : transition === 'slide-up'
        ? { opacity: 0.25, y: 40 }
        : transition === 'instant'
        ? { opacity: 1, x: 0, y: 0 }
        : { opacity: 0 },
    animate: { opacity: 1, x: 0, y: 0 },
    exit:
      transition === 'slide-left'
        ? { opacity: 0, x: -24 }
        : transition === 'slide-up'
        ? { opacity: 0, y: -24 }
        : transition === 'instant'
        ? { opacity: 1 }
        : { opacity: 0 },
  };

  const showBezel = showFrame && fitMode !== 'fill';

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Interactive Prototype Player"
      data-testid="prototype-player-modal"
      className="fixed inset-0 z-[90] bg-[#0D0D0F]/95 backdrop-blur-xl flex flex-col items-center justify-between p-2.5 sm:p-5 select-none"
    >
      {/* Top Player Control Bar */}
      <div className="w-full max-w-5xl flex flex-wrap items-center justify-between gap-2 shrink-0">
        <div className="flex items-center gap-1.5 min-w-0">
          <button
            type="button"
            onClick={goBack}
            disabled={history.length <= 1}
            aria-label="Go Back to Previous Screen"
            className="h-9 px-2.5 rounded-xl bg-[#2C2C2E] text-white border border-[#38383A] hover:bg-[#3A3A3C] disabled:opacity-35 disabled:pointer-events-none text-[12px] font-medium flex items-center gap-1.5 shrink-0 transition-colors"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span className="hidden sm:inline">Back</span>
          </button>

          <select
            aria-label="Jump to screen"
            value={activeScreen.id}
            onChange={(e) => navigateTo(e.target.value, 'fade')}
            className="h-9 px-2.5 max-w-[140px] sm:max-w-[240px] rounded-xl bg-[#2C2C2E] text-white border border-[#38383A] text-[12px] font-medium truncate focus:outline-none focus:border-[#0A84FF]"
          >
            {screens.map((screen) => (
              <option key={screen.id} value={screen.id}>
                {screen.name} ({Math.round(screen.width)} × {Math.round(screen.height)})
              </option>
            ))}
          </select>

          {screens.length > 1 && (
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => stepScreen(-1)}
                aria-label="Previous Artboard"
                className="h-9 w-8 rounded-xl bg-[#2C2C2E] text-white border border-[#38383A] hover:bg-[#3A3A3C] flex items-center justify-center"
              >
                <ChevronLeft className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => stepScreen(1)}
                aria-label="Next Artboard"
                className="h-9 w-8 rounded-xl bg-[#2C2C2E] text-white border border-[#38383A] hover:bg-[#3A3A3C] flex items-center justify-center"
              >
                <ChevronRight className="w-3.5 h-3.5" />
              </button>
            </div>
          )}
        </div>

        {/* Viewport Fit Mode & Bezel Controls */}
        <div className="flex items-center gap-1.5 shrink-0">
          <div
            role="group"
            aria-label="Preview Scale Mode"
            className="h-9 p-0.5 rounded-xl bg-[#1C1C1E] border border-[#38383A] flex items-center"
          >
            {(
              [
                { id: 'fit' as const, label: 'Fit' },
                { id: 'fill' as const, label: 'Fill' },
                { id: 'actual' as const, label: '100%' },
              ]
            ).map((opt) => (
              <button
                key={opt.id}
                type="button"
                data-testid={`proto-fit-${opt.id}`}
                onClick={() => {
                  setFitMode(opt.id);
                  setZoomMult(1);
                }}
                className={`h-7 px-2.5 rounded-lg text-[11px] font-medium transition-colors ${
                  fitMode === opt.id
                    ? 'bg-[#0A84FF] text-white'
                    : 'text-[#98989D] hover:text-white'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={() => setShowFrame((prev) => !prev)}
            aria-pressed={showFrame}
            aria-label="Toggle Device Frame Bezel"
            title="Toggle Device Frame"
            className={`hidden sm:flex h-9 px-2.5 rounded-xl border text-[12px] font-medium items-center gap-1.5 transition-colors ${
              showFrame
                ? 'bg-[#2C2C2E] border-[#0A84FF]/60 text-white'
                : 'bg-[#1C1C1E] border-[#38383A] text-[#98989D]'
            }`}
          >
            <Smartphone className="w-3.5 h-3.5" />
            <span className="hidden md:inline">Frame</span>
          </button>

          <button
            type="button"
            onClick={() => setShowHotspots((prev) => !prev)}
            aria-pressed={showHotspots}
            aria-label="Toggle Hotspots"
            className={`h-9 px-2.5 rounded-xl border text-[12px] font-medium flex items-center gap-1.5 transition-colors ${
              showHotspots
                ? 'bg-[#0A84FF] border-[#0A84FF] text-white'
                : 'bg-[#2C2C2E] border-[#38383A] text-[#F5F5F7] hover:bg-[#3A3A3C]'
            }`}
          >
            <Eye className="w-3.5 h-3.5" />
            <span className="hidden md:inline">Hotspots</span>
          </button>

          <button
            type="button"
            onClick={restart}
            aria-label="Restart Prototype"
            className="h-9 px-2.5 rounded-xl bg-[#2C2C2E] text-white border border-[#38383A] hover:bg-[#3A3A3C] text-[12px] font-medium flex items-center gap-1.5 transition-colors"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span className="hidden lg:inline">Restart</span>
          </button>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close Prototype Player"
            className="h-9 w-9 rounded-xl bg-[#2C2C2E] text-white border border-[#38383A] hover:bg-[#3A3A3C] flex items-center justify-center transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Responsive Scrollable / Centered Device Viewport */}
      <div className="flex-1 w-full overflow-auto flex items-center justify-center my-2">
        <div
          className={`relative transition-all duration-150 ${
            showBezel
              ? 'rounded-[36px] border-[6px] border-[#2C2C2E] bg-black shadow-2xl overflow-hidden'
              : 'rounded-2xl shadow-2xl overflow-hidden'
          }`}
          style={{
            width: displayWidth + (showBezel ? 12 : 0),
            height: displayHeight + (showBezel ? 12 : 0),
          }}
        >
          <div
            className={`relative overflow-hidden ${showBezel ? 'rounded-[30px]' : 'rounded-2xl'}`}
            style={{
              width: displayWidth,
              height: displayHeight,
            }}
          >
            <AnimatePresence mode="wait">
              <motion.div
                key={activeScreen.id}
                initial={motionVariants.initial}
                animate={motionVariants.animate}
                exit={motionVariants.exit}
                transition={{
                  duration: transition === 'instant' ? 0 : 0.22,
                  ease: [0.16, 1, 0.3, 1],
                }}
                style={{
                  width: displayWidth,
                  height: displayHeight,
                  backgroundColor: activeScreen.fill,
                }}
                className="relative overflow-hidden"
              >
                <div
                  style={{
                    width: activeScreen.width,
                    height: activeScreen.height,
                    transform: `scale(${scale})`,
                    transformOrigin: 'top left',
                  }}
                  className="relative"
                >
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img
                    src={activeScreen.dataUrl}
                    alt={activeScreen.name}
                    className="w-full h-full object-contain select-none pointer-events-none"
                  />

                  {activeScreen.hotspots.map((hotspot, idx) => (
                    <button
                      key={`${hotspot.targetId}-${idx}`}
                      type="button"
                      onClick={() => navigateTo(hotspot.targetId, hotspot.transition)}
                      aria-label={`Navigate via ${hotspot.label}`}
                      style={{
                        left: hotspot.left,
                        top: hotspot.top,
                        width: hotspot.width,
                        height: hotspot.height,
                      }}
                      className={`absolute rounded-xl cursor-pointer transition-colors focus-visible:outline-2 focus-visible:outline-[#0A84FF] ${
                        showHotspots
                          ? 'bg-[#0A84FF]/24 ring-2 ring-[#0A84FF]'
                          : 'hover:bg-[#0A84FF]/10 active:bg-[#0A84FF]/20'
                      }`}
                    />
                  ))}
                </div>
              </motion.div>
            </AnimatePresence>
          </div>
        </div>
      </div>

      {/* Footer Status & Zoom Bar */}
      <div className="w-full max-w-5xl flex items-center justify-between gap-2 text-[12px] text-[#98989D] shrink-0">
        <div className="flex items-center gap-2 min-w-0 truncate">
          <span className="font-medium text-white truncate" data-testid="proto-active-screen">
            {activeScreen.name}
          </span>
          <span aria-hidden="true">·</span>
          <span className="truncate">
            {activeScreen.hotspots.length}{' '}
            {activeScreen.hotspots.length === 1 ? 'hotspot' : 'hotspots'}
          </span>
        </div>

        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={() => setZoomMult((m) => Math.max(0.5, Number((m - 0.15).toFixed(2))))}
            aria-label="Zoom Out Preview"
            className="h-7 w-7 rounded-lg bg-[#2C2C2E] text-white flex items-center justify-center hover:bg-[#3A3A3C]"
          >
            <Minus className="w-3 h-3" />
          </button>
          <button
            type="button"
            onClick={() => setZoomMult(1)}
            aria-label="Reset Preview Scale"
            className="h-7 px-2 rounded-lg bg-[#2C2C2E] text-white font-mono text-[11px] tabular-nums"
          >
            {Math.round(scale * 100)}%
          </button>
          <button
            type="button"
            onClick={() => setZoomMult((m) => Math.min(2.2, Number((m + 0.15).toFixed(2))))}
            aria-label="Zoom In Preview"
            className="h-7 w-7 rounded-lg bg-[#2C2C2E] text-white flex items-center justify-center hover:bg-[#3A3A3C]"
          >
            <Plus className="w-3 h-3" />
          </button>
          <button
            type="button"
            onClick={() => {
              setFitMode((m) => (m === 'fill' ? 'fit' : 'fill'));
              setZoomMult(1);
            }}
            aria-label="Toggle Full Bleed Preview"
            className="sm:hidden h-7 w-7 rounded-lg bg-[#2C2C2E] text-white flex items-center justify-center"
          >
            <Maximize2 className="w-3 h-3" />
          </button>
        </div>
      </div>
    </div>
  );
}
