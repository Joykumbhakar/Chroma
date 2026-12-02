'use client';

import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActiveSelection,
  Canvas,
  Circle,
  FabricImage,
  FabricObject,
  Group,
  IText,
  Line,
  Path,
  Pattern,
  PencilBrush,
  Point,
  Polygon,
  Rect,
  Shadow,
  Triangle,
  loadSVGFromString,
  util,
} from 'fabric';
import { AlertCircle, CheckCircle2, Crop } from 'lucide-react';
import StudioTopBar from './StudioTopBar';
import LeftSidebar from './LeftSidebar';
import RightInspector from './RightInspector';
import BottomCanvasBar from './BottomCanvasBar';
import ContextMenu from './ContextMenu';
import CommandPaletteModal, { type PaletteCommand } from './CommandPaletteModal';
import PrototypePlayerModal from './PrototypePlayerModal';
import StylesWindowModal from './StylesWindowModal';
import ExportAssetModal from './ExportAssetModal';
import ChromaStudioModal from './ChromaStudioModal';
import CinematicArcModal, { type CinematicArcInsertOptions } from './CinematicArcModal';
import NewProjectModal from './NewProjectModal';
import KeyboardShortcutsModal from './KeyboardShortcutsModal';
import TutorialModal from './TutorialModal';
import OnboardingTourModal from './OnboardingTourModal';
import MobileToolsSheet from './MobileToolsSheet';
import DesignTokensModal from './DesignTokensModal';
import CanvasMinimap from './CanvasMinimap';
import VersionHistoryModal from './VersionHistoryModal';
import HoverGuideTourOverlay from './HoverGuideTourOverlay';
import { OfflineIndicator } from '@/components/pwa/PWAInstallButton';
import {
  computeBaselineGridLines,
  computeColumnGridRects,
  computeIosSafeAreaZones,
  DEFAULT_LAYOUT_GRID_CONFIG,
  type LayoutGridConfig,
  type MinimapViewportWorld,
  type MinimapWorldItem,
} from '@/lib/studio/layoutGrid';
import {
  extractLayerStyleSnapshot,
  matchesSameFill,
  summarizeCopiedStyle,
  type CopiedLayerStyle,
} from '@/lib/studio/styleClipboard';
import {
  addVersionSnapshot,
  createVersionSnapshot,
  deleteVersionSnapshot,
  parseStoredSnapshots,
  VERSION_SNAPSHOTS_STORAGE_KEY,
  type WorkspaceVersionSnapshot,
} from '@/lib/studio/versionHistory';
import { HOVER_GUIDE_STORAGE_KEY } from '@/lib/studio/hoverGuideTour';
import {
  auditCanvasTextContrast,
  remapColorToTheme,
  type CanvasThemePreset,
  type TextContrastAuditItem,
  type TypographyScaleToken,
} from '@/lib/studio/designTokens';
import {
  computeAutoLayoutPositions,
  computeEqualizedDimensions,
  computeRepeatGridClones,
  type AutoLayoutMode,
  type EqualizeDimensionMode,
  type RepeatGridPreset,
} from '@/lib/studio/autoLayout';
import {
  resolveNewProjectBackgroundFill,
  type NewProjectSpec,
} from '@/lib/studio/newProjectConfig';
import {
  ONBOARDING_TOUR_STORAGE_KEY,
  shouldAutoShowOnboardingTour,
  type OnboardingTourAction,
  type TutorialTryAction,
} from '@/lib/studio/guideData';
import { computeArrowNudge } from '@/lib/studio/shortcuts';
import {
  applyFabricStudioExtensions,
  createLinearGradientFill,
  dashArrayForStyle,
  isArtboardObject,
  supportsCornerRadiusObject,
  type StudioFabricObject,
} from '@/lib/studio/fabricExtensions';
import {
  computeAlignedBounds,
  computeAspectDimension,
  computeCornerHandlePositions,
  computeCornerRadiusFromDrag,
  computeRedlineMeasurements,
  computeSmartGuides,
  computeZoomToFit,
  distributeBounds,
  generateRegularPolygonPoints,
  generateStarPoints,
  hexToRgba,
  insertMidpointVertex,
  opacityToPercent,
  percentToOpacity,
  rectToPolygonPoints,
  rgbaToHexAndOpacity,
  setSegmentLength,
  snapValueToGrid,
} from '@/lib/studio/math';
import {
  buildExportedHtmlApp,
  generateObjectCSS,
  type CssObjectDescriptor,
  type ExportedHotspot,
  type ExportedScreen,
} from '@/lib/studio/cssExport';
import {
  buildAssetJsonPayload,
  buildOscellionBundle,
  buildStandaloneSvg,
  getExportExtension,
  getExportMimeType,
  parseImportedDesignPayload,
  sanitizeExportFilename,
  type ArtboardExportMeta,
  type AssetBounds,
} from '@/lib/studio/assetExport';
import {
  getFontFormatFromFilename,
  isSupportedFontFile,
  loadCustomFontInBrowser,
  parseFontFamilyFromFilename,
  readSavedCustomFonts,
  saveCustomFonts,
} from '@/lib/studio/customFonts';
import { DEFAULT_ICON_LIBRARY, parseCustomIconsJson } from '@/lib/studio/iconsData';
import { buildTemplateObjects, buildUIKitComponent } from '@/lib/studio/uiKitFactory';
import { UNLOCK_SCREEN_DESIGNS } from '@/lib/studio/brandAssetsData';
import {
  buildBrandBottomNav,
  buildBrandButton,
  buildOscellionAsset,
  buildUnlockScreenElements,
  buildUnlockScreenGroup,
} from '@/lib/studio/brandAssetsFactory';
import type {
  AlignDirection,
  AlignTargetMode,
  ArtboardSummary,
  BorderSides,
  BoundingBox,
  ContextMenuState,
  CornerKey,
  CornerRadii,
  CustomFontEntry,
  DistributeAxis,
  ExportAssetOptions,
  ExportFormat,
  ExportPreviewInfo,
  ExportScope,
  IconLibraryMap,
  LayerChildItem,
  LayerItem,
  LeftTab,
  MaskShapeType,
  MobilePanel,
  ProtoTransition,
  SelectedObjectState,
  ShapeType,
  SmartGuideLine,
  StrokeDashStyle,
  StudioTool,
  TemplateId,
  ToastItem,
  VectorPoint,
} from '@/lib/studio/types';

const STORAGE_KEY = 'nexgen_studio_v2_autosave';
const TITLE_KEY = 'nexgen_studio_v2_title';
const THEME_KEY = 'nexgen_studio_v2_theme';
const HISTORY_MAX = 50;
const GRID_SIZE = 8;

function extractArtboardSummary(ab: StudioFabricObject): ArtboardSummary {
  return {
    id: ab.id || 'artboard_1',
    name: ab.name || 'Screen 1',
    left: ab.left || 0,
    top: ab.top || 0,
    width: ab.width || 393,
    height: ab.height || 852,
    fill: typeof ab.fill === 'string' ? ab.fill : '#1C1C1E',
    rx: ab.rx || 0,
  };
}

function extractGroupChildren(obj: FabricObject): LayerChildItem[] {
  if (obj.type !== 'group') return [];
  const children = (obj as unknown as Group).getObjects() as StudioFabricObject[];
  return children.map((child, idx) => ({
    index: idx,
    name: child.name || child.type || `Layer ${idx + 1}`,
    type: child.type || 'object',
    fill: typeof child.fill === 'string' ? child.fill : child.gradientStart || 'transparent',
    stroke: typeof child.stroke === 'string' ? child.stroke : 'transparent',
    visible: child.visible !== false,
  }));
}

function getPolygonWorldPoints(poly: Polygon): VectorPoint[] {
  const pts = poly.points || [];
  const matrix = poly.calcTransformMatrix();
  const po = poly.pathOffset || { x: 0, y: 0 };
  return pts.map((pt) => {
    const local = new Point(pt.x - po.x, pt.y - po.y);
    const world = util.transformPoint(local, matrix);
    return { x: Math.round(world.x), y: Math.round(world.y) };
  });
}

function getLineWorldPoints(line: Line): VectorPoint[] {
  const coords = line.calcLinePoints();
  const matrix = line.calcTransformMatrix();
  const p1 = util.transformPoint(new Point(coords.x1, coords.y1), matrix);
  const p2 = util.transformPoint(new Point(coords.x2, coords.y2), matrix);
  return [
    { x: Math.round(p1.x), y: Math.round(p1.y) },
    { x: Math.round(p2.x), y: Math.round(p2.y) },
  ];
}

function extractSelectedState(obj: FabricObject | null | undefined): SelectedObjectState | null {
  if (!obj) return null;
  const s = obj as StudioFabricObject;
  const isText = obj.type === 'i-text' || obj.type === 'text' || obj.type === 'textbox';
  const isGroup = obj.type === 'group';
  const isMultiSelection = obj.type === 'activeselection' || obj.type === 'activeSelection';
  const isImage = obj.type === 'image';
  const isPolygon = s.customType === 'star' || s.customType === 'polygon' || obj.type === 'polygon';
  const isLine = obj.type === 'line';
  const isRectOrImage = obj.type === 'rect' || obj.type === 'image';
  const supportsCornerRadius = supportsCornerRadiusObject(obj);
  const canConvertToPoints = obj.type === 'rect' || obj.type === 'triangle';

  // Read corner radii (also checks Group's full-size background Rect or ActiveSelection's first eligible child)
  let effectiveRx = s.rx || 0;
  let effectiveIndependent = Boolean(s.independentCorners);
  let effectiveCornerRadii: CornerRadii = s.cornerRadii || {
    tl: effectiveRx,
    tr: effectiveRx,
    br: effectiveRx,
    bl: effectiveRx,
  };
  if (isGroup && !s.independentCorners && !(s.rx || 0)) {
    const children = (obj as unknown as Group).getObjects() as StudioFabricObject[];
    const gw = obj.width || 0;
    const gh = obj.height || 0;
    const bgRect = children.find(
      (c) =>
        c.type === 'rect' &&
        (c.width || 0) * Math.abs(c.scaleX || 1) >= gw * 0.85 &&
        (c.height || 0) * Math.abs(c.scaleY || 1) >= gh * 0.85
    );
    if (bgRect) {
      effectiveRx = bgRect.rx || 0;
      effectiveIndependent = Boolean(bgRect.independentCorners);
      effectiveCornerRadii = bgRect.cornerRadii || {
        tl: effectiveRx,
        tr: effectiveRx,
        br: effectiveRx,
        bl: effectiveRx,
      };
    }
  } else if (isMultiSelection) {
    const firstEligible = (obj as unknown as ActiveSelection)
      .getObjects()
      .find((c) => supportsCornerRadiusObject(c)) as StudioFabricObject | undefined;
    if (firstEligible) {
      effectiveRx = firstEligible.rx || 0;
      effectiveIndependent = Boolean(firstEligible.independentCorners);
      effectiveCornerRadii = firstEligible.cornerRadii || {
        tl: effectiveRx,
        tr: effectiveRx,
        br: effectiveRx,
        bl: effectiveRx,
      };
    }
  }

  const shadow = obj.shadow as Shadow | null | undefined;
  const parsedShadow = shadow
    ? rgbaToHexAndOpacity(shadow.color || 'rgba(0,0,0,0.25)')
    : { hex: '#000000', opacity: 25 };

  const textObj = obj as unknown as IText;
  let points: VectorPoint[] = [];
  if (obj.type === 'polygon') {
    points = getPolygonWorldPoints(obj as unknown as Polygon);
  } else if (obj.type === 'line') {
    points = getLineWorldPoints(obj as unknown as Line);
  }

  const sw = obj.strokeWidth || 0;
  const selectionCount = isMultiSelection
    ? (obj as unknown as ActiveSelection).getObjects().length
    : 1;

  return {
    id: s.id || 'selection',
    name: s.name || obj.type || 'Element',
    type: obj.type || 'object',
    customType: s.customType,
    selectionCount,
    isGroup,
    isMultiSelection,
    isMasked: Boolean(s.isMasked),
    maskInverted: Boolean(s.maskInverted),
    maskShape: s.maskShape as MaskShapeType | undefined,
    isText,
    isImage,
    isPolygon,
    isLine,
    isRectOrImage,
    supportsCornerRadius,
    canConvertToPoints,
    left: obj.left || 0,
    top: obj.top || 0,
    width: obj.getScaledWidth(),
    height: obj.getScaledHeight(),
    angle: obj.angle || 0,
    flipX: Boolean(obj.flipX),
    flipY: Boolean(obj.flipY),
    opacity: opacityToPercent(
      isMultiSelection
        ? ((obj as unknown as ActiveSelection).getObjects()[0]?.opacity ?? obj.opacity)
        : obj.opacity
    ),
    blendMode: obj.globalCompositeOperation || 'source-over',
    backdropBlur: s.backdropBlur || 0,
    layerBlur: s.layerBlur || 0,
    fill: typeof obj.fill === 'string' ? obj.fill : s.gradientStart || '#007AFF',
    gradientEnabled: Boolean(s.gradientEnabled),
    gradientStart: s.gradientStart || '#007AFF',
    gradientEnd: s.gradientEnd || '#5856D6',
    gradientAngle: s.gradientAngle ?? 135,
    stroke: typeof obj.stroke === 'string' ? obj.stroke : 'transparent',
    strokeWidth: sw,
    strokeDashStyle: s.strokeDashStyle || 'solid',
    independentBorders: Boolean(s.independentBorders),
    borderSides: s.borderSides || { top: sw, right: sw, bottom: sw, left: sw },
    rx: effectiveRx,
    independentCorners: effectiveIndependent,
    cornerRadii: effectiveCornerRadii,
    numPoints: s.numPoints || 5,
    points,
    fontFamily: isText
      ? textObj.fontFamily ||
        '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif'
      : '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif',
    fontWeight: isText ? String(textObj.fontWeight || '400') : '400',
    fontSize: isText ? textObj.fontSize || 16 : 16,
    lineHeight: isText ? textObj.lineHeight || 1.2 : 1.2,
    charSpacing: isText ? textObj.charSpacing || 0 : 0,
    textAlign: isText ? textObj.textAlign || 'left' : 'left',
    underline: isText ? Boolean(textObj.underline) : false,
    linethrough: isText ? Boolean(textObj.linethrough) : false,
    shadowEnabled: Boolean(shadow),
    shadowX: shadow ? Math.round(shadow.offsetX || 0) : 0,
    shadowY: shadow ? Math.round(shadow.offsetY || 8) : 8,
    shadowBlur: shadow ? Math.round(shadow.blur || 18) : 18,
    shadowColor: parsedShadow.hex,
    shadowOpacity: parsedShadow.opacity,
    insetShadowEnabled: Boolean(s.insetShadowEnabled),
    insetShadowX: s.insetShadowX ?? 0,
    insetShadowY: s.insetShadowY ?? 4,
    insetShadowBlur: s.insetShadowBlur ?? 12,
    insetShadowColor: s.insetShadowColor || '#000000',
    insetShadowOpacity: s.insetShadowOpacity ?? 45,
    bevelEnabled: Boolean(s.bevelEnabled),
    bevelSize: s.bevelSize ?? 3,
    bevelAngle: s.bevelAngle ?? 135,
    bevelStrength: s.bevelStrength ?? 65,
    bevelHighlightColor: s.bevelHighlightColor || '#FFFFFF',
    bevelShadowColor: s.bevelShadowColor || '#000000',
    protoTargetId: s.protoTargetId || '',
    protoTransition: s.protoTransition || 'slide-left',
    groupChildren: extractGroupChildren(obj),
  };
}

export default function DesignStudio() {
  const wrapperRef = useRef<HTMLDivElement>(null);
  const canvasElRef = useRef<HTMLCanvasElement>(null);
  const overlayCanvasRef = useRef<HTMLCanvasElement>(null);
  const fabricRef = useRef<Canvas | null>(null);
  const imageInputRef = useRef<HTMLInputElement>(null);
  const projectInputRef = useRef<HTMLInputElement>(null);
  const fontInputRef = useRef<HTMLInputElement>(null);

  // Mutable canvas engine refs (never trigger Canvas teardown)
  const toolRef = useRef<StudioTool>('select');
  const activeArtboardIdRef = useRef<string>('artboard_1');
  const objectCounterRef = useRef<number>(1);
  const artboardCounterRef = useRef<number>(1);
  const historyRef = useRef<string[]>([]);
  const historyIndexRef = useRef<number>(-1);
  const isProcessingHistoryRef = useRef<boolean>(false);
  const historyTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const smartGuidesEnabledRef = useRef<boolean>(true);
  const snapToGridRef = useRef<boolean>(false);
  const lockRatioRef = useRef<boolean>(false);
  const smartGuideLinesRef = useRef<SmartGuideLine[]>([]);
  const altPressedRef = useRef<boolean>(false);
  const spacePressedRef = useRef<boolean>(false);
  const hoverTargetRef = useRef<FabricObject | null>(null);
  const protoSourceRef = useRef<StudioFabricObject | null>(null);
  const protoCursorRef = useRef<{ x: number; y: number } | null>(null);
  const clipboardRef = useRef<FabricObject | null>(null);
  const draggedKitTypeRef = useRef<string | null>(null);
  const cropTargetRef = useRef<FabricImage | null>(null);
  const cropOverlayRef = useRef<Rect | null>(null);
  const cropRectRef = useRef<Rect | null>(null);
  const draggingVertexIndexRef = useRef<number | null>(null);
  const cornerDragRef = useRef<{
    corner: CornerKey;
    box: BoundingBox;
    isMulti: boolean;
    allCorners: boolean;
    currentRadius: number;
    selectionCount: number;
  } | null>(null);
  const hoveredCornerRef = useRef<CornerKey | null>(null);
  const allCornersSelectedRef = useRef<boolean>(false);
  const lastCornerClickRef = useRef<{ corner: CornerKey; time: number } | null>(null);
  const isDarkRef = useRef<boolean>(true);
  const penPointsRef = useRef<VectorPoint[]>([]);
  const penCursorRef = useRef<VectorPoint | null>(null);
  const eyedropperPreviewRef = useRef<{ x: number; y: number; hex: string } | null>(null);
  const isErasingRef = useRef<boolean>(false);
  const commentCounterRef = useRef<number>(1);
  const chromaOpenRef = useRef<boolean>(false);
  const tokensOpenRef = useRef<boolean>(false);
  const shortcutsOpenRef = useRef<boolean>(false);
  const tutorialOpenRef = useRef<boolean>(false);
  const onboardingOpenRef = useRef<boolean>(false);
  const versionHistoryOpenRef = useRef<boolean>(false);
  const layoutGridConfigRef = useRef<LayoutGridConfig>(DEFAULT_LAYOUT_GRID_CONFIG);
  const minimapOpenRef = useRef<boolean>(false);
  const finishPenPathRef = useRef<() => void>(() => {});

  // React UI state
  const [projectTitle, setProjectTitle] = useState('Focus Studio');
  const [customFonts, setCustomFonts] = useState<CustomFontEntry[]>([]);
  const [isDark, setIsDark] = useState(true);
  const [currentTool, setCurrentTool] = useState<StudioTool>('select');
  const [leftTab, setLeftTab] = useState<LeftTab>('assets');
  const [mobilePanel, setMobilePanel] = useState<MobilePanel>('canvas');
  const [zoomPercent, setZoomPercent] = useState(100);
  const [snapToGrid, setSnapToGrid] = useState(false);
  const [smartGuidesEnabled, setSmartGuidesEnabled] = useState(true);
  const [lockRatio, setLockRatio] = useState(false);
  const [brushColor, setBrushColor] = useState('#0A84FF');
  const [brushWidth, setBrushWidth] = useState(3);
  const [canUndo, setCanUndo] = useState(false);
  const [canRedo, setCanRedo] = useState(false);
  const [layers, setLayers] = useState<LayerItem[]>([]);
  const [artboards, setArtboards] = useState<ArtboardSummary[]>([]);
  const [activeArtboard, setActiveArtboard] = useState<ArtboardSummary | null>(null);
  const [selected, setSelected] = useState<SelectedObjectState | null>(null);
  const [iconLibrary, setIconLibrary] = useState<IconLibraryMap>(DEFAULT_ICON_LIBRARY);
  const [cmdOpen, setCmdOpen] = useState(false);
  const [stylesWindowOpen, setStylesWindowOpen] = useState(false);
  const [chromaOpen, setChromaOpen] = useState(false);
  const [tokensOpen, setTokensOpen] = useState(false);
  const [cinematicArcOpen, setCinematicArcOpen] = useState(false);
  const [newProjectOpen, setNewProjectOpen] = useState(false);
  const [shortcutsOpen, setShortcutsOpen] = useState(false);
  const [tutorialOpen, setTutorialOpen] = useState(false);
  const [onboardingTourOpen, setOnboardingTourOpen] = useState(false);
  const [showWelcomeBanner, setShowWelcomeBanner] = useState(false);
  const [hoverGuideEnabled, setHoverGuideEnabled] = useState(true);
  const [tourHudOpen, setTourHudOpen] = useState(false);
  const [layoutGridConfig, setLayoutGridConfig] = useState<LayoutGridConfig>(
    DEFAULT_LAYOUT_GRID_CONFIG
  );
  const [minimapOpen, setMinimapOpen] = useState(false);
  const [minimapData, setMinimapData] = useState<{
    items: MinimapWorldItem[];
    viewport: MinimapViewportWorld;
  }>({
    items: [],
    viewport: { left: 0, top: 0, width: 1200, height: 800 },
  });
  const [copiedStyle, setCopiedStyle] = useState<CopiedLayerStyle | null>(null);
  const [versionHistoryOpen, setVersionHistoryOpen] = useState(false);
  const [versionSnapshots, setVersionSnapshots] = useState<WorkspaceVersionSnapshot[]>([]);
  const [lastSavedAt, setLastSavedAt] = useState<number | null>(null);
  const [shortcutsScope, setShortcutsScope] = useState<'all' | 'design' | 'chroma'>('all');
  const [cropActive, setCropActive] = useState(false);
  const [hasClipboard, setHasClipboard] = useState(false);
  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const [contextMenu, setContextMenu] = useState<ContextMenuState>({
    visible: false,
    x: 0,
    y: 0,
    canvasX: 0,
    canvasY: 0,
    hasSelection: false,
    selectionCount: 0,
    selectionLabel: '',
    isMergedLayer: false,
    isLocked: false,
    canGroup: false,
    canUngroup: false,
    canMask: false,
    isMasked: false,
    canDistribute: false,
    protoTargetId: '',
  });
  const [playerState, setPlayerState] = useState<{
    open: boolean;
    screens: ExportedScreen[];
    initialScreenId: string;
  }>({ open: false, screens: [], initialScreenId: '' });
  const [exportModalState, setExportModalState] = useState<{
    open: boolean;
    scope?: ExportScope;
    format?: ExportFormat;
  }>({ open: false });

  const showToast = useCallback((message: string, variant: ToastItem['variant'] = 'info') => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
    setToasts((prev) => [...prev.slice(-2), { id, message, variant }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 2400);
  }, []);

  const nextObjId = useCallback(() => `obj_${objectCounterRef.current++}`, []);

  // Theme & saved project title sync
  useEffect(() => {
    const stored = typeof window !== 'undefined' ? localStorage.getItem(THEME_KEY) : null;
    const savedTitle = typeof window !== 'undefined' ? localStorage.getItem(TITLE_KEY) : null;
    if (stored === 'light') {
      isDarkRef.current = false;
      document.documentElement.classList.remove('dark');
    } else {
      isDarkRef.current = true;
      document.documentElement.classList.add('dark');
    }
    const raf = requestAnimationFrame(() => {
      if (stored === 'light') setIsDark(false);
      if (savedTitle) setProjectTitle(savedTitle);
      setLastSavedAt(Date.now());
      if (typeof window !== 'undefined') {
        const params = new URLSearchParams(window.location.search);
        const action = params.get('action');
        if (action === 'chroma') setChromaOpen(true);
        else if (action === 'tokens') setTokensOpen(true);
        else if (action === 'new') setNewProjectOpen(true);
      }
    });
    return () => cancelAnimationFrame(raf);
  }, []);

  const toggleTheme = useCallback(() => {
    setIsDark((prev) => {
      const next = !prev;
      isDarkRef.current = next;
      document.documentElement.classList.toggle('dark', next);
      try {
        localStorage.setItem(THEME_KEY, next ? 'dark' : 'light');
      } catch {}
      return next;
    });
  }, []);

  const handleChangeTitle = useCallback((val: string) => {
    setProjectTitle(val);
    try {
      localStorage.setItem(TITLE_KEY, val || 'Untitled');
    } catch {}
  }, []);

  // Overlay renderer: Screen frame labels + Smart guides + Redline measurements + Prototype arrows
  const renderOverlay = useCallback(() => {
    const canvas = fabricRef.current;
    const overlay = overlayCanvasRef.current;
    if (!canvas || !overlay) return;
    const ctx = overlay.getContext('2d');
    if (!ctx) return;

    const dpr = window.devicePixelRatio || 1;
    const cssW = canvas.getWidth();
    const cssH = canvas.getHeight();
    if (overlay.width !== Math.round(cssW * dpr) || overlay.height !== Math.round(cssH * dpr)) {
      overlay.width = Math.round(cssW * dpr);
      overlay.height = Math.round(cssH * dpr);
    }
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, cssW, cssH);

    const vpt = canvas.viewportTransform || [1, 0, 0, 1, 0, 0];
    const zoom = canvas.getZoom();
    const allObjs = canvas.getObjects() as StudioFabricObject[];
    const screenFrames = allObjs.filter((o) => isArtboardObject(o));

    // 1. Screen Frame headers & active outline
    for (const ab of screenFrames) {
      const sx = (ab.left || 0) * zoom + vpt[4];
      const sy = (ab.top || 0) * zoom + vpt[5];
      const sw = (ab.width || 0) * zoom;
      const sh = (ab.height || 0) * zoom;
      const isActive = ab.id === activeArtboardIdRef.current && !canvas.getActiveObject();

      ctx.save();
      ctx.font = '500 11px "Plus Jakarta Sans", -apple-system, sans-serif';
      const label = `${ab.name || 'Screen'} · ${Math.round(ab.width || 0)} × ${Math.round(ab.height || 0)}`;
      ctx.fillStyle = isActive
        ? isDarkRef.current
          ? '#0A84FF'
          : '#007AFF'
        : isDarkRef.current
        ? '#98989D'
        : '#6E6E73';
      ctx.fillText(label, sx + 4, sy - 10);

      if (isActive) {
        ctx.strokeStyle = isDarkRef.current ? '#0A84FF' : '#007AFF';
        ctx.lineWidth = 1.5;
        const r = Math.min((ab.rx || 0) * zoom, sw / 2, sh / 2);
        ctx.beginPath();
        if (ctx.roundRect) {
          ctx.roundRect(sx - 1, sy - 1, sw + 2, sh + 2, r);
        } else {
          ctx.rect(sx - 1, sy - 1, sw + 2, sh + 2);
        }
        ctx.stroke();
      }
      ctx.restore();
    }

    // 1b. Non-destructive Artboard Layout Grids (Columns, 8pt Baseline Rhythm & iOS Safe Areas)
    const gridCfg = layoutGridConfigRef.current;
    if (gridCfg.enabled) {
      for (const ab of screenFrames) {
        const abW = ab.width || 393;
        const abH = ab.height || 852;
        const sx = (ab.left || 0) * zoom + vpt[4];
        const sy = (ab.top || 0) * zoom + vpt[5];
        const sw = abW * zoom;
        const sh = abH * zoom;
        const r = Math.min((ab.rx || 0) * zoom, sw / 2, sh / 2);

        ctx.save();
        ctx.beginPath();
        if (ctx.roundRect) {
          ctx.roundRect(sx, sy, sw, sh, r);
        } else {
          ctx.rect(sx, sy, sw, sh);
        }
        ctx.clip();

        if (gridCfg.showColumns) {
          const colRects = computeColumnGridRects(abW, abH, gridCfg);
          ctx.fillStyle = hexToRgba(gridCfg.color, Math.round(gridCfg.opacity * 100));
          for (const col of colRects) {
            ctx.fillRect(
              sx + col.x * zoom,
              sy + col.y * zoom,
              col.width * zoom,
              col.height * zoom
            );
          }
        }

        if (gridCfg.showBaseline) {
          const lines = computeBaselineGridLines(abH, gridCfg.baselineStep);
          ctx.strokeStyle = hexToRgba('#30D158', Math.round(Math.min(0.45, gridCfg.opacity * 1.4) * 100));
          ctx.lineWidth = 1;
          ctx.beginPath();
          for (const ly of lines) {
            const py = Math.round(sy + ly * zoom) + 0.5;
            ctx.moveTo(sx, py);
            ctx.lineTo(sx + sw, py);
          }
          ctx.stroke();
        }

        if (gridCfg.showSafeAreas) {
          const safe = computeIosSafeAreaZones(abW, abH);
          const topH = safe.topInset * zoom;
          const botH = safe.bottomInset * zoom;
          ctx.fillStyle = 'rgba(255, 159, 10, 0.10)';
          ctx.fillRect(sx, sy, sw, topH);
          ctx.fillRect(sx, sy + sh - botH, sw, botH);

          ctx.strokeStyle = 'rgba(255, 159, 10, 0.72)';
          ctx.lineWidth = 1;
          ctx.setLineDash([4, 3]);
          ctx.beginPath();
          ctx.moveTo(sx, sy + topH);
          ctx.lineTo(sx + sw, sy + topH);
          ctx.moveTo(sx, sy + sh - botH);
          ctx.lineTo(sx + sw, sy + sh - botH);
          ctx.stroke();
          ctx.setLineDash([]);

          if (safe.islandRect) {
            const ir = safe.islandRect;
            ctx.strokeStyle = 'rgba(255, 159, 10, 0.65)';
            ctx.lineWidth = 1.25;
            ctx.beginPath();
            const irRadius = (ir.height * zoom) / 2;
            if (ctx.roundRect) {
              ctx.roundRect(
                sx + ir.x * zoom,
                sy + ir.y * zoom,
                ir.width * zoom,
                ir.height * zoom,
                irRadius
              );
            } else {
              ctx.rect(sx + ir.x * zoom, sy + ir.y * zoom, ir.width * zoom, ir.height * zoom);
            }
            ctx.stroke();
          }
          if (safe.homeBarRect) {
            const hb = safe.homeBarRect;
            ctx.fillStyle = 'rgba(255, 159, 10, 0.65)';
            ctx.beginPath();
            const hbRadius = (hb.height * zoom) / 2;
            if (ctx.roundRect) {
              ctx.roundRect(
                sx + hb.x * zoom,
                sy + hb.y * zoom,
                hb.width * zoom,
                hb.height * zoom,
                hbRadius
              );
            } else {
              ctx.rect(sx + hb.x * zoom, sy + hb.y * zoom, hb.width * zoom, hb.height * zoom);
            }
            ctx.fill();
          }
        }

        ctx.restore();
      }
    }

    // 2. Smart Alignment Guides
    if (smartGuideLinesRef.current.length > 0 && smartGuidesEnabledRef.current) {
      ctx.save();
      ctx.strokeStyle = '#FF2D55';
      ctx.lineWidth = 1;
      for (const guide of smartGuideLinesRef.current) {
        ctx.beginPath();
        if (guide.type === 'v') {
          const x = guide.coord * zoom + vpt[4];
          ctx.moveTo(x, guide.start * zoom + vpt[5]);
          ctx.lineTo(x, guide.end * zoom + vpt[5]);
        } else {
          const y = guide.coord * zoom + vpt[5];
          ctx.moveTo(guide.start * zoom + vpt[4], y);
          ctx.lineTo(guide.end * zoom + vpt[4], y);
        }
        ctx.stroke();
      }
      ctx.restore();
    }

    // 3. Alt/Option-key Redline Measurements
    if (altPressedRef.current) {
      const activeObj = canvas.getActiveObject();
      if (activeObj && activeObj.type !== 'activeselection' && activeObj.type !== 'activeSelection') {
        let target: FabricObject | null = hoverTargetRef.current;
        if (!target || target === activeObj) {
          target =
            screenFrames.find((ab) => activeObj.intersectsWithObject(ab)) ||
            screenFrames[0] ||
            null;
        }
        if (target && target !== activeObj) {
          const aRect = activeObj.getBoundingRect();
          const tRect = target.getBoundingRect();
          const segments = computeRedlineMeasurements(aRect, tRect, isArtboardObject(target));
          ctx.save();
          for (const seg of segments) {
            const x1 = seg.x1 * zoom + vpt[4];
            const y1 = seg.y1 * zoom + vpt[5];
            const x2 = seg.x2 * zoom + vpt[4];
            const y2 = seg.y2 * zoom + vpt[5];
            ctx.beginPath();
            ctx.moveTo(x1, y1);
            ctx.lineTo(x2, y2);
            ctx.strokeStyle = '#FF3B30';
            ctx.lineWidth = 1;
            ctx.stroke();

            const mx = (x1 + x2) / 2;
            const my = (y1 + y2) / 2;
            const txt = String(seg.distance);
            ctx.font = '600 10px "JetBrains Mono", monospace';
            const tw = ctx.measureText(txt).width + 8;
            ctx.fillStyle = '#FF3B30';
            ctx.beginPath();
            if (ctx.roundRect) ctx.roundRect(mx - tw / 2, my - 8, tw, 16, 4);
            else ctx.fillRect(mx - tw / 2, my - 8, tw, 16);
            ctx.fill();
            ctx.fillStyle = '#FFFFFF';
            ctx.textAlign = 'center';
            ctx.textBaseline = 'middle';
            ctx.fillText(txt, mx, my);
          }
          ctx.restore();
        }
      }
    }

    // 4. Prototype Flow Arrows (in Prototype Mode)
    if (toolRef.current === 'proto') {
      ctx.save();
      const arrowColor = isDarkRef.current ? '#0A84FF' : '#007AFF';
      for (const obj of allObjs) {
        if (!obj.protoTargetId || isArtboardObject(obj)) continue;
        const targetAB = screenFrames.find((a) => a.id === obj.protoTargetId);
        if (!targetAB) continue;

        const c1 = obj.getCenterPoint();
        const c2 = targetAB.getCenterPoint();
        const x1 = c1.x * zoom + vpt[4];
        const y1 = c1.y * zoom + vpt[5];
        const x2 = (targetAB.left || 0) * zoom + vpt[4];
        const y2 = c2.y * zoom + vpt[5];

        ctx.beginPath();
        ctx.moveTo(x1, y1);
        ctx.bezierCurveTo(x1 + 90 * zoom, y1, x2 - 90 * zoom, y2, x2, y2);
        ctx.strokeStyle = arrowColor;
        ctx.lineWidth = 2;
        ctx.setLineDash([6, 4]);
        ctx.stroke();
        ctx.setLineDash([]);

        ctx.beginPath();
        ctx.arc(x1, y1, 4.5, 0, Math.PI * 2);
        ctx.fillStyle = arrowColor;
        ctx.fill();

        // Arrowhead at target screen edge
        ctx.beginPath();
        ctx.moveTo(x2, y2);
        ctx.lineTo(x2 - 8, y2 - 4.5);
        ctx.lineTo(x2 - 8, y2 + 4.5);
        ctx.closePath();
        ctx.fill();
      }

      if (protoSourceRef.current && protoCursorRef.current) {
        const c1 = protoSourceRef.current.getCenterPoint();
        const x1 = c1.x * zoom + vpt[4];
        const y1 = c1.y * zoom + vpt[5];
        const { x: x2, y: y2 } = protoCursorRef.current;

        ctx.beginPath();
        ctx.moveTo(x1, y1);
        ctx.bezierCurveTo(x1 + 70, y1, x2 - 70, y2, x2, y2);
        ctx.strokeStyle = '#30D158';
        ctx.lineWidth = 2;
        ctx.setLineDash([5, 4]);
        ctx.stroke();
        ctx.setLineDash([]);
        ctx.beginPath();
        ctx.arc(x2, y2, 4.5, 0, Math.PI * 2);
        ctx.fillStyle = '#30D158';
        ctx.fill();
      }
      ctx.restore();
    }

    // 5. Interactive Vector Vertex Handles (Point-Edit Mode)
    if (toolRef.current === 'point-edit') {
      const activeObj = canvas.getActiveObject();
      if (activeObj && (activeObj.type === 'polygon' || activeObj.type === 'line')) {
        const pts =
          activeObj.type === 'polygon'
            ? getPolygonWorldPoints(activeObj as unknown as Polygon)
            : getLineWorldPoints(activeObj as unknown as Line);

        if (pts.length >= 2) {
          ctx.save();
          // Draw vector wireframe
          ctx.beginPath();
          pts.forEach((p, i) => {
            const sx = p.x * zoom + vpt[4];
            const sy = p.y * zoom + vpt[5];
            if (i === 0) ctx.moveTo(sx, sy);
            else ctx.lineTo(sx, sy);
          });
          if (activeObj.type === 'polygon') ctx.closePath();
          ctx.strokeStyle = '#0A84FF';
          ctx.lineWidth = 1.5;
          ctx.stroke();

          // Draw draggable corner vertices
          pts.forEach((p, idx) => {
            const sx = p.x * zoom + vpt[4];
            const sy = p.y * zoom + vpt[5];
            ctx.beginPath();
            ctx.arc(sx, sy, 6, 0, Math.PI * 2);
            ctx.fillStyle = draggingVertexIndexRef.current === idx ? '#007AFF' : '#FFFFFF';
            ctx.fill();
            ctx.lineWidth = 2;
            ctx.strokeStyle = '#007AFF';
            ctx.stroke();

            ctx.font = '600 9px "JetBrains Mono", monospace';
            ctx.fillStyle = '#007AFF';
            ctx.fillText(`P${idx + 1}`, sx + 8, sy - 6);
          });
          ctx.restore();
        }
      }
    }

    // 6. Interactive 4-Corner Radius Drag Points (All Components, Assets, Shapes, Images & Select All)
    if (toolRef.current === 'select' && !cropTargetRef.current) {
      const activeObj = canvas.getActiveObject() as StudioFabricObject | undefined;
      if (activeObj && supportsCornerRadiusObject(activeObj)) {
        const isMulti =
          activeObj.type === 'activeselection' || activeObj.type === 'activeSelection';
        const box = cornerDragRef.current ? cornerDragRef.current.box : activeObj.getBoundingRect();
        if (box.width * zoom >= 26 && box.height * zoom >= 26) {
          let radii: CornerRadii;
          if (isMulti) {
            const firstEligible = (activeObj as unknown as ActiveSelection)
              .getObjects()
              .find((c) => supportsCornerRadiusObject(c)) as StudioFabricObject | undefined;
            const r = firstEligible?.rx || 0;
            radii =
              firstEligible?.independentCorners && firstEligible.cornerRadii
                ? firstEligible.cornerRadii
                : { tl: r, tr: r, br: r, bl: r };
          } else if (activeObj.independentCorners && activeObj.cornerRadii) {
            radii = activeObj.cornerRadii;
          } else {
            let r = activeObj.rx || 0;
            if (activeObj.type === 'group' && r === 0) {
              const gw = activeObj.width || 0;
              const gh = activeObj.height || 0;
              const bgRect = (activeObj as unknown as Group)
                .getObjects()
                .find(
                  (c) =>
                    c.type === 'rect' &&
                    (c.width || 0) * Math.abs(c.scaleX || 1) >= gw * 0.85 &&
                    (c.height || 0) * Math.abs(c.scaleY || 1) >= gh * 0.85
                ) as StudioFabricObject | undefined;
              if (bgRect) r = bgRect.rx || 0;
            }
            radii = { tl: r, tr: r, br: r, bl: r };
          }

          const handles = computeCornerHandlePositions(box, radii, zoom);
          const allActive =
            isMulti ||
            allCornersSelectedRef.current ||
            Boolean(cornerDragRef.current?.allCorners);
          const accent = isDarkRef.current ? '#0A84FF' : '#007AFF';

          ctx.save();
          (['tl', 'tr', 'br', 'bl'] as CornerKey[]).forEach((cornerKey) => {
            const pt = handles[cornerKey];
            const sx = pt.x * zoom + vpt[4];
            const sy = pt.y * zoom + vpt[5];
            const isDraggingThis = cornerDragRef.current?.corner === cornerKey;
            const isHovered = hoveredCornerRef.current === cornerKey;
            const highlighted = allActive || isDraggingThis || isHovered;
            const handleR = isDraggingThis ? 6.5 : isHovered ? 6 : 5;

            ctx.save();
            ctx.shadowColor = 'rgba(0, 0, 0, 0.28)';
            ctx.shadowBlur = 4;
            ctx.shadowOffsetY = 1;
            ctx.beginPath();
            ctx.arc(sx, sy, handleR, 0, Math.PI * 2);
            ctx.fillStyle = highlighted ? accent : '#FFFFFF';
            ctx.fill();
            ctx.restore();

            ctx.beginPath();
            ctx.arc(sx, sy, handleR, 0, Math.PI * 2);
            ctx.lineWidth = 1.75;
            ctx.strokeStyle = highlighted ? '#FFFFFF' : accent;
            ctx.stroke();

            // Inner precision dot
            ctx.beginPath();
            ctx.arc(sx, sy, 1.5, 0, Math.PI * 2);
            ctx.fillStyle = highlighted ? '#FFFFFF' : accent;
            ctx.fill();
          });

          // Floating macOS readout pill while dragging a corner radius handle
          if (cornerDragRef.current) {
            const drag = cornerDragRef.current;
            const pt = handles[drag.corner];
            const sx = pt.x * zoom + vpt[4];
            const sy = pt.y * zoom + vpt[5];
            const label = drag.isMulti
              ? `All Corners · ${drag.currentRadius}px (${drag.selectionCount})`
              : drag.allCorners
              ? `All Corners · ${drag.currentRadius}px`
              : `${drag.corner.toUpperCase()} · ${drag.currentRadius}px`;
            ctx.font = '600 11px "Plus Jakarta Sans", -apple-system, sans-serif';
            const tw = ctx.measureText(label).width + 18;
            const pillX = Math.max(8, Math.min(cssW - tw - 8, sx - tw / 2));
            const pillY = Math.max(8, sy - 30);

            ctx.save();
            ctx.shadowColor = 'rgba(0, 0, 0, 0.26)';
            ctx.shadowBlur = 12;
            ctx.shadowOffsetY = 4;
            ctx.fillStyle = isDarkRef.current ? 'rgba(28, 28, 30, 0.92)' : 'rgba(255, 255, 255, 0.95)';
            ctx.beginPath();
            if (ctx.roundRect) ctx.roundRect(pillX, pillY, tw, 22, 8);
            else ctx.rect(pillX, pillY, tw, 22);
            ctx.fill();
            ctx.restore();

            ctx.strokeStyle = accent;
            ctx.lineWidth = 1;
            ctx.beginPath();
            if (ctx.roundRect) ctx.roundRect(pillX, pillY, tw, 22, 8);
            else ctx.rect(pillX, pillY, tw, 22);
            ctx.stroke();

            ctx.fillStyle = isDarkRef.current ? '#FFFFFF' : '#1D1D1F';
            ctx.textAlign = 'center';
            ctx.textBaseline = 'middle';
            ctx.fillText(label, pillX + tw / 2, pillY + 11);
          }

          ctx.restore();
        }
      }
    }

    // 7. Vector Pen Tool Live Nodes & Rubber-Band Preview
    if (toolRef.current === 'pen' && penPointsRef.current.length > 0) {
      const pts = penPointsRef.current;
      const accent = isDarkRef.current ? '#0A84FF' : '#007AFF';
      ctx.save();
      ctx.strokeStyle = accent;
      ctx.lineWidth = 2;
      ctx.beginPath();
      pts.forEach((pt, idx) => {
        const sx = pt.x * zoom + vpt[4];
        const sy = pt.y * zoom + vpt[5];
        if (idx === 0) ctx.moveTo(sx, sy);
        else ctx.lineTo(sx, sy);
      });
      ctx.stroke();

      if (penCursorRef.current) {
        const last = pts[pts.length - 1];
        const cur = penCursorRef.current;
        ctx.save();
        ctx.setLineDash([5, 4]);
        ctx.beginPath();
        ctx.moveTo(last.x * zoom + vpt[4], last.y * zoom + vpt[5]);
        ctx.lineTo(cur.x * zoom + vpt[4], cur.y * zoom + vpt[5]);
        ctx.stroke();
        ctx.restore();
      }

      pts.forEach((pt, idx) => {
        const sx = pt.x * zoom + vpt[4];
        const sy = pt.y * zoom + vpt[5];
        ctx.beginPath();
        ctx.arc(sx, sy, idx === 0 ? 5.5 : 4.5, 0, Math.PI * 2);
        ctx.fillStyle = idx === 0 ? accent : '#FFFFFF';
        ctx.fill();
        ctx.lineWidth = 1.8;
        ctx.strokeStyle = idx === 0 ? '#FFFFFF' : accent;
        ctx.stroke();
      });
      ctx.restore();
    }

    // 8. Color Eyedropper Live Loupe Ring
    if (toolRef.current === 'eyedropper' && eyedropperPreviewRef.current) {
      const { x, y, hex } = eyedropperPreviewRef.current;
      ctx.save();
      ctx.beginPath();
      ctx.arc(x, y, 22, 0, Math.PI * 2);
      ctx.lineWidth = 6;
      ctx.strokeStyle = hex;
      ctx.stroke();
      ctx.lineWidth = 1.5;
      ctx.strokeStyle = '#FFFFFF';
      ctx.stroke();

      const badgeW = 68;
      const bx = Math.max(8, Math.min(cssW - badgeW - 8, x - badgeW / 2));
      const by = Math.max(8, y - 48);
      ctx.fillStyle = isDarkRef.current ? 'rgba(28,28,30,0.92)' : 'rgba(255,255,255,0.95)';
      ctx.beginPath();
      if (ctx.roundRect) ctx.roundRect(bx, by, badgeW, 20, 6);
      else ctx.rect(bx, by, badgeW, 20);
      ctx.fill();
      ctx.strokeStyle = 'rgba(128,128,136,0.35)';
      ctx.lineWidth = 1;
      ctx.stroke();
      ctx.font = '600 10px "JetBrains Mono", monospace';
      ctx.fillStyle = isDarkRef.current ? '#FFFFFF' : '#1D1D1F';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(hex.toUpperCase(), bx + badgeW / 2, by + 10);
      ctx.restore();
    }
  }, []);

  // Re-render overlay when theme or layout grid config switches
  useEffect(() => {
    layoutGridConfigRef.current = layoutGridConfig;
    renderOverlay();
  }, [isDark, layoutGridConfig, renderOverlay]);

  const syncMinimapSnapshot = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas || !minimapOpenRef.current) return;
    const allObjs = canvas.getObjects() as StudioFabricObject[];
    const vpt = canvas.viewportTransform || [1, 0, 0, 1, 0, 0];
    const z = Math.max(0.05, canvas.getZoom());
    const items: MinimapWorldItem[] = [];

    for (const o of allObjs) {
      if (o.excludeFromExport || o.visible === false) continue;
      const isAB = isArtboardObject(o);
      const b = isAB
        ? {
            left: o.left || 0,
            top: o.top || 0,
            width: o.width || 393,
            height: o.height || 852,
          }
        : o.getBoundingRect();
      items.push({
        id: o.id || `item_${items.length}`,
        name: o.name || (isAB ? 'Screen' : o.type || 'Layer'),
        left: b.left,
        top: b.top,
        width: b.width,
        height: b.height,
        fill: typeof o.fill === 'string' && o.fill !== 'transparent' ? o.fill : isAB ? '#1C1C1E' : '#0A84FF',
        isArtboard: isAB,
        isActive: isAB && o.id === activeArtboardIdRef.current,
      });
    }

    setMinimapData({
      items,
      viewport: {
        left: -vpt[4] / z,
        top: -vpt[5] / z,
        width: canvas.getWidth() / z,
        height: canvas.getHeight() / z,
      },
    });
  }, []);

  useEffect(() => {
    minimapOpenRef.current = minimapOpen;
    if (minimapOpen) {
      syncMinimapSnapshot();
    }
  }, [minimapOpen, syncMinimapSnapshot]);

  // Sync React inspector, layers, and artboard summaries from Fabric canvas
  const syncCanvasUI = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const allObjs = canvas.getObjects() as StudioFabricObject[];
    const active = canvas.getActiveObject();

    // Update counters safely
    let maxObj = objectCounterRef.current - 1;
    let maxAB = artboardCounterRef.current;
    for (const o of allObjs) {
      if (typeof o.id === 'string') {
        const mObj = o.id.match(/^(?:obj|img)_(\d+)$/);
        if (mObj) maxObj = Math.max(maxObj, parseInt(mObj[1], 10));
        const mAB = o.id.match(/^artboard_(\d+)$/);
        if (mAB) maxAB = Math.max(maxAB, parseInt(mAB[1], 10));
      }
    }
    objectCounterRef.current = Math.max(objectCounterRef.current, maxObj + 1);
    artboardCounterRef.current = Math.max(artboardCounterRef.current, maxAB);

    // Artboards
    const abObjs = allObjs.filter((o) => isArtboardObject(o));
    const abList = abObjs.map(extractArtboardSummary);
    setArtboards(abList);

    const currentAB =
      abList.find((a) => a.id === activeArtboardIdRef.current) || abList[0] || null;
    if (currentAB) {
      activeArtboardIdRef.current = currentAB.id;
    }
    setActiveArtboard(currentAB);

    // Layers (topmost first)
    const layerItems: LayerItem[] = [];
    for (let i = allObjs.length - 1; i >= 0; i--) {
      const obj = allObjs[i];
      if (obj.excludeFromExport) continue;
      const isAB = isArtboardObject(obj);
      const isSel = isAB
        ? !active && obj.id === activeArtboardIdRef.current
        : active === obj;
      layerItems.push({
        id: obj.id || `layer_${i}`,
        name: obj.name || obj.type || 'Layer',
        type: obj.type || 'object',
        customType: obj.customType,
        isArtboard: isAB,
        visible: obj.visible !== false,
        locked: !isAB && obj.selectable === false,
        isSelected: isSel,
        hasProtoLink: Boolean(obj.protoTargetId),
        zIndex: i,
        children: obj.type === 'group' ? extractGroupChildren(obj) : undefined,
      });
    }
    setLayers(layerItems);
    setSelected(extractSelectedState(active));
    renderOverlay();
    syncMinimapSnapshot();
  }, [renderOverlay, syncMinimapSnapshot]);

  // History persistence
  const updateHistoryFlags = useCallback(() => {
    setCanUndo(historyIndexRef.current > 0);
    setCanRedo(historyIndexRef.current < historyRef.current.length - 1);
  }, []);

  const saveHistory = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas || isProcessingHistoryRef.current) return;
    const json = JSON.stringify(canvas.toJSON());
    if (historyIndexRef.current < historyRef.current.length - 1) {
      historyRef.current = historyRef.current.slice(0, historyIndexRef.current + 1);
    }
    historyRef.current.push(json);
    if (historyRef.current.length > HISTORY_MAX) {
      historyRef.current.shift();
    } else {
      historyIndexRef.current = historyRef.current.length - 1;
    }
    updateHistoryFlags();
    try {
      localStorage.setItem(STORAGE_KEY, json);
    } catch {}
  }, [updateHistoryFlags]);

  const saveHistoryDebounced = useCallback(
    (delay = 320) => {
      if (historyTimerRef.current) clearTimeout(historyTimerRef.current);
      historyTimerRef.current = setTimeout(saveHistory, delay);
    },
    [saveHistory]
  );

  const loadHistorySnapshot = useCallback(
    async (json: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      isProcessingHistoryRef.current = true;
      canvas.discardActiveObject();
      smartGuideLinesRef.current = [];
      try {
        await canvas.loadFromJSON(json);
        (canvas.getObjects() as StudioFabricObject[]).forEach((o) => {
          if (isArtboardObject(o)) {
            o.set({ selectable: false, evented: false });
          }
        });
        canvas.requestRenderAll();
        try {
          localStorage.setItem(STORAGE_KEY, json);
        } catch {}
      } finally {
        isProcessingHistoryRef.current = false;
        updateHistoryFlags();
        syncCanvasUI();
      }
    },
    [syncCanvasUI, updateHistoryFlags]
  );

  const handleUndo = useCallback(() => {
    if (historyIndexRef.current <= 0) return;
    historyIndexRef.current -= 1;
    void loadHistorySnapshot(historyRef.current[historyIndexRef.current]);
  }, [loadHistorySnapshot]);

  const handleRedo = useCallback(() => {
    if (historyIndexRef.current >= historyRef.current.length - 1) return;
    historyIndexRef.current += 1;
    void loadHistorySnapshot(historyRef.current[historyIndexRef.current]);
  }, [loadHistorySnapshot]);

  // Viewport helpers
  const syncGridBackground = useCallback(() => {
    const canvas = fabricRef.current;
    const wrapper = wrapperRef.current;
    if (!canvas || !wrapper) return;
    const vpt = canvas.viewportTransform;
    if (vpt) {
      wrapper.style.backgroundPosition = `${vpt[4]}px ${vpt[5]}px`;
    }
  }, []);

  const handleZoomToFit = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const abObjs = (canvas.getObjects() as StudioFabricObject[]).filter((o) => isArtboardObject(o));
    const boxes = abObjs.map((ab) => ({
      left: ab.left || 0,
      top: ab.top || 0,
      width: ab.width || 393,
      height: ab.height || 852,
    }));
    const fit = computeZoomToFit(boxes, canvas.getWidth(), canvas.getHeight(), 120, 1.15);
    if (!fit) return;
    canvas.setZoom(fit.zoom);
    const vpt = canvas.viewportTransform.slice() as [number, number, number, number, number, number];
    vpt[4] = fit.panX;
    vpt[5] = fit.panY;
    canvas.setViewportTransform(vpt);
    syncGridBackground();
    setZoomPercent(Math.round(fit.zoom * 100));
    canvas.requestRenderAll();
    renderOverlay();
  }, [renderOverlay, syncGridBackground]);

  const handleZoomBy = useCallback(
    (factor: number) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const nextZoom = Math.max(0.1, Math.min(8, canvas.getZoom() * factor));
      canvas.zoomToPoint(new Point(canvas.getWidth() / 2, canvas.getHeight() / 2), nextZoom);
      syncGridBackground();
      setZoomPercent(Math.round(nextZoom * 100));
      renderOverlay();
    },
    [renderOverlay, syncGridBackground]
  );

  const handleResetZoom100 = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    canvas.zoomToPoint(new Point(canvas.getWidth() / 2, canvas.getHeight() / 2), 1);
    syncGridBackground();
    setZoomPercent(100);
    renderOverlay();
    syncMinimapSnapshot();
  }, [renderOverlay, syncGridBackground, syncMinimapSnapshot]);

  const handlePanToWorldPoint = useCallback(
    (worldX: number, worldY: number) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const z = canvas.getZoom();
      const vpt = canvas.viewportTransform.slice() as [
        number,
        number,
        number,
        number,
        number,
        number,
      ];
      vpt[4] = canvas.getWidth() / 2 - worldX * z;
      vpt[5] = canvas.getHeight() / 2 - worldY * z;
      canvas.setViewportTransform(vpt);
      syncGridBackground();
      canvas.requestRenderAll();
      renderOverlay();
      syncMinimapSnapshot();
    },
    [renderOverlay, syncGridBackground, syncMinimapSnapshot]
  );

  const handleFocusArtboard = useCallback(
    (artboardId: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const ab = (canvas.getObjects() as StudioFabricObject[]).find(
        (o) => isArtboardObject(o) && o.id === artboardId
      );
      if (!ab) return;
      activeArtboardIdRef.current = artboardId;
      canvas.discardActiveObject();
      const cx = (ab.left || 0) + (ab.width || 393) / 2;
      const cy = (ab.top || 0) + (ab.height || 852) / 2;
      handlePanToWorldPoint(cx, cy);
      syncCanvasUI();
    },
    [handlePanToWorldPoint, syncCanvasUI]
  );

  // Active Screen Frame center helper for inserting shapes/UI kit cleanly inside the frame
  const getInsertPoint = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return { x: 300, y: 300 };
    const ab = (canvas.getObjects() as StudioFabricObject[]).find(
      (o) => isArtboardObject(o) && o.id === activeArtboardIdRef.current
    );
    if (ab) {
      return {
        x: Math.round((ab.left || 0) + (ab.width || 393) / 2),
        y: Math.round((ab.top || 0) + (ab.height || 852) / 2),
      };
    }
    const vpt = canvas.viewportTransform;
    const z = canvas.getZoom();
    return {
      x: Math.round(-vpt[4] / z + canvas.getWidth() / (2 * z)),
      y: Math.round(-vpt[5] / z + canvas.getHeight() / (2 * z)),
    };
  }, []);

  // Load Starter Template
  const loadTemplate = useCallback(
    (templateId: TemplateId, notify = true) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      isProcessingHistoryRef.current = true;
      canvas.clear();
      objectCounterRef.current = 1;
      artboardCounterRef.current = 1;
      protoSourceRef.current = null;

      const { artboards: abs, elements } = buildTemplateObjects(templateId, nextObjId);
      artboardCounterRef.current = abs.length;
      abs.forEach((ab) => canvas.add(ab));
      elements.forEach((el) => canvas.add(el));
      if (abs[0]) {
        activeArtboardIdRef.current = (abs[0] as StudioFabricObject).id || 'artboard_1';
      }

      isProcessingHistoryRef.current = false;
      historyRef.current = [];
      historyIndexRef.current = -1;
      canvas.requestRenderAll();
      handleZoomToFit();
      syncCanvasUI();
      saveHistory();
      if (notify) {
        showToast('Template loaded onto canvas', 'success');
      }
    },
    [handleZoomToFit, nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  // Create Custom Project from New Project Studio Modal
  const createCustomProject = useCallback(
    (spec: NewProjectSpec) => {
      if (spec.starterTemplateId) {
        loadTemplate(spec.starterTemplateId, false);
        setProjectTitle(spec.name);
        showToast(`Created "${spec.name}"`, 'success');
        return;
      }

      const canvas = fabricRef.current;
      if (!canvas) return;
      isProcessingHistoryRef.current = true;
      canvas.clear();
      objectCounterRef.current = 1;
      artboardCounterRef.current = 1;
      protoSourceRef.current = null;

      const w = Math.max(64, Math.min(8192, Math.round(spec.widthPx)));
      const h = Math.max(64, Math.min(8192, Math.round(spec.heightPx)));
      const bgFill = resolveNewProjectBackgroundFill(spec.backgroundMode, spec.customBgHex);
      const isDarkBg =
        spec.backgroundMode === 'dark' ||
        (spec.backgroundMode === 'custom' &&
          parseInt(bgFill.slice(1, 3), 16) * 0.299 +
            parseInt(bgFill.slice(3, 5), 16) * 0.587 +
            parseInt(bgFill.slice(5, 7), 16) * 0.114 <
            128);
      const radius = w <= 500 && h >= 600 ? 36 : 0;

      const makeFrame = (id: string, name: string, left: number, top: number) => {
        const frame = new Rect({
          left,
          top,
          width: w,
          height: h,
          fill: bgFill,
          stroke: spec.backgroundMode === 'transparent' ? 'rgba(142,142,147,0.45)' : undefined,
          strokeWidth: spec.backgroundMode === 'transparent' ? 1.5 : 0,
          strokeDashArray: spec.backgroundMode === 'transparent' ? [8, 6] : undefined,
          rx: radius,
          ry: radius,
          selectable: false,
          evented: false,
          shadow: new Shadow({ color: 'rgba(0,0,0,0.28)', blur: 42, offsetX: 0, offsetY: 16 }),
        }) as StudioFabricObject;
        frame.id = id;
        frame.name = name;
        frame.isArtboard = true;
        return frame;
      };

      const startX = 120;
      const startY = 80;
      const ab1 = makeFrame('artboard_1', spec.artboards ? 'Artboard 1' : spec.name, startX, startY);
      canvas.add(ab1);
      artboardCounterRef.current = 1;
      activeArtboardIdRef.current = 'artboard_1';

      if (spec.artboards) {
        const gap = Math.max(64, Math.round(Math.min(w, 180) * 0.25));
        const ab2 = makeFrame('artboard_2', 'Artboard 2', startX + w + gap, startY);
        canvas.add(ab2);
        artboardCounterRef.current = 2;
      }

      // Optional starter scaffold when user picked a gallery template card
      if (spec.scaffoldKind) {
        const fg = isDarkBg ? '#FFFFFF' : '#1D1D1F';
        const muted = isDarkBg ? '#A1A1AA' : '#6E6E73';
        const pad = Math.round(Math.min(w, h) * 0.08);

        const accentCard = new Rect({
          left: startX + pad,
          top: startY + pad,
          width: Math.max(120, w - pad * 2),
          height: Math.max(100, Math.round(h * 0.44)),
          rx: Math.round(Math.min(w, h) * 0.03),
          ry: Math.round(Math.min(w, h) * 0.03),
          fill: createLinearGradientFill('#007AFF', '#5E5CE6', 135),
        }) as StudioFabricObject;
        accentCard.id = nextObjId();
        accentCard.name = 'Hero Surface';

        const heading = new IText(spec.name, {
          left: startX + pad,
          top: startY + pad + Math.round(h * 0.5),
          fontSize: Math.max(22, Math.min(72, Math.round(Math.min(w, h) * 0.068))),
          fontFamily:
            '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif',
          fontWeight: '700',
          fill: fg,
        }) as StudioFabricObject;
        heading.id = nextObjId();
        heading.name = 'Headline';

        const sub = new IText(
          `${w} × ${h} px · ${spec.dpi} ${spec.dpiUnit === 'ppi' ? 'PPI' : 'PPCM'} · ${spec.colorMode} ${spec.colorProfile}`,
          {
            left: startX + pad,
            top: startY + pad + Math.round(h * 0.5) + Math.max(32, Math.min(92, Math.round(Math.min(w, h) * 0.095))),
            fontSize: Math.max(13, Math.min(28, Math.round(Math.min(w, h) * 0.028))),
            fontFamily:
              '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif',
            fontWeight: '500',
            fill: muted,
          }
        ) as StudioFabricObject;
        sub.id = nextObjId();
        sub.name = 'Document Spec Subtitle';

        canvas.add(accentCard, heading, sub);
      }

      setProjectTitle(spec.name);
      isProcessingHistoryRef.current = false;
      historyRef.current = [];
      historyIndexRef.current = -1;
      canvas.requestRenderAll();
      handleZoomToFit();
      syncCanvasUI();
      saveHistory();
      showToast(
        `Created "${spec.name}" (${w} × ${h} px · ${spec.colorMode} ${spec.colorProfile})`,
        'success'
      );
    },
    [handleZoomToFit, loadTemplate, nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  // Keep modal-open refs synced for global keydown handler
  useEffect(() => {
    chromaOpenRef.current = chromaOpen;
  }, [chromaOpen]);
  useEffect(() => {
    tokensOpenRef.current = tokensOpen;
  }, [tokensOpen]);
  useEffect(() => {
    shortcutsOpenRef.current = shortcutsOpen;
  }, [shortcutsOpen]);

  // Tool switching
  const selectTool = useCallback(
    (tool: StudioTool) => {
      const canvas = fabricRef.current;
      toolRef.current = tool;
      setCurrentTool(tool);
      if (tool !== 'proto') {
        protoSourceRef.current = null;
        protoCursorRef.current = null;
      }
      if (tool !== 'pen') {
        penPointsRef.current = [];
        penCursorRef.current = null;
      }
      if (tool !== 'eyedropper') {
        eyedropperPreviewRef.current = null;
      }
      if (!canvas) return;

      canvas.uniformScaling = tool === 'scale';

      if (tool === 'draw') {
        canvas.isDrawingMode = true;
        const brush = new PencilBrush(canvas);
        brush.color = brushColor;
        brush.width = brushWidth;
        canvas.freeDrawingBrush = brush;
        canvas.selection = false;
      } else {
        canvas.isDrawingMode = false;
        canvas.selection = tool === 'select' || tool === 'scale';
        canvas.defaultCursor =
          tool === 'pan'
            ? 'grab'
            : tool === 'zoom'
            ? 'zoom-in'
            : tool === 'scale'
            ? 'nwse-resize'
            : tool === 'eraser'
            ? 'cell'
            : tool === 'proto' ||
              tool === 'point-edit' ||
              tool === 'pen' ||
              tool === 'eyedropper' ||
              tool === 'comment'
            ? 'crosshair'
            : 'default';
      }

      if (tool === 'proto') {
        showToast('Prototype mode: click an element, then click its target Screen Frame');
      } else if (tool === 'point-edit') {
        showToast('Point Edit mode: drag any vertex handle or adjust coordinates in Points & px');
      } else if (tool === 'pan') {
        showToast('Hand tool active — drag anywhere to pan the canvas');
      } else if (tool === 'scale') {
        showToast('Proportional Scale tool active — drag corners to scale uniformly');
      } else if (tool === 'pen') {
        showToast('Vector Pen: click to place points, click start node or press Enter to finish');
      } else if (tool === 'eraser') {
        showToast('Eraser active — click or drag over layers to erase');
      } else if (tool === 'eyedropper') {
        showToast('Eyedropper active — click anywhere on the canvas to sample color');
      } else if (tool === 'zoom') {
        showToast('Zoom tool active — click to zoom in, Option+Click to zoom out');
      } else if (tool === 'comment') {
        showToast('Comment Pin tool — click anywhere on a screen to drop a note');
      }
      renderOverlay();
    },
    [brushColor, brushWidth, renderOverlay, showToast]
  );

  // Commit current Vector Pen anchor points into an editable Polygon or Line
  const finishPenPath = useCallback(() => {
    const canvas = fabricRef.current;
    const pts = penPointsRef.current;
    penPointsRef.current = [];
    penCursorRef.current = null;
    if (!canvas || pts.length < 2) {
      renderOverlay();
      return;
    }
    let created: StudioFabricObject;
    if (pts.length === 2) {
      created = new Line([pts[0].x, pts[0].y, pts[1].x, pts[1].y], {
        stroke: '#007AFF',
        strokeWidth: 3,
        strokeLineCap: 'round',
      }) as unknown as StudioFabricObject;
      created.name = 'Pen Line';
      created.customType = 'line';
    } else {
      const minX = Math.min(...pts.map((p) => p.x));
      const minY = Math.min(...pts.map((p) => p.y));
      const relPts = pts.map((p) => ({ x: p.x - minX, y: p.y - minY }));
      created = new Polygon(relPts, {
        left: minX,
        top: minY,
        fill: 'rgba(0, 122, 255, 0.22)',
        stroke: '#007AFF',
        strokeWidth: 2,
        strokeUniform: true,
        objectCaching: false,
      }) as unknown as StudioFabricObject;
      created.name = 'Vector Path';
      created.customType = 'polygon';
    }
    created.id = nextObjId();
    canvas.add(created);
    canvas.setActiveObject(created);
    selectTool('select');
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast('Vector path created', 'success');
  }, [nextObjId, renderOverlay, saveHistory, selectTool, showToast, syncCanvasUI]);

  useEffect(() => {
    finishPenPathRef.current = finishPenPath;
  }, [finishPenPath]);

  useEffect(() => {
    tutorialOpenRef.current = tutorialOpen;
  }, [tutorialOpen]);

  useEffect(() => {
    onboardingOpenRef.current = onboardingTourOpen;
  }, [onboardingTourOpen]);

  useEffect(() => {
    versionHistoryOpenRef.current = versionHistoryOpen;
  }, [versionHistoryOpen]);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const seen = Boolean(localStorage.getItem(ONBOARDING_TOUR_STORAGE_KEY));
    const storedHover = localStorage.getItem(HOVER_GUIDE_STORAGE_KEY);
    const storedSnapshots = parseStoredSnapshots(
      localStorage.getItem(VERSION_SNAPSHOTS_STORAGE_KEY)
    );
    const search = window.location.search;
    const raf = window.requestAnimationFrame(() => {
      if (storedHover === '0') {
        setHoverGuideEnabled(false);
      }
      if (storedSnapshots.length > 0) {
        setVersionSnapshots(storedSnapshots);
      }
      if (search.includes('tour=1')) {
        setOnboardingTourOpen(true);
      } else if (shouldAutoShowOnboardingTour({ hasSeenTour: seen, searchQuery: search })) {
        setShowWelcomeBanner(true);
      }
    });
    return () => window.cancelAnimationFrame(raf);
  }, []);

  const toggleHoverGuideEnabled = useCallback(() => {
    setHoverGuideEnabled((prev) => {
      const next = !prev;
      try {
        localStorage.setItem(HOVER_GUIDE_STORAGE_KEY, next ? '1' : '0');
      } catch {}
      showToast(
        next
          ? 'Live Hover Guide Tour enabled — hover any tool to inspect'
          : 'Hover Guide overlays paused'
      );
      return next;
    });
  }, [showToast]);

  const openOnboardingTour = useCallback(() => {
    if (typeof window !== 'undefined') {
      localStorage.setItem(ONBOARDING_TOUR_STORAGE_KEY, '1');
      localStorage.setItem(HOVER_GUIDE_STORAGE_KEY, '1');
    }
    setShowWelcomeBanner(false);
    setHoverGuideEnabled(true);
    setTourHudOpen(true);
    showToast('Interactive Guide Tour active — hover any tool on screen to inspect', 'info');
  }, [showToast]);

  const closeOnboardingTour = useCallback(() => {
    if (typeof window !== 'undefined') {
      localStorage.setItem(ONBOARDING_TOUR_STORAGE_KEY, '1');
    }
    setShowWelcomeBanner(false);
    setOnboardingTourOpen(false);
  }, []);

  const handleToggleLayoutGrid = useCallback(() => {
    setLayoutGridConfig((prev) => {
      const next = { ...prev, enabled: !prev.enabled };
      showToast(
        next.enabled
          ? `Layout Grid enabled (${next.columns}-col + Safe Areas)`
          : 'Layout Grid hidden'
      );
      return next;
    });
  }, [showToast]);

  const handleSaveVersionSnapshot = useCallback(
    (name: string, note: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const allObjs = canvas.getObjects() as StudioFabricObject[];
      const abCount = allObjs.filter((o) => isArtboardObject(o)).length;
      const layerCount = allObjs.filter((o) => !isArtboardObject(o) && !o.excludeFromExport).length;
      const snap = createVersionSnapshot({
        name,
        note,
        projectTitle,
        artboardCount: abCount,
        layerCount,
        canvasJson: JSON.stringify(canvas.toJSON()),
      });
      setVersionSnapshots((prev) => {
        const next = addVersionSnapshot(prev, snap);
        try {
          localStorage.setItem(VERSION_SNAPSHOTS_STORAGE_KEY, JSON.stringify(next));
        } catch {}
        return next;
      });
      showToast(`Saved checkpoint "${snap.name}"`, 'success');
    },
    [projectTitle, showToast]
  );

  const handleRestoreVersionSnapshot = useCallback(
    async (snap: WorkspaceVersionSnapshot) => {
      saveHistory();
      await loadHistorySnapshot(snap.canvasJson);
      saveHistory();
      setVersionHistoryOpen(false);
      showToast(`Restored checkpoint "${snap.name}"`, 'success');
    },
    [loadHistorySnapshot, saveHistory, showToast]
  );

  const handleDownloadVersionSnapshot = useCallback((snap: WorkspaceVersionSnapshot) => {
    const blob = new Blob([snap.canvasJson], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${snap.name.toLowerCase().replace(/[^a-z0-9-_]+/g, '_')}.oscln`;
    a.click();
    URL.revokeObjectURL(url);
  }, []);

  const handleDeleteVersionSnapshot = useCallback(
    (id: string) => {
      setVersionSnapshots((prev) => {
        const next = deleteVersionSnapshot(prev, id);
        try {
          localStorage.setItem(VERSION_SNAPSHOTS_STORAGE_KEY, JSON.stringify(next));
        } catch {}
        return next;
      });
      showToast('Checkpoint deleted');
    },
    [showToast]
  );

  // Sync Pencil Brush changes
  useEffect(() => {
    const canvas = fabricRef.current;
    if (canvas && canvas.freeDrawingBrush) {
      canvas.freeDrawingBrush.color = brushColor;
      canvas.freeDrawingBrush.width = brushWidth;
    }
  }, [brushColor, brushWidth]);

  // Add Shapes, Text, Artboards, UI Kit, Icons, Images
  const addArtboard = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const abObjs = (canvas.getObjects() as StudioFabricObject[]).filter((o) => isArtboardObject(o));
    const lastAB = abObjs[abObjs.length - 1];
    const nextNum = ++artboardCounterRef.current;
    const newAB = new Rect({
      left: lastAB ? (lastAB.left || 0) + (lastAB.width || 393) + 100 : 120,
      top: lastAB ? lastAB.top || 80 : 80,
      width: 393,
      height: 852,
      fill: '#1C1C1E',
      rx: 36,
      ry: 36,
      selectable: false,
      evented: false,
      shadow: new Shadow({ color: 'rgba(0,0,0,0.32)', blur: 48, offsetX: 0, offsetY: 18 }),
    }) as StudioFabricObject;
    newAB.id = `artboard_${nextNum}`;
    newAB.name = `Screen ${nextNum}`;
    newAB.isArtboard = true;

    canvas.add(newAB);
    canvas.sendObjectToBack(newAB);
    activeArtboardIdRef.current = newAB.id;
    canvas.discardActiveObject();
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(`Added ${newAB.name}`, 'success');
  }, [saveHistory, showToast, syncCanvasUI]);

  const addShape = useCallback(
    (shape: ShapeType) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const center = getInsertPoint();
      const id = nextObjId();
      let obj: StudioFabricObject;

      if (shape === 'rect') {
        obj = new Rect({
          left: center.x - 60,
          top: center.y - 45,
          width: 120,
          height: 90,
          fill: '#0A84FF',
          rx: 14,
          ry: 14,
        }) as StudioFabricObject;
        obj.name = 'Rectangle';
      } else if (shape === 'circle') {
        obj = new Circle({
          left: center.x - 50,
          top: center.y - 50,
          radius: 50,
          fill: '#0A84FF',
        }) as StudioFabricObject;
        obj.name = 'Circle';
      } else if (shape === 'triangle') {
        obj = new Triangle({
          left: center.x - 50,
          top: center.y - 45,
          width: 100,
          height: 90,
          fill: '#34C759',
        }) as StudioFabricObject;
        obj.name = 'Triangle';
      } else if (shape === 'polygon') {
        obj = new Polygon(generateRegularPolygonPoints(6, 52), {
          left: center.x - 52,
          top: center.y - 52,
          fill: '#5856D6',
        }) as StudioFabricObject;
        obj.name = 'Hexagon';
        obj.numPoints = 6;
      } else if (shape === 'pill') {
        obj = new Rect({
          left: center.x - 84,
          top: center.y - 24,
          width: 168,
          height: 48,
          fill: '#0A84FF',
          rx: 24,
          ry: 24,
        }) as StudioFabricObject;
        obj.name = 'Capsule Pill';
      } else if (shape === 'ring') {
        obj = new Circle({
          left: center.x - 48,
          top: center.y - 48,
          radius: 48,
          fill: 'transparent',
          stroke: '#0A84FF',
          strokeWidth: 10,
        }) as StudioFabricObject;
        obj.name = 'Ring Donut';
      } else if (shape === 'line') {
        obj = new Line([center.x - 80, center.y, center.x + 80, center.y], {
          stroke: '#0A84FF',
          strokeWidth: 3,
          strokeLineCap: 'round',
        }) as StudioFabricObject;
        obj.name = 'Line';
      } else if (shape === 'arrow') {
        obj = new Path('M 0 12 L 128 12 M 116 2 L 128 12 L 116 22', {
          left: center.x - 64,
          top: center.y - 12,
          fill: 'transparent',
          stroke: '#0A84FF',
          strokeWidth: 3,
          strokeLineCap: 'round',
          strokeLineJoin: 'round',
        }) as StudioFabricObject;
        obj.name = 'Arrow Vector';
      } else {
        obj = new Polygon(generateStarPoints(5, 50, 0.48), {
          left: center.x - 50,
          top: center.y - 50,
          fill: '#FF9500',
        }) as StudioFabricObject;
        obj.name = 'Star';
        obj.numPoints = 5;
      }

      obj.id = id;
      obj.customType = shape;
      canvas.add(obj);
      canvas.setActiveObject(obj);
      selectTool('select');
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [getInsertPoint, nextObjId, saveHistory, selectTool, syncCanvasUI]
  );

  const addText = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const center = getInsertPoint();
    const txt = new IText('Editable Text', {
      left: center.x - 70,
      top: center.y - 16,
      fontSize: 22,
      fontFamily:
        '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif',
      fontWeight: '600',
      fill: '#FFFFFF',
      lineHeight: 1.25,
      charSpacing: 0,
    }) as StudioFabricObject;
    txt.id = nextObjId();
    txt.name = 'Text';
    canvas.add(txt);
    canvas.setActiveObject(txt);
    selectTool('select');
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
  }, [getInsertPoint, nextObjId, saveHistory, selectTool, syncCanvasUI]);

  const addAssetAt = useCallback(
    (
      assetId: string,
      dropPos?: { x: number; y: number },
      arcOptions?: CinematicArcInsertOptions
    ) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const pos = dropPos || getInsertPoint();
      let group: Group | null = null;

      if (assetId.startsWith('nav-')) {
        group = buildBrandBottomNav(assetId, pos, nextObjId, arcOptions);
      } else if (assetId.startsWith('unlock-')) {
        group = buildUnlockScreenGroup(assetId, pos, nextObjId);
      } else if (assetId.startsWith('btn-')) {
        group = buildBrandButton(assetId, pos, nextObjId);
      } else if (assetId.startsWith('oscellion-')) {
        group = buildOscellionAsset(assetId, pos, nextObjId);
      } else {
        group = buildUIKitComponent(assetId, pos, nextObjId);
      }

      if (!group) return;
      canvas.add(group);
      canvas.setActiveObject(group);
      selectTool('select');
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      setMobilePanel('canvas');
      showToast(`Added ${(group as StudioFabricObject).name || 'Component'}`, 'success');
    },
    [getInsertPoint, nextObjId, saveHistory, selectTool, showToast, syncCanvasUI]
  );

  const addUnlockAsScreen = useCallback(
    (unlockId: string) => {
      const canvas = fabricRef.current;
      const spec = UNLOCK_SCREEN_DESIGNS.find((u) => u.id === unlockId);
      if (!canvas || !spec) return;

      const abObjs = (canvas.getObjects() as StudioFabricObject[]).filter((o) => isArtboardObject(o));
      const lastAB = abObjs[abObjs.length - 1];
      const nextNum = ++artboardCounterRef.current;
      const left = lastAB ? (lastAB.left || 0) + (lastAB.width || 393) + 100 : 120;
      const top = lastAB ? lastAB.top || 80 : 80;

      const newAB = new Rect({
        left,
        top,
        width: 393,
        height: 852,
        fill: createLinearGradientFill(spec.bgStart, spec.bgEnd, spec.bgAngle),
        rx: 36,
        ry: 36,
        selectable: false,
        evented: false,
        shadow: new Shadow({ color: 'rgba(0,0,0,0.32)', blur: 48, offsetX: 0, offsetY: 18 }),
      }) as StudioFabricObject;
      newAB.id = `artboard_${nextNum}`;
      newAB.name = `Unlock: ${spec.name}`;
      newAB.isArtboard = true;
      newAB.gradientEnabled = true;
      newAB.gradientStart = spec.bgStart;
      newAB.gradientEnd = spec.bgEnd;
      newAB.gradientAngle = spec.bgAngle;

      isProcessingHistoryRef.current = true;
      canvas.add(newAB);
      canvas.sendObjectToBack(newAB);
      const elements = buildUnlockScreenElements(spec, { x: left, y: top }, nextObjId, false);
      elements.forEach((el) => canvas.add(el));
      activeArtboardIdRef.current = newAB.id;
      canvas.discardActiveObject();
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      handleZoomToFit();
      syncCanvasUI();
      saveHistory();
      setMobilePanel('canvas');
      showToast(`Added "${spec.name}" Unlock Screen`, 'success');
    },
    [handleZoomToFit, nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  const addVectorIcon = useCallback(
    async (svgString: string, name: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const coloredSvg = svgString.replace(/currentColor/g, '#F5F5F7');
      try {
        const { objects, options } = await loadSVGFromString(coloredSvg);
        const validObjects = objects.filter((o): o is FabricObject => Boolean(o));
        if (validObjects.length === 0) return;
        const grouped = util.groupSVGElements(validObjects, options) as StudioFabricObject;
        const center = getInsertPoint();
        grouped.set({
          left: center.x - 16,
          top: center.y - 16,
          fill: 'transparent',
          stroke: '#F5F5F7',
        });
        if (grouped.type === 'group') {
          (grouped as unknown as Group).getObjects().forEach((child) => {
            child.set({ fill: 'transparent', stroke: '#F5F5F7' });
          });
        }
        grouped.scaleToWidth(32);
        grouped.id = nextObjId();
        grouped.name = `${name} Icon`;
        grouped.customType = 'icon';
        canvas.add(grouped);
        canvas.setActiveObject(grouped);
        selectTool('select');
        canvas.requestRenderAll();
        syncCanvasUI();
        saveHistory();
        setMobilePanel('canvas');
        showToast(`Inserted ${name} icon`, 'success');
      } catch {
        showToast('Could not parse SVG icon', 'error');
      }
    },
    [getInsertPoint, nextObjId, saveHistory, selectTool, showToast, syncCanvasUI]
  );

  const handleImageUpload = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = async () => {
        const dataUrl = reader.result as string;
        const canvas = fabricRef.current;
        if (!canvas || !dataUrl) return;
        try {
          const img = (await FabricImage.fromURL(dataUrl)) as unknown as StudioFabricObject;
          const center = getInsertPoint();
          if ((img.width || 0) > 320) img.scaleToWidth(320);
          img.set({
            left: Math.round(center.x - img.getScaledWidth() / 2),
            top: Math.round(center.y - img.getScaledHeight() / 2),
          });
          img.id = `img_${objectCounterRef.current++}`;
          img.name = file.name.replace(/\.[^/.]+$/, '') || 'Image';
          canvas.add(img);
          canvas.setActiveObject(img);
          selectTool('select');
          canvas.requestRenderAll();
          syncCanvasUI();
          saveHistory();
          showToast('Image imported', 'success');
        } catch {
          showToast('Failed to load image', 'error');
        }
      };
      reader.readAsDataURL(file);
      e.target.value = '';
    },
    [getInsertPoint, saveHistory, selectTool, showToast, syncCanvasUI]
  );

  // Apply rendered Chroma Gradient Studio artwork directly to NexGen Design OS Canvas
  const handleApplyChromaToCanvas = useCallback(
    async (
      dataUrl: string,
      label: string,
      mode: 'layer' | 'selection' | 'artboard',
      meta?: {
        gradientStart?: string;
        gradientEnd?: string;
        gradientAngle?: number;
        isSingleLinear?: boolean;
      }
    ) => {
      const canvas = fabricRef.current;
      if (!canvas || !dataUrl) return;
      try {
        if (mode === 'layer') {
          const img = (await FabricImage.fromURL(dataUrl)) as unknown as StudioFabricObject;
          const center = getInsertPoint();
          const targetW = 345;
          img.scaleToWidth(targetW);
          img.set({
            left: Math.round(center.x - img.getScaledWidth() / 2),
            top: Math.round(center.y - img.getScaledHeight() / 2),
          });
          img.id = nextObjId();
          img.name = label || 'Chroma Gradient';
          img.rx = 20;
          img.ry = 20;
          if (meta) {
            if (meta.gradientStart) img.gradientStart = meta.gradientStart;
            if (meta.gradientEnd) img.gradientEnd = meta.gradientEnd;
            if (typeof meta.gradientAngle === 'number') img.gradientAngle = meta.gradientAngle;
          }
          canvas.add(img);
          canvas.setActiveObject(img);
          selectTool('select');
          canvas.requestRenderAll();
          syncCanvasUI();
          saveHistory();
          setMobilePanel('canvas');
          showToast(`Inserted "${img.name}" layer`, 'success');
          return;
        }

        const imgEl = await new Promise<HTMLImageElement>((resolve, reject) => {
          const el = new window.Image();
          el.onload = () => resolve(el);
          el.onerror = reject;
          el.src = dataUrl;
        });

        if (mode === 'selection') {
          const active = canvas.getActiveObject() as StudioFabricObject | undefined;
          if (!active) {
            showToast('Select a layer first to apply Chroma fill', 'info');
            return;
          }
          const gStart = meta?.gradientStart || '#007AFF';
          const gEnd = meta?.gradientEnd || '#5856D6';
          const gAngle = typeof meta?.gradientAngle === 'number' ? meta.gradientAngle : 135;
          const isSingleLinear = Boolean(meta?.isSingleLinear);
          if (meta) {
            active.gradientStart = gStart;
            active.gradientEnd = gEnd;
            active.gradientAngle = gAngle;
            active.gradientEnabled = isSingleLinear;
          }
          if (active.type === 'image') {
            await (active as unknown as FabricImage).setSrc(dataUrl);
          } else {
            const targetFillObj: StudioFabricObject =
              active.type === 'group'
                ? ((active as unknown as Group)
                    .getObjects()
                    .find(
                      (c) =>
                        c.type === 'rect' ||
                        c.type === 'circle' ||
                        c.type === 'polygon' ||
                        c.type === 'triangle'
                    ) as StudioFabricObject | undefined) || active
                : active;

            if (isSingleLinear && targetFillObj.type !== 'image') {
              const gradFill = createLinearGradientFill(gStart, gEnd, gAngle);
              targetFillObj.set('fill', gradFill);
              targetFillObj.gradientEnabled = true;
              targetFillObj.gradientStart = gStart;
              targetFillObj.gradientEnd = gEnd;
              targetFillObj.gradientAngle = gAngle;
              targetFillObj.dirty = true;
            } else {
              const w = Math.max(1, targetFillObj.width || active.width || 200);
              const h = Math.max(1, targetFillObj.height || active.height || 200);
              const sx = w / Math.max(1, imgEl.naturalWidth);
              const sy = h / Math.max(1, imgEl.naturalHeight);
              const pattern = new Pattern({
                source: imgEl,
                repeat: 'no-repeat',
                patternTransform: [sx, 0, 0, sy, 0, 0],
              });
              targetFillObj.set('fill', pattern);
              targetFillObj.dirty = true;
            }
          }
          active.dirty = true;
          canvas.requestRenderAll();
          syncCanvasUI();
          saveHistory();
          showToast(`Applied "${label}" to selection`, 'success');
          return;
        }

        // mode === 'artboard'
        const ab = (canvas.getObjects() as StudioFabricObject[]).find(
          (o) => isArtboardObject(o) && o.id === activeArtboardIdRef.current
        );
        if (!ab) return;
        const abW = Math.max(1, ab.width || 393);
        const abH = Math.max(1, ab.height || 852);
        const sx = abW / Math.max(1, imgEl.naturalWidth);
        const sy = abH / Math.max(1, imgEl.naturalHeight);
        const pattern = new Pattern({
          source: imgEl,
          repeat: 'no-repeat',
          patternTransform: [sx, 0, 0, sy, 0, 0],
        });
        ab.set('fill', pattern);
        ab.dirty = true;
        canvas.requestRenderAll();
        syncCanvasUI();
        saveHistory();
        showToast(`Applied "${label}" as ${ab.name || 'Frame'} background`, 'success');
      } catch {
        showToast('Could not apply Chroma artwork to canvas', 'error');
      }
    },
    [getInsertPoint, nextObjId, saveHistory, selectTool, showToast, syncCanvasUI]
  );

  // Canvas object manipulation commands
  const cmdDelete = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const activeObjs = canvas.getActiveObjects();
    if (!activeObjs.length) return;
    isProcessingHistoryRef.current = true;
    activeObjs.forEach((o) => {
      if (!isArtboardObject(o)) canvas.remove(o);
    });
    canvas.discardActiveObject();
    isProcessingHistoryRef.current = false;
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast('Deleted selection');
  }, [saveHistory, showToast, syncCanvasUI]);

  const cmdCopy = useCallback(async () => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject();
    if (!active || isArtboardObject(active)) return;
    clipboardRef.current = await active.clone();
    setHasClipboard(true);
    showToast('Copied selection');
  }, [showToast]);

  const cmdPaste = useCallback(
    async (targetX?: number, targetY?: number) => {
      const canvas = fabricRef.current;
      const clip = clipboardRef.current;
      if (!canvas || !clip) return;
      isProcessingHistoryRef.current = true;
      const cloned = await clip.clone();
      canvas.discardActiveObject();
      const left = targetX ?? (cloned.left || 0) + 20;
      const top = targetY ?? (cloned.top || 0) + 20;
      cloned.set({ left, top, evented: true });

      if (cloned.type === 'activeselection' || cloned.type === 'activeSelection') {
        const sel = cloned as ActiveSelection;
        sel.canvas = canvas;
        sel.forEachObject((child) => {
          (child as StudioFabricObject).id = nextObjId();
          canvas.add(child);
        });
        sel.setCoords();
      } else {
        const s = cloned as StudioFabricObject;
        s.id = nextObjId();
        s.name = s.name ? `${s.name} Copy` : 'Layer Copy';
        canvas.add(s);
      }

      canvas.setActiveObject(cloned);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast('Pasted');
    },
    [nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  const cmdDuplicate = useCallback(async () => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject();
    if (!active || isArtboardObject(active)) return;
    clipboardRef.current = await active.clone();
    setHasClipboard(true);
    await cmdPaste((active.left || 0) + 20, (active.top || 0) + 20);
  }, [cmdPaste]);

  const cmdMergeLayers = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject();
    if (!active || (active.type !== 'activeselection' && active.type !== 'activeSelection')) {
      showToast('Drag-select 2 or more layers to merge into one layer', 'error');
      return;
    }
    const sel = active as ActiveSelection;
    const children = sel.getObjects();
    if (children.length < 2) return;

    isProcessingHistoryRef.current = true;
    canvas.discardActiveObject();
    children.forEach((c) => canvas.remove(c));
    const merged = new Group(children, { subTargetCheck: true }) as StudioFabricObject;
    merged.id = nextObjId();
    merged.name = `Merged Layer (${children.length})`;
    merged.isMerged = true;
    canvas.add(merged);
    canvas.setActiveObject(merged);
    isProcessingHistoryRef.current = false;
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(`Merged ${children.length} layers into one layer`, 'success');
  }, [nextObjId, saveHistory, showToast, syncCanvasUI]);

  const cmdGroup = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject();
    if (!active || (active.type !== 'activeselection' && active.type !== 'activeSelection')) return;
    const sel = active as ActiveSelection;
    const children = sel.getObjects();
    if (children.length < 2) return;

    isProcessingHistoryRef.current = true;
    canvas.discardActiveObject();
    children.forEach((c) => canvas.remove(c));
    const group = new Group(children, { subTargetCheck: true }) as StudioFabricObject;
    group.id = nextObjId();
    group.name = 'Group';
    canvas.add(group);
    canvas.setActiveObject(group);
    isProcessingHistoryRef.current = false;
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast('Grouped selection', 'success');
  }, [nextObjId, saveHistory, showToast, syncCanvasUI]);

  const cmdUngroup = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject();
    if (!active || active.type !== 'group') return;
    const grp = active as Group & StudioFabricObject;
    const wasMerged = Boolean(grp.isMerged);

    isProcessingHistoryRef.current = true;
    if (grp.isMasked) {
      grp.set({ clipPath: undefined });
      grp.getObjects().forEach((child) => {
        if ((child.opacity ?? 1) === 0) child.set({ opacity: 1 });
      });
    }
    const items = grp.removeAll();
    canvas.remove(grp);
    items.forEach((item) => {
      if (!(item as StudioFabricObject).id) {
        (item as StudioFabricObject).id = nextObjId();
      }
      canvas.add(item);
    });
    if (items.length > 1) {
      const sel = new ActiveSelection(items, { canvas });
      canvas.setActiveObject(sel);
    } else if (items[0]) {
      canvas.setActiveObject(items[0]);
    }
    isProcessingHistoryRef.current = false;
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(
      wasMerged ? `Unmerged into ${items.length} layers` : `Ungrouped ${items.length} layers`,
      'success'
    );
  }, [nextObjId, saveHistory, showToast, syncCanvasUI]);

  const cmdToggleLockActive = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject();
    if (!active) return;
    const targets =
      active.type === 'activeselection' || active.type === 'activeSelection'
        ? (active as ActiveSelection).getObjects()
        : [active];
    const shouldLock = targets.some((o) => !o.lockMovementX);
    targets.forEach((obj) => {
      obj.set({
        lockMovementX: shouldLock,
        lockMovementY: shouldLock,
        lockScalingX: shouldLock,
        lockScalingY: shouldLock,
        lockRotation: shouldLock,
        hasControls: !shouldLock,
      });
    });
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(shouldLock ? 'Layer locked' : 'Layer unlocked', 'info');
  }, [saveHistory, showToast, syncCanvasUI]);

  const cmdToggleHideActive = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject();
    if (!active) return;
    const targets =
      active.type === 'activeselection' || active.type === 'activeSelection'
        ? (active as ActiveSelection).getObjects()
        : [active];
    targets.forEach((obj) => obj.set('visible', false));
    canvas.discardActiveObject();
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(`Hidden ${targets.length} layer${targets.length === 1 ? '' : 's'} (show in Layers panel)`, 'info');
  }, [saveHistory, showToast, syncCanvasUI]);

  const buildShapeClipPath = useCallback(
    (
      shape: MaskShapeType,
      visualW: number,
      visualH: number,
      hostScaleX: number,
      hostScaleY: number,
      inverted: boolean
    ): FabricObject => {
      const safeW = Math.max(8, visualW);
      const safeH = Math.max(8, visualH);
      const sx = Math.abs(hostScaleX) > 0.0001 ? 1 / Math.abs(hostScaleX) : 1;
      const sy = Math.abs(hostScaleY) > 0.0001 ? 1 / Math.abs(hostScaleY) : 1;
      const common = {
        originX: 'center' as const,
        originY: 'center' as const,
        left: 0,
        top: 0,
        scaleX: sx,
        scaleY: sy,
        inverted,
      };
      const radius = Math.min(safeW, safeH) / 2;
      switch (shape) {
        case 'circle':
          return new Circle({ ...common, radius });
        case 'rounded': {
          const corner = Math.round(Math.min(safeW, safeH) * 0.22);
          return new Rect({ ...common, width: safeW, height: safeH, rx: corner, ry: corner });
        }
        case 'pill': {
          const pillR = Math.round(Math.min(safeW, safeH) / 2);
          return new Rect({ ...common, width: safeW, height: safeH, rx: pillR, ry: pillR });
        }
        case 'star':
          return new Polygon(generateStarPoints(5, radius, 0.48), common);
        case 'hexagon':
          return new Polygon(generateRegularPolygonPoints(6, radius), common);
        case 'triangle':
          return new Triangle({ ...common, width: safeW, height: safeH });
      }
    },
    []
  );

  const cmdMask = useCallback(
    async (source: 'bottom' | 'top' = 'bottom') => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const active = canvas.getActiveObject();
      if (!active || (active.type !== 'activeselection' && active.type !== 'activeSelection')) {
        showToast('Select 2+ objects to mask, or use Quick Shape Mask for 1 layer', 'info');
        return;
      }
      const sel = active as ActiveSelection;
      const objs = sel.getObjects() as StudioFabricObject[];
      if (objs.length < 2) return;

      isProcessingHistoryRef.current = true;
      // Discard ActiveSelection first so every object returns to true scene coordinates
      canvas.discardActiveObject();

      const maskIndex = source === 'top' ? objs.length - 1 : 0;
      const maskOrig = objs[maskIndex];
      const maskSceneCenter = maskOrig.getCenterPoint();
      const maskClone = await maskOrig.clone();

      objs.forEach((o) => canvas.remove(o));

      const group = new Group(objs, { subTargetCheck: true }) as Group & StudioFabricObject;
      const groupCenter = group.getCenterPoint();

      maskClone.set({
        originX: 'center',
        originY: 'center',
        left: maskSceneCenter.x - groupCenter.x,
        top: maskSceneCenter.y - groupCenter.y,
        inverted: false,
      });
      group.set({ clipPath: maskClone });
      group.isMasked = true;
      group.maskInverted = false;
      group.maskShape = undefined;
      group.id = nextObjId();
      group.name = 'Masked Group';

      const innerMask = group.getObjects()[maskIndex];
      if (innerMask) innerMask.set({ opacity: 0 });

      canvas.add(group);
      canvas.setActiveObject(group);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(
        source === 'top' ? 'Masked with top layer' : 'Masked with bottom layer',
        'success'
      );
    },
    [nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  const cmdShapeMask = useCallback(
    (shape: MaskShapeType) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const active = canvas.getActiveObject() as StudioFabricObject | undefined;
      if (!active) {
        showToast('Select a layer to apply a shape mask', 'info');
        return;
      }

      isProcessingHistoryRef.current = true;
      let target: StudioFabricObject = active;

      if (active.type === 'activeselection' || active.type === 'activeSelection') {
        const objs = (active as unknown as ActiveSelection).getObjects() as StudioFabricObject[];
        canvas.discardActiveObject();
        objs.forEach((o) => canvas.remove(o));
        const grp = new Group(objs, { subTargetCheck: true }) as Group & StudioFabricObject;
        grp.id = nextObjId();
        grp.name = 'Masked Group';
        canvas.add(grp);
        canvas.setActiveObject(grp);
        target = grp;
      }

      const inverted = Boolean(target.maskInverted);
      const visW = target.getScaledWidth();
      const visH = target.getScaledHeight();
      const clipPath = buildShapeClipPath(
        shape,
        visW,
        visH,
        target.scaleX ?? 1,
        target.scaleY ?? 1,
        inverted
      );

      // If switching from a custom multi-layer mask to a shape mask, restore hidden mask layer
      if (target.type === 'group' && target.isMasked && !target.maskShape) {
        (target as unknown as Group).getObjects().forEach((child) => {
          if ((child.opacity ?? 1) === 0) child.set({ opacity: 1 });
        });
      }

      target.set({ clipPath });
      target.isMasked = true;
      target.maskInverted = inverted;
      target.maskShape = shape;
      target.dirty = true;

      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      const labelMap: Record<MaskShapeType, string> = {
        circle: 'Circle',
        rounded: 'Rounded Rect',
        pill: 'Capsule',
        star: 'Star',
        hexagon: 'Hexagon',
        triangle: 'Triangle',
      };
      showToast(`Applied ${labelMap[shape]} mask`, 'success');
    },
    [buildShapeClipPath, nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  const cmdReleaseMask = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject() as StudioFabricObject | undefined;
    if (!active || !active.isMasked) {
      showToast('Select a masked layer to release mask', 'info');
      return;
    }

    isProcessingHistoryRef.current = true;
    if (active.type === 'group' && !active.maskShape) {
      const grp = active as unknown as Group & StudioFabricObject;
      grp.set({ clipPath: undefined });
      grp.isMasked = false;
      grp.maskInverted = false;
      grp.getObjects().forEach((child) => {
        if ((child.opacity ?? 1) === 0) child.set({ opacity: 1 });
      });
      const items = grp.removeAll();
      canvas.remove(grp);
      items.forEach((item) => {
        if (!(item as StudioFabricObject).id) {
          (item as StudioFabricObject).id = nextObjId();
        }
        canvas.add(item);
      });
      if (items.length > 1) {
        const sel = new ActiveSelection(items, { canvas });
        canvas.setActiveObject(sel);
      } else if (items[0]) {
        canvas.setActiveObject(items[0]);
      }
    } else {
      active.set({ clipPath: undefined });
      active.isMasked = false;
      active.maskInverted = false;
      active.maskShape = undefined;
      active.dirty = true;
    }

    isProcessingHistoryRef.current = false;
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast('Mask released', 'success');
  }, [nextObjId, saveHistory, showToast, syncCanvasUI]);

  const cmdToggleInvertMask = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const active = canvas.getActiveObject() as StudioFabricObject | undefined;
    if (!active || !active.isMasked || !active.clipPath) {
      showToast('Select a masked layer to invert cutout', 'info');
      return;
    }
    const nextInverted = !active.maskInverted;
    active.clipPath.set({ inverted: nextInverted });
    active.maskInverted = nextInverted;
    active.dirty = true;
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(nextInverted ? 'Mask cutout inverted' : 'Normal mask restored', 'success');
  }, [saveHistory, showToast, syncCanvasUI]);

  const cmdSelectAll = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    canvas.discardActiveObject();
    const selectable = (canvas.getObjects() as StudioFabricObject[]).filter(
      (o) => !isArtboardObject(o) && !o.excludeFromExport && o.selectable !== false
    );
    if (selectable.length) {
      const sel = new ActiveSelection(selectable, { canvas });
      canvas.setActiveObject(sel);
      canvas.requestRenderAll();
      syncCanvasUI();
    }
  }, [syncCanvasUI]);

  const cmdBringForward = useCallback(() => {
    const canvas = fabricRef.current;
    const obj = canvas?.getActiveObject();
    if (!canvas || !obj) return;
    canvas.bringObjectForward(obj);
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
  }, [saveHistory, syncCanvasUI]);

  const cmdBringToFront = useCallback(() => {
    const canvas = fabricRef.current;
    const obj = canvas?.getActiveObject();
    if (!canvas || !obj) return;
    canvas.bringObjectToFront(obj);
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
  }, [saveHistory, syncCanvasUI]);

  const cmdSendBackward = useCallback(() => {
    const canvas = fabricRef.current;
    const obj = canvas?.getActiveObject();
    if (!canvas || !obj) return;
    canvas.sendObjectBackwards(obj);
    const abCount = canvas.getObjects().filter((o) => isArtboardObject(o)).length;
    if (canvas.getObjects().indexOf(obj) < abCount) {
      canvas.moveObjectTo(obj, abCount);
    }
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
  }, [saveHistory, syncCanvasUI]);

  const cmdSendToBack = useCallback(() => {
    const canvas = fabricRef.current;
    const obj = canvas?.getActiveObject();
    if (!canvas || !obj) return;
    canvas.sendObjectToBack(obj);
    const artboardObjs = canvas.getObjects().filter((o) => isArtboardObject(o));
    artboardObjs.forEach((ab) => canvas.sendObjectToBack(ab));
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
  }, [saveHistory, syncCanvasUI]);

  // Context-Aware Alignment & Distribution
  const handleAlign = useCallback(
    (dir: AlignDirection, targetMode: AlignTargetMode = 'auto') => {
      const canvas = fabricRef.current;
      const active = canvas?.getActiveObject();
      if (!canvas || !active) return;

      const abObjs = (canvas.getObjects() as StudioFabricObject[]).filter((o) =>
        isArtboardObject(o)
      );
      const targetAB =
        abObjs.find((ab) => active.intersectsWithObject(ab)) ||
        abObjs.find((ab) => ab.id === activeArtboardIdRef.current) ||
        abObjs[0];

      const containerBox = targetAB
        ? {
            left: targetAB.left || 0,
            top: targetAB.top || 0,
            width: targetAB.width || 393,
            height: targetAB.height || 852,
          }
        : null;

      const isMulti =
        active.type === 'activeselection' || active.type === 'activeSelection';

      if (isMulti) {
        const objs = (active as ActiveSelection).getObjects() as StudioFabricObject[];
        if (objs.length === 0) return;

        isProcessingHistoryRef.current = true;
        // Discard ActiveSelection first so children use true scene coordinates
        canvas.discardActiveObject();

        const items = objs.map((o, idx) => {
          const b = o.getBoundingRect();
          return {
            id: o.id || `sel_${idx}`,
            left: b.left,
            top: b.top,
            width: b.width,
            height: b.height,
          };
        });

        const deltas = computeAlignedBounds(items, dir, containerBox, targetMode);
        objs.forEach((o, idx) => {
          const key = o.id || `sel_${idx}`;
          const delta = deltas[key];
          if (delta && (delta.dx !== 0 || delta.dy !== 0)) {
            o.set({
              left: (o.left || 0) + delta.dx,
              top: (o.top || 0) + delta.dy,
            });
            o.setCoords();
          }
        });

        const nextSel = new ActiveSelection(objs, { canvas });
        canvas.setActiveObject(nextSel);
        isProcessingHistoryRef.current = false;
      } else {
        const b = active.getBoundingRect();
        const itemId = (active as StudioFabricObject).id || 'single';
        const deltas = computeAlignedBounds(
          [{ id: itemId, left: b.left, top: b.top, width: b.width, height: b.height }],
          dir,
          containerBox,
          'frame'
        );
        const delta = deltas[itemId];
        if (delta) {
          active.set({
            left: (active.left || 0) + delta.dx,
            top: (active.top || 0) + delta.dy,
          });
          active.setCoords();
        }
      }

      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const handleDistribute = useCallback(
    (axis: DistributeAxis) => {
      const canvas = fabricRef.current;
      const active = canvas?.getActiveObject();
      if (!canvas || !active || (active.type !== 'activeselection' && active.type !== 'activeSelection')) {
        return;
      }
      const sel = active as ActiveSelection;
      const objs = sel.getObjects() as StudioFabricObject[];
      if (objs.length < 3) {
        showToast('Select at least 3 elements to distribute evenly');
        return;
      }
      isProcessingHistoryRef.current = true;
      canvas.discardActiveObject();

      const boundsList = objs.map((o, idx) => {
        const b = o.getBoundingRect();
        return {
          id: o.id || String(idx),
          left: b.left,
          top: b.top,
          width: b.width,
          height: b.height,
        };
      });
      const positions = distributeBounds(boundsList, axis);
      objs.forEach((o, idx) => {
        const key = o.id || String(idx);
        const targetPos = positions[key];
        const b = boundsList[idx];
        if (targetPos !== undefined) {
          if (axis === 'horizontal') {
            o.set('left', (o.left || 0) + (targetPos - b.left));
          } else {
            o.set('top', (o.top || 0) + (targetPos - b.top));
          }
          o.setCoords();
        }
      });

      const nextSel = new ActiveSelection(objs, { canvas });
      canvas.setActiveObject(nextSel);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(`Distributed ${axis === 'horizontal' ? 'horizontally' : 'vertically'}`, 'success');
    },
    [saveHistory, showToast, syncCanvasUI]
  );

  // Smart Auto-Layout Stack & Grid Arranger (2+ selected items)
  const handleAutoLayout = useCallback(
    (mode: AutoLayoutMode, gapPx: number) => {
      const canvas = fabricRef.current;
      const active = canvas?.getActiveObject();
      if (
        !canvas ||
        !active ||
        (active.type !== 'activeselection' && active.type !== 'activeSelection')
      ) {
        showToast('Select 2 or more layers to arrange with Auto-Layout');
        return;
      }
      const sel = active as ActiveSelection;
      const objs = sel.getObjects() as StudioFabricObject[];
      if (objs.length < 2) return;

      isProcessingHistoryRef.current = true;
      canvas.discardActiveObject();

      const boundsList = objs.map((o, idx) => {
        const b = o.getBoundingRect();
        return {
          id: o.id || `al_${idx}`,
          left: b.left,
          top: b.top,
          width: b.width,
          height: b.height,
        };
      });

      const nextPositions = computeAutoLayoutPositions(boundsList, mode, gapPx);
      objs.forEach((o, idx) => {
        const key = o.id || `al_${idx}`;
        const target = nextPositions[key];
        const b = boundsList[idx];
        if (target) {
          o.set({
            left: (o.left || 0) + (target.left - b.left),
            top: (o.top || 0) + (target.top - b.top),
          });
          o.setCoords();
        }
      });

      const nextSel = new ActiveSelection(objs, { canvas });
      canvas.setActiveObject(nextSel);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      const modeLabel =
        mode === 'row'
          ? 'Horizontal Row'
          : mode === 'column'
          ? 'Vertical Stack'
          : mode === 'grid-2'
          ? '2-Column Grid'
          : '3-Column Grid';
      showToast(`Packed ${objs.length} layers into ${modeLabel} (${gapPx}px gap)`, 'success');
    },
    [saveHistory, showToast, syncCanvasUI]
  );

  // Equalize Dimensions across 2+ selected layers
  const handleEqualizeDimensions = useCallback(
    (mode: EqualizeDimensionMode) => {
      const canvas = fabricRef.current;
      const active = canvas?.getActiveObject();
      if (
        !canvas ||
        !active ||
        (active.type !== 'activeselection' && active.type !== 'activeSelection')
      ) {
        return;
      }
      const sel = active as ActiveSelection;
      const objs = sel.getObjects() as StudioFabricObject[];
      if (objs.length < 2) return;

      isProcessingHistoryRef.current = true;
      canvas.discardActiveObject();

      const boundsList = objs.map((o, idx) => {
        const b = o.getBoundingRect();
        return {
          id: o.id || `eq_${idx}`,
          left: b.left,
          top: b.top,
          width: b.width,
          height: b.height,
        };
      });

      const targets = computeEqualizedDimensions(boundsList, mode);
      objs.forEach((o, idx) => {
        const key = o.id || `eq_${idx}`;
        const target = targets[key];
        if (!target) return;
        const baseW = Math.max(1, o.width || 1);
        const baseH = Math.max(1, o.height || 1);
        if (mode === 'width' || mode === 'both') {
          o.set('scaleX', target.width / baseW);
        }
        if (mode === 'height' || mode === 'both') {
          o.set('scaleY', target.height / baseH);
        }
        o.setCoords();
      });

      const nextSel = new ActiveSelection(objs, { canvas });
      canvas.setActiveObject(nextSel);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(`Equalized ${mode} across ${objs.length} layers`, 'success');
    },
    [saveHistory, showToast, syncCanvasUI]
  );

  // Repeat Grid Cloner (1 selected item -> 2x1, 1x3, 2x2, 3x2 grid)
  const handleRepeatGrid = useCallback(
    async (preset: RepeatGridPreset, gapPx: number) => {
      const canvas = fabricRef.current;
      const active = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !active || isArtboardObject(active)) return;
      if (active.type === 'activeselection' || active.type === 'activeSelection') {
        showToast('Select a single component or card to clone into a Repeat Grid');
        return;
      }

      const b = active.getBoundingRect();
      const offsets = computeRepeatGridClones(
        { left: b.left, top: b.top, width: b.width, height: b.height },
        preset,
        gapPx
      );
      if (offsets.length === 0) return;

      isProcessingHistoryRef.current = true;
      const createdObjs: StudioFabricObject[] = [active];

      for (let i = 0; i < offsets.length; i++) {
        const off = offsets[i];
        const cloned = (await active.clone()) as StudioFabricObject;
        cloned.set({
          id: nextObjId(),
          name: `${active.name || 'Item'} (${off.row + 1},${off.col + 1})`,
          left: (active.left || 0) + (off.left - b.left),
          top: (active.top || 0) + (off.top - b.top),
        });
        cloned.setCoords();
        canvas.add(cloned);
        createdObjs.push(cloned);
      }

      canvas.discardActiveObject();
      const nextSel = new ActiveSelection(createdObjs, { canvas });
      canvas.setActiveObject(nextSel);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(`Created ${preset} Repeat Grid (${createdObjs.length} items)`, 'success');
    },
    [nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  // Live WCAG 2.1 Text Contrast Audit across the active artboard
  const [contrastAuditItems, setContrastAuditItems] = useState<TextContrastAuditItem[]>([]);

  useEffect(() => {
    const canvas = fabricRef.current;
    if (!canvas || !tokensOpen) {
      setContrastAuditItems([]);
      return;
    }
    const allObjs = canvas.getObjects() as StudioFabricObject[];
    const defaultBg = activeArtboard?.fill || (isDark ? '#1C1C1E' : '#FFFFFF');

    const rawTextDescriptors: Array<{
      id: string;
      name: string;
      text: string;
      textColor: string;
      backgroundColor: string;
      fontSize: number;
      fontWeight?: string | number;
      groupId?: string;
      childIndex?: number;
    }> = [];

    for (const obj of allObjs) {
      if (obj.visible === false || isArtboardObject(obj)) continue;
      const isTextObj =
        obj.type === 'i-text' || obj.type === 'text' || obj.type === 'textbox';

      if (isTextObj) {
        const textInst = obj as unknown as IText;
        const fg = typeof obj.fill === 'string' ? obj.fill : '#FFFFFF';
        rawTextDescriptors.push({
          id: obj.id || 'text_layer',
          name: obj.name || 'Text Layer',
          text: textInst.text || obj.name || 'Text',
          textColor: fg,
          backgroundColor: defaultBg,
          fontSize: Number(textInst.fontSize) || 16,
          fontWeight: textInst.fontWeight || '400',
        });
      } else if (obj.type === 'group') {
        const children = (obj as unknown as Group).getObjects() as StudioFabricObject[];
        let groupBg = defaultBg;
        for (const child of children) {
          if (
            child.type === 'rect' &&
            typeof child.fill === 'string' &&
            child.fill !== 'transparent'
          ) {
            groupBg = child.fill;
            break;
          }
        }
        children.forEach((child, idx) => {
          if (child.visible === false) return;
          if (
            child.type === 'i-text' ||
            child.type === 'text' ||
            child.type === 'textbox'
          ) {
            const tChild = child as unknown as IText;
            rawTextDescriptors.push({
              id: `${obj.id || 'grp'}__child_${idx}`,
              name: `${obj.name || 'Component'} · ${child.name || 'Label'}`,
              text: tChild.text || child.name || 'Label',
              textColor: typeof child.fill === 'string' ? child.fill : '#FFFFFF',
              backgroundColor: groupBg,
              fontSize: Number(tChild.fontSize) || 14,
              fontWeight: tChild.fontWeight || '500',
              groupId: obj.id,
              childIndex: idx,
            });
          }
        });
      }
    }

    setContrastAuditItems(auditCanvasTextContrast(rawTextDescriptors));
  }, [activeArtboard?.fill, isDark, layers.length, selected?.id, selected?.fill, tokensOpen]);

  // 1-Click Apply Semantic Color Token to Selected Layer or Artboard
  const handleApplyColorToken = useCallback(
    (hex: string, target: 'fill' | 'stroke' | 'artboard', label: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;

      if (target === 'artboard') {
        const abObjs = (canvas.getObjects() as StudioFabricObject[]).filter((o) =>
          isArtboardObject(o)
        );
        const targetAB =
          abObjs.find((ab) => ab.id === activeArtboardIdRef.current) || abObjs[0];
        if (targetAB) {
          targetAB.set('fill', hex);
          canvas.requestRenderAll();
          syncCanvasUI();
          saveHistory();
          showToast(`Applied ${label} (${hex}) to ${targetAB.name || 'Screen Frame'}`, 'success');
        }
        return;
      }

      const active = canvas.getActiveObject() as StudioFabricObject | undefined;
      if (!active) return;

      if (target === 'fill') {
        if (active.type === 'group') {
          const children = (active as unknown as Group).getObjects() as StudioFabricObject[];
          const bgChild = children.find((c) => c.type === 'rect') || children[0];
          if (bgChild) {
            bgChild.set({ fill: hex, gradientEnabled: false });
          }
        } else {
          active.set({ fill: hex, gradientEnabled: false });
        }
      } else {
        active.set({
          stroke: hex,
          strokeWidth: Math.max(1, active.strokeWidth || 1),
        });
      }

      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(`Applied ${label} (${hex}) to ${target}`, 'success');
    },
    [saveHistory, showToast, syncCanvasUI]
  );

  // 1-Click Non-Destructive Active Artboard Theme Remapper
  const handleApplyCanvasTheme = useCallback(
    (theme: CanvasThemePreset, remapAccents: boolean) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const allObjs = canvas.getObjects() as StudioFabricObject[];
      const abObjs = allObjs.filter((o) => isArtboardObject(o));
      const targetAB =
        abObjs.find((ab) => ab.id === activeArtboardIdRef.current) || abObjs[0];

      isProcessingHistoryRef.current = true;
      if (targetAB) {
        targetAB.set('fill', theme.artboardBg);
      }

      const remapSingleObject = (obj: StudioFabricObject, insideGroup = false) => {
        const isText =
          obj.type === 'i-text' || obj.type === 'text' || obj.type === 'textbox';
        if (typeof obj.fill === 'string' && obj.fill !== 'transparent') {
          const nextFill = remapColorToTheme(obj.fill, theme, {
            isText,
            remapAccents,
          });
          if (nextFill) {
            obj.set({ fill: nextFill, gradientEnabled: false });
          }
        }
        if (
          typeof obj.stroke === 'string' &&
          obj.stroke !== 'transparent' &&
          (obj.strokeWidth || 0) > 0
        ) {
          const nextStroke = remapColorToTheme(obj.stroke, theme, {
            isStroke: !insideGroup,
            remapAccents,
          });
          if (nextStroke) {
            obj.set('stroke', nextStroke);
          }
        }
      };

      for (const obj of allObjs) {
        if (isArtboardObject(obj)) continue;
        if (obj.type === 'group') {
          const children = (obj as unknown as Group).getObjects() as StudioFabricObject[];
          children.forEach((child) => remapSingleObject(child, true));
          obj.set('dirty', true);
        } else {
          remapSingleObject(obj, false);
        }
      }

      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(
        `Applied ${theme.name} theme to ${targetAB?.name || 'Workspace'}`,
        'success'
      );
    },
    [saveHistory, showToast, syncCanvasUI]
  );

  // 1-Click Apply or Insert Apple HIG Dynamic Type Token
  const handleApplyTypographyToken = useCallback(
    (token: TypographyScaleToken, mode: 'apply' | 'insert') => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const active = canvas.getActiveObject() as StudioFabricObject | undefined;
      const isTextActive =
        active &&
        (active.type === 'i-text' || active.type === 'text' || active.type === 'textbox');

      if (mode === 'apply' && isTextActive) {
        (active as unknown as IText).set({
          fontSize: token.fontSize,
          fontWeight: token.fontWeight,
          lineHeight: token.lineHeight,
          charSpacing: token.charSpacing,
        });
        active.setCoords();
        canvas.requestRenderAll();
        syncCanvasUI();
        saveHistory();
        showToast(`Applied ${token.name} (${token.fontSize}pt) typography token`, 'success');
        return;
      }

      // Insert new Dynamic Type specimen on the active artboard
      const abObjs = (canvas.getObjects() as StudioFabricObject[]).filter((o) =>
        isArtboardObject(o)
      );
      const targetAB =
        abObjs.find((ab) => ab.id === activeArtboardIdRef.current) || abObjs[0];
      const baseLeft = targetAB ? (targetAB.left || 0) + 28 : 140;
      const baseTop = targetAB ? (targetAB.top || 0) + 96 : 140;
      const abFill =
        targetAB && typeof targetAB.fill === 'string' ? targetAB.fill : '#1C1C1E';
      const defaultTextColor =
        abFill.toUpperCase() === '#FFFFFF' || abFill.toUpperCase() === '#F5F5F7' || abFill.toUpperCase() === '#F2F4F8'
          ? '#1D1D1F'
          : '#FFFFFF';

      const textObj = new IText(token.sampleText, {
        left: baseLeft,
        top: baseTop,
        fontFamily: 'SF Pro Display, -apple-system, BlinkMacSystemFont, Inter, sans-serif',
        fontSize: token.fontSize,
        fontWeight: token.fontWeight,
        lineHeight: token.lineHeight,
        charSpacing: token.charSpacing,
        fill: defaultTextColor,
      }) as unknown as StudioFabricObject;

      textObj.set({
        id: nextObjId(),
        name: `${token.name} (${token.fontSize}pt)`,
      });

      canvas.add(textObj);
      canvas.setActiveObject(textObj);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(`Inserted ${token.name} (${token.fontSize}pt) specimen`, 'success');
    },
    [nextObjId, saveHistory, showToast, syncCanvasUI]
  );

  // 1-Click Fix Single or All WCAG 2.1 Text Contrast Issues
  const handleFixTextContrast = useCallback(
    (item: TextContrastAuditItem, targetLevel: 'AA' | 'AAA') => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const nextHex =
        targetLevel === 'AAA' ? item.suggestedAaaHex : item.suggestedAaHex;
      const allObjs = canvas.getObjects() as StudioFabricObject[];

      if (item.groupId && typeof item.childIndex === 'number') {
        const groupObj = allObjs.find((o) => o.id === item.groupId);
        if (groupObj && groupObj.type === 'group') {
          const children = (groupObj as unknown as Group).getObjects() as StudioFabricObject[];
          const child = children[item.childIndex];
          if (child) {
            child.set('fill', nextHex);
            groupObj.set('dirty', true);
          }
        }
      } else {
        const targetObj = allObjs.find((o) => o.id === item.id);
        if (targetObj) {
          targetObj.set('fill', nextHex);
        }
      }

      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(`Fixed "${item.textPreview}" contrast to ${nextHex} (WCAG ${targetLevel})`, 'success');
    },
    [saveHistory, showToast, syncCanvasUI]
  );

  const handleFixAllTextContrast = useCallback(
    (targetLevel: 'AA' | 'AAA') => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const failingItems = contrastAuditItems.filter((i) =>
        targetLevel === 'AAA' ? i.level !== 'AAA' : i.level === 'FAIL'
      );
      if (failingItems.length === 0) return;

      const allObjs = canvas.getObjects() as StudioFabricObject[];
      for (const item of failingItems) {
        const nextHex =
          targetLevel === 'AAA' ? item.suggestedAaaHex : item.suggestedAaHex;
        if (item.groupId && typeof item.childIndex === 'number') {
          const groupObj = allObjs.find((o) => o.id === item.groupId);
          if (groupObj && groupObj.type === 'group') {
            const children = (groupObj as unknown as Group).getObjects() as StudioFabricObject[];
            const child = children[item.childIndex];
            if (child) {
              child.set('fill', nextHex);
              groupObj.set('dirty', true);
            }
          }
        } else {
          const targetObj = allObjs.find((o) => o.id === item.id);
          if (targetObj) {
            targetObj.set('fill', nextHex);
          }
        }
      }

      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(
        `Auto-fixed ${failingItems.length} text ${failingItems.length === 1 ? 'layer' : 'layers'} to WCAG ${targetLevel}`,
        'success'
      );
    },
    [contrastAuditItems, saveHistory, showToast, syncCanvasUI]
  );

  // Image Crop Mode
  const cancelCrop = useCallback(() => {
    const canvas = fabricRef.current;
    if (canvas) {
      if (cropOverlayRef.current) canvas.remove(cropOverlayRef.current);
      if (cropRectRef.current) canvas.remove(cropRectRef.current);
      if (cropTargetRef.current) canvas.setActiveObject(cropTargetRef.current);
      canvas.requestRenderAll();
    }
    cropOverlayRef.current = null;
    cropRectRef.current = null;
    cropTargetRef.current = null;
    setCropActive(false);
    syncCanvasUI();
  }, [syncCanvasUI]);

  const enterCropMode = useCallback(() => {
    const canvas = fabricRef.current;
    const obj = canvas?.getActiveObject();
    if (!canvas || !obj || obj.type !== 'image') {
      showToast('Select an image to adjust crop mask', 'error');
      return;
    }
    const img = obj as FabricImage;
    cropTargetRef.current = img;

    const overlay = new Rect({
      left: -20000,
      top: -20000,
      width: 40000,
      height: 40000,
      fill: 'rgba(0,0,0,0.6)',
      selectable: false,
      evented: false,
    }) as StudioFabricObject;
    overlay.excludeFromExport = true;
    cropOverlayRef.current = overlay as unknown as Rect;

    const cropBox = new Rect({
      left: img.left,
      top: img.top,
      width: img.getScaledWidth(),
      height: img.getScaledHeight(),
      fill: 'transparent',
      stroke: '#0A84FF',
      strokeWidth: 2,
      strokeDashArray: [6, 4],
      hasRotatingPoint: false,
    }) as StudioFabricObject;
    cropBox.excludeFromExport = true;
    cropRectRef.current = cropBox as unknown as Rect;

    canvas.add(overlay, cropBox);
    canvas.setActiveObject(cropBox);
    canvas.requestRenderAll();
    setCropActive(true);
  }, [showToast]);

  const applyCrop = useCallback(() => {
    const img = cropTargetRef.current;
    const box = cropRectRef.current;
    if (!img || !box) {
      cancelCrop();
      return;
    }
    const sx = img.scaleX || 1;
    const sy = img.scaleY || 1;
    const imgStudio = img as unknown as StudioFabricObject;
    const clip = new Rect({
      left: ((box.left || 0) - (img.left || 0)) / sx - (img.width || 0) / 2,
      top: ((box.top || 0) - (img.top || 0)) / sy - (img.height || 0) / 2,
      width: box.getScaledWidth() / sx,
      height: box.getScaledHeight() / sy,
      rx: imgStudio.rx || 0,
      ry: imgStudio.ry || 0,
    });
    img.set({ clipPath: clip });
    cancelCrop();
    saveHistory();
    showToast('Image crop mask applied', 'success');
  }, [cancelCrop, saveHistory, showToast]);

  // Capture Screens for Prototype Player & HTML Export (accurate z-order, crisp 2x)
  const captureAllScreens = useCallback((): ExportedScreen[] => {
    const canvas = fabricRef.current;
    if (!canvas) return [];

    canvas.discardActiveObject();
    canvas.renderAll();

    const allObjs = canvas.getObjects() as StudioFabricObject[];
    const abObjs = allObjs.filter((o) => isArtboardObject(o));
    if (abObjs.length === 0) return [];

    const origW = canvas.getWidth();
    const origH = canvas.getHeight();
    const origVpt = canvas.viewportTransform.slice() as [number, number, number, number, number, number];

    const screens: ExportedScreen[] = abObjs.map((ab) => {
      const abLeft = ab.left || 0;
      const abTop = ab.top || 0;
      const abW = ab.width || 393;
      const abH = ab.height || 852;

      canvas.setDimensions(
        { width: Math.ceil(abW), height: Math.ceil(abH) },
        { backstoreOnly: true }
      );
      canvas.setViewportTransform([1, 0, 0, 1, -abLeft, -abTop]);
      canvas.renderAll();

      const dataUrl = canvas.toDataURL({
        format: 'png',
        multiplier: 2,
        left: 0,
        top: 0,
        width: abW,
        height: abH,
      });

      const hotspots: ExportedHotspot[] = [];
      for (const o of allObjs) {
        if (isArtboardObject(o) || !o.protoTargetId || o.visible === false) continue;
        const center = o.getCenterPoint();
        if (
          center.x >= abLeft &&
          center.x <= abLeft + abW &&
          center.y >= abTop &&
          center.y <= abTop + abH
        ) {
          const bound = o.getBoundingRect();
          hotspots.push({
            left: bound.left - abLeft,
            top: bound.top - abTop,
            width: bound.width,
            height: bound.height,
            targetId: o.protoTargetId,
            transition: o.protoTransition || 'slide-left',
            label: o.name || 'Interactive Hotspot',
          });
        }
      }

      return {
        id: ab.id || 'artboard_1',
        name: ab.name || 'Screen',
        width: abW,
        height: abH,
        fill: typeof ab.fill === 'string' ? ab.fill : '#1C1C1E',
        dataUrl,
        hotspots,
      };
    });

    canvas.setDimensions({ width: origW, height: origH }, { backstoreOnly: true });
    canvas.setViewportTransform(origVpt);
    canvas.requestRenderAll();
    return screens;
  }, []);

  const handleLaunchPrototype = useCallback(() => {
    const screens = captureAllScreens();
    if (screens.length === 0) {
      showToast('Add at least one Screen Frame to run prototype', 'error');
      return;
    }
    setPlayerState({
      open: true,
      screens,
      initialScreenId: activeArtboardIdRef.current || screens[0].id,
    });
  }, [captureAllScreens, showToast]);

  // Export Actions
  const handleExportHtml = useCallback(() => {
    const screens = captureAllScreens();
    if (screens.length === 0) {
      showToast('No Screen Frames to export', 'error');
      return;
    }
    const html = buildExportedHtmlApp(screens, projectTitle);
    const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${(projectTitle || 'prototype').replace(/\s+/g, '_')}.html`;
    a.click();
    URL.revokeObjectURL(url);
    showToast('Exported interactive HTML prototype', 'success');
  }, [captureAllScreens, projectTitle, showToast]);

  const openExportModal = useCallback((scope?: ExportScope, format?: ExportFormat) => {
    setMobilePanel('canvas');
    setExportModalState({ open: true, scope, format });
  }, []);

  const cssPreview = useMemo(() => {
    if (selected) {
      const desc: CssObjectDescriptor = {
        name: selected.name,
        type: selected.type,
        left: selected.left,
        top: selected.top,
        width: selected.width,
        height: selected.height,
        fill: selected.fill,
        gradientEnabled: selected.gradientEnabled,
        gradientStart: selected.gradientStart,
        gradientEnd: selected.gradientEnd,
        gradientAngle: selected.gradientAngle,
        stroke: selected.stroke,
        strokeWidth: selected.strokeWidth,
        strokeDashStyle: selected.strokeDashStyle,
        independentBorders: selected.independentBorders,
        borderSides: selected.borderSides,
        rx: selected.rx,
        independentCorners: selected.independentCorners,
        cornerRadii: selected.cornerRadii,
        backdropBlur: selected.backdropBlur,
        layerBlur: selected.layerBlur,
        opacity: selected.opacity / 100,
        angle: selected.angle,
        flipX: selected.flipX,
        flipY: selected.flipY,
        shadow: selected.shadowEnabled
          ? {
              offsetX: selected.shadowX,
              offsetY: selected.shadowY,
              blur: selected.shadowBlur,
              color: hexToRgba(selected.shadowColor, selected.shadowOpacity),
            }
          : null,
        insetShadow: selected.insetShadowEnabled
          ? {
              offsetX: selected.insetShadowX,
              offsetY: selected.insetShadowY,
              blur: selected.insetShadowBlur,
              color: hexToRgba(selected.insetShadowColor, selected.insetShadowOpacity),
            }
          : null,
        bevel: selected.bevelEnabled
          ? {
              size: selected.bevelSize,
              angle: selected.bevelAngle,
              strength: selected.bevelStrength,
              highlightColor: selected.bevelHighlightColor,
              shadowColor: selected.bevelShadowColor,
            }
          : null,
        fontFamily: selected.fontFamily,
        fontSize: selected.fontSize,
        fontWeight: selected.fontWeight,
        lineHeight: selected.lineHeight,
        charSpacing: selected.charSpacing,
        textAlign: selected.textAlign,
        underline: selected.underline,
        linethrough: selected.linethrough,
      };
      return generateObjectCSS(desc);
    }
    if (activeArtboard) {
      return generateObjectCSS({
        name: activeArtboard.name,
        type: 'rect',
        isArtboard: true,
        left: activeArtboard.left,
        top: activeArtboard.top,
        width: activeArtboard.width,
        height: activeArtboard.height,
        fill: activeArtboard.fill,
        rx: activeArtboard.rx,
      });
    }
    return '/* Select an element to inspect CSS */';
  }, [activeArtboard, selected]);

  const handleCopyCss = useCallback(async () => {
    try {
      await navigator.clipboard.writeText(cssPreview);
      showToast('CSS copied to clipboard', 'success');
    } catch {
      const ta = document.createElement('textarea');
      ta.value = cssPreview;
      ta.style.position = 'fixed';
      ta.style.left = '-9999px';
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      ta.remove();
      showToast('CSS copied to clipboard', 'success');
    }
  }, [cssPreview, showToast]);

  const collectScopeData = useCallback(
    (requestedScope: ExportScope) => {
      const canvas = fabricRef.current;
      if (!canvas) return null;
      const allObjects = canvas.getObjects() as StudioFabricObject[];
      const active = canvas.getActiveObject() as StudioFabricObject | undefined;
      const artboardList = allObjects.filter((o) => isArtboardObject(o));
      const targetAB =
        artboardList.find((o) => o.id === activeArtboardIdRef.current) || artboardList[0] || null;

      const toArtboardMeta = (ab: StudioFabricObject): ArtboardExportMeta => ({
        id: ab.id || '',
        name: ab.name || 'Screen',
        width: Math.max(1, Math.round(ab.width || 393)),
        height: Math.max(1, Math.round(ab.height || 852)),
        fill: typeof ab.fill === 'string' ? ab.fill : '#FFFFFF',
        rx: ab.rx || 0,
      });

      const resolvedScope: ExportScope =
        requestedScope === 'selection' && active
          ? 'selection'
          : requestedScope === 'frame' && targetAB
          ? 'frame'
          : requestedScope === 'project'
          ? 'project'
          : active
          ? 'selection'
          : targetAB
          ? 'frame'
          : 'project';

      if (resolvedScope === 'selection' && active) {
        const isMulti = active.type === 'activeselection' || active instanceof ActiveSelection;
        const selectedObjs = isMulti
          ? ((active as ActiveSelection).getObjects() as StudioFabricObject[])
          : [active];
        const b = active.getBoundingRect();
        const bounds: AssetBounds = {
          left: b.left,
          top: b.top,
          width: Math.max(1, b.width),
          height: Math.max(1, b.height),
        };
        const name = isMulti
          ? `${selectedObjs.length}_Layers`
          : active.name || active.type || 'Layer';
        return {
          scope: 'selection' as ExportScope,
          name,
          bounds,
          objects: selectedObjs,
          serializedObjects: selectedObjs.map((obj) => obj.toObject() as Record<string, unknown>),
          activeTarget: active,
          artboard: targetAB,
          artboardMeta: targetAB ? toArtboardMeta(targetAB) : null,
          allArtboardsMeta: targetAB ? [toArtboardMeta(targetAB)] : [],
        };
      }

      if (resolvedScope === 'frame' && targetAB) {
        const abLeft = targetAB.left || 0;
        const abTop = targetAB.top || 0;
        const abW = Math.max(1, targetAB.width || 393);
        const abH = Math.max(1, targetAB.height || 852);
        const enclosedLayers = allObjects.filter((obj) => {
          if (isArtboardObject(obj)) return false;
          const b = obj.getBoundingRect();
          const cx = b.left + b.width / 2;
          const cy = b.top + b.height / 2;
          const overlaps =
            b.left < abLeft + abW &&
            b.left + b.width > abLeft &&
            b.top < abTop + abH &&
            b.top + b.height > abTop;
          const centerInside = cx >= abLeft && cx <= abLeft + abW && cy >= abTop && cy <= abTop + abH;
          return centerInside || overlaps;
        });
        const frameObjs = [targetAB, ...enclosedLayers];
        return {
          scope: 'frame' as ExportScope,
          name: targetAB.name || 'Screen',
          bounds: { left: abLeft, top: abTop, width: abW, height: abH },
          objects: frameObjs,
          serializedObjects: frameObjs.map((obj) => obj.toObject() as Record<string, unknown>),
          activeTarget: null,
          artboard: targetAB,
          artboardMeta: toArtboardMeta(targetAB),
          allArtboardsMeta: [toArtboardMeta(targetAB)],
        };
      }

      let minX = Infinity;
      let minY = Infinity;
      let maxX = -Infinity;
      let maxY = -Infinity;
      for (const obj of allObjects) {
        const b = obj.getBoundingRect();
        minX = Math.min(minX, b.left);
        minY = Math.min(minY, b.top);
        maxX = Math.max(maxX, b.left + b.width);
        maxY = Math.max(maxY, b.top + b.height);
      }
      const bounds: AssetBounds =
        Number.isFinite(minX) && Number.isFinite(minY)
          ? {
              left: minX,
              top: minY,
              width: Math.max(1, maxX - minX),
              height: Math.max(1, maxY - minY),
            }
          : { left: 0, top: 0, width: 393, height: 852 };

      return {
        scope: 'project' as ExportScope,
        name: projectTitle || 'Untitled_Design',
        bounds,
        objects: allObjects,
        serializedObjects: allObjects.map((obj) => obj.toObject() as Record<string, unknown>),
        activeTarget: null,
        artboard: targetAB,
        artboardMeta: targetAB ? toArtboardMeta(targetAB) : null,
        allArtboardsMeta: artboardList.map(toArtboardMeta),
      };
    },
    [projectTitle]
  );

  const captureScopePngDataUrl = useCallback(
    (scope: ExportScope, scale: number, transparentBg: boolean): string | null => {
      const canvas = fabricRef.current;
      const data = collectScopeData(scope);
      if (!canvas || !data) return null;

      if (data.scope === 'selection' && data.activeTarget && transparentBg) {
        const maxDim = Math.max(data.bounds.width, data.bounds.height);
        const safeMult = maxDim * scale > 4096 ? Math.max(0.5, 4096 / maxDim) : scale;
        return data.activeTarget.toDataURL({ format: 'png', multiplier: safeMult });
      }

      const origW = canvas.getWidth();
      const origH = canvas.getHeight();
      const origVpt = canvas.viewportTransform.slice() as [
        number,
        number,
        number,
        number,
        number,
        number,
      ];
      const origBg = canvas.backgroundColor;
      const prevActive = canvas.getActiveObject();
      const origAbFill =
        data.scope === 'frame' && transparentBg && data.artboard ? data.artboard.fill : undefined;

      const capW = Math.max(1, Math.ceil(data.bounds.width));
      const capH = Math.max(1, Math.ceil(data.bounds.height));
      const maxDim = Math.max(capW, capH);
      const safeMult = maxDim * scale > 4096 ? Math.max(0.5, 4096 / maxDim) : scale;

      try {
        if (prevActive) canvas.discardActiveObject();
        if (data.scope === 'frame' && transparentBg && data.artboard) {
          data.artboard.set('fill', 'transparent');
        }
        if (data.scope === 'project' && !transparentBg) {
          canvas.backgroundColor = isDark ? '#141416' : '#EBEBF0';
        } else if (transparentBg) {
          canvas.backgroundColor = '';
        }

        canvas.setDimensions({ width: capW, height: capH }, { backstoreOnly: true });
        canvas.setViewportTransform([1, 0, 0, 1, -data.bounds.left, -data.bounds.top]);
        canvas.renderAll();

        return canvas.toDataURL({
          format: 'png',
          multiplier: safeMult,
          left: 0,
          top: 0,
          width: capW,
          height: capH,
        });
      } finally {
        if (data.scope === 'frame' && transparentBg && data.artboard && origAbFill !== undefined) {
          data.artboard.set('fill', origAbFill);
        }
        canvas.backgroundColor = origBg;
        canvas.setDimensions({ width: origW, height: origH }, { backstoreOnly: true });
        canvas.setViewportTransform(origVpt);
        if (prevActive) canvas.setActiveObject(prevActive);
        canvas.requestRenderAll();
      }
    },
    [collectScopeData, isDark]
  );

  const buildScopeSvgString = useCallback(
    (scope: ExportScope, transparentBg: boolean): string => {
      const canvas = fabricRef.current;
      const data = collectScopeData(scope);
      if (!canvas || !data) return '';

      if (data.scope === 'selection' && data.activeTarget) {
        const rawFragment = data.activeTarget.toSVG();
        const bgColor = transparentBg
          ? null
          : typeof data.artboard?.fill === 'string'
          ? data.artboard.fill
          : '#FFFFFF';
        return buildStandaloneSvg(rawFragment, data.bounds.width, data.bounds.height, {
          viewBoxX: data.bounds.left,
          viewBoxY: data.bounds.top,
          backgroundColor: bgColor,
          title: data.name,
        });
      }

      const origAbFill =
        data.scope === 'frame' && transparentBg && data.artboard ? data.artboard.fill : undefined;
      try {
        if (data.scope === 'frame' && transparentBg && data.artboard) {
          data.artboard.set('fill', 'transparent');
        }
        const safeW = Math.max(1, Math.round(data.bounds.width));
        const safeH = Math.max(1, Math.round(data.bounds.height));
        const rawCanvasSvg = canvas.toSVG({
          viewBox: {
            x: Math.round(data.bounds.left),
            y: Math.round(data.bounds.top),
            width: safeW,
            height: safeH,
          },
          width: `${safeW}`,
          height: `${safeH}`,
        });
        return buildStandaloneSvg(rawCanvasSvg, safeW, safeH, {
          viewBoxX: Math.round(data.bounds.left),
          viewBoxY: Math.round(data.bounds.top),
          title: data.name,
        });
      } finally {
        if (data.scope === 'frame' && transparentBg && data.artboard && origAbFill !== undefined) {
          data.artboard.set('fill', origAbFill);
        }
      }
    },
    [collectScopeData]
  );

  const buildScopeTextPayload = useCallback(
    (options: Pick<ExportAssetOptions, 'format' | 'scope' | 'transparentBg' | 'includeCss'>): string => {
      const data = collectScopeData(options.scope);
      if (!data) return '';

      if (options.format === 'svg') {
        return buildScopeSvgString(options.scope, options.transparentBg);
      }

      if (options.format === 'json') {
        const payload = buildAssetJsonPayload({
          projectTitle,
          scope: data.scope,
          name: data.name,
          bounds: data.bounds,
          objects: data.serializedObjects,
          artboard: data.artboardMeta,
          css: options.includeCss && data.scope !== 'project' ? cssPreview : undefined,
        });
        return JSON.stringify(payload, null, 2);
      }

      const bundle = buildOscellionBundle({
        projectTitle,
        scope: data.scope,
        name: data.name,
        objects: data.serializedObjects,
        bounds: data.bounds,
        artboards: data.allArtboardsMeta,
      });
      return JSON.stringify(bundle, null, 2);
    },
    [buildScopeSvgString, collectScopeData, cssPreview, projectTitle]
  );

  const getExportPreview = useCallback(
    (scope: ExportScope, transparentBg: boolean, format: ExportFormat): ExportPreviewInfo => {
      const data = collectScopeData(scope);
      if (!data) {
        return { dataUrl: null, width: 0, height: 0, objectCount: 0, label: 'Nothing to export' };
      }
      const dataUrl = captureScopePngDataUrl(scope, 1, transparentBg);
      let codeSnippet: string | undefined;
      if (format !== 'png') {
        const raw = buildScopeTextPayload({
          format,
          scope,
          transparentBg,
          includeCss: true,
        });
        codeSnippet = raw.length > 10000 ? `${raw.slice(0, 10000)}\n/* … truncated preview … */` : raw;
      }
      return {
        dataUrl,
        width: Math.max(1, Math.round(data.bounds.width)),
        height: Math.max(1, Math.round(data.bounds.height)),
        objectCount: data.objects.length,
        label: data.name,
        codeSnippet,
      };
    },
    [buildScopeTextPayload, captureScopePngDataUrl, collectScopeData]
  );

  const executeAssetDownload = useCallback(
    (options: ExportAssetOptions) => {
      const baseName = sanitizeExportFilename(options.filename, 'design_asset');
      const ext = getExportExtension(options.format);
      const fullName = `${baseName}.${ext}`;

      if (options.format === 'png') {
        const dataUrl = captureScopePngDataUrl(options.scope, options.scale, options.transparentBg);
        if (!dataUrl) {
          showToast('Nothing available to export', 'error');
          return;
        }
        const a = document.createElement('a');
        a.href = dataUrl;
        a.download = fullName;
        a.click();
        showToast(`Exported ${fullName} (${options.scale}×)`, 'success');
        return;
      }

      const content = buildScopeTextPayload(options);
      if (!content) {
        showToast('Nothing available to export', 'error');
        return;
      }
      const blob = new Blob([content], { type: getExportMimeType(options.format) });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = fullName;
      a.click();
      URL.revokeObjectURL(url);
      showToast(`Exported ${fullName}`, 'success');
    },
    [buildScopeTextPayload, captureScopePngDataUrl, showToast]
  );

  const handleCopyExportCode = useCallback(
    async (options: ExportAssetOptions) => {
      if (options.format === 'png') return;
      const content = buildScopeTextPayload(options);
      if (!content) return;
      try {
        await navigator.clipboard.writeText(content);
      } catch {
        const ta = document.createElement('textarea');
        ta.value = content;
        ta.style.position = 'fixed';
        ta.style.left = '-9999px';
        document.body.appendChild(ta);
        ta.select();
        document.execCommand('copy');
        ta.remove();
      }
      showToast(`Copied ${options.format.toUpperCase()} to clipboard`, 'success');
    },
    [buildScopeTextPayload, showToast]
  );

  const handleExportAsset = useCallback(
    (format: ExportFormat, scopeOverride?: ExportScope) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const active = canvas.getActiveObject() as StudioFabricObject | undefined;
      const scope: ExportScope = scopeOverride || (active ? 'selection' : 'frame');
      const data = collectScopeData(scope);
      if (!data) {
        showToast('Select a layer or Screen Frame to export', 'error');
        return;
      }
      executeAssetDownload({
        format,
        scope: data.scope,
        scale: 2,
        transparentBg: data.scope === 'selection',
        includeCss: true,
        filename: data.name,
      });
    },
    [collectScopeData, executeAssetDownload, showToast]
  );

  const handleExportProject = useCallback(() => {
    executeAssetDownload({
      format: 'oscellion',
      scope: 'project',
      scale: 2,
      transparentBg: true,
      includeCss: false,
      filename: projectTitle || 'project',
    });
  }, [executeAssetDownload, projectTitle]);

  const handleImportProject = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = async () => {
        const raw = reader.result as string;
        if (!raw) return;
        try {
          const parsed = parseImportedDesignPayload(raw);
          if (parsed.kind === 'full-canvas' && parsed.canvasJson) {
            await loadHistorySnapshot(JSON.stringify(parsed.canvasJson));
            if (parsed.projectTitle) {
              setProjectTitle(parsed.projectTitle);
              try {
                localStorage.setItem(TITLE_KEY, parsed.projectTitle);
              } catch {}
            }
            saveHistory();
            handleZoomToFit();
            showToast(`Opened ${parsed.name || parsed.projectTitle || 'project'}`, 'success');
            return;
          }

          if (parsed.kind === 'asset-objects' && parsed.objects && parsed.objects.length > 0) {
            const canvas = fabricRef.current;
            if (!canvas) return;
            const enlivened = (await util.enlivenObjects(parsed.objects)) as StudioFabricObject[];
            if (enlivened.length === 0) {
              showToast('Asset file contained no importable layers', 'error');
              return;
            }
            canvas.discardActiveObject();
            const added: StudioFabricObject[] = [];
            enlivened.forEach((obj, idx) => {
              if (isArtboardObject(obj)) return;
              obj.id = `imp_${Date.now()}_${idx}`;
              if (typeof obj.left === 'number') obj.set('left', obj.left + 16);
              if (typeof obj.top === 'number') obj.set('top', obj.top + 16);
              obj.setCoords();
              canvas.add(obj);
              added.push(obj);
            });
            if (added.length === 1) {
              canvas.setActiveObject(added[0]);
            } else if (added.length > 1) {
              const sel = new ActiveSelection(added, { canvas });
              canvas.setActiveObject(sel);
            }
            canvas.requestRenderAll();
            syncCanvasUI();
            saveHistory();
            showToast(`Imported ${added.length} layer${added.length === 1 ? '' : 's'} onto canvas`, 'success');
            return;
          }

          showToast('Invalid project or asset file', 'error');
        } catch {
          showToast('Invalid .oscln or .json file', 'error');
        }
      };
      reader.readAsText(file);
      e.target.value = '';
    },
    [handleZoomToFit, loadHistorySnapshot, saveHistory, showToast, syncCanvasUI]
  );

  // Load saved custom fonts (.otf / .ttf) on mount
  useEffect(() => {
    let cancelled = false;
    const saved = readSavedCustomFonts();
    if (!saved.length) return;
    void Promise.all(saved.map((entry) => loadCustomFontInBrowser(entry))).then(() => {
      if (cancelled) return;
      setCustomFonts(saved);
      fabricRef.current?.requestRenderAll();
    });
    return () => {
      cancelled = true;
    };
  }, []);

  const handleImportCustomFont = useCallback(
    async (e: React.ChangeEvent<HTMLInputElement>) => {
      const files = Array.from(e.target.files || []);
      if (!files.length) return;

      const existingFamilies = customFonts.map((f) => f.family);
      const newlyLoaded: CustomFontEntry[] = [];

      for (const file of files) {
        if (!isSupportedFontFile(file.name)) {
          showToast(`Unsupported font file: ${file.name} (use .otf or .ttf)`, 'error');
          continue;
        }
        try {
          const dataUrl = await new Promise<string>((resolve, reject) => {
            const reader = new FileReader();
            reader.onload = () => resolve(String(reader.result || ''));
            reader.onerror = () => reject(new Error('Failed to read font file'));
            reader.readAsDataURL(file);
          });
          const family = parseFontFamilyFromFilename(file.name, [
            ...existingFamilies,
            ...newlyLoaded.map((f) => f.family),
          ]);
          const entry: CustomFontEntry = {
            id: `font_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
            family,
            fileName: file.name,
            format: getFontFormatFromFilename(file.name),
            dataUrl,
          };
          const ok = await loadCustomFontInBrowser(entry);
          if (ok) {
            newlyLoaded.push(entry);
          } else {
            showToast(`Could not parse font "${file.name}"`, 'error');
          }
        } catch {
          showToast(`Failed to import "${file.name}"`, 'error');
        }
      }

      e.target.value = '';
      if (!newlyLoaded.length) return;

      const updated = [...newlyLoaded, ...customFonts];
      setCustomFonts(updated);
      saveCustomFonts(updated);

      // Automatically apply the first imported font if a text object is currently selected
      const canvas = fabricRef.current;
      const active = canvas?.getActiveObject();
      if (
        canvas &&
        active &&
        (active.type === 'i-text' || active.type === 'text' || active.type === 'textbox')
      ) {
        active.set('fontFamily', newlyLoaded[0].family);
        if (typeof (active as unknown as IText).initDimensions === 'function') {
          (active as unknown as IText).initDimensions();
        }
        active.set('dirty', true);
        canvas.requestRenderAll();
        syncCanvasUI();
        saveHistory();
      }
      showToast(
        newlyLoaded.length === 1
          ? `Imported font "${newlyLoaded[0].family}"`
          : `Imported ${newlyLoaded.length} custom fonts`,
        'success'
      );
    },
    [customFonts, saveHistory, showToast, syncCanvasUI]
  );

  const handleRemoveCustomFont = useCallback(
    (fontId: string) => {
      const target = customFonts.find((f) => f.id === fontId);
      const next = customFonts.filter((f) => f.id !== fontId);
      setCustomFonts(next);
      saveCustomFonts(next);
      if (target) {
        showToast(`Removed font "${target.family}"`);
      }
    },
    [customFonts, showToast]
  );

  const handleUploadIconsJson = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        const parsed = parseCustomIconsJson(String(reader.result || ''));
        if (parsed) {
          setIconLibrary(parsed);
          showToast('Custom icon library loaded', 'success');
        } else {
          showToast('Invalid icons.json format', 'error');
        }
      };
      reader.readAsText(file);
      e.target.value = '';
    },
    [showToast]
  );

  // Inspector property mutation callbacks
  const handleUpdateArtboard = useCallback(
    (patch: Partial<Pick<ArtboardSummary, 'name' | 'width' | 'height' | 'fill' | 'rx'>>) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const ab = (canvas.getObjects() as StudioFabricObject[]).find(
        (o) => isArtboardObject(o) && o.id === activeArtboardIdRef.current
      );
      if (!ab) return;
      if (patch.name !== undefined) ab.name = patch.name;
      if (patch.width !== undefined) ab.set('width', patch.width);
      if (patch.height !== undefined) ab.set('height', patch.height);
      if (patch.fill !== undefined) ab.set('fill', patch.fill);
      if (patch.rx !== undefined) ab.set({ rx: patch.rx, ry: patch.rx });
      ab.setCoords();
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleApplyDevicePreset = useCallback(
    (preset: string) => {
      const [w, h] = preset.split('x').map(Number);
      if (!w || !h) return;
      handleUpdateArtboard({ width: w, height: h });
      requestAnimationFrame(handleZoomToFit);
    },
    [handleUpdateArtboard, handleZoomToFit]
  );

  const handleDuplicateArtboard = useCallback(async () => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const sourceAB = (canvas.getObjects() as StudioFabricObject[]).find(
      (o) => isArtboardObject(o) && o.id === activeArtboardIdRef.current
    );
    if (!sourceAB) return;

    isProcessingHistoryRef.current = true;
    const nextNum = ++artboardCounterRef.current;
    const offsetX = (sourceAB.width || 393) + 100;
    const newAB = (await sourceAB.clone()) as StudioFabricObject;
    newAB.set({
      left: (sourceAB.left || 0) + offsetX,
      selectable: false,
      evented: false,
    });
    newAB.id = `artboard_${nextNum}`;
    newAB.name = `${sourceAB.name || 'Screen'} Copy`;
    newAB.isArtboard = true;
    canvas.add(newAB);
    canvas.sendObjectToBack(newAB);

    const children = (canvas.getObjects() as StudioFabricObject[]).filter((o) => {
      if (isArtboardObject(o)) return false;
      const c = o.getCenterPoint();
      return (
        c.x >= (sourceAB.left || 0) &&
        c.x <= (sourceAB.left || 0) + (sourceAB.width || 393) &&
        c.y >= (sourceAB.top || 0) &&
        c.y <= (sourceAB.top || 0) + (sourceAB.height || 852)
      );
    });
    for (const child of children) {
      const cloned = (await child.clone()) as StudioFabricObject;
      cloned.set({ left: (child.left || 0) + offsetX });
      cloned.id = nextObjId();
      canvas.add(cloned);
    }

    activeArtboardIdRef.current = newAB.id;
    isProcessingHistoryRef.current = false;
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(`Duplicated ${sourceAB.name}`, 'success');
  }, [nextObjId, saveHistory, showToast, syncCanvasUI]);

  const handleDeleteArtboard = useCallback(() => {
    const canvas = fabricRef.current;
    if (!canvas) return;
    const targetId = activeArtboardIdRef.current;
    if (targetId === 'artboard_1') return;
    const allObjs = canvas.getObjects() as StudioFabricObject[];
    const ab = allObjs.find((o) => isArtboardObject(o) && o.id === targetId);
    if (!ab) return;

    // Clean up any dangling prototype links pointing to the deleted artboard
    allObjs.forEach((o) => {
      if (o.protoTargetId === targetId) {
        delete o.protoTargetId;
      }
    });
    canvas.remove(ab);
    activeArtboardIdRef.current = 'artboard_1';
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast('Deleted Screen Frame');
  }, [saveHistory, showToast, syncCanvasUI]);

  // Fixed X/Y update (Bug #1 fixed!)
  const handleUpdatePosition = useCallback(
    (axis: 'left' | 'top', value: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj) return;
      obj.set(axis, value);
      obj.setCoords();
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateDimension = useCallback(
    (axis: 'width' | 'height', value: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj || !Number.isFinite(value) || value <= 0) return;

      const next = computeAspectDimension(
        axis,
        value,
        obj.getScaledWidth(),
        obj.getScaledHeight(),
        lockRatioRef.current
      );
      if (obj.type === 'rect') {
        obj.set({ width: next.width, height: next.height, scaleX: 1, scaleY: 1 });
      } else {
        obj.set({
          scaleX: obj.width ? next.width / obj.width : 1,
          scaleY: obj.height ? next.height / obj.height : 1,
        });
      }
      obj.setCoords();
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateAngle = useCallback(
    (angle: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj) return;
      obj.set('angle', angle);
      obj.setCoords();
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleFlipObject = useCallback(
    (axis: 'x' | 'y') => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj) return;
      if (axis === 'x') obj.set('flipX', !obj.flipX);
      else obj.set('flipY', !obj.flipY);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const applyCornerRadiiToObject = useCallback(
    (
      target: StudioFabricObject,
      mode: 'uniform' | 'split',
      uniformR: number,
      splitRadii?: CornerRadii
    ) => {
      const applySingle = (o: StudioFabricObject) => {
        if (!supportsCornerRadiusObject(o)) return;
        const maxR = Math.floor(Math.max(0, Math.min(o.getScaledWidth(), o.getScaledHeight()) / 2));
        if (mode === 'uniform') {
          const clamped = Math.max(0, Math.min(maxR, Math.round(uniformR)));
          o.independentCorners = false;
          o.cornerRadii = { tl: clamped, tr: clamped, br: clamped, bl: clamped };
          o.set({ rx: clamped, ry: clamped, dirty: true });
        } else if (splitRadii) {
          const next: CornerRadii = {
            tl: Math.max(0, Math.min(maxR, Math.round(splitRadii.tl))),
            tr: Math.max(0, Math.min(maxR, Math.round(splitRadii.tr))),
            br: Math.max(0, Math.min(maxR, Math.round(splitRadii.br))),
            bl: Math.max(0, Math.min(maxR, Math.round(splitRadii.bl))),
          };
          const avg = Math.round((next.tl + next.tr + next.br + next.bl) / 4);
          o.independentCorners = true;
          o.cornerRadii = next;
          o.set({ rx: avg, ry: avg, dirty: true });
        }

        // For Groups (readymade cards, buttons, navbars, unlock screens), also sync any full-size background Rect
        if (o.type === 'group') {
          const gw = o.width || 0;
          const gh = o.height || 0;
          const children = (o as unknown as Group).getObjects() as StudioFabricObject[];
          for (const child of children) {
            if (
              child.type === 'rect' &&
              (child.width || 0) * Math.abs(child.scaleX || 1) >= gw * 0.85 &&
              (child.height || 0) * Math.abs(child.scaleY || 1) >= gh * 0.85
            ) {
              child.independentCorners = o.independentCorners;
              child.cornerRadii = o.cornerRadii ? { ...o.cornerRadii } : undefined;
              child.set({ rx: o.rx || 0, ry: o.ry || 0, dirty: true });
            }
          }
          o.set('dirty', true);
        }
      };

      if (target.type === 'activeselection' || target.type === 'activeSelection') {
        const members = (target as unknown as ActiveSelection).getObjects() as StudioFabricObject[];
        members.forEach(applySingle);
      } else {
        applySingle(target);
      }
    },
    []
  );

  const handleUpdateUniformRadius = useCallback(
    (r: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      applyCornerRadiiToObject(obj, 'uniform', r);
      canvas.requestRenderAll();
      renderOverlay();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [applyCornerRadiiToObject, renderOverlay, saveHistoryDebounced, syncCanvasUI]
  );

  const handleToggleSplitRadius = useCallback(
    (split: boolean) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      const targets =
        obj.type === 'activeselection' || obj.type === 'activeSelection'
          ? ((obj as unknown as ActiveSelection).getObjects() as StudioFabricObject[])
          : [obj];
      targets.forEach((t) => {
        if (!supportsCornerRadiusObject(t)) return;
        t.independentCorners = split;
        if (split && !t.cornerRadii) {
          const r = t.rx || 0;
          t.cornerRadii = { tl: r, tr: r, br: r, bl: r };
        }
        t.set('dirty', true);
      });
      allCornersSelectedRef.current = !split;
      canvas.requestRenderAll();
      renderOverlay();
      syncCanvasUI();
      saveHistory();
    },
    [renderOverlay, saveHistory, syncCanvasUI]
  );

  const handleUpdateSplitRadii = useCallback(
    (radii: CornerRadii) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      applyCornerRadiiToObject(obj, 'split', 0, radii);
      canvas.requestRenderAll();
      renderOverlay();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [applyCornerRadiiToObject, renderOverlay, saveHistoryDebounced, syncCanvasUI]
  );

  const replaceActivePolygonWithPoints = useCallback(
    (worldPoints: VectorPoint[]) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj || worldPoints.length < 2) return;

      if (obj.type === 'line' && worldPoints.length === 2) {
        const replacement = new Line(
          [worldPoints[0].x, worldPoints[0].y, worldPoints[1].x, worldPoints[1].y],
          {
            stroke: obj.stroke || '#0A84FF',
            strokeWidth: obj.strokeWidth || 3,
            strokeDashArray: obj.strokeDashArray,
            opacity: obj.opacity,
            shadow: obj.shadow,
          }
        ) as StudioFabricObject;
        replacement.id = obj.id || nextObjId();
        replacement.name = obj.name || 'Line';
        replacement.customType = 'line';
        replacement.strokeDashStyle = obj.strokeDashStyle;
        isProcessingHistoryRef.current = true;
        canvas.remove(obj);
        canvas.add(replacement);
        canvas.setActiveObject(replacement);
        isProcessingHistoryRef.current = false;
        canvas.requestRenderAll();
        syncCanvasUI();
        saveHistoryDebounced();
        return;
      }

      const minX = Math.min(...worldPoints.map((p) => p.x));
      const minY = Math.min(...worldPoints.map((p) => p.y));
      const localPoints = worldPoints.map((p) => ({ x: p.x - minX, y: p.y - minY }));

      isProcessingHistoryRef.current = true;
      const replacement = new Polygon(localPoints, {
        left: minX,
        top: minY,
        fill: obj.fill,
        stroke: obj.stroke,
        strokeWidth: obj.strokeWidth,
        strokeDashArray: obj.strokeDashArray,
        opacity: obj.opacity,
        shadow: obj.shadow,
      }) as StudioFabricObject;
      replacement.id = obj.id || nextObjId();
      replacement.name = obj.name || 'Vector Polygon';
      replacement.customType = obj.customType === 'star' || obj.customType === 'polygon' ? obj.customType : 'polygon';
      replacement.numPoints = localPoints.length;
      replacement.strokeDashStyle = obj.strokeDashStyle;
      replacement.insetShadowEnabled = obj.insetShadowEnabled;
      replacement.insetShadowX = obj.insetShadowX;
      replacement.insetShadowY = obj.insetShadowY;
      replacement.insetShadowBlur = obj.insetShadowBlur;
      replacement.insetShadowColor = obj.insetShadowColor;
      replacement.insetShadowOpacity = obj.insetShadowOpacity;
      replacement.bevelEnabled = obj.bevelEnabled;
      replacement.bevelSize = obj.bevelSize;
      replacement.bevelAngle = obj.bevelAngle;
      replacement.bevelStrength = obj.bevelStrength;
      replacement.bevelHighlightColor = obj.bevelHighlightColor;
      replacement.bevelShadowColor = obj.bevelShadowColor;
      replacement.protoTargetId = obj.protoTargetId;
      replacement.protoTransition = obj.protoTransition;

      canvas.remove(obj);
      canvas.add(replacement);
      canvas.setActiveObject(replacement);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [nextObjId, saveHistoryDebounced, syncCanvasUI]
  );

  const handleConvertToEditablePoints = useCallback(() => {
    const canvas = fabricRef.current;
    const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
    if (!canvas || !obj) return;
    const left = obj.left || 0;
    const top = obj.top || 0;
    const w = obj.getScaledWidth();
    const h = obj.getScaledHeight();

    let worldPoints: VectorPoint[];
    if (obj.type === 'triangle') {
      worldPoints = [
        { x: Math.round(left + w / 2), y: Math.round(top) },
        { x: Math.round(left + w), y: Math.round(top + h) },
        { x: Math.round(left), y: Math.round(top + h) },
      ];
    } else {
      worldPoints = rectToPolygonPoints(w, h).map((p) => ({
        x: Math.round(left + p.x),
        y: Math.round(top + p.y),
      }));
    }
    replaceActivePolygonWithPoints(worldPoints);
    selectTool('point-edit');
    showToast('Converted to editable vector points', 'success');
  }, [replaceActivePolygonWithPoints, selectTool, showToast]);

  const handleUpdateVertexPoint = useCallback(
    (index: number, x: number, y: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!obj) return;
      const pts =
        obj.type === 'polygon'
          ? getPolygonWorldPoints(obj as unknown as Polygon)
          : obj.type === 'line'
          ? getLineWorldPoints(obj as unknown as Line)
          : [];
      if (index < 0 || index >= pts.length) return;
      const next = pts.map((p, i) => (i === index ? { x, y } : p));
      replaceActivePolygonWithPoints(next);
    },
    [replaceActivePolygonWithPoints]
  );

  const handleUpdateSegmentLength = useCallback(
    (segmentIndex: number, lengthPx: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!obj) return;
      const pts =
        obj.type === 'polygon'
          ? getPolygonWorldPoints(obj as unknown as Polygon)
          : obj.type === 'line'
          ? getLineWorldPoints(obj as unknown as Line)
          : [];
      if (pts.length < 2) return;
      const next = setSegmentLength(pts, segmentIndex, lengthPx);
      replaceActivePolygonWithPoints(next);
    },
    [replaceActivePolygonWithPoints]
  );

  const handleInsertMidpointVertex = useCallback(
    (segmentIndex: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!obj || obj.type !== 'polygon') return;
      const pts = getPolygonWorldPoints(obj as unknown as Polygon);
      const next = insertMidpointVertex(pts, segmentIndex);
      replaceActivePolygonWithPoints(next);
      showToast('Added midpoint vertex', 'success');
    },
    [replaceActivePolygonWithPoints, showToast]
  );

  const handleDeleteVertexPoint = useCallback(
    (index: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!obj || obj.type !== 'polygon') return;
      const pts = getPolygonWorldPoints(obj as unknown as Polygon);
      if (pts.length <= 3) return;
      const next = pts.filter((_, i) => i !== index);
      replaceActivePolygonWithPoints(next);
    },
    [replaceActivePolygonWithPoints]
  );

  const handleUpdatePolygonPoints = useCallback(
    (pts: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      const outer = (obj.width || 100) / 2;
      const isStar = obj.customType === 'star';
      const polyPoints = isStar
        ? generateStarPoints(pts, outer, 0.48)
        : generateRegularPolygonPoints(pts, outer);

      isProcessingHistoryRef.current = true;
      const replacement = new Polygon(polyPoints, {
        left: obj.left,
        top: obj.top,
        scaleX: obj.scaleX,
        scaleY: obj.scaleY,
        angle: obj.angle,
        fill: obj.fill,
        stroke: obj.stroke,
        strokeWidth: obj.strokeWidth,
        opacity: obj.opacity,
        shadow: obj.shadow,
      }) as StudioFabricObject;
      replacement.id = obj.id || nextObjId();
      replacement.name = obj.name || (isStar ? 'Star' : 'Polygon');
      replacement.customType = isStar ? 'star' : 'polygon';
      replacement.numPoints = pts;
      replacement.insetShadowEnabled = obj.insetShadowEnabled;
      replacement.bevelEnabled = obj.bevelEnabled;
      replacement.protoTargetId = obj.protoTargetId;
      replacement.protoTransition = obj.protoTransition;

      canvas.remove(obj);
      canvas.add(replacement);
      canvas.setActiveObject(replacement);
      isProcessingHistoryRef.current = false;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [nextObjId, saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateTextProp = useCallback(
    (prop: string, value: string | number | boolean) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj) return;
      obj.set(prop as keyof FabricObject, value as never);
      if (
        (prop === 'fontFamily' || prop === 'fontSize' || prop === 'fontWeight') &&
        typeof (obj as unknown as IText).initDimensions === 'function'
      ) {
        (obj as unknown as IText).initDimensions();
      }
      obj.set('dirty', true);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateOpacity = useCallback(
    (percent: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj) return;
      const alpha = percentToOpacity(percent);
      const targets =
        obj.type === 'activeselection' || obj.type === 'activeSelection'
          ? (obj as unknown as ActiveSelection).getObjects()
          : [obj];
      targets.forEach((target) => {
        target.set({ opacity: alpha, dirty: true });
      });
      if (targets.length > 1) {
        obj.set('dirty', true);
      }
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateBlendMode = useCallback(
    (mode: string) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj) return;
      obj.set('globalCompositeOperation', mode as GlobalCompositeOperation);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const handleUpdateBackdropBlur = useCallback(
    (blur: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      const targets =
        obj.type === 'activeselection' || obj.type === 'activeSelection'
          ? ((obj as unknown as ActiveSelection).getObjects() as StudioFabricObject[])
          : [obj];
      targets.forEach((t) => {
        t.backdropBlur = blur;
        t.set('dirty', true);
      });
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateLayerBlur = useCallback(
    (blur: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      const targets =
        obj.type === 'activeselection' || obj.type === 'activeSelection'
          ? ((obj as unknown as ActiveSelection).getObjects() as StudioFabricObject[])
          : [obj];
      targets.forEach((t) => {
        t.layerBlur = blur;
        t.set('dirty', true);
      });
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateSolidFill = useCallback(
    (color: string) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      obj.gradientEnabled = false;
      if (obj.customType === 'path') {
        obj.set({ stroke: color, fill: 'transparent' });
      } else {
        obj.set('fill', color);
        if (obj.type === 'group' && obj.customType === 'icon') {
          (obj as unknown as Group).getObjects().forEach((c) => c.set('fill', color));
        }
      }
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateGradientFill = useCallback(
    (enabled: boolean, start: string, end: string, angle: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      obj.gradientEnabled = enabled;
      obj.gradientStart = start;
      obj.gradientEnd = end;
      obj.gradientAngle = angle;
      const fillVal = enabled ? createLinearGradientFill(start, end, angle) : start;
      obj.set('fill', fillVal);
      if (obj.type === 'group') {
        const bgChild = (obj as unknown as Group)
          .getObjects()
          .find(
            (c) =>
              c.type === 'rect' ||
              c.type === 'circle' ||
              c.type === 'polygon' ||
              c.type === 'triangle'
          ) as StudioFabricObject | undefined;
        if (bgChild) {
          bgChild.gradientEnabled = enabled;
          bgChild.gradientStart = start;
          bgChild.gradientEnd = end;
          bgChild.gradientAngle = angle;
          bgChild.set('fill', fillVal);
          bgChild.dirty = true;
        }
      }
      obj.dirty = true;
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateStroke = useCallback(
    (color: string, width: number, style: StrokeDashStyle) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      const dash = dashArrayForStyle(style, width);
      obj.strokeDashStyle = style;
      obj.set({ stroke: color, strokeWidth: width, strokeDashArray: dash });
      if (obj.type === 'group' && obj.customType === 'icon') {
        (obj as unknown as Group).getObjects().forEach((c) =>
          c.set({ stroke: color, strokeWidth: width, strokeDashArray: dash })
        );
      }
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateShadow = useCallback(
    (enabled: boolean, x: number, y: number, blur: number, color: string, opacity: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj) return;
      if (!enabled) {
        obj.set('shadow', null);
      } else {
        obj.set(
          'shadow',
          new Shadow({
            color: hexToRgba(color, opacity),
            offsetX: x,
            offsetY: y,
            blur,
          })
        );
      }
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleToggleIndependentBorders = useCallback(
    (enabled: boolean) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      obj.independentBorders = enabled;
      if (enabled && !obj.borderSides) {
        const sw = Math.max(1, obj.strokeWidth || 2);
        obj.borderSides = { top: sw, right: sw, bottom: sw, left: sw };
      }
      if (enabled && (!obj.stroke || obj.stroke === 'transparent')) {
        obj.set('stroke', '#007AFF');
      }
      obj.set('dirty', true);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const handleUpdateBorderSides = useCallback(
    (sides: BorderSides) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      obj.independentBorders = true;
      obj.borderSides = sides;
      if (!obj.stroke || obj.stroke === 'transparent') {
        obj.set('stroke', '#007AFF');
      }
      obj.set('dirty', true);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateInsetShadow = useCallback(
    (enabled: boolean, x: number, y: number, blur: number, color: string, opacity: number) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      obj.insetShadowEnabled = enabled;
      obj.insetShadowX = x;
      obj.insetShadowY = y;
      obj.insetShadowBlur = blur;
      obj.insetShadowColor = color;
      obj.insetShadowOpacity = opacity;
      obj.set('dirty', true);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleCopyStyle = useCallback(() => {
    const canvas = fabricRef.current;
    const active = canvas?.getActiveObject();
    const state = extractSelectedState(active);
    if (!state) {
      showToast('Select a layer first to copy its style', 'error');
      return;
    }
    const snap = extractLayerStyleSnapshot(state);
    setCopiedStyle(snap);
    const summary = summarizeCopiedStyle(snap).slice(0, 3).join(' · ');
    showToast(`Copied style from ${snap.sourceName} (${summary})`, 'success');
  }, [showToast]);

  const handlePasteStyle = useCallback(() => {
    const canvas = fabricRef.current;
    const active = canvas?.getActiveObject() as StudioFabricObject | undefined;
    if (!canvas || !active) {
      showToast('Select one or more target layers to paste style', 'error');
      return;
    }
    if (!copiedStyle) {
      showToast('Copy a layer style first (⌥⌘C)', 'error');
      return;
    }

    const targets =
      active.type === 'activeselection' || active.type === 'activeSelection'
        ? ((active as unknown as ActiveSelection).getObjects() as StudioFabricObject[])
        : [active];

    targets.forEach((t) => {
      if (isArtboardObject(t)) return;
      t.gradientEnabled = copiedStyle.gradientEnabled;
      t.gradientStart = copiedStyle.gradientStart;
      t.gradientEnd = copiedStyle.gradientEnd;
      t.gradientAngle = copiedStyle.gradientAngle;
      const fillVal = copiedStyle.gradientEnabled
        ? createLinearGradientFill(
            copiedStyle.gradientStart,
            copiedStyle.gradientEnd,
            copiedStyle.gradientAngle
          )
        : copiedStyle.fill;

      if (t.customType === 'path') {
        t.set({ stroke: copiedStyle.fill, fill: 'transparent' });
      } else {
        t.set('fill', fillVal);
      }

      const dash = dashArrayForStyle(copiedStyle.strokeDashStyle, copiedStyle.strokeWidth);
      t.strokeDashStyle = copiedStyle.strokeDashStyle;
      t.set({
        stroke: copiedStyle.stroke,
        strokeWidth: copiedStyle.strokeWidth,
        strokeDashArray: dash,
        opacity: percentToOpacity(copiedStyle.opacity),
        globalCompositeOperation: copiedStyle.blendMode as GlobalCompositeOperation,
      });

      t.independentBorders = copiedStyle.independentBorders;
      t.borderSides = { ...copiedStyle.borderSides };
      t.backdropBlur = copiedStyle.backdropBlur;
      t.layerBlur = copiedStyle.layerBlur;

      if (supportsCornerRadiusObject(t)) {
        t.independentCorners = copiedStyle.independentCorners;
        t.cornerRadii = { ...copiedStyle.cornerRadii };
        t.set({ rx: copiedStyle.rx, ry: copiedStyle.rx });
      }

      if (!copiedStyle.shadowEnabled) {
        t.set('shadow', null);
      } else {
        t.set(
          'shadow',
          new Shadow({
            color: hexToRgba(copiedStyle.shadowColor, copiedStyle.shadowOpacity),
            offsetX: copiedStyle.shadowX,
            offsetY: copiedStyle.shadowY,
            blur: copiedStyle.shadowBlur,
          })
        );
      }

      t.insetShadowEnabled = copiedStyle.insetShadowEnabled;
      t.insetShadowX = copiedStyle.insetShadowX;
      t.insetShadowY = copiedStyle.insetShadowY;
      t.insetShadowBlur = copiedStyle.insetShadowBlur;
      t.insetShadowColor = copiedStyle.insetShadowColor;
      t.insetShadowOpacity = copiedStyle.insetShadowOpacity;

      t.bevelEnabled = copiedStyle.bevelEnabled;
      t.bevelSize = copiedStyle.bevelSize;
      t.bevelAngle = copiedStyle.bevelAngle;
      t.bevelStrength = copiedStyle.bevelStrength;
      t.bevelHighlightColor = copiedStyle.bevelHighlightColor;
      t.bevelShadowColor = copiedStyle.bevelShadowColor;

      if ((t.type === 'i-text' || t.type === 'text') && copiedStyle.hasTypography) {
        const textTarget = t as unknown as IText;
        textTarget.set({
          fontFamily: copiedStyle.fontFamily,
          fontSize: copiedStyle.fontSize,
          fontWeight: copiedStyle.fontWeight,
          textAlign: copiedStyle.textAlign,
          charSpacing: copiedStyle.charSpacing,
          lineHeight: copiedStyle.lineHeight,
          underline: copiedStyle.underline,
          linethrough: copiedStyle.linethrough,
        });
      }

      t.set('dirty', true);
    });

    active.set('dirty', true);
    canvas.requestRenderAll();
    syncCanvasUI();
    saveHistory();
    showToast(
      `Pasted style from ${copiedStyle.sourceName} onto ${targets.length} ${
        targets.length === 1 ? 'layer' : 'layers'
      }`,
      'success'
    );
  }, [copiedStyle, saveHistory, showToast, syncCanvasUI]);

  const handleSelectSameFill = useCallback(() => {
    const canvas = fabricRef.current;
    const active = canvas?.getActiveObject() as StudioFabricObject | undefined;
    if (!canvas || !active) return;
    const refObj =
      active.type === 'activeselection' || active.type === 'activeSelection'
        ? ((active as unknown as ActiveSelection).getObjects()[0] as StudioFabricObject | undefined)
        : active;
    if (!refObj || typeof refObj.fill !== 'string') {
      showToast('Select a layer with a solid fill color first', 'error');
      return;
    }
    const refFill = refObj.fill;
    const matches = (canvas.getObjects() as StudioFabricObject[]).filter(
      (o) =>
        !isArtboardObject(o) &&
        !o.excludeFromExport &&
        o.visible !== false &&
        o.selectable !== false &&
        matchesSameFill(o.fill, refFill)
    );
    if (matches.length === 0) return;
    canvas.discardActiveObject();
    if (matches.length === 1) {
      canvas.setActiveObject(matches[0]);
    } else {
      const sel = new ActiveSelection(matches, { canvas });
      canvas.setActiveObject(sel);
    }
    canvas.requestRenderAll();
    syncCanvasUI();
    showToast(
      `Selected ${matches.length} ${matches.length === 1 ? 'layer' : 'layers'} matching ${refFill.toUpperCase()}`,
      'success'
    );
  }, [showToast, syncCanvasUI]);

  const handleUpdateBevel = useCallback(
    (
      enabled: boolean,
      size: number,
      angle: number,
      strength: number,
      highlightColor: string,
      shadowColor: string
    ) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      obj.bevelEnabled = enabled;
      obj.bevelSize = size;
      obj.bevelAngle = angle;
      obj.bevelStrength = strength;
      obj.bevelHighlightColor = highlightColor;
      obj.bevelShadowColor = shadowColor;
      obj.set('dirty', true);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleUpdateGroupChildColor = useCallback(
    (childIndex: number, prop: 'fill' | 'stroke', color: string) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject();
      if (!canvas || !obj || obj.type !== 'group') return;
      const children = (obj as unknown as Group).getObjects();
      const child = children[childIndex];
      if (!child) return;
      child.set(prop, color);
      child.set('dirty', true);
      obj.set('dirty', true);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistoryDebounced();
    },
    [saveHistoryDebounced, syncCanvasUI]
  );

  const handleAssignProto = useCallback(
    (targetId: string, transition: ProtoTransition) => {
      const canvas = fabricRef.current;
      const obj = canvas?.getActiveObject() as StudioFabricObject | undefined;
      if (!canvas || !obj) return;
      if (!targetId) {
        delete obj.protoTargetId;
      } else {
        obj.protoTargetId = targetId;
        obj.protoTransition = transition;
      }
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  // Layer actions
  const handleSelectLayer = useCallback(
    (id: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const target = (canvas.getObjects() as StudioFabricObject[]).find((o) => o.id === id);
      if (!target) return;
      if (isArtboardObject(target)) {
        activeArtboardIdRef.current = id;
        canvas.discardActiveObject();
        canvas.requestRenderAll();
        syncCanvasUI();
        return;
      }
      if (target.selectable !== false && target.visible !== false) {
        canvas.setActiveObject(target);
        canvas.requestRenderAll();
        syncCanvasUI();
      }
    },
    [syncCanvasUI]
  );

  const handleToggleLayerVisibility = useCallback(
    (id: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const target = (canvas.getObjects() as StudioFabricObject[]).find((o) => o.id === id);
      if (!target || isArtboardObject(target)) return;
      target.set('visible', !target.visible);
      canvas.discardActiveObject();
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const handleToggleLayerLock = useCallback(
    (id: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const target = (canvas.getObjects() as StudioFabricObject[]).find((o) => o.id === id);
      if (!target || isArtboardObject(target)) return;
      const willUnlock = target.selectable === false;
      target.set({
        selectable: willUnlock,
        evented: willUnlock,
        lockMovementX: !willUnlock,
        lockMovementY: !willUnlock,
        lockRotation: !willUnlock,
        lockScalingX: !willUnlock,
        lockScalingY: !willUnlock,
      });
      canvas.discardActiveObject();
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const handleRenameLayer = useCallback(
    (id: string, name: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const target = (canvas.getObjects() as StudioFabricObject[]).find((o) => o.id === id);
      if (!target) return;
      target.name = name;
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const handleReorderLayer = useCallback(
    (fromZ: number, toZ: number) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const objs = canvas.getObjects();
      const dragged = objs[fromZ];
      if (!dragged || isArtboardObject(dragged)) return;
      const abCount = objs.filter((o) => isArtboardObject(o)).length;
      const safeTo = Math.max(abCount, toZ);
      canvas.moveObjectTo(dragged, safeTo);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  const handleDuplicateLayerById = useCallback(
    async (id: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const target = (canvas.getObjects() as StudioFabricObject[]).find((o) => o.id === id);
      if (!target || isArtboardObject(target)) return;
      canvas.setActiveObject(target);
      await cmdDuplicate();
    },
    [cmdDuplicate]
  );

  const handleDeleteLayerById = useCallback(
    (id: string) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const target = (canvas.getObjects() as StudioFabricObject[]).find((o) => o.id === id);
      if (!target || isArtboardObject(target)) return;
      canvas.remove(target);
      canvas.discardActiveObject();
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
      showToast(`Deleted ${target.name || 'layer'}`);
    },
    [saveHistory, showToast, syncCanvasUI]
  );

  const handleToggleGroupChildVisibility = useCallback(
    (groupId: string, childIndex: number) => {
      const canvas = fabricRef.current;
      if (!canvas) return;
      const grp = (canvas.getObjects() as StudioFabricObject[]).find((o) => o.id === groupId);
      if (!grp || grp.type !== 'group') return;
      const child = (grp as unknown as Group).getObjects()[childIndex];
      if (!child) return;
      child.set('visible', child.visible === false);
      grp.set('dirty', true);
      canvas.requestRenderAll();
      syncCanvasUI();
      saveHistory();
    },
    [saveHistory, syncCanvasUI]
  );

  // Mount Fabric Canvas ONCE
  useEffect(() => {
    const wrapper = wrapperRef.current;
    const canvasEl = canvasElRef.current;
    if (!wrapper || !canvasEl) return;

    applyFabricStudioExtensions();

    const canvas = new Canvas(canvasEl, {
      width: wrapper.clientWidth,
      height: wrapper.clientHeight,
      preserveObjectStacking: true,
      selection: true,
      fireRightClick: false,
      stopContextMenu: false,
    });
    fabricRef.current = canvas;

    let isPanning = false;
    let lastPosX = 0;
    let lastPosY = 0;

    // Mouse down
    canvas.on('mouse:down', (opt) => {
      const evt = opt.e as MouseEvent;
      if (evt.button === 2) return;
      setContextMenu((prev) => (prev.visible ? { ...prev, visible: false } : prev));
      if (
        spacePressedRef.current ||
        toolRef.current === 'pan' ||
        evt.button === 1
      ) {
        isPanning = true;
        canvas.selection = false;
        canvas.defaultCursor = 'grabbing';
        lastPosX = evt.clientX;
        lastPosY = evt.clientY;
        return;
      }

      // Zoom Tool (Click to zoom in, Option/Alt+Click to zoom out at cursor)
      if (toolRef.current === 'zoom') {
        const factor = evt.altKey ? 0.78 : 1.28;
        const nextZoom = Math.max(0.1, Math.min(8, canvas.getZoom() * factor));
        canvas.zoomToPoint(new Point(evt.offsetX, evt.offsetY), nextZoom);
        syncGridBackground();
        setZoomPercent(Math.round(nextZoom * 100));
        renderOverlay();
        return;
      }

      // Layer Eraser Tool (Click or drag across any non-artboard object)
      if (toolRef.current === 'eraser') {
        isErasingRef.current = true;
        if (opt.target && !isArtboardObject(opt.target)) {
          canvas.remove(opt.target);
          canvas.discardActiveObject();
          canvas.requestRenderAll();
          syncCanvasUI();
        }
        return;
      }

      // Color Eyedropper Tool (Sample exact pixel from rendered canvas)
      if (toolRef.current === 'eyedropper') {
        const lower = canvas.lowerCanvasEl;
        const lctx = lower?.getContext('2d', { willReadFrequently: true });
        if (lower && lctx) {
          const rect = lower.getBoundingClientRect();
          const scaleX = lower.width / Math.max(1, rect.width);
          const scaleY = lower.height / Math.max(1, rect.height);
          const px = Math.max(0, Math.min(lower.width - 1, Math.round((evt.clientX - rect.left) * scaleX)));
          const py = Math.max(0, Math.min(lower.height - 1, Math.round((evt.clientY - rect.top) * scaleY)));
          const data = lctx.getImageData(px, py, 1, 1).data;
          const hex = `#${[data[0], data[1], data[2]]
            .map((v) => v.toString(16).padStart(2, '0'))
            .join('')
            .toUpperCase()}`;
          const active = canvas.getActiveObject() as StudioFabricObject | undefined;
          if (active && !isArtboardObject(active)) {
            active.set('fill', hex);
            active.dirty = true;
            canvas.requestRenderAll();
            syncCanvasUI();
            saveHistory();
            showToast(`Applied sampled ${hex} to selection`, 'success');
          } else {
            setBrushColor(hex);
            showToast(`Sampled ${hex} (set as brush color)`, 'success');
          }
          if (navigator.clipboard?.writeText) {
            void navigator.clipboard.writeText(hex).catch(() => {});
          }
          selectTool('select');
        }
        return;
      }

      // Vector Pen Tool (Click points to build custom vector polygon/path)
      if (toolRef.current === 'pen') {
        const pointer = canvas.getScenePoint(opt.e);
        const px = snapToGridRef.current ? snapValueToGrid(pointer.x, GRID_SIZE) : Math.round(pointer.x);
        const py = snapToGridRef.current ? snapValueToGrid(pointer.y, GRID_SIZE) : Math.round(pointer.y);
        const pts = penPointsRef.current;
        if (pts.length >= 3) {
          const distToFirst = Math.hypot(pts[0].x - px, pts[0].y - py);
          if (distToFirst <= 12 / canvas.getZoom()) {
            finishPenPathRef.current();
            return;
          }
        }
        pts.push({ x: px, y: py });
        penCursorRef.current = { x: px, y: py };
        renderOverlay();
        return;
      }

      // Comment Pin / Annotation Tool
      if (toolRef.current === 'comment') {
        const pointer = canvas.getScenePoint(opt.e);
        const num = commentCounterRef.current++;
        const badge = new Circle({
          radius: 14,
          fill: '#007AFF',
          stroke: '#FFFFFF',
          strokeWidth: 2,
          left: 0,
          top: 0,
          originX: 'center',
          originY: 'center',
        });
        const numTxt = new IText(String(num), {
          fontSize: 12,
          fontWeight: '700',
          fontFamily:
            '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif',
          fill: '#FFFFFF',
          left: 0,
          top: 0,
          originX: 'center',
          originY: 'center',
        });
        const card = new Rect({
          left: 20,
          top: -15,
          width: 148,
          height: 30,
          rx: 10,
          ry: 10,
          fill: isDarkRef.current ? '#2C2C2E' : '#FFFFFF',
          stroke: isDarkRef.current ? 'rgba(255,255,255,0.16)' : 'rgba(0,0,0,0.12)',
          strokeWidth: 1,
        });
        const note = new IText(`Note #${num}`, {
          left: 30,
          top: -8,
          fontSize: 12,
          fontWeight: '500',
          fontFamily:
            '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif',
          fill: isDarkRef.current ? '#FFFFFF' : '#1D1D1F',
        });
        const grp = new Group([badge, numTxt, card, note], {
          left: Math.round(pointer.x - 14),
          top: Math.round(pointer.y - 14),
        }) as unknown as StudioFabricObject;
        grp.id = nextObjId();
        grp.name = `Comment #${num}`;
        grp.customType = 'comment-pin';
        canvas.add(grp);
        canvas.setActiveObject(grp);
        selectTool('select');
        canvas.requestRenderAll();
        syncCanvasUI();
        saveHistory();
        showToast(`Dropped Comment #${num}`, 'success');
        return;
      }

      // Interactive 4-Corner Radius Drag Points (All Components, Assets, Shapes, Images & Select All)
      if ((toolRef.current === 'select' || toolRef.current === 'scale') && !cropTargetRef.current) {
        const active = canvas.getActiveObject() as StudioFabricObject | undefined;
        if (active && supportsCornerRadiusObject(active)) {
          const isMulti =
            active.type === 'activeselection' || active.type === 'activeSelection';
          const box = active.getBoundingRect();
          const zoom = canvas.getZoom();
          if (box.width * zoom >= 26 && box.height * zoom >= 26) {
            let radii: CornerRadii;
            if (isMulti) {
              const firstEligible = (active as unknown as ActiveSelection)
                .getObjects()
                .find((c) => supportsCornerRadiusObject(c)) as StudioFabricObject | undefined;
              const r = firstEligible?.rx || 0;
              radii =
                firstEligible?.independentCorners && firstEligible.cornerRadii
                  ? firstEligible.cornerRadii
                  : { tl: r, tr: r, br: r, bl: r };
            } else if (active.independentCorners && active.cornerRadii) {
              radii = active.cornerRadii;
            } else {
              let r = active.rx || 0;
              if (active.type === 'group' && r === 0) {
                const gw = active.width || 0;
                const gh = active.height || 0;
                const bgRect = (active as unknown as Group)
                  .getObjects()
                  .find(
                    (c) =>
                      c.type === 'rect' &&
                      (c.width || 0) * Math.abs(c.scaleX || 1) >= gw * 0.85 &&
                      (c.height || 0) * Math.abs(c.scaleY || 1) >= gh * 0.85
                  ) as StudioFabricObject | undefined;
                if (bgRect) r = bgRect.rx || 0;
              }
              radii = { tl: r, tr: r, br: r, bl: r };
            }

            const pointer = canvas.getScenePoint(opt.e);
            const handles = computeCornerHandlePositions(box, radii, zoom);
            const hitRadius = 11 / zoom;
            const hitCorner = (['tl', 'tr', 'br', 'bl'] as CornerKey[]).find(
              (k) => Math.hypot(handles[k].x - pointer.x, handles[k].y - pointer.y) <= hitRadius
            );

            if (hitCorner) {
              const now = Date.now();
              const prevClick = lastCornerClickRef.current;
              if (!isMulti && prevClick && prevClick.corner === hitCorner && now - prevClick.time < 340) {
                allCornersSelectedRef.current = !allCornersSelectedRef.current;
                lastCornerClickRef.current = null;
                showToast(
                  allCornersSelectedRef.current
                    ? 'All 4 corners selected — drag any handle to adjust together'
                    : 'Individual corner mode active'
                );
                renderOverlay();
                return;
              }
              lastCornerClickRef.current = { corner: hitCorner, time: now };

              const selCount = isMulti
                ? (active as unknown as ActiveSelection).getObjects().length
                : 1;
              cornerDragRef.current = {
                corner: hitCorner,
                box,
                isMulti,
                allCorners: isMulti || allCornersSelectedRef.current || Boolean(evt.shiftKey),
                currentRadius: Math.round(radii[hitCorner] || 0),
                selectionCount: selCount,
              };
              active.set({ lockMovementX: true, lockMovementY: true });
              canvas.selection = false;
              renderOverlay();
              return;
            }
          }
        }
      }

      // Interactive Vertex Dragging in Point-Edit Mode
      if (toolRef.current === 'point-edit') {
        const active = canvas.getActiveObject();
        if (active && (active.type === 'polygon' || active.type === 'line')) {
          const pointer = canvas.getScenePoint(opt.e);
          const pts =
            active.type === 'polygon'
              ? getPolygonWorldPoints(active as unknown as Polygon)
              : getLineWorldPoints(active as unknown as Line);
          const hitRadius = 12 / canvas.getZoom();
          const hitIdx = pts.findIndex(
            (p) => Math.hypot(p.x - pointer.x, p.y - pointer.y) <= hitRadius
          );
          if (hitIdx !== -1) {
            draggingVertexIndexRef.current = hitIdx;
            active.set({ lockMovementX: true, lockMovementY: true });
            canvas.selection = false;
            renderOverlay();
            return;
          }
        }
      }

      if (toolRef.current === 'proto') {
        const pointer = canvas.getScenePoint(opt.e);
        const abObjs = (canvas.getObjects() as StudioFabricObject[]).filter((o) => isArtboardObject(o));
        const hitAB = abObjs.find(
          (ab) =>
            pointer.x >= (ab.left || 0) &&
            pointer.x <= (ab.left || 0) + (ab.width || 0) &&
            pointer.y >= (ab.top || 0) &&
            pointer.y <= (ab.top || 0) + (ab.height || 0)
        );

        if (!protoSourceRef.current) {
          if (opt.target && !isArtboardObject(opt.target)) {
            protoSourceRef.current = opt.target as StudioFabricObject;
            canvas.setActiveObject(opt.target);
            syncCanvasUI();
            showToast(`Linking "${(opt.target as StudioFabricObject).name || 'Element'}" — click target screen`);
          }
        } else {
          if (hitAB) {
            protoSourceRef.current.protoTargetId = hitAB.id;
            protoSourceRef.current.protoTransition = protoSourceRef.current.protoTransition || 'slide-left';
            canvas.setActiveObject(protoSourceRef.current);
            showToast(`Linked to ${hitAB.name}`, 'success');
            saveHistory();
          }
          protoSourceRef.current = null;
          protoCursorRef.current = null;
          syncCanvasUI();
        }
        return;
      }

      if (!opt.target) {
        const pointer = canvas.getScenePoint(opt.e);
        const hitAB = (canvas.getObjects() as StudioFabricObject[]).find(
          (o) =>
            isArtboardObject(o) &&
            pointer.x >= (o.left || 0) &&
            pointer.x <= (o.left || 0) + (o.width || 0) &&
            pointer.y >= (o.top || 0) &&
            pointer.y <= (o.top || 0) + (o.height || 0)
        );
        if (hitAB && hitAB.id) {
          activeArtboardIdRef.current = hitAB.id;
          syncCanvasUI();
        }
      }
    });

    canvas.on('mouse:move', (opt) => {
      const evt = opt.e as MouseEvent;
      if (cornerDragRef.current) {
        const active = canvas.getActiveObject() as StudioFabricObject | undefined;
        if (active) {
          const drag = cornerDragRef.current;
          const pointer = canvas.getScenePoint(opt.e);
          const nextR = computeCornerRadiusFromDrag(drag.box, drag.corner, pointer);
          const adjustAll = drag.isMulti || drag.allCorners || Boolean(evt?.shiftKey);
          drag.allCorners = adjustAll;
          drag.currentRadius = nextR;

          if (adjustAll) {
            applyCornerRadiiToObject(active, 'uniform', nextR);
          } else {
            const baseR = active.rx || 0;
            const currentRadii: CornerRadii =
              active.independentCorners && active.cornerRadii
                ? { ...active.cornerRadii }
                : { tl: baseR, tr: baseR, br: baseR, bl: baseR };
            currentRadii[drag.corner] = nextR;
            applyCornerRadiiToObject(active, 'split', 0, currentRadii);
          }
          canvas.requestRenderAll();
          renderOverlay();
          syncCanvasUI();
        }
        return;
      }

      if (draggingVertexIndexRef.current !== null && toolRef.current === 'point-edit') {
        const active = canvas.getActiveObject();
        if (active && (active.type === 'polygon' || active.type === 'line')) {
          const pointer = canvas.getScenePoint(opt.e);
          const nextX = snapToGridRef.current ? snapValueToGrid(pointer.x, GRID_SIZE) : Math.round(pointer.x);
          const nextY = snapToGridRef.current ? snapValueToGrid(pointer.y, GRID_SIZE) : Math.round(pointer.y);
          handleUpdateVertexPoint(draggingVertexIndexRef.current, nextX, nextY);
        }
        return;
      }
      if (isPanning && evt) {
        const vpt = canvas.viewportTransform.slice() as [number, number, number, number, number, number];
        vpt[4] += evt.clientX - lastPosX;
        vpt[5] += evt.clientY - lastPosY;
        canvas.setViewportTransform(vpt);
        lastPosX = evt.clientX;
        lastPosY = evt.clientY;
        syncGridBackground();
        renderOverlay();
        return;
      }
      if (toolRef.current === 'eraser' && isErasingRef.current) {
        const hit = opt.target;
        if (hit && !isArtboardObject(hit)) {
          canvas.remove(hit);
          canvas.discardActiveObject();
          canvas.requestRenderAll();
          syncCanvasUI();
        }
        return;
      }
      if (toolRef.current === 'pen' && penPointsRef.current.length > 0) {
        const pointer = canvas.getScenePoint(opt.e);
        penCursorRef.current = { x: pointer.x, y: pointer.y };
        renderOverlay();
        return;
      }
      if (toolRef.current === 'eyedropper' && evt) {
        const lower = canvas.lowerCanvasEl;
        const lctx = lower?.getContext('2d', { willReadFrequently: true });
        if (lower && lctx) {
          const rect = lower.getBoundingClientRect();
          const scaleX = lower.width / Math.max(1, rect.width);
          const scaleY = lower.height / Math.max(1, rect.height);
          const px = Math.max(0, Math.min(lower.width - 1, Math.round((evt.clientX - rect.left) * scaleX)));
          const py = Math.max(0, Math.min(lower.height - 1, Math.round((evt.clientY - rect.top) * scaleY)));
          const data = lctx.getImageData(px, py, 1, 1).data;
          const hex = `#${[data[0], data[1], data[2]]
            .map((v) => v.toString(16).padStart(2, '0'))
            .join('')
            .toUpperCase()}`;
          eyedropperPreviewRef.current = {
            x: evt.clientX - rect.left,
            y: evt.clientY - rect.top,
            hex,
          };
          renderOverlay();
        }
        return;
      }
      if (toolRef.current === 'proto' && protoSourceRef.current && evt) {
        const rect = wrapper.getBoundingClientRect();
        protoCursorRef.current = { x: evt.clientX - rect.left, y: evt.clientY - rect.top };
        renderOverlay();
      }
      if ((toolRef.current === 'select' || toolRef.current === 'scale') && !cropTargetRef.current) {
        const active = canvas.getActiveObject() as StudioFabricObject | undefined;
        let nextHover: CornerKey | null = null;
        if (active && supportsCornerRadiusObject(active)) {
          const box = active.getBoundingRect();
          const zoom = canvas.getZoom();
          if (box.width * zoom >= 26 && box.height * zoom >= 26) {
            const baseR = active.rx || 0;
            const radii: CornerRadii =
              active.independentCorners && active.cornerRadii
                ? active.cornerRadii
                : { tl: baseR, tr: baseR, br: baseR, bl: baseR };
            const pointer = canvas.getScenePoint(opt.e);
            const handles = computeCornerHandlePositions(box, radii, zoom);
            const hitRadius = 11 / zoom;
            nextHover =
              (['tl', 'tr', 'br', 'bl'] as CornerKey[]).find(
                (k) => Math.hypot(handles[k].x - pointer.x, handles[k].y - pointer.y) <= hitRadius
              ) || null;
          }
        }
        if (hoveredCornerRef.current !== nextHover) {
          hoveredCornerRef.current = nextHover;
          canvas.defaultCursor = nextHover
            ? 'pointer'
            : toolRef.current === 'scale'
            ? 'nwse-resize'
            : 'default';
          renderOverlay();
        }
      }
      if (hoverTargetRef.current !== (opt.target || null)) {
        hoverTargetRef.current = opt.target || null;
        if (altPressedRef.current) renderOverlay();
      }
    });

    canvas.on('mouse:up', () => {
      if (cornerDragRef.current) {
        const active = canvas.getActiveObject();
        if (active) active.set({ lockMovementX: false, lockMovementY: false });
        cornerDragRef.current = null;
        canvas.selection = toolRef.current === 'select' || toolRef.current === 'scale';
        syncCanvasUI();
        saveHistory();
        renderOverlay();
        return;
      }
      if (draggingVertexIndexRef.current !== null) {
        const active = canvas.getActiveObject();
        if (active) active.set({ lockMovementX: false, lockMovementY: false });
        draggingVertexIndexRef.current = null;
        saveHistory();
      }
      if (isErasingRef.current) {
        isErasingRef.current = false;
        saveHistory();
      }
      if (isPanning && toolRef.current === 'pan') {
        canvas.defaultCursor = 'grab';
      }
      isPanning = false;
      canvas.selection = toolRef.current === 'select' || toolRef.current === 'scale';
      smartGuideLinesRef.current = [];
      renderOverlay();
    });

    canvas.on('mouse:wheel', (opt) => {
      const evt = opt.e;
      evt.preventDefault();
      evt.stopPropagation();
      if (evt.ctrlKey || evt.metaKey) {
        const nextZoom = Math.max(0.1, Math.min(8, canvas.getZoom() * 0.999 ** evt.deltaY));
        canvas.zoomToPoint(new Point(evt.offsetX, evt.offsetY), nextZoom);
        setZoomPercent(Math.round(nextZoom * 100));
      } else {
        const vpt = canvas.viewportTransform.slice() as [number, number, number, number, number, number];
        vpt[4] -= evt.deltaX;
        vpt[5] -= evt.deltaY;
        canvas.setViewportTransform(vpt);
      }
      syncGridBackground();
      renderOverlay();
      syncMinimapSnapshot();
    });

    // Moving with 8pt grid snap + Smart alignment guides
    canvas.on('object:moving', (e) => {
      const obj = e.target;
      if (!obj || obj.type === 'activeselection' || obj.type === 'activeSelection') return;
      if (snapToGridRef.current) {
        obj.set({
          left: snapValueToGrid(obj.left || 0, GRID_SIZE),
          top: snapValueToGrid(obj.top || 0, GRID_SIZE),
        });
      }
      if (smartGuidesEnabledRef.current) {
        const activeBox = obj.getBoundingRect();
        const activeSel = canvas.getActiveObjects();
        const siblings = (canvas.getObjects() as StudioFabricObject[])
          .filter((o) => o !== obj && !activeSel.includes(o) && o.visible !== false && !o.excludeFromExport)
          .map((o) => o.getBoundingRect());
        const solved = computeSmartGuides(activeBox, siblings, 5 / canvas.getZoom());
        if (solved.dx !== 0) obj.set('left', (obj.left || 0) + solved.dx);
        if (solved.dy !== 0) obj.set('top', (obj.top || 0) + solved.dy);
        smartGuideLinesRef.current = solved.guides;
      } else {
        smartGuideLinesRef.current = [];
      }
      syncCanvasUI();
    });

    canvas.on('object:scaling', (e) => {
      const obj = e.target;
      if (!obj) return;
      if (lockRatioRef.current && obj.scaleX !== obj.scaleY) {
        const avg = ((obj.scaleX || 1) + (obj.scaleY || 1)) / 2;
        obj.set({ scaleX: avg, scaleY: avg });
      }
      if (obj.type === 'rect' || obj.type === 'triangle') {
        obj.set({
          width: (obj.width || 1) * (obj.scaleX || 1),
          height: (obj.height || 1) * (obj.scaleY || 1),
          scaleX: 1,
          scaleY: 1,
        });
      }
      syncCanvasUI();
    });

    canvas.on('object:modified', (e) => {
      const obj = e.target;
      if (obj && (obj.type === 'i-text' || obj.type === 'text') && (obj.scaleX !== 1 || obj.scaleY !== 1)) {
        const t = obj as IText;
        t.set({ fontSize: Math.round((t.fontSize || 16) * (t.scaleX || 1)), scaleX: 1, scaleY: 1 });
        t.setCoords();
      }
      smartGuideLinesRef.current = [];
      syncCanvasUI();
      saveHistoryDebounced();
    });

    canvas.on('path:created', (opt) => {
      const path = opt.path as StudioFabricObject | undefined;
      if (path) {
        path.id = nextObjId();
        path.name = 'Vector Path';
        path.customType = 'path';
        path.set({ strokeUniform: true });
      }
      selectTool('select');
      syncCanvasUI();
      saveHistory();
    });

    const onSelectionChange = () => {
      allCornersSelectedRef.current = false;
      syncCanvasUI();
    };
    canvas.on('selection:created', onSelectionChange);
    canvas.on('selection:updated', onSelectionChange);
    canvas.on('selection:cleared', onSelectionChange);

    // ResizeObserver for crisp responsive canvas sizing
    const ro = new ResizeObserver(() => {
      if (!wrapper || !fabricRef.current) return;
      fabricRef.current.setDimensions({
        width: wrapper.clientWidth,
        height: wrapper.clientHeight,
      });
      fabricRef.current.requestRenderAll();
      renderOverlay();
    });
    ro.observe(wrapper);

    // Load autosave OR default 2-screen iOS prototype
    const saved = localStorage.getItem(STORAGE_KEY);
    let initRaf: number | null = null;
    if (saved) {
      isProcessingHistoryRef.current = true;
      canvas
        .loadFromJSON(saved)
        .then(() => {
          const abs = (canvas.getObjects() as StudioFabricObject[]).filter((o) => isArtboardObject(o));
          abs.forEach((ab) => ab.set({ selectable: false, evented: false }));
          if (abs.length === 0) {
            isProcessingHistoryRef.current = false;
            loadTemplate('ios-app-flow', false);
            return;
          }
          activeArtboardIdRef.current = abs[0].id || 'artboard_1';
          isProcessingHistoryRef.current = false;
          historyRef.current = [JSON.stringify(canvas.toJSON())];
          historyIndexRef.current = 0;
          updateHistoryFlags();
          handleZoomToFit();
          syncCanvasUI();
        })
        .catch(() => {
          isProcessingHistoryRef.current = false;
          localStorage.removeItem(STORAGE_KEY);
          loadTemplate('ios-app-flow', false);
        });
    } else {
      initRaf = requestAnimationFrame(() => {
        loadTemplate('ios-app-flow', false);
      });
    }

    return () => {
      if (initRaf !== null) cancelAnimationFrame(initRaf);
      ro.disconnect();
      canvas.dispose();
      fabricRef.current = null;
    };
    // Mount Fabric Canvas strictly once
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Oscellion Webapp postMessage Capture Bridge (preserved contract)
  useEffect(() => {
    const onMessage = (e: MessageEvent) => {
      if (!e.data || e.data.type !== 'OSCELLION_CAPTURE_SCREEN') return;
      const canvas = fabricRef.current;
      if (!canvas) return;
      try {
        canvas.discardActiveObject();
        canvas.renderAll();
        const ab = (canvas.getObjects() as StudioFabricObject[]).find(
          (o) => isArtboardObject(o) && o.id === activeArtboardIdRef.current
        );
        if (!ab) return;
        const origW = canvas.getWidth();
        const origH = canvas.getHeight();
        const origVpt = canvas.viewportTransform.slice() as [number, number, number, number, number, number];
        const abLeft = ab.left || 0;
        const abTop = ab.top || 0;
        const w = ab.width || 393;
        const h = ab.height || 852;
        canvas.setDimensions(
          { width: Math.ceil(w), height: Math.ceil(h) },
          { backstoreOnly: true }
        );
        canvas.setViewportTransform([1, 0, 0, 1, -abLeft, -abTop]);
        canvas.renderAll();
        const dataUrl = canvas.toDataURL({
          format: 'png',
          multiplier: 2,
          left: 0,
          top: 0,
          width: w,
          height: h,
        });
        canvas.setDimensions({ width: origW, height: origH }, { backstoreOnly: true });
        canvas.setViewportTransform(origVpt);
        canvas.requestRenderAll();
        const aspectRatio = Math.abs(w - h) < 10 ? '1:1' : w > h ? '16:9' : '9:16';
        (e.source as Window | null)?.postMessage(
          {
            type: 'OSCELLION_SCREEN_CAPTURED',
            dataUrl,
            title: projectTitle || ab.name || 'NexGen Design',
            aspectRatio,
            artboardName: ab.name || 'Screen 1',
          },
          '*'
        );
      } catch (err) {
        (e.source as Window | null)?.postMessage(
          {
            type: 'OSCELLION_SCREEN_ERROR',
            message: err instanceof Error ? err.message : 'Capture failed',
          },
          '*'
        );
      }
    };
    window.addEventListener('message', onMessage);
    return () => window.removeEventListener('message', onMessage);
  }, [projectTitle]);

  // Global keyboard shortcuts (Cmd + Ctrl, safely skipping inputs, modals, and active IText editing!)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const mod = e.metaKey || e.ctrlKey;
      const target = e.target as HTMLElement | null;
      const isTyping = Boolean(
        target &&
          (target.tagName === 'INPUT' ||
            target.tagName === 'TEXTAREA' ||
            target.tagName === 'SELECT' ||
            target.isContentEditable)
      );

      // Keyboard Shortcuts Guide (? or Cmd+/)
      if ((!isTyping && e.key === '?') || (mod && e.key === '/')) {
        e.preventDefault();
        setShortcutsScope(chromaOpenRef.current ? 'chroma' : 'all');
        setShortcutsOpen((prev) => !prev);
        return;
      }

      // Yield to open Chroma Studio, Design Tokens, Shortcuts, Tutorial, Version History, or Onboarding modals so canvas shortcuts don't fire behind them
      if (
        chromaOpenRef.current ||
        tokensOpenRef.current ||
        shortcutsOpenRef.current ||
        tutorialOpenRef.current ||
        onboardingOpenRef.current ||
        versionHistoryOpenRef.current
      ) {
        return;
      }

      if (mod && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        setCmdOpen((prev) => !prev);
        return;
      }
      if (e.key === 'Escape') {
        setCmdOpen(false);
        setContextMenu((prev) => ({ ...prev, visible: false }));
        if (cropRectRef.current) cancelCrop();
        if (penPointsRef.current.length > 0) {
          penPointsRef.current = [];
          penCursorRef.current = null;
          renderOverlay();
        }
        if (protoSourceRef.current) {
          protoSourceRef.current = null;
          protoCursorRef.current = null;
          renderOverlay();
        }
        return;
      }

      if (isTyping) return;

      const activeObj = fabricRef.current?.getActiveObject() as (IText & { isEditing?: boolean }) | undefined;
      if (activeObj?.isEditing) return;

      if (e.key === 'Enter' && toolRef.current === 'pen' && penPointsRef.current.length >= 2) {
        e.preventDefault();
        finishPenPath();
        return;
      }

      if (e.key === 'Alt') {
        altPressedRef.current = true;
        if (toolRef.current === 'zoom' && fabricRef.current) {
          fabricRef.current.defaultCursor = 'zoom-out';
        }
        renderOverlay();
      }
      if (e.code === 'Space') {
        spacePressedRef.current = true;
        if (fabricRef.current && toolRef.current !== 'draw') {
          fabricRef.current.defaultCursor = 'grab';
        }
      }

      // Arrow-key precision nudge (1px / Shift+Arrow 10px)
      const nudge = computeArrowNudge(e.key, e.shiftKey);
      if (nudge && !mod && !e.altKey) {
        const canvas = fabricRef.current;
        const sel = canvas?.getActiveObject();
        if (canvas && sel && !isArtboardObject(sel)) {
          e.preventDefault();
          sel.set({
            left: (sel.left || 0) + nudge.dx,
            top: (sel.top || 0) + nudge.dy,
          });
          sel.setCoords();
          canvas.requestRenderAll();
          syncCanvasUI();
          saveHistory();
          return;
        }
      }

      if (e.shiftKey && e.key === '!') {
        e.preventDefault();
        handleZoomToFit();
        return;
      }

      // Option/Alt + Alignment shortcuts (using e.code so macOS Option dead-keys work reliably)
      if (e.altKey && !mod) {
        const codeMap: Record<string, AlignDirection> = {
          KeyA: 'left',
          KeyH: 'center',
          KeyD: 'right',
          KeyW: 'top',
          KeyV: 'middle',
          KeyS: 'bottom',
        };
        const dir = codeMap[e.code];
        if (dir) {
          e.preventDefault();
          handleAlign(dir);
          return;
        }
      }

      if (mod) {
        const key = e.key.toLowerCase();
        if (key === '=' || key === '+') {
          e.preventDefault();
          handleZoomBy(1.15);
        } else if (key === '-') {
          e.preventDefault();
          handleZoomBy(0.87);
        } else if (key === '0') {
          e.preventDefault();
          handleResetZoom100();
        } else if (key === 'p') {
          e.preventDefault();
          handleLaunchPrototype();
        } else if (e.shiftKey && e.key === ']') {
          e.preventDefault();
          cmdBringToFront();
        } else if (e.shiftKey && e.key === '[') {
          e.preventDefault();
          cmdSendToBack();
        } else if (key === 'z') {
          e.preventDefault();
          if (e.shiftKey) handleRedo();
          else handleUndo();
        } else if (key === 'y') {
          e.preventDefault();
          handleRedo();
        } else if (e.altKey && e.code === 'KeyC') {
          e.preventDefault();
          handleCopyStyle();
        } else if (e.altKey && e.code === 'KeyV') {
          e.preventDefault();
          handlePasteStyle();
        } else if (key === 'c') {
          e.preventDefault();
          void cmdCopy();
        } else if (key === 'v') {
          e.preventDefault();
          void cmdPaste();
        } else if (key === 'd') {
          e.preventDefault();
          void cmdDuplicate();
        } else if (key === 'a') {
          e.preventDefault();
          cmdSelectAll();
        } else if (key === 'g') {
          e.preventDefault();
          if (e.shiftKey) cmdUngroup();
          else cmdGroup();
        } else if (key === 'm') {
          e.preventDefault();
          if (e.shiftKey) cmdReleaseMask();
          else void cmdMask('bottom');
        } else if (key === 's') {
          e.preventDefault();
          handleExportProject();
        } else if (key === 'e') {
          e.preventDefault();
          if (e.shiftKey) {
            openExportModal();
          } else {
            const cur = fabricRef.current?.getActiveObject();
            const isMultiSel = Boolean(
              cur && (cur.type === 'activeselection' || cur.type === 'activeSelection')
            );
            if (isMultiSel) cmdMergeLayers();
            else handleExportHtml();
          }
        } else if (key === 'l' && e.shiftKey) {
          e.preventDefault();
          cmdToggleLockActive();
        } else if (key === 'h' && e.shiftKey) {
          e.preventDefault();
          cmdToggleHideActive();
        } else if (key === 'o') {
          e.preventDefault();
          projectInputRef.current?.click();
        } else if (key === 'n') {
          e.preventDefault();
          setNewProjectOpen(true);
        }
        return;
      }

      if (e.key === 'Delete' || e.key === 'Backspace') {
        e.preventDefault();
        cmdDelete();
        return;
      }
      if (e.key === ']') {
        cmdBringForward();
        return;
      }
      if (e.key === '[') {
        cmdSendBackward();
        return;
      }

      if (!e.altKey) {
        const k = e.key.toLowerCase();
        if (e.shiftKey) {
          if (k === 'c') {
            e.preventDefault();
            setChromaOpen((prev) => !prev);
            return;
          }
          if (k === 't') {
            e.preventDefault();
            setTokensOpen((prev) => !prev);
            return;
          }
          if (k === 'd') {
            e.preventDefault();
            toggleTheme();
            return;
          }
          if (k === 'h') {
            e.preventDefault();
            handleFlipObject('x');
            return;
          }
          if (k === 'v') {
            e.preventDefault();
            handleFlipObject('y');
            return;
          }
          if (k === 'g') {
            e.preventDefault();
            setSnapToGrid((prev) => {
              snapToGridRef.current = !prev;
              showToast(!prev ? '8pt grid snapping enabled' : 'Grid snapping disabled');
              return !prev;
            });
            return;
          }
          if (k === 'l') {
            e.preventDefault();
            handleToggleLayoutGrid();
            return;
          }
          if (k === 'm') {
            e.preventDefault();
            setMinimapOpen((prev) => !prev);
            return;
          }
          if (k === 's') {
            e.preventDefault();
            setVersionHistoryOpen((prev) => !prev);
            return;
          }
          return;
        }

        if (k === 'v') selectTool('select');
        else if (k === 'h') selectTool('pan');
        else if (k === 'u') selectTool('scale');
        else if (k === 'a') selectTool(toolRef.current === 'point-edit' ? 'select' : 'point-edit');
        else if (k === 'b') selectTool('pen');
        else if (k === 'p') selectTool('draw');
        else if (k === 'e') selectTool('eraser');
        else if (k === 'd') selectTool('eyedropper');
        else if (k === 'z') selectTool('zoom');
        else if (k === 'm') selectTool('comment');
        else if (k === 'k') selectTool('proto');
        else if (k === 's') setStylesWindowOpen((v) => !v);
        else if (k === 'r') addShape('rect');
        else if (k === 'c') addShape('circle');
        else if (k === 'l') addShape('line');
        else if (k === 't') addText();
        else if (k === 'f') addArtboard();
        else if (k === 'i') imageInputRef.current?.click();
        else if (k === 'g') {
          setSmartGuidesEnabled((prev) => {
            smartGuidesEnabledRef.current = !prev;
            showToast(!prev ? 'Smart Guides enabled' : 'Smart Guides disabled');
            return !prev;
          });
        }
      }
    };

    const onKeyUp = (e: KeyboardEvent) => {
      if (e.key === 'Alt') {
        altPressedRef.current = false;
        if (toolRef.current === 'zoom' && fabricRef.current) {
          fabricRef.current.defaultCursor = 'zoom-in';
        }
        renderOverlay();
      }
      if (e.code === 'Space') {
        spacePressedRef.current = false;
        if (fabricRef.current && toolRef.current === 'select') {
          fabricRef.current.defaultCursor = 'default';
        }
      }
    };

    window.addEventListener('keydown', onKeyDown);
    window.addEventListener('keyup', onKeyUp);
    return () => {
      window.removeEventListener('keydown', onKeyDown);
      window.removeEventListener('keyup', onKeyUp);
    };
  }, [
    addArtboard,
    addShape,
    addText,
    cancelCrop,
    cmdBringForward,
    cmdBringToFront,
    cmdCopy,
    cmdDelete,
    cmdDuplicate,
    cmdGroup,
    cmdMask,
    cmdMergeLayers,
    cmdPaste,
    cmdReleaseMask,
    cmdSelectAll,
    cmdSendBackward,
    cmdSendToBack,
    cmdToggleHideActive,
    cmdToggleLockActive,
    cmdUngroup,
    finishPenPath,
    handleAlign,
    handleCopyStyle,
    handleExportHtml,
    handleExportProject,
    handleFlipObject,
    handleLaunchPrototype,
    handlePasteStyle,
    handleRedo,
    handleResetZoom100,
    handleToggleLayoutGrid,
    handleUndo,
    handleZoomBy,
    handleZoomToFit,
    loadTemplate,
    openExportModal,
    renderOverlay,
    saveHistory,
    selectTool,
    showToast,
    syncCanvasUI,
    toggleTheme,
  ]);

  // Right-click Context Menu handler (preserves drag-selected multi-selection!)
  const handleContextMenu = useCallback(
    (e: React.MouseEvent<HTMLDivElement>) => {
      e.preventDefault();
      const canvas = fabricRef.current;
      const wrapper = wrapperRef.current;
      if (!canvas || !wrapper) return;

      const rect = wrapper.getBoundingClientRect();
      const vpt = canvas.viewportTransform;
      const zoom = canvas.getZoom();
      const canvasX = (e.clientX - rect.left - vpt[4]) / zoom;
      const canvasY = (e.clientY - rect.top - vpt[5]) / zoom;

      const currentActive = canvas.getActiveObject() as StudioFabricObject | undefined;
      const isCurrentlyMulti = Boolean(
        currentActive &&
          (currentActive.type === 'activeselection' ||
            currentActive.type === 'activeSelection' ||
            currentActive instanceof ActiveSelection)
      );
      const found = canvas.findTarget(e.nativeEvent);
      const target = found?.target as StudioFabricObject | undefined;

      let preserveMulti = false;
      if (isCurrentlyMulti && currentActive) {
        const b = currentActive.getBoundingRect();
        const insideSelBox =
          canvasX >= b.left - 10 &&
          canvasX <= b.left + b.width + 10 &&
          canvasY >= b.top - 10 &&
          canvasY <= b.top + b.height + 10;
        const selectedItems = (currentActive as ActiveSelection).getObjects();
        const hitMember = Boolean(
          target && (target === currentActive || selectedItems.includes(target))
        );
        if (insideSelBox || hitMember) {
          preserveMulti = true;
        }
      }

      if (!preserveMulti) {
        if (target && !isArtboardObject(target)) {
          canvas.setActiveObject(target);
        } else {
          canvas.discardActiveObject();
        }
        canvas.requestRenderAll();
        syncCanvasUI();
      }

      const active = canvas.getActiveObject() as StudioFabricObject | undefined;
      const isMulti = Boolean(
        active &&
          (active.type === 'activeselection' ||
            active.type === 'activeSelection' ||
            active instanceof ActiveSelection)
      );
      const multiItems = isMulti ? (active as ActiveSelection).getObjects() : [];
      const selectionCount = isMulti ? multiItems.length : active ? 1 : 0;
      const selectionLabel = isMulti
        ? `${selectionCount} Layers`
        : active?.name || active?.type || '';
      const isMergedLayer = Boolean(active && active.type === 'group' && active.isMerged);
      const isLocked = Boolean(
        active &&
          (isMulti ? multiItems.every((o) => Boolean(o.lockMovementX)) : Boolean(active.lockMovementX))
      );

      const menuW = 252;
      const menuH = 540;
      const x = Math.min(e.clientX, window.innerWidth - menuW);
      const y = Math.min(e.clientY, window.innerHeight - menuH);

      setContextMenu({
        visible: true,
        x: Math.max(8, x),
        y: Math.max(54, y),
        canvasX,
        canvasY,
        hasSelection: Boolean(active),
        selectionCount,
        selectionLabel,
        isMergedLayer,
        isLocked,
        canGroup: isMulti && selectionCount >= 2,
        canUngroup: Boolean(active && active.type === 'group'),
        canMask: isMulti && selectionCount >= 2,
        isMasked: Boolean(active && active.isMasked),
        canDistribute: isMulti && selectionCount >= 3,
        protoTargetId: !isMulti && active?.protoTargetId ? active.protoTargetId : '',
      });
    },
    [syncCanvasUI]
  );

  // Command Palette actions
  const paletteCommands = useMemo<PaletteCommand[]>(
    () => [
      { id: 'add-rect', label: 'Add Rectangle', section: 'Insert', shortcut: 'R', action: () => addShape('rect') },
      { id: 'add-circle', label: 'Add Circle', section: 'Insert', shortcut: 'C', action: () => addShape('circle') },
      { id: 'add-tri', label: 'Add Triangle', section: 'Insert', action: () => addShape('triangle') },
      { id: 'add-star', label: 'Add Star', section: 'Insert', action: () => addShape('star') },
      { id: 'add-poly', label: 'Add Hexagon / Polygon', section: 'Insert', action: () => addShape('polygon') },
      { id: 'add-line', label: 'Add Line Segment', section: 'Insert', shortcut: 'L', action: () => addShape('line') },
      { id: 'add-arrow', label: 'Add Arrow Vector', section: 'Insert', action: () => addShape('arrow') },
      { id: 'add-pill', label: 'Add Capsule / Pill', section: 'Insert', action: () => addShape('pill') },
      { id: 'add-ring', label: 'Add Ring / Donut', section: 'Insert', action: () => addShape('ring') },
      { id: 'add-oscellion', label: 'Insert Oscellion Beveled Lockup', section: 'Brand Assets', action: () => addAssetAt('oscellion-wordmark') },
      { id: 'add-ios26', label: 'Insert Apple iOS 26 Liquid Glass Nav', section: 'Brand Assets', action: () => addAssetAt('nav-apple-ios26') },
      { id: 'add-cinematic-arc', label: 'Insert Cinematic Arc Light Profile Nav', section: 'Brand Assets', action: () => addAssetAt('nav-cinematic-arc') },
      { id: 'open-cinematic-arc', label: 'Customize Cinematic Arc Light Navigation', section: 'Studio', action: () => setCinematicArcOpen(true) },
      { id: 'add-text', label: 'Add Editable Text', section: 'Insert', shortcut: 'T', action: addText },
      { id: 'add-frame', label: 'Add Screen Frame', section: 'Insert', shortcut: 'F', action: addArtboard },
      { id: 'add-img', label: 'Import Image', section: 'Insert', shortcut: 'I', action: () => imageInputRef.current?.click() },
      { id: 'open-chroma', label: 'Open Chroma Gradient & Shader Studio', section: 'Studio', shortcut: '⇧C', action: () => setChromaOpen(true) },
      { id: 'open-design-tokens', label: 'Open Apple HIG Design Tokens & WCAG Contrast Audit', section: 'Studio', shortcut: '⇧T', action: () => setTokensOpen(true) },
      { id: 'open-onboarding', label: 'Launch Workspace Onboarding Tour', section: 'Studio', shortcut: 'Help', action: openOnboardingTour },
      { id: 'open-tutorial', label: 'Interactive Tutorial Walkthrough', section: 'Studio', action: () => setTutorialOpen(true) },
      { id: 'open-help-guide', label: 'Open Complete User Guide (/help)', section: 'Studio', action: () => { window.location.assign('/help'); } },
      { id: 'open-shortcuts', label: 'Keyboard Shortcuts Guide', section: 'Studio', shortcut: '?', action: () => { setShortcutsScope('all'); setShortcutsOpen(true); } },
      { id: 'tool-move', label: 'Move / Select Tool', section: 'Tools', shortcut: 'V', action: () => selectTool('select') },
      { id: 'tool-hand', label: 'Hand Tool (Pan Canvas)', section: 'Tools', shortcut: 'H', action: () => selectTool('pan') },
      { id: 'tool-scale', label: 'Proportional Scale Tool', section: 'Tools', shortcut: 'U', action: () => selectTool('scale') },
      { id: 'tool-pen', label: 'Vector Pen Tool', section: 'Tools', shortcut: 'B', action: () => selectTool('pen') },
      { id: 'tool-pencil', label: 'Freehand Pencil Tool', section: 'Tools', shortcut: 'P', action: () => selectTool('draw') },
      { id: 'tool-eraser', label: 'Layer Eraser Tool', section: 'Tools', shortcut: 'E', action: () => selectTool('eraser') },
      { id: 'tool-eyedropper', label: 'Color Eyedropper Tool', section: 'Tools', shortcut: 'D', action: () => selectTool('eyedropper') },
      { id: 'tool-zoom', label: 'Zoom Tool', section: 'Tools', shortcut: 'Z', action: () => selectTool('zoom') },
      { id: 'tool-comment', label: 'Comment Pin Tool', section: 'Tools', shortcut: 'M', action: () => selectTool('comment') },
      { id: 'styles-win', label: 'Toggle Floating Properties & Styles Window', section: 'View', shortcut: 'S', action: () => setStylesWindowOpen((v) => !v) },
      { id: 'edit-pts', label: 'Toggle Edit Vector Points Mode', section: 'Edit', shortcut: 'A', action: () => selectTool('point-edit') },
      { id: 'align-left', label: 'Align Selected Left', section: 'Align', shortcut: '⌥A', action: () => handleAlign('left') },
      { id: 'align-center', label: 'Align Selected Horizontal Center', section: 'Align', shortcut: '⌥H', action: () => handleAlign('center') },
      { id: 'align-right', label: 'Align Selected Right', section: 'Align', shortcut: '⌥D', action: () => handleAlign('right') },
      { id: 'align-top', label: 'Align Selected Top', section: 'Align', shortcut: '⌥W', action: () => handleAlign('top') },
      { id: 'align-middle', label: 'Align Selected Vertical Middle', section: 'Align', shortcut: '⌥V', action: () => handleAlign('middle') },
      { id: 'align-bottom', label: 'Align Selected Bottom', section: 'Align', shortcut: '⌥S', action: () => handleAlign('bottom') },
      { id: 'mask-bottom', label: 'Mask with Bottom Layer', section: 'Mask', shortcut: '⌘M', action: () => void cmdMask('bottom') },
      { id: 'mask-circle', label: 'Mask Layer as Circle', section: 'Mask', action: () => cmdShapeMask('circle') },
      { id: 'mask-star', label: 'Mask Layer as Star', section: 'Mask', action: () => cmdShapeMask('star') },
      { id: 'mask-invert', label: 'Invert Mask Cutout', section: 'Mask', action: cmdToggleInvertMask },
      { id: 'mask-release', label: 'Release Mask', section: 'Mask', shortcut: '⇧⌘M', action: cmdReleaseMask },
      { id: 'play-proto', label: 'Play Interactive Prototype', section: 'Prototype', shortcut: '⌘P', action: handleLaunchPrototype },
      { id: 'proto-mode', label: 'Toggle Prototype Link Mode', section: 'Prototype', shortcut: 'K', action: () => selectTool('proto') },
      { id: 'zoom-fit', label: 'Zoom to Fit All Screens', section: 'View', shortcut: '⇧1', action: handleZoomToFit },
      { id: 'toggle-theme', label: isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode', section: 'View', shortcut: '⇧D', action: toggleTheme },
      { id: 'tpl-ios', label: 'Load Template: iOS Health & Focus Flow', section: 'Templates', action: () => loadTemplate('ios-app-flow', true) },
      { id: 'tpl-oscellion', label: 'Load Template: Oscellion Vault & Brand Kit', section: 'Templates', action: () => loadTemplate('oscellion-brand', true) },
      { id: 'tpl-social', label: 'Load Template: Editorial Social Feed', section: 'Templates', action: () => loadTemplate('social-feed', true) },
      { id: 'tpl-ipad', label: 'Load Template: iPad Analytics Workspace', section: 'Templates', action: () => loadTemplate('analytics-cards', true) },
      { id: 'import-font', label: 'Import Custom Font (.otf / .ttf)', section: 'Insert', action: () => fontInputRef.current?.click() },
      { id: 'export-modal', label: 'Export Layer or Frame (PNG / SVG / JSON / .oscln)', section: 'File', shortcut: '⇧⌘E', action: () => openExportModal() },
      { id: 'export-png', label: 'Quick Export Selection / Frame as PNG', section: 'File', action: () => handleExportAsset('png') },
      { id: 'export-svg', label: 'Quick Export Selection / Frame as SVG', section: 'File', action: () => handleExportAsset('svg') },
      { id: 'export-json', label: 'Quick Export Selection / Frame as JSON', section: 'File', action: () => handleExportAsset('json') },
      { id: 'new-project-studio', label: 'New Project (Presets, Sizes & Templates)...', section: 'File', shortcut: '⌘N', action: () => setNewProjectOpen(true) },
      { id: 'save-file', label: 'Save Project (.oscln)', section: 'File', shortcut: '⌘S', action: handleExportProject },
      { id: 'export-html', label: 'Export Interactive App (.html)', section: 'File', shortcut: '⌘E', action: handleExportHtml },
      { id: 'copy-style', label: 'Copy Selected Layer Style', section: 'Edit', shortcut: '⌥⌘C', action: handleCopyStyle },
      { id: 'paste-style', label: 'Paste Copied Layer Style', section: 'Edit', shortcut: '⌥⌘V', action: handlePasteStyle },
      { id: 'select-same-fill', label: 'Select All Layers with Same Fill Color', section: 'Edit', action: handleSelectSameFill },
      { id: 'toggle-layout-grid', label: 'Toggle Artboard Layout Grid & iOS Safe Areas', section: 'View', shortcut: '⇧L', action: handleToggleLayoutGrid },
      { id: 'toggle-minimap', label: 'Toggle Infinite Canvas Navigator Minimap', section: 'View', shortcut: '⇧M', action: () => setMinimapOpen((prev) => !prev) },
      { id: 'open-version-history', label: 'Open Workspace Version Checkpoints', section: 'File', shortcut: '⇧S', action: () => setVersionHistoryOpen(true) },
      { id: 'toggle-hover-guide', label: 'Toggle Direct On-Screen Hover Guide Tour', section: 'Studio', action: toggleHoverGuideEnabled },
      { id: 'clear-ws', label: 'Clear Workspace', section: 'File', destructive: true, action: () => loadTemplate('blank-mobile', true) },
    ],
    [
      addArtboard,
      addAssetAt,
      addShape,
      addText,
      cmdMask,
      cmdReleaseMask,
      cmdShapeMask,
      cmdToggleInvertMask,
      handleAlign,
      handleCopyStyle,
      handleExportAsset,
      handleExportHtml,
      handleExportProject,
      handleLaunchPrototype,
      handlePasteStyle,
      handleSelectSameFill,
      handleToggleLayoutGrid,
      handleZoomToFit,
      isDark,
      loadTemplate,
      openExportModal,
      openOnboardingTour,
      selectTool,
      toggleHoverGuideEnabled,
      toggleTheme,
    ]
  );

  return (
    <div
      suppressHydrationWarning
      className="h-screen w-screen overflow-hidden flex flex-col bg-[#F5F5F7] dark:bg-[#141416] text-[#1D1D1F] dark:text-[#F5F5F7]"
      data-testid="design-studio"
      data-theme={isDark ? 'dark' : 'light'}
      data-tool={currentTool}
    >
      {/* Hidden File Inputs */}
      <input
        ref={imageInputRef}
        type="file"
        accept="image/png,image/jpeg,image/svg+xml,image/webp"
        onChange={handleImageUpload}
        className="hidden"
      />
      <input
        ref={projectInputRef}
        type="file"
        accept=".oscln,.oscellion,.json"
        onChange={handleImportProject}
        className="hidden"
      />
      <input
        ref={fontInputRef}
        type="file"
        accept=".otf,.ttf,.woff,.woff2"
        multiple
        onChange={(e) => void handleImportCustomFont(e)}
        className="hidden"
      />

      {/* Top Studio Navigation Bar */}
      <StudioTopBar
        projectTitle={projectTitle}
        onChangeTitle={handleChangeTitle}
        currentTool={currentTool}
        onSelectTool={selectTool}
        onAddArtboard={addArtboard}
        onAddShape={addShape}
        onAddText={addText}
        onTriggerImageUpload={() => imageInputRef.current?.click()}
        selectionCount={selected?.selectionCount ?? 0}
        isMasked={Boolean(selected?.isMasked)}
        maskInverted={Boolean(selected?.maskInverted)}
        activeFrameName={activeArtboard?.name || 'Screen Frame'}
        onAlign={handleAlign}
        onDistribute={handleDistribute}
        onMask={(source) => void cmdMask(source)}
        onShapeMask={cmdShapeMask}
        onReleaseMask={cmdReleaseMask}
        onToggleInvertMask={cmdToggleInvertMask}
        stylesWindowOpen={stylesWindowOpen}
        onToggleStylesWindow={() => setStylesWindowOpen((v) => !v)}
        chromaOpen={chromaOpen}
        onOpenChromaStudio={() => setChromaOpen(true)}
        tokensOpen={tokensOpen}
        onOpenDesignTokens={() => setTokensOpen(true)}
        onAutoLayout={handleAutoLayout}
        onRepeatGrid={(preset, gapPx) => void handleRepeatGrid(preset, gapPx)}
        onOpenShortcuts={() => {
          setShortcutsScope('all');
          setShortcutsOpen(true);
        }}
        onOpenTutorial={() => setTutorialOpen(true)}
        onOpenOnboardingTour={openOnboardingTour}
        versionCount={versionSnapshots.length}
        artboardCount={artboards.length}
        layerCount={layers.filter((l) => !l.isArtboard).length}
        lastSavedAt={lastSavedAt}
        onForceSave={() => {
          saveHistory();
          setLastSavedAt(Date.now());
          showToast('Offline workspace copy synced to device', 'success');
        }}
        onOpenVersionHistory={() => setVersionHistoryOpen(true)}
        canUndo={canUndo}
        canRedo={canRedo}
        onUndo={handleUndo}
        onRedo={handleRedo}
        isDark={isDark}
        onToggleTheme={toggleTheme}
        onLaunchPrototype={handleLaunchPrototype}
        onNewProject={() => setNewProjectOpen(true)}
        onLoadTemplate={(tpl) => loadTemplate(tpl, true)}
        onTriggerOpenProject={() => projectInputRef.current?.click()}
        onTriggerFontUpload={() => fontInputRef.current?.click()}
        onOpenExportModal={() => openExportModal()}
        onExportProject={handleExportProject}
        onExportHtml={handleExportHtml}
        onClearWorkspace={() => {
          localStorage.removeItem(STORAGE_KEY);
          loadTemplate('blank-mobile', false);
          showToast('Workspace cleared', 'success');
        }}
      />

      {/* Main 3-Column Studio Body */}
      <div className="flex-1 flex overflow-hidden relative">
        {/* Tablet / Mobile Drawer Backdrop */}
        {mobilePanel !== 'canvas' && (
          <div
            aria-hidden="true"
            onClick={() => setMobilePanel('canvas')}
            className="lg:hidden fixed inset-0 top-12 bottom-14 z-20 bg-black/30 backdrop-blur-[1px]"
          />
        )}
        {/* Left Library / Icons / Layers Sidebar */}
        <LeftSidebar
          isDark={isDark}
          activeTab={leftTab}
          onChangeTab={setLeftTab}
          mobileOpen={mobilePanel === 'left'}
          onCloseMobile={() => setMobilePanel('canvas')}
          onAddAsset={(assetId) => addAssetAt(assetId)}
          onOpenCinematicArcStudio={() => setCinematicArcOpen(true)}
          onAddUnlockAsScreen={addUnlockAsScreen}
          onDragStartAsset={(e, assetId) => {
            draggedKitTypeRef.current = assetId;
            e.dataTransfer.setData('text/plain', assetId);
          }}
          iconLibrary={iconLibrary}
          onAddIcon={(svg, name) => void addVectorIcon(svg, name)}
          onUploadIconsJson={handleUploadIconsJson}
          layers={layers}
          onSelectLayer={handleSelectLayer}
          onToggleLayerVisibility={handleToggleLayerVisibility}
          onToggleLayerLock={handleToggleLayerLock}
          onRenameLayer={handleRenameLayer}
          onDuplicateLayer={(id) => void handleDuplicateLayerById(id)}
          onDeleteLayer={handleDeleteLayerById}
          onReorderLayer={handleReorderLayer}
          onToggleGroupChildVisibility={handleToggleGroupChildVisibility}
        />

        {/* Center Infinite Canvas */}
        <main
          ref={wrapperRef}
          data-testid="canvas-viewport"
          onContextMenu={handleContextMenu}
          onDragOver={(e) => {
            e.preventDefault();
            e.dataTransfer.dropEffect = 'copy';
          }}
          onDrop={(e) => {
            e.preventDefault();
            const assetId = draggedKitTypeRef.current;
            if (!assetId || !fabricRef.current || !wrapperRef.current) return;
            const rect = wrapperRef.current.getBoundingClientRect();
            const vpt = fabricRef.current.viewportTransform;
            const zoom = fabricRef.current.getZoom();
            const dropX = (e.clientX - rect.left - vpt[4]) / zoom;
            const dropY = (e.clientY - rect.top - vpt[5]) / zoom;
            addAssetAt(assetId, { x: dropX, y: dropY });
            draggedKitTypeRef.current = null;
          }}
          className="flex-1 relative overflow-hidden bg-[#EBEBF0] dark:bg-[#141416] studio-dot-grid"
        >
          <canvas ref={canvasElRef} />
          <canvas
            ref={overlayCanvasRef}
            className="pointer-events-none absolute inset-0 w-full h-full z-10"
          />

          {/* Image Crop Action Bar */}
          {cropActive && (
            <div className="absolute top-4 left-1/2 -translate-x-1/2 z-30 mac-glass-menu rounded-2xl px-4 py-2 flex items-center gap-3">
              <Crop className="w-4 h-4 text-[#007AFF]" />
              <span className="text-[12px] font-medium">Adjust Image Crop Mask</span>
              <button
                type="button"
                onClick={applyCrop}
                className="px-3 py-1 rounded-lg bg-[#007AFF] text-white text-[12px] font-semibold hover:bg-[#0066D6]"
              >
                Apply
              </button>
              <button
                type="button"
                onClick={cancelCrop}
                className="px-3 py-1 rounded-lg text-[12px] font-medium text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white"
              >
                Cancel
              </button>
            </div>
          )}

          {/* First-Visit Non-Blocking Workspace Onboarding Invitation Pill */}
          {showWelcomeBanner && !onboardingTourOpen && (
            <div
              data-testid="onboarding-welcome-banner"
              className="absolute bottom-24 sm:bottom-auto sm:top-3 left-1/2 -translate-x-1/2 z-30 max-w-[92vw] mac-glass-menu rounded-2xl px-3.5 py-2 flex items-center gap-2.5 sm:gap-3 shadow-lg border border-black/10 dark:border-white/15"
            >
              <span className="sm:hidden text-[12px] font-medium text-[#1D1D1F] dark:text-white whitespace-nowrap">
                Quick Studio Tour
              </span>
              <span className="hidden sm:inline text-[12px] font-medium text-[#1D1D1F] dark:text-white truncate">
                New to NexGen Studio? Explore the Vector Drawer, Layer Panel &amp; Real Blur.
              </span>
              <button
                type="button"
                data-testid="welcome-start-tour-btn"
                onClick={openOnboardingTour}
                className="h-7 px-2.5 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white text-[11px] font-semibold whitespace-nowrap shrink-0 transition-colors"
              >
                Start Tour
              </button>
              <button
                type="button"
                aria-label="Dismiss Onboarding Banner"
                onClick={() => {
                  if (typeof window !== 'undefined') {
                    localStorage.setItem(ONBOARDING_TOUR_STORAGE_KEY, '1');
                  }
                  setShowWelcomeBanner(false);
                }}
                className="text-[11px] text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white shrink-0"
              >
                Dismiss
              </button>
            </div>
          )}

          {/* Interactive Infinite Canvas Navigator Minimap */}
          <CanvasMinimap
            open={minimapOpen}
            items={minimapData.items}
            viewport={minimapData.viewport}
            zoomPercent={zoomPercent}
            onPanToWorldPoint={handlePanToWorldPoint}
            onFocusArtboard={handleFocusArtboard}
            onZoomToFit={handleZoomToFit}
            onClose={() => setMinimapOpen(false)}
          />

          {/* Bottom Floating Controls & Mobile Nav */}
          <BottomCanvasBar
            zoomPercent={zoomPercent}
            snapToGrid={snapToGrid}
            smartGuidesEnabled={smartGuidesEnabled}
            layoutGridEnabled={layoutGridConfig.enabled}
            minimapOpen={minimapOpen}
            canUndo={canUndo}
            canRedo={canRedo}
            onUndo={handleUndo}
            onRedo={handleRedo}
            onToggleGridSnap={() => {
              setSnapToGrid((prev) => {
                snapToGridRef.current = !prev;
                showToast(!prev ? '8pt grid snapping enabled' : 'Grid snapping disabled');
                return !prev;
              });
            }}
            onToggleSmartGuides={() => {
              setSmartGuidesEnabled((prev) => {
                smartGuidesEnabledRef.current = !prev;
                if (prev) {
                  smartGuideLinesRef.current = [];
                  renderOverlay();
                }
                showToast(!prev ? 'Smart Guides enabled' : 'Smart Guides disabled');
                return !prev;
              });
            }}
            onToggleLayoutGrid={handleToggleLayoutGrid}
            onToggleMinimap={() => setMinimapOpen((prev) => !prev)}
            onZoomIn={() => handleZoomBy(1.15)}
            onZoomOut={() => handleZoomBy(0.87)}
            onZoomToFit={handleZoomToFit}
            onOpenCommandPalette={() => setCmdOpen(true)}
            onOpenShortcuts={() => {
              setShortcutsScope('all');
              setShortcutsOpen(true);
            }}
            onOpenTutorial={() => setTutorialOpen(true)}
            onOpenOnboardingTour={openOnboardingTour}
            onOpenExportModal={() => openExportModal()}
            onLaunchPrototype={handleLaunchPrototype}
            mobilePanel={mobilePanel}
            onSelectMobilePanel={setMobilePanel}
          />
        </main>

        {/* Right Design Inspector */}
        <RightInspector
          mobileOpen={mobilePanel === 'right'}
          onCloseMobile={() => setMobilePanel('canvas')}
          currentTool={currentTool}
          onSelectTool={selectTool}
          brushColor={brushColor}
          brushWidth={brushWidth}
          onChangeBrushColor={setBrushColor}
          onChangeBrushWidth={setBrushWidth}
          selected={selected}
          activeArtboard={activeArtboard}
          artboards={artboards}
          lockRatio={lockRatio}
          onToggleLockRatio={() => {
            setLockRatio((prev) => {
              lockRatioRef.current = !prev;
              return !prev;
            });
          }}
          onOpenStylesWindow={() => setStylesWindowOpen(true)}
          onOpenChromaStudio={() => setChromaOpen(true)}
          onOpenDesignTokens={() => setTokensOpen(true)}
          layoutGridConfig={layoutGridConfig}
          onChangeLayoutGrid={setLayoutGridConfig}
          hasCopiedStyle={Boolean(copiedStyle)}
          copiedStyleSourceName={copiedStyle?.sourceName}
          onCopyStyle={handleCopyStyle}
          onPasteStyle={handlePasteStyle}
          onSelectSameFill={handleSelectSameFill}
          onAutoLayout={handleAutoLayout}
          onEqualizeDimensions={handleEqualizeDimensions}
          onRepeatGrid={(preset, gapPx) => void handleRepeatGrid(preset, gapPx)}
          onAlign={handleAlign}
          onDistribute={handleDistribute}
          onUpdateArtboard={handleUpdateArtboard}
          onApplyDevicePreset={handleApplyDevicePreset}
          onDuplicateArtboard={() => void handleDuplicateArtboard()}
          onDeleteArtboard={handleDeleteArtboard}
          onUpdatePosition={handleUpdatePosition}
          onUpdateDimension={handleUpdateDimension}
          onUpdateAngle={handleUpdateAngle}
          onFlipObject={handleFlipObject}
          onUpdateUniformRadius={handleUpdateUniformRadius}
          onToggleSplitRadius={handleToggleSplitRadius}
          onUpdateSplitRadii={handleUpdateSplitRadii}
          onUpdatePolygonPoints={handleUpdatePolygonPoints}
          onConvertToEditablePoints={handleConvertToEditablePoints}
          onUpdateVertexPoint={handleUpdateVertexPoint}
          onUpdateSegmentLength={handleUpdateSegmentLength}
          onInsertMidpointVertex={handleInsertMidpointVertex}
          onDeleteVertexPoint={handleDeleteVertexPoint}
          onUpdateTextProp={handleUpdateTextProp}
          customFonts={customFonts}
          onTriggerFontUpload={() => fontInputRef.current?.click()}
          onRemoveCustomFont={handleRemoveCustomFont}
          onUpdateOpacity={handleUpdateOpacity}
          onUpdateBlendMode={handleUpdateBlendMode}
          onUpdateBackdropBlur={handleUpdateBackdropBlur}
          onUpdateLayerBlur={handleUpdateLayerBlur}
          onUpdateSolidFill={handleUpdateSolidFill}
          onUpdateGradientFill={handleUpdateGradientFill}
          onUpdateStroke={handleUpdateStroke}
          onToggleIndependentBorders={handleToggleIndependentBorders}
          onUpdateBorderSides={handleUpdateBorderSides}
          onUpdateShadow={handleUpdateShadow}
          onUpdateInsetShadow={handleUpdateInsetShadow}
          onUpdateBevel={handleUpdateBevel}
          onUpdateGroupChildColor={handleUpdateGroupChildColor}
          onAssignProto={handleAssignProto}
          onStartPickProtoTarget={() => selectTool('proto')}
          onGroup={cmdGroup}
          onUngroup={cmdUngroup}
          onMask={(source) => void cmdMask(source)}
          onShapeMask={cmdShapeMask}
          onReleaseMask={cmdReleaseMask}
          onToggleInvertMask={cmdToggleInvertMask}
          onEnterCrop={enterCropMode}
          onExportAsset={handleExportAsset}
          onOpenExportModal={openExportModal}
          onCopyCss={() => void handleCopyCss()}
          cssPreview={cssPreview}
          onExportHtml={handleExportHtml}
        />

        {/* Mobile & Tablet All-Tools, Shapes, Align, Mask & Labs Sheet */}
        <MobileToolsSheet
          open={mobilePanel === 'tools'}
          onClose={() => setMobilePanel('canvas')}
          currentTool={currentTool}
          onSelectTool={selectTool}
          onAddArtboard={addArtboard}
          onAddShape={addShape}
          onAddText={addText}
          onTriggerImageUpload={() => imageInputRef.current?.click()}
          onTriggerFontUpload={() => fontInputRef.current?.click()}
          selectionCount={selected?.selectionCount ?? 0}
          isMasked={Boolean(selected?.isMasked)}
          onAlign={handleAlign}
          onDistribute={handleDistribute}
          onMask={(source) => void cmdMask(source)}
          onShapeMask={cmdShapeMask}
          onReleaseMask={cmdReleaseMask}
          onToggleInvertMask={cmdToggleInvertMask}
          onDuplicate={() => void cmdDuplicate()}
          onDelete={cmdDelete}
          onGroup={cmdGroup}
          onUngroup={cmdUngroup}
          onMergeLayers={cmdMergeLayers}
          onSelectAll={cmdSelectAll}
          onBringForward={cmdBringForward}
          onSendBackward={cmdSendBackward}
          onToggleLock={cmdToggleLockActive}
          onToggleHide={cmdToggleHideActive}
          snapToGrid={snapToGrid}
          smartGuidesEnabled={smartGuidesEnabled}
          onToggleGridSnap={() => {
            setSnapToGrid((prev) => {
              snapToGridRef.current = !prev;
              showToast(!prev ? '8pt grid snapping enabled' : 'Grid snapping disabled');
              return !prev;
            });
          }}
          onToggleSmartGuides={() => {
            setSmartGuidesEnabled((prev) => {
              smartGuidesEnabledRef.current = !prev;
              if (prev) {
                smartGuideLinesRef.current = [];
                renderOverlay();
              }
              showToast(!prev ? 'Smart Guides enabled' : 'Smart Guides disabled');
              return !prev;
            });
          }}
          onOpenChromaStudio={() => setChromaOpen(true)}
          onOpenStylesWindow={() => setStylesWindowOpen(true)}
          onOpenCommandPalette={() => setCmdOpen(true)}
          onOpenOnboardingTour={openOnboardingTour}
          onOpenTutorial={() => setTutorialOpen(true)}
          onOpenShortcuts={() => {
            setShortcutsScope('all');
            setShortcutsOpen(true);
          }}
          onOpenExportModal={() => openExportModal()}
          onLaunchPrototype={handleLaunchPrototype}
        />
      </div>

      {/* Draggable Floating Properties & Styles Menu Window */}
      <StylesWindowModal
        open={stylesWindowOpen}
        onClose={() => setStylesWindowOpen(false)}
        selected={selected}
        onUpdateSolidFill={handleUpdateSolidFill}
        onUpdateGradientFill={handleUpdateGradientFill}
        onUpdateStroke={handleUpdateStroke}
        onToggleIndependentBorders={handleToggleIndependentBorders}
        onUpdateBorderSides={handleUpdateBorderSides}
        onUpdateUniformRadius={handleUpdateUniformRadius}
        onToggleSplitRadius={handleToggleSplitRadius}
        onUpdateSplitRadii={handleUpdateSplitRadii}
        onUpdateShadow={handleUpdateShadow}
        onUpdateInsetShadow={handleUpdateInsetShadow}
        onUpdateBevel={handleUpdateBevel}
        onUpdateOpacity={handleUpdateOpacity}
        onUpdateBackdropBlur={handleUpdateBackdropBlur}
        onUpdateLayerBlur={handleUpdateLayerBlur}
        onUpdateGroupChildColor={handleUpdateGroupChildColor}
      />

      {/* Right-Click Context Menu */}
      <ContextMenu
        menu={contextMenu}
        hasClipboard={hasClipboard}
        hasCopiedStyle={Boolean(copiedStyle)}
        artboards={artboards}
        onClose={() => setContextMenu((prev) => ({ ...prev, visible: false }))}
        onCopy={() => void cmdCopy()}
        onPaste={(x, y) => void cmdPaste(x, y)}
        onCopyStyle={handleCopyStyle}
        onPasteStyle={handlePasteStyle}
        onSelectSameFill={handleSelectSameFill}
        onDuplicate={() => void cmdDuplicate()}
        onBringForward={cmdBringForward}
        onBringToFront={cmdBringToFront}
        onSendBackward={cmdSendBackward}
        onSendToBack={cmdSendToBack}
        onMergeLayers={cmdMergeLayers}
        onGroup={cmdGroup}
        onUngroup={cmdUngroup}
        onMask={(source) => void cmdMask(source)}
        onShapeMask={cmdShapeMask}
        onReleaseMask={cmdReleaseMask}
        onSelectAll={cmdSelectAll}
        onToggleLock={cmdToggleLockActive}
        onHideSelection={cmdToggleHideActive}
        onFlip={handleFlipObject}
        onAlign={handleAlign}
        onDistribute={handleDistribute}
        onConnectTo={handleAssignProto}
        onStartPickProtoTarget={() => selectTool('proto')}
        onOpenStylesWindow={() => setStylesWindowOpen(true)}
        onExportSelection={() => openExportModal()}
        onQuickExport={(fmt) => handleExportAsset(fmt)}
        onDelete={cmdDelete}
      />

      {/* Export Asset / Frame / .oscellion Modal */}
      <ExportAssetModal
        open={exportModalState.open}
        onClose={() => setExportModalState((prev) => ({ ...prev, open: false }))}
        hasSelection={Boolean(selected)}
        selectionName={selected?.name || ''}
        hasActiveFrame={Boolean(activeArtboard)}
        activeFrameName={activeArtboard?.name || ''}
        projectTitle={projectTitle}
        frameCount={artboards.length}
        initialScope={exportModalState.scope}
        initialFormat={exportModalState.format}
        getPreview={getExportPreview}
        onDownload={executeAssetDownload}
        onCopyCode={handleCopyExportCode}
      />

      {/* Command Palette */}
      <CommandPaletteModal
        open={cmdOpen}
        onClose={() => setCmdOpen(false)}
        commands={paletteCommands}
      />

      {/* Interactive Prototype Player */}
      <PrototypePlayerModal
        open={playerState.open}
        screens={playerState.screens}
        initialScreenId={playerState.initialScreenId}
        onClose={() => setPlayerState((prev) => ({ ...prev, open: false }))}
      />

      {/* Chroma Gradient & Shader Studio */}
      <ChromaStudioModal
        open={chromaOpen}
        isDark={isDark}
        hasSelection={Boolean(selected)}
        selectionName={selected?.name}
        selectionSize={
          selected ? { width: selected.width, height: selected.height } : undefined
        }
        selectionGradient={
          selected
            ? {
                enabled: selected.gradientEnabled,
                start: selected.gradientStart,
                end: selected.gradientEnd,
                angle: selected.gradientAngle,
                fill: selected.fill,
              }
            : undefined
        }
        activeFrameName={activeArtboard?.name}
        activeFrameSize={
          activeArtboard
            ? { width: activeArtboard.width, height: activeArtboard.height }
            : undefined
        }
        onClose={() => setChromaOpen(false)}
        onOpenShortcuts={() => {
          setShortcutsScope('chroma');
          setShortcutsOpen(true);
        }}
        onApplyToCanvas={(dataUrl, label, mode, meta) =>
          void handleApplyChromaToCanvas(dataUrl, label, mode, meta)
        }
        onToast={showToast}
      />

      {/* Apple HIG Design System Tokens, Theme Remapper & Live WCAG 2.1 Contrast Studio */}
      <DesignTokensModal
        open={tokensOpen}
        isDark={isDark}
        hasSelection={Boolean(selected)}
        selectionIsText={Boolean(selected?.isText)}
        selectionName={selected?.name}
        activeFrameName={activeArtboard?.name}
        contrastAuditItems={contrastAuditItems}
        onClose={() => setTokensOpen(false)}
        onApplyColorToken={handleApplyColorToken}
        onApplyCanvasTheme={handleApplyCanvasTheme}
        onApplyTypographyToken={handleApplyTypographyToken}
        onFixTextContrast={handleFixTextContrast}
        onFixAllTextContrast={handleFixAllTextContrast}
        onSelectAuditedLayer={(layerId) => {
          handleSelectLayer(layerId);
          setTokensOpen(false);
        }}
        onToast={showToast}
      />

      {/* Cinematic Arc Light Navigation Studio */}
      <CinematicArcModal
        open={cinematicArcOpen}
        defaultDark={isDark}
        onClose={() => setCinematicArcOpen(false)}
        onInsertToCanvas={(options) => addAssetAt('nav-cinematic-arc', undefined, options)}
      />

      {/* New Project Studio Modal (Presets, Sizes, Templates & Color Setup) */}
      <NewProjectModal
        open={newProjectOpen}
        onClose={() => setNewProjectOpen(false)}
        onCreateProject={createCustomProject}
      />

      {/* Searchable Keyboard Shortcuts Modal */}
      <KeyboardShortcutsModal
        open={shortcutsOpen}
        initialScope={shortcutsScope}
        onClose={() => setShortcutsOpen(false)}
      />

      {/* Interactive Tutorial Modal */}
      <TutorialModal
        open={tutorialOpen}
        isDark={isDark}
        onClose={() => setTutorialOpen(false)}
        onTryAction={(action: TutorialTryAction) => {
          if (action === 'tool-hand') selectTool('pan');
          else if (action === 'tool-pen') selectTool('pen');
          else if (action === 'open-styles') setStylesWindowOpen(true);
          else if (action === 'open-chroma') setChromaOpen(true);
          else if (action === 'open-export') openExportModal();
          else if (action === 'open-shortcuts') {
            setShortcutsScope('all');
            setShortcutsOpen(true);
          }
        }}
      />

      {/* Stageshow Workspace Onboarding Tour Modal */}
      <OnboardingTourModal
        open={onboardingTourOpen}
        isDark={isDark}
        onClose={closeOnboardingTour}
        onOpenFullTutorial={() => setTutorialOpen(true)}
        onAction={(action: OnboardingTourAction) => {
          if (action === 'try-vector-pen') {
            selectTool('pen');
            showToast('Vector Pen Tool (B) active — click on canvas to plot points');
          } else if (action === 'open-layers') {
            setLeftTab('layers');
            if (typeof window !== 'undefined' && window.innerWidth < 1024) {
              setMobilePanel('left');
            }
            showToast('Layer Panel active');
          } else if (action === 'open-blur-styles') {
            setStylesWindowOpen(true);
            showToast('Properties & Blur Styles window opened');
          } else if (action === 'launch-preview') {
            handleLaunchPrototype();
          }
        }}
      />

      {/* Named Workspace Version Checkpoints Modal */}
      <VersionHistoryModal
        open={versionHistoryOpen}
        projectTitle={projectTitle}
        artboardCount={artboards.length}
        layerCount={layers.filter((l) => !l.isArtboard).length}
        snapshots={versionSnapshots}
        onClose={() => setVersionHistoryOpen(false)}
        onSaveSnapshot={handleSaveVersionSnapshot}
        onRestoreSnapshot={(snap) => void handleRestoreVersionSnapshot(snap)}
        onDownloadSnapshot={handleDownloadVersionSnapshot}
        onDeleteSnapshot={handleDeleteVersionSnapshot}
      />

      {/* Direct On-Screen Hover Guide Tour Spotlight & Popover Overlay */}
      <HoverGuideTourOverlay
        enabled={hoverGuideEnabled}
        isDark={isDark}
        suppressed={
          cmdOpen ||
          chromaOpen ||
          tokensOpen ||
          cinematicArcOpen ||
          newProjectOpen ||
          shortcutsOpen ||
          tutorialOpen ||
          onboardingTourOpen ||
          versionHistoryOpen ||
          exportModalState.open ||
          playerState.open ||
          contextMenu.visible
        }
        tourHudOpen={tourHudOpen}
        onToggleEnabled={toggleHoverGuideEnabled}
        onCloseTourHud={() => setTourHudOpen(false)}
        onOpenFullWalkthrough={() => {
          setTourHudOpen(false);
          setOnboardingTourOpen(true);
        }}
      />

      {/* Toast Notifications */}
      <div
        aria-live="polite"
        className="fixed bottom-16 md:bottom-16 left-1/2 -translate-x-1/2 z-50 flex flex-col items-center gap-2 pointer-events-none"
      >
        {toasts.map((toast) => (
          <div
            key={toast.id}
            className="px-3.5 py-2 rounded-xl mac-glass-menu text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center gap-2"
          >
            {toast.variant === 'error' ? (
              <AlertCircle className="w-3.5 h-3.5 text-[#FF453A] shrink-0" />
            ) : (
              <CheckCircle2 className="w-3.5 h-3.5 text-[#0A84FF] shrink-0" />
            )}
            <span>{toast.message}</span>
          </div>
        ))}
      </div>
      {/* PWA Offline Connectivity Indicator */}
      <OfflineIndicator />
    </div>
  );
}
