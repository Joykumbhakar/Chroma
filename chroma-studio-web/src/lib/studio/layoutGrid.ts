export type LayoutGridPresetId =
  | 'ios-4col'
  | 'tablet-8col'
  | 'desktop-12col'
  | 'baseline-8pt'
  | 'ios-safe-areas';

export interface LayoutGridConfig {
  enabled: boolean;
  preset: LayoutGridPresetId;
  columns: number;
  margin: number;
  gutter: number;
  baselineStep: number;
  showColumns: boolean;
  showBaseline: boolean;
  showSafeAreas: boolean;
  opacity: number; // 0.04 - 0.35
  color: string;
}

export interface LayoutGridPresetDefinition {
  id: LayoutGridPresetId;
  label: string;
  shortLabel: string;
  description: string;
  columns: number;
  margin: number;
  gutter: number;
  baselineStep: number;
  showColumns: boolean;
  showBaseline: boolean;
  showSafeAreas: boolean;
  color: string;
}

export const LAYOUT_GRID_PRESETS: LayoutGridPresetDefinition[] = [
  {
    id: 'ios-4col',
    label: 'iOS 4-Column',
    shortLabel: 'iOS 4-Col',
    description: '4 columns · 16px margin · 12px gutter + Safe Areas',
    columns: 4,
    margin: 16,
    gutter: 12,
    baselineStep: 8,
    showColumns: true,
    showBaseline: false,
    showSafeAreas: true,
    color: '#0A84FF',
  },
  {
    id: 'tablet-8col',
    label: 'iPad 8-Column',
    shortLabel: '8-Col',
    description: '8 columns · 24px margin · 16px gutter',
    columns: 8,
    margin: 24,
    gutter: 16,
    baselineStep: 8,
    showColumns: true,
    showBaseline: false,
    showSafeAreas: false,
    color: '#5E5CE6',
  },
  {
    id: 'desktop-12col',
    label: 'Web 12-Column',
    shortLabel: '12-Col',
    description: '12 columns · 32px margin · 20px gutter',
    columns: 12,
    margin: 32,
    gutter: 20,
    baselineStep: 8,
    showColumns: true,
    showBaseline: false,
    showSafeAreas: false,
    color: '#FF375F',
  },
  {
    id: 'baseline-8pt',
    label: '8pt Baseline Rhythm',
    shortLabel: '8pt Rhythm',
    description: 'Horizontal 8pt vertical spacing guides',
    columns: 4,
    margin: 16,
    gutter: 12,
    baselineStep: 8,
    showColumns: false,
    showBaseline: true,
    showSafeAreas: false,
    color: '#30D158',
  },
  {
    id: 'ios-safe-areas',
    label: 'iOS Safe Areas',
    shortLabel: 'Safe Areas',
    description: '59px Dynamic Island top + 34px Home Indicator bottom',
    columns: 4,
    margin: 16,
    gutter: 12,
    baselineStep: 8,
    showColumns: false,
    showBaseline: false,
    showSafeAreas: true,
    color: '#FF9F0A',
  },
];

export const DEFAULT_LAYOUT_GRID_CONFIG: LayoutGridConfig = {
  enabled: false,
  preset: 'ios-4col',
  columns: 4,
  margin: 16,
  gutter: 12,
  baselineStep: 8,
  showColumns: true,
  showBaseline: false,
  showSafeAreas: true,
  opacity: 0.14,
  color: '#0A84FF',
};

export function applyLayoutGridPreset(
  current: LayoutGridConfig,
  presetId: LayoutGridPresetId
): LayoutGridConfig {
  const def = LAYOUT_GRID_PRESETS.find((p) => p.id === presetId) || LAYOUT_GRID_PRESETS[0];
  return {
    ...current,
    enabled: true,
    preset: def.id,
    columns: def.columns,
    margin: def.margin,
    gutter: def.gutter,
    baselineStep: def.baselineStep,
    showColumns: def.showColumns,
    showBaseline: def.showBaseline,
    showSafeAreas: def.showSafeAreas,
    color: def.color,
  };
}

export interface ColumnRect {
  index: number;
  x: number;
  y: number;
  width: number;
  height: number;
}

/**
 * Computes exact column rectangles in artboard-local coordinates.
 */
export function computeColumnGridRects(
  artboardWidth: number,
  artboardHeight: number,
  config: Pick<LayoutGridConfig, 'columns' | 'margin' | 'gutter'>
): ColumnRect[] {
  const cols = Math.max(1, Math.min(24, Math.round(config.columns)));
  const margin = Math.max(0, Math.min(artboardWidth * 0.4, config.margin));
  const gutter = Math.max(0, config.gutter);
  const innerWidth = artboardWidth - margin * 2;
  if (innerWidth <= 4 || artboardHeight <= 4) return [];

  const totalGutter = gutter * (cols - 1);
  const colWidth = (innerWidth - totalGutter) / cols;
  if (colWidth <= 1) return [];

  const rects: ColumnRect[] = [];
  for (let i = 0; i < cols; i++) {
    rects.push({
      index: i,
      x: margin + i * (colWidth + gutter),
      y: 0,
      width: colWidth,
      height: artboardHeight,
    });
  }
  return rects;
}

/**
 * Computes horizontal baseline grid Y offsets in artboard-local coordinates.
 */
export function computeBaselineGridLines(artboardHeight: number, stepPx = 8): number[] {
  const step = Math.max(4, Math.min(64, Math.round(stepPx)));
  if (artboardHeight <= step) return [];
  const lines: number[] = [];
  for (let y = step; y < artboardHeight; y += step) {
    lines.push(y);
  }
  return lines;
}

export interface SafeAreaZones {
  topInset: number;
  bottomInset: number;
  islandRect: { x: number; y: number; width: number; height: number } | null;
  homeBarRect: { x: number; y: number; width: number; height: number } | null;
}

/**
 * Computes iOS HIG safe-area insets (Dynamic Island top 59pt, Home Indicator bottom 34pt)
 * scaled cleanly for mobile portrait artboards, or standard 24pt edge margins for desktop/wide frames.
 */
export function computeIosSafeAreaZones(
  artboardWidth: number,
  artboardHeight: number
): SafeAreaZones {
  const isMobilePortrait = artboardWidth <= 500 && artboardHeight >= 600;
  if (!isMobilePortrait) {
    return {
      topInset: Math.min(32, Math.round(artboardHeight * 0.05)),
      bottomInset: Math.min(24, Math.round(artboardHeight * 0.04)),
      islandRect: null,
      homeBarRect: null,
    };
  }

  const topInset = 59;
  const bottomInset = 34;
  const islandW = Math.min(126, Math.round(artboardWidth * 0.32));
  const islandH = 36;
  const homeW = Math.min(134, Math.round(artboardWidth * 0.34));
  const homeH = 5;

  return {
    topInset,
    bottomInset,
    islandRect: {
      x: (artboardWidth - islandW) / 2,
      y: 11,
      width: islandW,
      height: islandH,
    },
    homeBarRect: {
      x: (artboardWidth - homeW) / 2,
      y: artboardHeight - 13,
      width: homeW,
      height: homeH,
    },
  };
}

export interface MinimapWorldItem {
  id: string;
  name: string;
  left: number;
  top: number;
  width: number;
  height: number;
  fill: string;
  isArtboard: boolean;
  isActive?: boolean;
}

export interface MinimapViewportWorld {
  left: number;
  top: number;
  width: number;
  height: number;
}

export interface MinimapProjectedRect {
  id: string;
  name: string;
  x: number;
  y: number;
  width: number;
  height: number;
  fill: string;
  isArtboard: boolean;
  isActive?: boolean;
}

export interface MinimapProjection {
  scale: number;
  originX: number;
  originY: number;
  offsetX: number;
  offsetY: number;
  items: MinimapProjectedRect[];
  viewport: { x: number; y: number; width: number; height: number };
}

/**
 * Projects infinite canvas world coordinates (artboards, layers, and the active viewport)
 * into a fixed-size minimap rectangle with clean padding.
 */
export function computeMinimapProjection(
  worldItems: MinimapWorldItem[],
  viewportWorld: MinimapViewportWorld,
  mapWidth: number,
  mapHeight: number,
  padding = 12
): MinimapProjection {
  let minX = viewportWorld.left;
  let minY = viewportWorld.top;
  let maxX = viewportWorld.left + viewportWorld.width;
  let maxY = viewportWorld.top + viewportWorld.height;

  for (const item of worldItems) {
    minX = Math.min(minX, item.left);
    minY = Math.min(minY, item.top);
    maxX = Math.max(maxX, item.left + item.width);
    maxY = Math.max(maxY, item.top + item.height);
  }

  // Add breathing room around world bounds
  const worldPad = 80;
  minX -= worldPad;
  minY -= worldPad;
  maxX += worldPad;
  maxY += worldPad;

  const worldW = Math.max(100, maxX - minX);
  const worldH = Math.max(100, maxY - minY);
  const availW = Math.max(20, mapWidth - padding * 2);
  const availH = Math.max(20, mapHeight - padding * 2);

  const scale = Math.min(availW / worldW, availH / worldH);
  const offsetX = padding + (availW - worldW * scale) / 2;
  const offsetY = padding + (availH - worldH * scale) / 2;

  const projectRect = (l: number, t: number, w: number, h: number) => ({
    x: offsetX + (l - minX) * scale,
    y: offsetY + (t - minY) * scale,
    width: Math.max(2, w * scale),
    height: Math.max(2, h * scale),
  });

  const items: MinimapProjectedRect[] = worldItems.map((item) => {
    const p = projectRect(item.left, item.top, item.width, item.height);
    return {
      id: item.id,
      name: item.name,
      ...p,
      fill: item.fill,
      isArtboard: item.isArtboard,
      isActive: item.isActive,
    };
  });

  const viewport = projectRect(
    viewportWorld.left,
    viewportWorld.top,
    viewportWorld.width,
    viewportWorld.height
  );

  return {
    scale,
    originX: minX,
    originY: minY,
    offsetX,
    offsetY,
    items,
    viewport,
  };
}

/**
 * Converts a pointer click/drag coordinate `(mx, my)` inside the minimap back into
 * infinite-canvas world coordinates so the studio can pan directly to that point.
 */
export function minimapPointToWorld(
  mx: number,
  my: number,
  projection: Pick<MinimapProjection, 'scale' | 'originX' | 'originY' | 'offsetX' | 'offsetY'>
): { x: number; y: number } {
  const safeScale = projection.scale > 0 ? projection.scale : 1;
  return {
    x: projection.originX + (mx - projection.offsetX) / safeScale,
    y: projection.originY + (my - projection.offsetY) / safeScale,
  };
}
