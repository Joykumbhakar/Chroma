'use client';

import React, { useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { Search } from 'lucide-react';

export interface PaletteCommand {
  id: string;
  label: string;
  section: string;
  shortcut?: string;
  destructive?: boolean;
  action: () => void;
}

interface CommandPaletteModalProps {
  open: boolean;
  onClose: () => void;
  commands: PaletteCommand[];
}

export default function CommandPaletteModal({
  open,
  onClose,
  commands,
}: CommandPaletteModalProps) {
  return (
    <AnimatePresence>
      {open && <CommandPaletteInner onClose={onClose} commands={commands} />}
    </AnimatePresence>
  );
}

function CommandPaletteInner({
  onClose,
  commands,
}: Omit<CommandPaletteModalProps, 'open'>) {
  const [query, setQuery] = useState('');
  const [activeIndex, setActiveIndex] = useState(0);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    const raf = requestAnimationFrame(() => inputRef.current?.focus());
    return () => cancelAnimationFrame(raf);
  }, []);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return commands;
    return commands.filter(
      (cmd) =>
        cmd.label.toLowerCase().includes(q) ||
        cmd.section.toLowerCase().includes(q)
    );
  }, [commands, query]);

  const safeActiveIndex = filtered.length ? Math.min(activeIndex, filtered.length - 1) : 0;

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Escape') {
      e.preventDefault();
      onClose();
    } else if (e.key === 'ArrowDown') {
      e.preventDefault();
      setActiveIndex((prev) => (filtered.length ? (prev + 1) % filtered.length : 0));
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setActiveIndex((prev) =>
        filtered.length ? (prev - 1 + filtered.length) % filtered.length : 0
      );
    } else if (e.key === 'Enter' && filtered[safeActiveIndex]) {
      e.preventDefault();
      filtered[safeActiveIndex].action();
      onClose();
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center pt-[14vh] px-4 bg-black/35 backdrop-blur-[2px]"
      onMouseDown={onClose}
    >
      <motion.div
        role="dialog"
        aria-modal="true"
        aria-label="Command Palette"
        initial={{ opacity: 0, scale: 0.97, y: -8 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        exit={{ opacity: 0, scale: 0.97, y: -8 }}
        transition={{ duration: 0.14, ease: [0.16, 1, 0.3, 1] }}
        onMouseDown={(e) => e.stopPropagation()}
        onKeyDown={handleKeyDown}
        className="w-full max-w-lg mac-glass-window rounded-2xl overflow-hidden"
      >
        <div className="flex items-center gap-2.5 px-4 py-3 mac-glass-toolbar">
          <Search className="w-4 h-4 text-[#86868B] shrink-0" />
          <input
            ref={inputRef}
            type="text"
            value={query}
            onChange={(e) => {
              setQuery(e.target.value);
              setActiveIndex(0);
            }}
            placeholder="Search commands, add shapes, export..."
            aria-label="Search commands"
            className="flex-1 bg-transparent text-[14px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none"
          />
          <span className="text-[11px] font-mono text-[#86868B]">ESC</span>
        </div>

            <div className="max-h-72 studio-scroll p-1.5">
              {filtered.length === 0 ? (
                <div className="py-8 text-center text-[13px] text-[#86868B]">
                  No matching commands for &ldquo;{query}&rdquo;
                </div>
              ) : (
                filtered.map((cmd, idx) => {
                  const selected = idx === safeActiveIndex;
                  const showSection =
                    !query.trim() && (idx === 0 || filtered[idx - 1].section !== cmd.section);
                  return (
                    <React.Fragment key={cmd.id}>
                      {showSection && (
                        <div className="px-2.5 pt-2 pb-1 text-[11px] font-medium text-[#86868B]">
                          {cmd.section}
                        </div>
                      )}
                      <button
                        type="button"
                        onMouseEnter={() => setActiveIndex(idx)}
                        onClick={() => {
                          cmd.action();
                          onClose();
                        }}
                        className={`w-full px-3 py-2 rounded-lg text-[13px] flex items-center justify-between transition-colors ${
                          selected
                            ? cmd.destructive
                              ? 'bg-[#FF3B30] text-white'
                              : 'bg-[#007AFF] text-white'
                            : cmd.destructive
                            ? 'text-[#FF3B30] dark:text-[#FF453A]'
                            : 'text-[#1D1D1F] dark:text-white'
                        }`}
                      >
                        <span>{cmd.label}</span>
                        {cmd.shortcut && (
                          <span className="text-[11px] font-mono opacity-70">{cmd.shortcut}</span>
                        )}
                      </button>
                    </React.Fragment>
                  );
                })
              )}
            </div>
      </motion.div>
    </div>
  );
}
