import type {
  BorderSides,
  CornerRadii,
  SelectedObjectState,
  StrokeDashStyle,
} from './types';
import { normalizeHex } from './math';

export interface CopiedLayerStyle {
  sourceName: string;
  fill: string;
  gradientEnabled: boolean;
  gradientStart: string;
  gradientEnd: string;
  gradientAngle: number;
  stroke: string;
  strokeWidth: number;
  strokeDashStyle: StrokeDashStyle;
  independentBorders: boolean;
  borderSides: BorderSides;
  opacity: number;
  blendMode: string;
  rx: number;
  independentCorners: boolean;
  cornerRadii: CornerRadii;
  backdropBlur: number;
  layerBlur: number;
  shadowEnabled: boolean;
  shadowX: number;
  shadowY: number;
  shadowBlur: number;
  shadowColor: string;
  shadowOpacity: number;
  insetShadowEnabled: boolean;
  insetShadowX: number;
  insetShadowY: number;
  insetShadowBlur: number;
  insetShadowColor: string;
  insetShadowOpacity: number;
  bevelEnabled: boolean;
  bevelSize: number;
  bevelAngle: number;
  bevelStrength: number;
  bevelHighlightColor: string;
  bevelShadowColor: string;
  // Typography fields (applied only when pasting onto text layers)
  hasTypography: boolean;
  fontFamily: string;
  fontSize: number;
  fontWeight: string;
  textAlign: string;
  charSpacing: number;
  lineHeight: number;
  underline: boolean;
  linethrough: boolean;
}

/**
 * Extracts a clean, immutable style snapshot from the current SelectedObjectState.
 */
export function extractLayerStyleSnapshot(selected: SelectedObjectState): CopiedLayerStyle {
  return {
    sourceName: selected.name || 'Layer',
    fill: selected.fill,
    gradientEnabled: selected.gradientEnabled,
    gradientStart: selected.gradientStart,
    gradientEnd: selected.gradientEnd,
    gradientAngle: selected.gradientAngle,
    stroke: selected.stroke,
    strokeWidth: selected.strokeWidth,
    strokeDashStyle: selected.strokeDashStyle,
    independentBorders: selected.independentBorders,
    borderSides: { ...selected.borderSides },
    opacity: selected.opacity,
    blendMode: selected.blendMode,
    rx: selected.rx,
    independentCorners: selected.independentCorners,
    cornerRadii: { ...selected.cornerRadii },
    backdropBlur: selected.backdropBlur,
    layerBlur: selected.layerBlur,
    shadowEnabled: selected.shadowEnabled,
    shadowX: selected.shadowX,
    shadowY: selected.shadowY,
    shadowBlur: selected.shadowBlur,
    shadowColor: selected.shadowColor,
    shadowOpacity: selected.shadowOpacity,
    insetShadowEnabled: selected.insetShadowEnabled,
    insetShadowX: selected.insetShadowX,
    insetShadowY: selected.insetShadowY,
    insetShadowBlur: selected.insetShadowBlur,
    insetShadowColor: selected.insetShadowColor,
    insetShadowOpacity: selected.insetShadowOpacity,
    bevelEnabled: selected.bevelEnabled,
    bevelSize: selected.bevelSize,
    bevelAngle: selected.bevelAngle,
    bevelStrength: selected.bevelStrength,
    bevelHighlightColor: selected.bevelHighlightColor,
    bevelShadowColor: selected.bevelShadowColor,
    hasTypography: selected.isText,
    fontFamily: selected.fontFamily,
    fontSize: selected.fontSize,
    fontWeight: selected.fontWeight,
    textAlign: selected.textAlign,
    charSpacing: selected.charSpacing,
    lineHeight: selected.lineHeight,
    underline: selected.underline,
    linethrough: selected.linethrough,
  };
}

/**
 * Builds a clean summary of which visual attributes will be transferred onto a target layer.
 */
export function summarizeCopiedStyle(style: CopiedLayerStyle): string[] {
  const parts: string[] = [];
  parts.push(style.gradientEnabled ? 'Gradient Fill' : `Fill ${style.fill.toUpperCase()}`);
  if (style.strokeWidth > 0) parts.push(`Stroke ${style.strokeWidth}px`);
  if (style.rx > 0 || style.independentCorners) parts.push(`Radius ${style.rx}px`);
  if (style.opacity < 100) parts.push(`${style.opacity}% Opacity`);
  if (style.shadowEnabled) parts.push('Shadow');
  if (style.backdropBlur > 0) parts.push(`Glass ${style.backdropBlur}px`);
  if (style.hasTypography) parts.push(`${style.fontSize}pt Type`);
  return parts;
}

/**
 * Normalizes two solid color strings so "Select Same Fill" accurately matches
 * layers regardless of casing or whitespace.
 */
export function matchesSameFill(
  candidateFill: string | unknown,
  referenceFill: string | unknown
): boolean {
  if (typeof candidateFill !== 'string' || typeof referenceFill !== 'string') {
    return false;
  }
  const a = candidateFill.trim().toLowerCase();
  const b = referenceFill.trim().toLowerCase();
  if (!a || !b || a === 'transparent' || b === 'transparent') return false;
  if (a === b) return true;
  return normalizeHex(a).toLowerCase() === normalizeHex(b).toLowerCase();
}
