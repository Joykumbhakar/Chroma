'use client';

import React, { useState } from 'react';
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
  ArrowDownToLine,
  ArrowUp,
  ArrowUpToLine,
  Blend,
  Check,
  ChevronRight,
  Circle,
  Clipboard,
  Combine,
  Copy,
  Download,
  EyeOff,
  FileCode2,
  FileJson,
  FlipHorizontal2,
  FlipVertical2,
  Group as GroupIcon,
  Hexagon,
  Image as ImageIcon,
  Layers,
  Link2,
  Lock,
  MousePointerClick,
  Package,
  Paintbrush,
  Pipette,
  RectangleHorizontal,
  RotateCcw,
  Scissors,
  Sliders,
  Sparkles,
  Square,
  Star,
  Trash2,
  Triangle,
  Ungroup,
  Unlock,
  Unlink,
} from 'lucide-react';
import type {
  AlignDirection,
  ArtboardSummary,
  ContextMenuState,
  DistributeAxis,
  ExportFormat,
  MaskShapeType,
  ProtoTransition,
} from '@/lib/studio/types';

interface ContextMenuProps {
  menu: ContextMenuState;
  hasClipboard: boolean;
  hasCopiedStyle?: boolean;
  artboards: ArtboardSummary[];
  onClose: () => void;
  onCopy: () => void;
  onPaste: (canvasX: number, canvasY: number) => void;
  onCopyStyle?: () => void;
  onPasteStyle?: () => void;
  onSelectSameFill?: () => void;
  onDuplicate: () => void;
  onBringForward: () => void;
  onBringToFront: () => void;
  onSendBackward: () => void;
  onSendToBack: () => void;
  onMergeLayers: () => void;
  onGroup: () => void;
  onUngroup: () => void;
  onMask: (source?: 'bottom' | 'top') => void;
  onShapeMask: (shape: MaskShapeType) => void;
  onReleaseMask: () => void;
  onSelectAll: () => void;
  onToggleLock: () => void;
  onHideSelection: () => void;
  onFlip: (axis: 'x' | 'y') => void;
  onAlign: (dir: AlignDirection) => void;
  onDistribute: (axis: DistributeAxis) => void;
  onConnectTo: (targetId: string, transition: ProtoTransition) => void;
  onStartPickProtoTarget: () => void;
  onOpenStylesWindow: () => void;
  onExportSelection: () => void;
  onQuickExport: (format: ExportFormat) => void;
  onDelete: () => void;
}

type SubmenuId = 'mask' | 'connect' | 'arrange' | 'transform' | 'export' | null;

export default function ContextMenu({
  menu,
  hasClipboard,
  hasCopiedStyle = false,
  artboards,
  onClose,
  onCopy,
  onPaste,
  onCopyStyle,
  onPasteStyle,
  onSelectSameFill,
  onDuplicate,
  onBringForward,
  onBringToFront,
  onSendBackward,
  onSendToBack,
  onMergeLayers,
  onGroup,
  onUngroup,
  onMask,
  onShapeMask,
  onReleaseMask,
  onSelectAll,
  onToggleLock,
  onHideSelection,
  onFlip,
  onAlign,
  onDistribute,
  onConnectTo,
  onStartPickProtoTarget,
  onOpenStylesWindow,
  onExportSelection,
  onQuickExport,
  onDelete,
}: ContextMenuProps) {
  const [openSub, setOpenSub] = useState<SubmenuId>(null);

  if (!menu.visible) return null;

  const openLeft = typeof window !== 'undefined' && menu.x + 440 > window.innerWidth;
  const subPosClass = openLeft ? 'right-full mr-1.5' : 'left-full ml-1.5';

  const itemClass =
    'w-full px-2.5 py-[5px] text-left text-[12px] leading-tight flex items-center justify-between gap-2 rounded-lg text-[#1D1D1F] dark:text-white hover:bg-[#0062e2] hover:text-white disabled:opacity-35 disabled:pointer-events-none transition-colors group';

  const run = (fn: () => void) => {
    fn();
    setOpenSub(null);
    onClose();
  };

  const canConnect = menu.hasSelection && menu.selectionCount === 1;
  const connectedScreen = artboards.find((ab) => ab.id === menu.protoTargetId);

  return (
    <div
      role="menu"
      aria-label="Canvas Context Menu"
      style={{ left: menu.x, top: menu.y }}
      className="fixed z-50 w-60 mac-glass-menu rounded-xl p-1 select-none"
      onMouseDown={(e) => e.stopPropagation()}
      onContextMenu={(e) => e.preventDefault()}
    >
      {/* Subtle Selection Header */}
      <div className="px-2.5 pt-0.5 pb-1 flex items-center justify-between text-[10px] font-semibold uppercase tracking-wider text-[#86868B] dark:text-[#98989D]">
        <span className="truncate max-w-[165px]">
          {menu.hasSelection
            ? menu.selectionCount > 1
              ? `${menu.selectionCount} Layers Selected`
              : menu.selectionLabel || 'Layer'
            : 'Canvas'}
        </span>
        {menu.isMergedLayer && (
          <span className="text-[#007AFF] dark:text-[#0A84FF] font-semibold">Merged</span>
        )}
      </div>

      {/* Primary Layer Merge / Grouping Actions */}
      <div className="space-y-0.5" onMouseEnter={() => setOpenSub(null)}>
        <button
          type="button"
          role="menuitem"
          disabled={!menu.canGroup}
          onClick={() => run(onMergeLayers)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <Combine className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span className="truncate font-medium">Merge into One Layer</span>
          </span>
          <span className="text-[10px] font-mono opacity-55 shrink-0">⌘E</span>
        </button>

        <button
          type="button"
          role="menuitem"
          disabled={!menu.canUngroup}
          onClick={() => run(onUngroup)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <Ungroup className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span className="truncate">
              {menu.isMergedLayer ? 'Ungroup Merge' : 'Ungroup / Unmerge'}
            </span>
          </span>
          <span className="text-[10px] font-mono opacity-55 shrink-0">⇧⌘G</span>
        </button>

        {menu.canGroup && (
          <button
            type="button"
            role="menuitem"
            onClick={() => run(onGroup)}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <GroupIcon className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span className="truncate">Group Selection</span>
            </span>
            <span className="text-[10px] font-mono opacity-55 shrink-0">⌘G</span>
          </button>
        )}

        {menu.isMasked ? (
          <button
            type="button"
            role="menuitem"
            onClick={() => run(onReleaseMask)}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <RotateCcw className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span className="truncate font-medium">Release Mask</span>
            </span>
            <span className="text-[10px] font-mono opacity-55 shrink-0">⇧⌘M</span>
          </button>
        ) : (
          <div
            className="relative"
            onMouseEnter={() => menu.hasSelection && setOpenSub('mask')}
          >
            <button
              type="button"
              role="menuitem"
              aria-haspopup="menu"
              aria-expanded={openSub === 'mask'}
              disabled={!menu.hasSelection}
              onClick={() =>
                menu.canMask ? run(() => onMask('bottom')) : setOpenSub((s) => (s === 'mask' ? null : 'mask'))
              }
              className={itemClass}
            >
              <span className="flex items-center gap-2 min-w-0">
                <Scissors className="w-3.5 h-3.5 shrink-0 opacity-80" />
                <span className="truncate">
                  {menu.canMask ? 'Mask with Bottom Layer' : 'Mask with Shape'}
                </span>
              </span>
              <ChevronRight className="w-3.5 h-3.5 shrink-0 opacity-55" />
            </button>

            {openSub === 'mask' && menu.hasSelection && (
              <div
                role="menu"
                aria-label="Mask Options"
                className={`absolute top-0 ${subPosClass} w-52 mac-glass-menu rounded-xl p-1.5 z-50`}
              >
                {menu.canMask && (
                  <>
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => run(() => onMask('bottom'))}
                      className={itemClass}
                    >
                      <span className="flex items-center gap-2">
                        <Scissors className="w-3.5 h-3.5 opacity-80" />
                        <span>Mask with Bottom Layer</span>
                      </span>
                      <span className="text-[10px] font-mono opacity-55">⌘M</span>
                    </button>
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => run(() => onMask('top'))}
                      className={itemClass}
                    >
                      <span className="flex items-center gap-2">
                        <Blend className="w-3.5 h-3.5 opacity-80" />
                        <span>Mask with Top Layer</span>
                      </span>
                    </button>
                    <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1 mx-1" />
                  </>
                )}
                <div className="px-2.5 py-0.5 text-[10px] font-semibold uppercase tracking-wider text-[#86868B] dark:text-[#98989D]">
                  Shape Mask
                </div>
                {(
                  [
                    { id: 'circle' as const, label: 'Circle Mask', Icon: Circle },
                    { id: 'rounded' as const, label: 'Rounded Rect Mask', Icon: Square },
                    { id: 'pill' as const, label: 'Capsule Mask', Icon: RectangleHorizontal },
                    { id: 'star' as const, label: 'Star Mask', Icon: Star },
                    { id: 'hexagon' as const, label: 'Hexagon Mask', Icon: Hexagon },
                    { id: 'triangle' as const, label: 'Triangle Mask', Icon: Triangle },
                  ]
                ).map(({ id, label, Icon }) => (
                  <button
                    key={id}
                    type="button"
                    role="menuitem"
                    onClick={() => run(() => onShapeMask(id))}
                    className={itemClass}
                  >
                    <span className="flex items-center gap-2">
                      <Icon className="w-3.5 h-3.5 opacity-80" />
                      <span>{label}</span>
                    </span>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}
      </div>

      <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1.5 mx-1" />

      {/* Selection & Clipboard */}
      <div className="space-y-0.5" onMouseEnter={() => setOpenSub(null)}>
        <button
          type="button"
          role="menuitem"
          onClick={() => run(onSelectAll)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <Layers className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span>Select All</span>
          </span>
          <span className="text-[10px] font-mono opacity-55">⌘A</span>
        </button>
        <button
          type="button"
          role="menuitem"
          disabled={!menu.hasSelection}
          onClick={() => run(onCopy)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <Copy className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span>Copy</span>
          </span>
          <span className="text-[10px] font-mono opacity-55">⌘C</span>
        </button>
        <button
          type="button"
          role="menuitem"
          disabled={!hasClipboard}
          onClick={() => run(() => onPaste(menu.canvasX, menu.canvasY))}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <Clipboard className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span>Paste Here</span>
          </span>
          <span className="text-[10px] font-mono opacity-55">⌘V</span>
        </button>
        <button
          type="button"
          role="menuitem"
          disabled={!menu.hasSelection}
          onClick={() => run(onDuplicate)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <Sparkles className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span>Duplicate</span>
          </span>
          <span className="text-[10px] font-mono opacity-55">⌘D</span>
        </button>

        {onCopyStyle && (
          <button
            type="button"
            role="menuitem"
            disabled={!menu.hasSelection}
            onClick={() => run(onCopyStyle)}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <Paintbrush className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span>Copy Style</span>
            </span>
            <span className="text-[10px] font-mono opacity-55">⌥⌘C</span>
          </button>
        )}

        {onPasteStyle && (
          <button
            type="button"
            role="menuitem"
            disabled={!menu.hasSelection || !hasCopiedStyle}
            onClick={() => run(onPasteStyle)}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <Clipboard className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span>Paste Style</span>
            </span>
            <span className="text-[10px] font-mono opacity-55">⌥⌘V</span>
          </button>
        )}

        {onSelectSameFill && (
          <button
            type="button"
            role="menuitem"
            disabled={!menu.hasSelection}
            onClick={() => run(onSelectSameFill)}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <Pipette className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span>Select Same Fill</span>
            </span>
          </button>
        )}
      </div>

      <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1.5 mx-1" />

      {/* Prototype Connect To + Arrange + Align Submenus */}
      <div className="space-y-0.5">
        {/* Connect To Submenu */}
        <div
          className="relative"
          onMouseEnter={() => canConnect && setOpenSub('connect')}
        >
          <button
            type="button"
            role="menuitem"
            aria-haspopup="menu"
            aria-expanded={openSub === 'connect'}
            disabled={!canConnect}
            onClick={() => setOpenSub((s) => (s === 'connect' ? null : 'connect'))}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <Link2 className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span className="truncate">
                {connectedScreen ? `Connected: ${connectedScreen.name}` : 'Connect To'}
              </span>
            </span>
            <ChevronRight className="w-3.5 h-3.5 shrink-0 opacity-55" />
          </button>

          {openSub === 'connect' && canConnect && (
            <div
              role="menu"
              aria-label="Connect To Screen"
              className={`absolute top-0 ${subPosClass} w-52 mac-glass-menu rounded-xl p-1.5 z-50`}
            >
              <div className="px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wider text-[#86868B] dark:text-[#98989D]">
                Prototype Destination
              </div>
              {artboards.map((ab) => {
                const isCurrent = menu.protoTargetId === ab.id;
                return (
                  <button
                    key={ab.id}
                    type="button"
                    role="menuitem"
                    onClick={() => run(() => onConnectTo(ab.id, 'slide-left'))}
                    className={itemClass}
                  >
                    <span className="truncate">{ab.name}</span>
                    {isCurrent && <Check className="w-3.5 h-3.5 shrink-0 text-[#007AFF] group-hover:text-white" />}
                  </button>
                );
              })}
              <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1 mx-1" />
              <button
                type="button"
                role="menuitem"
                onClick={() => run(onStartPickProtoTarget)}
                className={itemClass}
              >
                <span className="flex items-center gap-2">
                  <MousePointerClick className="w-3.5 h-3.5 shrink-0 opacity-80" />
                  <span>Pick on Canvas…</span>
                </span>
                <span className="text-[10px] font-mono opacity-55">K</span>
              </button>
              {menu.protoTargetId && (
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => run(() => onConnectTo('', 'fade'))}
                  className="w-full px-2.5 py-1.5 text-left text-[12px] flex items-center gap-2 rounded-lg text-[#FF3B30] dark:text-[#FF453A] hover:bg-[#FF3B30] hover:text-white transition-colors"
                >
                  <Unlink className="w-3.5 h-3.5 shrink-0" />
                  <span>Remove Connection</span>
                </button>
              )}
            </div>
          )}
        </div>

        {/* Arrange Submenu */}
        <div
          className="relative"
          onMouseEnter={() => menu.hasSelection && setOpenSub('arrange')}
        >
          <button
            type="button"
            role="menuitem"
            aria-haspopup="menu"
            aria-expanded={openSub === 'arrange'}
            disabled={!menu.hasSelection}
            onClick={() => setOpenSub((s) => (s === 'arrange' ? null : 'arrange'))}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <ArrowUp className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span>Arrange Layer</span>
            </span>
            <ChevronRight className="w-3.5 h-3.5 shrink-0 opacity-55" />
          </button>

          {openSub === 'arrange' && menu.hasSelection && (
            <div
              role="menu"
              aria-label="Arrange Layer"
              className={`absolute top-0 ${subPosClass} w-48 mac-glass-menu rounded-xl p-1.5 z-50`}
            >
              <button type="button" role="menuitem" onClick={() => run(onBringToFront)} className={itemClass}>
                <span className="flex items-center gap-2">
                  <ArrowUpToLine className="w-3.5 h-3.5 opacity-80" />
                  <span>Bring to Front</span>
                </span>
                <span className="text-[10px] font-mono opacity-55">⌥⌘]</span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(onBringForward)} className={itemClass}>
                <span className="flex items-center gap-2">
                  <ArrowUp className="w-3.5 h-3.5 opacity-80" />
                  <span>Bring Forward</span>
                </span>
                <span className="text-[10px] font-mono opacity-55">]</span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(onSendBackward)} className={itemClass}>
                <span className="flex items-center gap-2">
                  <ArrowDown className="w-3.5 h-3.5 opacity-80" />
                  <span>Send Backward</span>
                </span>
                <span className="text-[10px] font-mono opacity-55">[</span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(onSendToBack)} className={itemClass}>
                <span className="flex items-center gap-2">
                  <ArrowDownToLine className="w-3.5 h-3.5 opacity-80" />
                  <span>Send to Back</span>
                </span>
                <span className="text-[10px] font-mono opacity-55">⌥⌘[</span>
              </button>
            </div>
          )}
        </div>

        {/* Align & Transform Submenu */}
        <div
          className="relative"
          onMouseEnter={() => menu.hasSelection && setOpenSub('transform')}
        >
          <button
            type="button"
            role="menuitem"
            aria-haspopup="menu"
            aria-expanded={openSub === 'transform'}
            disabled={!menu.hasSelection}
            onClick={() => setOpenSub((s) => (s === 'transform' ? null : 'transform'))}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <AlignCenterHorizontal className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span>Align &amp; Transform</span>
            </span>
            <ChevronRight className="w-3.5 h-3.5 shrink-0 opacity-55" />
          </button>

          {openSub === 'transform' && menu.hasSelection && (
            <div
              role="menu"
              aria-label="Align and Transform"
              className={`absolute top-0 ${subPosClass} w-48 mac-glass-menu rounded-xl p-1.5 z-50`}
            >
              <button type="button" role="menuitem" onClick={() => run(() => onAlign('left'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <AlignStartVertical className="w-3.5 h-3.5 opacity-80" />
                  <span>Align Left</span>
                </span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(() => onAlign('center'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <AlignCenterVertical className="w-3.5 h-3.5 opacity-80" />
                  <span>Align Center X</span>
                </span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(() => onAlign('right'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <AlignEndVertical className="w-3.5 h-3.5 opacity-80" />
                  <span>Align Right</span>
                </span>
              </button>
              <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1 mx-1" />
              <button type="button" role="menuitem" onClick={() => run(() => onAlign('top'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <AlignStartHorizontal className="w-3.5 h-3.5 opacity-80" />
                  <span>Align Top</span>
                </span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(() => onAlign('middle'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <AlignCenterHorizontal className="w-3.5 h-3.5 opacity-80" />
                  <span>Align Middle Y</span>
                </span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(() => onAlign('bottom'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <AlignEndHorizontal className="w-3.5 h-3.5 opacity-80" />
                  <span>Align Bottom</span>
                </span>
              </button>
              {menu.canDistribute && (
                <>
                  <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1 mx-1" />
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => run(() => onDistribute('horizontal'))}
                    className={itemClass}
                  >
                    <span className="flex items-center gap-2">
                      <AlignHorizontalSpaceAround className="w-3.5 h-3.5 opacity-80" />
                      <span>Distribute Horizontally</span>
                    </span>
                  </button>
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => run(() => onDistribute('vertical'))}
                    className={itemClass}
                  >
                    <span className="flex items-center gap-2">
                      <AlignVerticalSpaceAround className="w-3.5 h-3.5 opacity-80" />
                      <span>Distribute Vertically</span>
                    </span>
                  </button>
                </>
              )}
              <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1 mx-1" />
              <button type="button" role="menuitem" onClick={() => run(() => onFlip('x'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <FlipHorizontal2 className="w-3.5 h-3.5 opacity-80" />
                  <span>Flip Horizontal</span>
                </span>
              </button>
              <button type="button" role="menuitem" onClick={() => run(() => onFlip('y'))} className={itemClass}>
                <span className="flex items-center gap-2">
                  <FlipVertical2 className="w-3.5 h-3.5 opacity-80" />
                  <span>Flip Vertical</span>
                </span>
              </button>
            </div>
          )}
        </div>
      </div>

      <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1.5 mx-1" />

      {/* Layer State, Styles & Export */}
      <div className="space-y-0.5">
        <button
          type="button"
          role="menuitem"
          disabled={!menu.hasSelection}
          onMouseEnter={() => setOpenSub(null)}
          onClick={() => run(onOpenStylesWindow)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <Sliders className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span>Styles &amp; Effects…</span>
          </span>
        </button>

        <button
          type="button"
          role="menuitem"
          disabled={!menu.hasSelection}
          onMouseEnter={() => setOpenSub(null)}
          onClick={() => run(onToggleLock)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            {menu.isLocked ? (
              <Unlock className="w-3.5 h-3.5 shrink-0 opacity-80" />
            ) : (
              <Lock className="w-3.5 h-3.5 shrink-0 opacity-80" />
            )}
            <span>{menu.isLocked ? 'Unlock Layer' : 'Lock Layer'}</span>
          </span>
          <span className="text-[10px] font-mono opacity-55">⇧⌘L</span>
        </button>

        <button
          type="button"
          role="menuitem"
          disabled={!menu.hasSelection}
          onMouseEnter={() => setOpenSub(null)}
          onClick={() => run(onHideSelection)}
          className={itemClass}
        >
          <span className="flex items-center gap-2 min-w-0">
            <EyeOff className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span>Hide Layer</span>
          </span>
          <span className="text-[10px] font-mono opacity-55">⇧⌘H</span>
        </button>

        {/* Export Submenu */}
        <div
          className="relative"
          onMouseEnter={() => setOpenSub('export')}
        >
          <button
            type="button"
            role="menuitem"
            aria-haspopup="menu"
            aria-expanded={openSub === 'export'}
            onClick={() => run(onExportSelection)}
            className={itemClass}
          >
            <span className="flex items-center gap-2 min-w-0">
              <Download className="w-3.5 h-3.5 shrink-0 opacity-80" />
              <span className="truncate">
                {menu.hasSelection ? 'Export Selection…' : 'Export Active Frame…'}
              </span>
            </span>
            <ChevronRight className="w-3.5 h-3.5 shrink-0 opacity-55" />
          </button>

          {openSub === 'export' && (
            <div
              role="menu"
              aria-label="Quick Export Format"
              className={`absolute bottom-0 ${subPosClass} w-48 mac-glass-menu rounded-xl p-1.5 z-50`}
            >
              <button
                type="button"
                role="menuitem"
                onClick={() => run(onExportSelection)}
                className={itemClass}
              >
                <span className="flex items-center gap-2">
                  <Download className="w-3.5 h-3.5 opacity-80" />
                  <span className="font-medium">Export Options…</span>
                </span>
                <span className="text-[10px] font-mono opacity-55">⇧⌘E</span>
              </button>
              <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1 mx-1" />
              <button
                type="button"
                role="menuitem"
                onClick={() => run(() => onQuickExport('png'))}
                className={itemClass}
              >
                <span className="flex items-center gap-2">
                  <ImageIcon className="w-3.5 h-3.5 opacity-80" />
                  <span>Quick PNG (2×)</span>
                </span>
              </button>
              <button
                type="button"
                role="menuitem"
                onClick={() => run(() => onQuickExport('svg'))}
                className={itemClass}
              >
                <span className="flex items-center gap-2">
                  <FileCode2 className="w-3.5 h-3.5 opacity-80" />
                  <span>Quick SVG</span>
                </span>
              </button>
              <button
                type="button"
                role="menuitem"
                onClick={() => run(() => onQuickExport('json'))}
                className={itemClass}
              >
                <span className="flex items-center gap-2">
                  <FileJson className="w-3.5 h-3.5 opacity-80" />
                  <span>Quick JSON Asset</span>
                </span>
              </button>
              <button
                type="button"
                role="menuitem"
                onClick={() => run(() => onQuickExport('oscellion'))}
                className={itemClass}
              >
                <span className="flex items-center gap-2">
                  <Package className="w-3.5 h-3.5 opacity-80" />
                  <span>Quick .oscln</span>
                </span>
              </button>
            </div>
          )}
        </div>
      </div>

      <div className="h-px bg-[#D2D2D7]/80 dark:bg-[#38383A] my-1.5 mx-1" />

      {/* Destructive Delete */}
      <button
        type="button"
        role="menuitem"
        disabled={!menu.hasSelection}
        onMouseEnter={() => setOpenSub(null)}
        onClick={() => run(onDelete)}
        className="w-full px-2.5 py-1.5 text-left text-[12px] flex items-center justify-between rounded-lg text-[#FF3B30] dark:text-[#FF453A] hover:bg-[#FF3B30] hover:text-white disabled:opacity-35 disabled:pointer-events-none transition-colors"
      >
        <span className="flex items-center gap-2">
          <Trash2 className="w-3.5 h-3.5 shrink-0" />
          <span>Delete</span>
        </span>
        <span className="text-[10px] font-mono opacity-70">Del</span>
      </button>
    </div>
  );
}
