'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  Check,
  ExternalLink,
  Play,
  Sparkles,
  X,
} from 'lucide-react';
import {
  TUTORIAL_CHAPTERS,
  type TutorialTryAction,
} from '@/lib/studio/guideData';
import { StudioTutorialDemoSwitch } from '@/components/help/StudioStageshowDemos';

interface TutorialModalProps {
  open: boolean;
  isDark: boolean;
  onClose: () => void;
  onTryAction: (action: TutorialTryAction) => void;
}

export default function TutorialModal({
  open,
  isDark,
  onClose,
  onTryAction,
}: TutorialModalProps) {
  const [stepIdx, setStepIdx] = useState(0);
  const [visited, setVisited] = useState<number[]>([0]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onClose();
      } else if (e.key === 'ArrowRight') {
        setStepIdx((prev) => {
          const next = Math.min(TUTORIAL_CHAPTERS.length - 1, prev + 1);
          setVisited((v) => (v.includes(next) ? v : [...v, next]));
          return next;
        });
      } else if (e.key === 'ArrowLeft') {
        setStepIdx((prev) => Math.max(0, prev - 1));
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const chapter = TUTORIAL_CHAPTERS[stepIdx] ?? TUTORIAL_CHAPTERS[0];
  const isFirst = stepIdx === 0;
  const isLast = stepIdx === TUTORIAL_CHAPTERS.length - 1;

  const goTo = (idx: number) => {
    setStepIdx(idx);
    setVisited((v) => (v.includes(idx) ? v : [...v, idx]));
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Interactive Tutorial"
      data-testid="tutorial-modal"
      className="fixed inset-0 z-[95] flex items-center justify-center p-3 sm:p-6 bg-black/45 dark:bg-black/65"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="w-full max-w-4xl max-h-[90vh] flex flex-col rounded-[22px] mac-glass-window overflow-hidden shadow-2xl border border-black/10 dark:border-white/15">
        {/* macOS Header Bar */}
        <div className="shrink-0 px-5 py-3.5 border-b border-black/[0.08] dark:border-white/[0.1] flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-xl bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] flex items-center justify-center shrink-0">
              <Sparkles className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h2 className="text-[15px] font-semibold tracking-tight text-[#1D1D1F] dark:text-white truncate">
                Interactive Studio Tutorial
              </h2>
              <p className="text-[12px] text-[#86868B] dark:text-[#98989D] truncate">
                Step {stepIdx + 1} of {TUTORIAL_CHAPTERS.length} · Live animated walkthroughs
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <Link
              href="/help"
              data-testid="tutorial-open-help-link"
              className="h-8 px-3 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center gap-1.5 transition-colors"
            >
              <BookOpen className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
              <span className="hidden sm:inline">Full Guide</span>
              <ExternalLink className="w-3 h-3 opacity-60" />
            </Link>

            <button
              type="button"
              onClick={onClose}
              aria-label="Close Tutorial"
              className="w-8 h-8 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Chapter Segmented Tabs */}
        <div className="shrink-0 px-5 pt-3 pb-2.5 border-b border-black/[0.06] dark:border-white/[0.08] flex items-center gap-1.5 overflow-x-auto no-scrollbar">
          {TUTORIAL_CHAPTERS.map((item, idx) => {
            const active = idx === stepIdx;
            const seen = visited.includes(idx) && !active;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => goTo(idx)}
                data-testid={`tutorial-step-${idx + 1}`}
                className={`h-8 px-3 rounded-lg text-[12px] font-medium flex items-center gap-1.5 whitespace-nowrap transition-all ${
                  active
                    ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white shadow-xs'
                    : 'bg-black/[0.04] dark:bg-white/[0.06] text-[#1D1D1F] dark:text-[#E5E5EA] hover:bg-black/[0.08] dark:hover:bg-white/[0.1]'
                }`}
              >
                <span className="font-mono text-[10px] opacity-75">{item.number}</span>
                <span>{item.shortTitle}</span>
                {seen && <Check className="w-3 h-3 text-[#34C759]" />}
              </button>
            );
          })}
        </div>

        {/* Body: Stageshow Live Demo + Step-by-Step Instructions */}
        <div className="flex-1 overflow-y-auto p-5 space-y-5">
          <div className="space-y-1">
            <h3 className="text-[18px] font-semibold tracking-tight text-[#1D1D1F] dark:text-white">
              {chapter.title}
            </h3>
            <p className="text-[13px] text-[#6E6E73] dark:text-[#98989D]">
              {chapter.tagline}
            </p>
          </div>

          <StudioTutorialDemoSwitch
            key={chapter.id}
            demoId={chapter.demoId}
            isDark={isDark}
          />

          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            {chapter.steps.map((step, i) => (
              <div
                key={step.title}
                className="p-3.5 rounded-2xl bg-black/[0.03] dark:bg-white/[0.04] border border-black/[0.06] dark:border-white/[0.08] flex flex-col gap-2"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[11px] font-mono font-semibold text-[#007AFF] dark:text-[#0A84FF]">
                    0{i + 1}
                  </span>
                  {step.keys && step.keys.length > 0 && (
                    <div className="flex items-center gap-1">
                      {step.keys.map((k) => (
                        <kbd
                          key={k}
                          className="min-w-[20px] h-5 px-1.5 rounded-md bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#48484A] text-[10px] font-mono font-medium text-[#1D1D1F] dark:text-[#F5F5F7] inline-flex items-center justify-center shadow-[0_1px_0_rgba(0,0,0,0.06)]"
                        >
                          {k}
                        </kbd>
                      ))}
                    </div>
                  )}
                </div>
                <div className="text-[13px] font-semibold text-[#1D1D1F] dark:text-white">
                  {step.title}
                </div>
                <p className="text-[12px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                  {step.detail}
                </p>
              </div>
            ))}
          </div>
        </div>

        {/* Footer Controls */}
        <div className="shrink-0 px-5 py-3.5 border-t border-black/[0.08] dark:border-white/[0.1] flex flex-wrap items-center justify-between gap-3 bg-white/40 dark:bg-[#1C1C1E]/40">
          <button
            type="button"
            onClick={() => {
              onTryAction(chapter.tryAction);
              onClose();
            }}
            data-testid="tutorial-try-action"
            className="h-9 px-3.5 rounded-xl bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF]/18 dark:hover:bg-[#0A84FF]/28 text-[13px] font-medium flex items-center gap-1.5 transition-colors"
          >
            <Play className="w-3.5 h-3.5" />
            <span>{chapter.tryLabel}</span>
          </button>

          <div className="flex items-center gap-2 ml-auto">
            <button
              type="button"
              disabled={isFirst}
              onClick={() => goTo(Math.max(0, stepIdx - 1))}
              className="h-9 px-3.5 rounded-xl bg-black/[0.05] dark:bg-white/[0.08] text-[#1D1D1F] dark:text-white text-[13px] font-medium flex items-center gap-1.5 disabled:opacity-40 hover:bg-black/[0.09] dark:hover:bg-white/[0.13] transition-colors"
            >
              <ArrowLeft className="w-3.5 h-3.5" />
              <span>Previous</span>
            </button>

            {isLast ? (
              <button
                type="button"
                onClick={onClose}
                className="h-9 px-4 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] text-white text-[13px] font-medium hover:brightness-105 transition-all"
              >
                Start Designing
              </button>
            ) : (
              <button
                type="button"
                onClick={() => goTo(Math.min(TUTORIAL_CHAPTERS.length - 1, stepIdx + 1))}
                className="h-9 px-4 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] text-white text-[13px] font-medium flex items-center gap-1.5 hover:brightness-105 transition-all"
              >
                <span>Next Step</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
