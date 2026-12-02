import { Circle, FabricImage, FabricObject, Gradient, Group, Polygon, Rect, Triangle } from 'fabric';
import type { BorderSides, CornerRadii, ProtoTransition, StrokeDashStyle } from './types';
import { computeBevelOffsets, hexToRgba } from './math';

export interface StudioCustomProps {
  id?: string;
  customType?: string;
  name?: string;
  cornerRadii?: CornerRadii;
  independentCorners?: boolean;
  independentBorders?: boolean;
  borderSides?: BorderSides;
  protoTargetId?: string;
  protoTransition?: ProtoTransition;
  backdropBlur?: number;
  layerBlur?: number;
  isMasked?: boolean;
  maskInverted?: boolean;
  maskShape?: string;
  isMerged?: boolean;
  numPoints?: number;
  excludeFromExport?: boolean;
  strokeDashStyle?: StrokeDashStyle;
  gradientEnabled?: boolean;
  gradientStart?: string;
  gradientEnd?: string;
  gradientAngle?: number;
  // Inset (Inner) Shadow
  insetShadowEnabled?: boolean;
  insetShadowX?: number;
  insetShadowY?: number;
  insetShadowBlur?: number;
  insetShadowColor?: string;
  insetShadowOpacity?: number;
  // Bevel Edge
  bevelEnabled?: boolean;
  bevelSize?: number;
  bevelAngle?: number;
  bevelStrength?: number;
  bevelHighlightColor?: string;
  bevelShadowColor?: string;
  isArtboard?: boolean;
  rx?: number;
  ry?: number;
}

export type StudioFabricObject = FabricObject & StudioCustomProps;

export const STUDIO_SERIALIZE_PROPS: Array<keyof StudioCustomProps | string> = [
  'id',
  'customType',
  'name',
  'rx',
  'ry',
  'cornerRadii',
  'independentCorners',
  'independentBorders',
  'borderSides',
  'protoTargetId',
  'protoTransition',
  'backdropBlur',
  'layerBlur',
  'isMasked',
  'maskInverted',
  'maskShape',
  'isMerged',
  'numPoints',
  'excludeFromExport',
  'strokeUniform',
  'strokeDashStyle',
  'gradientEnabled',
  'gradientStart',
  'gradientEnd',
  'gradientAngle',
  'insetShadowEnabled',
  'insetShadowX',
  'insetShadowY',
  'insetShadowBlur',
  'insetShadowColor',
  'insetShadowOpacity',
  'bevelEnabled',
  'bevelSize',
  'bevelAngle',
  'bevelStrength',
  'bevelHighlightColor',
  'bevelShadowColor',
  'isArtboard',
  'underline',
  'linethrough',
];

let extensionsApplied = false;

function traceRoundedRectPath(
  ctx: CanvasRenderingContext2D,
  w: number,
  h: number,
  radii: [number, number, number, number],
  beginPath = true
): void {
  const x = -w / 2;
  const y = -h / 2;
  if (beginPath) ctx.beginPath();
  ctx.moveTo(x + radii[0], y);
  ctx.lineTo(x + w - radii[1], y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + radii[1]);
  ctx.lineTo(x + w, y + h - radii[2]);
  ctx.quadraticCurveTo(x + w, y + h, x + w - radii[2], y + h);
  ctx.lineTo(x + radii[3], y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - radii[3]);
  ctx.lineTo(x, y + radii[0]);
  ctx.quadraticCurveTo(x, y, x + radii[0], y);
  ctx.closePath();
}

function getRectRadii(rect: Rect & StudioCustomProps): [number, number, number, number] {
  const w = rect.width;
  const h = rect.height;
  if (rect.independentCorners && rect.cornerRadii) {
    return [
      Math.min(rect.cornerRadii.tl || 0, w / 2, h / 2),
      Math.min(rect.cornerRadii.tr || 0, w / 2, h / 2),
      Math.min(rect.cornerRadii.br || 0, w / 2, h / 2),
      Math.min(rect.cornerRadii.bl || 0, w / 2, h / 2),
    ];
  }
  const r = Math.min(rect.rx || rect.ry || 0, w / 2, h / 2);
  return [r, r, r, r];
}

function renderInsetAndBevelEffects(
  ctx: CanvasRenderingContext2D,
  obj: StudioFabricObject,
  traceSubpath: () => void,
  w: number,
  h: number
): void {
  const hasInset = Boolean(obj.insetShadowEnabled);
  const hasBevel = Boolean(obj.bevelEnabled && (obj.bevelSize ?? 0) > 0);
  if (!hasInset && !hasBevel) return;

  // Clip to shape interior so inner shadow & bevel never bleed outside
  ctx.save();
  ctx.beginPath();
  traceSubpath();
  ctx.clip();

  // 1. Inset (Inner) Shadow using inverse even-odd outer frame casting shadow inward
  if (hasInset) {
    const pad = Math.max(w, h) + 80;
    const ox = obj.insetShadowX ?? 0;
    const oy = obj.insetShadowY ?? 4;
    const blur = Math.max(0, obj.insetShadowBlur ?? 12);
    const color = hexToRgba(obj.insetShadowColor || '#000000', obj.insetShadowOpacity ?? 45);

    ctx.save();
    ctx.shadowColor = color;
    ctx.shadowBlur = blur;
    ctx.shadowOffsetX = ox;
    ctx.shadowOffsetY = oy;
    ctx.fillStyle = '#000000';

    ctx.beginPath();
    ctx.rect(-pad, -pad, pad * 2, pad * 2);
    // Append interior hole subpath WITHOUT calling beginPath() so evenodd punches out the interior
    traceSubpath();
    ctx.fill('evenodd');
    ctx.restore();
  }

  // 2. Bevel Edge (Directional highlight rim + opposite depth rim)
  if (hasBevel) {
    const size = Math.max(1, obj.bevelSize ?? 3);
    const angle = obj.bevelAngle ?? 135;
    const strength = obj.bevelStrength ?? 65;
    const { hx, hy, sx, sy } = computeBevelOffsets(size, angle);
    const hiColor = hexToRgba(obj.bevelHighlightColor || '#FFFFFF', strength);
    const loColor = hexToRgba(obj.bevelShadowColor || '#000000', strength);

    // Highlight rim shifted along light vector
    ctx.save();
    ctx.translate(hx, hy);
    ctx.beginPath();
    traceSubpath();
    ctx.strokeStyle = hiColor;
    ctx.lineWidth = Math.max(1.5, size * 1.4);
    ctx.stroke();
    ctx.restore();

    // Shadow depth rim shifted opposite light vector
    ctx.save();
    ctx.translate(sx, sy);
    ctx.beginPath();
    traceSubpath();
    ctx.strokeStyle = loColor;
    ctx.lineWidth = Math.max(1.5, size * 1.4);
    ctx.stroke();
    ctx.restore();
  }

  ctx.restore();
}

function renderPerSideBorders(
  ctx: CanvasRenderingContext2D,
  rect: Rect & StudioCustomProps
): void {
  if (!rect.independentBorders || !rect.borderSides || !rect.stroke || rect.stroke === 'transparent') {
    return;
  }
  const b = rect.borderSides;
  const w = rect.width;
  const h = rect.height;
  const x = -w / 2;
  const y = -h / 2;
  const strokeColor = typeof rect.stroke === 'string' ? rect.stroke : '#007AFF';

  ctx.save();
  ctx.strokeStyle = strokeColor;
  ctx.lineCap = 'butt';
  if (rect.strokeDashArray && rect.strokeDashArray.length > 0) {
    ctx.setLineDash(rect.strokeDashArray);
  }

  if (b.top > 0) {
    ctx.lineWidth = b.top;
    ctx.beginPath();
    ctx.moveTo(x, y + b.top / 2);
    ctx.lineTo(x + w, y + b.top / 2);
    ctx.stroke();
  }
  if (b.right > 0) {
    ctx.lineWidth = b.right;
    ctx.beginPath();
    ctx.moveTo(x + w - b.right / 2, y);
    ctx.lineTo(x + w - b.right / 2, y + h);
    ctx.stroke();
  }
  if (b.bottom > 0) {
    ctx.lineWidth = b.bottom;
    ctx.beginPath();
    ctx.moveTo(x, y + h - b.bottom / 2);
    ctx.lineTo(x + w, y + h - b.bottom / 2);
    ctx.stroke();
  }
  if (b.left > 0) {
    ctx.lineWidth = b.left;
    ctx.beginPath();
    ctx.moveTo(x + b.left / 2, y);
    ctx.lineTo(x + b.left / 2, y + h);
    ctx.stroke();
  }
  ctx.restore();
}

const EFFECT_CACHE_PROPS = [
  'cornerRadii',
  'independentCorners',
  'independentBorders',
  'borderSides',
  'insetShadowEnabled',
  'insetShadowX',
  'insetShadowY',
  'insetShadowBlur',
  'insetShadowColor',
  'insetShadowOpacity',
  'bevelEnabled',
  'bevelSize',
  'bevelAngle',
  'bevelStrength',
  'bevelHighlightColor',
  'bevelShadowColor',
  'layerBlur',
];

let blurScratchCanvas: HTMLCanvasElement | null = null;
let blurTempCanvas: HTMLCanvasElement | null = null;
let layerBlurSrcCanvas: HTMLCanvasElement | null = null;
let layerBlurDstCanvas: HTMLCanvasElement | null = null;
let activeCanvasClipDepth = 0;

function ensureScratchPair(
  w: number,
  h: number,
  which: 'backdrop' | 'layer'
): {
  src: HTMLCanvasElement;
  srcCtx: CanvasRenderingContext2D;
  dst: HTMLCanvasElement;
  dstCtx: CanvasRenderingContext2D;
} | null {
  if (typeof document === 'undefined') return null;
  let src = which === 'backdrop' ? blurScratchCanvas : layerBlurSrcCanvas;
  let dst = which === 'backdrop' ? blurTempCanvas : layerBlurDstCanvas;
  if (!src) {
    src = document.createElement('canvas');
    if (which === 'backdrop') blurScratchCanvas = src;
    else layerBlurSrcCanvas = src;
  }
  if (!dst) {
    dst = document.createElement('canvas');
    if (which === 'backdrop') blurTempCanvas = dst;
    else layerBlurDstCanvas = dst;
  }
  const cw = Math.max(1, Math.min(2048, Math.ceil(w)));
  const ch = Math.max(1, Math.min(2048, Math.ceil(h)));
  if (src.width !== cw || src.height !== ch) {
    src.width = cw;
    src.height = ch;
  }
  if (dst.width !== cw || dst.height !== ch) {
    dst.width = cw;
    dst.height = ch;
  }
  const srcCtx = src.getContext('2d');
  const dstCtx = dst.getContext('2d');
  if (!srcCtx || !dstCtx) return null;
  return { src, srcCtx, dst, dstCtx };
}

function getScratchCanvases(w: number, h: number) {
  return ensureScratchPair(w, h, 'backdrop');
}

function getObjectRadiiForBox(
  obj: StudioFabricObject,
  w: number,
  h: number
): [number, number, number, number] {
  if (obj.independentCorners && obj.cornerRadii) {
    return [
      Math.min(Math.max(0, obj.cornerRadii.tl || 0), w / 2, h / 2),
      Math.min(Math.max(0, obj.cornerRadii.tr || 0), w / 2, h / 2),
      Math.min(Math.max(0, obj.cornerRadii.br || 0), w / 2, h / 2),
      Math.min(Math.max(0, obj.cornerRadii.bl || 0), w / 2, h / 2),
    ];
  }
  const r = Math.min(Math.max(0, obj.rx || obj.ry || 0), w / 2, h / 2);
  return [r, r, r, r];
}

function traceObjectBackdropClipPath(
  ctx: CanvasRenderingContext2D,
  obj: StudioFabricObject
): void {
  const sx = Math.abs(obj.scaleX || 1) || 1;
  const sy = Math.abs(obj.scaleY || 1) || 1;
  if (obj.type === 'circle') {
    const r = (obj as unknown as Circle).radius || 50;
    ctx.beginPath();
    ctx.arc(0, 0, r, 0, Math.PI * 2);
    ctx.closePath();
    return;
  }
  if (obj.type === 'triangle') {
    const w = (obj.width || 100) / 2;
    const h = (obj.height || 100) / 2;
    ctx.beginPath();
    ctx.moveTo(-w, h);
    ctx.lineTo(0, -h);
    ctx.lineTo(w, h);
    ctx.closePath();
    return;
  }
  if (obj.type === 'polygon') {
    const poly = obj as unknown as Polygon;
    const pts = poly.points || [];
    const po = poly.pathOffset || { x: 0, y: 0 };
    if (pts.length >= 3) {
      ctx.beginPath();
      pts.forEach((pt, idx) => {
        const px = pt.x - po.x;
        const py = pt.y - po.y;
        if (idx === 0) ctx.moveTo(px, py);
        else ctx.lineTo(px, py);
      });
      ctx.closePath();
      return;
    }
  }
  // Default (Rect, Image, Group, Text): visual rounded-rect path
  const visW = (obj.width || 100) * sx;
  const visH = (obj.height || 100) * sy;
  const radii = getObjectRadiiForBox(obj, visW, visH);
  ctx.scale(1 / sx, 1 / sy);
  traceRoundedRectPath(ctx, visW, visH, radii);
}

/**
 * Renders genuine frosted-glass backdrop blur by sampling underlying canvas pixels,
 * applying hardware-accelerated Canvas2D Gaussian blur with edge padding, and
 * compositing the blurred backdrop back through the object's exact clip silhouette.
 */
function renderRealBackdropBlur(
  ctx: CanvasRenderingContext2D,
  obj: StudioFabricObject,
  blurAmount: number
): void {
  if (activeCanvasClipDepth > 0) return;
  const mainCanvas = ctx.canvas;
  if (!mainCanvas || mainCanvas.width === 0 || mainCanvas.height === 0) return;
  const fabricCanvas = obj.canvas as { lowerCanvasEl?: HTMLCanvasElement } | undefined;
  if (fabricCanvas?.lowerCanvasEl && mainCanvas !== fabricCanvas.lowerCanvasEl) return;
  // Children inside a regular Group are blurred at the parent Group level before clipping
  if (obj.group && obj.group.type === 'group') return;

  const t = ctx.getTransform();
  const objMatrix = obj.calcOwnMatrix();
  const halfW = (obj.width || 0) / 2;
  const halfH = (obj.height || 0) / 2;
  const corners = [
    { x: -halfW, y: -halfH },
    { x: halfW, y: -halfH },
    { x: halfW, y: halfH },
    { x: -halfW, y: halfH },
  ];

  // Map object local corners to device-pixel coordinates on mainCanvas
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const c of corners) {
    const sx = objMatrix[0] * c.x + objMatrix[2] * c.y + objMatrix[4];
    const sy = objMatrix[1] * c.x + objMatrix[3] * c.y + objMatrix[5];
    const px = t.a * sx + t.c * sy + t.e;
    const py = t.b * sx + t.d * sy + t.f;
    minX = Math.min(minX, px);
    minY = Math.min(minY, py);
    maxX = Math.max(maxX, px);
    maxY = Math.max(maxY, py);
  }

  const dprScale = Math.max(0.5, Math.hypot(t.a, t.b));
  const scaledBlur = Math.max(1, Math.min(60, blurAmount * dprScale * 0.75));
  const pad = Math.ceil(scaledBlur * 2.2);

  const sx0 = Math.max(0, Math.floor(minX) - pad);
  const sy0 = Math.max(0, Math.floor(minY) - pad);
  const sx1 = Math.min(mainCanvas.width, Math.ceil(maxX) + pad);
  const sy1 = Math.min(mainCanvas.height, Math.ceil(maxY) + pad);
  const sw = sx1 - sx0;
  const sh = sy1 - sy0;
  if (sw <= 2 || sh <= 2) return;

  const scratch = getScratchCanvases(sw, sh);
  if (!scratch) return;

  scratch.srcCtx.clearRect(0, 0, sw, sh);
  scratch.srcCtx.drawImage(mainCanvas, sx0, sy0, sw, sh, 0, 0, sw, sh);

  scratch.dstCtx.save();
  scratch.dstCtx.clearRect(0, 0, sw, sh);
  scratch.dstCtx.filter = `blur(${scaledBlur.toFixed(1)}px) saturate(165%) brightness(1.06)`;
  scratch.dstCtx.drawImage(scratch.src, 0, 0);
  scratch.dstCtx.restore();

  ctx.save();
  obj.transform(ctx);
  traceObjectBackdropClipPath(ctx, obj);
  ctx.clip();

  // Draw blurred device-pixel patch back in identity canvas space
  ctx.setTransform(1, 0, 0, 1, 0, 0);
  ctx.drawImage(scratch.dst, sx0, sy0);

  // Subtle Apple vibrancy specular sheen inside clipped glass surface
  ctx.setTransform(t);
  obj.transform(ctx);
  traceObjectBackdropClipPath(ctx, obj);
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.32)';
  ctx.lineWidth = 1.25;
  ctx.stroke();
  ctx.restore();
}

/**
 * Renders genuine Gaussian Layer Blur via an isolated offscreen canvas pair so
 * `ctx.filter` is never mutated on the primary Fabric canvas (preventing Skia
 * backing-store resets when combined with Backdrop Glass Blur).
 */
function renderWithOffscreenLayerBlur(
  ctx: CanvasRenderingContext2D,
  obj: StudioFabricObject,
  blurAmount: number,
  drawFn: (targetCtx: CanvasRenderingContext2D) => void
): void {
  const mainCanvas = ctx.canvas;
  if (!mainCanvas || mainCanvas.width === 0 || mainCanvas.height === 0) {
    drawFn(ctx);
    return;
  }

  const t = ctx.getTransform();
  const objMatrix = obj.calcOwnMatrix();
  const halfW = (obj.width || 0) / 2;
  const halfH = (obj.height || 0) / 2;
  const corners = [
    { x: -halfW, y: -halfH },
    { x: halfW, y: -halfH },
    { x: halfW, y: halfH },
    { x: -halfW, y: halfH },
  ];

  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const c of corners) {
    const sx = objMatrix[0] * c.x + objMatrix[2] * c.y + objMatrix[4];
    const sy = objMatrix[1] * c.x + objMatrix[3] * c.y + objMatrix[5];
    const px = t.a * sx + t.c * sy + t.e;
    const py = t.b * sx + t.d * sy + t.f;
    minX = Math.min(minX, px);
    minY = Math.min(minY, py);
    maxX = Math.max(maxX, px);
    maxY = Math.max(maxY, py);
  }

  const dprScale = Math.max(0.5, Math.hypot(t.a, t.b));
  const scaledBlur = Math.max(0.8, Math.min(48, blurAmount * dprScale * 0.72));
  const pad = Math.ceil(scaledBlur * 3.2) + 12;

  const ox = Math.floor(minX) - pad;
  const oy = Math.floor(minY) - pad;
  const ow = Math.ceil(maxX - minX) + pad * 2;
  const oh = Math.ceil(maxY - minY) + pad * 2;
  if (ow <= 2 || oh <= 2 || ow > 2048 || oh > 2048) {
    drawFn(ctx);
    return;
  }

  const pair = ensureScratchPair(ow, oh, 'layer');
  if (!pair) {
    drawFn(ctx);
    return;
  }

  // Render object cleanly onto isolated offscreen source canvas
  pair.srcCtx.save();
  pair.srcCtx.setTransform(1, 0, 0, 1, 0, 0);
  pair.srcCtx.clearRect(0, 0, ow, oh);
  pair.srcCtx.setTransform(t.a, t.b, t.c, t.d, t.e - ox, t.f - oy);
  drawFn(pair.srcCtx);
  pair.srcCtx.restore();

  // Apply hardware-accelerated Gaussian blur into offscreen destination canvas
  pair.dstCtx.save();
  pair.dstCtx.setTransform(1, 0, 0, 1, 0, 0);
  pair.dstCtx.clearRect(0, 0, ow, oh);
  pair.dstCtx.filter = `blur(${scaledBlur.toFixed(1)}px)`;
  pair.dstCtx.drawImage(pair.src, 0, 0);
  pair.dstCtx.restore();

  // Composite blurred layer onto main canvas without ever touching main ctx.filter
  ctx.save();
  ctx.setTransform(1, 0, 0, 1, 0, 0);
  ctx.drawImage(pair.dst, ox, oy);
  ctx.restore();
}

function appendCacheProps(cacheProps: string[] | undefined): void {
  if (!Array.isArray(cacheProps)) return;
  for (const key of EFFECT_CACHE_PROPS) {
    if (!cacheProps.includes(key)) cacheProps.push(key);
  }
}

export function applyFabricStudioExtensions(): void {
  if (extensionsApplied) return;
  extensionsApplied = true;

  // Enforce Figma/HIG top-left origin coordinates across all Fabric v7 objects
  FabricObject.ownDefaults.originX = 'left';
  FabricObject.ownDefaults.originY = 'top';
  FabricObject.ownDefaults.strokeUniform = true;
  FabricObject.ownDefaults.transparentCorners = false;
  FabricObject.ownDefaults.cornerColor = '#FFFFFF';
  FabricObject.ownDefaults.cornerStrokeColor = '#007AFF';
  FabricObject.ownDefaults.borderColor = '#007AFF';
  FabricObject.ownDefaults.cornerSize = 8;
  FabricObject.ownDefaults.cornerStyle = 'circle';
  FabricObject.ownDefaults.borderScaleFactor = 1.5;

  const existing = new Set(FabricObject.customProperties || []);
  for (const prop of STUDIO_SERIALIZE_PROPS) {
    existing.add(prop);
  }
  FabricObject.customProperties = Array.from(existing);

  // 1. Rect: independent corners + inset shadow + bevel edge + per-side borders
  const origRectRender = Rect.prototype._render;
  Rect.prototype._render = function (this: Rect & StudioCustomProps, ctx: CanvasRenderingContext2D) {
    const radii = getRectRadii(this);
    const useCustomPath =
      Boolean(this.independentCorners && this.cornerRadii) ||
      Boolean(this.independentBorders) ||
      Boolean(this.insetShadowEnabled) ||
      Boolean(this.bevelEnabled);

    if (useCustomPath) {
      traceRoundedRectPath(ctx, this.width, this.height, radii);
      this._renderFill(ctx);

      renderInsetAndBevelEffects(
        ctx,
        this,
        () => traceRoundedRectPath(ctx, this.width, this.height, radii, false),
        this.width,
        this.height
      );

      if (this.independentBorders && this.borderSides) {
        renderPerSideBorders(ctx, this);
      } else {
        traceRoundedRectPath(ctx, this.width, this.height, radii);
        this._renderStroke(ctx);
      }
    } else {
      origRectRender.call(this, ctx);
    }
  };
  appendCacheProps(Rect.cacheProperties);

  // 2. Circle: inset shadow + bevel edge
  const origCircleRender = Circle.prototype._render;
  Circle.prototype._render = function (this: Circle & StudioCustomProps, ctx: CanvasRenderingContext2D) {
    origCircleRender.call(this, ctx);
    if (this.insetShadowEnabled || this.bevelEnabled) {
      const r = this.radius || 0;
      renderInsetAndBevelEffects(
        ctx,
        this,
        () => {
          ctx.moveTo(r, 0);
          ctx.arc(0, 0, r, 0, Math.PI * 2, false);
          ctx.closePath();
        },
        r * 2,
        r * 2
      );
    }
  };
  appendCacheProps(Circle.cacheProperties);

  // 3. Triangle: inset shadow + bevel edge
  const origTriRender = Triangle.prototype._render;
  Triangle.prototype._render = function (this: Triangle & StudioCustomProps, ctx: CanvasRenderingContext2D) {
    origTriRender.call(this, ctx);
    if (this.insetShadowEnabled || this.bevelEnabled) {
      const w = this.width / 2;
      const h = this.height / 2;
      renderInsetAndBevelEffects(
        ctx,
        this,
        () => {
          ctx.moveTo(-w, h);
          ctx.lineTo(0, -h);
          ctx.lineTo(w, h);
          ctx.closePath();
        },
        this.width,
        this.height
      );
    }
  };
  appendCacheProps(Triangle.cacheProperties);

  // 4. Polygon: inset shadow + bevel edge
  const origPolyRender = Polygon.prototype._render;
  Polygon.prototype._render = function (this: Polygon & StudioCustomProps, ctx: CanvasRenderingContext2D) {
    origPolyRender.call(this, ctx);
    if ((this.insetShadowEnabled || this.bevelEnabled) && this.points && this.points.length >= 3) {
      const pts = this.points;
      const po = this.pathOffset || { x: 0, y: 0 };
      renderInsetAndBevelEffects(
        ctx,
        this,
        () => {
          pts.forEach((pt, idx) => {
            const px = pt.x - po.x;
            const py = pt.y - po.y;
            if (idx === 0) ctx.moveTo(px, py);
            else ctx.lineTo(px, py);
          });
          ctx.closePath();
        },
        this.width || 100,
        this.height || 100
      );
    }
  };
  appendCacheProps(Polygon.cacheProperties);

  // 5. FabricImage: uniform & independent corner radii clipping + inset/bevel
  const origImageRender = FabricImage.prototype._render;
  FabricImage.prototype._render = function (
    this: FabricImage & StudioCustomProps,
    ctx: CanvasRenderingContext2D
  ) {
    const hasCustom = Boolean(this.independentCorners && this.cornerRadii);
    const hasUniform = Boolean((this.rx || 0) > 0 || (this.ry || 0) > 0);
    if (hasCustom || hasUniform) {
      ctx.save();
      const sx = this.scaleX || 1;
      const sy = this.scaleY || 1;
      ctx.scale(1 / sx, 1 / sy);
      const w = this.width * sx;
      const h = this.height * sy;
      let radii: [number, number, number, number];
      if (hasCustom && this.cornerRadii) {
        radii = [
          Math.min(this.cornerRadii.tl || 0, w / 2, h / 2),
          Math.min(this.cornerRadii.tr || 0, w / 2, h / 2),
          Math.min(this.cornerRadii.br || 0, w / 2, h / 2),
          Math.min(this.cornerRadii.bl || 0, w / 2, h / 2),
        ];
      } else {
        const r = Math.min(this.rx || this.ry || 0, w / 2, h / 2);
        radii = [r, r, r, r];
      }
      traceRoundedRectPath(ctx, w, h, radii);
      ctx.clip();
      ctx.scale(sx, sy);
      origImageRender.call(this, ctx);
      ctx.restore();
    } else {
      origImageRender.call(this, ctx);
    }
  };
  appendCacheProps(FabricImage.cacheProperties);

  // 6. Unified Real Canvas2D Backdrop Glass Blur + Gaussian Layer Blur + Group 4-Corner Clipping
  appendCacheProps(Group.cacheProperties);
  const origObjectRender = FabricObject.prototype.render;
  FabricObject.prototype.render = function (
    this: StudioFabricObject,
    ctx: CanvasRenderingContext2D
  ) {
    let bdBlur = Math.max(0, this.backdropBlur || 0);
    const lBlur = Math.max(0, this.layerBlur || 0);

    // Check if this is a Group with custom uniform/4-corner radii or a glass child background
    let groupClipRadii: [number, number, number, number] | null = null;
    let groupVisW = 0;
    let groupVisH = 0;
    let groupSx = 1;
    let groupSy = 1;
    if (this.type === 'group') {
      if (bdBlur === 0 && typeof (this as unknown as Group).getObjects === 'function') {
        const children = (this as unknown as Group).getObjects() as StudioFabricObject[];
        const glassChild = children.find((c) => (c.backdropBlur || 0) > 0);
        if (glassChild && glassChild.backdropBlur) {
          bdBlur = Math.max(0, glassChild.backdropBlur);
        }
      }
      const hasCustom = Boolean(this.independentCorners && this.cornerRadii);
      const hasUniform = Boolean((this.rx || 0) > 0 || (this.ry || 0) > 0);
      if (hasCustom || hasUniform) {
        groupSx = Math.abs(this.scaleX || 1) || 1;
        groupSy = Math.abs(this.scaleY || 1) || 1;
        groupVisW = (this.width || 0) * groupSx;
        groupVisH = (this.height || 0) * groupSy;
        if (groupVisW > 0 && groupVisH > 0) {
          const r = getObjectRadiiForBox(this, groupVisW, groupVisH);
          if (r[0] > 0 || r[1] > 0 || r[2] > 0 || r[3] > 0) {
            groupClipRadii = r;
          }
        }
      }
    }

    if (bdBlur > 0 && this.visible !== false && activeCanvasClipDepth === 0) {
      renderRealBackdropBlur(ctx, this, bdBlur);
    }

    const ownBdBlur = Math.max(0, this.backdropBlur || 0);
    const needsWrapper = Boolean(lBlur > 0 || ownBdBlur > 0 || groupClipRadii);
    if (!needsWrapper) {
      origObjectRender.call(this, ctx);
      return;
    }

    const renderContent = (targetCtx: CanvasRenderingContext2D) => {
      targetCtx.save();
      let clipped = false;
      try {
        if (groupClipRadii) {
          targetCtx.save();
          this.transform(targetCtx);
          targetCtx.scale(1 / groupSx, 1 / groupSy);
          traceRoundedRectPath(targetCtx, groupVisW, groupVisH, groupClipRadii);
          targetCtx.restore();
          targetCtx.clip();
          activeCanvasClipDepth += 1;
          clipped = true;
        }
        if (ownBdBlur > 0) {
          const origOpacity = this.opacity ?? 1;
          // Authentic Apple Liquid Glass translucency so real blurred backdrop shines through
          const glassCap = Math.max(0.32, 0.62 - Math.min(0.28, ownBdBlur * 0.008));
          this.opacity = Math.max(0.14, Math.min(origOpacity, glassCap));
          origObjectRender.call(this, targetCtx);
          this.opacity = origOpacity;
        } else {
          origObjectRender.call(this, targetCtx);
        }
      } finally {
        if (clipped) activeCanvasClipDepth = Math.max(0, activeCanvasClipDepth - 1);
        targetCtx.restore();
      }
    };

    if (lBlur > 0 && this.visible !== false) {
      renderWithOffscreenLayerBlur(ctx, this, lBlur, renderContent);
    } else {
      renderContent(ctx);
    }
  };
}

export function isArtboardObject(obj: FabricObject | null | undefined): boolean {
  if (!obj) return false;
  const s = obj as StudioFabricObject;
  return Boolean(s.isArtboard || (typeof s.id === 'string' && s.id.startsWith('artboard')));
}

export function supportsCornerRadiusObject(obj: FabricObject | null | undefined): boolean {
  if (!obj || isArtboardObject(obj)) return false;
  const t = obj.type;
  return (
    t === 'rect' ||
    t === 'image' ||
    t === 'group' ||
    t === 'activeselection' ||
    t === 'activeSelection'
  );
}

export function createLinearGradientFill(
  startColor: string,
  endColor: string,
  angleDeg: number
): Gradient<'linear'> {
  const rad = ((angleDeg - 90) * Math.PI) / 180;
  const x1 = 0.5 - Math.cos(rad) * 0.5;
  const y1 = 0.5 - Math.sin(rad) * 0.5;
  const x2 = 0.5 + Math.cos(rad) * 0.5;
  const y2 = 0.5 + Math.sin(rad) * 0.5;

  return new Gradient({
    type: 'linear',
    gradientUnits: 'percentage',
    coords: { x1, y1, x2, y2 },
    colorStops: [
      { offset: 0, color: startColor },
      { offset: 1, color: endColor },
    ],
  });
}

export function dashArrayForStyle(style: StrokeDashStyle, strokeWidth: number): number[] | null {
  const sw = Math.max(1, strokeWidth);
  if (style === 'dashed') return [sw * 4, sw * 3];
  if (style === 'dotted') return [sw, sw * 2.5];
  return null;
}
