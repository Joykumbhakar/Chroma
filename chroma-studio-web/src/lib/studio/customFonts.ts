import type { CustomFontEntry } from './types';

export const CUSTOM_FONTS_STORAGE_KEY = 'nexgen_studio_v2_custom_fonts';

const SUPPORTED_EXT_RE = /\.(otf|ttf|woff2?)$/i;

export function isSupportedFontFile(filename: string): boolean {
  return SUPPORTED_EXT_RE.test(filename.trim());
}

export function getFontFormatFromFilename(
  filename: string
): 'opentype' | 'truetype' | 'woff' | 'woff2' {
  const lower = filename.trim().toLowerCase();
  if (lower.endsWith('.otf')) return 'opentype';
  if (lower.endsWith('.woff2')) return 'woff2';
  if (lower.endsWith('.woff')) return 'woff';
  return 'truetype';
}

export function parseFontFamilyFromFilename(
  filename: string,
  existingFamilies: string[] = []
): string {
  const base = filename
    .trim()
    .replace(/^.*[\\/]/, '')
    .replace(SUPPORTED_EXT_RE, '')
    .replace(/[_-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();

  const cleaned = base
    .replace(/[^a-zA-Z0-9\s]/g, '')
    .split(' ')
    .filter(Boolean)
    .map((word) => (word.length <= 2 && word === word.toUpperCase() ? word : word[0].toUpperCase() + word.slice(1)))
    .join(' ');

  const candidate = cleaned || 'Custom Font';
  const existingSet = new Set(existingFamilies.map((f) => f.toLowerCase()));
  if (!existingSet.has(candidate.toLowerCase())) {
    return candidate;
  }
  let suffix = 2;
  while (existingSet.has(`${candidate} ${suffix}`.toLowerCase())) {
    suffix += 1;
  }
  return `${candidate} ${suffix}`;
}

export function buildCustomFontFaceCss(fonts: CustomFontEntry[]): string {
  if (!fonts.length) return '';
  return fonts
    .map((font) => {
      const safeFamily = font.family.replace(/['"\\]/g, '');
      const safeUrl = font.dataUrl.replace(/['"\\)\n\r]/g, '');
      return `@font-face {\n  font-family: '${safeFamily}';\n  src: url('${safeUrl}') format('${font.format}');\n  font-display: swap;\n}`;
    })
    .join('\n');
}

export async function loadCustomFontInBrowser(entry: CustomFontEntry): Promise<boolean> {
  if (typeof window === 'undefined' || typeof FontFace === 'undefined') return false;
  try {
    const face = new FontFace(entry.family, `url(${entry.dataUrl})`);
    const loaded = await face.load();
    document.fonts.add(loaded);
    return true;
  } catch {
    return false;
  }
}

export function readSavedCustomFonts(): CustomFontEntry[] {
  if (typeof window === 'undefined') return [];
  try {
    const raw = localStorage.getItem(CUSTOM_FONTS_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as unknown;
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(
      (item): item is CustomFontEntry =>
        Boolean(
          item &&
            typeof item === 'object' &&
            typeof (item as CustomFontEntry).id === 'string' &&
            typeof (item as CustomFontEntry).family === 'string' &&
            typeof (item as CustomFontEntry).dataUrl === 'string'
        )
    );
  } catch {
    return [];
  }
}

export function saveCustomFonts(fonts: CustomFontEntry[]): boolean {
  if (typeof window === 'undefined') return false;
  try {
    localStorage.setItem(CUSTOM_FONTS_STORAGE_KEY, JSON.stringify(fonts));
    return true;
  } catch {
    return false;
  }
}
