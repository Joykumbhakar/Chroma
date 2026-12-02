import {
  BG_01_PARAMS,
  RIBBON_INITIAL_WAVE_CLOCK,
  buildRibbonFieldCssGradient,
  buildRibbonGrainSvgUrl,
  buildSeededGrainTile,
  createBg01RibbonStops,
  generateRibbonFieldCanvasJs,
  renderRibbonFieldToContext,
} from './ribbonFieldEngine';

export type ChromaEngineType =
  | 'linear'
  | 'radial'
  | 'conic'
  | 'mesh'
  | 'blob'
  | 'aurora'
  | 'liquid'
  | 'stripes';

export type ChromaShape = 'rounded' | 'circle' | 'full' | 'text';
export type ChromaAnimStatus = 'playing' | 'paused' | 'stopped';
export type ChromaAnimStyle = 'drift' | 'pulse' | 'hue' | 'breathe';
export type ChromaPostFx = 'none' | 'grain' | 'halftone' | 'dither';
export type ChromaVisionSim = 'none' | 'protanopia' | 'deuteranopia' | 'tritanopia';

export type ChromaHandoffTarget =
  | 'svg'
  | 'css'
  | 'tailwind'
  | 'react'
  | 'vue'
  | 'svelte'
  | 'angular'
  | 'canvas'
  | 'swiftui'
  | 'compose'
  | 'xml'
  | 'kotlin'
  | 'java'
  | 'flutter'
  | 'rn';

export type ChromaHarmonyMode =
  | 'analogous'
  | 'triadic'
  | 'complementary'
  | 'split-complementary'
  | 'monochromatic';

export interface ChromaStop {
  r: number;
  g: number;
  b: number;
  a: number;
  pos: number;
}

export interface ChromaBlob {
  x: number;
  y: number;
  width: number;
  height: number;
  feather: number;
  opacity: number;
}

export interface ChromaMeshPoint {
  x: number;
  y: number;
}

export interface ChromaLayerSettings {
  angle: number;
  posX: number;
  posY: number;
  width: number;
  height: number;
  repeat: boolean;
  repeatSize?: number;
  speed: number;
  complexity: number;
  brightness: number;
  waves: number;
  meshCols: number;
  meshRows: number;
  meshPoints?: ChromaMeshPoint[];
  useBlobBg: boolean;
  blobBgHex: string;
  blobBgAlpha: number;
  blobs: ChromaBlob[];
  activeStopIdx: number;
  activeBlobIdx: number;
  /** Ribbon Field ('stripes') controls */
  softness?: number;
  wave?: number;
  distortion?: number;
  seed?: number;
  backdrop?: string;
}

export interface ChromaLayer {
  id: string;
  name: string;
  visible: boolean;
  type: ChromaEngineType;
  blendMode: string;
  opacity: number;
  stops: ChromaStop[];
  settings: ChromaLayerSettings;
}

export interface ChromaAnimState {
  status: ChromaAnimStatus;
  style: ChromaAnimStyle;
  speed: number;
  intensity: number;
  reverse?: boolean;
}

export interface ChromaPreset {
  name: string;
  colors: string[];
  type: ChromaEngineType;
  category?: 'apple' | 'mesh' | 'dark' | 'vibrant';
  /** Optional multi-layer recipe (e.g., BG_01 Ribbon Field, Oscellion Aurora Hero & Pro Magic mixes) */
  customLayers?: () => ChromaLayer[];
  /** Optional preset-level post-processing and animation defaults */
  postFx?: ChromaPostFx;
  fxIntensity?: number;
  animState?: Partial<ChromaAnimState>;
}

export interface ChromaWorkspaceSnapshot {
  layers: ChromaLayer[];
  activeLayerId: string;
  postFx: ChromaPostFx;
  fxIntensity: number;
  animState: ChromaAnimState;
  shape: ChromaShape;
}

export const CHROMA_WORKSPACES_KEY = 'chroma_studio_workspaces_v1';

export const CHROMA_APPLE_PRESETS: ChromaPreset[] = [
  {
    name: 'BG_01 · Ribbon Field',
    colors: ['#FFFFFF', '#5667FF', '#78B8F9', '#4D2FF9'],
    type: 'stripes',
    category: 'vibrant',
    postFx: 'grain',
    fxIntensity: BG_01_PARAMS.grain,
    animState: {
      status: 'playing',
      style: 'drift',
      speed: BG_01_PARAMS.speed,
      intensity: BG_01_PARAMS.motionAmount,
      reverse: BG_01_PARAMS.motionReverse,
    },
    customLayers: () => [
      createDefaultChromaLayer({
        name: 'BG_01 Ribbon Field',
        type: 'stripes',
        blendMode: 'normal',
        opacity: 1,
        stops: createBg01RibbonStops().map(({ r, g, b, a, pos }) => ({ r, g, b, a, pos })),
        settings: {
          angle: BG_01_PARAMS.angle,
          posX: BG_01_PARAMS.centerX,
          posY: BG_01_PARAMS.centerY,
          width: BG_01_PARAMS.scale,
          height: BG_01_PARAMS.scale,
          repeat: false,
          repeatSize: 25,
          speed: BG_01_PARAMS.speed,
          complexity: 50,
          brightness: 78,
          waves: 4,
          softness: BG_01_PARAMS.softness,
          wave: BG_01_PARAMS.wave,
          distortion: BG_01_PARAMS.distortion,
          seed: BG_01_PARAMS.seed,
          backdrop: BG_01_PARAMS.backdrop,
          meshCols: 3,
          meshRows: 3,
          meshPoints: ensureMeshPoints(3, 3),
          useBlobBg: false,
          blobBgHex: BG_01_PARAMS.backdrop,
          blobBgAlpha: 1,
          blobs: [
            { x: 30, y: 30, width: 50, height: 50, feather: 100, opacity: 1 },
            { x: 70, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
          ],
          activeStopIdx: 0,
          activeBlobIdx: 0,
        },
      }),
    ],
  },
  {
    name: 'Oscellion Aurora Hero',
    colors: ['#57C7FF', '#38F9D7', '#7B2CBF', '#314CEB'],
    type: 'aurora',
    category: 'vibrant',
    animState: {
      status: 'playing',
      style: 'drift',
      speed: 55,
      intensity: 54,
      reverse: false,
    },
    customLayers: () => [
      createDefaultChromaLayer({
        name: 'Aurora Hero Wave',
        type: 'aurora',
        blendMode: 'screen',
        opacity: 1,
        stops: [
          { r: 87, g: 199, b: 255, a: 1, pos: 0 },
          { r: 56, g: 249, b: 215, a: 0.96, pos: 34 },
          { r: 123, g: 44, b: 191, a: 1, pos: 68 },
          { r: 49, g: 76, b: 235, a: 1, pos: 100 },
        ],
        settings: {
          angle: 135,
          posX: 50,
          posY: 50,
          width: 75,
          height: 75,
          repeat: false,
          repeatSize: 25,
          speed: 55,
          complexity: 56,
          brightness: 84,
          waves: 5,
          softness: 46,
          distortion: 58,
          meshCols: 3,
          meshRows: 3,
          meshPoints: ensureMeshPoints(3, 3),
          useBlobBg: true,
          blobBgHex: '#050816',
          blobBgAlpha: 1,
          blobs: [
            { x: 30, y: 30, width: 50, height: 50, feather: 100, opacity: 1 },
            { x: 70, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
          ],
          activeStopIdx: 0,
          activeBlobIdx: 0,
        },
      }),
    ],
  },
  {
    name: 'Polar Borealis Crown',
    colors: ['#00F5D4', '#38BDF8', '#818CF8', '#C084FC'],
    type: 'aurora',
    category: 'vibrant',
    animState: {
      status: 'playing',
      style: 'drift',
      speed: 60,
      intensity: 58,
      reverse: false,
    },
    customLayers: () => [
      createDefaultChromaLayer({
        name: 'Borealis Crown Curtains',
        type: 'aurora',
        blendMode: 'screen',
        opacity: 1,
        stops: [
          { r: 0, g: 245, b: 212, a: 1, pos: 0 },
          { r: 56, g: 189, b: 248, a: 0.96, pos: 36 },
          { r: 129, g: 140, b: 248, a: 0.94, pos: 72 },
          { r: 192, g: 132, b: 252, a: 1, pos: 100 },
        ],
        settings: {
          angle: 124,
          posX: 50,
          posY: 48,
          width: 78,
          height: 78,
          repeat: false,
          repeatSize: 25,
          speed: 60,
          complexity: 64,
          brightness: 88,
          waves: 6,
          softness: 40,
          distortion: 72,
          meshCols: 3,
          meshRows: 3,
          meshPoints: ensureMeshPoints(3, 3),
          useBlobBg: true,
          blobBgHex: '#040B1A',
          blobBgAlpha: 1,
          blobs: [
            { x: 30, y: 30, width: 50, height: 50, feather: 100, opacity: 1 },
            { x: 70, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
          ],
          activeStopIdx: 0,
          activeBlobIdx: 0,
        },
      }),
    ],
  },
  {
    name: 'Oscellion Pro Magic',
    colors: ['#FF4D9D', '#8C52FF', '#00D2FF', '#FFE15D'],
    type: 'aurora',
    category: 'vibrant',
    customLayers: () => [
      createDefaultChromaLayer({
        name: 'Iridescent Overlay',
        type: 'radial',
        blendMode: 'overlay',
        opacity: 0.72,
        stops: [
          { r: 255, g: 225, b: 93, a: 0.9, pos: 0 },
          { r: 255, g: 77, b: 157, a: 0.65, pos: 52 },
          { r: 0, g: 210, b: 255, a: 0, pos: 100 },
        ],
        settings: {
          angle: 135,
          posX: 74,
          posY: 26,
          width: 82,
          height: 82,
          repeat: false,
          repeatSize: 25,
          speed: 50,
          complexity: 50,
          brightness: 76,
          waves: 4,
          meshCols: 3,
          meshRows: 3,
          meshPoints: ensureMeshPoints(3, 3),
          useBlobBg: false,
          blobBgHex: '#0D1117',
          blobBgAlpha: 1,
          blobs: [
            { x: 35, y: 35, width: 45, height: 45, feather: 100, opacity: 1 },
            { x: 65, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
          ],
          activeStopIdx: 0,
          activeBlobIdx: 0,
        },
      }),
      createDefaultChromaLayer({
        name: 'Pro Magic Aurora',
        type: 'aurora',
        blendMode: 'screen',
        opacity: 1,
        stops: [
          { r: 255, g: 77, b: 157, a: 1, pos: 0 },
          { r: 140, g: 82, b: 255, a: 1, pos: 50 },
          { r: 0, g: 210, b: 255, a: 1, pos: 100 },
        ],
        settings: {
          angle: 135,
          posX: 50,
          posY: 50,
          width: 70,
          height: 70,
          repeat: false,
          repeatSize: 25,
          speed: 62,
          complexity: 58,
          brightness: 84,
          waves: 5,
          softness: 44,
          distortion: 54,
          meshCols: 3,
          meshRows: 3,
          meshPoints: ensureMeshPoints(3, 3),
          useBlobBg: false,
          blobBgHex: '#0D1117',
          blobBgAlpha: 1,
          blobs: [
            { x: 35, y: 35, width: 45, height: 45, feather: 100, opacity: 1 },
            { x: 65, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
          ],
          activeStopIdx: 0,
          activeBlobIdx: 0,
        },
      }),
    ],
  },
  { name: 'iOS 18 Aura', colors: ['#FF2C55', '#007BFF', '#FFD60A'], type: 'aurora', category: 'apple' },
  { name: 'macOS Monterey', colors: ['#D8315B', '#FF6B6B', '#0A2463', '#3E92CC'], type: 'blob', category: 'apple' },
  { name: 'Siri Glass', colors: ['#45D4FF', '#FF2C55', '#32D74B', '#5E5CE6'], type: 'mesh', category: 'mesh' },
  { name: 'Apple Intelligence', colors: ['#FF2D55', '#AF52DE', '#007AFF', '#FF9500'], type: 'mesh', category: 'apple' },
  { name: 'Apple Card', colors: ['#E5E5EA', '#FFFFFF', '#D1D1D6'], type: 'linear', category: 'apple' },
  { name: 'iPhone 16 Pro', colors: ['#C5A880', '#4A4036', '#141416'], type: 'radial', category: 'dark' },
  { name: 'iMac Sky Blue', colors: ['#29A1E6', '#8CE0FF', '#EAF5FF'], type: 'linear', category: 'apple' },
  { name: 'Vision Pro Spatial', colors: ['#171717', '#00F0FF', '#FF0055'], type: 'blob', category: 'dark' },
  { name: 'Liquid Mercury', colors: ['#38BDF8', '#818CF8', '#C084FC'], type: 'liquid', category: 'mesh' },
  { name: 'Solar Flare', colors: ['#FF512F', '#F09819', '#FF2D55'], type: 'conic', category: 'vibrant' },
  { name: 'Northern Lights', colors: ['#00F5D4', '#00BBF9', '#9B5DE5'], type: 'aurora', category: 'vibrant' },
  { name: 'Midnight Obsidian', colors: ['#1E293B', '#0F172A', '#000000'], type: 'radial', category: 'dark' },
  { name: 'Sequoia Borealis Pro', colors: ['#00F5D4', '#0A84FF', '#5E5CE6', '#FF375F'], type: 'aurora', category: 'apple' },
  { name: 'visionOS Spatial Glass', colors: ['#E0F2FE', '#38BDF8', '#818CF8', '#1E1B4B'], type: 'mesh', category: 'mesh' },
  { name: 'Solar Flare Aurora', colors: ['#FFD60A', '#FF9F0A', '#FF375F', '#5E5CE6'], type: 'aurora', category: 'vibrant' },
  { name: 'Titanium Cyber Ribbon', colors: ['#F5F5F7', '#38BDF8', '#0A84FF', '#0F172A'], type: 'stripes', category: 'dark' },
];

export function clampNum(v: number, min: number, max: number): number {
  return Math.min(Math.max(v, min), max);
}

export function createChromaId(prefix = 'cl'): string {
  return `${prefix}_${Math.random().toString(36).slice(2, 10)}`;
}

export function hsvToRgb(h: number, s: number, v: number): [number, number, number] {
  const hh = ((h % 1) + 1) % 1;
  const i = Math.floor(hh * 6);
  const f = hh * 6 - i;
  const p = v * (1 - s);
  const q = v * (1 - f * s);
  const t = v * (1 - (1 - f) * s);
  let r = 0;
  let g = 0;
  let b = 0;
  switch (i % 6) {
    case 0:
      r = v;
      g = t;
      b = p;
      break;
    case 1:
      r = q;
      g = v;
      b = p;
      break;
    case 2:
      r = p;
      g = v;
      b = t;
      break;
    case 3:
      r = p;
      g = q;
      b = v;
      break;
    case 4:
      r = t;
      g = p;
      b = v;
      break;
    case 5:
      r = v;
      g = p;
      b = q;
      break;
  }
  return [Math.round(r * 255), Math.round(g * 255), Math.round(b * 255)];
}

export function rgbToHsv(r: number, g: number, b: number): [number, number, number] {
  const rn = r / 255;
  const gn = g / 255;
  const bn = b / 255;
  const max = Math.max(rn, gn, bn);
  const min = Math.min(rn, gn, bn);
  const d = max - min;
  const s = max === 0 ? 0 : d / max;
  const v = max;
  let h = 0;
  if (max !== min) {
    switch (max) {
      case rn:
        h = (gn - bn) / d + (gn < bn ? 6 : 0);
        break;
      case gn:
        h = (bn - rn) / d + 2;
        break;
      case bn:
        h = (rn - gn) / d + 4;
        break;
    }
    h /= 6;
  }
  return [h, s, v];
}

export function rgbToHex(r: number, g: number, b: number): string {
  const cr = clampNum(Math.round(r), 0, 255);
  const cg = clampNum(Math.round(g), 0, 255);
  const cb = clampNum(Math.round(b), 0, 255);
  return ((1 << 24) + (cr << 16) + (cg << 8) + cb).toString(16).slice(1).toUpperCase();
}

export function hexToRgb(hex: string): [number, number, number] | null {
  let clean = hex.trim().replace(/^#/, '');
  if (clean.length === 3) {
    clean = clean[0] + clean[0] + clean[1] + clean[1] + clean[2] + clean[2];
  }
  const match = clean.match(/^([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i);
  if (!match) return null;
  return [parseInt(match[1], 16), parseInt(match[2], 16), parseInt(match[3], 16)];
}

export function getRelativeLuminance(r: number, g: number, b: number): number {
  const [rn, gn, bn] = [r, g, b].map((v) => {
    const n = clampNum(v, 0, 255) / 255;
    return n <= 0.03928 ? n / 12.92 : Math.pow((n + 0.055) / 1.055, 2.4);
  });
  return rn * 0.2126 + gn * 0.7152 + bn * 0.0722;
}

export function computeContrastRatio(
  fg: [number, number, number],
  bg: [number, number, number] = [5, 5, 5]
): number {
  const lumA = getRelativeLuminance(fg[0], fg[1], fg[2]);
  const lumB = getRelativeLuminance(bg[0], bg[1], bg[2]);
  return (Math.max(lumA, lumB) + 0.05) / (Math.min(lumA, lumB) + 0.05);
}

export function autoFixStopContrast(
  stop: ChromaStop,
  bg: [number, number, number] = [5, 5, 5],
  minRatio = 4.5
): ChromaStop {
  const next = { ...stop };
  let guard = 24;
  while (guard > 0) {
    const ratio = computeContrastRatio([next.r, next.g, next.b], bg);
    if (ratio >= minRatio) break;
    const [h, s, v] = rgbToHsv(next.r, next.g, next.b);
    const nv = Math.min(1, v + 0.06);
    const ns = Math.max(0, s - 0.05);
    const [r, g, b] = hsvToRgb(h, ns, nv);
    next.r = r;
    next.g = g;
    next.b = b;
    guard -= 1;
  }
  return next;
}

export function generateHarmonyStops(
  base: ChromaStop,
  mode?: ChromaHarmonyMode
): ChromaStop[] {
  const [h, s, v] = rgbToHsv(base.r, base.g, base.b);
  const chosen: ChromaHarmonyMode =
    mode ??
    (Math.random() > 0.66 ? 'analogous' : Math.random() > 0.33 ? 'triadic' : 'complementary');

  const mk = (hh: number, ss: number, vv: number, pos: number): ChromaStop => {
    const [r, g, b] = hsvToRgb(((hh % 1) + 1) % 1, clampNum(ss, 0, 1), clampNum(vv, 0, 1));
    return { r, g, b, a: base.a ?? 1, pos };
  };

  if (chosen === 'analogous') {
    return [
      mk(h, s, v, 0),
      mk(h + 0.08, s, Math.min(1, v + 0.08), 50),
      mk(h + 0.16, Math.max(0.15, s - 0.15), Math.min(1, v + 0.16), 100),
    ];
  }
  if (chosen === 'triadic') {
    return [mk(h, s, v, 0), mk(h + 0.333, s, v, 50), mk(h + 0.667, s, v, 100)];
  }
  if (chosen === 'split-complementary') {
    return [
      mk(h, s, v, 0),
      mk(h + 0.416, Math.min(1, s + 0.05), v, 50),
      mk(h + 0.583, Math.min(1, s + 0.05), v, 100),
    ];
  }
  if (chosen === 'monochromatic') {
    return [
      mk(h, Math.min(1, s + 0.15), Math.max(0.2, v - 0.25), 0),
      mk(h, s, v, 50),
      mk(h, Math.max(0.12, s - 0.35), Math.min(1, v + 0.25), 100),
    ];
  }
  // complementary
  return [
    mk(h, s, v, 0),
    mk(h + 0.25, Math.max(0.2, s - 0.15), Math.min(1, v + 0.08), 50),
    mk(h + 0.5, s, v, 100),
  ];
}

/**
 * Interpolates a smooth color stop at `pos` (0..100) from existing stops.
 */
export function interpolateStopAtPosition(stops: ChromaStop[], pos: number): ChromaStop {
  const clampedPos = clampNum(Math.round(pos), 0, 100);
  if (!stops.length) {
    return { r: 0, g: 122, b: 255, a: 1, pos: clampedPos };
  }
  const sorted = [...stops].sort((a, b) => a.pos - b.pos);
  if (clampedPos <= sorted[0].pos) {
    return { ...sorted[0], pos: clampedPos };
  }
  const last = sorted[sorted.length - 1];
  if (clampedPos >= last.pos) {
    return { ...last, pos: clampedPos };
  }
  for (let i = 0; i < sorted.length - 1; i++) {
    const left = sorted[i];
    const right = sorted[i + 1];
    if (clampedPos >= left.pos && clampedPos <= right.pos) {
      const span = Math.max(1, right.pos - left.pos);
      const t = (clampedPos - left.pos) / span;
      return {
        r: Math.round(left.r + (right.r - left.r) * t),
        g: Math.round(left.g + (right.g - left.g) * t),
        b: Math.round(left.b + (right.b - left.b) * t),
        a: Number((left.a + (right.a - left.a) * t).toFixed(2)),
        pos: clampedPos,
      };
    }
  }
  return { ...sorted[0], pos: clampedPos };
}

/**
 * Reverses color stop positions (0% <-> 100%) and order.
 */
export function reverseChromaStops(stops: ChromaStop[]): ChromaStop[] {
  if (stops.length <= 1) return stops.map((s) => ({ ...s }));
  return [...stops]
    .reverse()
    .map((s) => ({ ...s, pos: clampNum(100 - Math.round(s.pos), 0, 100) }));
}

/**
 * Distributes color stops evenly from 0% to 100% preserving their sorted order.
 */
export function distributeChromaStopsEvenly(stops: ChromaStop[]): ChromaStop[] {
  if (stops.length <= 1) return stops.map((s) => ({ ...s, pos: 0 }));
  const sorted = [...stops].sort((a, b) => a.pos - b.pos);
  return sorted.map((s, idx) => ({
    ...s,
    pos: Math.round((idx / (sorted.length - 1)) * 100),
  }));
}

/**
 * Ensures `cols * rows` 2D mesh control points exist in 0..100 coordinates.
 */
export function ensureMeshPoints(
  cols: number,
  rows: number,
  existing?: ChromaMeshPoint[],
  jitter = 0
): ChromaMeshPoint[] {
  const c = Math.max(2, cols || 3);
  const r = Math.max(2, rows || 3);
  const total = c * r;
  return Array.from({ length: total }, (_, i) => {
    if (existing && existing[i] && jitter === 0) {
      return {
        x: clampNum(Math.round(existing[i].x), 0, 100),
        y: clampNum(Math.round(existing[i].y), 0, 100),
      };
    }
    const col = i % c;
    const row = Math.floor(i / c);
    const baseX = Math.round((col / (c - 1)) * 100);
    const baseY = Math.round((row / (r - 1)) * 100);
    if (jitter <= 0) {
      return { x: baseX, y: baseY };
    }
    const jx = Math.round((Math.random() - 0.5) * 2 * jitter);
    const jy = Math.round((Math.random() - 0.5) * 2 * jitter);
    return {
      x: clampNum(baseX + jx, 4, 96),
      y: clampNum(baseY + jy, 4, 96),
    };
  });
}

/**
 * Computes optimal high-DPI canvas dimensions that preserve a target object or artboard aspect ratio.
 */
export function computeTargetRenderDimensions(
  targetWidth?: number,
  targetHeight?: number,
  maxDim = 1200
): { width: number; height: number } {
  const w = targetWidth && targetWidth > 10 ? targetWidth : 1080;
  const h = targetHeight && targetHeight > 10 ? targetHeight : 720;
  const ratio = w / h;
  if (ratio >= 1) {
    const outW = clampNum(Math.round(maxDim), 320, 2400);
    const outH = clampNum(Math.round(outW / ratio), 200, 2400);
    return { width: outW, height: outH };
  }
  const outH = clampNum(Math.round(maxDim), 320, 2400);
  const outW = clampNum(Math.round(outH * ratio), 200, 2400);
  return { width: outW, height: outH };
}

export function generatePromptPalette(promptInput: string): ChromaPreset {
  const prompt = promptInput.trim().toLowerCase();
  if (prompt.includes('cyberpunk') || prompt.includes('neon') || prompt.includes('synth')) {
    return { name: 'AI: Cyberpunk', colors: ['#FF00EA', '#00E1FF', '#4300FF'], type: 'mesh' };
  }
  if (prompt.includes('ocean') || prompt.includes('sea') || prompt.includes('water') || prompt.includes('aqua')) {
    return { name: 'AI: Ocean', colors: ['#0077BE', '#00A3CC', '#00C1D4'], type: 'liquid' };
  }
  if (prompt.includes('forest') || prompt.includes('nature') || prompt.includes('green') || prompt.includes('moss')) {
    return { name: 'AI: Forest', colors: ['#134E5E', '#71B280', '#228B22'], type: 'aurora' };
  }
  if (prompt.includes('sunset') || prompt.includes('dusk') || prompt.includes('fire') || prompt.includes('warm')) {
    return { name: 'AI: Sunset', colors: ['#FF512F', '#DD2476', '#F12711'], type: 'blob' };
  }
  if (prompt.includes('calm') || prompt.includes('morning') || prompt.includes('fog') || prompt.includes('cloud')) {
    return { name: 'AI: Calm', colors: ['#E0EAFC', '#CFDEF3', '#FFFFFF'], type: 'radial' };
  }
  if (prompt.includes('gold') || prompt.includes('luxury') || prompt.includes('amber')) {
    return { name: 'AI: Luxury', colors: ['#1C1C1E', '#D4AF37', '#F7E7CE'], type: 'linear' };
  }
  // Deterministic hash-seeded vibrant palette for any other phrase
  let hash = 0;
  for (let i = 0; i < prompt.length; i++) {
    hash = (hash * 31 + prompt.charCodeAt(i)) >>> 0;
  }
  const h1 = ((hash % 360) / 360) % 1;
  const h2 = (h1 + 0.14) % 1;
  const h3 = (h1 + 0.52) % 1;
  const types: ChromaEngineType[] = ['linear', 'mesh', 'blob', 'liquid', 'aurora'];
  const c1 = `#${rgbToHex(...hsvToRgb(h1, 0.78, 0.92))}`;
  const c2 = `#${rgbToHex(...hsvToRgb(h2, 0.72, 0.95))}`;
  const c3 = `#${rgbToHex(...hsvToRgb(h3, 0.68, 0.88))}`;
  return {
    name: `AI: ${promptInput.trim().slice(0, 14) || 'Custom'}`,
    colors: [c1, c2, c3],
    type: types[hash % types.length],
  };
}

export function createDefaultChromaLayer(opts: Partial<ChromaLayer> = {}): ChromaLayer {
  const defaultStops: ChromaStop[] = [
    { r: 0, g: 122, b: 255, a: 1, pos: 0 },
    { r: 94, g: 92, b: 230, a: 1, pos: 100 },
  ];
  const defaultSettings: ChromaLayerSettings = {
    angle: 135,
    posX: 50,
    posY: 50,
    width: 70,
    height: 70,
    repeat: false,
    repeatSize: 25,
    speed: 50,
    complexity: 50,
    brightness: 72,
    waves: 4,
    meshCols: 3,
    meshRows: 3,
    meshPoints: ensureMeshPoints(3, 3),
    useBlobBg: false,
    blobBgHex: '#000000',
    blobBgAlpha: 1,
    blobs: [
      { x: 35, y: 35, width: 45, height: 45, feather: 100, opacity: 1 },
      { x: 65, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
    ],
    activeStopIdx: 0,
    activeBlobIdx: 0,
    softness: 24,
    wave: 14,
    distortion: 28,
    seed: BG_01_PARAMS.seed,
    backdrop: BG_01_PARAMS.backdrop,
  };
  const mergedCols = opts.settings?.meshCols ?? defaultSettings.meshCols;
  const mergedRows = opts.settings?.meshRows ?? defaultSettings.meshRows;
  return {
    id: opts.id || createChromaId(),
    name: opts.name || 'Layer 1',
    visible: opts.visible !== undefined ? opts.visible : true,
    type: opts.type || 'linear',
    blendMode: opts.blendMode || 'normal',
    opacity: opts.opacity !== undefined ? opts.opacity : 1,
    stops: opts.stops ? opts.stops.map((s) => ({ ...s })) : defaultStops,
    settings: {
      ...defaultSettings,
      ...(opts.settings || {}),
      meshPoints: ensureMeshPoints(
        mergedCols,
        mergedRows,
        opts.settings?.meshPoints
      ),
      blobs: opts.settings?.blobs
        ? opts.settings.blobs.map((b) => ({ ...b }))
        : defaultSettings.blobs,
    },
  };
}

export function buildPresetLayers(preset: ChromaPreset): ChromaLayer[] {
  if (preset.customLayers) {
    return preset.customLayers();
  }
  const stops: ChromaStop[] = preset.colors.map((c, i) => {
    const [r, g, b] = hexToRgb(c) || [0, 122, 255];
    const pos = preset.colors.length > 1 ? Math.round((i / (preset.colors.length - 1)) * 100) : 0;
    return { r, g, b, a: 1, pos };
  });

  const blobs: ChromaBlob[] = [
    { x: 32, y: 31, width: 45, height: 45, feather: 100, opacity: 1 },
    { x: 66, y: 62, width: 55, height: 55, feather: 100, opacity: 1 },
  ];
  if (stops.length > 2) blobs.push({ x: 52, y: 60, width: 70, height: 70, feather: 100, opacity: 1 });
  if (stops.length > 3) blobs.push({ x: 75, y: 30, width: 48, height: 48, feather: 100, opacity: 1 });

  let finalStops = stops;
  if (preset.type === 'mesh') {
    const total = 9;
    finalStops = Array.from({ length: total }, (_, i) => {
      const base = stops[i % stops.length];
      return { ...base, pos: Math.round((i / (total - 1)) * 100) };
    });
  }

  return [
    createDefaultChromaLayer({
      name: preset.name,
      type: preset.type,
      blendMode: preset.type === 'aurora' ? 'screen' : 'normal',
      stops: finalStops,
      settings: {
        angle: 135,
        posX: 50,
        posY: 50,
        width: 70,
        height: 70,
        repeat: false,
        repeatSize: 25,
        speed: preset.type === 'aurora' ? 56 : 50,
        complexity: preset.type === 'aurora' ? 56 : 50,
        brightness: preset.type === 'aurora' ? 84 : 72,
        waves: preset.type === 'aurora' ? 5 : 4,
        softness: preset.type === 'aurora' ? 46 : 24,
        distortion: preset.type === 'aurora' ? 58 : 28,
        meshCols: 3,
        meshRows: 3,
        meshPoints: ensureMeshPoints(3, 3),
        useBlobBg: preset.type === 'blob',
        blobBgHex: preset.type === 'aurora' ? '#050816' : preset.colors[0] || '#0A0A0C',
        blobBgAlpha: 1,
        blobs,
        activeStopIdx: 0,
        activeBlobIdx: 0,
      },
    }),
  ];
}

export function buildLayerCss(layer: ChromaLayer, forExport = false): string {
  if (!layer.visible && !forExport) return 'none';
  if (!layer.stops.length) return 'none';
  const sorted = [...layer.stops].sort((a, b) => a.pos - b.pos);
  const repeatScale = layer.settings.repeat
    ? clampNum(layer.settings.repeatSize ?? 25, 10, 50) / 100
    : 1;
  const stopsStr = sorted
    .map(
      (s) =>
        `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a}) ${Number(
          (s.pos * repeatScale).toFixed(1)
        )}%`
    )
    .join(', ');

  switch (layer.type) {
    case 'linear':
      return `${layer.settings.repeat ? 'repeating-' : ''}linear-gradient(${layer.settings.angle}deg, ${stopsStr})`;
    case 'radial': {
      const rw = layer.settings.width ?? 70;
      const rh = layer.settings.height ?? 70;
      return `${layer.settings.repeat ? 'repeating-' : ''}radial-gradient(ellipse ${rw}% ${rh}% at ${layer.settings.posX}% ${layer.settings.posY}%, ${stopsStr})`;
    }
    case 'conic': {
      const first = sorted[0];
      const last = sorted[sorted.length - 1];
      const prefix = layer.settings.repeat ? 'repeating-' : '';
      const endPct = Number((100 * repeatScale).toFixed(1));
      const needsSeamlessTail =
        !layer.settings.repeat &&
        last.pos < 98 &&
        (first.r !== last.r || first.g !== last.g || first.b !== last.b);
      const tail = needsSeamlessTail
        ? `, rgba(${Math.round(first.r)},${Math.round(first.g)},${Math.round(first.b)},${first.a}) ${endPct}%`
        : '';
      return `${prefix}conic-gradient(from ${layer.settings.angle}deg at ${layer.settings.posX}% ${layer.settings.posY}%, ${stopsStr}${tail})`;
    }
    case 'blob':
    case 'liquid': {
      let bgStr = '';
      if (layer.settings.blobs.length > 0) {
        bgStr = layer.settings.blobs
          .map((b, i) => {
            const s = layer.stops[i] || layer.stops[0];
            const w = b.width ?? 40;
            const h = b.height ?? 40;
            const f = b.feather ?? 100;
            const o = b.opacity ?? 1;
            const hardStop = clampNum(100 - f, 0, 100);
            const alpha = +(s.a * o).toFixed(3);
            return `radial-gradient(ellipse ${w}% ${h}% at ${b.x}% ${b.y}%, rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${alpha}) 0%, rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${alpha}) ${hardStop}%, transparent 100%)`;
          })
          .join(', ');
      }
      if (layer.settings.useBlobBg && forExport) {
        const [r, g, b] = hexToRgb(layer.settings.blobBgHex || '#000000') || [0, 0, 0];
        const a = layer.settings.blobBgAlpha ?? 1;
        const bgGrad = `linear-gradient(0deg, rgba(${r},${g},${b},${a}), rgba(${r},${g},${b},${a}))`;
        bgStr = bgStr ? `${bgStr}, ${bgGrad}` : bgGrad;
      }
      return bgStr || 'none';
    }
    case 'mesh': {
      const c = Math.max(2, layer.settings.meshCols || 3);
      const r = Math.max(2, layer.settings.meshRows || 3);
      const pts = ensureMeshPoints(c, r, layer.settings.meshPoints);
      const sz = Math.round(165 / Math.max(c, r));
      const nodesCss = layer.stops
        .map((s, i) => {
          const pt = pts[i] || {
            x: Math.round(((i % c) / (c - 1)) * 100),
            y: Math.round((Math.floor(i / c) / (r - 1)) * 100),
          };
          return `radial-gradient(circle at ${pt.x}% ${pt.y}%, rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a}) 0%, transparent ${sz}%)`;
        })
        .join(', ');
      const first = layer.stops[0];
      const last = layer.stops[layer.stops.length - 1] || first;
      const baseWash = `linear-gradient(135deg, rgba(${Math.round(first.r)},${Math.round(first.g)},${Math.round(first.b)},${+(first.a * 0.55).toFixed(2)}) 0%, rgba(${Math.round(last.r)},${Math.round(last.g)},${Math.round(last.b)},${+(last.a * 0.55).toFixed(2)}) 100%)`;
      return `${nodesCss}, ${baseWash}`;
    }
    case 'aurora': {
      const nW = clampNum(Math.round(layer.settings.waves || 4), 1, 8);
      const bri = clampNum((layer.settings.brightness ?? 78) / 100, 0.2, 1);
      const softnessNorm = clampNum((layer.settings.softness ?? 46) / 100, 0, 1);
      const offX = clampNum(layer.settings.posX ?? 50, 0, 100) - 50;
      const offY = clampNum(layer.settings.posY ?? 50, 0, 100) - 50;
      const plumes: string[] = [];
      for (let wi = 0; wi < nW; wi++) {
        const pct = nW === 1 ? 50 : (wi / (nW - 1)) * 100;
        const s = interpolateStopAtPosition(layer.stops, pct);
        const cx = clampNum(Math.round(14 + (wi / Math.max(1, nW - 1)) * 72 + offX * 0.65), 4, 96);
        const cy = clampNum(
          Math.round(26 + Math.sin(wi * 1.45 + 0.4) * 20 + (wi % 2 === 0 ? -4 : 12) + offY * 0.65),
          4,
          96
        );
        const rx = Math.round(44 + (wi % 2) * 16 + softnessNorm * 16);
        const ry = Math.round(32 + ((wi + 1) % 2) * 12 + softnessNorm * 14);
        const aCore = +(s.a * bri * 0.9).toFixed(3);
        const aMid = +(s.a * bri * 0.46).toFixed(3);
        plumes.push(
          `radial-gradient(ellipse ${rx}% ${ry}% at ${cx}% ${cy}%, rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${aCore}) 0%, rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${aMid}) 46%, transparent ${Math.round(74 + softnessNorm * 16)}%)`
        );
      }
      const first = layer.stops[0];
      const last = layer.stops[layer.stops.length - 1] || first;
      const skyWash = `linear-gradient(${layer.settings.angle ?? 135}deg, rgba(${Math.round(first.r * 0.45)},${Math.round(first.g * 0.45)},${Math.round(first.b * 0.55)},${+(bri * 0.58).toFixed(2)}) 0%, ${stopsStr}, rgba(${Math.round(last.r * 0.35)},${Math.round(last.g * 0.35)},${Math.round(last.b * 0.5)},${+(bri * 0.52).toFixed(2)}) 100%)`;
      if (layer.settings.useBlobBg && forExport) {
        const [br, bg, bb] = hexToRgb(layer.settings.blobBgHex || '#050816') || [5, 8, 22];
        const ba = layer.settings.blobBgAlpha ?? 1;
        const baseSky = `linear-gradient(0deg, rgba(${br},${bg},${bb},${ba}), rgba(${br},${bg},${bb},${ba}))`;
        return `${plumes.join(', ')}, ${skyWash}, ${baseSky}`;
      }
      return `${plumes.join(', ')}, ${skyWash}`;
    }
    case 'stripes': {
      return buildRibbonFieldCssGradient(
        layer.stops,
        layer.settings.angle ?? 32,
        layer.settings.softness ?? 24
      );
    }
    default:
      return 'none';
  }
}

export interface LayerBackgroundParts {
  backgroundImage: string;
  backgroundColor?: string;
}

/**
 * Splits a Chroma layer's CSS into non-shorthand `backgroundImage` and optional
 * `backgroundColor` so React never mixes shorthand `background` with longhand
 * `backgroundSize` / `backgroundPosition` during animated rerenders.
 */
export function buildLayerBackgroundParts(layer: ChromaLayer, forExport = false): LayerBackgroundParts {
  if (!layer.visible && !forExport) return { backgroundImage: 'none' };
  if (!layer.stops.length) return { backgroundImage: 'none' };

  if (layer.type === 'blob' || layer.type === 'liquid') {
    let imageStr = 'none';
    if (layer.settings.blobs.length > 0) {
      imageStr = layer.settings.blobs
        .map((b, i) => {
          const s = layer.stops[i] || layer.stops[0];
          const w = b.width ?? 40;
          const h = b.height ?? 40;
          const f = b.feather ?? 100;
          const o = b.opacity ?? 1;
          const hardStop = clampNum(100 - f, 0, 100);
          const alpha = +(s.a * o).toFixed(3);
          return `radial-gradient(ellipse ${w}% ${h}% at ${b.x}% ${b.y}%, rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${alpha}) 0%, rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${alpha}) ${hardStop}%, transparent 100%)`;
        })
        .join(', ');
    }
    let backgroundColor: string | undefined;
    if (layer.settings.useBlobBg) {
      const [r, g, b] = hexToRgb(layer.settings.blobBgHex || '#000000') || [0, 0, 0];
      const a = layer.settings.blobBgAlpha ?? 1;
      backgroundColor = `rgba(${r},${g},${b},${a})`;
    }
    return { backgroundImage: imageStr, backgroundColor };
  }

  return { backgroundImage: buildLayerCss(layer, forExport) };
}

export interface ChromaHandoffOptions {
  shape?: ChromaShape;
  textContent?: string;
  postFx?: ChromaPostFx;
  fxIntensity?: number;
}

function escapeXmlText(input: string): string {
  return input
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function swiftBlendMode(blendMode: string): string {
  switch (blendMode) {
    case 'multiply':
      return '.multiply';
    case 'screen':
      return '.screen';
    case 'overlay':
      return '.overlay';
    case 'darken':
      return '.darken';
    case 'lighten':
      return '.lighten';
    case 'color-dodge':
      return '.colorDodge';
    case 'color-burn':
      return '.colorBurn';
    case 'hard-light':
      return '.hardLight';
    case 'soft-light':
      return '.softLight';
    case 'difference':
      return '.difference';
    case 'exclusion':
      return '.exclusion';
    default:
      return '.normal';
  }
}

export function generateChromaHandoffCode(
  target: ChromaHandoffTarget,
  layers: ChromaLayer[],
  animState: ChromaAnimState = { status: 'stopped', style: 'drift', speed: 50, intensity: 50 },
  isDarkOrLegacy: boolean | Record<string, unknown> = true,
  options: ChromaHandoffOptions = {}
): string {
  const isDark = typeof isDarkOrLegacy === 'boolean' ? isDarkOrLegacy : true;
  const shape: ChromaShape = options.shape ?? 'full';
  const textContent = (options.textContent?.trim() || 'CHROMA').slice(0, 64);

  const visibleLayers = [...layers].reverse().filter((l) => l.visible);
  const bgColor = isDark ? '#0D1117' : '#F8FAFC';
  const hasAnim = animState.status !== 'stopped';
  const aSpeed = Math.max(1, Math.round(30 - (animState.speed / 100) * 28));
  const intensity = animState.intensity;
  const hasLiquid = visibleLayers.some((l) => l.type === 'liquid');

  const formatStopColors = (l: ChromaLayer) => {
    const stops = [...l.stops].sort((a, b) => a.pos - b.pos);
    const hexAlpha = (s: ChromaStop) =>
      `${Math.round(s.a * 255).toString(16).padStart(2, '0').toUpperCase()}${rgbToHex(s.r, s.g, s.b)}`;
    return {
      stops,
      rnColors: stops.map((s) => `'rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a})'`).join(', '),
      swiftUIColors: stops
        .map(
          (s) =>
            `Color(red: ${(s.r / 255).toFixed(2)}, green: ${(s.g / 255).toFixed(2)}, blue: ${(s.b / 255).toFixed(2)}, opacity: ${s.a})`
        )
        .join(', '),
      composeColors: stops.map((s) => `Color(0x${hexAlpha(s)})`).join(', '),
      flutterColors: stops.map((s) => `Color(0x${hexAlpha(s)})`).join(', '),
      xmlColors:
        stops.length >= 2
          ? `android:startColor="#${hexAlpha(stops[0])}"\n        android:endColor="#${hexAlpha(stops[stops.length - 1])}"${
              stops.length > 2
                ? `\n        android:centerColor="#${hexAlpha(stops[Math.floor(stops.length / 2)])}"`
                : ''
            }`
          : '',
      kotlinColors: `intArrayOf(${stops.map((s) => `Color.parseColor("#${hexAlpha(s)}")`).join(', ')})`,
      javaColors: `new int[]{${stops.map((s) => `Color.parseColor("#${hexAlpha(s)}")`).join(', ')}}`,
    };
  };

  if (target === 'svg') {
    const defs: string[] = [];
    const body: string[] = [];
    if (hasLiquid) {
      defs.push(
        `    <filter id="liquid-filter">\n      <feGaussianBlur in="SourceGraphic" stdDeviation="12" result="blur" />\n      <feColorMatrix in="blur" mode="matrix" values="1 0 0 0 0  0 1 0 0 0  0 0 1 0 0  0 0 0 18 -7" result="liquid" />\n      <feBlend in="SourceGraphic" in2="liquid" />\n    </filter>`
      );
    }
    if (shape === 'circle') {
      defs.push(`    <clipPath id="shape-clip"><circle cx="540" cy="540" r="540" /></clipPath>`);
    } else if (shape === 'rounded') {
      defs.push(`    <clipPath id="shape-clip"><rect width="1080" height="1080" rx="48" ry="48" /></clipPath>`);
    }

    visibleLayers.forEach((l, i) => {
      const sorted = [...l.stops].sort((a, b) => a.pos - b.pos);
      const stopTags = sorted
        .map(
          (s) =>
            `      <stop offset="${s.pos}%" stop-color="#${rgbToHex(s.r, s.g, s.b)}" stop-opacity="${s.a}" />`
        )
        .join('\n');
      const id = `chroma-grad-${i}`;
      if (l.type === 'radial' || l.type === 'blob' || l.type === 'liquid' || l.type === 'mesh') {
        defs.push(
          `    <radialGradient id="${id}" cx="${l.settings.posX}%" cy="${l.settings.posY}%" r="${Math.max(45, l.settings.width)}%">\n${stopTags}\n    </radialGradient>`
        );
      } else {
        const rad = ((l.settings.angle - 90) * Math.PI) / 180;
        const x1 = Math.round(50 - Math.cos(rad) * 50);
        const y1 = Math.round(50 - Math.sin(rad) * 50);
        const x2 = Math.round(50 + Math.cos(rad) * 50);
        const y2 = Math.round(50 + Math.sin(rad) * 50);
        defs.push(
          `    <linearGradient id="${id}" x1="${x1}%" y1="${y1}%" x2="${x2}%" y2="${y2}%">\n${stopTags}\n    </linearGradient>`
        );
      }

      const filterAttr = l.type === 'liquid' ? ' filter="url(#liquid-filter)"' : '';
      const blendStyle = l.blendMode !== 'normal' ? ` style="mix-blend-mode:${l.blendMode}"` : '';
      if (shape === 'text' && i === visibleLayers.length - 1) {
        body.push(
          `  <text x="50%" y="54%" text-anchor="middle" font-family="-apple-system, BlinkMacSystemFont, sans-serif" font-weight="900" font-size="140" fill="url(#${id})" opacity="${l.opacity}">${escapeXmlText(textContent)}</text>`
        );
      } else if (l.type === 'blob' || l.type === 'liquid') {
        const blobsSvg = l.settings.blobs
          .map((b, bi) => {
            const st = l.stops[bi] || l.stops[0];
            return `    <ellipse cx="${Math.round(b.x * 10.8)}" cy="${Math.round(b.y * 10.8)}" rx="${Math.round((b.width || 40) * 5.4)}" ry="${Math.round((b.height || 40) * 5.4)}" fill="#${rgbToHex(st.r, st.g, st.b)}" opacity="${+(st.a * (b.opacity ?? 1)).toFixed(2)}" />`;
          })
          .join('\n');
        body.push(`  <g opacity="${l.opacity}"${filterAttr}${blendStyle}>\n${blobsSvg}\n  </g>`);
      } else {
        body.push(
          `  <rect width="1080" height="1080" fill="url(#${id})" opacity="${l.opacity}"${filterAttr}${blendStyle} />`
        );
      }
    });

    const clipAttr = shape === 'circle' || shape === 'rounded' ? ' clip-path="url(#shape-clip)"' : '';
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1080 1080" width="1080" height="1080">\n  <defs>\n${defs.join('\n')}\n  </defs>\n  <g${clipAttr}>\n    <rect width="1080" height="1080" fill="${bgColor}" />\n${body.join('\n')}\n  </g>\n</svg>`;
  }

  if (target === 'css') {
    const shapeCss =
      shape === 'circle'
        ? '  border-radius: 50%;\n  overflow: hidden;\n'
        : shape === 'rounded'
        ? '  border-radius: 24px;\n  overflow: hidden;\n'
        : '';
    const postFxMode = options.postFx ?? 'none';
    const fxInt = options.fxIntensity ?? 0;

    if (
      visibleLayers.length === 1 &&
      visibleLayers[0].type === 'stripes' &&
      shape !== 'text'
    ) {
      const l = visibleLayers[0];
      const grad = buildLayerCss(l, true);
      const firstSorted = [...l.stops].sort((a, b) => a.pos - b.pos)[0];
      const baseHex = firstSorted ? `#${rgbToHex(firstSorted.r, firstSorted.g, firstSorted.b)}` : '#FFFFFF';
      const hasGrain = postFxMode === 'grain' && fxInt > 0;
      const grainUrl = hasGrain ? buildRibbonGrainSvgUrl(fxInt) : '';
      const hasWave = (l.settings.wave ?? 0) > 0;
      const note =
        hasWave || hasGrain
          ? `  /* CSS approximation: ${[
              hasWave ? 'the curved stripe field' : '',
              hasGrain ? 'the bitmap grain texture' : '',
            ]
              .filter(Boolean)
              .join(', ')} require canvas. Export an image or use Canvas JS for the exact result. */\n`
          : '';
      return `.gradient {\n${note}  background-color: ${baseHex};\n  background-image: ${
        hasGrain ? `${grainUrl}, ` : ''
      }${grad};\n${
        hasGrain
          ? '  background-size: 120px 120px, auto;\n  background-blend-mode: overlay, normal;\n'
          : ''
      }${shapeCss}}`;
    }

    let code = `.chroma-bg {\n  width: 100%;\n  height: 100vh;\n  position: relative;\n  background-color: ${bgColor};\n${shapeCss}}\n`;
    if (shape === 'text' && visibleLayers.length > 0) {
      const top = visibleLayers[visibleLayers.length - 1];
      code += `\n.chroma-text {\n  font-weight: 900;\n  font-size: clamp(3rem, 8vw, 6rem);\n  background: ${buildLayerCss(top, true)};\n  -webkit-background-clip: text;\n  background-clip: text;\n  color: transparent;\n}\n`;
    }
    visibleLayers.forEach((l, i) => {
      const bg = buildLayerCss(l, true);
      const liq = l.type === 'liquid' ? `  filter: url('#liquid-filter');\n` : '';
      let animLines = '';
      if (hasAnim && !['blob', 'liquid', 'mesh', 'aurora', 'stripes'].includes(l.type)) {
        if (animState.style === 'drift') {
          animLines = `  background-size: ${120 + intensity}% ${120 + intensity}%;\n  animation: anim-drift ${aSpeed + i * 2}s ease infinite alternate;\n`;
        } else if (animState.style === 'breathe') {
          animLines = `  background-size: 100% 100%;\n  background-position: center;\n  animation: anim-breathe ${aSpeed + i * 2}s ease-in-out infinite alternate;\n`;
        } else {
          animLines = `  animation: anim-${animState.style} ${aSpeed + i * 2}s ease-in-out infinite alternate;\n`;
        }
      }
      code += `\n.chroma-layer-${i + 1} /* ${l.name} */ {\n  position: absolute;\n  inset: 0;\n${liq}  background: ${bg};\n  mix-blend-mode: ${l.blendMode};\n  opacity: ${l.opacity};\n${animLines}}\n`;
    });
    if (hasAnim) {
      code += `\n@keyframes anim-drift { 0% { background-position: 0% 50%; } 100% { background-position: 100% 50%; } }\n`;
      code += `@keyframes anim-pulse { 0% { transform: scale(1); opacity: 1; } 100% { transform: scale(${(1 + intensity / 100).toFixed(2)}); opacity: ${Math.max(0.1, 1 - intensity / 100).toFixed(2)}; } }\n`;
      code += `@keyframes anim-hue { 0% { filter: hue-rotate(0deg); } 100% { filter: hue-rotate(${Math.round(intensity * 3.6)}deg); } }\n`;
      code += `@keyframes anim-breathe { 0% { background-size: 100% 100%; } 100% { background-size: ${100 + intensity}% ${100 + intensity}%; } }`;
    }
    return code;
  }

  if (target === 'tailwind') {
    const bgs: Record<string, string> = {};
    visibleLayers.forEach((l, i) => {
      bgs[`chroma-${i}`] = buildLayerCss(l, true);
    });
    const shapeCls =
      shape === 'circle'
        ? 'rounded-full overflow-hidden aspect-square'
        : shape === 'rounded'
        ? 'rounded-3xl overflow-hidden'
        : '';
    let code = `// tailwind.config.js\nmodule.exports = {\n  theme: {\n    extend: {\n      backgroundImage: ${JSON.stringify(bgs, null, 2)}\n    }\n  }\n};\n\n// Usage\n`;
    if (shape === 'text') {
      return `${code}<h1 class="text-7xl font-black bg-chroma-${Math.max(0, visibleLayers.length - 1)} bg-clip-text text-transparent">\n  ${textContent}\n</h1>`;
    }
    code += `<div class="relative w-full h-screen ${shapeCls} ${isDark ? 'bg-gray-950' : 'bg-slate-50'}">\n`;
    visibleLayers.forEach((l, i) => {
      code += `  <div class="absolute inset-0 bg-chroma-${i} mix-blend-${l.blendMode} opacity-[${l.opacity}]" />\n`;
    });
    return `${code}</div>`;
  }

  if (target === 'react') {
    const shapeStyle =
      shape === 'circle'
        ? `, borderRadius: '50%', overflow: 'hidden'`
        : shape === 'rounded'
        ? `, borderRadius: 24, overflow: 'hidden'`
        : '';
    if (shape === 'text' && visibleLayers.length > 0) {
      const top = visibleLayers[visibleLayers.length - 1];
      return `import React from 'react';\n\nexport function ChromaText() {\n  return (\n    <h1\n      style={{\n        fontSize: '4.5rem',\n        fontWeight: 900,\n        backgroundImage: '${buildLayerCss(top, true)}',\n        WebkitBackgroundClip: 'text',\n        color: 'transparent',\n      }}\n    >\n      ${textContent}\n    </h1>\n  );\n}`;
    }
    let code = `import React from 'react';\n\nexport function ChromaBackground() {\n  return (\n    <div style={{ position: 'relative', width: '100%', height: '100vh', backgroundColor: '${bgColor}'${shapeStyle} }}>\n`;
    if (hasLiquid) {
      code += `      <svg width="0" height="0" style={{ position: 'absolute' }}>\n        <filter id="liquid-filter">\n          <feGaussianBlur in="SourceGraphic" stdDeviation="10" result="blur" />\n          <feColorMatrix in="blur" mode="matrix" values="1 0 0 0 0  0 1 0 0 0  0 0 1 0 0  0 0 0 18 -7" result="liquid" />\n          <feBlend in="SourceGraphic" in2="liquid" />\n        </filter>\n      </svg>\n`;
    }
    visibleLayers.forEach((l) => {
      const bg = buildLayerCss(l, true);
      const liq = l.type === 'liquid' ? `filter: 'url(#liquid-filter)', ` : '';
      code += `      <div style={{ position: 'absolute', inset: 0, mixBlendMode: '${l.blendMode}', opacity: ${l.opacity}, ${liq}backgroundImage: '${bg}' }} />\n`;
    });
    return `${code}    </div>\n  );\n}`;
  }

  if (target === 'vue') {
    let code = `<template>\n  <div class="chroma-wrap">\n`;
    visibleLayers.forEach((_, i) => {
      code += `    <div class="chroma-layer layer-${i}" />\n`;
    });
    code += `  </div>\n</template>\n\n<style scoped>\n.chroma-wrap { position: relative; width: 100%; height: 100vh; background-color: ${bgColor};${shape === 'circle' ? ' border-radius: 50%; overflow: hidden;' : shape === 'rounded' ? ' border-radius: 24px; overflow: hidden;' : ''} }\n.chroma-layer { position: absolute; inset: 0; }\n`;
    visibleLayers.forEach((l, i) => {
      code += `.layer-${i} { background: ${buildLayerCss(l, true)}; mix-blend-mode: ${l.blendMode}; opacity: ${l.opacity}; }\n`;
    });
    return `${code}</style>`;
  }

  if (target === 'svelte') {
    let code = `<div class="chroma-wrap">\n`;
    visibleLayers.forEach((_, i) => {
      code += `  <div class="chroma-layer layer-${i}" />\n`;
    });
    code += `</div>\n\n<style>\n  .chroma-wrap { position: relative; width: 100%; height: 100vh; background-color: ${bgColor};${shape === 'circle' ? ' border-radius: 50%; overflow: hidden;' : shape === 'rounded' ? ' border-radius: 24px; overflow: hidden;' : ''} }\n  .chroma-layer { position: absolute; inset: 0; }\n`;
    visibleLayers.forEach((l, i) => {
      code += `  .layer-${i} { background: ${buildLayerCss(l, true)}; mix-blend-mode: ${l.blendMode}; opacity: ${l.opacity}; }\n`;
    });
    return `${code}</style>`;
  }

  if (target === 'angular') {
    let code = `<!-- chroma.component.html -->\n<div class="chroma-wrap">\n`;
    visibleLayers.forEach((_, i) => {
      code += `  <div class="chroma-layer layer-${i}"></div>\n`;
    });
    code += `</div>\n\n/* chroma.component.css */\n.chroma-wrap { position: relative; width: 100%; height: 100vh; background-color: ${bgColor};${shape === 'circle' ? ' border-radius: 50%; overflow: hidden;' : shape === 'rounded' ? ' border-radius: 24px; overflow: hidden;' : ''} }\n.chroma-layer { position: absolute; inset: 0; }\n`;
    visibleLayers.forEach((l, i) => {
      code += `.layer-${i} { background: ${buildLayerCss(l, true)}; mix-blend-mode: ${l.blendMode}; opacity: ${l.opacity}; }\n`;
    });
    return code;
  }

  if (target === 'swiftui') {
    const usesMesh = visibleLayers.some((l) => l.type === 'mesh');
    const avail = usesMesh ? '@available(iOS 18.0, macOS 15.0, *)\n' : '';
    let code = `import SwiftUI\n\n${avail}struct ChromaBackground: View {\n    var body: some View {\n        ZStack {\n            Color(${isDark ? 'red: 0.05, green: 0.07, blue: 0.09' : 'red: 0.97, green: 0.98, blue: 0.99'}).ignoresSafeArea()\n\n`;
    visibleLayers.forEach((l) => {
      const { swiftUIColors, stops } = formatStopColors(l);
      const blendMod = l.blendMode !== 'normal' ? `\n                .blendMode(${swiftBlendMode(l.blendMode)})` : '';
      if (l.type === 'mesh') {
        const cols = Math.max(2, l.settings.meshCols || 3);
        const rows = Math.max(2, l.settings.meshRows || 3);
        const pts = ensureMeshPoints(cols, rows, l.settings.meshPoints);
        const simdPts = pts
          .map((p) => `SIMD2<Float>(${(p.x / 100).toFixed(2)}, ${(p.y / 100).toFixed(2)})`)
          .join(', ');
        const meshColors = pts
          .map((_, idx) => {
            const s = l.stops[idx % l.stops.length];
            return `Color(red: ${(s.r / 255).toFixed(2)}, green: ${(s.g / 255).toFixed(2)}, blue: ${(s.b / 255).toFixed(2)}, opacity: ${s.a})`;
          })
          .join(', ');
        code += `            MeshGradient(\n                width: ${cols},\n                height: ${rows},\n                points: [${simdPts}],\n                colors: [${meshColors}]\n            )${blendMod}\n                .opacity(${l.opacity})\n                .ignoresSafeArea()\n\n`;
      } else if (l.type === 'aurora' || l.type === 'blob' || l.type === 'liquid') {
        const orbs = (l.type === 'aurora' ? stops : l.settings.blobs.map((_, idx) => l.stops[idx] || l.stops[0]))
          .map((s, idx) => {
            const b = l.settings.blobs[idx];
            const ux = b ? (b.x / 100).toFixed(2) : (0.2 + idx * 0.28).toFixed(2);
            const uy = b ? (b.y / 100).toFixed(2) : (0.3 + (idx % 2) * 0.35).toFixed(2);
            const c = `Color(red: ${(s.r / 255).toFixed(2)}, green: ${(s.g / 255).toFixed(2)}, blue: ${(s.b / 255).toFixed(2)}, opacity: ${s.a})`;
            return `                RadialGradient(gradient: Gradient(colors: [${c}, .clear]), center: UnitPoint(x: ${ux}, y: ${uy}), startRadius: 10, endRadius: 280)`;
          })
          .join('\n');
        const blurMod = l.type === 'liquid' ? '\n                .blur(radius: 20)' : '\n                .blur(radius: 36)';
        code += `            ZStack {\n${orbs}\n            }${blurMod}${blendMod}\n                .opacity(${l.opacity})\n                .ignoresSafeArea()\n\n`;
      } else {
        const grad =
          l.type === 'radial'
            ? `RadialGradient(gradient: Gradient(colors: [${swiftUIColors}]), center: UnitPoint(x: ${(l.settings.posX / 100).toFixed(2)}, y: ${(l.settings.posY / 100).toFixed(2)}), startRadius: 0, endRadius: 320)`
            : l.type === 'conic'
            ? `AngularGradient(gradient: Gradient(colors: [${swiftUIColors}]), center: UnitPoint(x: ${(l.settings.posX / 100).toFixed(2)}, y: ${(l.settings.posY / 100).toFixed(2)}), angle: .degrees(${l.settings.angle}))`
            : `LinearGradient(gradient: Gradient(colors: [${swiftUIColors}]), startPoint: .topLeading, endPoint: .bottomTrailing)`;
        code += `            ${grad}${blendMod}\n                .opacity(${l.opacity})\n                .ignoresSafeArea()\n\n`;
      }
    });
    const shapeMod =
      shape === 'circle'
        ? '\n        .clipShape(Circle())'
        : shape === 'rounded'
        ? '\n        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))'
        : shape === 'text'
        ? `\n        .mask(Text("${textContent}").font(.system(size: 72, weight: .black)))`
        : '';
    return `${code}        }${shapeMod}\n    }\n}`;
  }

  if (target === 'compose') {
    const needsShader = visibleLayers.some((l) => l.type === 'mesh' || l.type === 'aurora');
    const clipImport =
      shape === 'circle' || shape === 'rounded'
        ? 'import androidx.compose.foundation.shape.*\nimport androidx.compose.ui.draw.clip\nimport androidx.compose.ui.unit.dp\n'
        : '';
    const shaderImport = needsShader
      ? 'import android.graphics.RuntimeShader\nimport android.os.Build\nimport androidx.annotation.RequiresApi\nimport androidx.compose.runtime.remember\n'
      : '';
    const clipMod =
      shape === 'circle'
        ? '.clip(CircleShape)'
        : shape === 'rounded'
        ? '.clip(RoundedCornerShape(24.dp))'
        : '';

    let code = `import androidx.compose.foundation.background\nimport androidx.compose.foundation.layout.*\n${clipImport}${shaderImport}import androidx.compose.ui.Modifier\nimport androidx.compose.ui.graphics.*\nimport androidx.compose.runtime.Composable\n\n`;

    if (needsShader) {
      code += `private const val CHROMA_AGSL = """\n    uniform float2 resolution;\n    uniform half4 c0;\n    uniform half4 c1;\n    uniform half4 c2;\n    half4 main(float2 fragCoord) {\n        float2 uv = fragCoord / max(resolution, float2(1.0));\n        float wave = 0.5 + 0.5 * sin(uv.x * 6.2831 + uv.y * 3.1415);\n        return mix(mix(c0, c1, uv.x), c2, wave * uv.y);\n    }\n"""\n\n@RequiresApi(Build.VERSION_CODES.TIRAMISU)\n`;
    }

    code += `@Composable\nfun ChromaBackground() {\n    Box(modifier = Modifier.fillMaxSize()${clipMod}.background(Color(${isDark ? '0xFF0D1117' : '0xFFF8FAFC'}))) {\n`;
    visibleLayers.forEach((l, idx) => {
      const { composeColors, stops } = formatStopColors(l);
      if (l.type === 'mesh' || l.type === 'aurora') {
        const s0 = stops[0] || { r: 0, g: 122, b: 255, a: 1 };
        const s1 = stops[1] || s0;
        const s2 = stops[2] || s1;
        code += `        val shader${idx} = remember {\n            RuntimeShader(CHROMA_AGSL).apply {\n                setFloatUniform("resolution", 1080f, 1080f)\n                setFloatUniform("c0", ${(s0.r / 255).toFixed(2)}f, ${(s0.g / 255).toFixed(2)}f, ${(s0.b / 255).toFixed(2)}f, ${s0.a}f)\n                setFloatUniform("c1", ${(s1.r / 255).toFixed(2)}f, ${(s1.g / 255).toFixed(2)}f, ${(s1.b / 255).toFixed(2)}f, ${s1.a}f)\n                setFloatUniform("c2", ${(s2.r / 255).toFixed(2)}f, ${(s2.g / 255).toFixed(2)}f, ${(s2.b / 255).toFixed(2)}f, ${s2.a}f)\n            }\n        }\n        Box(modifier = Modifier.fillMaxSize().background(ShaderBrush(shader${idx}), alpha = ${l.opacity}f))\n`;
      } else {
        const brush =
          l.type === 'radial'
            ? `Brush.radialGradient(colors = listOf(${composeColors}))`
            : l.type === 'conic'
            ? `Brush.sweepGradient(colors = listOf(${composeColors}))`
            : `Brush.linearGradient(colors = listOf(${composeColors}))`;
        code += `        Box(modifier = Modifier.fillMaxSize().background(${brush}, alpha = ${l.opacity}f))\n`;
      }
    });
    return `${code}    }\n}`;
  }

  if (target === 'flutter') {
    const stackLines: string[] = [
      `      Container(color: const Color(${isDark ? '0xFF0D1117' : '0xFFF8FAFC'})),`,
    ];
    visibleLayers.forEach((l) => {
      const { flutterColors } = formatStopColors(l);
      const grad =
        l.type === 'radial'
          ? `RadialGradient(colors: [${flutterColors}], center: Alignment.center, radius: 1.0)`
          : l.type === 'conic'
          ? `SweepGradient(colors: [${flutterColors}], center: Alignment.center)`
          : `LinearGradient(colors: [${flutterColors}], begin: Alignment.topLeft, end: Alignment.bottomRight)`;
      stackLines.push(
        `      Opacity(\n        opacity: ${l.opacity},\n        child: Container(decoration: BoxDecoration(gradient: ${grad})),\n      ),`
      );
    });
    const inner = `Stack(\n    children: [\n${stackLines.join('\n')}\n    ],\n  )`;
    let wrapped = inner;
    if (shape === 'circle') {
      wrapped = `ClipOval(child: ${inner})`;
    } else if (shape === 'rounded') {
      wrapped = `ClipRRect(borderRadius: BorderRadius.circular(24), child: ${inner})`;
    } else if (shape === 'text' && visibleLayers.length > 0) {
      const { flutterColors } = formatStopColors(visibleLayers[visibleLayers.length - 1]);
      wrapped = `ShaderMask(\n    shaderCallback: (bounds) => const LinearGradient(colors: [${flutterColors}]).createShader(bounds),\n    child: const Text('${textContent}', style: TextStyle(fontSize: 64, fontWeight: FontWeight.w900, color: Colors.white)),\n  )`;
    }
    return `import 'package:flutter/material.dart';\n\nclass ChromaBackground extends StatelessWidget {\n  const ChromaBackground({super.key});\n\n  @override\n  Widget build(BuildContext context) {\n    return ${wrapped};\n  }\n}`;
  }

  if (target === 'rn') {
    if (shape === 'text' && visibleLayers.length > 0) {
      const { rnColors } = formatStopColors(visibleLayers[visibleLayers.length - 1]);
      return `import React from 'react';\nimport { Text, StyleSheet } from 'react-native';\nimport MaskedView from '@react-native-masked-view/masked-view';\nimport LinearGradient from 'react-native-linear-gradient';\n\nexport const ChromaText = () => (\n  <MaskedView maskElement={<Text style={styles.text}>${textContent}</Text>}>\n    <LinearGradient colors={[${rnColors}]} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }}>\n      <Text style={[styles.text, { opacity: 0 }]}>${textContent}</Text>\n    </LinearGradient>\n  </MaskedView>\n);\n\nconst styles = StyleSheet.create({\n  text: { fontSize: 56, fontWeight: '900' },\n});`;
    }
    const radiusStyle =
      shape === 'circle'
        ? `, borderRadius: 9999, overflow: 'hidden'`
        : shape === 'rounded'
        ? `, borderRadius: 24, overflow: 'hidden'`
        : '';
    let code = `import React from 'react';\nimport { View, StyleSheet } from 'react-native';\nimport LinearGradient from 'react-native-linear-gradient';\n\nexport const ChromaBackground = () => (\n  <View style={styles.container}>\n`;
    visibleLayers.forEach((l) => {
      const { rnColors } = formatStopColors(l);
      code += `    <LinearGradient colors={[${rnColors}]} style={[StyleSheet.absoluteFill, { opacity: ${l.opacity} }]} />\n`;
    });
    return `${code}  </View>\n);\n\nconst styles = StyleSheet.create({\n  container: { flex: 1, backgroundColor: '${bgColor}'${radiusStyle} },\n});`;
  }

  if (target === 'xml') {
    const androidShape = shape === 'circle' ? 'oval' : 'rectangle';
    const cornersTag = shape === 'rounded' ? '\n      <corners android:radius="24dp" />' : '';
    let code = `<?xml version="1.0" encoding="utf-8"?>\n<layer-list xmlns:android="http://schemas.android.com/apk/res/android">\n  <item>\n    <shape android:shape="${androidShape}"><solid android:color="${bgColor}" />${cornersTag}</shape>\n  </item>\n`;
    visibleLayers.forEach((l) => {
      const { xmlColors } = formatStopColors(l);
      if (!xmlColors) return;
      const typeMap = l.type === 'radial' ? 'radial' : l.type === 'conic' ? 'sweep' : 'linear';
      code += `  <item>\n    <shape android:shape="${androidShape}">${cornersTag}\n      <gradient\n        android:type="${typeMap}"\n        android:angle="${l.settings.angle}"\n        ${xmlColors} />\n    </shape>\n  </item>\n`;
    });
    return `${code}</layer-list>`;
  }

  if (target === 'kotlin') {
    const shapeCode =
      shape === 'circle'
        ? '\n  shape = GradientDrawable.OVAL'
        : shape === 'rounded'
        ? '\n  cornerRadius = 48f'
        : '';
    let code = `val bg = GradientDrawable().apply { setColor(Color.parseColor("${bgColor}"))${shapeCode} }\nval layers = mutableListOf<Drawable>(bg)\n\n`;
    visibleLayers.forEach((l, i) => {
      const { kotlinColors } = formatStopColors(l);
      const gradType =
        l.type === 'radial'
          ? 'GradientDrawable.RADIAL_GRADIENT'
          : l.type === 'conic'
          ? 'GradientDrawable.SWEEP_GRADIENT'
          : 'GradientDrawable.LINEAR_GRADIENT';
      code += `val layer${i} = GradientDrawable(GradientDrawable.Orientation.TL_BR, ${kotlinColors}).apply {\n  gradientType = ${gradType}${shapeCode}\n  alpha = ${Math.round(l.opacity * 255)}\n}\nlayers.add(layer${i})\n\n`;
    });
    return `${code}view.background = LayerDrawable(layers.toTypedArray())`;
  }

  if (target === 'java') {
    const shapeStmt =
      shape === 'circle'
        ? 'GradientDrawable.OVAL'
        : 'GradientDrawable.RECTANGLE';
    let code = `GradientDrawable bg = new GradientDrawable();\nbg.setShape(${shapeStmt});\nbg.setColor(Color.parseColor("${bgColor}"));\n${shape === 'rounded' ? 'bg.setCornerRadius(48f);\n' : ''}Drawable[] layers = new Drawable[${visibleLayers.length + 1}];\nlayers[0] = bg;\n\n`;
    visibleLayers.forEach((l, i) => {
      const { javaColors } = formatStopColors(l);
      const gradType =
        l.type === 'radial'
          ? 'GradientDrawable.RADIAL_GRADIENT'
          : l.type === 'conic'
          ? 'GradientDrawable.SWEEP_GRADIENT'
          : 'GradientDrawable.LINEAR_GRADIENT';
      code += `GradientDrawable layer${i} = new GradientDrawable(GradientDrawable.Orientation.TL_BR, ${javaColors});\nlayer${i}.setShape(${shapeStmt});\n${shape === 'rounded' ? `layer${i}.setCornerRadius(48f);\n` : ''}layer${i}.setGradientType(${gradType});\nlayer${i}.setAlpha(${Math.round(l.opacity * 255)});\nlayers[${i + 1}] = layer${i};\n\n`;
    });
    return `${code}view.setBackground(new LayerDrawable(layers));`;
  }

  // Canvas JS (accurate 1:1 multi-layer math for linear, radial, conic, mesh, blob, liquid, aurora, stripes)
  if (visibleLayers.length === 1 && visibleLayers[0].type === 'stripes') {
    const l = visibleLayers[0];
    return generateRibbonFieldCanvasJs({
      stops: l.stops,
      angle: l.settings.angle ?? 32,
      softness: l.settings.softness ?? 24,
      wave: l.settings.wave ?? 14,
      speed: animState.speed,
      motionAmount: animState.intensity,
      motionReverse: Boolean(animState.reverse),
      grain: options.postFx === 'grain' ? options.fxIntensity ?? 0 : 0,
      backdrop: l.settings.backdrop || bgColor,
    });
  }

  let code = `const canvas = document.getElementById('chromaCanvas');\nconst ctx = canvas.getContext('2d');\nlet time = 0;\n\nfunction render() {\n  ctx.clearRect(0, 0, canvas.width, canvas.height);\n  ctx.fillStyle = '${bgColor}';\n  ctx.fillRect(0, 0, canvas.width, canvas.height);\n`;
  visibleLayers.forEach((l, li) => {
    const stopsJson = JSON.stringify(
      l.stops.map((s) => ({ r: Math.round(s.r), g: Math.round(s.g), b: Math.round(s.b), a: s.a, pos: s.pos }))
    );
    const compOp = l.blendMode === 'normal' ? 'source-over' : l.blendMode;
    code += `  // Layer ${li + 1}: ${l.name} (${l.type})\n  ctx.save();\n  ctx.globalCompositeOperation = '${compOp}';\n  ctx.globalAlpha = ${l.opacity};\n`;
    if (l.type === 'aurora') {
      const nW = clampNum(Math.round(l.settings.waves || 4), 1, 8);
      const bri = ((l.settings.brightness || 78) / 100).toFixed(2);
      const cmpl = clampNum((l.settings.complexity || 54) / 22, 0.65, 4.4).toFixed(2);
      const softRatio = (0.018 + (clampNum(l.settings.softness ?? 46, 0, 100) / 100) * 0.048).toFixed(4);
      const angRad = ((((l.settings.angle ?? 135) - 135) * Math.PI) / 180).toFixed(4);
      const cxRatio = (clampNum(l.settings.posX ?? 50, 0, 100) / 100).toFixed(2);
      const cyRatio = (clampNum(l.settings.posY ?? 50, 0, 100) / 100).toFixed(2);
      code += `  const stops${li} = ${stopsJson};\n  const nW${li} = ${nW};\n  const diag${li} = Math.hypot(canvas.width, canvas.height) * 1.4;\n  ctx.translate(canvas.width * ${cxRatio}, canvas.height * ${cyRatio});\n  ctx.rotate(${angRad});\n  ctx.translate(-canvas.width * 0.5, -canvas.height * 0.5);\n  ctx.filter = \`blur(\${Math.round(Math.max(8, Math.min(canvas.width, canvas.height) * ${softRatio}))}px)\`;\n  for (let wi = 0; wi < nW${li}; wi++) {\n    const stop = stops${li}[wi % stops${li}.length];\n    const phase = wi * (Math.PI * 1.55 / Math.max(1, nW${li})) + time * (0.52 + wi * 0.15);\n    const yBase = canvas.height * (0.20 + (wi / Math.max(1, nW${li} - 1)) * 0.56);\n    const upperReach = canvas.height * (0.28 + (wi % 2) * 0.07);\n    const lowerRim = canvas.height * 0.13;\n    ctx.beginPath();\n    for (let x = -diag${li} * 0.35; x <= canvas.width + diag${li} * 0.35; x += 14) {\n      const xn = x / canvas.width;\n      const wave = Math.sin(xn * Math.PI * (1.35 + ${cmpl} * 0.35) + phase) * canvas.height * 0.11 + Math.cos(xn * Math.PI * (2.4 + ${cmpl} * 0.55) - phase * 0.72) * canvas.height * 0.055;\n      const y = yBase + wave - upperReach;\n      if (x <= -diag${li} * 0.35 + 1) ctx.moveTo(x, y); else ctx.lineTo(x, y);\n    }\n    for (let x = canvas.width + diag${li} * 0.35; x >= -diag${li} * 0.35; x -= 14) {\n      const xn = x / canvas.width;\n      const wave = Math.sin(xn * Math.PI * (1.35 + ${cmpl} * 0.35) + phase) * canvas.height * 0.11 + Math.cos(xn * Math.PI * (2.4 + ${cmpl} * 0.55) - phase * 0.72) * canvas.height * 0.055;\n      ctx.lineTo(x, yBase + wave + lowerRim);\n    }\n    ctx.closePath();\n    const grd = ctx.createLinearGradient(0, yBase - upperReach * 1.2, 0, yBase + lowerRim * 1.2);\n    grd.addColorStop(0, \`rgba(\${stop.r},\${stop.g},\${stop.b},0)\`);\n    grd.addColorStop(0.38, \`rgba(\${stop.r},\${stop.g},\${stop.b},\${(${bri} * 0.45).toFixed(2)})\`);\n    grd.addColorStop(0.72, \`rgba(\${stop.r},\${stop.g},\${stop.b},${bri})\`);\n    grd.addColorStop(1, \`rgba(\${stop.r},\${stop.g},\${stop.b},0)\`);\n    ctx.fillStyle = grd; ctx.fill();\n  }\n  ctx.filter = 'none';\n`;
    } else if (l.type === 'radial') {
      code += `  const rGrd${li} = ctx.createRadialGradient(canvas.width * ${(l.settings.posX / 100).toFixed(2)}, canvas.height * ${(l.settings.posY / 100).toFixed(2)}, 0, canvas.width * ${(l.settings.posX / 100).toFixed(2)}, canvas.height * ${(l.settings.posY / 100).toFixed(2)}, canvas.width * ${((l.settings.width || 70) / 100).toFixed(2)});\n  ${stopsJson}.forEach((s) => rGrd${li}.addColorStop(s.pos / 100, \`rgba(\${s.r},\${s.g},\${s.b},\${s.a})\`));\n  ctx.fillStyle = rGrd${li}; ctx.fillRect(0, 0, canvas.width, canvas.height);\n`;
    } else if (l.type === 'blob' || l.type === 'liquid' || l.type === 'mesh') {
      code += `  ${stopsJson}.forEach((s, idx) => {\n    const cx = canvas.width * (0.25 + (idx % 3) * 0.25);\n    const cy = canvas.height * (0.3 + Math.floor(idx / 3) * 0.35);\n    const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, canvas.width * 0.45);\n    g.addColorStop(0, \`rgba(\${s.r},\${s.g},\${s.b},\${s.a})\`);\n    g.addColorStop(1, \`rgba(\${s.r},\${s.g},\${s.b},0)\`);\n    ctx.fillStyle = g; ctx.fillRect(0, 0, canvas.width, canvas.height);\n  });\n`;
    } else {
      code += `  const lGrd${li} = ctx.createLinearGradient(0, 0, canvas.width, canvas.height);\n  ${stopsJson}.forEach((s) => lGrd${li}.addColorStop(s.pos / 100, \`rgba(\${s.r},\${s.g},\${s.b},\${s.a})\`));\n  ctx.fillStyle = lGrd${li}; ctx.fillRect(0, 0, canvas.width, canvas.height);\n`;
    }
    code += `  ctx.restore();\n`;
  });
  return `${code}  time += 0.005;\n  requestAnimationFrame(render);\n}\nrender();`;
}

/**
 * Converts a Compose signed 32-bit/64-bit ARGB color integer or hex string into RGBA components.
 */
function parseAnyColorToRgba(val: unknown): { r: number; g: number; b: number; a: number } | null {
  if (typeof val === 'string') {
    const clean = val.trim().replace(/^#/, '');
    if (clean.length === 8) {
      const a = parseInt(clean.slice(0, 2), 16) / 255;
      const r = parseInt(clean.slice(2, 4), 16);
      const g = parseInt(clean.slice(4, 6), 16);
      const b = parseInt(clean.slice(6, 8), 16);
      if (!Number.isNaN(r + g + b + a)) return { r, g, b, a: Number(a.toFixed(2)) };
    }
    const rgb = hexToRgb(val);
    if (rgb) return { r: rgb[0], g: rgb[1], b: rgb[2], a: 1 };
    return null;
  }
  if (typeof val === 'number' && Number.isFinite(val)) {
    const u32 = val >>> 0;
    const a = ((u32 >>> 24) & 0xff) / 255;
    const r = (u32 >>> 16) & 0xff;
    const g = (u32 >>> 8) & 0xff;
    const b = u32 & 0xff;
    return { r, g, b, a: a === 0 && (r || g || b) ? 1 : Number(a.toFixed(2)) };
  }
  return null;
}

function normalizeEngineType(raw: unknown): ChromaEngineType {
  const s = String(raw || 'linear').toLowerCase();
  if (s === 'stripes' || s === 'ribbon' || s === 'ribbon-field') return 'stripes';
  if (s === 'radial' || s === 'conic' || s === 'mesh' || s === 'blob' || s === 'aurora' || s === 'liquid') {
    return s;
  }
  return 'linear';
}

/**
 * Parses either a NexGen Chroma Studio JSON export, a 21st.dev Ribbon Field JSON config,
 * OR an Android Oscellion/ChromaWork JSON payload
 * (including `layersJson` strings and signed ARGB color integers from `HomeScreen.kt`).
 */
export function parseOscellionWorkJson(
  rawJson: string
): { name?: string; layers: ChromaLayer[]; shape?: ChromaShape } | null {
  try {
    const parsed = JSON.parse(rawJson.trim()) as Record<string, unknown> | unknown[];
    let workName: string | undefined;
    let workShape: ChromaShape | undefined;
    let rawLayers: unknown[] = [];

    if (Array.isArray(parsed)) {
      rawLayers = parsed;
    } else if (parsed && typeof parsed === 'object') {
      if (typeof parsed.name === 'string') workName = parsed.name;
      if (typeof parsed.title === 'string') workName = workName || parsed.title;
      if (
        parsed.shape === 'rounded' ||
        parsed.shape === 'circle' ||
        parsed.shape === 'full' ||
        parsed.shape === 'text'
      ) {
        workShape = parsed.shape;
      }
      if (Array.isArray(parsed.layers)) {
        rawLayers = parsed.layers;
      } else if (typeof parsed.layersJson === 'string') {
        const inner = JSON.parse(parsed.layersJson);
        if (Array.isArray(inner)) rawLayers = inner;
      } else if (Array.isArray(parsed.stops) || Array.isArray(parsed.colors)) {
        rawLayers = [parsed];
      }
    }

    if (!rawLayers.length) return null;

    const converted: ChromaLayer[] = [];
    for (let i = 0; i < rawLayers.length; i++) {
      const item = rawLayers[i] as Record<string, unknown>;
      if (!item || typeof item !== 'object') continue;

      const rawStops = Array.isArray(item.stops)
        ? item.stops
        : Array.isArray(item.colors)
        ? item.colors
        : [];
      const stops: ChromaStop[] = [];

      rawStops.forEach((st, idx) => {
        if (typeof st === 'string' || typeof st === 'number') {
          const rgba = parseAnyColorToRgba(st);
          if (rgba) {
            const pos = rawStops.length > 1 ? Math.round((idx / (rawStops.length - 1)) * 100) : 0;
            stops.push({ ...rgba, pos });
          }
          return;
        }
        if (st && typeof st === 'object') {
          const obj = st as Record<string, unknown>;
          const rawPos =
            typeof obj.pos === 'number'
              ? obj.pos
              : typeof obj.position === 'number'
              ? obj.position <= 1
                ? Math.round(obj.position * 100)
                : Math.round(obj.position)
              : rawStops.length > 1
              ? Math.round((idx / (rawStops.length - 1)) * 100)
              : 0;
          if (typeof obj.r === 'number' && typeof obj.g === 'number' && typeof obj.b === 'number') {
            stops.push({
              r: clampNum(Math.round(obj.r), 0, 255),
              g: clampNum(Math.round(obj.g), 0, 255),
              b: clampNum(Math.round(obj.b), 0, 255),
              a: typeof obj.a === 'number' ? clampNum(obj.a, 0, 1) : 1,
              pos: clampNum(Math.round(rawPos), 0, 100),
            });
          } else {
            const rgba = parseAnyColorToRgba(obj.color ?? obj.hex ?? obj.colorInt);
            if (rgba) {
              stops.push({ ...rgba, pos: clampNum(Math.round(rawPos), 0, 100) });
            }
          }
        }
      });

      if (stops.length < 2) continue;

      const sObj = (item.settings && typeof item.settings === 'object'
        ? (item.settings as Record<string, unknown>)
        : item) as Record<string, unknown>;

      const blendRaw = String(item.blendMode || 'normal').toLowerCase().replace(/_/g, '-');
      const layer = createDefaultChromaLayer({
        id: typeof item.id === 'string' && item.id ? item.id : createChromaId(),
        name: typeof item.name === 'string' && item.name ? item.name : `Imported Layer ${i + 1}`,
        visible: item.visible !== false && item.isVisible !== false,
        type: normalizeEngineType(item.type ?? item.mode),
        blendMode: blendRaw === 'src-over' ? 'normal' : blendRaw,
        opacity: typeof item.opacity === 'number' ? clampNum(item.opacity, 0, 1) : 1,
        stops,
        settings: {
          angle: typeof sObj.angle === 'number' ? sObj.angle : 135,
          posX:
            typeof sObj.posX === 'number'
              ? sObj.posX
              : typeof sObj.centerX === 'number'
              ? sObj.centerX <= 1
                ? Math.round(sObj.centerX * 100)
                : Math.round(sObj.centerX)
              : 50,
          posY:
            typeof sObj.posY === 'number'
              ? sObj.posY
              : typeof sObj.centerY === 'number'
              ? sObj.centerY <= 1
                ? Math.round(sObj.centerY * 100)
                : Math.round(sObj.centerY)
              : 50,
          width: typeof sObj.width === 'number' ? sObj.width : typeof sObj.scale === 'number' ? sObj.scale : 70,
          height: typeof sObj.height === 'number' ? sObj.height : typeof sObj.scale === 'number' ? sObj.scale : 70,
          repeat: Boolean(sObj.repeat),
          repeatSize: typeof sObj.repeatSize === 'number' ? sObj.repeatSize : 25,
          speed: typeof sObj.speed === 'number' ? sObj.speed : 50,
          complexity: typeof sObj.complexity === 'number' ? sObj.complexity : 50,
          brightness: typeof sObj.brightness === 'number' ? sObj.brightness : 75,
          waves: typeof sObj.waves === 'number' ? sObj.waves : 4,
          softness: typeof sObj.softness === 'number' ? sObj.softness : 24,
          wave: typeof sObj.wave === 'number' ? sObj.wave : 14,
          distortion: typeof sObj.distortion === 'number' ? sObj.distortion : 28,
          seed: typeof sObj.seed === 'number' ? sObj.seed : BG_01_PARAMS.seed,
          backdrop: typeof sObj.backdrop === 'string' ? sObj.backdrop : BG_01_PARAMS.backdrop,
          meshCols: typeof sObj.meshCols === 'number' ? sObj.meshCols : 3,
          meshRows: typeof sObj.meshRows === 'number' ? sObj.meshRows : 3,
          meshPoints: Array.isArray(sObj.meshPoints)
            ? (sObj.meshPoints as ChromaMeshPoint[])
            : ensureMeshPoints(
                typeof sObj.meshCols === 'number' ? sObj.meshCols : 3,
                typeof sObj.meshRows === 'number' ? sObj.meshRows : 3
              ),
          useBlobBg: Boolean(sObj.useBlobBg),
          blobBgHex: typeof sObj.blobBgHex === 'string' ? sObj.blobBgHex : '#000000',
          blobBgAlpha: typeof sObj.blobBgAlpha === 'number' ? sObj.blobBgAlpha : 1,
          blobs: Array.isArray(sObj.blobs)
            ? (sObj.blobs as ChromaBlob[])
            : [
                { x: 35, y: 35, width: 45, height: 45, feather: 100, opacity: 1 },
                { x: 65, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
              ],
          activeStopIdx: 0,
          activeBlobIdx: 0,
        },
      });
      converted.push(layer);
    }

    if (!converted.length) return null;
    return { name: workName, layers: converted, shape: workShape };
  } catch {
    return null;
  }
}

export function serializeChromaWorkJson(
  name: string,
  layers: ChromaLayer[],
  shape: ChromaShape
): string {
  return JSON.stringify(
    {
      format: 'oscellion-chroma-work',
      version: 2,
      name,
      shape,
      exportedAt: new Date().toISOString(),
      layers,
    },
    null,
    2
  );
}

export interface AuroraRenderOptions {
  animStyle?: ChromaAnimStyle;
  motionIntensity?: number;
  motionReverse?: boolean;
  parallaxX?: number;
  parallaxY?: number;
  scratchCanvas?: HTMLCanvasElement | null;
}

export type AuroraStyleModeId = 'curtains' | 'ribbons' | 'nebula' | 'crown';

export interface AuroraStylePresetConfig {
  id: AuroraStyleModeId;
  label: string;
  waves: number;
  brightness: number;
  complexity: number;
  speed: number;
  softness: number;
  distortion: number;
  angle: number;
}

export const AURORA_STYLE_PRESETS: AuroraStylePresetConfig[] = [
  {
    id: 'curtains',
    label: 'Borealis Curtains',
    waves: 5,
    brightness: 84,
    complexity: 56,
    speed: 55,
    softness: 44,
    distortion: 62,
    angle: 135,
  },
  {
    id: 'ribbons',
    label: 'Solar Ribbons',
    waves: 6,
    brightness: 88,
    complexity: 74,
    speed: 68,
    softness: 28,
    distortion: 48,
    angle: 118,
  },
  {
    id: 'nebula',
    label: 'Cosmic Veil',
    waves: 4,
    brightness: 78,
    complexity: 40,
    speed: 42,
    softness: 82,
    distortion: 26,
    angle: 148,
  },
  {
    id: 'crown',
    label: 'Polar Crown',
    waves: 8,
    brightness: 90,
    complexity: 66,
    speed: 60,
    softness: 36,
    distortion: 78,
    angle: 105,
  },
];

/**
 * Pure deterministic helper that evaluates the normalized vertical displacement (in fraction of frame height)
 * of an aurora curtain ribbon at normalized horizontal coordinate `xn`, wave index `waveIndex`, and time `time`.
 */
export function evaluateAuroraWaveDisplacement(params: {
  xn: number;
  waveIndex: number;
  waveCount: number;
  time: number;
  speed?: number;
  complexity?: number;
  motionIntensity?: number;
  breatheScale?: number;
  parallaxX?: number;
  parallaxY?: number;
  reverse?: boolean;
  distortion?: number;
}): number {
  const nW = clampNum(Math.round(params.waveCount || 4), 1, 8);
  const wi = clampNum(Math.round(params.waveIndex), 0, nW - 1);
  const dir = params.reverse ? -1 : 1;
  const layerSpeed = 0.42 + clampNum(params.speed ?? 55, 10, 100) / 60;
  const t = params.time * dir * layerSpeed;
  const cmpl = clampNum((params.complexity ?? 52) / 22, 0.65, 4.4);
  const motionAmp = clampNum((params.motionIntensity ?? 50) / 50, 0.25, 2.0);
  const breathe = params.breatheScale ?? 1;
  const foldBoost = 1 + clampNum(params.distortion ?? 48, 0, 100) / 240;

  const phase = wi * ((Math.PI * 1.55) / Math.max(1, nW)) + t * (0.5 + wi * 0.14);
  const px = (params.parallaxX ?? 0) * 0.008;
  const py = (params.parallaxY ?? 0) * 0.008;
  const driftX = params.xn + px * (0.4 + wi * 0.25);
  const amp = (0.092 + 0.024 * Math.sin(wi + 0.7)) * motionAmp * breathe * foldBoost;

  const w1 = Math.sin(driftX * Math.PI * (1.35 + cmpl * 0.35) + phase) * amp;
  const w2 = Math.cos(driftX * Math.PI * (2.4 + cmpl * 0.55) - phase * 0.72 + wi) * amp * 0.52;
  const w3 = Math.sin(driftX * Math.PI * (3.75 + cmpl * 0.46) + t * 0.86 + wi * 1.9) * amp * 0.25;
  const diagonalTilt = (params.xn - 0.5) * (0.14 * (wi % 2 === 0 ? -1 : 1));
  const parallaxOffset = py * (0.25 + wi * 0.12);

  return w1 + w2 + w3 + diagonalTilt + parallaxOffset;
}

/**
 * Pure deterministic helper that computes the vertical magnetic-field ray shimmer intensity (0..1)
 * along an aurora curtain at normalized sample coordinate `u` (0..1).
 */
export function computeAuroraRayShimmer(params: {
  u: number;
  waveIndex: number;
  time: number;
  distortion?: number;
  reverse?: boolean;
}): number {
  const shimmerAmt = clampNum(params.distortion ?? 48, 0, 100) / 100;
  if (shimmerAmt <= 0.001) return 0;
  const dir = params.reverse ? -1 : 1;
  const t = params.time * dir;
  const wi = params.waveIndex;
  const u = params.u;
  const carrier = Math.sin(u * Math.PI * (11 + (wi % 3) * 3) + t * (1.35 + wi * 0.22) + wi * 2.1);
  const envelope = Math.cos(u * Math.PI * (4.5 + wi * 0.8) - t * 0.65 + wi * 1.1);
  const EdgeFade = Math.sin(clampNum(u, 0, 1) * Math.PI);
  const raw = Math.pow(0.5 + 0.5 * carrier, 2.2) * (0.55 + 0.45 * envelope) * EdgeFade;
  return clampNum(raw * shimmerAmt, 0, 1);
}

/**
 * Computes evenly interpolated aurora curtain stop colors across 1..8 waves,
 * with optional prismatic hue rotation when animStyle === 'hue'.
 */
export function computeAuroraWaveRibbonColors(
  stops: ChromaStop[],
  waves: number,
  hueShiftTurns = 0
): ChromaStop[] {
  const count = clampNum(Math.round(waves || 4), 1, 8);
  if (!stops.length) return [];
  const out: ChromaStop[] = [];
  for (let wi = 0; wi < count; wi++) {
    const pct = count === 1 ? 50 : (wi / (count - 1)) * 100;
    const sampled = interpolateStopAtPosition(stops, pct);
    if (hueShiftTurns !== 0) {
      const [h, s, v] = rgbToHsv(sampled.r, sampled.g, sampled.b);
      const [r, g, b] = hsvToRgb((h + hueShiftTurns) % 1, s, v);
      out.push({ ...sampled, r, g, b });
    } else {
      out.push(sampled);
    }
  }
  return out;
}

/**
 * Volumetric Borealis Canvas2D Aurora renderer shared identically between
 * ChromaStudioModal live preview and PNG/Canvas export.
 * Features:
 * - Full-diagonal overscan around user focal center (posX, posY) and flow angle (0°..360°)
 *   so rotating or dragging the aurora never exposes clipped corners or dark edges.
 * - Asymmetric borealis curtain physics (intense lower ignition rim + tall upward atmospheric decay).
 * - Shimmering vertical magnetic-field ray pillars controlled by `distortion` (Ray Shimmer).
 * - Variable atmospheric diffusion controlled by `softness` (Curtain Softness).
 */
export function renderAuroraLayerToContext(
  ctx: CanvasRenderingContext2D,
  w: number,
  h: number,
  layer: ChromaLayer,
  time: number,
  options: AuroraRenderOptions = {}
): void {
  if (!layer.stops.length || w <= 0 || h <= 0) return;

  const nW = clampNum(Math.round(layer.settings.waves || 4), 1, 8);
  const bri = clampNum((layer.settings.brightness ?? 78) / 100, 0.2, 1);
  const cmpl = clampNum(layer.settings.complexity ?? 52, 10, 100);
  const softnessNorm = clampNum((layer.settings.softness ?? 46) / 100, 0, 1);
  const rayShimmer = clampNum(layer.settings.distortion ?? 48, 0, 100);
  const motionIntensity = options.motionIntensity ?? 50;
  const motionAmp = clampNum(motionIntensity / 50, 0.25, 2.0);
  const reverse = Boolean(options.motionReverse);
  const dir = reverse ? -1 : 1;
  const style = options.animStyle ?? 'drift';
  const layerSpeed = 0.42 + (layer.settings.speed || 55) / 60;
  const t = time * dir * layerSpeed;

  const hueShiftTurns =
    style === 'hue' ? (((t * 0.08 * motionAmp) % 1) + 1) % 1 : 0;
  const pulseGain =
    style === 'pulse' ? 1 + Math.sin(t * 2.1) * 0.16 * motionAmp : 1;
  const breatheScale =
    style === 'breathe' ? 1 + Math.sin(t * 1.45) * 0.22 * motionAmp : 1;

  const ribbonStops = computeAuroraWaveRibbonColors(layer.stops, nW, hueShiftTurns);
  const first = ribbonStops[0];
  const last = ribbonStops[ribbonStops.length - 1] || first;

  // High-fidelity atmospheric offscreen buffer for silky 60fps volumetric rendering
  const bufW = Math.min(420, Math.max(220, Math.round(w * 0.56)));
  const bufH = Math.max(140, Math.round((bufW * h) / w));
  let buf = options.scratchCanvas || null;
  if (!buf && typeof document !== 'undefined') {
    buf = document.createElement('canvas');
  }

  const drawInto = (targetCtx: CanvasRenderingContext2D, tw: number, th: number) => {
    targetCtx.clearRect(0, 0, tw, th);

    // 1. Optional Night-Sky Base + Deep Atmospheric Horizon Wash
    if (layer.settings.useBlobBg) {
      const [br, bg, bb] = hexToRgb(layer.settings.blobBgHex || '#050816') || [5, 8, 22];
      const ba = clampNum(layer.settings.blobBgAlpha ?? 1, 0, 1);
      targetCtx.fillStyle = `rgba(${br},${bg},${bb},${ba})`;
      targetCtx.fillRect(0, 0, tw, th);
    }

    const skyGrd = targetCtx.createLinearGradient(0, 0, tw * 0.85, th);
    skyGrd.addColorStop(
      0,
      `rgba(${Math.round(first.r * 0.36)},${Math.round(first.g * 0.4)},${Math.round(first.b * 0.54)},${+(bri * 0.46).toFixed(3)})`
    );
    skyGrd.addColorStop(
      0.52,
      `rgba(${Math.round((first.r + last.r) * 0.25)},${Math.round((first.g + last.g) * 0.25)},${Math.round((first.b + last.b) * 0.36)},${+(bri * 0.38).toFixed(3)})`
    );
    skyGrd.addColorStop(
      1,
      `rgba(${Math.round(last.r * 0.32)},${Math.round(last.g * 0.32)},${Math.round(last.b * 0.48)},${+(bri * 0.5).toFixed(3)})`
    );
    targetCtx.fillStyle = skyGrd;
    targetCtx.fillRect(0, 0, tw, th);

    // 2. Transform coordinate space around focal center (posX, posY) and flow angle
    targetCtx.save();
    targetCtx.globalCompositeOperation = 'screen';

    const cx = (clampNum(layer.settings.posX ?? 50, 0, 100) / 100) * tw;
    const cy = (clampNum(layer.settings.posY ?? 50, 0, 100) / 100) * th;
    const angleRad = (((layer.settings.angle ?? 135) - 135) * Math.PI) / 180;
    targetCtx.translate(cx, cy);
    if (Math.abs(angleRad) > 0.002) {
      targetCtx.rotate(angleRad);
    }
    targetCtx.translate(-tw * 0.5, -th * 0.5);

    // Full diagonal overscan guarantees 0 corner clipping at any angle or focal offset
    const diag = Math.hypot(tw, th);
    const overscanX = (diag - tw) * 0.5 + tw * 0.32;
    const steps = 32;

    const baseBlur = Math.max(
      4,
      Math.round(Math.min(tw, th) * (0.032 + softnessNorm * 0.115))
    );
    if ('filter' in targetCtx) {
      targetCtx.filter = `blur(${baseBlur}px)`;
    }

    const evalWaveY = (xn: number, wi: number, yCenter: number) => {
      const disp = evaluateAuroraWaveDisplacement({
        xn,
        waveIndex: wi,
        waveCount: nW,
        time,
        speed: layer.settings.speed ?? 55,
        complexity: cmpl,
        motionIntensity,
        breatheScale,
        parallaxX: options.parallaxX,
        parallaxY: options.parallaxY,
        reverse,
        distortion: rayShimmer,
      });
      return yCenter + disp * th;
    };

    // Pass 2A: Asymmetric Volumetric Borealis Curtains
    for (let wi = 0; wi < nW; wi++) {
      const stop = ribbonStops[wi];
      const norm = nW === 1 ? 0.5 : wi / (nW - 1);
      const yCenter = th * (0.2 + norm * 0.56);
      // Borealis curtains reach high into the upper atmosphere and ignite sharply along the lower rim
      const upperReach =
        th * (0.24 + (wi % 2 === 0 ? 0.08 : 0.04) + softnessNorm * 0.09) * breatheScale;
      const lowerRim =
        th * (0.12 + (wi % 2 === 0 ? 0.03 : 0.02) + softnessNorm * 0.05) * breatheScale;
      const alphaCore = clampNum(stop.a * bri * 0.86 * pulseGain, 0.16, 0.98);
      const alphaMid = clampNum(alphaCore * 0.52, 0.08, 0.76);

      const upperPts: Array<[number, number]> = [];
      const lowerPts: Array<[number, number]> = [];
      for (let si = 0; si <= steps; si++) {
        const u = si / steps;
        const x = -overscanX + u * (tw + overscanX * 2);
        const xn = x / tw;
        const yc = evalWaveY(xn, wi, yCenter);
        const swell = 0.8 + 0.42 * Math.sin(u * Math.PI * 1.5 + t * 0.52 + wi * 1.25);
        upperPts.push([x, yc - upperReach * swell]);
        lowerPts.push([x, yc + lowerRim * (0.9 + 0.2 * Math.cos(u * Math.PI + wi))]);
      }

      targetCtx.beginPath();
      targetCtx.moveTo(upperPts[0][0], upperPts[0][1]);
      for (let i = 1; i < upperPts.length; i++) {
        targetCtx.lineTo(upperPts[i][0], upperPts[i][1]);
      }
      for (let i = lowerPts.length - 1; i >= 0; i--) {
        targetCtx.lineTo(lowerPts[i][0], lowerPts[i][1]);
      }
      targetCtx.closePath();

      const grd = targetCtx.createLinearGradient(
        0,
        yCenter - upperReach * 1.35,
        0,
        yCenter + lowerRim * 1.35
      );
      grd.addColorStop(0, `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},0)`);
      grd.addColorStop(
        0.34,
        `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},${(alphaMid * 0.72).toFixed(3)})`
      );
      grd.addColorStop(
        0.68,
        `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},${alphaCore.toFixed(3)})`
      );
      grd.addColorStop(
        0.84,
        `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},${(alphaMid * 0.85).toFixed(3)})`
      );
      grd.addColorStop(1, `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},0)`);
      targetCtx.fillStyle = grd;
      targetCtx.fill();

      // Luminous ambient plume orb along the curtain crest for organic volumetric glow
      const orbX = tw * (0.18 + norm * 0.64 + Math.sin(t * 0.55 + wi * 1.7) * 0.14);
      const orbY = evalWaveY(orbX / tw, wi, yCenter);
      const orbR = Math.max(tw, th) * (0.36 + (wi % 2) * 0.08);
      const orbGrd = targetCtx.createRadialGradient(orbX, orbY, 0, orbX, orbY, orbR);
      orbGrd.addColorStop(
        0,
        `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},${(alphaCore * 0.62).toFixed(3)})`
      );
      orbGrd.addColorStop(
        0.5,
        `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},${(alphaCore * 0.24).toFixed(3)})`
      );
      orbGrd.addColorStop(1, `rgba(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)},0)`);
      targetCtx.fillStyle = orbGrd;
      targetCtx.fillRect(-overscanX, -diag * 0.5, tw + overscanX * 2, diag * 2);
    }

    // Pass 3: Vertical Magnetic-Field Borealis Ray Striations (driven by rayShimmer / distortion)
    if (rayShimmer > 2) {
      const rayBlur = Math.max(2, Math.round(Math.min(tw, th) * (0.016 + softnessNorm * 0.025)));
      if ('filter' in targetCtx) {
        targetCtx.filter = `blur(${rayBlur}px)`;
      }
      const raySamples = 22;
      for (let wi = 0; wi < nW; wi++) {
        const stop = ribbonStops[wi];
        const norm = nW === 1 ? 0.5 : wi / (nW - 1);
        const yCenter = th * (0.2 + norm * 0.56);
        const rayR = Math.min(255, Math.round(stop.r + (255 - stop.r) * 0.35));
        const rayG = Math.min(255, Math.round(stop.g + (255 - stop.g) * 0.35));
        const rayB = Math.min(255, Math.round(stop.b + (255 - stop.b) * 0.35));

        for (let ri = 1; ri < raySamples; ri++) {
          const u = ri / raySamples;
          const intensity = computeAuroraRayShimmer({
            u,
            waveIndex: wi,
            time,
            distortion: rayShimmer,
            reverse,
          });
          if (intensity < 0.08) continue;

          const x = -overscanX * 0.4 + u * (tw + overscanX * 0.8);
          const yBase = evalWaveY(x / tw, wi, yCenter);
          const pillarHeight = th * (0.18 + intensity * 0.24) * breatheScale;
          const pillarWidth = Math.max(3, tw * (0.024 + intensity * 0.022));
          const pillarAlpha = clampNum(stop.a * bri * intensity * 0.58 * pulseGain, 0.04, 0.65);

          const pGrd = targetCtx.createLinearGradient(x, yBase - pillarHeight, x, yBase + th * 0.05);
          pGrd.addColorStop(0, `rgba(${rayR},${rayG},${rayB},0)`);
          pGrd.addColorStop(0.55, `rgba(${rayR},${rayG},${rayB},${(pillarAlpha * 0.52).toFixed(3)})`);
          pGrd.addColorStop(0.86, `rgba(${rayR},${rayG},${rayB},${pillarAlpha.toFixed(3)})`);
          pGrd.addColorStop(1, `rgba(${rayR},${rayG},${rayB},0)`);
          targetCtx.fillStyle = pGrd;
          targetCtx.fillRect(x - pillarWidth * 0.5, yBase - pillarHeight, pillarWidth, pillarHeight + th * 0.05);
        }
      }
    }

    // Pass 4: Silky Specular Ignition Crest Filaments along each curtain's lower luminous rim
    const veilBlur = Math.max(3, Math.round(Math.min(tw, th) * (0.025 + softnessNorm * 0.035)));
    if ('filter' in targetCtx) {
      targetCtx.filter = `blur(${veilBlur}px)`;
    }
    for (let wi = 0; wi < nW; wi++) {
      const stop = ribbonStops[wi];
      const norm = nW === 1 ? 0.5 : wi / (nW - 1);
      const yCenter = th * (0.2 + norm * 0.56);
      const highlightR = Math.min(255, Math.round(stop.r + (255 - stop.r) * 0.46));
      const highlightG = Math.min(255, Math.round(stop.g + (255 - stop.g) * 0.46));
      const highlightB = Math.min(255, Math.round(stop.b + (255 - stop.b) * 0.46));
      const veilAlpha = clampNum(stop.a * bri * 0.48 * pulseGain, 0.08, 0.64);

      targetCtx.beginPath();
      for (let si = 0; si <= steps; si++) {
        const u = si / steps;
        const x = -overscanX + u * (tw + overscanX * 2);
        const y = evalWaveY(x / tw, wi, yCenter) + th * 0.015;
        if (si === 0) targetCtx.moveTo(x, y);
        else targetCtx.lineTo(x, y);
      }
      const strokeGrd = targetCtx.createLinearGradient(-overscanX * 0.5, 0, tw + overscanX * 0.5, 0);
      strokeGrd.addColorStop(0, `rgba(${highlightR},${highlightG},${highlightB},0)`);
      strokeGrd.addColorStop(0.22, `rgba(${highlightR},${highlightG},${highlightB},${veilAlpha.toFixed(3)})`);
      strokeGrd.addColorStop(0.78, `rgba(${highlightR},${highlightG},${highlightB},${(veilAlpha * 0.88).toFixed(3)})`);
      strokeGrd.addColorStop(1, `rgba(${highlightR},${highlightG},${highlightB},0)`);
      targetCtx.strokeStyle = strokeGrd;
      targetCtx.lineWidth = Math.max(2, th * 0.038);
      targetCtx.lineCap = 'round';
      targetCtx.stroke();
    }

    if ('filter' in targetCtx) {
      targetCtx.filter = 'none';
    }
    targetCtx.restore();
  };

  if (buf) {
    if (buf.width !== bufW || buf.height !== bufH) {
      buf.width = bufW;
      buf.height = bufH;
    }
    const bctx = buf.getContext('2d');
    if (bctx) {
      drawInto(bctx, bufW, bufH);
      ctx.save();
      ctx.imageSmoothingEnabled = true;
      ctx.imageSmoothingQuality = 'high';
      ctx.drawImage(buf, 0, 0, w, h);
      ctx.restore();
      return;
    }
  }

  drawInto(ctx, w, h);
}

/**
 * Renders any Chroma Studio layer stack directly onto a Canvas2D context so it can be
 * exported as crisp PNG/JPG or applied directly onto NexGen Design OS canvas layers.
 */
export function renderChromaCompositionToCanvas(
  canvas: HTMLCanvasElement,
  layers: ChromaLayer[],
  options: {
    width: number;
    height: number;
    isDark: boolean;
    postFx: ChromaPostFx;
    fxIntensity: number;
    auroraTime?: number;
    ribbonElapsedSec?: number;
    animStyle?: ChromaAnimStyle;
    animSpeed?: number;
    motionIntensity?: number;
    motionReverse?: boolean;
  }
): string {
  canvas.width = options.width;
  canvas.height = options.height;
  const ctx = canvas.getContext('2d');
  if (!ctx) return '';

  const w = options.width;
  const h = options.height;
  ctx.clearRect(0, 0, w, h);
  ctx.fillStyle = options.isDark ? '#0D1117' : '#F8FAFC';
  ctx.fillRect(0, 0, w, h);

  const reversed = [...layers].reverse().filter((l) => l.visible);
  const time = options.auroraTime ?? 0.6;

  for (const layer of reversed) {
    if (!layer.stops.length) continue;
    ctx.save();
    ctx.globalAlpha = clampNum(layer.opacity, 0, 1);
    ctx.globalCompositeOperation = (layer.blendMode || 'source-over') as GlobalCompositeOperation;
    if (layer.blendMode === 'normal') ctx.globalCompositeOperation = 'source-over';

    const sorted = [...layer.stops].sort((a, b) => a.pos - b.pos);

    if (layer.type === 'linear') {
      const rad = ((layer.settings.angle - 90) * Math.PI) / 180;
      const dx = Math.cos(rad);
      const dy = Math.sin(rad);
      const len = Math.hypot(w, h) / 2;
      const cx = w / 2;
      const cy = h / 2;
      const grd = ctx.createLinearGradient(cx - dx * len, cy - dy * len, cx + dx * len, cy + dy * len);
      sorted.forEach((s) =>
        grd.addColorStop(
          clampNum(s.pos / 100, 0, 1),
          `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a})`
        )
      );
      ctx.fillStyle = grd;
      ctx.fillRect(0, 0, w, h);
    } else if (layer.type === 'radial') {
      const cx = (layer.settings.posX / 100) * w;
      const cy = (layer.settings.posY / 100) * h;
      const rx = Math.max(10, ((layer.settings.width || 70) / 100) * w);
      const ry = Math.max(10, ((layer.settings.height || 70) / 100) * h);
      ctx.save();
      ctx.translate(cx, cy);
      ctx.scale(1, ry / rx);
      const grd = ctx.createRadialGradient(0, 0, 0, 0, 0, rx);
      sorted.forEach((s) =>
        grd.addColorStop(
          clampNum(s.pos / 100, 0, 1),
          `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a})`
        )
      );
      ctx.fillStyle = grd;
      ctx.fillRect(-w * 2, -h * 2, w * 4, h * 4);
      ctx.restore();
    } else if (layer.type === 'conic' && typeof ctx.createConicGradient === 'function') {
      const cx = (layer.settings.posX / 100) * w;
      const cy = (layer.settings.posY / 100) * h;
      const grd = ctx.createConicGradient(((layer.settings.angle - 90) * Math.PI) / 180, cx, cy);
      sorted.forEach((s) =>
        grd.addColorStop(
          clampNum(s.pos / 100, 0, 1),
          `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a})`
        )
      );
      const first = sorted[0];
      grd.addColorStop(1, `rgba(${Math.round(first.r)},${Math.round(first.g)},${Math.round(first.b)},${first.a})`);
      ctx.fillStyle = grd;
      ctx.fillRect(0, 0, w, h);
    } else if (layer.type === 'mesh') {
      const cols = Math.max(2, layer.settings.meshCols || 3);
      const rows = Math.max(2, layer.settings.meshRows || 3);
      const pts = ensureMeshPoints(cols, rows, layer.settings.meshPoints);
      const radius = (Math.max(w, h) * 1.25) / Math.max(cols, rows);
      const first = layer.stops[0];
      const last = layer.stops[layer.stops.length - 1] || first;
      const baseGrd = ctx.createLinearGradient(0, 0, w, h);
      baseGrd.addColorStop(
        0,
        `rgba(${Math.round(first.r)},${Math.round(first.g)},${Math.round(first.b)},${+(first.a * 0.55).toFixed(2)})`
      );
      baseGrd.addColorStop(
        1,
        `rgba(${Math.round(last.r)},${Math.round(last.g)},${Math.round(last.b)},${+(last.a * 0.55).toFixed(2)})`
      );
      ctx.fillStyle = baseGrd;
      ctx.fillRect(0, 0, w, h);

      layer.stops.forEach((s, i) => {
        const pt = pts[i] || {
          x: ((i % cols) / (cols - 1)) * 100,
          y: (Math.floor(i / cols) / (rows - 1)) * 100,
        };
        const cx = (pt.x / 100) * w;
        const cy = (pt.y / 100) * h;
        const grd = ctx.createRadialGradient(cx, cy, 0, cx, cy, radius);
        grd.addColorStop(0, `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a})`);
        grd.addColorStop(1, `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},0)`);
        ctx.fillStyle = grd;
        ctx.fillRect(0, 0, w, h);
      });
    } else if (layer.type === 'blob' || layer.type === 'liquid') {
      if (layer.settings.useBlobBg) {
        const [r, g, b] = hexToRgb(layer.settings.blobBgHex || '#000000') || [0, 0, 0];
        ctx.fillStyle = `rgba(${r},${g},${b},${layer.settings.blobBgAlpha ?? 1})`;
        ctx.fillRect(0, 0, w, h);
      }
      layer.settings.blobs.forEach((b, i) => {
        const s = layer.stops[i] || layer.stops[0];
        const cx = (b.x / 100) * w;
        const cy = (b.y / 100) * h;
        const rx = Math.max(8, (b.width / 100) * w);
        const ry = Math.max(8, (b.height / 100) * h);
        const hardStop = clampNum((100 - (b.feather ?? 100)) / 100, 0, 0.98);
        const alpha = +(s.a * (b.opacity ?? 1)).toFixed(3);
        ctx.save();
        ctx.translate(cx, cy);
        ctx.scale(1, ry / rx);
        const grd = ctx.createRadialGradient(0, 0, 0, 0, 0, rx);
        grd.addColorStop(0, `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${alpha})`);
        grd.addColorStop(hardStop, `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${alpha})`);
        grd.addColorStop(1, `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},0)`);
        ctx.fillStyle = grd;
        ctx.fillRect(-w * 2, -h * 2, w * 4, h * 4);
        ctx.restore();
      });
    } else if (layer.type === 'aurora') {
      renderAuroraLayerToContext(ctx, w, h, layer, time, {
        animStyle: options.animStyle,
        motionIntensity: options.motionIntensity,
        motionReverse: options.motionReverse,
      });
    } else if (layer.type === 'stripes') {
      renderRibbonFieldToContext(ctx, w, h, {
        stops: layer.stops,
        angle: layer.settings.angle ?? 32,
        centerX: layer.settings.posX ?? 50,
        centerY: layer.settings.posY ?? 50,
        softness: layer.settings.softness ?? 24,
        wave: layer.settings.wave ?? 14,
        elapsedSec: options.ribbonElapsedSec ?? 0,
        speed: options.animSpeed ?? 100,
        motionAmount: options.motionIntensity ?? 0,
        motionReverse: options.motionReverse ?? false,
        baseWaveClock: RIBBON_INITIAL_WAVE_CLOCK,
        grain: 0,
        seed: layer.settings.seed ?? BG_01_PARAMS.seed,
        backdrop: layer.settings.backdrop,
        maxRenderDim: 0,
      });
    }

    ctx.restore();
  }

  // Post-processing overlay for exported raster
  if (options.postFx === 'halftone' && options.fxIntensity > 0) {
    ctx.save();
    ctx.globalAlpha = (options.fxIntensity / 100) * 0.32;
    ctx.fillStyle = '#000000';
    for (let y = 4; y < h; y += 10) {
      for (let x = 4; x < w; x += 10) {
        ctx.beginPath();
        ctx.arc(x, y, 2, 0, Math.PI * 2);
        ctx.fill();
      }
    }
    ctx.restore();
  } else if (options.postFx === 'grain' && options.fxIntensity > 0) {
    // Deterministic seeded overlay film grain matching SVG feTurbulence opacity = fxIntensity / 200
    const grainOpacity = clampNum(options.fxIntensity, 0, 100) / 200;
    const grainTile = buildSeededGrainTile(BG_01_PARAMS.seed, 128);
    const imgData = ctx.getImageData(0, 0, w, h);
    const data = imgData.data;
    for (let py = 0; py < h; py++) {
      const gyOff = (py & 127) * 128;
      for (let px = 0; px < w; px++) {
        const idx = (py * w + px) * 4;
        const n = grainTile[gyOff + (px & 127)];
        for (let c = 0; c < 3; c++) {
          const base = data[idx + c] / 255;
          const ov = base < 0.5 ? 2 * base * n : 1 - 2 * (1 - base) * (1 - n);
          data[idx + c] = Math.round((base + (ov - base) * grainOpacity) * 255);
        }
      }
    }
    ctx.putImageData(imgData, 0, 0);
  } else if (options.postFx === 'dither' && options.fxIntensity > 0) {
    ctx.save();
    const alpha = (options.fxIntensity / 100) * 0.22;
    ctx.fillStyle = `rgba(0,0,0,${alpha})`;
    for (let y = 0; y < h; y += 4) {
      for (let x = (y / 4) % 2 === 0 ? 0 : 2; x < w; x += 4) {
        ctx.fillRect(x, y, 2, 2);
      }
    }
    ctx.restore();
  }

  return canvas.toDataURL('image/png', 1);
}
