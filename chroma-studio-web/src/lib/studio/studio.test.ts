import test from 'node:test';
import assert from 'node:assert/strict';
import {
  clampOpacityPercent,
  computeAlignedBounds,
  computeAspectDimension,
  computeBevelOffsets,
  computeCornerHandlePositions,
  computeCornerRadiusFromDrag,
  computePolygonSegments,
  computePreviewFitScale,
  computeRedlineMeasurements,
  computeSmartGuides,
  computeZoomToFit,
  distributeBounds,
  generateRegularPolygonPoints,
  generateStarPoints,
  hexToRgba,
  insertMidpointVertex,
  isValidHexColor,
  normalizeHex,
  opacityToPercent,
  parseOpacityInput,
  percentToOpacity,
  rectToPolygonPoints,
  rgbaToHexAndOpacity,
  setSegmentLength,
  snapValueToGrid,
  stepOpacityPercent,
} from './math';
import { buildExportedHtmlApp, generateObjectCSS } from './cssExport';
import {
  buildAssetJsonPayload,
  buildOscellionBundle,
  buildStandaloneSvg,
  getExportExtension,
  parseImportedDesignPayload,
  sanitizeExportFilename,
} from './assetExport';
import {
  buildCustomFontFaceCss,
  getFontFormatFromFilename,
  isSupportedFontFile,
  parseFontFamilyFromFilename,
} from './customFonts';
import {
  AURORA_STYLE_PRESETS,
  CHROMA_APPLE_PRESETS,
  autoFixStopContrast,
  buildLayerBackgroundParts,
  buildLayerCss,
  buildPresetLayers,
  computeAuroraRayShimmer,
  computeAuroraWaveRibbonColors,
  computeContrastRatio,
  computeTargetRenderDimensions,
  createDefaultChromaLayer,
  evaluateAuroraWaveDisplacement,
  distributeChromaStopsEvenly,
  ensureMeshPoints,
  generateChromaHandoffCode,
  generateHarmonyStops,
  generatePromptPalette,
  hexToRgb,
  hsvToRgb,
  interpolateStopAtPosition,
  parseOscellionWorkJson,
  reverseChromaStops,
  rgbToHex,
  rgbToHsv,
  serializeChromaWorkJson,
} from './chromaEngine';
import {
  BG_01_PARAMS,
  RIBBON_INITIAL_WAVE_CLOCK,
  buildRibbonFieldCssGradient,
  buildRibbonFieldLut,
  buildRibbonGrainSvgUrl,
  buildSeededGrainTile,
  computeRibbonFieldMotion,
  computeRibbonStripeStops,
  createBg01RibbonStops,
  sampleRibbonLut,
} from './ribbonFieldEngine';
import { buildZipArchive, crc32, dataUrlToUint8Array } from './zipBuilder';
import {
  CINEMATIC_ARC_ACCENTS,
  CINEMATIC_ARC_ACCENT_LIST,
  CINEMATIC_ARC_DEFAULT_TABS,
  computeArcIndicatorTransform,
  generateCinematicArcReactCode,
  getNextArcTabIndex,
} from './cinematicArcConfig';
import {
  NEW_PROJECT_CATEGORIES,
  NEW_PROJECT_PRESETS,
  NEW_PROJECT_TEMPLATES,
  computePresetWireframeSize,
  convertDimensionToPixels,
  convertPixelsToUnit,
  filterProjectTemplates,
  resolveNewProjectBackgroundFill,
} from './newProjectConfig';
import {
  ALL_SHORTCUT_GROUPS,
  computeArrowNudge,
  filterShortcutGroups,
} from './shortcuts';
import {
  ONBOARDING_TOUR_STEPS,
  QUICK_START_STEPS,
  TOOL_GUIDE_ITEMS,
  TUTORIAL_CHAPTERS,
  filterToolGuideItems,
  getOnboardingStepByIndex,
  getTutorialChapterById,
  shouldAutoShowOnboardingTour,
} from './guideData';
import {
  APPLE_HIG_COLOR_TOKENS,
  APPLE_HIG_TYPOGRAPHY_TOKENS,
  CANVAS_THEME_PRESETS,
  auditCanvasTextContrast,
  computeAccessibleTextColor,
  computeHexContrastRatio,
  exportDesignSystemTokens,
  extractSolidHex,
  remapColorToTheme,
} from './designTokens';
import {
  computeAutoLayoutPositions,
  computeEqualizedDimensions,
  computeRepeatGridClones,
} from './autoLayout';
import {
  DEFAULT_LAYOUT_GRID_CONFIG,
  applyLayoutGridPreset,
  computeBaselineGridLines,
  computeColumnGridRects,
  computeIosSafeAreaZones,
  computeMinimapProjection,
  minimapPointToWorld,
} from './layoutGrid';
import {
  extractLayerStyleSnapshot,
  matchesSameFill,
  summarizeCopiedStyle,
} from './styleClipboard';
import {
  addVersionSnapshot,
  createVersionSnapshot,
  deleteVersionSnapshot,
  filterVersionSnapshots,
  formatSnapshotTimestamp,
  parseStoredSnapshots,
  renameVersionSnapshot,
} from './versionHistory';
import {
  HOVER_GUIDE_TOOLS,
  computeHoverGuidePosition,
  computeTourProgress,
  getHoverGuideTool,
} from './hoverGuideTour';
import {
  PWA_APP_CONFIG,
  buildWebAppManifest,
  computeOfflineWorkspaceSummary,
  formatLastSavedLabel,
  validateManifestCompliance,
} from './pwaConfig';

test('hex normalization, validation, and rgba conversion', () => {
  assert.equal(normalizeHex('007aff'), '#007aff');
  assert.equal(normalizeHex('  #1D1D1F '), '#1D1D1F');
  assert.equal(isValidHexColor('#007AFF'), true);
  assert.equal(isValidHexColor('#123'), false);
  assert.equal(hexToRgba('#007AFF', 50), 'rgba(0,122,255,0.5)');
  assert.deepEqual(rgbaToHexAndOpacity('rgba(0, 122, 255, 0.25)'), {
    hex: '#007aff',
    opacity: 25,
  });
});

test('8pt grid snapping rounds to nearest step', () => {
  assert.equal(snapValueToGrid(11, 8), 8);
  assert.equal(snapValueToGrid(13, 8), 16);
  assert.equal(snapValueToGrid(-5, 8), -8);
});

test('aspect ratio dimension lock calculates proportional width and height', () => {
  assert.deepEqual(computeAspectDimension('width', 200, 100, 50, true), {
    width: 200,
    height: 100,
  });
  assert.deepEqual(computeAspectDimension('height', 100, 100, 50, true), {
    width: 200,
    height: 100,
  });
  assert.deepEqual(computeAspectDimension('width', 200, 100, 50, false), {
    width: 200,
    height: 50,
  });
});

test('star, regular polygon, and rect-to-polygon vertex math', () => {
  const star = generateStarPoints(5, 50, 0.5);
  assert.equal(star.length, 10);
  assert.equal(star[0].x, 0);
  assert.equal(star[0].y, -50);

  const hex = generateRegularPolygonPoints(6, 40);
  assert.equal(hex.length, 6);

  const quad = rectToPolygonPoints(120, 80);
  assert.deepEqual(quad, [
    { x: 0, y: 0 },
    { x: 120, y: 0 },
    { x: 120, y: 80 },
    { x: 0, y: 80 },
  ]);
});

test('vector segment lengths, resizing a single line, and midpoint insertion', () => {
  const quad = rectToPolygonPoints(100, 50);
  const segs = computePolygonSegments(quad, true);
  assert.equal(segs.length, 4);
  assert.equal(segs[0].length, 100);
  assert.equal(segs[0].angleDeg, 0);
  assert.equal(segs[1].length, 50);
  assert.equal(segs[1].angleDeg, 90);

  const extended = setSegmentLength(quad, 0, 140);
  assert.equal(extended[1].x, 140);
  assert.equal(extended[1].y, 0);

  const subdivided = insertMidpointVertex(quad, 0);
  assert.equal(subdivided.length, 5);
  assert.deepEqual(subdivided[1], { x: 50, y: 0 });
});

test('bevel offset math computes opposite highlight and depth vectors', () => {
  const b = computeBevelOffsets(4, 135);
  assert.equal(b.hx, -b.sx);
  assert.equal(b.hy, -b.sy);
  assert.ok(Math.abs(Math.hypot(b.hx, b.hy) - 4) < 0.05);
});

test('smart alignment guides snap edges and centers within tolerance', () => {
  const active = { left: 102, top: 48, width: 100, height: 40 };
  const sibling = { left: 100, top: 120, width: 100, height: 40 };
  const result = computeSmartGuides(active, [sibling], 5);
  assert.equal(result.dx, -2);
  assert.equal(result.guides.some((g) => g.type === 'v' && g.coord === 100), true);
});

test('redline measurements compute container padding and external gaps', () => {
  const container = { left: 0, top: 0, width: 393, height: 852 };
  const child = { left: 20, top: 64, width: 353, height: 44 };
  const inside = computeRedlineMeasurements(child, container, true);
  assert.equal(inside.length, 4);
  assert.equal(inside.some((s) => s.distance === 64), true);
  assert.equal(inside.some((s) => s.distance === 20), true);
});

test('zoom to fit centers multiple artboards in viewport', () => {
  const fit = computeZoomToFit(
    [
      { left: 0, top: 0, width: 393, height: 852 },
      { left: 493, top: 0, width: 393, height: 852 },
    ],
    1440,
    900,
    120
  );
  assert.ok(fit);
  assert.ok(fit.zoom > 0.5 && fit.zoom <= 1.5);
});

test('distributeBounds spaces 3+ objects evenly', () => {
  const res = distributeBounds(
    [
      { id: 'a', left: 0, top: 0, width: 40, height: 40 },
      { id: 'b', left: 55, top: 0, width: 40, height: 40 },
      { id: 'c', left: 200, top: 0, width: 40, height: 40 },
    ],
    'horizontal'
  );
  assert.equal(res.a, 0);
  assert.equal(res.b, 100);
  assert.equal(res.c, 200);
});

test('generateObjectCSS emits outer shadow, inset shadow, bevel, and per-side borders', () => {
  const css = generateObjectCSS({
    name: 'Beveled Card',
    type: 'rect',
    left: 24,
    top: 120,
    width: 345,
    height: 120,
    fill: '#1C1C1E',
    stroke: '#007AFF',
    independentBorders: true,
    borderSides: { top: 2, right: 0, bottom: 1, left: 0 },
    independentCorners: true,
    cornerRadii: { tl: 16, tr: 16, br: 8, bl: 8 },
    shadow: { offsetX: 0, offsetY: 8, blur: 20, color: 'rgba(0,0,0,0.25)' },
    insetShadow: { offsetX: 0, offsetY: 2, blur: 6, color: 'rgba(0,0,0,0.4)' },
    bevel: { size: 2, angle: 135, strength: 60, highlightColor: '#FFFFFF', shadowColor: '#000000' },
  });
  assert.match(css, /border-top: 2px solid #007AFF;/);
  assert.match(css, /border-bottom: 1px solid #007AFF;/);
  assert.match(css, /border-radius: 16px 16px 8px 8px;/);
  assert.match(css, /inset 0px 2px 6px rgba\(0,0,0,0\.4\)/);
  assert.match(css, /rgba\(255,255,255,0\.6\)/);
});

test('buildExportedHtmlApp creates interactive standalone document with hotspots', () => {
  const html = buildExportedHtmlApp(
    [
      {
        id: 'artboard_1',
        name: 'Home',
        width: 393,
        height: 852,
        fill: '#ffffff',
        dataUrl: 'data:image/png;base64,AAA',
        hotspots: [
          {
            left: 20,
            top: 700,
            width: 353,
            height: 50,
            targetId: 'artboard_2',
            transition: 'slide-left',
            label: 'Continue',
          },
        ],
      },
    ],
    'My iOS App'
  );
  assert.match(html, /<title>My iOS App<\/title>/);
  assert.match(html, /navigateTo\('artboard_2','slide-left'\)/);
});

test('sanitizeExportFilename and getExportExtension normalize asset names safely', () => {
  assert.equal(sanitizeExportFilename('  Hero Card (Final).png  '), 'Hero_Card_Final');
  assert.equal(sanitizeExportFilename('my-design.oscln'), 'my-design');
  assert.equal(sanitizeExportFilename('my-design.oscellion'), 'my-design');
  assert.equal(sanitizeExportFilename('///', 'fallback_layer'), 'fallback_layer');
  assert.equal(getExportExtension('png'), 'png');
  assert.equal(getExportExtension('svg'), 'svg');
  assert.equal(getExportExtension('json'), 'json');
  assert.equal(getExportExtension('oscellion'), 'oscln');
});

test('buildStandaloneSvg wraps fragments with valid xmlns and viewBox', () => {
  const fragment = '<g transform="matrix(1 0 0 1 60 40)"><rect x="-40" y="-20" width="80" height="40" fill="#007AFF"/></g>';
  const svg = buildStandaloneSvg(fragment, 80, 40, {
    viewBoxX: 20,
    viewBoxY: 20,
    title: 'Primary Button',
  });
  assert.match(svg, /xmlns="http:\/\/www\.w3\.org\/2000\/svg"/);
  assert.match(svg, /width="80" height="40" viewBox="20 20 80 40"/);
  assert.match(svg, /<title>Primary Button<\/title>/);
  assert.match(svg, /fill="#007AFF"/);
});

test('buildAssetJsonPayload and buildOscellionBundle round-trip through parseImportedDesignPayload', () => {
  const selectionJson = buildAssetJsonPayload({
    projectTitle: 'Focus Studio',
    scope: 'selection',
    name: 'CTA Button',
    bounds: { left: 20, top: 700, width: 353, height: 52 },
    objects: [{ type: 'Rect', name: 'CTA Button', fill: '#007AFF' }],
    css: 'background: #007AFF;',
  });
  assert.equal(selectionJson.schema, 'nexgen.design.asset/v1');
  assert.equal(selectionJson.asset.objectCount, 1);
  assert.equal(selectionJson.asset.css, 'background: #007AFF;');

  const parsedAsset = parseImportedDesignPayload(JSON.stringify(selectionJson));
  assert.equal(parsedAsset.kind, 'asset-objects');
  assert.equal(parsedAsset.objects?.length, 1);

  const frameBundle = buildOscellionBundle({
    projectTitle: 'Focus Studio',
    scope: 'frame',
    name: 'Home',
    objects: [
      { type: 'Rect', isArtboard: true, name: 'Home', width: 393, height: 852 },
      { type: 'IText', name: 'Title', text: 'Hello' },
    ],
    artboards: [{ id: 'artboard_1', name: 'Home', width: 393, height: 852, fill: '#1C1C1E', rx: 36 }],
  });
  assert.equal(frameBundle.format, 'oscellion');
  assert.equal(frameBundle.scope, 'frame');

  const parsedFrame = parseImportedDesignPayload(JSON.stringify(frameBundle));
  assert.equal(parsedFrame.kind, 'full-canvas');
  assert.equal(parsedFrame.projectTitle, 'Focus Studio');

  const selectionBundle = buildOscellionBundle({
    projectTitle: 'Focus Studio',
    scope: 'selection',
    name: 'Pill Badge',
    objects: [{ type: 'Rect', name: 'Pill Badge', rx: 24 }],
  });
  const parsedSelectionBundle = parseImportedDesignPayload(JSON.stringify(selectionBundle));
  assert.equal(parsedSelectionBundle.kind, 'asset-objects');
  assert.equal(parsedSelectionBundle.objects?.length, 1);
});

test('computeAlignedBounds aligns multi-selection to shared bounds and single item to container frame', () => {
  const frame = { left: 0, top: 0, width: 400, height: 800 };

  // Single item aligns to Screen Frame
  const singleCenter = computeAlignedBounds(
    [{ id: 'a', left: 20, top: 40, width: 100, height: 50 }],
    'center',
    frame,
    'auto'
  );
  assert.deepEqual(singleCenter.a, { dx: 130, dy: 0 });

  const singleBottom = computeAlignedBounds(
    [{ id: 'a', left: 20, top: 40, width: 100, height: 50 }],
    'bottom',
    frame,
    'auto'
  );
  assert.deepEqual(singleBottom.a, { dx: 0, dy: 710 });

  // Multi-selection aligns to each other (shared selection box) in auto mode
  const multiItems = [
    { id: 'a', left: 50, top: 100, width: 40, height: 40 },
    { id: 'b', left: 170, top: 200, width: 80, height: 60 },
  ];
  const alignLeft = computeAlignedBounds(multiItems, 'left', frame, 'auto');
  assert.deepEqual(alignLeft.a, { dx: 0, dy: 0 });
  assert.deepEqual(alignLeft.b, { dx: -120, dy: 0 });

  const alignCenter = computeAlignedBounds(multiItems, 'center', frame, 'auto');
  // Shared box: left=50, right=250 -> centerX=150
  // a: center 70 -> target left 130 -> dx=+80
  // b: center 210 -> target left 110 -> dx=-60
  assert.deepEqual(alignCenter.a, { dx: 80, dy: 0 });
  assert.deepEqual(alignCenter.b, { dx: -60, dy: 0 });

  // Explicit 'frame' target aligns multi-selection elements directly to frame right edge
  const alignFrameRight = computeAlignedBounds(multiItems, 'right', frame, 'frame');
  assert.deepEqual(alignFrameRight.a, { dx: 310, dy: 0 });
  assert.deepEqual(alignFrameRight.b, { dx: 150, dy: 0 });
});

test('corner radius handle placement and drag calculations clamp cleanly for all 4 corners', () => {
  const box = { left: 100, top: 200, width: 200, height: 100 };
  const handles = computeCornerHandlePositions(box, { tl: 16, tr: 0, br: 32, bl: 10 }, 1);
  assert.equal(Object.keys(handles).length, 4);

  assert.ok(handles.tl.x > box.left && handles.tl.y > box.top);
  assert.ok(handles.tr.x < box.left + box.width && handles.tr.y > box.top);
  assert.ok(handles.br.x < box.left + box.width && handles.br.y < box.top + box.height);
  assert.ok(handles.bl.x > box.left && handles.bl.y < box.top + box.height);
  // Larger radius moves handle further inward than smaller radius
  assert.ok(box.left + box.width - handles.br.x > handles.tl.x - box.left);

  // Drag TL inward by 24px diagonally -> radius = 24
  assert.equal(computeCornerRadiusFromDrag(box, 'tl', { x: 124, y: 224 }), 24);
  // Drag TL past max (min(200,100)/2 = 50) -> clamped to 50
  assert.equal(computeCornerRadiusFromDrag(box, 'tl', { x: 180, y: 280 }), 50);
  // Drag TL right at outer corner -> snaps to 0
  assert.equal(computeCornerRadiusFromDrag(box, 'tl', { x: 101, y: 201 }), 0);
  // Drag BR inward by 20px -> radius = 20
  assert.equal(computeCornerRadiusFromDrag(box, 'br', { x: 280, y: 280 }), 20);
  // Drag TR inward by 18px -> radius = 18
  assert.equal(computeCornerRadiusFromDrag(box, 'tr', { x: 282, y: 218 }), 18);
  // Drag BL inward by 14px -> radius = 14
  assert.equal(computeCornerRadiusFromDrag(box, 'bl', { x: 114, y: 286 }), 14);
});

test('custom font helpers validate .otf/.ttf files, sanitize family names, and build @font-face CSS', () => {
  assert.equal(isSupportedFontFile('SF-Pro-Rounded.otf'), true);
  assert.equal(isSupportedFontFile('Inter_Bold.TTF'), true);
  assert.equal(isSupportedFontFile('custom.woff2'), true);
  assert.equal(isSupportedFontFile('notes.txt'), false);

  assert.equal(getFontFormatFromFilename('Display.otf'), 'opentype');
  assert.equal(getFontFormatFromFilename('Body.ttf'), 'truetype');

  assert.equal(parseFontFamilyFromFilename('Space_Grotesk-Bold.otf'), 'Space Grotesk Bold');
  assert.equal(
    parseFontFamilyFromFilename('Space_Grotesk-Bold.otf', ['Space Grotesk Bold']),
    'Space Grotesk Bold 2'
  );

  const css = buildCustomFontFaceCss([
    {
      id: 'font_1',
      family: 'Oscellion Sans',
      fileName: 'OscellionSans.otf',
      format: 'opentype',
      dataUrl: 'data:font/otf;base64,AAAA',
    },
  ]);
  assert.match(css, /font-family: 'Oscellion Sans';/);
  assert.match(css, /format\('opentype'\)/);
});

test('generateObjectCSS emits real layer blur and backdrop blur rules', () => {
  const css = generateObjectCSS({
    name: 'Frosted Card',
    type: 'rect',
    left: 16,
    top: 16,
    width: 240,
    height: 120,
    fill: 'rgba(255,255,255,0.65)',
    backdropBlur: 24,
    layerBlur: 6,
  });
  assert.match(css, /backdrop-filter: blur\(24px\);/);
  assert.match(css, /filter: blur\(6px\);/);
});

test('chromaEngine HSV/RGB/Hex conversion, WCAG contrast auto-fix, harmony, and 14-platform handoff work reliably', () => {
  const rgb = hexToRgb('#007AFF');
  assert.deepEqual(rgb, [0, 122, 255]);
  const [h, s, v] = rgbToHsv(rgb[0], rgb[1], rgb[2]);
  const back = hsvToRgb(h, s, v);
  assert.ok(Math.abs(back[0] - 0) <= 2 && Math.abs(back[1] - 122) <= 2 && Math.abs(back[2] - 255) <= 2);
  assert.equal(rgbToHex(0, 122, 255).toUpperCase().replace(/^#/, ''), '007AFF');

  const highContrast = computeContrastRatio([255, 255, 255], [5, 5, 5]);
  assert.ok(highContrast >= 15);

  const lowStop = { r: 24, g: 24, b: 28, a: 1, pos: 0 };
  const fixed = autoFixStopContrast(lowStop, [5, 5, 5], 4.5);
  assert.ok(computeContrastRatio([fixed.r, fixed.g, fixed.b], [5, 5, 5]) >= 4.5);

  const harmony = generateHarmonyStops({ r: 0, g: 122, b: 255, a: 1, pos: 0 }, 'triadic');
  assert.equal(harmony.length, 3);

  const promptPreset = generatePromptPalette('sunset ocean neon');
  assert.ok(promptPreset.colors.length >= 2);

  const layers = buildPresetLayers(CHROMA_APPLE_PRESETS[0]);
  assert.ok(layers.length >= 1);
  const css = buildLayerCss(layers[0], true);
  assert.ok(css.includes('gradient('));

  const tailwindCode = generateChromaHandoffCode(
    'tailwind',
    layers,
    { status: 'stopped', style: 'drift', speed: 50, intensity: 50 },
    { fx: 'none', fxIntensity: 50, textBg: '#FFFFFF' }
  );
  assert.match(tailwindCode, /class=/);

  const swiftCode = generateChromaHandoffCode(
    'swiftui',
    layers,
    { status: 'stopped', style: 'drift', speed: 50, intensity: 50 },
    { fx: 'none', fxIntensity: 50, textBg: '#FFFFFF' }
  );
  assert.match(swiftCode, /Gradient/);
});

test('shortcuts catalog covers all 11 canvas tools, scope filtering, and arrow nudging', () => {
  const handMatches = filterShortcutGroups(ALL_SHORTCUT_GROUPS, 'Hand Tool', 'design');
  assert.ok(handMatches.length >= 1);

  const penMatches = filterShortcutGroups(ALL_SHORTCUT_GROUPS, 'Vector Pen', 'design');
  assert.ok(penMatches.length >= 1);

  const chromaOnly = filterShortcutGroups(ALL_SHORTCUT_GROUPS, '', 'chroma');
  assert.ok(chromaOnly.every((g) => g.scope === 'chroma'));

  assert.deepEqual(computeArrowNudge('ArrowRight', false), { dx: 1, dy: 0 });
  assert.deepEqual(computeArrowNudge('ArrowDown', true), { dx: 0, dy: 10 });
  assert.deepEqual(computeArrowNudge('ArrowLeft', true), { dx: -10, dy: 0 });
  assert.equal(computeArrowNudge('KeyA', false), null);
});

test('guideData exposes all 11 canvas tools, tutorial chapters, and filter helper', () => {
  assert.equal(TOOL_GUIDE_ITEMS.length, 11);
  assert.equal(QUICK_START_STEPS.length, 4);
  assert.equal(TUTORIAL_CHAPTERS.length, 4);

  const filtered = filterToolGuideItems(TOOL_GUIDE_ITEMS, 'Color Eyedropper');
  assert.equal(filtered.length, 1);
  assert.equal(filtered[0].shortcut, 'D');

  const ch = getTutorialChapterById('chroma-studio');
  assert.equal(ch.demoId, 'chroma');
  assert.equal(getTutorialChapterById('unknown-id').id, TUTORIAL_CHAPTERS[0].id);
});

test('buildLayerBackgroundParts separates backgroundImage and backgroundColor cleanly without React shorthand style conflict', () => {
  const linearPreset = CHROMA_APPLE_PRESETS.find((p) => p.type === 'linear')!;
  const linearLayers = buildPresetLayers(linearPreset);
  const linearParts = buildLayerBackgroundParts(linearLayers[0]);
  assert.ok(linearParts.backgroundImage.startsWith('linear-gradient('));
  assert.equal(linearParts.backgroundColor, undefined);

  const blobPreset = CHROMA_APPLE_PRESETS.find((p) => p.type === 'blob')!;
  const blobLayers = buildPresetLayers(blobPreset);
  const blobParts = buildLayerBackgroundParts(blobLayers[0]);
  assert.ok(blobParts.backgroundImage.includes('radial-gradient('));
  assert.ok(!blobParts.backgroundImage.trim().endsWith('rgba(216,49,91,1)'));
  assert.equal(blobParts.backgroundColor, 'rgba(216,49,91,1)');
});

test('computePreviewFitScale scales prototype preview across mobile and desktop viewports for fit, fill, and actual modes', () => {
  const mobileFit = computePreviewFitScale({
    screenWidth: 393,
    screenHeight: 852,
    viewportWidth: 390,
    viewportHeight: 844,
    mode: 'fit',
    showFrame: true,
  });
  assert.ok(mobileFit.scale > 0.65 && mobileFit.scale <= 1);
  assert.ok(mobileFit.displayWidth <= 360);

  const mobileFill = computePreviewFitScale({
    screenWidth: 393,
    screenHeight: 852,
    viewportWidth: 390,
    viewportHeight: 844,
    mode: 'fill',
    showFrame: true,
  });
  assert.ok(mobileFill.displayWidth > mobileFit.displayWidth);

  const actualMode = computePreviewFitScale({
    screenWidth: 393,
    screenHeight: 852,
    viewportWidth: 390,
    viewportHeight: 844,
    mode: 'actual',
    zoomMultiplier: 1,
  });
  assert.equal(actualMode.scale, 1);
  assert.equal(actualMode.displayWidth, 393);
  assert.equal(actualMode.displayHeight, 852);
});

test('ONBOARDING_TOUR_STEPS and onboarding visibility helpers cover vector drawer, layer panel, blur effects, and preview/export', () => {
  assert.equal(ONBOARDING_TOUR_STEPS.length, 4);
  assert.deepEqual(
    ONBOARDING_TOUR_STEPS.map((s) => s.id),
    ['vector-drawer', 'layer-panel', 'blur-effects', 'preview-export']
  );
  assert.equal(getOnboardingStepByIndex(0).id, 'vector-drawer');
  assert.equal(getOnboardingStepByIndex(99).id, 'preview-export');

  assert.equal(shouldAutoShowOnboardingTour({ hasSeenTour: false, searchQuery: '' }), true);
  assert.equal(shouldAutoShowOnboardingTour({ hasSeenTour: true, searchQuery: '' }), false);
  assert.equal(shouldAutoShowOnboardingTour({ hasSeenTour: true, searchQuery: '?tour=1' }), true);
  assert.equal(shouldAutoShowOnboardingTour({ hasSeenTour: false, searchQuery: '?autostart=1' }), false);
});

test('Chroma Studio stop interpolation, reverse/distribute helpers, 5 harmony modes, 2D mesh points, and repeating gradients work accurately', () => {
  const stops = [
    { r: 0, g: 100, b: 200, a: 1, pos: 0 },
    { r: 200, g: 200, b: 100, a: 0.5, pos: 100 },
  ];
  const mid = interpolateStopAtPosition(stops, 50);
  assert.equal(mid.pos, 50);
  assert.equal(mid.r, 100);
  assert.equal(mid.g, 150);
  assert.equal(mid.b, 150);
  assert.equal(mid.a, 0.75);

  const reversed = reverseChromaStops(stops);
  assert.equal(reversed[0].pos, 0);
  assert.equal(reversed[0].r, 200);
  assert.equal(reversed[1].pos, 100);
  assert.equal(reversed[1].r, 0);

  const uneven = [
    { r: 10, g: 10, b: 10, a: 1, pos: 5 },
    { r: 50, g: 50, b: 50, a: 1, pos: 18 },
    { r: 200, g: 200, b: 200, a: 1, pos: 92 },
  ];
  const distributed = distributeChromaStopsEvenly(uneven);
  assert.deepEqual(distributed.map((s) => s.pos), [0, 50, 100]);

  for (const mode of ['analogous', 'triadic', 'complementary', 'split-complementary', 'monochromatic'] as const) {
    const hStops = generateHarmonyStops(stops[0], mode);
    assert.equal(hStops.length, 3);
    assert.deepEqual(hStops.map((s) => s.pos), [0, 50, 100]);
  }

  const pts = ensureMeshPoints(3, 3);
  assert.equal(pts.length, 9);
  assert.deepEqual(pts[0], { x: 0, y: 0 });
  assert.deepEqual(pts[4], { x: 50, y: 50 });
  assert.deepEqual(pts[8], { x: 100, y: 100 });

  const repLayer = createDefaultChromaLayer({
    type: 'linear',
    settings: {
      ...createDefaultChromaLayer().settings,
      repeat: true,
      repeatSize: 25,
    },
  });
  const repCss = buildLayerCss(repLayer);
  assert.ok(repCss.startsWith('repeating-linear-gradient('));
  assert.ok(repCss.includes('25%'));

  const portraitDims = computeTargetRenderDimensions(393, 852, 1200);
  assert.equal(portraitDims.height, 1200);
  assert.ok(portraitDims.width > 540 && portraitDims.width < 565);
});

test('zipBuilder creates valid multi-file PKZIP archives with IEEE CRC-32 checksums', () => {
  const sample = new TextEncoder().encode('123456789');
  assert.equal(crc32(sample), 0xcbf43926);

  const archive = buildZipArchive([
    { name: 'gradient.css', data: 'background: linear-gradient(135deg, #007AFF, #AF52DE);' },
    { name: 'gradient.svg', data: '<svg xmlns="http://www.w3.org/2000/svg"></svg>' },
    { name: 'assets/preview.bin', data: new Uint8Array([1, 2, 3, 4]) },
  ]);

  // Local file header signature PK\x03\x04 at offset 0
  assert.equal(archive[0], 0x50);
  assert.equal(archive[1], 0x4b);
  assert.equal(archive[2], 0x03);
  assert.equal(archive[3], 0x04);

  // End of central directory signature PK\x05\x06 near the end
  let eocdIndex = -1;
  for (let i = archive.length - 22; i >= 0; i--) {
    if (
      archive[i] === 0x50 &&
      archive[i + 1] === 0x4b &&
      archive[i + 2] === 0x05 &&
      archive[i + 3] === 0x06
    ) {
      eocdIndex = i;
      break;
    }
  }
  assert.ok(eocdIndex > 0, 'Expected EOCD signature in ZIP archive');
  const view = new DataView(archive.buffer, archive.byteOffset, archive.byteLength);
  assert.equal(view.getUint16(eocdIndex + 8, true), 3, 'Expected 3 entries in central directory');

  const decoded = dataUrlToUint8Array('data:text/plain;base64,SGVsbG8=');
  assert.equal(new TextDecoder().decode(decoded), 'Hello');
});

test('Chroma Studio 15-platform ExportEngine supports SVG, SwiftUI iOS 18 MeshGradient, Compose AGSL RuntimeShader, Flutter, and RN shapes', () => {
  const meshLayer = createDefaultChromaLayer({
    type: 'mesh',
    name: 'Mesh Base',
  });
  const auroraLayer = createDefaultChromaLayer({
    type: 'aurora',
    name: 'Aurora Glow',
    blendMode: 'screen',
  });
  const liquidLayer = createDefaultChromaLayer({
    type: 'liquid',
    name: 'Liquid Blob',
  });

  // 1. SVG with text mask & liquid gooey filter
  const svgCode = generateChromaHandoffCode('svg', [liquidLayer], undefined, true, {
    shape: 'text',
    textContent: 'OSCELLION',
  });
  assert.ok(svgCode.includes('<svg xmlns="http://www.w3.org/2000/svg"'));
  assert.ok(svgCode.includes('feColorMatrix'));
  assert.ok(svgCode.includes('>OSCELLION</text>'));

  // 2. SwiftUI iOS 18 MeshGradient + circle & text shapes
  const swiftMeshCircle = generateChromaHandoffCode('swiftui', [meshLayer, auroraLayer], undefined, true, {
    shape: 'circle',
  });
  assert.ok(swiftMeshCircle.includes('@available(iOS 18.0'));
  assert.ok(swiftMeshCircle.includes('MeshGradient'));
  assert.ok(swiftMeshCircle.includes('SIMD2<Float>'));
  assert.ok(swiftMeshCircle.includes('.blendMode(.screen)'));
  assert.ok(swiftMeshCircle.includes('.clipShape(Circle())'));

  const swiftText = generateChromaHandoffCode('swiftui', [meshLayer], undefined, true, {
    shape: 'text',
    textContent: 'Chroma',
  });
  assert.ok(swiftText.includes('.mask(Text("Chroma")'));

  // 3. Jetpack Compose AGSL RuntimeShader + rounded clip
  const composeCode = generateChromaHandoffCode('compose', [auroraLayer], undefined, true, {
    shape: 'rounded',
  });
  assert.ok(composeCode.includes('RuntimeShader'));
  assert.ok(composeCode.includes('CHROMA_AGSL'));
  assert.ok(composeCode.includes('RoundedCornerShape(24.dp)'));

  // 4. Flutter ClipOval and ShaderMask
  const flutterCircle = generateChromaHandoffCode('flutter', [meshLayer], undefined, true, {
    shape: 'circle',
  });
  assert.ok(flutterCircle.includes('ClipOval'));
  const flutterText = generateChromaHandoffCode('flutter', [meshLayer], undefined, true, {
    shape: 'text',
    textContent: 'Studio',
  });
  assert.ok(flutterText.includes('ShaderMask'));
  assert.ok(flutterText.includes("'Studio'"));

  // 5. React Native MaskedView & HTML5 Canvas JS
  const rnText = generateChromaHandoffCode('rn', [meshLayer], undefined, true, {
    shape: 'text',
    textContent: 'NexGen',
  });
  assert.ok(rnText.includes('MaskedView'));
  assert.ok(rnText.includes('>NexGen</Text>'));

  const canvasJs = generateChromaHandoffCode('canvas', [meshLayer, auroraLayer], undefined, true, {
    shape: 'circle',
  });
  assert.ok(canvasJs.includes('createRadialGradient'));
  assert.ok(canvasJs.includes('globalCompositeOperation'));
});

test('Oscellion Pro Magic preset and Android/Chroma JSON work serialization round-trip cleanly', () => {
  const proMagic = CHROMA_APPLE_PRESETS.find((p) => p.name === 'Oscellion Pro Magic');
  assert.ok(proMagic, 'Oscellion Pro Magic preset should exist');
  const magicLayers = buildPresetLayers(proMagic);
  assert.equal(magicLayers.length, 2);
  assert.equal(magicLayers[0].type, 'radial');
  assert.equal(magicLayers[0].blendMode, 'overlay');
  assert.equal(magicLayers[1].type, 'aurora');

  const auroraHero = CHROMA_APPLE_PRESETS.find((p) => p.name === 'Oscellion Aurora Hero');
  assert.ok(auroraHero, 'Oscellion Aurora Hero preset should exist');
  const heroLayers = buildPresetLayers(auroraHero);
  assert.ok(heroLayers.length >= 1);

  // Round-trip standard Chroma Studio JSON
  const serialized = serializeChromaWorkJson('Aurora Draft', magicLayers, 'rounded');
  const parsed = parseOscellionWorkJson(serialized);
  assert.ok(parsed);
  assert.equal(parsed.name, 'Aurora Draft');
  assert.equal(parsed.shape, 'rounded');
  assert.equal(parsed.layers.length, 2);

  // Parse Android ChromaWork / GradientLayer JSON with signed ARGB integers and layersJson string
  const androidPayload = JSON.stringify({
    name: 'Android Export',
    layersJson: JSON.stringify([
      {
        name: 'Primary Glow',
        type: 'AURORA',
        opacity: 0.9,
        blendMode: 'SCREEN',
        stops: [
          { color: -16745729, position: 0 }, // 0xFF007AFF
          { color: -5287202, position: 1 },  // 0xFFAF52DE
        ],
      },
    ]),
  });
  const parsedAndroid = parseOscellionWorkJson(androidPayload);
  assert.ok(parsedAndroid);
  assert.equal(parsedAndroid.name, 'Android Export');
  assert.equal(parsedAndroid.layers.length, 1);
  assert.equal(parsedAndroid.layers[0].type, 'aurora');
  assert.equal(parsedAndroid.layers[0].blendMode, 'screen');
  assert.equal(parsedAndroid.layers[0].stops.length, 2);
  assert.equal(parsedAndroid.layers[0].stops[0].pos, 0);
  assert.equal(parsedAndroid.layers[0].stops[1].pos, 100);
});

test('cinematicArcConfig computes indicator alignment, keyboard navigation, palettes, and React code', () => {
  assert.equal(CINEMATIC_ARC_DEFAULT_TABS.length, 5);
  assert.equal(CINEMATIC_ARC_ACCENT_LIST.length, 5);
  assert.equal(CINEMATIC_ARC_ACCENTS.blue.mainStops.length, 5);
  assert.equal(CINEMATIC_ARC_ACCENTS.violet.swatch, '#7C3AED');

  // Indicator centering math: tab center = (100 - 20) + 80/2 = 120; rigX = 120 - 140/2 = 50
  assert.equal(computeArcIndicatorTransform(100, 80, 20, 140), 50);

  // Keyboard wrap-around & Home/End
  assert.equal(getNextArcTabIndex(0, 'ArrowRight', 5), 1);
  assert.equal(getNextArcTabIndex(4, 'ArrowRight', 5), 0);
  assert.equal(getNextArcTabIndex(0, 'ArrowLeft', 5), 4);
  assert.equal(getNextArcTabIndex(3, 'Home', 5), 0);
  assert.equal(getNextArcTabIndex(1, 'End', 5), 4);
  assert.equal(getNextArcTabIndex(2, 'Enter', 5), null);

  const snippet = generateCinematicArcReactCode({
    accent: 'violet',
    surface: 'dark',
    showLabels: true,
    showBadges: true,
    glowIntensity: 1.15,
    activeIndex: 3,
  });
  assert.ok(snippet.includes('CinematicArcTabBar'));
  assert.ok(snippet.includes('accent="violet"'));
  assert.ok(snippet.includes('showLabels={true}'));
  assert.ok(snippet.includes('useState(3)'));
});

test('volumetric Aurora engine interpolates waves beyond stop count and builds atmospheric CSS & Canvas JS', () => {
  const auroraLayer = createDefaultChromaLayer({
    type: 'aurora',
    name: 'Volumetric Aurora',
    stops: [
      { r: 87, g: 199, b: 255, a: 1, pos: 0 },
      { r: 123, g: 44, b: 191, a: 1, pos: 50 },
      { r: 49, g: 76, b: 235, a: 1, pos: 100 },
    ],
  });
  auroraLayer.settings.waves = 6;

  // Should produce 6 distinct interpolated curtain stops instead of clamping to stops.length (3)
  const ribbons = computeAuroraWaveRibbonColors(auroraLayer.stops, 6, 0);
  assert.equal(ribbons.length, 6);
  assert.equal(ribbons[0].r, 87);
  assert.equal(ribbons[5].r, 49);

  // Hue shift rotates ribbon colors smoothly
  const shifted = computeAuroraWaveRibbonColors(auroraLayer.stops, 4, 0.33);
  assert.equal(shifted.length, 4);
  assert.notEqual(shifted[0].r, ribbons[0].r);

  // CSS output renders layered atmospheric radial plumes + linear sky wash for Text & CSS handoff
  const auroraCss = buildLayerCss(auroraLayer, false);
  assert.ok(auroraCss.includes('radial-gradient(ellipse'));
  assert.ok(auroraCss.includes('linear-gradient('));

  // Canvas JS handoff uses smooth Gaussian blur ribbons
  const canvasCode = generateChromaHandoffCode('canvas', [auroraLayer], undefined, true);
  assert.ok(canvasCode.includes('ctx.filter ='));
  assert.ok(canvasCode.includes('const nW0 = 6;'));
});

test('newProjectConfig covers all 7 preset categories, unit/DPI conversions, wireframes, and template filters', () => {
  assert.equal(NEW_PROJECT_CATEGORIES.length, 7);
  for (const cat of NEW_PROJECT_CATEGORIES) {
    const count = NEW_PROJECT_PRESETS.filter((p) => p.category === cat.id).length;
    assert.ok(count >= 6, `Category ${cat.id} should have at least 6 presets`);
  }

  // Exact reference Social presets
  const yt = NEW_PROJECT_PRESETS.find((p) => p.id === 'youtube-thumbnail');
  assert.ok(yt);
  assert.equal(yt.width, 1280);
  assert.equal(yt.height, 720);
  const fb = NEW_PROJECT_PRESETS.find((p) => p.id === 'fb-page-cover');
  assert.ok(fb);
  assert.equal(fb.width, 1640);
  assert.equal(fb.height, 664);

  // Unit & DPI conversion math
  assert.equal(convertDimensionToPixels(10, 'in', 300, 'ppi'), 3000);
  assert.equal(convertPixelsToUnit(3000, 'in', 300, 'ppi'), 10);
  assert.equal(convertDimensionToPixels(25.4, 'mm', 300, 'ppi'), 300);

  // Wireframe proportional aspect box stays within bounds
  const wideBox = computePresetWireframeSize(1640, 664, 64, 46);
  assert.ok(wideBox.w > wideBox.h && wideBox.w <= 64 && wideBox.h <= 46);
  const tallBox = computePresetWireframeSize(1080, 1920, 64, 46);
  assert.ok(tallBox.h > tallBox.w && tallBox.w <= 64 && tallBox.h <= 46);

  // Template filtering & background resolution
  const ytFiltered = filterProjectTemplates(NEW_PROJECT_TEMPLATES, {
    withSymbols: true,
    withPhoto: true,
    keywords: 'youtube',
  });
  assert.ok(ytFiltered.length >= 1);
  assert.equal(resolveNewProjectBackgroundFill('white', '#000000'), '#FFFFFF');
  assert.equal(resolveNewProjectBackgroundFill('dark', '#FFFFFF'), '#1C1C1E');
  assert.equal(resolveNewProjectBackgroundFill('custom', '#0a84ff'), '#0A84FF');
});

test('BG_01 Ribbon Field reproduces exact 21st.dev feathered CSS stops, zero-snap unquantised motion, LUT, and handoff', () => {
  const stops = createBg01RibbonStops();
  assert.equal(stops.length, 4);

  // Exact feathered stripe stop positions for BG_01 (softness = 24)
  const feathered = computeRibbonStripeStops(stops, BG_01_PARAMS.softness);
  assert.equal(feathered.length, 8);
  assert.deepEqual(
    feathered.map((s) => `${s.hex} ${Number(s.pos.toFixed(2))}%`),
    [
      '#FFFFFF 0%',
      '#FFFFFF 18%',
      '#5667FF 18%',
      '#5667FF 37.5%',
      '#78B8F9 42.18%',
      '#78B8F9 73.82%',
      '#4D2FF9 78.5%',
      '#4D2FF9 100%',
    ]
  );

  // Exact CSS linear-gradient string matches reference byte-for-byte
  const cssGrad = buildRibbonFieldCssGradient(stops, BG_01_PARAMS.angle, BG_01_PARAMS.softness);
  assert.equal(
    cssGrad,
    'linear-gradient(32deg, #FFFFFF 0%, #FFFFFF 18%, #5667FF 18%, #5667FF 37.5%, #78B8F9 42.18%, #78B8F9 73.82%, #4D2FF9 78.5%, #4D2FF9 100%)'
  );

  // Exact SVG grain opacity (42 / 200 = 0.210)
  const grainUrl = buildRibbonGrainSvgUrl(BG_01_PARAMS.grain);
  assert.ok(grainUrl.includes("opacity='0.210'"));
  assert.ok(grainUrl.includes("baseFrequency='0.9'"));

  // Motion at ph = 0 has zero snap: angle === 32, waveClock === 20.75
  const m0 = computeRibbonFieldMotion(0, {
    angle: BG_01_PARAMS.angle,
    speed: BG_01_PARAMS.speed,
    motionAmount: 50,
    motionReverse: false,
  });
  assert.equal(m0.ph, 0);
  assert.equal(m0.effectiveAngle, 32);
  assert.equal(m0.waveClock, RIBBON_INITIAL_WAVE_CLOCK);

  // Motion with BG_01 motionAmount = 0 keeps angle steady at 32 while advancing waveClock smoothly
  const mStaticAngle = computeRibbonFieldMotion(1.2345, {
    angle: BG_01_PARAMS.angle,
    speed: BG_01_PARAMS.speed,
    motionAmount: 0,
    motionReverse: false,
  });
  assert.equal(mStaticAngle.effectiveAngle, 32);
  assert.ok(Math.abs(mStaticAngle.waveClock - (20.75 + 1.2345 * 1.2)) < 1e-9);

  // Motion with non-zero motionAmount sways continuously (unquantised float, never rounded)
  const mSway = computeRibbonFieldMotion(1.2345, {
    angle: 32,
    speed: 100,
    motionAmount: 50,
    motionReverse: false,
  });
  const expectedSway = 32 + Math.sin(1.2345 * 0.6) * 28 * 0.5;
  assert.ok(Math.abs(mSway.effectiveAngle - expectedSway) < 1e-9);
  assert.notEqual(mSway.effectiveAngle, Math.round(mSway.effectiveAngle));

  // LUT samples all 4 bands accurately
  const lut = buildRibbonFieldLut(stops, 24, 1024);
  const cWhite = sampleRibbonLut(lut, 0.08);
  const cUltra = sampleRibbonLut(lut, 0.25);
  const cSky = sampleRibbonLut(lut, 0.57);
  const cIris = sampleRibbonLut(lut, 0.92);
  assert.equal(Math.round(cWhite[0]), 255);
  assert.equal(Math.round(cWhite[2]), 255);
  assert.ok(Math.abs(cUltra[0] - 0x56) <= 2 && Math.abs(cUltra[2] - 0xff) <= 2);
  assert.ok(Math.abs(cSky[0] - 0x78) <= 2 && Math.abs(cSky[1] - 0xb8) <= 2);
  assert.ok(Math.abs(cIris[0] - 0x4d) <= 2 && Math.abs(cIris[2] - 0xf9) <= 2);

  // Deterministic seeded grain tile
  const tileA = buildSeededGrainTile(BG_01_PARAMS.seed, 128);
  const tileB = buildSeededGrainTile(BG_01_PARAMS.seed, 128);
  assert.equal(tileA.length, 128 * 128);
  assert.equal(tileA[42], tileB[42]);

  // BG_01 preset is featured in CHROMA_APPLE_PRESETS and emits exact CSS + Canvas JS handoff
  const bg01Preset = CHROMA_APPLE_PRESETS.find((p) => p.name.includes('BG_01'));
  assert.ok(bg01Preset);
  assert.equal(bg01Preset.type, 'stripes');
  assert.equal(bg01Preset.postFx, 'grain');
  assert.equal(bg01Preset.fxIntensity, 42);
  const bg01Layers = buildPresetLayers(bg01Preset);
  assert.equal(bg01Layers.length, 1);
  assert.equal(bg01Layers[0].type, 'stripes');
  assert.equal(bg01Layers[0].settings.angle, 32);
  assert.equal(bg01Layers[0].settings.softness, 24);
  assert.equal(bg01Layers[0].settings.wave, 14);

  const cssHandoff = generateChromaHandoffCode(
    'css',
    bg01Layers,
    { status: 'playing', style: 'drift', speed: 100, intensity: 0, reverse: false },
    true,
    { shape: 'full', postFx: 'grain', fxIntensity: 42 }
  );
  assert.ok(cssHandoff.includes("opacity='0.210'"));
  assert.ok(cssHandoff.includes(cssGrad));
  assert.ok(cssHandoff.includes('background-blend-mode: overlay, normal;'));

  const canvasHandoff = generateChromaHandoffCode(
    'canvas',
    bg01Layers,
    { status: 'playing', style: 'drift', speed: 100, intensity: 0, reverse: false },
    true,
    { shape: 'full', postFx: 'grain', fxIntensity: 42 }
  );
  assert.ok(canvasHandoff.includes('Math.sin(spin * 0.6) * 28 * AMT'));
  assert.ok(canvasHandoff.includes('const BASE_CLOCK = 20.75;'));
  assert.ok(canvasHandoff.includes('cross * 2.4 * Math.PI * 2 + clock'));

  // Raw 21st.dev JSON imports directly via parseOscellionWorkJson
  const imported = parseOscellionWorkJson(JSON.stringify(BG_01_PARAMS));
  assert.ok(imported);
  assert.equal(imported.layers.length, 1);
  assert.equal(imported.layers[0].type, 'stripes');
  assert.equal(imported.layers[0].settings.angle, 32);
  assert.equal(imported.layers[0].settings.softness, 24);
  assert.equal(imported.layers[0].settings.wave, 14);
});

test('opacity math helpers clamp, convert, parse live input, and step cleanly within 0-100%', () => {
  assert.equal(clampOpacityPercent(45.4), 45);
  assert.equal(clampOpacityPercent(45.6), 46);
  assert.equal(clampOpacityPercent(-20), 0);
  assert.equal(clampOpacityPercent(180), 100);
  assert.equal(clampOpacityPercent(Number.NaN, 75), 75);

  assert.equal(opacityToPercent(1), 100);
  assert.equal(opacityToPercent(0.35), 35);
  assert.equal(opacityToPercent(0), 0);
  assert.equal(opacityToPercent(undefined), 100);
  assert.equal(opacityToPercent(1.4), 100);

  assert.equal(percentToOpacity(100), 1);
  assert.equal(percentToOpacity(35), 0.35);
  assert.equal(percentToOpacity(0), 0);
  assert.equal(percentToOpacity(150), 1);
  assert.equal(percentToOpacity(-10), 0);

  assert.equal(parseOpacityInput('45'), 45);
  assert.equal(parseOpacityInput(' 68% '), 68);
  assert.equal(parseOpacityInput('0'), 0);
  assert.equal(parseOpacityInput('150'), 100);
  assert.equal(parseOpacityInput('-12'), 0);
  assert.equal(parseOpacityInput(''), null);
  assert.equal(parseOpacityInput('   '), null);
  assert.equal(parseOpacityInput('abc'), null);

  assert.equal(stepOpacityPercent(50, 1), 51);
  assert.equal(stepOpacityPercent(50, -10), 40);
  assert.equal(stepOpacityPercent(95, 10), 100);
  assert.equal(stepOpacityPercent(4, -10), 0);
});

test('Volumetric Borealis Aurora Engine wave displacement, ray shimmer, 1-8 waves, style presets, and handoff code work accurately', () => {
  assert.equal(AURORA_STYLE_PRESETS.length, 4);
  assert.deepEqual(
    AURORA_STYLE_PRESETS.map((p) => p.id),
    ['curtains', 'ribbons', 'nebula', 'crown']
  );

  // Verify wave displacement changes with time, reverse motion, and distortion
  const dForward = evaluateAuroraWaveDisplacement({
    xn: 0.35,
    waveIndex: 1,
    waveCount: 6,
    time: 1.5,
    speed: 60,
    complexity: 64,
    motionIntensity: 55,
    reverse: false,
    distortion: 62,
  });
  const dReverse = evaluateAuroraWaveDisplacement({
    xn: 0.35,
    waveIndex: 1,
    waveCount: 6,
    time: 1.5,
    speed: 60,
    complexity: 64,
    motionIntensity: 55,
    reverse: true,
    distortion: 62,
  });
  assert.ok(Number.isFinite(dForward));
  assert.ok(Number.isFinite(dReverse));
  assert.notEqual(dForward, dReverse);

  // Verify ray shimmer is 0 when distortion is 0 and positive along the curtain arc when distortion > 0
  const zeroShimmer = computeAuroraRayShimmer({
    u: 0.5,
    waveIndex: 0,
    time: 1.0,
    distortion: 0,
  });
  assert.equal(zeroShimmer, 0);

  const activeShimmer = computeAuroraRayShimmer({
    u: 0.42,
    waveIndex: 1,
    time: 0.8,
    distortion: 85,
  });
  assert.ok(activeShimmer >= 0 && activeShimmer <= 1);

  // Verify Polar Borealis Crown preset & 8-wave CSS + Canvas JS generation
  const crownPreset = CHROMA_APPLE_PRESETS.find((p) => p.name === 'Polar Borealis Crown');
  assert.ok(crownPreset);
  const crownLayers = buildPresetLayers(crownPreset);
  assert.equal(crownLayers.length, 1);
  assert.equal(crownLayers[0].type, 'aurora');
  assert.equal(crownLayers[0].settings.waves, 6);
  assert.equal(crownLayers[0].settings.useBlobBg, true);

  // Test 8-wave CSS generation and custom focal center + night sky backdrop
  const eightWaveLayer = {
    ...crownLayers[0],
    settings: {
      ...crownLayers[0].settings,
      waves: 8,
      angle: 110,
      posX: 65,
      posY: 40,
      softness: 52,
      distortion: 78,
    },
  };
  const cssExport = buildLayerCss(eightWaveLayer, true);
  assert.equal((cssExport.match(/radial-gradient\(/g) || []).length, 8);
  assert.ok(cssExport.includes('linear-gradient(110deg'));
  assert.ok(cssExport.includes('rgba(4,11,26,1)'));

  const canvasExport = generateChromaHandoffCode('canvas', [eightWaveLayer]);
  assert.ok(canvasExport.includes('const nW0 = 8;'));
  assert.ok(canvasExport.includes('ctx.translate(canvas.width * 0.65, canvas.height * 0.40);'));
});

test('Apple HIG Design System Tokens, Theme Remapper, WCAG Contrast Auditor, and Token Exporter work accurately', () => {
  assert.equal(APPLE_HIG_COLOR_TOKENS.length, 12);
  assert.equal(APPLE_HIG_TYPOGRAPHY_TOKENS.length, 8);
  assert.equal(CANVAS_THEME_PRESETS.length, 5);

  assert.equal(extractSolidHex('#0a84ff'), '#0A84FF');
  assert.equal(extractSolidHex('rgba(255, 59, 48, 0.85)'), '#FF3B30');

  const ratio = computeHexContrastRatio('#FFFFFF', '#000000');
  assert.ok(ratio >= 20.9);

  // Theme remapper converts dark surface to light surface while preserving vibrant brand accent
  const daylight = CANVAS_THEME_PRESETS.find((t) => t.id === 'ios-light')!;
  const midnight = CANVAS_THEME_PRESETS.find((t) => t.id === 'ios-dark')!;
  assert.equal(remapColorToTheme('#1C1C1E', daylight, { isArtboard: true }), daylight.artboardBg);
  assert.equal(remapColorToTheme('#1C1C1E', daylight), daylight.cardBg);
  assert.equal(remapColorToTheme('#FFFFFF', midnight, { isText: true }), midnight.primaryText);
  // Saturated brand accent is preserved when remapAccents is false, or unified to theme primaryAccent when true
  assert.equal(remapColorToTheme('#FF2D55', daylight, { remapAccents: false }), '#FF2D55');
  assert.equal(remapColorToTheme('#FF2D55', daylight, { remapAccents: true }), daylight.primaryAccent);

  // WCAG Contrast Auditor flags low-contrast text and computes accessible replacement
  const audit = auditCanvasTextContrast([
    {
      id: 't1',
      name: 'Low Contrast Caption',
      text: 'Muted subtitle',
      textColor: '#8E8E93',
      fontSize: 12,
      fontWeight: 400,
      backgroundColor: '#A0A0A8',
    },
    {
      id: 't2',
      name: 'High Contrast Headline',
      text: 'Hero Title',
      textColor: '#FFFFFF',
      fontSize: 34,
      fontWeight: 700,
      backgroundColor: '#000000',
    },
  ]);
  assert.equal(audit.length, 2);
  assert.equal(audit[0].level, 'FAIL');
  assert.ok(computeHexContrastRatio(audit[0].suggestedAaHex, '#A0A0A8') >= 4.5);
  assert.equal(audit[1].level, 'AAA');

  const fixedHex = computeAccessibleTextColor('#777777', '#888888', 4.5);
  assert.ok(computeHexContrastRatio(fixedHex, '#888888') >= 4.5);

  // Multi-format token code exporter
  const cssVars = exportDesignSystemTokens('css');
  assert.ok(cssVars.includes('--hig-system-blue: #007AFF;'));
  assert.ok(cssVars.includes('--hig-font-large-title-size: 34px;'));

  const tailwindTheme = exportDesignSystemTokens('tailwind');
  assert.ok(tailwindTheme.includes('@theme {'));
  assert.ok(tailwindTheme.includes('--color-hig-system-blue: var(--hig-system-blue, #007AFF);'));

  const w3cJson = JSON.parse(exportDesignSystemTokens('w3c-json'));
  assert.equal(w3cJson.$schema, 'https://tr.designtokens.org/format/');
  assert.equal(w3cJson.color['system-blue'].$value, '#007AFF');

  const swiftExt = exportDesignSystemTokens('swiftui');
  assert.ok(swiftExt.includes('extension Color {'));
  assert.ok(swiftExt.includes('static let systemBlueToken'));
});

test('Smart Auto-Layout Pack, Dimension Equalizer, Repeat Grid Cloner, and new Chroma Presets work accurately', () => {
  const items = [
    { id: 'c1', left: 20, top: 40, width: 100, height: 60 },
    { id: 'c2', left: 190, top: 45, width: 120, height: 80 },
    { id: 'c3', left: 60, top: 220, width: 90, height: 50 },
    { id: 'c4', left: 210, top: 240, width: 110, height: 70 },
  ];

  // Horizontal row pack with 16px gap (sorted by left: c1=20, c3=60, c2=190, c4=210)
  const rowPack = computeAutoLayoutPositions(items, 'row', 16);
  assert.equal(rowPack.c1.left, 20);
  assert.equal(rowPack.c3.left, 20 + 100 + 16);

  // Vertical stack with 12px gap (sorted by top: c1=40, c2=45, c3=220, c4=240)
  const colPack = computeAutoLayoutPositions(items, 'column', 12);
  assert.equal(colPack.c1.top, 40);
  assert.equal(colPack.c2.top, 40 + 60 + 12);

  // 2-Column Grid pack with 16px gap (col0 max width = max(100, 90) = 100)
  const grid2 = computeAutoLayoutPositions(items, 'grid-2', 16);
  assert.equal(grid2.c1.left, 20);
  assert.equal(grid2.c1.top, 40);
  assert.equal(grid2.c2.left, 20 + 100 + 16);
  assert.ok(grid2.c3.top > grid2.c1.top);

  // Equalize dimensions across selection (matches first item width=100, height=60)
  const eqBoth = computeEqualizedDimensions(items, 'both');
  assert.equal(eqBoth.c2.width, 100);
  assert.equal(eqBoth.c2.height, 60);

  // Repeat grid clones for 2x2 grid (produces 3 clones for the 3 non-origin cells)
  const clones2x2 = computeRepeatGridClones(
    { left: 24, top: 100, width: 150, height: 80 },
    '2x2',
    16
  );
  assert.equal(clones2x2.length, 3);
  assert.deepEqual(clones2x2[0], { left: 190, top: 100, row: 0, col: 1 });
  assert.deepEqual(clones2x2[1], { left: 24, top: 196, row: 1, col: 0 });
  assert.deepEqual(clones2x2[2], { left: 190, top: 196, row: 1, col: 1 });

  // Verify the 4 new Chroma Studio signature presets exist and build layers cleanly
  for (const presetName of [
    'Sequoia Borealis Pro',
    'visionOS Spatial Glass',
    'Solar Flare Aurora',
    'Titanium Cyber Ribbon',
  ]) {
    const found = CHROMA_APPLE_PRESETS.find((p) => p.name === presetName);
    assert.ok(found, `Expected preset ${presetName} in CHROMA_APPLE_PRESETS`);
    const built = buildPresetLayers(found);
    assert.ok(built.length >= 1);
  }
});

test('layoutGrid computes column bands, 8pt baselines, iOS safe areas, and minimap projection', () => {
  const ios4Col = applyLayoutGridPreset(DEFAULT_LAYOUT_GRID_CONFIG, 'ios-4col');
  assert.equal(ios4Col.enabled, true);
  assert.equal(ios4Col.columns, 4);
  assert.equal(ios4Col.margin, 16);
  assert.equal(ios4Col.gutter, 12);

  const cols = computeColumnGridRects(393, 852, ios4Col);
  assert.equal(cols.length, 4);
  assert.equal(cols[0].x, 16);
  assert.equal(cols[0].y, 0);
  assert.equal(cols[0].height, 852);
  // 393 - 32 (margins) - 36 (3 * 12 gutters) = 325 / 4 = 81.25
  assert.equal(cols[0].width, 81.25);

  const baselines = computeBaselineGridLines(852, 8);
  assert.ok(baselines.length > 100);
  assert.equal(baselines[0], 8);
  assert.equal(baselines[1], 16);

  const safeZones = computeIosSafeAreaZones(393, 852);
  assert.equal(safeZones.topInset, 59);
  assert.equal(safeZones.bottomInset, 34);
  assert.ok(safeZones.islandRect);
  assert.ok(safeZones.homeBarRect);

  const proj = computeMinimapProjection(
    [
      {
        id: 'ab-1',
        name: 'iPhone 16 Pro',
        left: 100,
        top: 80,
        width: 393,
        height: 852,
        fill: '#121214',
        isArtboard: true,
        isActive: true,
      },
      {
        id: 'obj-1',
        name: 'Card',
        left: 150,
        top: 200,
        width: 120,
        height: 80,
        fill: '#007AFF',
        isArtboard: false,
      },
    ],
    { left: 0, top: 0, width: 800, height: 600 },
    184,
    122
  );
  assert.equal(proj.items.length, 2);
  assert.ok(proj.scale > 0);

  const worldCenter = minimapPointToWorld(92, 61, proj);
  assert.ok(Number.isFinite(worldCenter.x));
  assert.ok(Number.isFinite(worldCenter.y));
});

test('styleClipboard extracts visual attributes, summarizes style, and matches same fill', () => {
  const snap = extractLayerStyleSnapshot({
    id: 'layer-1',
    name: 'Hero Card',
    type: 'rect',
    isGroup: false,
    isMultiSelection: false,
    selectionCount: 1,
    isMasked: false,
    maskInverted: false,
    isText: false,
    isImage: false,
    isPolygon: false,
    isLine: false,
    isRectOrImage: true,
    supportsCornerRadius: true,
    canConvertToPoints: false,
    left: 20,
    top: 40,
    width: 240,
    height: 160,
    angle: 0,
    flipX: false,
    flipY: false,
    opacity: 85,
    blendMode: 'source-over',
    backdropBlur: 12,
    layerBlur: 0,
    fill: '#007AFF',
    gradientEnabled: false,
    gradientStart: '#007AFF',
    gradientEnd: '#5856D6',
    gradientAngle: 135,
    stroke: '#5856D6',
    strokeWidth: 2,
    strokeDashStyle: 'solid',
    independentBorders: false,
    borderSides: { top: 2, right: 2, bottom: 2, left: 2 },
    rx: 24,
    independentCorners: false,
    cornerRadii: { tl: 24, tr: 24, br: 24, bl: 24 },
    numPoints: 0,
    points: [],
    fontFamily: 'Inter',
    fontWeight: '600',
    fontSize: 16,
    lineHeight: 1.2,
    charSpacing: 0,
    textAlign: 'left',
    underline: false,
    linethrough: false,
    shadowEnabled: true,
    shadowX: 0,
    shadowY: 8,
    shadowBlur: 20,
    shadowColor: '#000000',
    shadowOpacity: 35,
    insetShadowEnabled: false,
    insetShadowX: 0,
    insetShadowY: 2,
    insetShadowBlur: 4,
    insetShadowColor: '#000000',
    insetShadowOpacity: 25,
    bevelEnabled: false,
    bevelSize: 4,
    bevelAngle: 135,
    bevelStrength: 50,
    bevelHighlightColor: '#FFFFFF',
    bevelShadowColor: '#000000',
    protoTargetId: '',
    protoTransition: 'instant',
    groupChildren: [],
  });

  assert.equal(snap.fill, '#007AFF');
  assert.equal(snap.stroke, '#5856D6');
  assert.equal(snap.rx, 24);
  assert.equal(snap.opacity, 85);
  const summaryParts = summarizeCopiedStyle(snap);
  assert.ok(summaryParts.includes('Fill #007AFF'));
  assert.ok(summaryParts.includes('Radius 24px'));

  assert.equal(matchesSameFill('#007AFF', '#007aff'), true);
  assert.equal(matchesSameFill('#007AFF', '#34C759'), false);
});

test('versionHistory creates, adds, filters, renames, and deletes workspace snapshots', () => {
  const s1 = createVersionSnapshot({
    name: 'Initial Layout',
    projectTitle: 'NexGen Mobile OS',
    canvasJson: '{"objects":[]}',
    layerCount: 4,
    artboardCount: 2,
    now: 1773153000000,
  });
  const s2 = createVersionSnapshot({
    name: 'Dark Glass Hero',
    projectTitle: 'NexGen Mobile OS',
    canvasJson: '{"objects":[1,2]}',
    layerCount: 9,
    artboardCount: 2,
    now: 1773157500000,
  });

  let list = addVersionSnapshot([], s1);
  list = addVersionSnapshot(list, s2);
  assert.equal(list.length, 2);
  assert.equal(list[0].name, 'Dark Glass Hero');

  const filtered = filterVersionSnapshots(list, 'glass');
  assert.equal(filtered.length, 1);
  assert.equal(filtered[0].id, s2.id);

  const renamed = renameVersionSnapshot(list, s1.id, 'V1 Baseline');
  assert.equal(renamed.find((item) => item.id === s1.id)?.name, 'V1 Baseline');

  const afterDelete = deleteVersionSnapshot(renamed, s2.id);
  assert.equal(afterDelete.length, 1);
  assert.equal(afterDelete[0].id, s1.id);

  const parsed = parseStoredSnapshots(JSON.stringify(afterDelete));
  assert.equal(parsed.length, 1);
  assert.equal(parsed[0].name, 'V1 Baseline');
  assert.ok(formatSnapshotTimestamp(s1.createdAt, s1.createdAt + 120000).includes('2m ago'));
});

test('hoverGuideTour resolves tool guides, viewport-clamped card position, and progress', () => {
  assert.ok(Object.keys(HOVER_GUIDE_TOOLS).length >= 25);
  const penTool = getHoverGuideTool('pen');
  assert.ok(penTool);
  assert.equal(penTool.shortcut, 'B');
  assert.equal(getHoverGuideTool('non-existent'), null);

  const cardSize = { width: 292, height: 186 };
  const viewport = { width: 1440, height: 900 };

  // Top-bar tool places popover below the button
  const topPlacement = computeHoverGuidePosition(
    { left: 320, top: 12, width: 32, height: 32 },
    cardSize,
    viewport
  );
  assert.equal(topPlacement.placement, 'bottom');
  assert.equal(topPlacement.top, 12 + 32 + 12);

  // Bottom-bar tool places popover above the button
  const bottomPlacement = computeHoverGuidePosition(
    { left: 600, top: 856, width: 72, height: 28 },
    cardSize,
    viewport
  );
  assert.equal(bottomPlacement.placement, 'top');
  assert.ok(bottomPlacement.top < 856);

  // Left-edge clamping keeps popover >= 12px from viewport edge
  const leftEdgePlacement = computeHoverGuidePosition(
    { left: 8, top: 12, width: 32, height: 32 },
    cardSize,
    viewport
  );
  assert.equal(leftEdgePlacement.left, 12);

  const progress = computeTourProgress(['select', 'pen', 'chroma', 'unknown-id']);
  assert.equal(progress.explored, 3);
  assert.equal(progress.total, Object.keys(HOVER_GUIDE_TOOLS).length);
  assert.ok(progress.percent > 0);
});

test('pwaConfig builds a standards-compliant Web App Manifest and offline workspace summary', () => {
  const manifest = buildWebAppManifest();
  const validation = validateManifestCompliance(manifest);
  assert.equal(validation.valid, true, validation.errors.join(', '));
  assert.equal(manifest.id, '/');
  assert.equal(manifest.start_url, '/');
  assert.equal(manifest.scope, '/');
  assert.equal(manifest.display, 'standalone');
  assert.ok((manifest.short_name || '').length <= 12);
  assert.equal(manifest.short_name, PWA_APP_CONFIG.short_name);

  // Rejects invalid short_name > 12 chars or combined 'any maskable'
  const invalidCheck = validateManifestCompliance({
    ...manifest,
    short_name: 'TooLongShortName123',
  });
  assert.equal(invalidCheck.valid, false);

  const summary = computeOfflineWorkspaceSummary({
    screens: [{ elements: [1, 2, 3, 4] }, { elements: [5, 6] }],
    checkpointCount: 2,
    swRegistered: true,
  });
  assert.equal(summary.screenCount, 2);
  assert.equal(summary.layerCount, 6);
  assert.equal(summary.checkpointCount, 2);
  assert.equal(summary.isOfflineReady, true);
  assert.ok(summary.formattedSize.endsWith('KB'));

  const now = 1773157500000;
  assert.equal(formatLastSavedLabel(null, now), 'Not saved yet');
  assert.equal(formatLastSavedLabel(now - 2000, now), 'Just now');
  assert.equal(formatLastSavedLabel(now - 25000, now), '25s ago');
  assert.equal(formatLastSavedLabel(now - 180000, now), '3m ago');
});

