import type { TemplateId } from './types';

export type NewProjectCategory = 'Social' | 'Print' | 'Photo' | 'Screen' | 'Mobile' | 'Ads' | '2N';
export type NewProjectUnit = 'px' | 'percent' | 'in' | 'cm' | 'mm';
export type NewProjectDpiUnit = 'ppi' | 'ppcm';
export type NewProjectBackgroundMode = 'white' | 'dark' | 'transparent' | 'custom';
export type NewProjectColorMode = 'RGB' | 'CMYK' | 'Grayscale';
export type NewProjectBitDepth = '8 bit' | '16 bit' | '32 bit';
export type NewProjectColorProfile = 'sRGB' | 'Display P3' | 'Adobe RGB' | 'Linear sRGB';

export interface NewProjectPreset {
  id: string;
  name: string;
  category: NewProjectCategory;
  width: number;
  height: number;
  dpi: number;
  unit?: NewProjectUnit;
}

export interface NewProjectTemplateCard {
  id: string;
  title: string;
  subtitle: string;
  category: NewProjectCategory;
  width: number;
  height: number;
  dpi: number;
  hasSymbols: boolean;
  hasPhoto: boolean;
  keywords: string[];
  backgroundMode: NewProjectBackgroundMode;
  customBgHex?: string;
  artboards: boolean;
  accentFrom: string;
  accentTo: string;
  /** Optional built-in starter template ID to load full multi-screen flow */
  starterTemplateId?: TemplateId;
  /** Optional quick starter scaffold style when creating a custom sized document */
  scaffoldKind?: 'social-hero' | 'youtube-thumb' | 'insta-story' | 'print-poster' | 'web-hero' | 'ad-banner';
}

export interface NewProjectSpec {
  name: string;
  widthPx: number;
  heightPx: number;
  dpi: number;
  dpiUnit: NewProjectDpiUnit;
  unit: NewProjectUnit;
  backgroundMode: NewProjectBackgroundMode;
  customBgHex: string;
  artboards: boolean;
  colorMode: NewProjectColorMode;
  bitDepth: NewProjectBitDepth;
  colorProfile: NewProjectColorProfile;
  selectedTemplateId?: string;
  starterTemplateId?: TemplateId;
  scaffoldKind?: NewProjectTemplateCard['scaffoldKind'];
}

export const NEW_PROJECT_CATEGORIES: Array<{ id: NewProjectCategory; label: string }> = [
  { id: 'Social', label: 'Social' },
  { id: 'Print', label: 'Print' },
  { id: 'Photo', label: 'Photo' },
  { id: 'Screen', label: 'Screen' },
  { id: 'Mobile', label: 'Mobile' },
  { id: 'Ads', label: 'Ads' },
  { id: '2N', label: '2ⁿ' },
];

export const NEW_PROJECT_PRESETS: NewProjectPreset[] = [
  // Social (exact Photopea preset set from reference screenshot)
  { id: 'fb-page-cover', name: 'FB Page Cover', category: 'Social', width: 1640, height: 664, dpi: 72 },
  { id: 'fb-event-image', name: 'FB Event Image', category: 'Social', width: 1920, height: 1080, dpi: 72 },
  { id: 'fb-group-header', name: 'FB Group Header', category: 'Social', width: 1640, height: 856, dpi: 72 },
  { id: 'instagram-square', name: 'Instagram', category: 'Social', width: 1080, height: 1080, dpi: 72 },
  { id: 'insta-story', name: 'Insta Story', category: 'Social', width: 1080, height: 1920, dpi: 72 },
  { id: 'insta-portrait', name: 'Insta Portrait', category: 'Social', width: 1080, height: 1350, dpi: 72 },
  { id: 'youtube-thumbnail', name: 'YouTube Thumbnail', category: 'Social', width: 1280, height: 720, dpi: 72 },
  { id: 'youtube-profile', name: 'YouTube Profile', category: 'Social', width: 800, height: 800, dpi: 72 },
  { id: 'youtube-cover', name: 'YouTube Cover', category: 'Social', width: 2560, height: 1440, dpi: 72 },
  { id: 'twitter-profile', name: 'Twitter Profile', category: 'Social', width: 400, height: 400, dpi: 72 },
  { id: 'twitter-header', name: 'Twitter Header', category: 'Social', width: 1500, height: 500, dpi: 72 },

  // Print (300 DPI standard print sizes)
  { id: 'print-a4', name: 'A4 Document', category: 'Print', width: 2480, height: 3508, dpi: 300 },
  { id: 'print-a5', name: 'A5 Flyer', category: 'Print', width: 1748, height: 2480, dpi: 300 },
  { id: 'print-letter', name: 'US Letter', category: 'Print', width: 2550, height: 3300, dpi: 300 },
  { id: 'print-card', name: 'Business Card', category: 'Print', width: 1050, height: 600, dpi: 300 },
  { id: 'print-postcard', name: 'Postcard 6×4', category: 'Print', width: 1800, height: 1200, dpi: 300 },
  { id: 'print-poster', name: 'Poster A3', category: 'Print', width: 3508, height: 4961, dpi: 300 },

  // Photo (300 DPI photographic aspect ratios)
  { id: 'photo-4x6', name: 'Photo 4×6', category: 'Photo', width: 1800, height: 1200, dpi: 300 },
  { id: 'photo-5x7', name: 'Photo 5×7', category: 'Photo', width: 2100, height: 1500, dpi: 300 },
  { id: 'photo-8x10', name: 'Photo 8×10', category: 'Photo', width: 3000, height: 2400, dpi: 300 },
  { id: 'photo-square', name: 'Square 6×6', category: 'Photo', width: 1800, height: 1800, dpi: 300 },
  { id: 'photo-panoramic', name: 'Panoramic 3:1', category: 'Photo', width: 3600, height: 1200, dpi: 300 },
  { id: 'photo-cinema', name: 'Cinema 21:9', category: 'Photo', width: 2560, height: 1080, dpi: 300 },

  // Screen (Web, Desktop & Presentation)
  { id: 'screen-hd', name: 'HD 720p', category: 'Screen', width: 1280, height: 720, dpi: 72 },
  { id: 'screen-fhd', name: 'Full HD 1080p', category: 'Screen', width: 1920, height: 1080, dpi: 72 },
  { id: 'screen-macbook', name: 'MacBook Pro 14"', category: 'Screen', width: 1512, height: 982, dpi: 144 },
  { id: 'screen-desktop', name: 'Desktop 1440', category: 'Screen', width: 1440, height: 900, dpi: 72 },
  { id: 'screen-4k', name: '4K UHD', category: 'Screen', width: 3840, height: 2160, dpi: 72 },
  { id: 'screen-slide', name: 'Keynote Slide', category: 'Screen', width: 1920, height: 1080, dpi: 72 },

  // Mobile (iOS, Android, Tablet, Watch)
  { id: 'mobile-iphone-16', name: 'iPhone 16 Pro', category: 'Mobile', width: 393, height: 852, dpi: 144 },
  { id: 'mobile-iphone-max', name: 'iPhone 16 Max', category: 'Mobile', width: 440, height: 956, dpi: 144 },
  { id: 'mobile-iphone-se', name: 'iPhone SE', category: 'Mobile', width: 375, height: 667, dpi: 144 },
  { id: 'mobile-pixel-9', name: 'Pixel 9 Pro', category: 'Mobile', width: 412, height: 915, dpi: 144 },
  { id: 'mobile-ipad-pro', name: 'iPad Pro 11"', category: 'Mobile', width: 834, height: 1194, dpi: 144 },
  { id: 'mobile-watch', name: 'Watch Ultra', category: 'Mobile', width: 205, height: 251, dpi: 144 },

  // Ads (IAB Standard Display & Social Ads)
  { id: 'ad-leaderboard', name: 'Leaderboard', category: 'Ads', width: 728, height: 90, dpi: 72 },
  { id: 'ad-medium-rect', name: 'Medium Rect', category: 'Ads', width: 300, height: 250, dpi: 72 },
  { id: 'ad-skyscraper', name: 'Wide Skyscraper', category: 'Ads', width: 160, height: 600, dpi: 72 },
  { id: 'ad-mobile-banner', name: 'Mobile Banner', category: 'Ads', width: 320, height: 50, dpi: 72 },
  { id: 'ad-large-rect', name: 'Large Rect', category: 'Ads', width: 336, height: 280, dpi: 72 },
  { id: 'ad-social-card', name: 'Social Feed Ad', category: 'Ads', width: 1200, height: 628, dpi: 72 },

  // 2N (Power-of-Two Game Textures, App Icons & Shaders)
  { id: 'pow2-256', name: '256 × 256', category: '2N', width: 256, height: 256, dpi: 72 },
  { id: 'pow2-512', name: '512 × 512', category: '2N', width: 512, height: 512, dpi: 72 },
  { id: 'pow2-1024', name: '1024 × 1024', category: '2N', width: 1024, height: 1024, dpi: 72 },
  { id: 'pow2-2048', name: '2048 × 2048', category: '2N', width: 2048, height: 2048, dpi: 72 },
  { id: 'pow2-512x256', name: '512 × 256', category: '2N', width: 512, height: 256, dpi: 72 },
  { id: 'pow2-1024x512', name: '1024 × 512', category: '2N', width: 1024, height: 512, dpi: 72 },
];

export const NEW_PROJECT_TEMPLATES: NewProjectTemplateCard[] = [
  {
    id: 'tpl-yt-thumb-aurora',
    title: 'YouTube Creator Thumbnail',
    subtitle: '1280 × 720 · Bold headline + aurora badge',
    category: 'Social',
    width: 1280,
    height: 720,
    dpi: 72,
    hasSymbols: true,
    hasPhoto: true,
    keywords: ['youtube', 'thumbnail', 'social', 'video', 'creator', 'cover'],
    backgroundMode: 'dark',
    artboards: false,
    accentFrom: '#0A84FF',
    accentTo: '#5E5CE6',
    scaffoldKind: 'youtube-thumb',
  },
  {
    id: 'tpl-oscellion-studio',
    title: 'Oscellion Home Studio',
    subtitle: '393 × 852 · Dual iOS aurora & Chroma editor',
    category: 'Mobile',
    width: 393,
    height: 852,
    dpi: 144,
    hasSymbols: true,
    hasPhoto: true,
    keywords: ['oscellion', 'aurora', 'mobile', 'ios', 'app', 'gradient'],
    backgroundMode: 'dark',
    artboards: true,
    accentFrom: '#57C7FF',
    accentTo: '#7B2CBF',
    starterTemplateId: 'oscellion-home',
  },
  {
    id: 'tpl-insta-story-promo',
    title: 'Instagram Launch Story',
    subtitle: '1080 × 1920 · Vertical editorial story layout',
    category: 'Social',
    width: 1080,
    height: 1920,
    dpi: 72,
    hasSymbols: true,
    hasPhoto: true,
    keywords: ['instagram', 'story', 'social', 'launch', 'vertical', 'promo'],
    backgroundMode: 'dark',
    artboards: false,
    accentFrom: '#FF375F',
    accentTo: '#FF9F0A',
    scaffoldKind: 'insta-story',
  },
  {
    id: 'tpl-ios-focus-flow',
    title: 'iOS Focus & Health App',
    subtitle: '393 × 852 · Interactive 2-screen prototype',
    category: 'Mobile',
    width: 393,
    height: 852,
    dpi: 144,
    hasSymbols: true,
    hasPhoto: false,
    keywords: ['ios', 'mobile', 'health', 'focus', 'app', 'ui', 'symbols'],
    backgroundMode: 'dark',
    artboards: true,
    accentFrom: '#007AFF',
    accentTo: '#30D158',
    starterTemplateId: 'ios-app-flow',
  },
  {
    id: 'tpl-social-banner',
    title: 'Social Event Banner',
    subtitle: '1640 × 664 · Clean cover header with CTA',
    category: 'Social',
    width: 1640,
    height: 664,
    dpi: 72,
    hasSymbols: true,
    hasPhoto: false,
    keywords: ['facebook', 'twitter', 'header', 'banner', 'event', 'social'],
    backgroundMode: 'white',
    artboards: false,
    accentFrom: '#007AFF',
    accentTo: '#32ADE6',
    scaffoldKind: 'social-hero',
  },
  {
    id: 'tpl-web-saas-hero',
    title: 'SaaS Landing Hero 1440',
    subtitle: '1440 × 900 · Desktop web frame & navbar',
    category: 'Screen',
    width: 1440,
    height: 900,
    dpi: 72,
    hasSymbols: true,
    hasPhoto: true,
    keywords: ['web', 'desktop', 'saas', 'hero', 'screen', 'landing'],
    backgroundMode: 'dark',
    artboards: false,
    accentFrom: '#38BDF8',
    accentTo: '#818CF8',
    scaffoldKind: 'web-hero',
  },
  {
    id: 'tpl-print-poster',
    title: 'Exhibition Poster A4',
    subtitle: '2480 × 3508 · 300 DPI editorial print grid',
    category: 'Print',
    width: 2480,
    height: 3508,
    dpi: 300,
    hasSymbols: false,
    hasPhoto: true,
    keywords: ['print', 'a4', 'poster', 'flyer', 'editorial', 'typography'],
    backgroundMode: 'white',
    artboards: false,
    accentFrom: '#1D1D1F',
    accentTo: '#6366F1',
    scaffoldKind: 'print-poster',
  },
  {
    id: 'tpl-ipad-analytics',
    title: 'iPad Analytics Dashboard',
    subtitle: '834 × 1194 · KPI cards & segmented navigation',
    category: 'Mobile',
    width: 834,
    height: 1194,
    dpi: 144,
    hasSymbols: true,
    hasPhoto: false,
    keywords: ['ipad', 'tablet', 'analytics', 'dashboard', 'metrics', 'symbols'],
    backgroundMode: 'dark',
    artboards: false,
    accentFrom: '#0A84FF',
    accentTo: '#64D2FF',
    starterTemplateId: 'analytics-cards',
  },
  {
    id: 'tpl-display-ad',
    title: 'Social Feed Display Ad',
    subtitle: '1200 × 628 · High-contrast product card ad',
    category: 'Ads',
    width: 1200,
    height: 628,
    dpi: 72,
    hasSymbols: true,
    hasPhoto: true,
    keywords: ['ad', 'banner', 'marketing', 'campaign', 'social', 'product'],
    backgroundMode: 'dark',
    artboards: false,
    accentFrom: '#30D158',
    accentTo: '#0A84FF',
    scaffoldKind: 'ad-banner',
  },
];

/**
 * Converts DPI value into effective Pixels Per Inch regardless of ppi vs ppcm unit.
 */
export function getEffectivePpi(dpi: number, dpiUnit: NewProjectDpiUnit): number {
  const safeDpi = Math.max(1, Number.isFinite(dpi) ? dpi : 72);
  return dpiUnit === 'ppcm' ? safeDpi * 2.54 : safeDpi;
}

/**
 * Converts a numeric dimension from any document unit into integer pixels.
 */
export function convertDimensionToPixels(
  value: number,
  unit: NewProjectUnit,
  dpi: number,
  dpiUnit: NewProjectDpiUnit = 'ppi',
  referencePx = 1280
): number {
  const safeVal = Math.max(1, Number.isFinite(value) ? value : 1);
  const ppi = getEffectivePpi(dpi, dpiUnit);
  switch (unit) {
    case 'px':
      return Math.round(safeVal);
    case 'percent':
      return Math.max(1, Math.round((safeVal / 100) * referencePx));
    case 'in':
      return Math.max(1, Math.round(safeVal * ppi));
    case 'cm':
      return Math.max(1, Math.round((safeVal / 2.54) * ppi));
    case 'mm':
      return Math.max(1, Math.round((safeVal / 25.4) * ppi));
  }
}

/**
 * Converts integer pixels into the target document display unit with clean precision.
 */
export function convertPixelsToUnit(
  px: number,
  unit: NewProjectUnit,
  dpi: number,
  dpiUnit: NewProjectDpiUnit = 'ppi',
  referencePx = 1280
): number {
  const safePx = Math.max(1, Number.isFinite(px) ? px : 1);
  const ppi = getEffectivePpi(dpi, dpiUnit);
  switch (unit) {
    case 'px':
      return Math.round(safePx);
    case 'percent':
      return Number(((safePx / Math.max(1, referencePx)) * 100).toFixed(1));
    case 'in':
      return Number((safePx / ppi).toFixed(2));
    case 'cm':
      return Number(((safePx / ppi) * 2.54).toFixed(2));
    case 'mm':
      return Number(((safePx / ppi) * 25.4).toFixed(1));
  }
}

/**
 * Computes proportional wireframe thumbnail dimensions inside a preset card box.
 */
export function computePresetWireframeSize(
  width: number,
  height: number,
  maxW = 58,
  maxH = 42
): { w: number; h: number } {
  const safeW = Math.max(1, width);
  const safeH = Math.max(1, height);
  const ratio = safeW / safeH;
  let w = maxW;
  let h = w / ratio;
  if (h > maxH) {
    h = maxH;
    w = h * ratio;
  }
  return {
    w: Math.max(12, Math.round(w)),
    h: Math.max(10, Math.round(h)),
  };
}

/**
 * Filters starter project template cards by Symbols/Photo toggles and search keywords.
 */
export function filterProjectTemplates(
  templates: NewProjectTemplateCard[],
  filters: { withSymbols: boolean; withPhoto: boolean; keywords: string }
): NewProjectTemplateCard[] {
  const q = filters.keywords.trim().toLowerCase();
  return templates.filter((tpl) => {
    if (!filters.withSymbols && tpl.hasSymbols && !tpl.hasPhoto) return false;
    if (!filters.withPhoto && tpl.hasPhoto && !tpl.hasSymbols) return false;
    if (!filters.withSymbols && !filters.withPhoto) return true;
    if (!q) return true;
    const haystack = `${tpl.title} ${tpl.subtitle} ${tpl.category} ${tpl.keywords.join(' ')}`.toLowerCase();
    return haystack.includes(q);
  });
}

/**
 * Resolves the Fabric.js canvas artboard fill for a chosen Background Mode.
 */
export function resolveNewProjectBackgroundFill(
  mode: NewProjectBackgroundMode,
  customHex: string
): string {
  switch (mode) {
    case 'white':
      return '#FFFFFF';
    case 'dark':
      return '#1C1C1E';
    case 'transparent':
      return 'rgba(255,255,255,0.03)';
    case 'custom': {
      const clean = customHex.trim().replace(/^#/, '');
      if (/^[0-9a-fA-F]{6}$/.test(clean)) return `#${clean.toUpperCase()}`;
      return '#FFFFFF';
    }
  }
}
