export interface RibbonStop {
  r: number;
  g: number;
  b: number;
  a: number;
  pos: number;
  name?: string;
  id?: string;
}

export interface RibbonColorSpec {
  id: string;
  hex: string;
  pos: number;
  name: string;
}

export interface RibbonFieldParams {
  mode: 'stripes';
  colors: RibbonColorSpec[];
  angle: number;
  centerX: number;
  centerY: number;
  scale: number;
  softness: number;
  wave: number;
  distortion: number;
  grain: number;
  vignette: number;
  animated: boolean;
  speed: number;
  motionAmount: number;
  motionReverse: boolean;
  seed: number;
  backdrop: string;
  initialWaveClock: number;
}

export interface FeatheredStripeStop {
  r: number;
  g: number;
  b: number;
  a: number;
  pos: number;
  hex: string;
}

export interface RibbonMotionState {
  ph: number;
  amt: number;
  dir: 1 | -1;
  spin: number;
  effectiveAngle: number;
  waveClock: number;
}

export interface RibbonFieldRenderConfig {
  stops: RibbonStop[];
  angle: number;
  centerX?: number;
  centerY?: number;
  softness: number;
  wave: number;
  elapsedSec: number;
  speed?: number;
  motionAmount?: number;
  motionReverse?: boolean;
  baseWaveClock?: number;
  /** Optional bitmap grain strength 0..100 baked directly into the canvas pass */
  grain?: number;
  seed?: number;
  backdrop?: string;
  /** Live preview scratch canvas for smooth upscaled rendering */
  scratchCanvas?: HTMLCanvasElement | null;
  /** Max internal pixel dimension for interactive preview (default 640; pass 0 for native w×h) */
  maxRenderDim?: number;
  /** Optional parallax shift in normalized units (-0.1..0.1) */
  parallaxX?: number;
  parallaxY?: number;
}

export const RIBBON_INITIAL_WAVE_CLOCK = 20.75;

/**
 * Exact BG_01 ("Ribbon Field") parameters from 21st.dev community gradients.
 */
export const BG_01_PARAMS: RibbonFieldParams = {
  mode: 'stripes',
  colors: [
    { id: 'c997_53717', hex: '#FFFFFF', pos: 18, name: 'White' },
    { id: 'c998_89478', hex: '#78B8F9', pos: 57, name: 'Sky blue' },
    { id: 'c999_25239', hex: '#5667FF', pos: 18, name: 'Ultramarine' },
    { id: 'c1000_61000', hex: '#4D2FF9', pos: 100, name: 'Iris' },
  ],
  angle: 32,
  centerX: 50,
  centerY: 50,
  scale: 68,
  softness: 24,
  wave: 14,
  distortion: 28,
  grain: 42,
  vignette: 0,
  animated: true,
  speed: 100,
  motionAmount: 0,
  motionReverse: false,
  seed: 174074637,
  backdrop: '#0B1220',
  initialWaveClock: RIBBON_INITIAL_WAVE_CLOCK,
};

function clamp(v: number, min: number, max: number): number {
  return v < min ? min : v > max ? max : v;
}

function rgbToHexUpper(r: number, g: number, b: number): string {
  const cr = clamp(Math.round(r), 0, 255);
  const cg = clamp(Math.round(g), 0, 255);
  const cb = clamp(Math.round(b), 0, 255);
  return `#${((1 << 24) + (cr << 16) + (cg << 8) + cb).toString(16).slice(1).toUpperCase()}`;
}

export function parseRibbonHex(hex: string): [number, number, number] {
  let clean = hex.trim().replace(/^#/, '');
  if (clean.length === 3) {
    clean = clean[0] + clean[0] + clean[1] + clean[1] + clean[2] + clean[2];
  }
  const m = clean.match(/^([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i);
  if (!m) return [255, 255, 255];
  return [parseInt(m[1], 16), parseInt(m[2], 16), parseInt(m[3], 16)];
}

export function createBg01RibbonStops(): RibbonStop[] {
  return BG_01_PARAMS.colors.map((c) => {
    const [r, g, b] = parseRibbonHex(c.hex);
    return { r, g, b, a: 1, pos: c.pos, name: c.name, id: c.id };
  });
}

/**
 * Computes exact feathered stripe intervals from user stops and `softness` (0..100).
 * Keeps floating-point positions unquantised for smooth per-frame animation.
 *
 * For BG_01 (#FFFFFF@18, #78B8F9@57, #5667FF@18, #4D2FF9@100, softness=24):
 * Produces:
 *   #FFFFFF 0%..18%, #5667FF 18%..37.5%, #78B8F9 42.18%..73.82%, #4D2FF9 78.5%..100%
 */
export function computeRibbonStripeStops(
  stops: RibbonStop[],
  softness: number
): FeatheredStripeStop[] {
  if (!stops.length) return [];
  const sorted = [...stops].sort((a, b) => a.pos - b.pos);
  const softFrac = clamp(softness, 0, 100) / 100;
  const n = sorted.length;
  const out: FeatheredStripeStop[] = [];

  for (let i = 0; i < n; i++) {
    const cur = sorted[i];
    const lo = i === 0 ? 0 : (sorted[i - 1].pos + cur.pos) / 2;
    const hi = i === n - 1 ? 100 : (cur.pos + sorted[i + 1].pos) / 2;
    const halfSpan = Math.max(0, Math.min(cur.pos - lo, hi - cur.pos));
    const feather = halfSpan * softFrac;
    const startPos = clamp(i === 0 ? 0 : lo + feather, 0, 100);
    const endPos = clamp(i === n - 1 ? 100 : hi - feather, startPos, 100);
    const hex = rgbToHexUpper(cur.r, cur.g, cur.b);

    out.push({ r: cur.r, g: cur.g, b: cur.b, a: cur.a, pos: startPos, hex });
    out.push({ r: cur.r, g: cur.g, b: cur.b, a: cur.a, pos: endPos, hex });
  }

  return out;
}

/**
 * Computes continuous, unquantised Ribbon Field motion state at elapsed time `elapsedSec`.
 * Every modulation evaluates to exact 0 at `ph === 0` so playback starts without snapping.
 * Hard bands sway (`angle + sin(spin * 0.6) * 28 * amt`) instead of spinning,
 * and curved bands advance their wave clock from `20.75` to `20.75 + ph * 1.2`.
 */
export function computeRibbonFieldMotion(
  elapsedSec: number,
  opts: {
    angle: number;
    speed?: number;
    motionAmount?: number;
    motionReverse?: boolean;
    baseWaveClock?: number;
  }
): RibbonMotionState {
  const speedScale = clamp(opts.speed ?? 100, 0, 300) / 100;
  const ph = elapsedSec * speedScale;
  const amt = clamp(opts.motionAmount ?? 0, 0, 100) / 100;
  const dir: 1 | -1 = opts.motionReverse ? -1 : 1;
  const spin = ph * dir;
  const effectiveAngle = opts.angle + Math.sin(spin * 0.6) * 28 * amt;
  const waveClock = (opts.baseWaveClock ?? RIBBON_INITIAL_WAVE_CLOCK) + ph * 1.2;

  return { ph, amt, dir, spin, effectiveAngle, waveClock };
}

function formatPct(val: number): string {
  const rounded = Number(val.toFixed(2));
  return `${rounded}%`;
}

/**
 * Builds the exact CSS linear-gradient representation for a Ribbon Field layer.
 * Exact when `wave === 0`, and faithful CSS fallback when `wave > 0`.
 */
export function buildRibbonFieldCssGradient(
  stops: RibbonStop[],
  angle: number,
  softness: number
): string {
  const feathered = computeRibbonStripeStops(stops, softness);
  if (!feathered.length) return 'none';
  const angleStr = Number(angle.toFixed(3));
  const stopList = feathered
    .map((s) => {
      const color =
        s.a >= 0.999
          ? s.hex
          : `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${Number(s.a.toFixed(3))})`;
      return `${color} ${formatPct(s.pos)}`;
    })
    .join(', ');
  return `linear-gradient(${angleStr}deg, ${stopList})`;
}

/**
 * Generates the exact SVG fractalNoise data URL used for tactile Ribbon Field grain.
 */
export function buildRibbonGrainSvgUrl(grain: number): string {
  const opacity = (clamp(grain, 0, 100) / 200).toFixed(3);
  return `url("data:image/svg+xml,<svg xmlns='http://www.w3.org/2000/svg' width='120' height='120'><filter id='n'><feTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='2' stitchTiles='stitch'/></filter><rect width='100%' height='100%' filter='url(%23n)' opacity='${opacity}'/></svg>")`;
}

/**
 * Builds a high-precision RGBA lookup table (default 1024 entries) from feathered stripe stops.
 */
export function buildRibbonFieldLut(
  stops: RibbonStop[],
  softness: number,
  size = 1024
): Uint8ClampedArray {
  const lut = new Uint8ClampedArray(size * 4);
  const feathered = computeRibbonStripeStops(stops, softness);
  if (!feathered.length) return lut;

  let seg = 0;
  const lastIdx = feathered.length - 1;

  for (let i = 0; i < size; i++) {
    const pct = (i / (size - 1)) * 100;
    while (seg < lastIdx - 1 && pct > feathered[seg + 1].pos) {
      seg += 1;
    }
    // Skip zero-width transitions cleanly when pct >= next.pos
    while (seg < lastIdx && feathered[seg].pos === feathered[seg + 1].pos && pct >= feathered[seg + 1].pos) {
      seg += 1;
    }

    const left = feathered[seg];
    const right = feathered[Math.min(seg + 1, lastIdx)];
    let r = left.r;
    let g = left.g;
    let b = left.b;
    let a = left.a;

    if (right.pos > left.pos && pct > left.pos) {
      const t = clamp((pct - left.pos) / (right.pos - left.pos), 0, 1);
      r = left.r + (right.r - left.r) * t;
      g = left.g + (right.g - left.g) * t;
      b = left.b + (right.b - left.b) * t;
      a = left.a + (right.a - left.a) * t;
    }

    const off = i * 4;
    lut[off] = Math.round(clamp(r, 0, 255));
    lut[off + 1] = Math.round(clamp(g, 0, 255));
    lut[off + 2] = Math.round(clamp(b, 0, 255));
    lut[off + 3] = Math.round(clamp(a * 255, 0, 255));
  }

  return lut;
}

export function sampleRibbonLut(
  lut: Uint8ClampedArray,
  u: number
): [number, number, number, number] {
  const count = lut.length / 4;
  if (count <= 0) return [0, 0, 0, 255];
  const f = clamp(u, 0, 1) * (count - 1);
  const i0 = Math.floor(f);
  const i1 = Math.min(count - 1, i0 + 1);
  const frac = f - i0;
  const o0 = i0 * 4;
  const o1 = i1 * 4;
  return [
    lut[o0] + (lut[o1] - lut[o0]) * frac,
    lut[o0 + 1] + (lut[o1 + 1] - lut[o0 + 1]) * frac,
    lut[o0 + 2] + (lut[o1 + 2] - lut[o0 + 2]) * frac,
    lut[o0 + 3] + (lut[o1 + 3] - lut[o0 + 3]) * frac,
  ];
}

// Seeded 128x128 monochrome noise tile cache for flicker-free overlay grain
const grainTileCache = new Map<number, Float32Array>();

export function buildSeededGrainTile(seed = BG_01_PARAMS.seed, size = 128): Float32Array {
  const key = (seed >>> 0) ^ (size << 16);
  const cached = grainTileCache.get(key);
  if (cached) return cached;

  let s = (seed >>> 0) || 174074637;
  const nextRand = () => {
    s = (s + 0x6d2b79f5) >>> 0;
    let t = Math.imul(s ^ (s >>> 15), 1 | s);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };

  // Base white noise + light 2nd octave for crisp filmic fractal grain
  const raw = new Float32Array(size * size);
  for (let i = 0; i < raw.length; i++) {
    raw[i] = nextRand();
  }
  const tile = new Float32Array(size * size);
  for (let y = 0; y < size; y++) {
    const y2 = (y >> 1) * size;
    for (let x = 0; x < size; x++) {
      const fine = raw[y * size + x];
      const coarse = raw[y2 + (x >> 1)];
      tile[y * size + x] = fine * 0.72 + coarse * 0.28;
    }
  }

  if (grainTileCache.size > 16) grainTileCache.clear();
  grainTileCache.set(key, tile);
  return tile;
}

function overlayChannel(base255: number, noise01: number, opacity: number): number {
  const base = base255 / 255;
  const blended =
    base < 0.5 ? 2 * base * noise01 : 1 - 2 * (1 - base) * (1 - noise01);
  return (base + (blended - base) * opacity) * 255;
}

/**
 * Renders the Ribbon Field canvas stripe field along `effectiveAngle` with exact
 * feathered stripe bands, cross-axis sine wave displacement:
 *   `(wave / 100) * 0.35 * sin(cross * 2.4 * 2π + clock)`
 * 2-tap analytical anti-aliasing for silky diagonal transitions, and optional seeded
 * overlay grain.
 */
export function renderRibbonFieldToContext(
  ctx: CanvasRenderingContext2D,
  w: number,
  h: number,
  config: RibbonFieldRenderConfig
): void {
  if (!config.stops.length || w <= 0 || h <= 0) return;

  const motion = computeRibbonFieldMotion(config.elapsedSec, {
    angle: config.angle,
    speed: config.speed ?? 100,
    motionAmount: config.motionAmount ?? 0,
    motionReverse: config.motionReverse ?? false,
    baseWaveClock: config.baseWaveClock ?? RIBBON_INITIAL_WAVE_CLOCK,
  });

  const maxDim = config.maxRenderDim === undefined ? 640 : config.maxRenderDim;
  let rw = Math.max(1, Math.round(w));
  let rh = Math.max(1, Math.round(h));
  if (maxDim > 0 && Math.max(rw, rh) > maxDim) {
    const scale = maxDim / Math.max(rw, rh);
    rw = Math.max(2, Math.round(rw * scale));
    rh = Math.max(2, Math.round(rh * scale));
  }

  const lutSize = 1024;
  const lut = buildRibbonFieldLut(config.stops, config.softness, lutSize);
  const lutMax = lutSize - 1;

  const rad = (motion.effectiveAngle * Math.PI) / 180;
  // Exact CSS linear-gradient axis convention: 0deg = up (0,-1), 90deg = right (1,0)
  const ux = Math.sin(rad);
  const uy = -Math.cos(rad);
  // Perpendicular cross-axis
  const vx = Math.cos(rad);
  const vy = Math.sin(rad);

  const alongSpan = Math.max(1e-5, Math.abs(rw * ux) + Math.abs(rh * uy));
  const crossSpan = Math.max(1e-5, Math.abs(rw * vx) + Math.abs(rh * vy));

  const duDx = ux / alongSpan;
  const duDy = uy / alongSpan;
  const dcDx = vx / crossSpan;
  const dcDy = vy / crossSpan;

  const cx = rw * ((config.centerX ?? 50) / 100) + (config.parallaxX ?? 0) * rw;
  const cy = rh * ((config.centerY ?? 50) / 100) + (config.parallaxY ?? 0) * rh;

  const waveAmp = (clamp(config.wave, 0, 100) / 100) * 0.35;
  const waveFreq = 2.4 * Math.PI * 2;
  const waveClock = motion.waveClock;

  // Base analytical gradient length along the stripe normal
  const baseGradMag = Math.hypot(duDx, duDy);

  const grainOpacity = clamp(config.grain ?? 0, 0, 100) / 200;
  const useGrain = grainOpacity > 0.001;
  const grainSize = 128;
  const grainTile = useGrain ? buildSeededGrainTile(config.seed ?? BG_01_PARAMS.seed, grainSize) : null;

  let targetCanvas = config.scratchCanvas || null;
  const useScratch = rw !== Math.round(w) || rh !== Math.round(h);
  if (useScratch && !targetCanvas && typeof document !== 'undefined') {
    targetCanvas = document.createElement('canvas');
  }

  const paintCtx = useScratch && targetCanvas ? targetCanvas.getContext('2d') : ctx;
  if (!paintCtx) return;

  if (useScratch && targetCanvas) {
    if (targetCanvas.width !== rw || targetCanvas.height !== rh) {
      targetCanvas.width = rw;
      targetCanvas.height = rh;
    }
  }

  const imgData = paintCtx.createImageData(rw, rh);
  const data = imgData.data;

  let ptr = 0;
  for (let py = 0; py < rh; py++) {
    const dy = py + 0.5 - cy;
    const baseAlong = 0.5 + dy * duDy - cx * duDx;
    const baseCross = 0.5 + dy * dcDy - cx * dcDx;
    const gyOff = (py & 127) * grainSize;

    for (let px = 0; px < rw; px++) {
      const pxMid = px + 0.5;
      const along = baseAlong + pxMid * duDx;
      let u = along;
      let aaStep = baseGradMag * 0.65;

      if (waveAmp > 0) {
        const cross = baseCross + pxMid * dcDx;
        const theta = cross * waveFreq + waveClock;
        u += waveAmp * Math.sin(theta);
        // Full analytical screen-space derivative including wave curvature slope
        const dWaveDCross = waveAmp * waveFreq * Math.cos(theta);
        const gx = duDx + dWaveDCross * dcDx;
        const gy = duDy + dWaveDCross * dcDy;
        aaStep = Math.hypot(gx, gy) * 0.65;
      }

      // 4-tap smooth subpixel supersampling across pixel footprint
      const u0 = u - aaStep * 0.75;
      const u1 = u - aaStep * 0.25;
      const u2 = u + aaStep * 0.25;
      const u3 = u + aaStep * 0.75;

      const o0 = (((u0 <= 0 ? 0 : u0 >= 1 ? 1 : u0) * lutMax) | 0) << 2;
      const o1 = (((u1 <= 0 ? 0 : u1 >= 1 ? 1 : u1) * lutMax) | 0) << 2;
      const o2 = (((u2 <= 0 ? 0 : u2 >= 1 ? 1 : u2) * lutMax) | 0) << 2;
      const o3 = (((u3 <= 0 ? 0 : u3 >= 1 ? 1 : u3) * lutMax) | 0) << 2;

      let r = (lut[o0] + lut[o1] + lut[o2] + lut[o3]) * 0.25;
      let g = (lut[o0 + 1] + lut[o1 + 1] + lut[o2 + 1] + lut[o3 + 1]) * 0.25;
      let b = (lut[o0 + 2] + lut[o1 + 2] + lut[o2 + 2] + lut[o3 + 2]) * 0.25;
      const a = (lut[o0 + 3] + lut[o1 + 3] + lut[o2 + 3] + lut[o3 + 3]) * 0.25;

      if (useGrain && grainTile) {
        const n = grainTile[gyOff + (px & 127)];
        r = overlayChannel(r, n, grainOpacity);
        g = overlayChannel(g, n, grainOpacity);
        b = overlayChannel(b, n, grainOpacity);
      }

      data[ptr] = r;
      data[ptr + 1] = g;
      data[ptr + 2] = b;
      data[ptr + 3] = a;
      ptr += 4;
    }
  }

  paintCtx.putImageData(imgData, 0, 0);

  if (useScratch && targetCanvas) {
    ctx.save();
    ctx.imageSmoothingEnabled = true;
    ctx.imageSmoothingQuality = 'high';
    ctx.drawImage(targetCanvas, 0, 0, w, h);
    ctx.restore();
  }
}

/**
 * Generates self-contained unquantised Canvas2D JS code for a Ribbon Field layer.
 */
export function generateRibbonFieldCanvasJs(opts: {
  stops: RibbonStop[];
  angle: number;
  softness: number;
  wave: number;
  speed: number;
  motionAmount: number;
  motionReverse?: boolean;
  grain?: number;
  backdrop?: string;
}): string {
  const feathered = computeRibbonStripeStops(opts.stops, opts.softness);
  const stopsJson = JSON.stringify(
    feathered.map((s) => ({
      r: Math.round(s.r),
      g: Math.round(s.g),
      b: Math.round(s.b),
      a: Number(s.a.toFixed(3)),
      pos: Number(s.pos.toFixed(4)),
    }))
  );
  const speedScale = (clamp(opts.speed, 0, 300) / 100).toFixed(2);
  const amtScale = (clamp(opts.motionAmount, 0, 100) / 100).toFixed(2);
  const dirVal = opts.motionReverse ? -1 : 1;

  return `// Ribbon Field (BG_01) — Unquantised requestAnimationFrame Canvas Engine
const canvas = document.getElementById('ribbonCanvas');
const ctx = canvas.getContext('2d');
const FEATHERED_STOPS = ${stopsJson};
const BASE_ANGLE = ${opts.angle};
const WAVE = ${opts.wave};
const SPEED = ${speedScale};
const AMT = ${amtScale};
const DIR = ${dirVal};
const BASE_CLOCK = ${RIBBON_INITIAL_WAVE_CLOCK};

// Precompute 1024-entry RGBA LUT
const LUT_SIZE = 1024;
const LUT = new Uint8ClampedArray(LUT_SIZE * 4);
for (let i = 0, seg = 0; i < LUT_SIZE; i++) {
  const pct = (i / (LUT_SIZE - 1)) * 100;
  while (seg < FEATHERED_STOPS.length - 2 && pct > FEATHERED_STOPS[seg + 1].pos) seg++;
  while (seg < FEATHERED_STOPS.length - 1 && FEATHERED_STOPS[seg].pos === FEATHERED_STOPS[seg + 1].pos && pct >= FEATHERED_STOPS[seg + 1].pos) seg++;
  const a = FEATHERED_STOPS[seg], b = FEATHERED_STOPS[Math.min(seg + 1, FEATHERED_STOPS.length - 1)];
  const t = b.pos > a.pos && pct > a.pos ? Math.min(1, Math.max(0, (pct - a.pos) / (b.pos - a.pos))) : 0;
  LUT[i * 4] = Math.round(a.r + (b.r - a.r) * t);
  LUT[i * 4 + 1] = Math.round(a.g + (b.g - a.g) * t);
  LUT[i * 4 + 2] = Math.round(a.b + (b.b - a.b) * t);
  LUT[i * 4 + 3] = Math.round((a.a + (b.a - a.a) * t) * 255);
}

let startMs = null;
function frame(now) {
  if (startMs === null) startMs = now;
  const t = (now - startMs) / 1000;
  const ph = t * SPEED;
  const spin = ph * DIR;
  // Zero-snap sway at ph=0; never Math.round animated floats
  const angle = BASE_ANGLE + Math.sin(spin * 0.6) * 28 * AMT;
  const clock = BASE_CLOCK + ph * 1.2;

  const w = canvas.width, h = canvas.height;
  const rad = (angle * Math.PI) / 180;
  const ux = Math.sin(rad), uy = -Math.cos(rad);
  const vx = Math.cos(rad), vy = Math.sin(rad);
  const Lalong = Math.abs(w * ux) + Math.abs(h * uy);
  const Lcross = Math.abs(w * vx) + Math.abs(h * vy);
  const waveAmp = (WAVE / 100) * 0.35;
  const img = ctx.createImageData(w, h);
  const d = img.data;

  for (let y = 0, p = 0; y < h; y++) {
    const dy = y + 0.5 - h * 0.5;
    for (let x = 0; x < w; x++, p += 4) {
      const dx = x + 0.5 - w * 0.5;
      const along = 0.5 + (dx * ux + dy * uy) / Lalong;
      const cross = 0.5 + (dx * vx + dy * vy) / Lcross;
      const u = Math.min(1, Math.max(0, along + waveAmp * Math.sin(cross * 2.4 * Math.PI * 2 + clock)));
      const o = ((u * (LUT_SIZE - 1)) | 0) << 2;
      d[p] = LUT[o]; d[p + 1] = LUT[o + 1]; d[p + 2] = LUT[o + 2]; d[p + 3] = LUT[o + 3];
    }
  }
  ctx.putImageData(img, 0, 0);
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);`;
}
