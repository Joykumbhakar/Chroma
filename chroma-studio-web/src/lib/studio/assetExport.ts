import type { ExportFormat, ExportScope } from './types';

export interface AssetBounds {
  left: number;
  top: number;
  width: number;
  height: number;
}

export interface ArtboardExportMeta {
  id: string;
  name: string;
  width: number;
  height: number;
  fill: string;
  rx: number;
}

export interface AssetJsonPayload {
  schema: 'nexgen.design.asset/v1';
  format: 'json';
  exportedAt: string;
  projectTitle: string;
  scope: ExportScope;
  asset: {
    name: string;
    bounds: AssetBounds;
    artboard: ArtboardExportMeta | null;
    objectCount: number;
    objects: Record<string, unknown>[];
    css?: string;
  };
}

export interface OscellionBundlePayload {
  format: 'oscellion';
  schema: 'oscellion.design.bundle/v3';
  version: string;
  exportedAt: string;
  projectTitle: string;
  scope: ExportScope;
  name: string;
  bounds?: AssetBounds;
  artboards?: ArtboardExportMeta[];
  objects: Record<string, unknown>[];
  background?: string;
}

export interface ParsedDesignImport {
  kind: 'full-canvas' | 'asset-objects';
  projectTitle?: string;
  canvasJson?: Record<string, unknown>;
  objects?: Record<string, unknown>[];
  scope?: ExportScope;
  name?: string;
}

export function sanitizeExportFilename(raw: string, fallback = 'design_asset'): string {
  const cleaned = (raw || '')
    .trim()
    .replace(/\.(png|svg|json|oscln|oscellion)$/i, '')
    .replace(/[^a-zA-Z0-9._-]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 80);
  return cleaned || fallback;
}

export function getExportExtension(format: ExportFormat): string {
  switch (format) {
    case 'png':
      return 'png';
    case 'svg':
      return 'svg';
    case 'json':
      return 'json';
    case 'oscellion':
      return 'oscln';
  }
}

export function getExportMimeType(format: ExportFormat): string {
  switch (format) {
    case 'png':
      return 'image/png';
    case 'svg':
      return 'image/svg+xml;charset=utf-8';
    case 'json':
    case 'oscellion':
      return 'application/json;charset=utf-8';
  }
}

/**
 * Ensures any SVG string (whether a full Fabric canvas.toSVG() or a single
 * object.toSVG() fragment) is a valid standalone SVG with xmlns, dimensions,
 * and viewBox so it renders accurately in Figma, browsers, and design tools.
 */
export function buildStandaloneSvg(
  rawSvg: string,
  width: number,
  height: number,
  options?: {
    viewBoxX?: number;
    viewBoxY?: number;
    backgroundColor?: string | null;
    title?: string;
  }
): string {
  const safeW = Math.max(1, Math.round(width));
  const safeH = Math.max(1, Math.round(height));
  const vbX = Math.round(options?.viewBoxX ?? 0);
  const vbY = Math.round(options?.viewBoxY ?? 0);
  const trimmed = (rawSvg || '').trim();

  // If already a complete <svg ...> document (e.g. from canvas.toSVG with viewBox)
  if (/^<\?xml|^<svg[\s>]/i.test(trimmed)) {
    let out = trimmed;
    if (!/xmlns=/i.test(out)) {
      out = out.replace(/<svg/i, '<svg xmlns="http://www.w3.org/2000/svg"');
    }
    if (options?.viewBoxX !== undefined || options?.viewBoxY !== undefined) {
      if (/viewBox="[^"]*"/i.test(out)) {
        out = out.replace(/viewBox="[^"]*"/i, `viewBox="${vbX} ${vbY} ${safeW} ${safeH}"`);
      } else {
        out = out.replace(/<svg/i, `<svg viewBox="${vbX} ${vbY} ${safeW} ${safeH}"`);
      }
      if (/\bwidth="[^"]*"/i.test(out)) {
        out = out.replace(/\bwidth="[^"]*"/i, `width="${safeW}"`);
      }
      if (/\bheight="[^"]*"/i.test(out)) {
        out = out.replace(/\bheight="[^"]*"/i, `height="${safeH}"`);
      }
    }
    return out;
  }

  // Otherwise wrap a Fabric object SVG fragment cleanly
  const bgRect =
    options?.backgroundColor && options.backgroundColor !== 'transparent'
      ? `  <rect x="${vbX}" y="${vbY}" width="${safeW}" height="${safeH}" fill="${options.backgroundColor}" />\n`
      : '';
  const titleTag = options?.title
    ? `  <title>${options.title.replace(/[<>&]/g, '')}</title>\n`
    : '';

  return [
    `<?xml version="1.0" encoding="UTF-8"?>`,
    `<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="${safeW}" height="${safeH}" viewBox="${vbX} ${vbY} ${safeW} ${safeH}">`,
    `${titleTag}${bgRect}  ${trimmed}`,
    `</svg>`,
  ].join('\n');
}

export function buildAssetJsonPayload(params: {
  projectTitle: string;
  scope: ExportScope;
  name: string;
  bounds: AssetBounds;
  objects: Record<string, unknown>[];
  artboard?: ArtboardExportMeta | null;
  css?: string;
  exportedAt?: string;
}): AssetJsonPayload {
  return {
    schema: 'nexgen.design.asset/v1',
    format: 'json',
    exportedAt: params.exportedAt || new Date().toISOString(),
    projectTitle: params.projectTitle || 'Untitled Design',
    scope: params.scope,
    asset: {
      name: params.name || 'Asset',
      bounds: {
        left: Math.round(params.bounds.left),
        top: Math.round(params.bounds.top),
        width: Math.max(1, Math.round(params.bounds.width)),
        height: Math.max(1, Math.round(params.bounds.height)),
      },
      artboard: params.artboard ?? null,
      objectCount: params.objects.length,
      objects: params.objects,
      ...(params.css ? { css: params.css } : {}),
    },
  };
}

export function buildOscellionBundle(params: {
  projectTitle: string;
  scope: ExportScope;
  name: string;
  fabricVersion?: string;
  objects: Record<string, unknown>[];
  bounds?: AssetBounds;
  artboards?: ArtboardExportMeta[];
  background?: string;
  exportedAt?: string;
}): OscellionBundlePayload {
  return {
    format: 'oscellion',
    schema: 'oscellion.design.bundle/v3',
    version: params.fabricVersion || '7.4.0',
    exportedAt: params.exportedAt || new Date().toISOString(),
    projectTitle: params.projectTitle || 'Untitled Design',
    scope: params.scope,
    name: params.name || params.projectTitle || 'Design',
    ...(params.bounds
      ? {
          bounds: {
            left: Math.round(params.bounds.left),
            top: Math.round(params.bounds.top),
            width: Math.max(1, Math.round(params.bounds.width)),
            height: Math.max(1, Math.round(params.bounds.height)),
          },
        }
      : {}),
    ...(params.artboards ? { artboards: params.artboards } : {}),
    ...(params.background ? { background: params.background } : {}),
    objects: params.objects,
  };
}

/**
 * Parses either a full-canvas `.oscellion` project file or an exported
 * layer/selection `.json` / `.oscellion` asset file.
 */
export function parseImportedDesignPayload(rawText: string): ParsedDesignImport {
  const parsed = JSON.parse(rawText) as Record<string, unknown>;
  if (!parsed || typeof parsed !== 'object') {
    throw new Error('Invalid JSON structure');
  }

  // Case 1: Structured NexGen JSON Asset export (`schema: nexgen.design.asset/v1`)
  if (parsed.schema === 'nexgen.design.asset/v1' && parsed.asset && typeof parsed.asset === 'object') {
    const asset = parsed.asset as Record<string, unknown>;
    const objs = Array.isArray(asset.objects) ? (asset.objects as Record<string, unknown>[]) : [];
    if (objs.length === 0) throw new Error('Asset file contains no layers');
    const hasArtboard = objs.some((o) => o && (o.isArtboard === true || o.customType === 'artboard'));
    if (hasArtboard && parsed.scope !== 'selection') {
      return {
        kind: 'full-canvas',
        projectTitle: typeof parsed.projectTitle === 'string' ? parsed.projectTitle : undefined,
        canvasJson: { version: '7.4.0', objects: objs },
        scope: parsed.scope as ExportScope,
        name: typeof asset.name === 'string' ? asset.name : undefined,
      };
    }
    return {
      kind: 'asset-objects',
      projectTitle: typeof parsed.projectTitle === 'string' ? parsed.projectTitle : undefined,
      objects: objs,
      scope: (parsed.scope as ExportScope) || 'selection',
      name: typeof asset.name === 'string' ? asset.name : undefined,
    };
  }

  // Case 2: Native `.oscellion` bundle (v3 or legacy Fabric toJSON)
  if (Array.isArray(parsed.objects)) {
    const objs = parsed.objects as Record<string, unknown>[];
    const hasArtboard = objs.some((o) => o && (o.isArtboard === true || o.customType === 'artboard'));
    if (parsed.scope === 'selection' || (!hasArtboard && objs.length > 0)) {
      return {
        kind: 'asset-objects',
        projectTitle: typeof parsed.projectTitle === 'string' ? parsed.projectTitle : undefined,
        objects: objs,
        scope: (parsed.scope as ExportScope) || 'selection',
        name: typeof parsed.name === 'string' ? parsed.name : undefined,
      };
    }
    return {
      kind: 'full-canvas',
      projectTitle: typeof parsed.projectTitle === 'string' ? parsed.projectTitle : undefined,
      canvasJson: parsed,
      scope: (parsed.scope as ExportScope) || 'project',
      name: typeof parsed.name === 'string' ? parsed.name : undefined,
    };
  }

  throw new Error('Unrecognized design asset or .oscln format');
}
