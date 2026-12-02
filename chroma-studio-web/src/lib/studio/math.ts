import type {
  AlignDirection,
  AlignTargetMode,
  BoundingBox,
  DistributeAxis,
  RedlineSegment,
  SmartGuideLine,
  VectorPoint,
  VectorSegmentInfo,
} from './types';

export function normalizeHex(val: string): string {
  if (!val) return '';
  const trimmed = val.trim();
  if (!trimmed) return '';
  return trimmed.startsWith('#') ? trimmed : `#${trimmed}`;
}

export function isValidHexColor(val: string): boolean {
  return /^#[0-9A-Fa-f]{6}$/.test(val);
}

export function hexToRgba(hex: string, opacityPercent: number): string {
  const normalized = normalizeHex(hex);
  const safeHex = isValidHexColor(normalized) ? normalized : '#000000';
  const r = parseInt(safeHex.slice(1, 3), 16);
  const g = parseInt(safeHex.slice(3, 5), 16);
  const b = parseInt(safeHex.slice(5, 7), 16);
  const alpha = Math.max(0, Math.min(1, opacityPercent / 100));
  return `rgba(${r},${g},${b},${Number(alpha.toFixed(3))})`;
}

export function rgbaToHexAndOpacity(colorStr: string): { hex: string; opacity: number } {
  if (!colorStr) return { hex: '#000000', opacity: 25 };
  if (isValidHexColor(colorStr)) {
    return { hex: colorStr, opacity: 100 };
  }
  const match = colorStr.match(
    /rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*(?:,\s*([\d.]+)\s*)?\)/i
  );
  if (!match) return { hex: '#000000', opacity: 25 };
  const toHex = (n: string) =>
    Math.max(0, Math.min(255, parseInt(n, 10)))
      .toString(16)
      .padStart(2, '0');
  const hex = `#${toHex(match[1])}${toHex(match[2])}${toHex(match[3])}`;
  const alpha = match[4] !== undefined ? parseFloat(match[4]) : 1;
  return {
    hex,
    opacity: Math.round(Math.max(0, Math.min(1, Number.isFinite(alpha) ? alpha : 1)) * 100),
  };
}

export function snapValueToGrid(value: number, gridSize = 8): number {
  if (!Number.isFinite(value) || gridSize <= 0) return value;
  return Math.round(value / gridSize) * gridSize;
}

export function computeAspectDimension(
  axis: 'width' | 'height',
  nextValue: number,
  currentWidth: number,
  currentHeight: number,
  lockRatio: boolean
): { width: number; height: number } {
  const safeNext = Math.max(1, nextValue);
  const safeW = Math.max(1, currentWidth);
  const safeH = Math.max(1, currentHeight);
  if (!lockRatio) {
    return axis === 'width'
      ? { width: safeNext, height: safeH }
      : { width: safeW, height: safeNext };
  }
  if (axis === 'width') {
    return {
      width: safeNext,
      height: Math.max(1, Number(((safeNext * safeH) / safeW).toFixed(2))),
    };
  }
  return {
    width: Math.max(1, Number(((safeNext * safeW) / safeH).toFixed(2))),
    height: safeNext,
  };
}

export function generateStarPoints(
  pointsCount: number,
  outerRadius = 50,
  innerRatio = 0.48
): VectorPoint[] {
  const pts = Math.max(3, Math.min(24, Math.round(pointsCount)));
  const outer = Math.max(4, outerRadius);
  const inner = outer * innerRatio;
  const step = Math.PI / pts;
  const result: VectorPoint[] = [];
  for (let i = 0; i < pts * 2; i++) {
    const r = i % 2 === 0 ? outer : inner;
    const angle = i * step - Math.PI / 2;
    result.push({
      x: Number((r * Math.cos(angle)).toFixed(3)),
      y: Number((r * Math.sin(angle)).toFixed(3)),
    });
  }
  return result;
}

export function generateRegularPolygonPoints(sides: number, radius = 50): VectorPoint[] {
  const n = Math.max(3, Math.min(24, Math.round(sides)));
  const r = Math.max(4, radius);
  const step = (Math.PI * 2) / n;
  const result: VectorPoint[] = [];
  for (let i = 0; i < n; i++) {
    const angle = i * step - Math.PI / 2;
    result.push({
      x: Number((r * Math.cos(angle)).toFixed(2)),
      y: Number((r * Math.sin(angle)).toFixed(2)),
    });
  }
  return result;
}

export function rectToPolygonPoints(width: number, height: number): VectorPoint[] {
  const w = Math.max(2, width);
  const h = Math.max(2, height);
  return [
    { x: 0, y: 0 },
    { x: Math.round(w), y: 0 },
    { x: Math.round(w), y: Math.round(h) },
    { x: 0, y: Math.round(h) },
  ];
}

export function computePolygonSegments(points: VectorPoint[], closed = true): VectorSegmentInfo[] {
  if (points.length < 2) return [];
  const count = closed ? points.length : points.length - 1;
  const segments: VectorSegmentInfo[] = [];
  for (let i = 0; i < count; i++) {
    const nextIdx = (i + 1) % points.length;
    const p1 = points[i];
    const p2 = points[nextIdx];
    const dx = p2.x - p1.x;
    const dy = p2.y - p1.y;
    const length = Number(Math.hypot(dx, dy).toFixed(1));
    const angleDeg = Math.round(((Math.atan2(dy, dx) * 180) / Math.PI + 360) % 360);
    segments.push({
      index: i,
      fromIndex: i,
      toIndex: nextIdx,
      length,
      angleDeg,
    });
  }
  return segments;
}

export function setSegmentLength(
  points: VectorPoint[],
  segmentIndex: number,
  newLength: number
): VectorPoint[] {
  if (points.length < 2 || segmentIndex < 0 || segmentIndex >= points.length) return points;
  const nextIdx = (segmentIndex + 1) % points.length;
  const p1 = points[segmentIndex];
  const p2 = points[nextIdx];
  const dx = p2.x - p1.x;
  const dy = p2.y - p1.y;
  const currentLen = Math.hypot(dx, dy);
  const safeLen = Math.max(1, newLength);
  const ux = currentLen > 0.0001 ? dx / currentLen : 1;
  const uy = currentLen > 0.0001 ? dy / currentLen : 0;

  return points.map((pt, idx) =>
    idx === nextIdx
      ? {
          x: Math.round(p1.x + ux * safeLen),
          y: Math.round(p1.y + uy * safeLen),
        }
      : { ...pt }
  );
}

export function insertMidpointVertex(points: VectorPoint[], segmentIndex: number): VectorPoint[] {
  if (points.length < 2 || segmentIndex < 0 || segmentIndex >= points.length) return points;
  const nextIdx = (segmentIndex + 1) % points.length;
  const p1 = points[segmentIndex];
  const p2 = points[nextIdx];
  const mid: VectorPoint = {
    x: Math.round((p1.x + p2.x) / 2),
    y: Math.round((p1.y + p2.y) / 2),
  };
  const copy = points.map((p) => ({ ...p }));
  copy.splice(segmentIndex + 1, 0, mid);
  return copy;
}

export function computeBevelOffsets(
  size: number,
  angleDeg: number
): { hx: number; hy: number; sx: number; sy: number } {
  const safeSize = Math.max(0.5, Math.min(24, size));
  const rad = (angleDeg * Math.PI) / 180;
  const hx = Number((Math.cos(rad) * safeSize).toFixed(2));
  const hy = Number((Math.sin(rad) * safeSize).toFixed(2));
  return {
    hx,
    hy,
    sx: Number((-hx).toFixed(2)),
    sy: Number((-hy).toFixed(2)),
  };
}

export function computeSmartGuides(
  activeBox: BoundingBox,
  siblingBoxes: BoundingBox[],
  tolerance = 5
): { dx: number; dy: number; guides: SmartGuideLine[] } {
  const activeCenterX = activeBox.left + activeBox.width / 2;
  const activeCenterY = activeBox.top + activeBox.height / 2;
  const activeRight = activeBox.left + activeBox.width;
  const activeBottom = activeBox.top + activeBox.height;

  let dx = 0;
  let dy = 0;
  let snappedX = false;
  let snappedY = false;
  const guides: SmartGuideLine[] = [];

  for (const box of siblingBoxes) {
    const centerX = box.left + box.width / 2;
    const centerY = box.top + box.height / 2;
    const right = box.left + box.width;
    const bottom = box.top + box.height;

    if (!snappedX) {
      const xCandidates = [
        { target: box.left, active: activeBox.left },
        { target: box.left, active: activeRight },
        { target: centerX, active: activeCenterX },
        { target: right, active: activeBox.left },
        { target: right, active: activeRight },
      ];
      for (const c of xCandidates) {
        const diff = c.target - c.active;
        if (Math.abs(diff) <= tolerance) {
          dx = diff;
          snappedX = true;
          guides.push({
            type: 'v',
            coord: c.target,
            start: Math.min(activeBox.top, box.top) - 16,
            end: Math.max(activeBottom, bottom) + 16,
          });
          break;
        }
      }
    }

    if (!snappedY) {
      const yCandidates = [
        { target: box.top, active: activeBox.top },
        { target: box.top, active: activeBottom },
        { target: centerY, active: activeCenterY },
        { target: bottom, active: activeBox.top },
        { target: bottom, active: activeBottom },
      ];
      for (const c of yCandidates) {
        const diff = c.target - c.active;
        if (Math.abs(diff) <= tolerance) {
          dy = diff;
          snappedY = true;
          guides.push({
            type: 'h',
            coord: c.target,
            start: Math.min(activeBox.left, box.left) - 16,
            end: Math.max(activeRight, right) + 16,
          });
          break;
        }
      }
    }

    if (snappedX && snappedY) break;
  }

  return { dx, dy, guides };
}

export function computeRedlineMeasurements(
  active: BoundingBox,
  target: BoundingBox,
  treatAsContainer = false
): RedlineSegment[] {
  const segments: RedlineSegment[] = [];
  const cx = active.left + active.width / 2;
  const cy = active.top + active.height / 2;

  const isInside =
    treatAsContainer ||
    (active.left >= target.left &&
      active.top >= target.top &&
      active.left + active.width <= target.left + target.width &&
      active.top + active.height <= target.top + target.height);

  const pushIfPositive = (x1: number, y1: number, x2: number, y2: number, raw: number) => {
    const dist = Math.abs(Math.round(raw));
    if (dist > 0) segments.push({ x1, y1, x2, y2, distance: dist });
  };

  if (isInside) {
    pushIfPositive(cx, active.top, cx, target.top, active.top - target.top);
    pushIfPositive(
      cx,
      active.top + active.height,
      cx,
      target.top + target.height,
      target.top + target.height - (active.top + active.height)
    );
    pushIfPositive(active.left, cy, target.left, cy, active.left - target.left);
    pushIfPositive(
      active.left + active.width,
      cy,
      target.left + target.width,
      cy,
      target.left + target.width - (active.left + active.width)
    );
  } else {
    if (active.left + active.width < target.left) {
      pushIfPositive(
        active.left + active.width,
        cy,
        target.left,
        cy,
        target.left - (active.left + active.width)
      );
    } else if (active.left > target.left + target.width) {
      pushIfPositive(
        active.left,
        cy,
        target.left + target.width,
        cy,
        active.left - (target.left + target.width)
      );
    }

    if (active.top + active.height < target.top) {
      pushIfPositive(
        cx,
        active.top + active.height,
        cx,
        target.top,
        target.top - (active.top + active.height)
      );
    } else if (active.top > target.top + target.height) {
      pushIfPositive(
        cx,
        active.top,
        cx,
        target.top + target.height,
        active.top - (target.top + target.height)
      );
    }
  }

  return segments;
}

export function computeZoomToFit(
  boxes: BoundingBox[],
  viewportWidth: number,
  viewportHeight: number,
  padding = 120,
  maxZoom = 1.5
): { zoom: number; panX: number; panY: number } | null {
  if (!boxes.length || viewportWidth <= 0 || viewportHeight <= 0) return null;

  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;

  for (const b of boxes) {
    minX = Math.min(minX, b.left);
    minY = Math.min(minY, b.top);
    maxX = Math.max(maxX, b.left + b.width);
    maxY = Math.max(maxY, b.top + b.height);
  }

  const contentW = Math.max(1, maxX - minX);
  const contentH = Math.max(1, maxY - minY);
  const availW = Math.max(100, viewportWidth - padding);
  const availH = Math.max(100, viewportHeight - padding);

  const zoom = Math.max(0.1, Math.min(maxZoom, availW / contentW, availH / contentH));
  const panX = (viewportWidth - contentW * zoom) / 2 - minX * zoom;
  const panY = (viewportHeight - contentH * zoom) / 2 - minY * zoom;

  return { zoom, panX, panY };
}

export function distributeBounds(
  items: Array<{ id: string; left: number; top: number; width: number; height: number }>,
  axis: DistributeAxis
): Record<string, number> {
  if (items.length < 3) return {};

  const sorted = [...items].sort((a, b) =>
    axis === 'horizontal' ? a.left - b.left : a.top - b.top
  );

  const first = sorted[0];
  const last = sorted[sorted.length - 1];
  const totalSpan =
    axis === 'horizontal'
      ? last.left + last.width - first.left
      : last.top + last.height - first.top;
  const totalSizes = sorted.reduce(
    (sum, item) => sum + (axis === 'horizontal' ? item.width : item.height),
    0
  );
  const gap = (totalSpan - totalSizes) / (sorted.length - 1);

  const positions: Record<string, number> = {};
  let cursor = axis === 'horizontal' ? first.left : first.top;

  for (const item of sorted) {
    positions[item.id] = Math.round(cursor);
    cursor += (axis === 'horizontal' ? item.width : item.height) + gap;
  }

  return positions;
}

export interface AlignDelta {
  dx: number;
  dy: number;
}

/**
 * Computes per-item (dx, dy) translation offsets for context-aware alignment:
 * - When 2+ items are selected and targetMode !== 'frame': aligns all items to
 *   their shared selection bounding box (left, center, right, top, middle, bottom).
 * - When 1 item is selected (or targetMode === 'frame') and a container frame exists:
 *   aligns each item to the container Screen Frame.
 */
export function computeAlignedBounds(
  items: Array<{ id: string; left: number; top: number; width: number; height: number }>,
  dir: AlignDirection,
  container?: BoundingBox | null,
  targetMode: AlignTargetMode = 'auto'
): Record<string, AlignDelta> {
  if (items.length === 0) return {};

  const useContainer =
    Boolean(container) &&
    (targetMode === 'frame' || (targetMode === 'auto' && items.length === 1));

  let refLeft: number;
  let refTop: number;
  let refWidth: number;
  let refHeight: number;

  if (useContainer && container) {
    refLeft = container.left;
    refTop = container.top;
    refWidth = container.width;
    refHeight = container.height;
  } else {
    let minX = Infinity;
    let minY = Infinity;
    let maxX = -Infinity;
    let maxY = -Infinity;
    for (const item of items) {
      minX = Math.min(minX, item.left);
      minY = Math.min(minY, item.top);
      maxX = Math.max(maxX, item.left + item.width);
      maxY = Math.max(maxY, item.top + item.height);
    }
    refLeft = minX;
    refTop = minY;
    refWidth = maxX - minX;
    refHeight = maxY - minY;
  }

  const result: Record<string, AlignDelta> = {};
  for (const item of items) {
    let dx = 0;
    let dy = 0;
    switch (dir) {
      case 'left':
        dx = refLeft - item.left;
        break;
      case 'center':
        dx = refLeft + (refWidth - item.width) / 2 - item.left;
        break;
      case 'right':
        dx = refLeft + refWidth - item.width - item.left;
        break;
      case 'top':
        dy = refTop - item.top;
        break;
      case 'middle':
        dy = refTop + (refHeight - item.height) / 2 - item.top;
        break;
      case 'bottom':
        dy = refTop + refHeight - item.height - item.top;
        break;
    }
    result[item.id] = { dx, dy };
  }
  return result;
}

/**
 * Computes world-space positions for the 4 interactive corner-radius handles
 * inset diagonally inside an element's bounding box, clamped cleanly so
 * handles remain distinct even on small buttons or compact assets.
 */
export function computeCornerHandlePositions(
  box: BoundingBox,
  radii: { tl: number; tr: number; br: number; bl: number },
  zoom = 1
): Record<'tl' | 'tr' | 'br' | 'bl', VectorPoint> {
  const safeZoom = Math.max(0.15, zoom);
  const maxR = Math.max(0, Math.min(box.width, box.height) / 2);
  const minInset = Math.min(12 / safeZoom, box.width * 0.24, box.height * 0.24);
  const maxInset = Math.max(minInset, Math.min(box.width * 0.42, box.height * 0.42));

  const insetFor = (r: number) => {
    const clampedR = Math.max(0, Math.min(maxR, r || 0));
    const desired = Math.max(minInset, clampedR * 0.72 + 5 / safeZoom);
    return Math.min(maxInset, desired);
  };

  const dTL = insetFor(radii.tl);
  const dTR = insetFor(radii.tr);
  const dBR = insetFor(radii.br);
  const dBL = insetFor(radii.bl);

  return {
    tl: { x: box.left + dTL, y: box.top + dTL },
    tr: { x: box.left + box.width - dTR, y: box.top + dTR },
    br: { x: box.left + box.width - dBR, y: box.top + box.height - dBR },
    bl: { x: box.left + dBL, y: box.top + box.height - dBL },
  };
}

/**
 * Computes the new corner radius in pixels by projecting the pointer position
 * onto the inward 45-degree diagonal from the dragged corner.
 */
export function computeCornerRadiusFromDrag(
  box: BoundingBox,
  corner: 'tl' | 'tr' | 'br' | 'bl',
  pointer: VectorPoint
): number {
  const maxR = Math.floor(Math.max(0, Math.min(box.width, box.height) / 2));
  if (maxR <= 0) return 0;

  let dx = 0;
  let dy = 0;
  switch (corner) {
    case 'tl':
      dx = pointer.x - box.left;
      dy = pointer.y - box.top;
      break;
    case 'tr':
      dx = box.left + box.width - pointer.x;
      dy = pointer.y - box.top;
      break;
    case 'br':
      dx = box.left + box.width - pointer.x;
      dy = box.top + box.height - pointer.y;
      break;
    case 'bl':
      dx = pointer.x - box.left;
      dy = box.top + box.height - pointer.y;
      break;
  }

  // Project onto the inward diagonal (average of inward x & y displacement)
  const projected = (dx + dy) / 2;
  // Pull slightly past the corner resets cleanly to 0px
  if (projected <= 4) return 0;
  return Math.max(0, Math.min(maxR, Math.round(projected)));
}

export type PreviewFitMode = 'fit' | 'actual' | 'fill';

/**
 * Computes responsive scale and display dimensions for the Prototype Preview Player
 * across mobile, tablet, and desktop viewports.
 */
export function computePreviewFitScale(params: {
  screenWidth: number;
  screenHeight: number;
  viewportWidth: number;
  viewportHeight: number;
  mode: PreviewFitMode;
  zoomMultiplier?: number;
  showFrame?: boolean;
}): { scale: number; displayWidth: number; displayHeight: number } {
  const sw = Math.max(1, params.screenWidth);
  const sh = Math.max(1, params.screenHeight);
  const isCompactViewport = params.viewportWidth < 640;
  const horizontalInset = params.mode === 'fill' ? (isCompactViewport ? 8 : 24) : isCompactViewport ? 28 : 64;
  const verticalInset = params.mode === 'fill' ? (isCompactViewport ? 124 : 136) : isCompactViewport ? 156 : 188;
  const bezelPad = params.showFrame && params.mode !== 'fill' ? 12 : 0;

  const availW = Math.max(180, params.viewportWidth - horizontalInset - bezelPad);
  const availH = Math.max(220, params.viewportHeight - verticalInset - bezelPad);

  let baseScale = 1;
  if (params.mode === 'fit') {
    baseScale = Math.min(1, availW / sw, availH / sh);
  } else if (params.mode === 'fill') {
    baseScale = Math.min(availW / sw, availH / sh);
  } else {
    baseScale = 1;
  }

  const mult = Math.max(0.25, Math.min(2.5, params.zoomMultiplier ?? 1));
  const scale = Number((baseScale * mult).toFixed(4));
  return {
    scale,
    displayWidth: Math.max(1, Math.round(sw * scale)),
    displayHeight: Math.max(1, Math.round(sh * scale)),
  };
}

/**
 * Clamps a numeric opacity percentage into an integer in [0, 100].
 * Non-finite inputs fall back to `fallback` (default 100).
 */
export function clampOpacityPercent(value: number, fallback = 100): number {
  if (!Number.isFinite(value)) {
    return Math.max(0, Math.min(100, Math.round(fallback)));
  }
  return Math.max(0, Math.min(100, Math.round(value)));
}

/**
 * Converts a Fabric.js alpha channel value [0..1] to an integer UI percentage [0..100].
 */
export function opacityToPercent(alpha: number | undefined | null): number {
  if (typeof alpha !== 'number' || !Number.isFinite(alpha)) return 100;
  return clampOpacityPercent(alpha * 100);
}

/**
 * Converts a UI opacity percentage [0..100] to a Fabric.js alpha value [0..1].
 */
export function percentToOpacity(percent: number): number {
  return Number((clampOpacityPercent(percent) / 100).toFixed(4));
}

/**
 * Parses a live numeric opacity string entered by the user (e.g. "45", "45%", "120", "-5").
 * Returns `null` when empty or not yet a valid number so typing/backspacing is never disrupted.
 */
export function parseOpacityInput(raw: string): number | null {
  const cleaned = raw.trim().replace(/%$/, '').trim();
  if (cleaned === '' || cleaned === '-' || cleaned === '+' || cleaned === '.') {
    return null;
  }
  const parsed = Number(cleaned);
  if (!Number.isFinite(parsed)) return null;
  return clampOpacityPercent(parsed);
}

/**
 * Steps an opacity percentage by `delta` (e.g. ±1 or ±10) while staying within [0, 100].
 */
export function stepOpacityPercent(current: number, delta: number): number {
  return clampOpacityPercent(clampOpacityPercent(current) + delta);
}



