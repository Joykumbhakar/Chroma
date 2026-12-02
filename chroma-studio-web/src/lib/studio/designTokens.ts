import { computeContrastRatio, hexToRgb, hsvToRgb, rgbToHex, rgbToHsv } from './chromaEngine';
import { isValidHexColor, normalizeHex } from './math';

export interface DesignColorToken {
  id: string;
  name: string;
  cssVar: string;
  swiftName: string;
  category: 'accent' | 'surface' | 'text' | 'semantic';
  lightHex: string;
  darkHex: string;
  description: string;
}

export interface TypographyScaleToken {
  id: string;
  name: string;
  role: string;
  fontSize: number;
  lineHeight: number;
  fontWeight: '400' | '500' | '600' | '700';
  charSpacing: number;
  sampleText: string;
}

export interface CanvasThemePreset {
  id: 'ios-light' | 'ios-dark' | 'oled-pro' | 'sequoia-frost' | 'vision-spatial';
  name: string;
  subtitle: string;
  isDark: boolean;
  artboardBg: string;
  cardBg: string;
  elevatedBg: string;
  primaryText: string;
  secondaryText: string;
  separator: string;
  primaryAccent: string;
  secondaryAccent: string;
}

export interface TextContrastAuditItem {
  id: string;
  name: string;
  textPreview: string;
  textColor: string;
  backgroundColor: string;
  fontSize: number;
  fontWeight: string;
  contrastRatio: number;
  requiredAaRatio: number;
  requiredAaaRatio: number;
  level: 'AAA' | 'AA' | 'FAIL';
  suggestedAaHex: string;
  suggestedAaaHex: string;
  groupId?: string;
  childIndex?: number;
}

export type TokenExportFormat = 'css' | 'tailwind' | 'w3c-json' | 'swiftui';

export const APPLE_HIG_COLOR_TOKENS: DesignColorToken[] = [
  {
    id: 'system-blue',
    name: 'System Blue',
    cssVar: '--hig-system-blue',
    swiftName: 'systemBlue',
    category: 'accent',
    lightHex: '#007AFF',
    darkHex: '#0A84FF',
    description: 'Primary interactive controls, links, and active selection state',
  },
  {
    id: 'system-indigo',
    name: 'System Indigo',
    cssVar: '--hig-system-indigo',
    swiftName: 'systemIndigo',
    category: 'accent',
    lightHex: '#5856D6',
    darkHex: '#5E5CE6',
    description: 'Secondary brand emphasis, badges, and rich media accents',
  },
  {
    id: 'system-teal',
    name: 'System Teal',
    cssVar: '--hig-system-teal',
    swiftName: 'systemTeal',
    category: 'accent',
    lightHex: '#30B0C7',
    darkHex: '#40C8E0',
    description: 'Spatial highlights, data visualization, and calm status indicators',
  },
  {
    id: 'system-green',
    name: 'System Green',
    cssVar: '--hig-system-green',
    swiftName: 'systemGreen',
    category: 'semantic',
    lightHex: '#34C759',
    darkHex: '#30D158',
    description: 'Positive confirmation, active toggles, and completed states',
  },
  {
    id: 'system-orange',
    name: 'System Orange',
    cssVar: '--hig-system-orange',
    swiftName: 'systemOrange',
    category: 'semantic',
    lightHex: '#FF9500',
    darkHex: '#FF9F0A',
    description: 'Warm attention states, warnings, and activity rings',
  },
  {
    id: 'system-red',
    name: 'System Red',
    cssVar: '--hig-system-red',
    swiftName: 'systemRed',
    category: 'semantic',
    lightHex: '#FF3B30',
    darkHex: '#FF453A',
    description: 'Destructive actions, critical alerts, and validation errors',
  },
  {
    id: 'surface-primary',
    name: 'Surface Primary',
    cssVar: '--hig-surface-primary',
    swiftName: 'systemBackground',
    category: 'surface',
    lightHex: '#FFFFFF',
    darkHex: '#1C1C1E',
    description: 'Root artboard and primary view background canvas',
  },
  {
    id: 'surface-secondary',
    name: 'Surface Secondary',
    cssVar: '--hig-surface-secondary',
    swiftName: 'secondarySystemBackground',
    category: 'surface',
    lightHex: '#F5F5F7',
    darkHex: '#2C2C2E',
    description: 'Grouped content cards, list containers, and elevated cells',
  },
  {
    id: 'surface-tertiary',
    name: 'Surface Tertiary',
    cssVar: '--hig-surface-tertiary',
    swiftName: 'tertiarySystemBackground',
    category: 'surface',
    lightHex: '#EDEDF0',
    darkHex: '#3A3A3C',
    description: 'Nested input fields, segmented tracks, and pill controls',
  },
  {
    id: 'text-primary',
    name: 'Label Primary',
    cssVar: '--hig-text-primary',
    swiftName: 'label',
    category: 'text',
    lightHex: '#1D1D1F',
    darkHex: '#FFFFFF',
    description: 'High-contrast headlines, titles, and primary body copy',
  },
  {
    id: 'text-secondary',
    name: 'Label Secondary',
    cssVar: '--hig-text-secondary',
    swiftName: 'secondaryLabel',
    category: 'text',
    lightHex: '#86868B',
    darkHex: '#98989D',
    description: 'Supporting descriptions, timestamps, and section captions',
  },
  {
    id: 'separator-hairline',
    name: 'Separator Hairline',
    cssVar: '--hig-separator',
    swiftName: 'separator',
    category: 'surface',
    lightHex: '#D2D2D7',
    darkHex: '#38383A',
    description: 'Subtle 1px structural borders and list dividers',
  },
];

export const APPLE_HIG_TYPOGRAPHY_TOKENS: TypographyScaleToken[] = [
  {
    id: 'large-title',
    name: 'Large Title',
    role: 'Top-level screen header',
    fontSize: 34,
    lineHeight: 1.18,
    fontWeight: '700',
    charSpacing: -20,
    sampleText: 'Design Studio',
  },
  {
    id: 'title-1',
    name: 'Title 1',
    role: 'Primary section hero heading',
    fontSize: 28,
    lineHeight: 1.21,
    fontWeight: '700',
    charSpacing: -15,
    sampleText: 'Spatial Overview',
  },
  {
    id: 'title-2',
    name: 'Title 2',
    role: 'Card group & modal heading',
    fontSize: 22,
    lineHeight: 1.25,
    fontWeight: '600',
    charSpacing: -10,
    sampleText: 'Recent Activity',
  },
  {
    id: 'title-3',
    name: 'Title 3',
    role: 'Sub-section header',
    fontSize: 20,
    lineHeight: 1.25,
    fontWeight: '600',
    charSpacing: -5,
    sampleText: 'System Performance',
  },
  {
    id: 'headline',
    name: 'Headline',
    role: 'Emphasized row title or dialog header',
    fontSize: 17,
    lineHeight: 1.29,
    fontWeight: '600',
    charSpacing: -5,
    sampleText: 'Wireless Audio Sync',
  },
  {
    id: 'body',
    name: 'Body',
    role: 'Default comfortable reading copy',
    fontSize: 17,
    lineHeight: 1.4,
    fontWeight: '400',
    charSpacing: 0,
    sampleText: 'Designed for effortless clarity across every screen size.',
  },
  {
    id: 'callout',
    name: 'Callout',
    role: 'Compact card description & button label',
    fontSize: 15,
    lineHeight: 1.35,
    fontWeight: '500',
    charSpacing: 0,
    sampleText: 'Updated 4 minutes ago · All devices synced',
  },
  {
    id: 'caption-1',
    name: 'Caption 1',
    role: 'Metadata, badges, and tab bar labels',
    fontSize: 12,
    lineHeight: 1.33,
    fontWeight: '500',
    charSpacing: 10,
    sampleText: 'PROTOTYPE READY · 60 FPS',
  },
];

export const CANVAS_THEME_PRESETS: CanvasThemePreset[] = [
  {
    id: 'ios-light',
    name: 'iOS 18 Daylight',
    subtitle: 'Crisp alabaster surfaces with System Blue accents',
    isDark: false,
    artboardBg: '#FFFFFF',
    cardBg: '#F5F5F7',
    elevatedBg: '#EDEDF0',
    primaryText: '#1D1D1F',
    secondaryText: '#86868B',
    separator: '#D2D2D7',
    primaryAccent: '#007AFF',
    secondaryAccent: '#5856D6',
  },
  {
    id: 'ios-dark',
    name: 'iOS 18 Midnight',
    subtitle: 'Native elevated charcoal surfaces with vibrant blue',
    isDark: true,
    artboardBg: '#1C1C1E',
    cardBg: '#2C2C2E',
    elevatedBg: '#3A3A3C',
    primaryText: '#FFFFFF',
    secondaryText: '#98989D',
    separator: '#38383A',
    primaryAccent: '#0A84FF',
    secondaryAccent: '#5E5CE6',
  },
  {
    id: 'oled-pro',
    name: 'OLED True Black',
    subtitle: 'Deep zero-black background with emerald telemetry',
    isDark: true,
    artboardBg: '#000000',
    cardBg: '#141416',
    elevatedBg: '#222226',
    primaryText: '#F5F5F7',
    secondaryText: '#8E8E93',
    separator: '#2C2C2E',
    primaryAccent: '#30D158',
    secondaryAccent: '#0A84FF',
  },
  {
    id: 'sequoia-frost',
    name: 'Sequoia Frosted',
    subtitle: 'Cool studio slate background with pure white cards',
    isDark: false,
    artboardBg: '#F2F4F8',
    cardBg: '#FFFFFF',
    elevatedBg: '#E5E9F0',
    primaryText: '#141824',
    secondaryText: '#64748B',
    separator: '#CBD5E1',
    primaryAccent: '#5856D6',
    secondaryAccent: '#007AFF',
  },
  {
    id: 'vision-spatial',
    name: 'visionOS Spatial',
    subtitle: 'Atmospheric obsidian glass with luminous sky accents',
    isDark: true,
    artboardBg: '#0F131C',
    cardBg: '#1C2230',
    elevatedBg: '#283044',
    primaryText: '#F8FAFC',
    secondaryText: '#94A3B8',
    separator: '#334155',
    primaryAccent: '#38BDF8',
    secondaryAccent: '#818CF8',
  },
];

/**
 * Normalizes any hex or rgb/rgba color string into a 6-digit uppercase `#RRGGBB` hex string.
 * Returns `null` for `'transparent'` or unparseable strings.
 */
export function extractSolidHex(colorStr: string | undefined | null): string | null {
  if (!colorStr || typeof colorStr !== 'string') return null;
  const trimmed = colorStr.trim();
  if (!trimmed || trimmed.toLowerCase() === 'transparent') return null;
  const normalized = normalizeHex(trimmed);
  if (isValidHexColor(normalized)) {
    return normalized.toUpperCase();
  }
  const rgbaMatch = trimmed.match(/rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)/i);
  if (rgbaMatch) {
    return `#${rgbToHex(
      parseInt(rgbaMatch[1], 10),
      parseInt(rgbaMatch[2], 10),
      parseInt(rgbaMatch[3], 10)
    )}`;
  }
  return null;
}

export function computeHexContrastRatio(fgHexStr: string, bgHexStr: string): number {
  const fgRgb = hexToRgb(fgHexStr) || [255, 255, 255];
  const bgRgb = hexToRgb(bgHexStr) || [28, 28, 30];
  return computeContrastRatio(fgRgb, bgRgb);
}

/**
 * Remaps an object's color (fill or stroke) to a target `CanvasThemePreset`.
 * Neutral colors (low saturation surfaces, cards, borders, and text) are mapped based
 * on their role (`isText`, `isArtboard`, `isStroke`) and luminance tier.
 * Saturated brand accents are preserved unless `remapAccents` is true.
 */
export function remapColorToTheme(
  rawColor: string | undefined | null,
  theme: CanvasThemePreset,
  options: {
    isText?: boolean;
    isArtboard?: boolean;
    isStroke?: boolean;
    remapAccents?: boolean;
  } = {}
): string | null {
  const hex = extractSolidHex(rawColor);
  if (!hex) return null;

  if (options.isArtboard) {
    return theme.artboardBg;
  }

  const rgb = hexToRgb(hex);
  if (!rgb) return null;
  const [r, g, b] = rgb;
  const [, s] = rgbToHsv(r, g, b);
  const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;

  // Saturated brand / semantic colors (saturation > 0.28)
  if (s > 0.28) {
    if (!options.remapAccents) {
      return hex;
    }
    return theme.primaryAccent;
  }

  if (options.isText) {
    // Distinguish primary high-contrast text vs muted secondary caption text
    const isMutedText = lum > 0.35 && lum < 0.72;
    return isMutedText ? theme.secondaryText : theme.primaryText;
  }

  if (options.isStroke) {
    return theme.separator;
  }

  // Neutral surface / container fills: classify into primary vs card vs elevated pill
  if (theme.isDark) {
    if (lum >= 0.96 || lum <= 0.14) {
      return theme.cardBg;
    }
    if (lum >= 0.85 || lum >= 0.22) {
      return theme.elevatedBg;
    }
    return theme.cardBg;
  } else {
    if (lum <= 0.15 || lum >= 0.97) {
      return theme.cardBg;
    }
    if (lum <= 0.28 || (lum >= 0.85 && lum < 0.97)) {
      return theme.elevatedBg;
    }
    return theme.cardBg;
  }
}

/**
 * Computes an accessible text hex color that achieves at least `targetRatio` (e.g., 4.5 for AA, 7.0 for AAA)
 * against `backgroundColor` while preserving the original hue/saturation as closely as possible.
 */
export function computeAccessibleTextColor(
  textColor: string,
  backgroundColor: string,
  targetRatio = 4.5
): string {
  const fgHex = extractSolidHex(textColor) || '#86868B';
  const bgHex = extractSolidHex(backgroundColor) || '#1C1C1E';

  if (computeHexContrastRatio(fgHex, bgHex) >= targetRatio) {
    return fgHex;
  }

  const fgRgb = hexToRgb(fgHex) || [134, 134, 139];
  const bgRgb = hexToRgb(bgHex) || [28, 28, 30];
  const bgLum = (0.299 * bgRgb[0] + 0.587 * bgRgb[1] + 0.114 * bgRgb[2]) / 255;
  const [h, s, v] = rgbToHsv(fgRgb[0], fgRgb[1], fgRgb[2]);

  // Search along brightness & saturation curve toward white (on dark bg) or black (on light bg)
  const towardLight = bgLum < 0.5;
  for (let step = 1; step <= 40; step++) {
    const t = step / 40;
    const nextV = towardLight
      ? Math.min(1, v + (1 - v) * t)
      : Math.max(0, v * (1 - t));
    const nextS = towardLight ? Math.max(0, s * (1 - t * 0.75)) : s;
    const [cr, cg, cb] = hsvToRgb(h, nextS, nextV);
    const candidateHex = `#${rgbToHex(cr, cg, cb)}`;
    if (computeHexContrastRatio(candidateHex, bgHex) >= targetRatio) {
      return candidateHex;
    }
  }

  // Fallback to pure white or near-black if target ratio is extreme
  const whiteContrast = computeHexContrastRatio('#FFFFFF', bgHex);
  const darkContrast = computeHexContrastRatio('#1D1D1F', bgHex);
  return whiteContrast >= darkContrast ? '#FFFFFF' : '#1D1D1F';
}

/**
 * Evaluates a list of text descriptors against their resolved background colors
 * and produces a structured WCAG 2.1 contrast audit report.
 */
export function auditCanvasTextContrast(
  items: Array<{
    id: string;
    name: string;
    text: string;
    textColor: string;
    backgroundColor: string;
    fontSize: number;
    fontWeight?: string | number;
    groupId?: string;
    childIndex?: number;
  }>
): TextContrastAuditItem[] {
  return items.map((item) => {
    const fgHex = extractSolidHex(item.textColor) || '#FFFFFF';
    const bgHex = extractSolidHex(item.backgroundColor) || '#1C1C1E';
    const ratio = Number(computeHexContrastRatio(fgHex, bgHex).toFixed(2));
    const numericWeight =
      typeof item.fontWeight === 'number'
        ? item.fontWeight
        : item.fontWeight === 'bold'
        ? 700
        : parseInt(String(item.fontWeight || '400'), 10) || 400;
    const isLargeText =
      item.fontSize >= 24 || (item.fontSize >= 18.66 && numericWeight >= 600);

    const requiredAaRatio = isLargeText ? 3.0 : 4.5;
    const requiredAaaRatio = isLargeText ? 4.5 : 7.0;

    const level: 'AAA' | 'AA' | 'FAIL' =
      ratio >= requiredAaaRatio ? 'AAA' : ratio >= requiredAaRatio ? 'AA' : 'FAIL';

    const suggestedAaHex = computeAccessibleTextColor(fgHex, bgHex, requiredAaRatio);
    const suggestedAaaHex = computeAccessibleTextColor(fgHex, bgHex, requiredAaaRatio);

    return {
      id: item.id,
      name: item.name || 'Text Layer',
      textPreview: (item.text || 'Text').slice(0, 42),
      textColor: fgHex,
      backgroundColor: bgHex,
      fontSize: Math.round(item.fontSize || 16),
      fontWeight: String(numericWeight),
      contrastRatio: ratio,
      requiredAaRatio,
      requiredAaaRatio,
      level,
      suggestedAaHex,
      suggestedAaaHex,
      groupId: item.groupId,
      childIndex: item.childIndex,
    };
  });
}

/**
 * Exports the Apple HIG Design System Tokens in CSS, Tailwind v4, W3C JSON, or SwiftUI format.
 */
export function exportDesignSystemTokens(
  format: TokenExportFormat,
  colorTokens: DesignColorToken[] = APPLE_HIG_COLOR_TOKENS,
  typographyTokens: TypographyScaleToken[] = APPLE_HIG_TYPOGRAPHY_TOKENS
): string {
  switch (format) {
    case 'css': {
      const lightVars = colorTokens
        .map((t) => `  ${t.cssVar}: ${t.lightHex};`)
        .join('\n');
      const darkVars = colorTokens
        .map((t) => `  ${t.cssVar}: ${t.darkHex};`)
        .join('\n');
      const typeVars = typographyTokens
        .map(
          (t) =>
            `  --hig-font-${t.id}-size: ${t.fontSize}px;\n  --hig-font-${t.id}-line-height: ${t.lineHeight};\n  --hig-font-${t.id}-weight: ${t.fontWeight};`
        )
        .join('\n');
      return `/* NexGen Design OS — Apple HIG Semantic Tokens */\n:root {\n${lightVars}\n\n  /* Dynamic Type Scale */\n${typeVars}\n  --hig-radius-sm: 10px;\n  --hig-radius-md: 14px;\n  --hig-radius-lg: 20px;\n}\n\n.dark, [data-theme="dark"] {\n${darkVars}\n}`;
    }

    case 'tailwind': {
      const colorLines = colorTokens
        .map((t) => `  --color-hig-${t.id}: var(${t.cssVar}, ${t.lightHex});`)
        .join('\n');
      const fontLines = typographyTokens
        .map((t) => `  --text-hig-${t.id}: ${t.fontSize}px;`)
        .join('\n');
      return `/* Tailwind CSS v4 @theme Configuration */\n@import "tailwindcss";\n\n@theme {\n${colorLines}\n${fontLines}\n  --radius-hig-card: 16px;\n  --radius-hig-sheet: 24px;\n}`;
    }

    case 'w3c-json': {
      const payload: Record<string, unknown> = {
        $schema: 'https://tr.designtokens.org/format/',
        color: Object.fromEntries(
          colorTokens.map((t) => [
            t.id,
            {
              $type: 'color',
              $value: t.lightHex,
              $description: t.description,
              extensions: {
                'com.nexgen.dark': t.darkHex,
                'com.nexgen.cssVar': t.cssVar,
              },
            },
          ])
        ),
        typography: Object.fromEntries(
          typographyTokens.map((t) => [
            t.id,
            {
              $type: 'typography',
              $value: {
                fontFamily: 'SF Pro Display, -apple-system, sans-serif',
                fontSize: `${t.fontSize}px`,
                fontWeight: Number(t.fontWeight),
                lineHeight: t.lineHeight,
              },
            },
          ])
        ),
      };
      return JSON.stringify(payload, null, 2);
    }

    case 'swiftui': {
      const colorFuncs = colorTokens
        .map(
          (t) =>
            `    /// ${t.description}\n    static let ${t.swiftName}Token = Color(lightHex: "${t.lightHex}", darkHex: "${t.darkHex}")`
        )
        .join('\n\n');
      return `import SwiftUI\n\n// MARK: - NexGen Apple HIG Design System Tokens\nextension Color {\n${colorFuncs}\n}`;
    }
  }
}
