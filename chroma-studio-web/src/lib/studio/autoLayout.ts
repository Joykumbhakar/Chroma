import type { BoundingBox } from './types';

export type AutoLayoutMode = 'row' | 'column' | 'grid-2' | 'grid-3';
export type EqualizeDimensionMode = 'width' | 'height' | 'both';
export type RepeatGridPreset = '2x1' | '1x3' | '2x2' | '3x2';

export interface AutoLayoutItem extends BoundingBox {
  id: string;
}

export interface RepeatGridCloneOffset {
  col: number;
  row: number;
  left: number;
  top: number;
}

/**
 * Arranges 2 or more items into a clean Horizontal Row, Vertical Stack, 2-Column Grid,
 * or 3-Column Grid with a deterministic gap in pixels (default 16px).
 * Returns a map of item `id` -> new `{ left, top }` coordinates.
 */
export function computeAutoLayoutPositions(
  items: AutoLayoutItem[],
  mode: AutoLayoutMode,
  gapPx = 16
): Record<string, { left: number; top: number }> {
  if (items.length === 0) return {};
  const safeGap = Math.max(0, Math.min(160, Math.round(gapPx)));

  // Anchor at the top-left of the selection's bounding box
  let anchorLeft = Infinity;
  let anchorTop = Infinity;
  for (const item of items) {
    anchorLeft = Math.min(anchorLeft, item.left);
    anchorTop = Math.min(anchorTop, item.top);
  }
  anchorLeft = Math.round(anchorLeft);
  anchorTop = Math.round(anchorTop);

  // Sort items in natural visual reading order
  const sorted = [...items].sort((a, b) => {
    if (mode === 'row') {
      return a.left !== b.left ? a.left - b.left : a.top - b.top;
    }
    if (mode === 'column') {
      return a.top !== b.top ? a.top - b.top : a.left - b.left;
    }
    // For 2-col and 3-col grids, bucket rows within 24px tolerance first
    const rowDiff = a.top - b.top;
    if (Math.abs(rowDiff) > 24) return rowDiff;
    return a.left - b.left;
  });

  const positions: Record<string, { left: number; top: number }> = {};

  if (mode === 'row') {
    let cursorX = anchorLeft;
    for (const item of sorted) {
      positions[item.id] = {
        left: Math.round(cursorX),
        top: anchorTop,
      };
      cursorX += item.width + safeGap;
    }
    return positions;
  }

  if (mode === 'column') {
    let cursorY = anchorTop;
    for (const item of sorted) {
      positions[item.id] = {
        left: anchorLeft,
        top: Math.round(cursorY),
      };
      cursorY += item.height + safeGap;
    }
    return positions;
  }

  const cols = mode === 'grid-2' ? 2 : 3;
  // Compute max column widths and row heights so cells align cleanly
  const colWidths = new Array<number>(cols).fill(0);
  const rowCount = Math.ceil(sorted.length / cols);
  const rowHeights = new Array<number>(rowCount).fill(0);

  sorted.forEach((item, index) => {
    const col = index % cols;
    const row = Math.floor(index / cols);
    colWidths[col] = Math.max(colWidths[col], item.width);
    rowHeights[row] = Math.max(rowHeights[row], item.height);
  });

  sorted.forEach((item, index) => {
    const col = index % cols;
    const row = Math.floor(index / cols);

    let cellLeft = anchorLeft;
    for (let c = 0; c < col; c++) {
      cellLeft += colWidths[c] + safeGap;
    }

    let cellTop = anchorTop;
    for (let r = 0; r < row; r++) {
      cellTop += rowHeights[r] + safeGap;
    }

    positions[item.id] = {
      left: Math.round(cellLeft),
      top: Math.round(cellTop),
    };
  });

  return positions;
}

/**
 * Computes equalized dimensions (`width`, `height`, or `both`) across 2+ selected items,
 * using the median/first item's primary dimension so cards snap to uniform sizes.
 */
export function computeEqualizedDimensions(
  items: AutoLayoutItem[],
  mode: EqualizeDimensionMode
): Record<string, { width: number; height: number }> {
  if (items.length === 0) return {};

  const targetWidth = Math.max(4, Math.round(items[0].width));
  const targetHeight = Math.max(4, Math.round(items[0].height));

  const out: Record<string, { width: number; height: number }> = {};
  for (const item of items) {
    out[item.id] = {
      width: mode === 'width' || mode === 'both' ? targetWidth : Math.round(item.width),
      height: mode === 'height' || mode === 'both' ? targetHeight : Math.round(item.height),
    };
  }
  return out;
}

/**
 * Given a single source item's bounding box and a Repeat Grid preset (`2x1`, `1x3`, `2x2`, `3x2`),
 * computes the coordinates for each NEW clone cell (excluding the original `[col=0, row=0]` cell).
 */
export function computeRepeatGridClones(
  sourceBox: BoundingBox,
  preset: RepeatGridPreset,
  gapPx = 16
): RepeatGridCloneOffset[] {
  const safeGap = Math.max(0, Math.min(160, Math.round(gapPx)));
  const [colsStr, rowsStr] = preset.split('x');
  const cols = Math.max(1, parseInt(colsStr, 10) || 1);
  const rows = Math.max(1, parseInt(rowsStr, 10) || 1);

  const clones: RepeatGridCloneOffset[] = [];
  for (let r = 0; r < rows; r++) {
    for (let c = 0; c < cols; c++) {
      if (r === 0 && c === 0) continue; // Original source element stays at (0, 0)
      clones.push({
        col: c,
        row: r,
        left: Math.round(sourceBox.left + c * (sourceBox.width + safeGap)),
        top: Math.round(sourceBox.top + r * (sourceBox.height + safeGap)),
      });
    }
  }
  return clones;
}
