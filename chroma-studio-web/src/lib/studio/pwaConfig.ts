import type { MetadataRoute } from 'next';

export interface PWAShortcutItem {
  name: string;
  short_name: string;
  description: string;
  url: string;
  icons?: Array<{
    src: string;
    sizes: string;
    type: string;
  }>;
}

export interface PWAManifestValidationResult {
  valid: boolean;
  errors: string[];
}

export interface OfflineWorkspaceSummary {
  screenCount: number;
  layerCount: number;
  checkpointCount: number;
  estimatedBytes: number;
  formattedSize: string;
  isOfflineReady: boolean;
}

export const PWA_AUTOSAVE_STORAGE_KEY = 'nexgen_pwa_autosave_v1';

export const PWA_APP_CONFIG = {
  id: '/',
  name: 'NexGen Design OS — UI Design & Prototyping Studio',
  short_name: 'NexGen OS', // 9 chars (<= 12 chars rule for mobile home screens)
  description:
    'Precision UI design and interactive prototyping studio with multi-screen artboards, vector tools, component libraries, and live prototype playback.',
  start_url: '/',
  scope: '/',
  display: 'standalone' as const,
  background_color: '#141416',
  theme_color: '#007AFF',
};

/**
 * Builds a standards-compliant Web App Manifest for Next.js App Router (`app/manifest.ts`).
 * Separates `purpose: "any"` and `purpose: "maskable"` icons and includes 192x192 & 512x512 PNGs.
 */
export function buildWebAppManifest(): MetadataRoute.Manifest {
  return {
    id: PWA_APP_CONFIG.id,
    name: PWA_APP_CONFIG.name,
    short_name: PWA_APP_CONFIG.short_name,
    description: PWA_APP_CONFIG.description,
    start_url: PWA_APP_CONFIG.start_url,
    scope: PWA_APP_CONFIG.scope,
    display: PWA_APP_CONFIG.display,
    orientation: 'any',
    background_color: PWA_APP_CONFIG.background_color,
    theme_color: PWA_APP_CONFIG.theme_color,
    categories: ['design', 'graphics', 'productivity', 'developer tools'],
    icons: [
      {
        src: '/pwa-192x192.png',
        sizes: '192x192',
        type: 'image/png',
        purpose: 'any',
      },
      {
        src: '/pwa-512x512.png',
        sizes: '512x512',
        type: 'image/png',
        purpose: 'any',
      },
      {
        src: '/pwa-maskable-512x512.png',
        sizes: '512x512',
        type: 'image/png',
        purpose: 'maskable',
      },
      {
        src: '/icon.svg',
        sizes: 'any',
        type: 'image/svg+xml',
        purpose: 'any',
      },
    ],
    shortcuts: [
      {
        name: 'Chroma Gradient Studio',
        short_name: 'Chroma',
        description: 'Launch directly into the 7-engine Chroma Gradient & Aurora Shader Studio.',
        url: '/?action=chroma',
        icons: [{ src: '/pwa-192x192.png', sizes: '192x192', type: 'image/png' }],
      },
      {
        name: 'Design Tokens & WCAG Audit',
        short_name: 'Tokens',
        description: 'Open Apple HIG semantic color tokens and WCAG contrast auto-fixer.',
        url: '/?action=tokens',
        icons: [{ src: '/pwa-192x192.png', sizes: '192x192', type: 'image/png' }],
      },
      {
        name: 'Interactive User Guide',
        short_name: 'Guide',
        description: 'Open the full visual documentation and interactive tool catalog.',
        url: '/help',
        icons: [{ src: '/pwa-192x192.png', sizes: '192x192', type: 'image/png' }],
      },
    ],
  };
}

/**
 * Validates a Web App Manifest against modern browser installability rules:
 * - Required id, name, short_name (<= 12 chars), start_url ('/'), scope ('/'), display ('standalone')
 * - At least 192x192 and 512x512 PNG icons
 * - Separate 'any' and 'maskable' icon entries (never combined 'any maskable')
 */
export function validateManifestCompliance(
  manifest: MetadataRoute.Manifest
): PWAManifestValidationResult {
  const errors: string[] = [];

  if (!manifest.id) errors.push('Missing manifest.id');
  if (!manifest.name) errors.push('Missing manifest.name');
  if (!manifest.short_name) {
    errors.push('Missing manifest.short_name');
  } else if (manifest.short_name.length > 12) {
    errors.push(`short_name "${manifest.short_name}" exceeds 12 characters`);
  }

  if (manifest.start_url !== '/') errors.push('start_url must be "/"');
  if (manifest.scope !== '/') errors.push('scope must be "/"');
  if (manifest.display !== 'standalone' && manifest.display !== 'fullscreen') {
    errors.push('display must be "standalone" or "fullscreen"');
  }

  const icons = manifest.icons ?? [];
  const has192Png = icons.some(
    (icon) => icon.sizes === '192x192' && icon.type === 'image/png' && icon.purpose === 'any'
  );
  const has512Png = icons.some(
    (icon) => icon.sizes === '512x512' && icon.type === 'image/png' && icon.purpose === 'any'
  );
  const hasMaskable512 = icons.some(
    (icon) => icon.sizes === '512x512' && icon.type === 'image/png' && icon.purpose === 'maskable'
  );
  const hasCombinedAnyMaskable = icons.some(
    (icon) => typeof icon.purpose === 'string' && icon.purpose.includes('any') && icon.purpose.includes('maskable')
  );

  if (!has192Png) errors.push('Missing 192x192 PNG icon with purpose="any"');
  if (!has512Png) errors.push('Missing 512x512 PNG icon with purpose="any"');
  if (!hasMaskable512) errors.push('Missing 512x512 PNG icon with purpose="maskable"');
  if (hasCombinedAnyMaskable) {
    errors.push('Icons must not combine "any maskable" purpose');
  }

  return {
    valid: errors.length === 0,
    errors,
  };
}

/**
 * Computes human-readable offline storage footprint and readiness summary for the current studio project.
 */
export function computeOfflineWorkspaceSummary(params: {
  screens: Array<{ elements?: unknown[] }>;
  checkpointCount: number;
  serializedLength?: number;
  swRegistered?: boolean;
}): OfflineWorkspaceSummary {
  const screenCount = params.screens.length;
  const layerCount = params.screens.reduce(
    (acc, s) => acc + (Array.isArray(s.elements) ? s.elements.length : 0),
    0
  );
  const estimatedBytes =
    typeof params.serializedLength === 'number' && params.serializedLength > 0
      ? params.serializedLength
      : Math.max(1024, screenCount * 1450 + layerCount * 420 + params.checkpointCount * 1800);

  const kb = estimatedBytes / 1024;
  const formattedSize =
    kb >= 1024 ? `${(kb / 1024).toFixed(2)} MB` : `${Math.max(1, Math.round(kb))} KB`;

  return {
    screenCount,
    layerCount,
    checkpointCount: params.checkpointCount,
    estimatedBytes,
    formattedSize,
    isOfflineReady: Boolean(params.swRegistered ?? true),
  };
}

/**
 * Formats an elapsed timestamp into a concise label for the PWA Offline Auto-Save indicator.
 */
export function formatLastSavedLabel(savedAtMs: number | null, nowMs = Date.now()): string {
  if (!savedAtMs || savedAtMs <= 0) return 'Not saved yet';
  const diffSec = Math.max(0, Math.floor((nowMs - savedAtMs) / 1000));
  if (diffSec < 5) return 'Just now';
  if (diffSec < 60) return `${diffSec}s ago`;
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  return `${diffHr}h ago`;
}
