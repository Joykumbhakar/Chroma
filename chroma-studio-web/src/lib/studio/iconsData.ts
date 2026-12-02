import type { IconLibraryMap } from './types';

function makeSvg(inner: string, viewBox = '0 0 24 24', fill = 'none'): string {
  if (fill !== 'none') {
    return `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="${viewBox}" fill="${fill}">${inner}</svg>`;
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="${viewBox}" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${inner}</svg>`;
}

export const DEFAULT_ICON_LIBRARY: IconLibraryMap = {
  'Brand & Platform': [
    { name: 'Oscellion O', svg: makeSvg('<path d="M512 212 A300 300 0 0 1 812 512 A300 300 0 0 1 512 812 A300 300 0 0 1 299.87 724.13 L148.5 771 Q120 780 136.5 755.1 L230.24 615 A300 300 0 0 1 512 212 Z M512 342 A170 170 0 0 0 512 682 A170 170 0 0 0 512 342 Z" fill-rule="evenodd"/>', '0 0 1024 1024', 'currentColor') },
    { name: 'Spotify Library', svg: makeSvg('<path d="M4 5v14"/><path d="M9 5v14"/><path d="m14 5 5 14"/>') },
    { name: 'IG Reels', svg: makeSvg('<rect x="3" y="3" width="18" height="18" rx="4"/><path d="M3 8.5h18"/><path d="m9 3 2 5.5"/><path d="m15 3 2 5.5"/><polygon points="10 12 15.5 15 10 18 10 12"/>') },
    { name: 'IG Create', svg: makeSvg('<rect x="3" y="3" width="18" height="18" rx="5"/><path d="M12 8v8"/><path d="M8 12h8"/>') },
    { name: 'YT Shorts', svg: makeSvg('<path d="M16 4 7 9.2v4.2l2.6 1.4-2.6 1.4V20l9-5.2v-4.2L13.4 9.2 16 7.8V4Z"/>') },
    { name: 'YT Subs', svg: makeSvg('<path d="M6 4h12"/><path d="M4 8h16"/><rect x="3" y="12" width="18" height="9" rx="2"/><polygon points="10.5 14.5 14.5 16.5 10.5 18.5 10.5 14.5"/>') },
    { name: 'Airbnb Belo', svg: makeSvg('<path d="M12 3.5c-3 4.8-6.5 9.2-6.5 12.2A4.3 4.3 0 0 0 9.8 20c1.4 0 2.2-.8 2.2-1.8 0 1 .8 1.8 2.2 1.8a4.3 4.3 0 0 0 4.3-4.3c0-3-3.5-7.4-6.5-12.2Z"/>') },
    { name: 'Uber Grid', svg: makeSvg('<rect x="3" y="3" width="4.5" height="4.5" rx="1"/><rect x="9.75" y="3" width="4.5" height="4.5" rx="1"/><rect x="16.5" y="3" width="4.5" height="4.5" rx="1"/><rect x="3" y="9.75" width="4.5" height="4.5" rx="1"/><rect x="9.75" y="9.75" width="4.5" height="4.5" rx="1"/><rect x="16.5" y="9.75" width="4.5" height="4.5" rx="1"/><rect x="3" y="16.5" width="4.5" height="4.5" rx="1"/><rect x="9.75" y="16.5" width="4.5" height="4.5" rx="1"/><rect x="16.5" y="16.5" width="4.5" height="4.5" rx="1"/>') },
    { name: 'One UI Squircle', svg: makeSvg('<path d="M12 3c6.5 0 9 2.5 9 9s-2.5 9-9 9-9-2.5-9-9 2.5-9 9-9Z"/><circle cx="12" cy="12" r="3"/>') },
    { name: 'WA Status', svg: makeSvg('<path d="M12 3a9 9 0 0 1 8.5 6"/><path d="M20.5 15a9 9 0 0 1-8.5 6"/><path d="M3.5 15A9 9 0 0 1 12 3"/>') },
    { name: 'X Grok', svg: makeSvg('<path d="M5 19 19 5"/><path d="M6.5 6.5 17.5 17.5"/><circle cx="12" cy="12" r="8.5"/>') },
    { name: 'Linear Issue', svg: makeSvg('<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="4"/><path d="M12 3v5"/>') },
    { name: 'Notion Compose', svg: makeSvg('<rect x="3" y="3" width="18" height="18" rx="3"/><path d="M8 16V8l8 8V8"/>') },
    { name: 'Amazon Cart', svg: makeSvg('<path d="M3 4h2.5l2.2 9.5h11l2-6.5H7.2"/><circle cx="9.5" cy="19" r="1.5"/><circle cx="17.5" cy="19" r="1.5"/>') },
    { name: 'Trophy', svg: makeSvg('<path d="M8 21h8"/><path d="M12 17v4"/><path d="M7 4h10v6a5 5 0 0 1-10 0V4Z"/><path d="M7 6H4v2a3 3 0 0 0 3 3"/><path d="M17 6h3v2a3 3 0 0 1-3 3"/>') },
    { name: 'Dumbbell', svg: makeSvg('<path d="M6 7v10"/><path d="M18 7v10"/><path d="M3 9v6"/><path d="M21 9v6"/><path d="M6 12h12"/>') },
  ],
  'Biometrics & Security': [
    { name: 'Fingerprint', svg: makeSvg('<path d="M12 10a2 2 0 0 0-2 2c0 1-.1 2.5-.3 4"/><path d="M14 13.1c0 2.4 0 6.4-1 8.9"/><path d="M2 12a10 10 0 0 1 18-6"/><path d="M5 19.5c.5-1.5 1-4.5 1-7.5a6 6 0 0 1 .4-2"/><path d="M9 6.8a6 6 0 0 1 9 5.2v2"/>') },
    { name: 'Face ID', svg: makeSvg('<path d="M4 8V6a2 2 0 0 1 2-2h2"/><path d="M16 4h2a2 2 0 0 1 2 2v2"/><path d="M20 16v2a2 2 0 0 1-2 2h-2"/><path d="M8 20H6a2 2 0 0 1-2-2v-2"/><path d="M9 9v2"/><path d="M15 9v2"/><path d="M12 9v4h-1"/><path d="M9 15.5a4 4 0 0 0 6 0"/>') },
    { name: 'Backspace', svg: makeSvg('<path d="M21 4H8l-7 8 7 8h13a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2z"/><path d="m18 9-6 6"/><path d="m12 9 6 6"/>') },
    { name: 'Shield Check', svg: makeSvg('<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="m9 12 2 2 4-4"/>') },
    { name: 'Key', svg: makeSvg('<circle cx="7.5" cy="15.5" r="4.5"/><path d="m21 2-9.6 9.6"/><path d="m15.5 7.5 3 3L22 7l-3-3"/>') },
    { name: 'Lock', svg: makeSvg('<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>') },
  ],
  'Navigation & System': [
    { name: 'Home', svg: makeSvg('<path d="M3 10.5 12 3l9 7.5V20a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 20z"/><path d="M9 21.5v-7h6v7"/>') },
    { name: 'Search', svg: makeSvg('<circle cx="11" cy="11" r="7.5"/><path d="m20.5 20.5-4.3-4.3"/>') },
    { name: 'Settings', svg: makeSvg('<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.01a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.01a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>') },
    { name: 'Menu', svg: makeSvg('<path d="M4 6h16"/><path d="M4 12h16"/><path d="M4 18h16"/>') },
    { name: 'Chevron Right', svg: makeSvg('<path d="m9 6 6 6-6 6"/>') },
    { name: 'Chevron Left', svg: makeSvg('<path d="m15 6-6 6 6 6"/>') },
    { name: 'Arrow Up Right', svg: makeSvg('<path d="M7 17 17 7"/><path d="M7 7h10v10"/>') },
    { name: 'Compass', svg: makeSvg('<circle cx="12" cy="12" r="9"/><polygon points="15.8 8.2 13.7 13.7 8.2 15.8 10.3 10.3 15.8 8.2"/>') },
    { name: 'Sliders', svg: makeSvg('<path d="M4 21v-7"/><path d="M4 10V3"/><path d="M12 21v-9"/><path d="M12 8V3"/><path d="M20 21v-5"/><path d="M20 12V3"/><path d="M1 14h6"/><path d="M9 8h6"/><path d="M17 16h6"/>') },
  ],
  'Actions & Controls': [
    { name: 'Plus', svg: makeSvg('<path d="M12 5v14"/><path d="M5 12h14"/>') },
    { name: 'Check', svg: makeSvg('<path d="M20 6 9 17l-5-5"/>') },
    { name: 'Close', svg: makeSvg('<path d="M18 6 6 18"/><path d="m6 6 12 12"/>') },
    { name: 'Edit', svg: makeSvg('<path d="M12 20h9"/><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z"/>') },
    { name: 'Trash', svg: makeSvg('<path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"/>') },
    { name: 'Share', svg: makeSvg('<path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8"/><polyline points="16 6 12 2 8 6"/><line x1="12" y1="2" x2="12" y2="15"/>') },
    { name: 'Download', svg: makeSvg('<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/>') },
    { name: 'Bookmark', svg: makeSvg('<path d="m19 21-7-4.5L5 21V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/>') },
  ],
  'Social & Media': [
    { name: 'Heart', svg: makeSvg('<path d="M19.5 12.6 12 20l-7.5-7.4a5 5 0 0 1 7.5-6.6 5 5 0 0 1 7.5 6.6Z"/>') },
    { name: 'Message', svg: makeSvg('<path d="M21 11.5a8.4 8.4 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.4 8.4 0 0 1-3.8-.9L3 21l1.9-5.7a8.4 8.4 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.4 8.4 0 0 1 3.8-.9h.5a8.5 8.5 0 0 1 8 8v.5z"/>') },
    { name: 'Bell', svg: makeSvg('<path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/>') },
    { name: 'User', svg: makeSvg('<path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>') },
    { name: 'Camera', svg: makeSvg('<path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/>') },
    { name: 'Image', svg: makeSvg('<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/>') },
    { name: 'Play', svg: makeSvg('<polygon points="6 4 20 12 6 20 6 4"/>') },
    { name: 'Music', svg: makeSvg('<path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>') },
    { name: 'Mail', svg: makeSvg('<rect x="2" y="4" width="20" height="16" rx="2"/><path d="m22 7-10 6L2 7"/>') },
  ],
  'Commerce & Data': [
    { name: 'Activity', svg: makeSvg('<path d="M22 12h-4l-3 9-6-18-3 9H2"/>') },
    { name: 'Bar Chart', svg: makeSvg('<line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/>') },
    { name: 'Credit Card', svg: makeSvg('<rect x="2" y="5" width="20" height="14" rx="2"/><line x1="2" y1="10" x2="22" y2="10"/>') },
    { name: 'Shopping Bag', svg: makeSvg('<path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 0 1-8 0"/>') },
    { name: 'Calendar', svg: makeSvg('<rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/>') },
    { name: 'Clock', svg: makeSvg('<circle cx="12" cy="12" r="9"/><polyline points="12 7 12 12 15 15"/>') },
    { name: 'Map Pin', svg: makeSvg('<path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/>') },
    { name: 'Star', svg: makeSvg('<polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>') },
    { name: 'Zap', svg: makeSvg('<polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/>') },
  ],
};

export function buildCustomIconSvg(pathData: string): string {
  const cleaned = pathData.trim();
  if (cleaned.startsWith('<svg')) return cleaned;
  return makeSvg(`<path d="${cleaned.replace(/"/g, '&quot;')}"/>`);
}

export function parseCustomIconsJson(raw: string): IconLibraryMap | null {
  try {
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return null;
    const result: IconLibraryMap = {};
    for (const [category, items] of Object.entries(parsed)) {
      if (!Array.isArray(items)) continue;
      const valid = items.filter(
        (item): item is { name: string; svg: string } =>
          Boolean(item) &&
          typeof item.name === 'string' &&
          typeof item.svg === 'string' &&
          item.svg.trim().startsWith('<svg')
      );
      if (valid.length > 0) result[category] = valid;
    }
    return Object.keys(result).length > 0 ? result : null;
  } catch {
    return null;
  }
}
