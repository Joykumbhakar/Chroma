'use client';

import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Keyboard, Search, X } from 'lucide-react';
import { ALL_SHORTCUT_GROUPS, filterShortcutGroups } from '@/lib/studio/shortcuts';

interface KeyboardShortcutsModalProps {
  open: boolean;
  initialScope?: 'all' | 'design' | 'chroma';
  onClose: () => void;
}

export default function KeyboardShortcutsModal({
  open,
  initialScope = 'all',
  onClose,
}: KeyboardShortcutsModalProps) {
  const [query, setQuery] = useState('');
  const [scope, setScope] = useState<'all' | 'design' | 'chroma'>(initialScope);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!open) return;
    const timer = window.setTimeout(() => {
      setScope(initialScope);
      setQuery('');
      inputRef.current?.focus();
    }, 10);
    return () => window.clearTimeout(timer);
  }, [open, initialScope]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown, true);
    return () => window.removeEventListener('keydown', onKeyDown, true);
  }, [open, onClose]);

  const filteredGroups = useMemo(
    () => filterShortcutGroups(ALL_SHORTCUT_GROUPS, query, scope),
    [query, scope]
  );

  if (!open) return null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Keyboard Shortcuts"
      data-testid="keyboard-shortcuts-modal"
      className="fixed inset-0 z-[80] flex items-center justify-center p-3 sm:p-6 bg-black/40 dark:bg-black/60 backdrop-blur-xs"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="w-full max-w-[820px] max-h-[85vh] mac-glass-window rounded-2xl overflow-hidden flex flex-col text-[#1D1D1F] dark:text-[#F5F5F7]">
        {/* Header */}
        <div className="mac-glass-toolbar px-4 sm:px-5 py-3.5 flex items-center justify-between gap-3 shrink-0">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-xl bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] flex items-center justify-center shrink-0">
              <Keyboard className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h2 className="text-[15px] font-semibold tracking-tight truncate">
                Keyboard Shortcuts
              </h2>
              <p className="text-[11px] text-[#6E6E73] dark:text-[#98989D] truncate">
                Power-user shortcuts for NexGen Canvas and Chroma Gradient Studio
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close Keyboard Shortcuts"
            className="h-8 w-8 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.1] hover:text-[#1D1D1F] dark:hover:text-white transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Search & Scope Tabs */}
        <div className="px-4 sm:px-5 py-3 border-b border-black/[0.08] dark:border-white/[0.1] flex flex-col sm:flex-row items-stretch sm:items-center gap-2.5 shrink-0">
          <div className="relative flex-1">
            <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              ref={inputRef}
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search shortcuts (e.g. Chroma, Nudge, Align, Mask)…"
              aria-label="Search keyboard shortcuts"
              className="w-full h-9 pl-9 pr-8 rounded-xl bg-black/[0.04] dark:bg-white/[0.07] border border-black/[0.08] dark:border-white/[0.12] text-[13px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF] dark:focus:border-[#0A84FF] transition-colors"
            />
            {query && (
              <button
                type="button"
                onClick={() => setQuery('')}
                aria-label="Clear shortcut search"
                className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          <div
            role="tablist"
            aria-label="Shortcut Scope"
            className="grid grid-cols-3 p-0.5 rounded-xl bg-black/[0.05] dark:bg-white/[0.08] shrink-0"
          >
            {(
              [
                { id: 'all' as const, label: 'All' },
                { id: 'design' as const, label: 'Design Canvas' },
                { id: 'chroma' as const, label: 'Chroma Studio' },
              ]
            ).map((tab) => (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={scope === tab.id}
                onClick={() => setScope(tab.id)}
                className={`h-8 px-3 rounded-lg text-[12px] font-medium transition-colors whitespace-nowrap ${
                  scope === tab.id
                    ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                    : 'text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        {/* Shortcut Groups Grid */}
        <div className="flex-1 studio-scroll p-4 sm:p-5">
          {filteredGroups.length === 0 ? (
            <div className="py-12 text-center">
              <p className="text-[13px] font-medium text-[#1D1D1F] dark:text-white">
                No shortcuts matched &ldquo;{query}&rdquo;
              </p>
              <p className="text-[12px] text-[#86868B] mt-1">
                Try searching for align, nudge, mask, zoom, chroma, or export.
              </p>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {filteredGroups.map((group) => (
                <section
                  key={group.id}
                  className="rounded-2xl bg-white/55 dark:bg-white/[0.04] border border-black/[0.07] dark:border-white/[0.09] p-3.5"
                >
                  <div className="flex items-center justify-between gap-2 pb-2 mb-2 border-b border-black/[0.07] dark:border-white/[0.08]">
                    <h3 className="text-[11px] font-semibold uppercase tracking-wider text-[#6E6E73] dark:text-[#98989D]">
                      {group.title}
                    </h3>
                    <span className="text-[10px] font-medium text-[#86868B]">
                      {group.scope === 'chroma' ? 'Chroma' : 'Canvas'}
                    </span>
                  </div>
                  <div className="space-y-1.5">
                    {group.items.map((item) => (
                      <div
                        key={item.id}
                        className="flex items-center justify-between gap-3 py-1"
                      >
                        <span className="text-[12px] text-[#1D1D1F] dark:text-[#EBEBF5] leading-snug">
                          {item.label}
                        </span>
                        <div className="flex items-center gap-1 shrink-0">
                          {item.keys.map((k, idx) => (
                            <kbd
                              key={`${item.id}-${idx}`}
                              className="min-w-[24px] h-6 px-1.5 rounded-md inline-flex items-center justify-center bg-white/90 dark:bg-white/[0.11] border border-black/[0.12] dark:border-white/[0.16] shadow-[0_1px_0_rgba(0,0,0,0.08)] font-mono text-[11px] font-semibold text-[#1D1D1F] dark:text-white"
                            >
                              {k}
                            </kbd>
                          ))}
                        </div>
                      </div>
                    ))}
                  </div>
                </section>
              ))}
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="px-4 sm:px-5 py-2.5 border-t border-black/[0.08] dark:border-white/[0.1] flex items-center justify-between text-[11px] text-[#6E6E73] dark:text-[#98989D] shrink-0">
          <span>
            Press <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">?</kbd> or{' '}
            <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">⌘/</kbd> anytime to toggle
          </span>
          <span>
            Windows / Linux: use <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">Ctrl</kbd> for ⌘
          </span>
        </div>
      </div>
    </div>
  );
}
