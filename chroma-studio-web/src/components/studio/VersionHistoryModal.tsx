'use client';

import React, { useEffect, useMemo, useState } from 'react';
import {
  Clock,
  Download,
  History,
  Plus,
  RotateCcw,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import {
  filterVersionSnapshots,
  formatSnapshotTimestamp,
  type WorkspaceVersionSnapshot,
} from '@/lib/studio/versionHistory';

interface VersionHistoryModalProps {
  open: boolean;
  projectTitle: string;
  artboardCount: number;
  layerCount: number;
  snapshots: WorkspaceVersionSnapshot[];
  onClose: () => void;
  onSaveSnapshot: (name: string, note: string) => void;
  onRestoreSnapshot: (snapshot: WorkspaceVersionSnapshot) => void;
  onDownloadSnapshot: (snapshot: WorkspaceVersionSnapshot) => void;
  onDeleteSnapshot: (id: string) => void;
}

export default function VersionHistoryModal({
  open,
  projectTitle,
  artboardCount,
  layerCount,
  snapshots,
  onClose,
  onSaveSnapshot,
  onRestoreSnapshot,
  onDownloadSnapshot,
  onDeleteSnapshot,
}: VersionHistoryModalProps) {
  const [nameInput, setNameInput] = useState('');
  const [noteInput, setNoteInput] = useState('');
  const [searchQuery, setSearchQuery] = useState('');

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

  const filteredSnapshots = useMemo(
    () => filterVersionSnapshots(snapshots, searchQuery),
    [snapshots, searchQuery]
  );

  if (!open) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const label = nameInput.trim() || `${projectTitle} — v${snapshots.length + 1}.0`;
    onSaveSnapshot(label, noteInput.trim());
    setNameInput('');
    setNoteInput('');
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Workspace Version Checkpoints"
      data-testid="version-history-modal"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 backdrop-blur-md p-3 sm:p-4 select-none"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="w-full max-w-[680px] max-h-[84vh] bg-[#F5F5F7] dark:bg-[#1C1C1E] border border-black/10 dark:border-white/12 rounded-2xl shadow-2xl flex flex-col overflow-hidden text-[#1D1D1F] dark:text-white">
        {/* Header */}
        <header className="px-5 py-3.5 border-b border-black/[0.08] dark:border-white/[0.1] flex items-center justify-between gap-3 shrink-0">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] text-white flex items-center justify-center shrink-0">
              <History className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h2 className="text-[14px] font-semibold tracking-tight truncate">
                Version Checkpoints
              </h2>
              <p className="text-[11px] text-[#6E6E73] dark:text-[#98989D] truncate">
                {projectTitle} · {artboardCount} {artboardCount === 1 ? 'frame' : 'frames'} ·{' '}
                {layerCount} {layerCount === 1 ? 'layer' : 'layers'}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close Version Checkpoints"
            className="h-8 w-8 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.1] transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </header>

        {/* Create New Checkpoint Form */}
        <form
          onSubmit={handleSubmit}
          className="px-5 py-3.5 border-b border-black/[0.08] dark:border-white/[0.1] bg-white/70 dark:bg-[#242426]/80 space-y-2.5 shrink-0"
        >
          <div className="flex flex-col sm:flex-row gap-2">
            <input
              type="text"
              value={nameInput}
              onChange={(e) => setNameInput(e.target.value)}
              data-testid="version-snapshot-name-input"
              placeholder={`Checkpoint name (e.g. ${projectTitle} v${snapshots.length + 1}.0)`}
              aria-label="Checkpoint Name"
              className="flex-1 h-9 px-3 rounded-lg bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
            />
            <button
              type="submit"
              data-testid="save-version-snapshot-btn"
              className="h-9 px-4 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] dark:bg-[#0A84FF] dark:hover:bg-[#0071E3] text-white text-[12px] font-semibold flex items-center justify-center gap-1.5 whitespace-nowrap shrink-0 transition-colors"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Save Snapshot</span>
            </button>
          </div>
          <input
            type="text"
            value={noteInput}
            onChange={(e) => setNoteInput(e.target.value)}
            data-testid="version-snapshot-note-input"
            placeholder="Optional milestone note (e.g. Before dark theme remap, Final client review)..."
            aria-label="Checkpoint Note"
            className="w-full h-8 px-3 rounded-lg bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[11px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
          />
        </form>

        {/* Search + Snapshots List */}
        <div className="flex-1 flex flex-col overflow-hidden">
          {snapshots.length > 0 && (
            <div className="px-5 pt-3 pb-2 flex items-center justify-between gap-3 shrink-0">
              <div className="relative flex-1">
                <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Filter checkpoints by name or note..."
                  aria-label="Filter saved checkpoints"
                  className="w-full h-8 pl-8 pr-3 rounded-lg bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
                />
              </div>
              <span className="text-[11px] font-mono tabular-nums text-[#86868B] shrink-0">
                {filteredSnapshots.length} / {snapshots.length}
              </span>
            </div>
          )}

          <div className="flex-1 studio-scroll px-5 py-2 pb-5">
            {snapshots.length === 0 ? (
              <div className="py-12 text-center space-y-2">
                <Clock className="w-7 h-7 text-[#86868B] mx-auto opacity-70" />
                <p className="text-[13px] font-medium text-[#1D1D1F] dark:text-white">
                  No saved checkpoints yet
                </p>
                <p className="text-[12px] text-[#6E6E73] dark:text-[#98989D] max-w-sm mx-auto">
                  Save named snapshots of your workspace before major layout or theme changes. Restoring always preserves your current Undo stack.
                </p>
              </div>
            ) : filteredSnapshots.length === 0 ? (
              <div className="py-10 text-center text-[12px] text-[#86868B]">
                No checkpoints match &ldquo;{searchQuery}&rdquo;.
              </div>
            ) : (
              <div className="divide-y divide-black/[0.07] dark:divide-white/[0.08] border border-black/[0.08] dark:border-white/[0.1] rounded-xl bg-white dark:bg-[#242426] overflow-hidden">
                {filteredSnapshots.map((snap, index) => (
                  <div
                    key={snap.id}
                    data-testid={`version-snapshot-row-${index}`}
                    className="px-3.5 py-3 flex items-center justify-between gap-3 hover:bg-black/[0.02] dark:hover:bg-white/[0.03] transition-colors"
                  >
                    <div className="min-w-0 flex-1 space-y-0.5">
                      <div className="flex items-center gap-2 min-w-0">
                        <span className="text-[13px] font-semibold text-[#1D1D1F] dark:text-white truncate">
                          {snap.name}
                        </span>
                        <span className="text-[11px] font-mono tabular-nums text-[#86868B] shrink-0">
                          {formatSnapshotTimestamp(snap.createdAt)}
                        </span>
                      </div>
                      <div className="text-[11px] text-[#6E6E73] dark:text-[#98989D] flex items-center gap-2 flex-wrap">
                        <span>{snap.projectTitle}</span>
                        <span aria-hidden="true">·</span>
                        <span className="font-mono tabular-nums">
                          {snap.artboardCount} {snap.artboardCount === 1 ? 'frame' : 'frames'}
                        </span>
                        <span aria-hidden="true">·</span>
                        <span className="font-mono tabular-nums">
                          {snap.layerCount} {snap.layerCount === 1 ? 'layer' : 'layers'}
                        </span>
                        {snap.note && (
                          <>
                            <span aria-hidden="true">·</span>
                            <span className="truncate max-w-[260px] text-[#86868B]">
                              {snap.note}
                            </span>
                          </>
                        )}
                      </div>
                    </div>

                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        data-testid={`restore-snapshot-btn-${index}`}
                        onClick={() => onRestoreSnapshot(snap)}
                        className="h-7 px-2.5 rounded-lg bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF] hover:text-white text-[11px] font-semibold flex items-center gap-1 whitespace-nowrap transition-colors"
                      >
                        <RotateCcw className="w-3 h-3" />
                        <span>Restore</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => onDownloadSnapshot(snap)}
                        aria-label={`Download ${snap.name} JSON`}
                        title="Download Snapshot JSON"
                        className="h-7 w-7 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors"
                      >
                        <Download className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => onDeleteSnapshot(snap.id)}
                        aria-label={`Delete ${snap.name}`}
                        title="Delete Checkpoint"
                        className="h-7 w-7 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#FF3B30] hover:bg-[#FF3B30]/10 transition-colors"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
