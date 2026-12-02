'use client';

import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Archive,
  ArrowDown,
  ArrowLeftRight,
  ArrowUp,
  Check,
  ClipboardPaste,
  Code2,
  Copy,
  CopyPlus,
  Download,
  Eye,
  EyeOff,
  FileJson,
  FolderOpen,
  Image as ImageIcon,
  Keyboard,
  Layers,
  LayoutGrid,
  List,
  MousePointer2,
  Palette,
  Pause,
  Play,
  Plus,
  Redo2,
  Repeat,
  RotateCcw,
  Save,
  Search,
  Shuffle,
  SlidersHorizontal,
  Sparkles,
  Square,
  Trash2,
  Undo2,
  Upload,
  Wand2,
  X,
} from 'lucide-react';
import StudioSlider from './StudioSlider';
import {
  AURORA_STYLE_PRESETS,
  CHROMA_APPLE_PRESETS,
  CHROMA_WORKSPACES_KEY,
  autoFixStopContrast,
  buildLayerBackgroundParts,
  buildLayerCss,
  buildPresetLayers,
  clampNum,
  computeContrastRatio,
  computeTargetRenderDimensions,
  createChromaId,
  createDefaultChromaLayer,
  distributeChromaStopsEvenly,
  ensureMeshPoints,
  generateChromaHandoffCode,
  generateHarmonyStops,
  generatePromptPalette,
  hexToRgb,
  hsvToRgb,
  interpolateStopAtPosition,
  parseOscellionWorkJson,
  renderAuroraLayerToContext,
  renderChromaCompositionToCanvas,
  reverseChromaStops,
  rgbToHex,
  rgbToHsv,
  serializeChromaWorkJson,
  type ChromaAnimState,
  type ChromaEngineType,
  type ChromaHandoffTarget,
  type ChromaHarmonyMode,
  type ChromaLayer,
  type ChromaPostFx,
  type ChromaPreset,
  type ChromaShape,
  type ChromaStop,
  type ChromaVisionSim,
  type ChromaWorkspaceSnapshot,
} from '@/lib/studio/chromaEngine';
import { createZipBlob, dataUrlToUint8Array } from '@/lib/studio/zipBuilder';
import {
  BG_01_PARAMS,
  RIBBON_INITIAL_WAVE_CLOCK,
  buildRibbonGrainSvgUrl,
  renderRibbonFieldToContext,
} from '@/lib/studio/ribbonFieldEngine';

interface ChromaStudioModalProps {
  open: boolean;
  isDark: boolean;
  hasSelection: boolean;
  selectionName?: string;
  selectionSize?: { width: number; height: number };
  selectionGradient?: {
    enabled: boolean;
    start: string;
    end: string;
    angle: number;
    fill?: string;
  };
  activeFrameName?: string;
  activeFrameSize?: { width: number; height: number };
  onClose: () => void;
  onOpenShortcuts: () => void;
  onApplyToCanvas: (
    dataUrl: string,
    label: string,
    mode: 'layer' | 'selection' | 'artboard',
    meta?: {
      gradientStart?: string;
      gradientEnd?: string;
      gradientAngle?: number;
      isSingleLinear?: boolean;
    }
  ) => void;
  onToast: (msg: string, type?: 'info' | 'success' | 'error') => void;
}

const ENGINE_OPTIONS: Array<{ id: ChromaEngineType; label: string }> = [
  { id: 'linear', label: 'Linear' },
  { id: 'radial', label: 'Radial' },
  { id: 'conic', label: 'Conic' },
  { id: 'mesh', label: 'Mesh' },
  { id: 'blob', label: 'Blob' },
  { id: 'aurora', label: 'Aurora' },
  { id: 'liquid', label: 'Liquid' },
  { id: 'stripes', label: 'Ribbon' },
];

const SHAPE_OPTIONS: Array<{ id: ChromaShape; label: string; keyHint: string }> = [
  { id: 'rounded', label: 'Card', keyHint: '1' },
  { id: 'circle', label: 'Circle', keyHint: '2' },
  { id: 'full', label: 'Full', keyHint: '3' },
  { id: 'text', label: 'Text', keyHint: '4' },
];

const HANDOFF_TABS: Array<{ id: ChromaHandoffTarget; label: string }> = [
  { id: 'svg', label: 'SVG' },
  { id: 'css', label: 'CSS / SCSS' },
  { id: 'tailwind', label: 'Tailwind' },
  { id: 'react', label: 'React / Next' },
  { id: 'vue', label: 'Vue' },
  { id: 'svelte', label: 'Svelte' },
  { id: 'angular', label: 'Angular' },
  { id: 'canvas', label: 'Canvas JS' },
  { id: 'swiftui', label: 'SwiftUI' },
  { id: 'compose', label: 'Compose' },
  { id: 'xml', label: 'XML' },
  { id: 'kotlin', label: 'Kotlin' },
  { id: 'java', label: 'Java' },
  { id: 'flutter', label: 'Flutter' },
  { id: 'rn', label: 'React Native' },
];

const DEFAULT_ANIM: ChromaAnimState = {
  status: 'playing',
  style: 'drift',
  speed: CHROMA_APPLE_PRESETS[0].animState?.speed ?? 55,
  intensity: CHROMA_APPLE_PRESETS[0].animState?.intensity ?? 50,
  reverse: CHROMA_APPLE_PRESETS[0].animState?.reverse ?? false,
};

function cloneLayers(layers: ChromaLayer[]): ChromaLayer[] {
  return layers.map((l) => ({
    ...l,
    stops: l.stops.map((s) => ({ ...s })),
    settings: {
      ...l.settings,
      meshPoints: l.settings.meshPoints
        ? l.settings.meshPoints.map((pt) => ({ ...pt }))
        : ensureMeshPoints(l.settings.meshCols, l.settings.meshRows),
      blobs: l.settings.blobs.map((b) => ({ ...b })),
    },
  }));
}

const ANGLE_PRESETS = [0, 45, 90, 135, 180, 225, 270, 315];

export default function ChromaStudioModal({
  open,
  isDark,
  hasSelection,
  selectionName,
  selectionSize,
  selectionGradient,
  activeFrameName,
  activeFrameSize,
  onClose,
  onOpenShortcuts,
  onApplyToCanvas,
  onToast,
}: ChromaStudioModalProps) {
  const initialLayers = useMemo(() => buildPresetLayers(CHROMA_APPLE_PRESETS[0]), []);

  const [layers, setLayers] = useState<ChromaLayer[]>(initialLayers);
  const [activeLayerId, setActiveLayerId] = useState<string>(initialLayers[0].id);
  const [shape, setShape] = useState<ChromaShape>('rounded');
  const [postFx, setPostFx] = useState<ChromaPostFx>(CHROMA_APPLE_PRESETS[0].postFx ?? 'none');
  const [fxIntensity, setFxIntensity] = useState<number>(CHROMA_APPLE_PRESETS[0].fxIntensity ?? 35);
  const [visionSim, setVisionSim] = useState<ChromaVisionSim>('none');
  const [mouseReactive, setMouseReactive] = useState<boolean>(false);
  const [mouseOffset, setMouseOffset] = useState<{ x: number; y: number }>({ x: 0, y: 0 });
  const [animState, setAnimState] = useState<ChromaAnimState>(DEFAULT_ANIM);
  const [promptText, setPromptText] = useState<string>('');
  const [mobileTab, setMobileTab] = useState<'stage' | 'layers' | 'fx'>('stage');
  const [showStageHandles, setShowStageHandles] = useState<boolean>(true);
  const [harmonyMode, setHarmonyMode] = useState<ChromaHarmonyMode>('analogous');
  const [presetCategory, setPresetCategory] = useState<'all' | 'apple' | 'mesh' | 'dark' | 'vibrant'>('all');

  // Saved Workspaces & Oscellion Works Hub
  const [workspacesOpen, setWorkspacesOpen] = useState(false);
  const [workspaceNameInput, setWorkspaceNameInput] = useState('');
  const [workspaceSearch, setWorkspaceSearch] = useState('');
  const [workspaceViewMode, setWorkspaceViewMode] = useState<'grid' | 'list'>('grid');
  const [savedWorkspaces, setSavedWorkspaces] = useState<Record<string, ChromaWorkspaceSnapshot>>({});

  // Synced Text Mask content for 15-Platform Export
  const [textContent, setTextContent] = useState('Chroma Studio');

  // Handoff sub-modal
  const [handoffOpen, setHandoffOpen] = useState(false);
  const [handoffTab, setHandoffTab] = useState<ChromaHandoffTarget>('css');
  const [copiedCode, setCopiedCode] = useState(false);

  // History stack
  const historyRef = useRef<ChromaWorkspaceSnapshot[]>([]);
  const historyIdxRef = useRef<number>(-1);
  const [historyMeta, setHistoryMeta] = useState({ canUndo: false, canRedo: false });

  // Refs for interactive canvases & inputs
  const stageRef = useRef<HTMLDivElement>(null);
  const auroraCanvasMapRef = useRef<Map<string, HTMLCanvasElement>>(new Map());
  const auroraScratchRef = useRef<HTMLCanvasElement | null>(null);
  const auroraTimeRef = useRef<number>(0.6);
  const ribbonCanvasMapRef = useRef<Map<string, HTMLCanvasElement>>(new Map());
  const ribbonScratchRef = useRef<HTMLCanvasElement | null>(null);
  const ribbonElapsedRef = useRef<number>(0);
  const imageInputRef = useRef<HTMLInputElement>(null);
  const jsonFileInputRef = useRef<HTMLInputElement>(null);
  const workspacesRef = useRef<HTMLDivElement>(null);
  const svBoxRef = useRef<HTMLDivElement>(null);
  const hueTrackRef = useRef<HTMLDivElement>(null);
  const alphaTrackRef = useRef<HTMLDivElement>(null);
  const stopTrackRef = useRef<HTMLDivElement>(null);

  // Keep latest state in refs for RAF / drag callbacks
  const layersRef = useRef(layers);
  const animStateRef = useRef(animState);
  const mouseReactiveRef = useRef(mouseReactive);
  const mouseOffsetRef = useRef(mouseOffset);
  useEffect(() => {
    layersRef.current = layers;
  }, [layers]);
  useEffect(() => {
    animStateRef.current = animState;
  }, [animState]);
  useEffect(() => {
    mouseReactiveRef.current = mouseReactive;
  }, [mouseReactive]);
  useEffect(() => {
    mouseOffsetRef.current = mouseOffset;
  }, [mouseOffset]);

  const activeLayer = useMemo(
    () => layers.find((l) => l.id === activeLayerId) || layers[0],
    [layers, activeLayerId]
  );

  // Load saved workspaces from localStorage once on mount
  useEffect(() => {
    const raf = window.requestAnimationFrame(() => {
      try {
        const raw = localStorage.getItem(CHROMA_WORKSPACES_KEY);
        if (raw) {
          const parsed = JSON.parse(raw) as Record<string, ChromaWorkspaceSnapshot>;
          if (parsed && typeof parsed === 'object') {
            setSavedWorkspaces(parsed);
          }
        }
      } catch {
        // ignore corrupted storage
      }
    });
    return () => window.cancelAnimationFrame(raf);
  }, []);

  // Initialize history snapshot on first open
  useEffect(() => {
    if (open && historyRef.current.length === 0) {
      historyRef.current = [
        {
          layers: cloneLayers(layersRef.current),
          activeLayerId,
          postFx,
          fxIntensity,
          animState: { ...animStateRef.current },
          shape,
        },
      ];
      historyIdxRef.current = 0;
      setHistoryMeta({ canUndo: false, canRedo: false });
    }
  }, [open, activeLayerId, postFx, fxIntensity, shape]);

  const commitHistory = useCallback(
    (
      nextLayers: ChromaLayer[],
      nextActiveId: string,
      overrides?: Partial<Pick<ChromaWorkspaceSnapshot, 'postFx' | 'fxIntensity' | 'animState' | 'shape'>>
    ) => {
      const snap: ChromaWorkspaceSnapshot = {
        layers: cloneLayers(nextLayers),
        activeLayerId: nextActiveId,
        postFx: overrides?.postFx ?? postFx,
        fxIntensity: overrides?.fxIntensity ?? fxIntensity,
        animState: { ...(overrides?.animState ?? animStateRef.current) },
        shape: overrides?.shape ?? shape,
      };
      const sliced = historyRef.current.slice(0, historyIdxRef.current + 1);
      sliced.push(snap);
      if (sliced.length > 30) sliced.shift();
      historyRef.current = sliced;
      historyIdxRef.current = sliced.length - 1;
      setHistoryMeta({
        canUndo: historyIdxRef.current > 0,
        canRedo: historyIdxRef.current < sliced.length - 1,
      });
    },
    [fxIntensity, postFx, shape]
  );

  const restoreSnapshot = useCallback((snap: ChromaWorkspaceSnapshot) => {
    const cloned = cloneLayers(snap.layers);
    setLayers(cloned);
    setActiveLayerId(
      cloned.some((l) => l.id === snap.activeLayerId) ? snap.activeLayerId : cloned[0]?.id || ''
    );
    setPostFx(snap.postFx);
    setFxIntensity(snap.fxIntensity);
    setAnimState({ ...snap.animState });
    setShape(snap.shape);
  }, []);

  const handleUndo = useCallback(() => {
    if (historyIdxRef.current <= 0) return;
    historyIdxRef.current -= 1;
    restoreSnapshot(historyRef.current[historyIdxRef.current]);
    setHistoryMeta({
      canUndo: historyIdxRef.current > 0,
      canRedo: historyIdxRef.current < historyRef.current.length - 1,
    });
  }, [restoreSnapshot]);

  const handleRedo = useCallback(() => {
    if (historyIdxRef.current >= historyRef.current.length - 1) return;
    historyIdxRef.current += 1;
    restoreSnapshot(historyRef.current[historyIdxRef.current]);
    setHistoryMeta({
      canUndo: historyIdxRef.current > 0,
      canRedo: historyIdxRef.current < historyRef.current.length - 1,
    });
  }, [restoreSnapshot]);

  // Close workspaces popover on outside click
  useEffect(() => {
    if (!workspacesOpen) return;
    const onDown = (e: MouseEvent) => {
      if (workspacesRef.current && !workspacesRef.current.contains(e.target as Node)) {
        setWorkspacesOpen(false);
      }
    };
    document.addEventListener('mousedown', onDown);
    return () => document.removeEventListener('mousedown', onDown);
  }, [workspacesOpen]);

  // Live Volumetric Canvas2D Aurora Shader Loop (renders each Aurora layer in true z-order)
  const hasVisibleAurora = useMemo(
    () => layers.some((l) => l.visible && l.type === 'aurora'),
    [layers]
  );

  useEffect(() => {
    if (!open || !hasVisibleAurora) return;
    let rafId = 0;
    let lastDraw = 0;
    if (!auroraScratchRef.current && typeof document !== 'undefined') {
      auroraScratchRef.current = document.createElement('canvas');
    }

    const drawAllAuroras = (now: number, advanceTime: boolean) => {
      const currentLayers = layersRef.current;
      const auroraLayers = currentLayers.filter((l) => l.visible && l.type === 'aurora');
      if (auroraLayers.length === 0) return;

      const anim = animStateRef.current;
      const isRunning = anim.status === 'playing';
      const globalMult = isRunning ? Math.max(0.2, anim.speed / 50) : 0;
      if (advanceTime && isRunning) {
        const dt = lastDraw ? Math.min(0.08, (now - lastDraw) / 1000) : 0.016;
        auroraTimeRef.current += dt * 0.55 * globalMult;
      }
      lastDraw = now;

      const px = mouseReactiveRef.current ? mouseOffsetRef.current.x : 0;
      const py = mouseReactiveRef.current ? mouseOffsetRef.current.y : 0;

      for (const layer of auroraLayers) {
        const canvas = auroraCanvasMapRef.current.get(layer.id);
        if (!canvas) continue;
        const w = canvas.clientWidth || 640;
        const h = canvas.clientHeight || 400;
        if (canvas.width !== w || canvas.height !== h) {
          canvas.width = w;
          canvas.height = h;
        }
        const ctx = canvas.getContext('2d');
        if (!ctx) continue;

        ctx.clearRect(0, 0, w, h);
        renderAuroraLayerToContext(ctx, w, h, layer, auroraTimeRef.current, {
          animStyle: anim.style,
          motionIntensity: anim.intensity,
          motionReverse: Boolean(anim.reverse),
          parallaxX: px,
          parallaxY: py,
          scratchCanvas: auroraScratchRef.current,
        });
      }
    };

    const tick = (now: number) => {
      if (now - lastDraw >= 32) {
        drawAllAuroras(now, true);
      }
      if (hasVisibleAurora && animStateRef.current.status === 'playing') {
        rafId = window.requestAnimationFrame(tick);
      }
    };

    drawAllAuroras(performance.now(), false);
    if (animState.status === 'playing') {
      rafId = window.requestAnimationFrame(tick);
    }

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, [
    open,
    hasVisibleAurora,
    layers,
    shape,
    animState.status,
    animState.speed,
    animState.style,
    animState.intensity,
    animState.reverse,
    mouseReactive,
    mouseOffset.x,
    mouseOffset.y,
  ]);

  // Live Unquantised Canvas2D Ribbon Field ('stripes') Loop
  const hasVisibleRibbon = useMemo(
    () => layers.some((l) => l.visible && l.type === 'stripes'),
    [layers]
  );

  useEffect(() => {
    if (!open || !hasVisibleRibbon) return;
    let rafId = 0;
    let prevFrameMs: number | null = null;
    let lastPaintMs = 0;

    if (!ribbonScratchRef.current && typeof document !== 'undefined') {
      ribbonScratchRef.current = document.createElement('canvas');
    }

    if (animStateRef.current.status === 'stopped') {
      ribbonElapsedRef.current = 0;
    }

    const drawAllRibbons = (now: number, advanceClock: boolean) => {
      const currentLayers = layersRef.current;
      const ribbonLayers = currentLayers.filter((l) => l.visible && l.type === 'stripes');
      if (ribbonLayers.length === 0) return;

      const anim = animStateRef.current;
      if (anim.status === 'stopped') {
        ribbonElapsedRef.current = 0;
      } else if (advanceClock && anim.status === 'playing' && prevFrameMs !== null) {
        const dtSec = Math.min(0.1, Math.max(0, (now - prevFrameMs) / 1000));
        ribbonElapsedRef.current += dtSec;
      }
      prevFrameMs = now;

      const px = mouseReactiveRef.current ? mouseOffsetRef.current.x * 0.004 : 0;
      const py = mouseReactiveRef.current ? mouseOffsetRef.current.y * 0.004 : 0;

      for (const layer of ribbonLayers) {
        const canvas = ribbonCanvasMapRef.current.get(layer.id);
        if (!canvas) continue;
        const w = Math.max(1, Math.round(canvas.clientWidth || 640));
        const h = Math.max(1, Math.round(canvas.clientHeight || 400));
        if (canvas.width !== w || canvas.height !== h) {
          canvas.width = w;
          canvas.height = h;
        }
        const ctx = canvas.getContext('2d');
        if (!ctx) continue;

        renderRibbonFieldToContext(ctx, w, h, {
          stops: layer.stops,
          angle: layer.settings.angle ?? BG_01_PARAMS.angle,
          centerX: layer.settings.posX ?? 50,
          centerY: layer.settings.posY ?? 50,
          softness: layer.settings.softness ?? BG_01_PARAMS.softness,
          wave: layer.settings.wave ?? BG_01_PARAMS.wave,
          elapsedSec: ribbonElapsedRef.current,
          speed: anim.speed,
          motionAmount: anim.intensity,
          motionReverse: Boolean(anim.reverse),
          baseWaveClock: RIBBON_INITIAL_WAVE_CLOCK,
          grain: 0, // Stage SVG grain overlay keeps noise razor-sharp at native DPI
          seed: layer.settings.seed ?? BG_01_PARAMS.seed,
          backdrop: layer.settings.backdrop ?? BG_01_PARAMS.backdrop,
          scratchCanvas: ribbonScratchRef.current,
          maxRenderDim: 560,
          parallaxX: px,
          parallaxY: py,
        });
      }
    };

    const tick = (now: number) => {
      if (now - lastPaintMs >= 24) {
        lastPaintMs = now;
        drawAllRibbons(now, true);
      }
      if (hasVisibleRibbon && animStateRef.current.status === 'playing') {
        rafId = window.requestAnimationFrame(tick);
      }
    };

    drawAllRibbons(performance.now(), false);
    if (animState.status === 'playing') {
      rafId = window.requestAnimationFrame(tick);
    }

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, [
    open,
    hasVisibleRibbon,
    layers,
    shape,
    animState.status,
    animState.speed,
    animState.intensity,
    animState.reverse,
    mouseReactive,
    mouseOffset.x,
    mouseOffset.y,
  ]);

  // Helper to update a specific layer cleanly
  const updateLayer = useCallback(
    (id: string, updater: (layer: ChromaLayer) => ChromaLayer, record = false) => {
      setLayers((prev) => {
        const next = prev.map((l) => (l.id === id ? updater(l) : l));
        if (record) commitHistory(next, activeLayerId);
        return next;
      });
    },
    [activeLayerId, commitHistory]
  );

  // Layer Actions
  const handleAddLayer = useCallback(() => {
    const h = Math.random();
    const [r1, g1, b1] = hsvToRgb(h, 0.78, 0.94);
    const [r2, g2, b2] = hsvToRgb((h + 0.16) % 1, 0.72, 0.9);
    const newLayer = createDefaultChromaLayer({
      name: `Layer ${layersRef.current.length + 1}`,
      type: 'radial',
      blendMode: 'screen',
      stops: [
        { r: r1, g: g1, b: b1, a: 0.9, pos: 0 },
        { r: r2, g: g2, b: b2, a: 0, pos: 100 },
      ],
    });
    const next = [newLayer, ...layersRef.current];
    setLayers(next);
    setActiveLayerId(newLayer.id);
    commitHistory(next, newLayer.id);
    onToast('Added gradient layer', 'success');
  }, [commitHistory, onToast]);

  const handleDeleteLayer = useCallback(
    (id: string) => {
      if (layersRef.current.length <= 1) {
        onToast('At least one layer is required', 'info');
        return;
      }
      const next = layersRef.current.filter((l) => l.id !== id);
      const nextActive = id === activeLayerId ? next[0].id : activeLayerId;
      setLayers(next);
      setActiveLayerId(nextActive);
      commitHistory(next, nextActive);
    },
    [activeLayerId, commitHistory, onToast]
  );

  const handleMoveLayer = useCallback(
    (index: number, dir: -1 | 1) => {
      const target = index + dir;
      if (target < 0 || target >= layersRef.current.length) return;
      const next = cloneLayers(layersRef.current);
      const [moved] = next.splice(index, 1);
      next.splice(target, 0, moved);
      setLayers(next);
      commitHistory(next, activeLayerId);
    },
    [activeLayerId, commitHistory]
  );

  const handleDuplicateLayer = useCallback(
    (layer: ChromaLayer, index: number) => {
      const cloned: ChromaLayer = {
        ...layer,
        id: createChromaId(),
        name: `${layer.name} Copy`,
        stops: layer.stops.map((s) => ({ ...s })),
        settings: {
          ...layer.settings,
          meshPoints: layer.settings.meshPoints
            ? layer.settings.meshPoints.map((pt) => ({ ...pt }))
            : ensureMeshPoints(layer.settings.meshCols, layer.settings.meshRows),
          blobs: layer.settings.blobs.map((b) => ({ ...b })),
        },
      };
      const next = cloneLayers(layersRef.current);
      next.splice(index, 0, cloned);
      setLayers(next);
      setActiveLayerId(cloned.id);
      commitHistory(next, cloned.id);
      onToast(`Duplicated "${layer.name}"`, 'success');
    },
    [commitHistory, onToast]
  );

  const handleLoadFromSelection = useCallback(() => {
    if (!selectionGradient) return;
    const startRgb = hexToRgb(selectionGradient.start || selectionGradient.fill || '#007AFF') || [0, 122, 255];
    const endRgb = hexToRgb(selectionGradient.end || '#5856D6') || [88, 86, 214];
    const synced = createDefaultChromaLayer({
      name: selectionName ? `${selectionName} Fill` : 'Selection Gradient',
      type: 'linear',
      stops: [
        { r: startRgb[0], g: startRgb[1], b: startRgb[2], a: 1, pos: 0 },
        { r: endRgb[0], g: endRgb[1], b: endRgb[2], a: 1, pos: 100 },
      ],
      settings: {
        ...createDefaultChromaLayer().settings,
        angle: selectionGradient.angle ?? 135,
      },
    });
    const next = [synced];
    setLayers(next);
    setActiveLayerId(synced.id);
    commitHistory(next, synced.id);
    onToast(`Loaded colors from ${selectionName || 'selection'}`, 'success');
  }, [commitHistory, onToast, selectionGradient, selectionName]);

  const handleSetEngine = useCallback(
    (id: string, type: ChromaEngineType) => {
      const next = layersRef.current.map((l) => {
        if (l.id !== id) return l;
        let nextStops = l.stops.map((s) => ({ ...s }));
        let nextBlobs = l.settings.blobs.map((b) => ({ ...b }));
        let nextMeshPoints = l.settings.meshPoints
          ? l.settings.meshPoints.map((pt) => ({ ...pt }))
          : ensureMeshPoints(l.settings.meshCols || 3, l.settings.meshRows || 3);
        let extraSettings: Partial<typeof l.settings> = {};
        if (type === 'mesh') {
          const cols = l.settings.meshCols || 3;
          const rows = l.settings.meshRows || 3;
          const total = Math.max(4, cols * rows);
          while (nextStops.length < total) {
            const base = nextStops[nextStops.length % Math.max(1, l.stops.length)] || {
              r: 0,
              g: 122,
              b: 255,
              a: 1,
              pos: 50,
            };
            const [h, s, v] = rgbToHsv(base.r, base.g, base.b);
            const [r, g, b] = hsvToRgb((h + nextStops.length * 0.11) % 1, Math.max(0.55, s), Math.max(0.75, v));
            nextStops.push({ r, g, b, a: 1, pos: Math.round((nextStops.length / (total - 1)) * 100) });
          }
          nextStops = nextStops.slice(0, total);
          nextMeshPoints = ensureMeshPoints(cols, rows, l.settings.meshPoints);
        } else if (type === 'blob' || type === 'liquid') {
          if (nextBlobs.length < 2) {
            nextBlobs = [
              { x: 35, y: 35, width: 45, height: 45, feather: 100, opacity: 1 },
              { x: 65, y: 65, width: 55, height: 55, feather: 100, opacity: 1 },
            ];
          }
          while (nextStops.length < nextBlobs.length) {
            const [r, g, b] = hsvToRgb(Math.random(), 0.75, 0.92);
            nextStops.push({ r, g, b, a: 1, pos: 50 });
          }
        } else if (type === 'aurora') {
          if (nextStops.length < 3 && nextStops.length >= 1) {
            const base = nextStops[0];
            const [h, s, v] = rgbToHsv(base.r, base.g, base.b);
            const [mr, mg, mb] = hsvToRgb((h + 0.16) % 1, Math.max(0.72, s), Math.max(0.88, v));
            nextStops.splice(1, 0, { r: mr, g: mg, b: mb, a: 1, pos: 50 });
          }
          extraSettings = {
            waves: Math.max(4, l.settings.waves || 5),
            brightness: Math.max(76, l.settings.brightness || 84),
            softness: l.settings.softness === 24 ? 46 : l.settings.softness ?? 46,
            distortion: l.settings.distortion === 28 ? 58 : l.settings.distortion ?? 58,
          };
        }
        return {
          ...l,
          type,
          stops: nextStops,
          settings: {
            ...l.settings,
            ...extraSettings,
            meshPoints: nextMeshPoints,
            blobs: nextBlobs,
            activeStopIdx: Math.min(l.settings.activeStopIdx, nextStops.length - 1),
            activeBlobIdx: Math.min(l.settings.activeBlobIdx, nextBlobs.length - 1),
          },
        };
      });
      setLayers(next);
      commitHistory(next, activeLayerId);
    },
    [activeLayerId, commitHistory]
  );

  const handleRandomize = useCallback(() => {
    const h = Math.random();
    const [r1, g1, b1] = hsvToRgb(h, 0.8, 0.95);
    const [r2, g2, b2] = hsvToRgb((h + 0.18) % 1, 0.75, 0.92);
    const [r3, g3, b3] = hsvToRgb((h + 0.45) % 1, 0.78, 0.96);
    const l1 = createDefaultChromaLayer({
      name: 'Base Gradient',
      type: 'linear',
      stops: [
        { r: r1, g: g1, b: b1, a: 1, pos: 0 },
        { r: r2, g: g2, b: b2, a: 1, pos: 100 },
      ],
      settings: {
        ...createDefaultChromaLayer().settings,
        angle: Math.floor(Math.random() * 360),
      },
    });
    const l2 = createDefaultChromaLayer({
      name: 'Ambient Glow',
      type: 'blob',
      blendMode: 'screen',
      stops: [
        { r: r3, g: g3, b: b3, a: 0.9, pos: 0 },
        { r: r1, g: g1, b: b1, a: 0.85, pos: 100 },
      ],
      settings: {
        ...createDefaultChromaLayer().settings,
        blobs: [
          {
            x: Math.round(25 + Math.random() * 45),
            y: Math.round(25 + Math.random() * 45),
            width: 58,
            height: 58,
            feather: 100,
            opacity: 1,
          },
          {
            x: Math.round(35 + Math.random() * 45),
            y: Math.round(35 + Math.random() * 45),
            width: 50,
            height: 50,
            feather: 100,
            opacity: 0.9,
          },
        ],
      },
    });
    const next = [l2, l1];
    setLayers(next);
    setActiveLayerId(l2.id);
    commitHistory(next, l2.id);
    onToast('Randomized multi-layer mix', 'success');
  }, [commitHistory, onToast]);

  const handleApplyPreset = useCallback(
    (preset: ChromaPreset) => {
      const next = buildPresetLayers(preset);
      const nextPostFx: ChromaPostFx = preset.postFx ?? 'none';
      const nextFxIntensity = preset.fxIntensity ?? fxIntensity;
      const nextAnim: ChromaAnimState = preset.animState
        ? {
            status: preset.animState.status ?? 'playing',
            style: preset.animState.style ?? 'drift',
            speed: preset.animState.speed ?? 55,
            intensity: preset.animState.intensity ?? 50,
            reverse: preset.animState.reverse ?? false,
          }
        : {
            ...animStateRef.current,
            speed: animStateRef.current.speed === 100 && animStateRef.current.intensity === 0 ? 55 : animStateRef.current.speed,
            intensity: animStateRef.current.intensity === 0 ? 50 : animStateRef.current.intensity,
          };
      if (preset.type === 'stripes') {
        ribbonElapsedRef.current = 0;
      }
      setLayers(next);
      setActiveLayerId(next[0].id);
      setPostFx(nextPostFx);
      if (preset.fxIntensity !== undefined) setFxIntensity(nextFxIntensity);
      setAnimState(nextAnim);
      commitHistory(next, next[0].id, {
        postFx: nextPostFx,
        fxIntensity: nextFxIntensity,
        animState: nextAnim,
      });
      onToast(`Loaded ${preset.name}`, 'success');
    },
    [commitHistory, fxIntensity, onToast]
  );

  const handlePromptGenerate = useCallback(() => {
    if (!promptText.trim()) return;
    const preset = generatePromptPalette(promptText);
    handleApplyPreset(preset);
  }, [handleApplyPreset, promptText]);

  const handleExtractImage = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        const img = new window.Image();
        img.onload = () => {
          const c = document.createElement('canvas');
          const ctx = c.getContext('2d');
          if (!ctx) return;
          c.width = 48;
          c.height = 48;
          ctx.drawImage(img, 0, 0, 48, 48);
          const data = ctx.getImageData(0, 0, 48, 48).data;
          const counts = new Map<string, number>();
          for (let i = 0; i < data.length; i += 4) {
            if (data[i + 3] < 120) continue;
            const qr = Math.round(data[i] / 32) * 32;
            const qg = Math.round(data[i + 1] / 32) * 32;
            const qb = Math.round(data[i + 2] / 32) * 32;
            const key = `${clampNum(qr, 0, 255)},${clampNum(qg, 0, 255)},${clampNum(qb, 0, 255)}`;
            counts.set(key, (counts.get(key) || 0) + 1);
          }
          const top = [...counts.entries()]
            .sort((a, b) => b[1] - a[1])
            .slice(0, 4)
            .map(([k]) => {
              const [r, g, b] = k.split(',').map(Number);
              return `#${rgbToHex(r, g, b)}`;
            });
          if (top.length >= 2) {
            handleApplyPreset({ name: 'Image Palette', colors: top, type: 'mesh' });
          } else {
            onToast('Could not extract distinct colors from image', 'error');
          }
        };
        img.src = reader.result as string;
      };
      reader.readAsDataURL(file);
      e.target.value = '';
    },
    [handleApplyPreset, onToast]
  );

  const handleAutoHarmony = useCallback(
    (modeOverride?: ChromaHarmonyMode) => {
      if (!activeLayer) return;
      const base = activeLayer.stops[activeLayer.settings.activeStopIdx] || activeLayer.stops[0];
      if (!base) return;
      const chosenMode = modeOverride ?? harmonyMode;
      const harmonyStops = generateHarmonyStops(base, chosenMode);
      const next = layersRef.current.map((l) => {
        if (l.id !== activeLayer.id) return l;
        if (l.type === 'mesh') {
          const total = Math.max(4, (l.settings.meshCols || 3) * (l.settings.meshRows || 3));
          const meshStops = Array.from({ length: total }, (_, idx) => {
            const src = harmonyStops[idx % harmonyStops.length];
            return { ...src, pos: Math.round((idx / (total - 1)) * 100) };
          });
          return { ...l, stops: meshStops, settings: { ...l.settings, activeStopIdx: 0 } };
        }
        return { ...l, stops: harmonyStops, settings: { ...l.settings, activeStopIdx: 0 } };
      });
      setLayers(next);
      commitHistory(next, activeLayer.id);
      onToast(`Applied ${chosenMode} harmony palette`, 'success');
    },
    [activeLayer, commitHistory, harmonyMode, onToast]
  );

  const handleReverseStops = useCallback(() => {
    if (!activeLayer) return;
    const next = layersRef.current.map((l) =>
      l.id === activeLayer.id ? { ...l, stops: reverseChromaStops(l.stops) } : l
    );
    setLayers(next);
    commitHistory(next, activeLayer.id);
    onToast('Reversed gradient stops', 'info');
  }, [activeLayer, commitHistory, onToast]);

  const handleDistributeStops = useCallback(() => {
    if (!activeLayer) return;
    const next = layersRef.current.map((l) =>
      l.id === activeLayer.id ? { ...l, stops: distributeChromaStopsEvenly(l.stops) } : l
    );
    setLayers(next);
    commitHistory(next, activeLayer.id);
    onToast('Distributed color stops evenly', 'info');
  }, [activeLayer, commitHistory, onToast]);

  const handleAddInterpolatedStop = useCallback(() => {
    if (!activeLayer || activeLayer.type === 'mesh') return;
    const cur = activeLayer.stops[activeLayer.settings.activeStopIdx] || activeLayer.stops[0];
    const targetPos = cur ? clampNum((cur.pos + 25) % 100, 5, 95) : 50;
    const newStop = interpolateStopAtPosition(activeLayer.stops, targetPos);
    const next = layersRef.current.map((l) =>
      l.id === activeLayer.id
        ? {
            ...l,
            stops: [...l.stops, newStop],
            settings: { ...l.settings, activeStopIdx: l.stops.length },
          }
        : l
    );
    setLayers(next);
    commitHistory(next, activeLayer.id);
  }, [activeLayer, commitHistory]);

  const handleDeleteActiveStop = useCallback(() => {
    if (!activeLayer) return;
    if (activeLayer.type === 'mesh') {
      onToast('Adjust Mesh Grid columns & rows to change mesh points', 'info');
      return;
    }
    if (activeLayer.stops.length <= 2) {
      onToast('At least 2 color stops are required', 'info');
      return;
    }
    const idx = activeLayer.settings.activeStopIdx;
    const next = layersRef.current.map((l) => {
      if (l.id !== activeLayer.id) return l;
      const stops = l.stops.filter((_, i) => i !== idx);
      return {
        ...l,
        stops,
        settings: { ...l.settings, activeStopIdx: Math.max(0, idx - 1) },
      };
    });
    setLayers(next);
    commitHistory(next, activeLayer.id);
  }, [activeLayer, commitHistory, onToast]);

  // Active stop & HSV values
  const activeStop: ChromaStop = useMemo(() => {
    if (!activeLayer || !activeLayer.stops.length) {
      return { r: 0, g: 122, b: 255, a: 1, pos: 0 };
    }
    const idx =
      activeLayer.type === 'blob' || activeLayer.type === 'liquid'
        ? activeLayer.settings.activeBlobIdx
        : activeLayer.settings.activeStopIdx;
    return activeLayer.stops[clampNum(idx, 0, activeLayer.stops.length - 1)] || activeLayer.stops[0];
  }, [activeLayer]);

  const activeStopIndex = useMemo(() => {
    if (!activeLayer) return 0;
    const raw =
      activeLayer.type === 'blob' || activeLayer.type === 'liquid'
        ? activeLayer.settings.activeBlobIdx
        : activeLayer.settings.activeStopIdx;
    return clampNum(raw, 0, Math.max(0, activeLayer.stops.length - 1));
  }, [activeLayer]);

  const [activeHue, activeSat, activeVal] = useMemo(
    () => rgbToHsv(activeStop.r, activeStop.g, activeStop.b),
    [activeStop.r, activeStop.g, activeStop.b]
  );

  // Persist hue smoothly even when saturation/value drops to 0
  const [lastPickedHue, setLastPickedHue] = useState<number>(activeHue);
  const displayHue = activeSat > 0.01 && activeVal > 0.01 ? activeHue : lastPickedHue;

  const updateActiveStop = useCallback(
    (patch: Partial<ChromaStop>, record = false) => {
      if (!activeLayer) return;
      const targetIdx =
        activeLayer.type === 'blob' || activeLayer.type === 'liquid'
          ? activeLayer.settings.activeBlobIdx
          : activeLayer.settings.activeStopIdx;
      updateLayer(
        activeLayer.id,
        (l) => ({
          ...l,
          stops: l.stops.map((s, i) => (i === targetIdx ? { ...s, ...patch } : s)),
        }),
        record
      );
    },
    [activeLayer, updateLayer]
  );

  // WCAG Contrast calculation for Text Mask mode
  const contrastInfo = useMemo(() => {
    const bg: [number, number, number] = isDark ? [13, 17, 23] : [245, 245, 247];
    const ratio = computeContrastRatio([activeStop.r, activeStop.g, activeStop.b], bg);
    const badge = ratio >= 7 ? 'AAA' : ratio >= 4.5 ? 'AA' : 'Fail';
    return { ratio, badge, bg };
  }, [activeStop.r, activeStop.g, activeStop.b, isDark]);

  const handleAutoFixContrast = useCallback(() => {
    if (!activeLayer) return;
    const next = layersRef.current.map((l) =>
      l.id === activeLayer.id
        ? { ...l, stops: l.stops.map((s) => autoFixStopContrast(s, contrastInfo.bg, 4.5)) }
        : l
    );
    setLayers(next);
    commitHistory(next, activeLayer.id);
    onToast('Contrast optimized for WCAG AA', 'success');
  }, [activeLayer, commitHistory, contrastInfo.bg, onToast]);

  // Save / Load / Delete Workspaces
  const handleSaveWorkspace = useCallback(() => {
    const name = workspaceNameInput.trim() || `Chroma ${Object.keys(savedWorkspaces).length + 1}`;
    const snap: ChromaWorkspaceSnapshot = {
      layers: cloneLayers(layersRef.current),
      activeLayerId,
      postFx,
      fxIntensity,
      animState: { ...animStateRef.current },
      shape,
    };
    const next = { ...savedWorkspaces, [name]: snap };
    setSavedWorkspaces(next);
    setWorkspaceNameInput('');
    try {
      localStorage.setItem(CHROMA_WORKSPACES_KEY, JSON.stringify(next));
    } catch {
      // ignore quota error
    }
    onToast(`Saved workspace "${name}"`, 'success');
  }, [activeLayerId, fxIntensity, onToast, postFx, savedWorkspaces, shape, workspaceNameInput]);

  const handleDeleteWorkspace = useCallback(
    (name: string) => {
      const next = { ...savedWorkspaces };
      delete next[name];
      setSavedWorkspaces(next);
      try {
        localStorage.setItem(CHROMA_WORKSPACES_KEY, JSON.stringify(next));
      } catch {
        // ignore
      }
      onToast(`Removed workspace "${name}"`, 'info');
    },
    [onToast, savedWorkspaces]
  );

  const handleDuplicateWorkspace = useCallback(
    (name: string, snap: ChromaWorkspaceSnapshot) => {
      const copyName = `${name} Copy`;
      const next = {
        ...savedWorkspaces,
        [copyName]: {
          ...snap,
          layers: cloneLayers(snap.layers),
        },
      };
      setSavedWorkspaces(next);
      try {
        localStorage.setItem(CHROMA_WORKSPACES_KEY, JSON.stringify(next));
      } catch {
        // ignore
      }
      onToast(`Duplicated "${name}"`, 'success');
    },
    [onToast, savedWorkspaces]
  );

  const handleExportWorkspaceJson = useCallback(
    (name: string, targetLayers: ChromaLayer[], targetShape: ChromaShape) => {
      const json = serializeChromaWorkJson(name, targetLayers, targetShape);
      const blob = new Blob([json], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.download = `${name.toLowerCase().replace(/[^a-z0-9]+/g, '-') || 'chroma-work'}.json`;
      a.href = url;
      a.click();
      URL.revokeObjectURL(url);
      onToast(`Exported "${name}.json"`, 'success');
    },
    [onToast]
  );

  const applyImportedJson = useCallback(
    (rawText: string, sourceLabel: string) => {
      const parsed = parseOscellionWorkJson(rawText);
      if (!parsed || !parsed.layers.length) {
        onToast('Invalid Oscellion or Chroma JSON format', 'error');
        return;
      }
      setLayers(parsed.layers);
      setActiveLayerId(parsed.layers[0].id);
      if (parsed.shape) setShape(parsed.shape);
      commitHistory(parsed.layers, parsed.layers[0].id, {
        shape: parsed.shape ?? shape,
      });
      setWorkspacesOpen(false);
      onToast(
        `Imported "${parsed.name || sourceLabel}" (${parsed.layers.length} layer${parsed.layers.length === 1 ? '' : 's'})`,
        'success'
      );
    },
    [commitHistory, onToast, shape]
  );

  const handleImportJsonFile = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        if (typeof reader.result === 'string') {
          applyImportedJson(reader.result, file.name.replace(/\.json$/i, ''));
        }
      };
      reader.readAsText(file);
      e.target.value = '';
    },
    [applyImportedJson]
  );

  const handlePasteJsonWork = useCallback(async () => {
    try {
      const text = await navigator.clipboard.readText();
      if (!text.trim()) {
        onToast('Clipboard is empty', 'info');
        return;
      }
      applyImportedJson(text, 'Pasted Work');
    } catch {
      onToast('Clipboard read blocked by browser permissions', 'error');
    }
  }, [applyImportedJson, onToast]);

  // Rasterize & Apply directly to NexGen Design OS Canvas
  const renderToDataUrl = useCallback(
    (width: number, height: number, format: 'png' | 'jpeg' = 'png'): string => {
      const c = document.createElement('canvas');
      renderChromaCompositionToCanvas(c, layersRef.current, {
        width,
        height,
        isDark,
        postFx,
        fxIntensity,
        auroraTime: auroraTimeRef.current,
        ribbonElapsedSec: ribbonElapsedRef.current,
        animStyle: animStateRef.current.style,
        animSpeed: animStateRef.current.speed,
        motionIntensity: animStateRef.current.intensity,
        motionReverse: Boolean(animStateRef.current.reverse),
      });
      return c.toDataURL(format === 'jpeg' ? 'image/jpeg' : 'image/png', 0.95);
    },
    [fxIntensity, isDark, postFx]
  );

  const handleApplyToDesignCanvas = useCallback(
    (mode: 'layer' | 'selection' | 'artboard') => {
      const targetDims =
        mode === 'selection' && selectionSize
          ? computeTargetRenderDimensions(selectionSize.width, selectionSize.height, 1200)
          : mode === 'artboard' && activeFrameSize
          ? computeTargetRenderDimensions(activeFrameSize.width, activeFrameSize.height, 1200)
          : { width: 1080, height: 720 };
      const dataUrl = renderToDataUrl(targetDims.width, targetDims.height, 'png');
      if (!dataUrl) {
        onToast('Could not render Chroma artwork', 'error');
        return;
      }
      const label = activeLayer?.name || 'Chroma Gradient';
      const visibleLayers = layersRef.current.filter((l) => l.visible);
      const top = activeLayer || visibleLayers[0] || layersRef.current[0];
      const sortedStops = top ? [...top.stops].sort((a, b) => a.pos - b.pos) : [];
      const firstStop = sortedStops[0];
      const lastStop = sortedStops[sortedStops.length - 1] || firstStop;
      const startHex = firstStop ? `#${rgbToHex(firstStop.r, firstStop.g, firstStop.b)}` : '#007AFF';
      const endHex = lastStop ? `#${rgbToHex(lastStop.r, lastStop.g, lastStop.b)}` : '#5856D6';
      const isSingleLinear =
        visibleLayers.length === 1 &&
        visibleLayers[0].type === 'linear' &&
        !visibleLayers[0].settings.repeat &&
        postFx === 'none' &&
        visibleLayers[0].stops.length === 2;

      onApplyToCanvas(dataUrl, label, mode, {
        gradientStart: startHex,
        gradientEnd: endHex,
        gradientAngle: top?.settings.angle ?? 135,
        isSingleLinear,
      });
      onClose();
    },
    [
      activeFrameSize,
      activeLayer,
      onApplyToCanvas,
      onClose,
      onToast,
      postFx,
      renderToDataUrl,
      selectionSize,
    ]
  );

  // Download PNG / JPG / SVG from Developer Handoff
  const handleDownloadRaster = useCallback(
    (fmt: 'png' | 'jpeg') => {
      const dataUrl = renderToDataUrl(1920, 1080, fmt);
      const a = document.createElement('a');
      a.download = `chroma-studio-${Date.now()}.${fmt === 'jpeg' ? 'jpg' : 'png'}`;
      a.href = dataUrl;
      a.click();
      onToast(`Exported ${fmt.toUpperCase()} (1920×1080)`, 'success');
    },
    [onToast, renderToDataUrl]
  );

  const handleDownloadSvg = useCallback(() => {
    const svg = generateChromaHandoffCode('svg', layersRef.current, animStateRef.current, isDark, {
      shape,
      textContent,
      postFx,
      fxIntensity,
    });
    const blob = new Blob([svg], { type: 'image/svg+xml' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.download = `chroma-studio-${Date.now()}.svg`;
    a.href = url;
    a.click();
    URL.revokeObjectURL(url);
    onToast('Exported pure SVG vector asset', 'success');
  }, [fxIntensity, isDark, onToast, postFx, shape, textContent]);

  const handleDownloadZipBundle = useCallback(() => {
    const curLayers = layersRef.current;
    const curAnim = animStateRef.current;
    const opts = { shape, textContent, postFx, fxIntensity };
    const pngDataUrl = renderToDataUrl(1920, 1080, 'png');
    const zipBlob = createZipBlob([
      { name: 'preview-1080p.png', data: dataUrlToUint8Array(pngDataUrl) },
      { name: 'gradient.svg', data: generateChromaHandoffCode('svg', curLayers, curAnim, isDark, opts) },
      { name: 'styles.css', data: generateChromaHandoffCode('css', curLayers, curAnim, isDark, opts) },
      { name: 'tailwind.config.js', data: generateChromaHandoffCode('tailwind', curLayers, curAnim, isDark, opts) },
      { name: 'ChromaBackground.swift', data: generateChromaHandoffCode('swiftui', curLayers, curAnim, isDark, opts) },
      { name: 'ChromaBackground.kt', data: generateChromaHandoffCode('compose', curLayers, curAnim, isDark, opts) },
      { name: 'workspace.json', data: serializeChromaWorkJson(activeLayer?.name || 'Chroma Studio', curLayers, shape) },
    ]);
    const url = URL.createObjectURL(zipBlob);
    const a = document.createElement('a');
    a.download = `oscellion-chroma-bundle-${Date.now()}.zip`;
    a.href = url;
    a.click();
    URL.revokeObjectURL(url);
    onToast('Exported 7-asset ZIP developer bundle', 'success');
  }, [activeLayer?.name, fxIntensity, isDark, onToast, postFx, renderToDataUrl, shape, textContent]);

  const handoffCode = useMemo(
    () =>
      generateChromaHandoffCode(handoffTab, layers, animState, isDark, {
        shape,
        textContent,
        postFx,
        fxIntensity,
      }),
    [handoffTab, layers, animState, isDark, shape, textContent, postFx, fxIntensity]
  );

  const [copiedQuickCss, setCopiedQuickCss] = useState(false);

  const handleCopyCode = useCallback(async () => {
    try {
      await navigator.clipboard.writeText(handoffCode);
      setCopiedCode(true);
      onToast('Copied code snippet to clipboard', 'success');
      window.setTimeout(() => setCopiedCode(false), 1600);
    } catch {
      onToast('Clipboard unavailable', 'error');
    }
  }, [handoffCode, onToast]);

  const handleQuickCopyCss = useCallback(async () => {
    const css = generateChromaHandoffCode('css', layersRef.current, animStateRef.current, isDark, {
      shape,
      textContent,
      postFx,
      fxIntensity,
    });
    try {
      await navigator.clipboard.writeText(css);
    } catch {
      // Fallback for headless clipboard permission constraints
    }
    setCopiedQuickCss(true);
    onToast('Copied CSS gradient to clipboard', 'success');
    window.setTimeout(() => setCopiedQuickCss(false), 1600);
  }, [fxIntensity, isDark, onToast, postFx, shape, textContent]);

  // Pinned Session Snapshots & Live A/B Split Compare
  const [pinnedSnapshots, setPinnedSnapshots] = useState<
    Array<{
      id: string;
      label: string;
      dataUrl: string;
      snapshot: ChromaWorkspaceSnapshot;
    }>
  >([]);
  const [abCompareActive, setAbCompareActive] = useState(false);
  const [abSplitPercent, setAbSplitPercent] = useState(50);

  const handlePinSnapshot = useCallback(() => {
    const dataUrl = renderToDataUrl(480, 300, 'png');
    if (!dataUrl) {
      onToast('Could not capture snapshot', 'error');
      return;
    }
    const snap: ChromaWorkspaceSnapshot = {
      layers: cloneLayers(layersRef.current),
      activeLayerId,
      shape,
      postFx,
      fxIntensity,
      animState: { ...animStateRef.current },
    };
    const topName = activeLayer?.name || layersRef.current[0]?.name || 'Snapshot';
    setPinnedSnapshots((prev) => {
      const nextNum = prev.length + 1;
      const item = {
        id: createChromaId(),
        label: `#${nextNum} ${topName}`,
        dataUrl,
        snapshot: snap,
      };
      return [item, ...prev].slice(0, 6);
    });
    onToast(`Pinned snapshot "${topName}" for A/B compare`, 'success');
  }, [activeLayer?.name, activeLayerId, fxIntensity, onToast, postFx, renderToDataUrl, shape]);

  const handleResetStageHandles = useCallback(() => {
    if (!activeLayer) return;
    updateLayer(
      activeLayer.id,
      (l) => ({
        ...l,
        settings: {
          ...l.settings,
          posX: 50,
          posY: 50,
          angle: l.type === 'stripes' ? 32 : 135,
          meshPoints: ensureMeshPoints(l.settings.meshCols || 3, l.settings.meshRows || 3),
        },
      }),
      true
    );
    onToast('Reset stage handles to center', 'info');
  }, [activeLayer, onToast, updateLayer]);

  // Dedicated Chroma Studio Keyboard Shortcuts
  useEffect(() => {
    if (!open) return;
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

      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        if (handoffOpen) {
          setHandoffOpen(false);
        } else if (workspacesOpen) {
          setWorkspacesOpen(false);
        } else {
          onClose();
        }
        return;
      }

      if (mod && e.key === 'Enter') {
        e.preventDefault();
        e.stopPropagation();
        handleApplyToDesignCanvas('layer');
        return;
      }

      if (isTyping) return;

      if (e.key === '?' || (mod && e.key === '/')) {
        e.preventDefault();
        e.stopPropagation();
        onOpenShortcuts();
        return;
      }

      if (mod) {
        const k = e.key.toLowerCase();
        if (k === 'z') {
          e.preventDefault();
          e.stopPropagation();
          if (e.shiftKey) handleRedo();
          else handleUndo();
          return;
        }
        if (k === 'y') {
          e.preventDefault();
          e.stopPropagation();
          handleRedo();
          return;
        }
        return;
      }

      const k = e.key.toLowerCase();
      if (e.code === 'Space') {
        e.preventDefault();
        setAnimState((prev) => ({
          ...prev,
          status: prev.status === 'playing' ? 'paused' : 'playing',
        }));
      } else if (k === 'n') {
        e.preventDefault();
        handleAddLayer();
      } else if (k === 'r') {
        e.preventDefault();
        handleRandomize();
      } else if (k === 'h') {
        e.preventDefault();
        handleAutoHarmony();
      } else if (k === 'e') {
        e.preventDefault();
        setHandoffOpen((prev) => !prev);
      } else if (k === '1') {
        setShape('rounded');
      } else if (k === '2') {
        setShape('circle');
      } else if (k === '3') {
        setShape('full');
      } else if (k === '4') {
        setShape('text');
      } else if (e.key === 'Backspace' || e.key === 'Delete') {
        e.preventDefault();
        handleDeleteActiveStop();
      }
    };

    window.addEventListener('keydown', onKeyDown, true);
    return () => window.removeEventListener('keydown', onKeyDown, true);
  }, [
    open,
    handoffOpen,
    workspacesOpen,
    onClose,
    onOpenShortcuts,
    handleApplyToDesignCanvas,
    handleUndo,
    handleRedo,
    handleAddLayer,
    handleRandomize,
    handleAutoHarmony,
    handleDeleteActiveStop,
  ]);

  // Pointer & Touch Drag Handlers for HSV Picker, Hue, Alpha, Stop Track, and Stage Handles
  const startPointerDrag = (onMove: (clientX: number, clientY: number) => void, onEnd?: () => void) => {
    const move = (ev: MouseEvent) => onMove(ev.clientX, ev.clientY);
    const touchMove = (ev: TouchEvent) => {
      const t = ev.touches[0];
      if (t) onMove(t.clientX, t.clientY);
    };
    const up = () => {
      window.removeEventListener('mousemove', move);
      window.removeEventListener('mouseup', up);
      window.removeEventListener('touchmove', touchMove);
      window.removeEventListener('touchend', up);
      window.removeEventListener('touchcancel', up);
      onEnd?.();
    };
    window.addEventListener('mousemove', move);
    window.addEventListener('mouseup', up);
    window.addEventListener('touchmove', touchMove, { passive: true });
    window.addEventListener('touchend', up);
    window.addEventListener('touchcancel', up);
  };

  const handleSvPointer = (clientX: number, clientY: number) => {
    const box = svBoxRef.current;
    if (!box) return;
    const rect = box.getBoundingClientRect();
    const s = clampNum((clientX - rect.left) / rect.width, 0, 1);
    const v = clampNum(1 - (clientY - rect.top) / rect.height, 0, 1);
    const [r, g, b] = hsvToRgb(displayHue, s, v);
    updateActiveStop({ r, g, b });
  };

  const handleHuePointer = (clientX: number) => {
    const track = hueTrackRef.current;
    if (!track) return;
    const rect = track.getBoundingClientRect();
    const h = clampNum((clientX - rect.left) / rect.width, 0, 1);
    setLastPickedHue(h);
    const [r, g, b] = hsvToRgb(h, Math.max(activeSat, 0.05), Math.max(activeVal, 0.1));
    updateActiveStop({ r, g, b });
  };

  const handleAlphaPointer = (clientX: number) => {
    const track = alphaTrackRef.current;
    if (!track) return;
    const rect = track.getBoundingClientRect();
    const a = Number(clampNum((clientX - rect.left) / rect.width, 0, 1).toFixed(2));
    updateActiveStop({ a });
  };

  const handleStageHandleDrag = (
    clientX: number,
    clientY: number,
    mode: 'center' | 'blob' | 'mesh' | 'angle',
    nodeIndex?: number
  ) => {
    if (!activeLayer || !stageRef.current) return;
    const layerId = activeLayer.id;
    if (mode === 'blob' && nodeIndex !== undefined) {
      updateLayer(layerId, (l) => ({
        ...l,
        settings: { ...l.settings, activeBlobIdx: nodeIndex, activeStopIdx: nodeIndex },
      }));
    } else if (mode === 'mesh' && nodeIndex !== undefined) {
      updateLayer(layerId, (l) => ({
        ...l,
        settings: { ...l.settings, activeStopIdx: nodeIndex },
      }));
    }
    const moveTo = (cx: number, cy: number) => {
      const stage = stageRef.current;
      if (!stage) return;
      const rect = stage.getBoundingClientRect();
      const px = Math.round(clampNum(((cx - rect.left) / rect.width) * 100, 0, 100));
      const py = Math.round(clampNum(((cy - rect.top) / rect.height) * 100, 0, 100));
      updateLayer(layerId, (l) => {
        if (mode === 'center') {
          return { ...l, settings: { ...l.settings, posX: px, posY: py } };
        }
        if (mode === 'angle') {
          const pivotX = l.type === 'aurora' ? (l.settings.posX ?? 50) / 100 : 0.5;
          const pivotY = l.type === 'aurora' ? (l.settings.posY ?? 50) / 100 : 0.5;
          const dx = cx - (rect.left + rect.width * pivotX);
          const dy = cy - (rect.top + rect.height * pivotY);
          const deg = Math.round(((Math.atan2(dy, dx) * 180) / Math.PI + 90 + 360) % 360);
          return { ...l, settings: { ...l.settings, angle: deg } };
        }
        if (mode === 'mesh' && nodeIndex !== undefined) {
          const pts = ensureMeshPoints(
            l.settings.meshCols,
            l.settings.meshRows,
            l.settings.meshPoints
          );
          const nextPts = pts.map((pt, i) => (i === nodeIndex ? { x: px, y: py } : pt));
          return { ...l, settings: { ...l.settings, meshPoints: nextPts } };
        }
        return {
          ...l,
          settings: {
            ...l.settings,
            blobs: l.settings.blobs.map((b, i) => (i === nodeIndex ? { ...b, x: px, y: py } : b)),
          },
        };
      });
    };
    moveTo(clientX, clientY);
    startPointerDrag(moveTo, () => commitHistory(layersRef.current, activeLayerId));
  };

  if (!open) return null;

  const animDurationSec = Math.max(1, Math.round(30 - (animState.speed / 100) * 28));
  const reversedLayers = [...layers].reverse();
  const textLayerCss = buildLayerCss(activeLayer || layers[0], true);
  const visionFilterStyle =
    visionSim === 'none' ? undefined : { filter: `url(#chroma-${visionSim})` };

  const activeBlob =
    activeLayer && (activeLayer.type === 'blob' || activeLayer.type === 'liquid')
      ? activeLayer.settings.blobs[activeLayer.settings.activeBlobIdx] ||
        activeLayer.settings.blobs[0]
      : null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Chroma Gradient Studio"
      data-testid="chroma-studio-modal"
      className="fixed inset-0 z-[70] flex items-center justify-center p-2 sm:p-4 bg-black/50 dark:bg-black/70"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      {/* Hidden SVG Filter Definitions (Liquid Metaball + Vision Simulators) */}
      <svg width="0" height="0" className="absolute pointer-events-none" aria-hidden="true">
        <defs>
          <filter id="chroma-liquid-filter">
            <feGaussianBlur in="SourceGraphic" stdDeviation="10" result="blur" />
            <feColorMatrix
              in="blur"
              mode="matrix"
              values="1 0 0 0 0  0 1 0 0 0  0 0 1 0 0  0 0 0 18 -7"
              result="liquid"
            />
            <feBlend in="SourceGraphic" in2="liquid" />
          </filter>
          <filter id="chroma-protanopia">
            <feColorMatrix
              type="matrix"
              values="0.567, 0.433, 0, 0, 0  0.558, 0.442, 0, 0, 0  0, 0.242, 0.758, 0, 0  0, 0, 0, 1, 0"
            />
          </filter>
          <filter id="chroma-deuteranopia">
            <feColorMatrix
              type="matrix"
              values="0.625, 0.375, 0, 0, 0  0.7, 0.3, 0, 0, 0  0, 0.3, 0.7, 0, 0  0, 0, 0, 1, 0"
            />
          </filter>
          <filter id="chroma-tritanopia">
            <feColorMatrix
              type="matrix"
              values="0.95, 0.05, 0, 0, 0  0, 0.433, 0.567, 0, 0  0, 0.475, 0.525, 0, 0  0, 0, 0, 1, 0"
            />
          </filter>
        </defs>
      </svg>

      {/* Hidden Image Extractor & Oscellion JSON Import Inputs */}
      <input
        ref={imageInputRef}
        type="file"
        accept="image/*"
        onChange={handleExtractImage}
        className="hidden"
      />
      <input
        ref={jsonFileInputRef}
        type="file"
        accept=".json,application/json"
        onChange={handleImportJsonFile}
        className="hidden"
      />

      {/* Main Chroma Studio Window */}
      <div className="w-full max-w-[1380px] h-[92vh] bg-white/96 dark:bg-[#1C1C1E]/96 border border-black/12 dark:border-white/14 shadow-[0_24px_70px_rgba(0,0,0,0.28)] rounded-2xl overflow-hidden flex flex-col text-[#1D1D1F] dark:text-[#F5F5F7]">
        {/* Top Header Toolbar */}
        <header className="bg-white/50 dark:bg-[#1C1C1E]/55 border-b border-black/[0.08] dark:border-white/[0.1] h-13 px-3 sm:px-4 flex items-center justify-between gap-2 shrink-0">
          {/* Brand + Shape Segmented Control */}
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="flex items-center gap-2 shrink-0">
              <div className="w-7 h-7 rounded-lg bg-[#007AFF] dark:bg-[#0A84FF] text-white flex items-center justify-center">
                <Palette className="w-4 h-4" />
              </div>
              <div className="leading-tight">
                <div className="text-[13px] font-semibold tracking-tight">Chroma Studio</div>
                <div className="hidden sm:block text-[10px] text-[#6E6E73] dark:text-[#98989D]">
                  8-Engine Gradient & Shader Lab
                </div>
              </div>
            </div>

            <div className="hidden md:flex items-center p-0.5 rounded-xl bg-black/[0.05] dark:bg-white/[0.08] ml-1">
              {SHAPE_OPTIONS.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setShape(opt.id)}
                  title={`${opt.label} Preview (${opt.keyHint})`}
                  className={`h-7 px-2.5 rounded-lg text-[11px] font-medium transition-colors ${
                    shape === opt.id
                      ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                      : 'text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>

          {/* Right Controls: Workspaces, History, Handoff, Canvas Bridge, Close */}
          <div className="flex items-center gap-1.5 shrink-0">
            {/* Saved Workspaces */}
            <div className="relative hidden sm:block" ref={workspacesRef}>
              <button
                type="button"
                onClick={() => setWorkspacesOpen((v) => !v)}
                className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.12] text-[11px] font-medium flex items-center gap-1.5 transition-colors"
                title="Saved Chroma Workspaces"
              >
                <FolderOpen className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                <span className="hidden xl:inline">Workspaces</span>
              </button>

              {workspacesOpen && (
                <div
                  data-testid="chroma-works-hub"
                  className="absolute right-0 top-10 w-80 mac-glass-menu rounded-2xl p-3 z-50 space-y-2.5 shadow-xl"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                      Oscellion Works Hub
                    </span>
                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        onClick={() => jsonFileInputRef.current?.click()}
                        title="Import Oscellion / Chroma JSON file"
                        className="h-6 px-1.5 rounded-md bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[10px] font-medium flex items-center gap-1 transition-colors"
                      >
                        <Upload className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF]" />
                        <span>Import</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => void handlePasteJsonWork()}
                        title="Paste Oscellion / Chroma JSON from clipboard"
                        className="h-6 px-1.5 rounded-md bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[10px] font-medium flex items-center gap-1 transition-colors"
                      >
                        <ClipboardPaste className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF]" />
                        <span>Paste</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => setWorkspaceViewMode((m) => (m === 'grid' ? 'list' : 'grid'))}
                        aria-label="Toggle Works View Mode"
                        title={workspaceViewMode === 'grid' ? 'Switch to List View' : 'Switch to Grid View'}
                        className="h-6 w-6 rounded-md bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] flex items-center justify-center transition-colors"
                      >
                        {workspaceViewMode === 'grid' ? (
                          <List className="w-3 h-3" />
                        ) : (
                          <LayoutGrid className="w-3 h-3" />
                        )}
                      </button>
                    </div>
                  </div>

                  {/* Save Current Work */}
                  <div className="flex gap-1.5">
                    <input
                      type="text"
                      value={workspaceNameInput}
                      onChange={(e) => setWorkspaceNameInput(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter') handleSaveWorkspace();
                      }}
                      placeholder="Save current work as…"
                      className="flex-1 min-w-0 h-7 px-2 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] border border-black/[0.08] dark:border-white/[0.12] text-[11px] focus:outline-none focus:border-[#007AFF]"
                    />
                    <button
                      type="button"
                      onClick={handleSaveWorkspace}
                      aria-label="Save Workspace"
                      className="h-7 px-2.5 rounded-lg bg-[#007AFF] text-white text-[11px] font-semibold flex items-center gap-1 hover:bg-[#0066D6]"
                    >
                      <Save className="w-3 h-3" /> Save
                    </button>
                  </div>

                  {/* Search Filter */}
                  <div className="relative">
                    <Search className="w-3 h-3 text-[#86868B] absolute left-2 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type="text"
                      value={workspaceSearch}
                      onChange={(e) => setWorkspaceSearch(e.target.value)}
                      placeholder="Search saved works…"
                      aria-label="Search saved works"
                      className="w-full h-7 pl-7 pr-2 rounded-lg bg-black/[0.04] dark:bg-white/[0.06] border border-black/[0.07] dark:border-white/[0.1] text-[11px] focus:outline-none focus:border-[#007AFF]"
                    />
                  </div>

                  <div className="max-h-56 studio-scroll pt-1 border-t border-black/[0.08] dark:border-white/[0.1]">
                    {(() => {
                      const q = workspaceSearch.trim().toLowerCase();
                      const entries = Object.entries(savedWorkspaces).filter(
                        ([name]) => !q || name.toLowerCase().includes(q)
                      );
                      if (entries.length === 0) {
                        return (
                          <div className="text-[11px] text-[#86868B] py-4 text-center">
                            {Object.keys(savedWorkspaces).length === 0
                              ? 'No saved works yet — save or import JSON'
                              : 'No matching works'}
                          </div>
                        );
                      }
                      if (workspaceViewMode === 'grid') {
                        return (
                          <div className="grid grid-cols-2 gap-2">
                            {entries.map(([name, snap]) => {
                              const thumbCss = snap.layers[0] ? buildLayerCss(snap.layers[0], true) : 'none';
                              return (
                                <div
                                  key={name}
                                  className="rounded-xl overflow-hidden border border-black/[0.08] dark:border-white/[0.12] bg-white/70 dark:bg-[#2C2C2E]/80"
                                >
                                  <button
                                    type="button"
                                    onClick={() => {
                                      restoreSnapshot(snap);
                                      setWorkspacesOpen(false);
                                      onToast(`Loaded "${name}"`, 'success');
                                    }}
                                    className="w-full text-left"
                                  >
                                    <div
                                      className="h-14 w-full relative"
                                      style={{
                                        backgroundColor: '#141418',
                                        backgroundImage: thumbCss !== 'none' ? thumbCss : undefined,
                                      }}
                                    >
                                      <span className="absolute bottom-1 right-1 px-1.5 py-0.5 rounded bg-black/55 text-white text-[9px] font-mono">
                                        {snap.layers.length} Lyr
                                      </span>
                                    </div>
                                    <div className="px-2 pt-1.5 pb-1 text-[11px] font-semibold truncate">
                                      {name}
                                    </div>
                                  </button>
                                  <div className="px-1.5 pb-1.5 flex items-center justify-end gap-0.5">
                                    <button
                                      type="button"
                                      onClick={() => handleDuplicateWorkspace(name, snap)}
                                      title={`Duplicate ${name}`}
                                      aria-label={`Duplicate ${name}`}
                                      className="p-1 rounded text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white"
                                    >
                                      <CopyPlus className="w-3 h-3" />
                                    </button>
                                    <button
                                      type="button"
                                      onClick={() => handleExportWorkspaceJson(name, snap.layers, snap.shape)}
                                      title={`Export ${name} JSON`}
                                      aria-label={`Export ${name} JSON`}
                                      className="p-1 rounded text-[#86868B] hover:text-[#007AFF]"
                                    >
                                      <FileJson className="w-3 h-3" />
                                    </button>
                                    <button
                                      type="button"
                                      onClick={() => handleDeleteWorkspace(name)}
                                      aria-label={`Delete workspace ${name}`}
                                      className="p-1 rounded text-[#86868B] hover:text-[#FF3B30]"
                                    >
                                      <Trash2 className="w-3 h-3" />
                                    </button>
                                  </div>
                                </div>
                              );
                            })}
                          </div>
                        );
                      }
                      return (
                        <div className="space-y-1">
                          {entries.map(([name, snap]) => {
                            const thumbCss = snap.layers[0] ? buildLayerCss(snap.layers[0], true) : 'none';
                            return (
                              <div
                                key={name}
                                className="flex items-center justify-between gap-1.5 px-1.5 py-1.5 rounded-lg hover:bg-black/[0.05] dark:hover:bg-white/[0.08]"
                              >
                                <button
                                  type="button"
                                  onClick={() => {
                                    restoreSnapshot(snap);
                                    setWorkspacesOpen(false);
                                    onToast(`Loaded "${name}"`, 'success');
                                  }}
                                  className="flex-1 min-w-0 flex items-center gap-2 text-left"
                                >
                                  <span
                                    className="w-7 h-7 rounded-md shrink-0 border border-black/10 dark:border-white/15"
                                    style={{
                                      backgroundColor: '#141418',
                                      backgroundImage: thumbCss !== 'none' ? thumbCss : undefined,
                                    }}
                                  />
                                  <span className="min-w-0 flex-1">
                                    <span className="block text-[11px] font-semibold truncate">{name}</span>
                                    <span className="block text-[9px] text-[#86868B]">
                                      {snap.layers.length} layer{snap.layers.length === 1 ? '' : 's'} · {snap.shape}
                                    </span>
                                  </span>
                                </button>
                                <div className="flex items-center gap-0.5 shrink-0">
                                  <button
                                    type="button"
                                    onClick={() => handleDuplicateWorkspace(name, snap)}
                                    title={`Duplicate ${name}`}
                                    aria-label={`Duplicate ${name}`}
                                    className="p-1 text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white"
                                  >
                                    <CopyPlus className="w-3 h-3" />
                                  </button>
                                  <button
                                    type="button"
                                    onClick={() => handleExportWorkspaceJson(name, snap.layers, snap.shape)}
                                    title={`Export ${name} JSON`}
                                    aria-label={`Export ${name} JSON`}
                                    className="p-1 text-[#86868B] hover:text-[#007AFF]"
                                  >
                                    <FileJson className="w-3 h-3" />
                                  </button>
                                  <button
                                    type="button"
                                    onClick={() => handleDeleteWorkspace(name)}
                                    aria-label={`Delete workspace ${name}`}
                                    className="p-1 text-[#86868B] hover:text-[#FF3B30]"
                                  >
                                    <Trash2 className="w-3 h-3" />
                                  </button>
                                </div>
                              </div>
                            );
                          })}
                        </div>
                      );
                    })()}
                  </div>
                </div>
              )}
            </div>

            {/* Undo / Redo */}
            <div className="hidden sm:flex items-center gap-0.5">
              <button
                type="button"
                onClick={handleUndo}
                disabled={!historyMeta.canUndo}
                aria-label="Undo Chroma Change"
                title="Undo (⌘Z)"
                className="h-8 w-8 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.1] disabled:opacity-30 transition-colors"
              >
                <Undo2 className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={handleRedo}
                disabled={!historyMeta.canRedo}
                aria-label="Redo Chroma Change"
                title="Redo (⇧⌘Z)"
                className="h-8 w-8 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.1] disabled:opacity-30 transition-colors"
              >
                <Redo2 className="w-3.5 h-3.5" />
              </button>
            </div>

            {/* Direct 1080p PNG Export */}
            <button
              type="button"
              onClick={() => handleDownloadRaster('png')}
              data-testid="chroma-export-png-btn"
              title="Download 1920×1080 High-Res PNG"
              className="hidden sm:flex h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[12px] font-medium items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <Download className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
              <span className="hidden xl:inline">Export PNG</span>
            </button>

            {/* Developer Handoff */}
            <button
              type="button"
              onClick={() => setHandoffOpen(true)}
              data-testid="chroma-handoff-btn"
              title="15-Platform Developer Handoff, ZIP & Raster Export (E)"
              className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[12px] font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <Code2 className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
              <span className="hidden md:inline">Handoff</span>
            </button>

            {/* NexGen Design Canvas Bridge Actions */}
            {hasSelection && (
              <button
                type="button"
                onClick={() => handleApplyToDesignCanvas('selection')}
                data-testid="chroma-apply-selection-btn"
                title={`Apply gradient fill to ${selectionName || 'selected layer'}`}
                className="hidden lg:flex h-8 px-2.5 rounded-lg bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF]/20 text-[12px] font-medium items-center gap-1.5 transition-colors whitespace-nowrap"
              >
                <span>Apply to Selection</span>
              </button>
            )}

            <button
              type="button"
              onClick={() => handleApplyToDesignCanvas('artboard')}
              data-testid="chroma-apply-frame-btn"
              title={`Set as background of ${activeFrameName || 'active screen frame'}`}
              className="hidden sm:flex h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[12px] font-medium items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <span>Set Frame BG</span>
            </button>

            <button
              type="button"
              onClick={() => handleApplyToDesignCanvas('layer')}
              data-testid="chroma-insert-layer-btn"
              title="Insert as Editable Canvas Layer (⌘↵)"
              className="h-8 px-3 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] dark:bg-[#0A84FF] dark:hover:bg-[#0071E3] text-white text-[12px] font-semibold flex items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Insert Layer</span>
            </button>

            <button
              type="button"
              onClick={onOpenShortcuts}
              aria-label="Chroma Keyboard Shortcuts"
              title="Keyboard Shortcuts (?)"
              className="hidden sm:flex h-8 w-8 rounded-lg items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.1] transition-colors"
            >
              <Keyboard className="w-4 h-4" />
            </button>

            <button
              type="button"
              onClick={onClose}
              aria-label="Close Chroma Studio"
              title="Close (Esc)"
              className="h-8 w-8 rounded-lg flex items-center justify-center text-[#6E6E73] dark:text-[#98989D] hover:bg-black/[0.06] dark:hover:bg-white/[0.1] hover:text-[#1D1D1F] dark:hover:text-white transition-colors"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </header>

        {/* Responsive Mobile/Tablet Panel Switcher (< lg) */}
        <div className="lg:hidden px-3 py-2 border-b border-black/[0.08] dark:border-white/[0.1] flex items-center justify-between gap-2 shrink-0">
          <div className="grid grid-cols-3 p-0.5 rounded-xl bg-black/[0.05] dark:bg-white/[0.08] flex-1">
            {(
              [
                { id: 'stage' as const, label: 'Preview', Icon: Palette },
                { id: 'layers' as const, label: 'Layers', Icon: Layers },
                { id: 'fx' as const, label: 'Global FX', Icon: SlidersHorizontal },
              ]
            ).map(({ id, label, Icon }) => (
              <button
                key={id}
                type="button"
                onClick={() => setMobileTab(id)}
                className={`h-8 rounded-lg text-[11px] font-medium flex items-center justify-center gap-1.5 transition-colors ${
                  mobileTab === id
                    ? 'bg-white dark:bg-[#3A3A3C] text-[#1D1D1F] dark:text-white shadow-xs'
                    : 'text-[#6E6E73] dark:text-[#98989D]'
                }`}
              >
                <Icon className="w-3.5 h-3.5" />
                <span>{label}</span>
              </button>
            ))}
          </div>
        </div>

        {/* 3-Column Studio Body */}
        <div className="flex-1 flex overflow-hidden min-h-0">
          {/* LEFT PANEL: Global FX, Prompt-to-Palette, Image Extract, Animation & Apple Presets */}
          <aside
            className={`${
              mobileTab === 'fx' ? 'flex w-full' : 'hidden'
            } lg:flex lg:w-[272px] xl:w-[288px] flex-col border-r border-black/[0.08] dark:border-white/[0.1] bg-white/45 dark:bg-[#1C1C1E]/55 studio-scroll p-3.5 space-y-4 shrink-0`}
          >
            {/* Prompt-to-Palette & Image Extract */}
            <section className="space-y-2">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#6E6E73] dark:text-[#98989D]">
                Palette Generators
              </div>
              <div className="flex gap-1.5">
                <input
                  type="text"
                  value={promptText}
                  onChange={(e) => setPromptText(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') handlePromptGenerate();
                  }}
                  placeholder="Cyberpunk, Ocean, Sunset…"
                  aria-label="Prompt to Palette"
                  className="flex-1 min-w-0 h-8 px-2.5 rounded-lg bg-white/75 dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
                />
                <button
                  type="button"
                  onClick={handlePromptGenerate}
                  aria-label="Generate Palette from Prompt"
                  title="Generate Palette"
                  className="h-8 w-8 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white flex items-center justify-center shrink-0 transition-colors"
                >
                  <Sparkles className="w-3.5 h-3.5" />
                </button>
              </div>

              <button
                type="button"
                onClick={() => imageInputRef.current?.click()}
                className="w-full h-8 px-2.5 rounded-lg bg-white/75 dark:bg-[#2C2C2E] hover:bg-white dark:hover:bg-[#3A3A3C] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] font-medium flex items-center justify-center gap-1.5 transition-colors"
              >
                <ImageIcon className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                <span>Extract Palette from Image</span>
              </button>
            </section>

            {/* Post-Processing FX */}
            <section className="space-y-2.5 pt-3 border-t border-black/[0.07] dark:border-white/[0.09]">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#6E6E73] dark:text-[#98989D]">
                Post-Processing FX
              </div>
              <select
                aria-label="Post-Processing Texture"
                value={postFx}
                onChange={(e) => {
                  const val = e.target.value as ChromaPostFx;
                  setPostFx(val);
                  commitHistory(layersRef.current, activeLayerId, { postFx: val });
                }}
                className="w-full h-8 px-2.5 rounded-lg bg-white/75 dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
              >
                <option value="none">None (Clean)</option>
                <option value="grain">Film Grain</option>
                <option value="halftone">Retro Halftone</option>
                <option value="dither">Brutalist Dither</option>
              </select>

              <div className="space-y-1">
                <div className="flex items-center justify-between text-[11px] text-[#6E6E73] dark:text-[#98989D]">
                  <span>FX Intensity</span>
                  <span className="font-mono tabular-nums">{fxIntensity}%</span>
                </div>
                <StudioSlider
                  min={0}
                  max={100}
                  value={fxIntensity}
                  ariaLabel="Post-Processing Intensity"
                  onChange={setFxIntensity}
                />
              </div>

              <div className="flex items-center justify-between pt-1">
                <span className="text-[12px] text-[#1D1D1F] dark:text-[#EBEBF5] flex items-center gap-1.5">
                  <MousePointer2 className="w-3.5 h-3.5 text-[#86868B]" />
                  Mouse Parallax
                </span>
                <button
                  type="button"
                  role="switch"
                  aria-checked={mouseReactive}
                  onClick={() => {
                    setMouseReactive((prev) => {
                      if (prev) setMouseOffset({ x: 0, y: 0 });
                      return !prev;
                    });
                  }}
                  className={`w-9 h-5 rounded-full p-0.5 transition-colors ${
                    mouseReactive ? 'bg-[#34C759]' : 'bg-black/15 dark:bg-white/20'
                  }`}
                >
                  <span
                    className={`block w-4 h-4 rounded-full bg-white shadow-xs transition-transform ${
                      mouseReactive ? 'translate-x-4' : 'translate-x-0'
                    }`}
                  />
                </button>
              </div>
            </section>

            {/* CSS & Aurora Live Animation */}
            <section className="space-y-2.5 pt-3 border-t border-black/[0.07] dark:border-white/[0.09]">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-[#6E6E73] dark:text-[#98989D]">
                  Live Animation
                </span>
                <span className="text-[10px] font-mono text-[#86868B]">Space</span>
              </div>

              <div className="grid grid-cols-3 gap-1 p-0.5 rounded-xl bg-black/[0.05] dark:bg-white/[0.08]">
                {(
                  [
                    { id: 'stopped' as const, label: 'Stop', Icon: Square },
                    { id: 'playing' as const, label: 'Play', Icon: Play },
                    { id: 'paused' as const, label: 'Pause', Icon: Pause },
                  ]
                ).map(({ id, label, Icon }) => (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setAnimState((prev) => ({ ...prev, status: id }))}
                    className={`h-7 rounded-lg text-[11px] font-medium flex items-center justify-center gap-1 transition-colors ${
                      animState.status === id
                        ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white shadow-xs'
                        : 'text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    <Icon className="w-3 h-3" />
                    <span>{label}</span>
                  </button>
                ))}
              </div>

              <select
                aria-label="Animation Style"
                value={animState.style}
                onChange={(e) =>
                  setAnimState((prev) => ({
                    ...prev,
                    style: e.target.value as ChromaAnimState['style'],
                  }))
                }
                className="w-full h-8 px-2.5 rounded-lg bg-white/75 dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
              >
                <option value="drift">Smooth Flow (Drift)</option>
                <option value="pulse">Scale Pulse</option>
                <option value="hue">Hue Spectrum Shift</option>
                <option value="breathe">Breathe Expansion</option>
              </select>

              <div className="space-y-1">
                <div className="flex items-center justify-between text-[11px] text-[#6E6E73] dark:text-[#98989D]">
                  <span>Speed</span>
                  <span className="font-mono tabular-nums">{animState.speed}%</span>
                </div>
                <StudioSlider
                  min={1}
                  max={100}
                  value={animState.speed}
                  ariaLabel="Animation Speed"
                  onChange={(v) => setAnimState((prev) => ({ ...prev, speed: v }))}
                />
              </div>

              <div className="space-y-1">
                <div className="flex items-center justify-between text-[11px] text-[#6E6E73] dark:text-[#98989D]">
                  <span>Motion Amount</span>
                  <span className="font-mono tabular-nums">{animState.intensity}%</span>
                </div>
                <StudioSlider
                  min={0}
                  max={100}
                  value={animState.intensity}
                  ariaLabel="Animation Intensity"
                  onChange={(v) => setAnimState((prev) => ({ ...prev, intensity: v }))}
                />
              </div>

              <div className="flex items-center justify-between pt-0.5">
                <span className="text-[11px] text-[#6E6E73] dark:text-[#98989D]">
                  Reverse Motion
                </span>
                <button
                  type="button"
                  role="switch"
                  aria-checked={Boolean(animState.reverse)}
                  aria-label="Reverse Motion Direction"
                  onClick={() =>
                    setAnimState((prev) => ({ ...prev, reverse: !prev.reverse }))
                  }
                  className={`w-8 h-4.5 rounded-full transition-colors relative ${
                    animState.reverse ? 'bg-[#007AFF]' : 'bg-black/15 dark:bg-white/20'
                  }`}
                >
                  <span
                    className={`absolute top-0.5 w-3.5 h-3.5 rounded-full bg-white shadow-xs transition-transform ${
                      animState.reverse ? 'left-4' : 'left-0.5'
                    }`}
                  />
                </button>
              </div>
            </section>

            {/* Apple Style Presets with Category Filter */}
            <section className="space-y-2 pt-3 border-t border-black/[0.07] dark:border-white/[0.09]">
              <div className="flex items-center justify-between gap-2">
                <div className="text-[11px] font-semibold uppercase tracking-wider text-[#6E6E73] dark:text-[#98989D]">
                  Style Presets
                </div>
                <span className="text-[10px] font-mono text-[#86868B]">
                  {
                    CHROMA_APPLE_PRESETS.filter(
                      (p) => presetCategory === 'all' || (p.category ?? 'apple') === presetCategory
                    ).length
                  }
                </span>
              </div>

              {/* Category Filter Segment */}
              <div className="grid grid-cols-5 gap-1 p-0.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.06]">
                {(['all', 'apple', 'mesh', 'dark', 'vibrant'] as const).map((cat) => (
                  <button
                    key={cat}
                    type="button"
                    data-testid={`chroma-preset-cat-${cat}`}
                    onClick={() => setPresetCategory(cat)}
                    className={`h-6 rounded-md text-[10px] font-medium capitalize transition-colors ${
                      presetCategory === cat
                        ? 'bg-white dark:bg-[#2C2C2E] text-[#1D1D1F] dark:text-white shadow-xs'
                        : 'text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    {cat}
                  </button>
                ))}
              </div>

              <div className="grid grid-cols-2 gap-2">
                {CHROMA_APPLE_PRESETS.filter(
                  (p) => presetCategory === 'all' || (p.category ?? 'apple') === presetCategory
                ).map((preset) => (
                  <button
                    key={preset.name}
                    type="button"
                    onClick={() => handleApplyPreset(preset)}
                    className="group rounded-xl overflow-hidden border border-black/[0.08] dark:border-white/[0.12] bg-white/70 dark:bg-[#2C2C2E] hover:border-[#007AFF] dark:hover:border-[#0A84FF] transition-all text-left"
                  >
                    <div
                      className="h-9 w-full"
                      style={{
                        backgroundImage: `linear-gradient(135deg, ${preset.colors.join(', ')})`,
                      }}
                    />
                    <div className="px-2 py-1.5 flex items-center justify-between gap-1">
                      <span className="text-[11px] font-medium truncate">{preset.name}</span>
                      <span className="text-[9px] uppercase font-mono text-[#86868B] shrink-0">
                        {preset.type}
                      </span>
                    </div>
                  </button>
                ))}
              </div>
            </section>
          </aside>

          {/* CENTER PANEL: Live Interactive Gradient Stage + Vision Simulator + WCAG Checker */}
          <main
            className={`${
              mobileTab === 'stage' ? 'flex' : 'hidden'
            } lg:flex flex-1 flex-col items-center justify-center relative overflow-hidden p-4 sm:p-8 bg-[#EBEBF0]/75 dark:bg-[#141416]/85 studio-dot-grid min-w-0`}
          >
            {/* Floating Stage Bar: Vision Simulator, Handle Toggle, Selection Load & WCAG Contrast */}
            <div className="absolute top-3 left-3 right-3 z-20 flex flex-wrap items-center justify-between gap-2 pointer-events-none">
              <div className="pointer-events-auto flex items-center gap-1.5">
                <div className="flex items-center gap-1.5 bg-white/88 dark:bg-[#2C2C2E]/90 border border-black/10 dark:border-white/12 shadow-sm rounded-xl px-2.5 h-8">
                  <Eye className="w-3.5 h-3.5 text-[#86868B]" />
                  <select
                    aria-label="Color Blindness Vision Simulator"
                    value={visionSim}
                    onChange={(e) => setVisionSim(e.target.value as ChromaVisionSim)}
                    className="bg-transparent text-[11px] font-medium text-[#1D1D1F] dark:text-white focus:outline-none cursor-pointer"
                  >
                    <option value="none">Normal Vision</option>
                    <option value="protanopia">Protanopia (No Red)</option>
                    <option value="deuteranopia">Deuteranopia (No Green)</option>
                    <option value="tritanopia">Tritanopia (No Blue)</option>
                  </select>
                </div>

                {shape !== 'text' && (
                  <>
                    <button
                      type="button"
                      data-testid="chroma-toggle-handles-btn"
                      onClick={() => setShowStageHandles((prev) => !prev)}
                      title={showStageHandles ? 'Hide Interactive Stage Handles' : 'Show Interactive Stage Handles'}
                      className={`h-8 px-2.5 rounded-xl border shadow-sm text-[11px] font-medium flex items-center gap-1.5 transition-colors ${
                        showStageHandles
                          ? 'bg-[#007AFF] text-white border-[#007AFF]'
                          : 'bg-white/88 dark:bg-[#2C2C2E]/90 border-black/10 dark:border-white/12 text-[#1D1D1F] dark:text-white'
                      }`}
                    >
                      <SlidersHorizontal className="w-3.5 h-3.5" />
                      <span className="hidden sm:inline">{showStageHandles ? 'Handles On' : 'Handles Off'}</span>
                    </button>

                    {showStageHandles && (
                      <button
                        type="button"
                        data-testid="chroma-reset-handles-btn"
                        onClick={handleResetStageHandles}
                        title="Recenter Stage Handles & Flow Angle"
                        className="h-8 px-2.5 rounded-xl bg-white/88 dark:bg-[#2C2C2E]/90 border border-black/10 dark:border-white/12 shadow-sm text-[11px] font-medium text-[#1D1D1F] dark:text-white hover:border-[#007AFF] flex items-center gap-1 transition-colors"
                      >
                        <RotateCcw className="w-3.5 h-3.5 text-[#86868B]" />
                        <span className="hidden sm:inline">Center</span>
                      </button>
                    )}
                  </>
                )}

                {hasSelection && selectionGradient && (
                  <button
                    type="button"
                    data-testid="chroma-load-selection-btn"
                    onClick={handleLoadFromSelection}
                    title="Load Gradient Colors from Active Canvas Selection"
                    className="h-8 px-2.5 rounded-xl bg-white/88 dark:bg-[#2C2C2E]/90 border border-black/10 dark:border-white/12 shadow-sm text-[11px] font-medium text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF] hover:text-white flex items-center gap-1 transition-colors"
                  >
                    <Palette className="w-3.5 h-3.5" />
                    <span>Load Selection</span>
                  </button>
                )}
              </div>

              <div className="pointer-events-auto flex items-center gap-1.5">
                <button
                  type="button"
                  data-testid="chroma-pin-snapshot-btn"
                  onClick={handlePinSnapshot}
                  title="Pin Current Composition Snapshot for A/B Split Compare"
                  className="h-8 px-2.5 rounded-xl bg-white/88 dark:bg-[#2C2C2E]/90 border border-black/10 dark:border-white/12 shadow-sm text-[11px] font-medium text-[#1D1D1F] dark:text-white hover:border-[#007AFF] flex items-center gap-1.5 transition-colors"
                >
                  <Save className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>Pin A/B</span>
                </button>

                {pinnedSnapshots.length > 0 && (
                  <button
                    type="button"
                    data-testid="chroma-ab-compare-toggle"
                    onClick={() => setAbCompareActive((prev) => !prev)}
                    title="Toggle Live A/B Split Compare Wipe against Pinned Snapshot"
                    className={`h-8 px-2.5 rounded-xl border shadow-sm text-[11px] font-medium flex items-center gap-1.5 transition-colors ${
                      abCompareActive
                        ? 'bg-[#007AFF] text-white border-[#007AFF]'
                        : 'bg-white/88 dark:bg-[#2C2C2E]/90 border-black/10 dark:border-white/12 text-[#1D1D1F] dark:text-white hover:border-[#007AFF]'
                    }`}
                  >
                    <ArrowLeftRight className="w-3.5 h-3.5" />
                    <span>{abCompareActive ? `A/B ${abSplitPercent}%` : 'A/B Compare'}</span>
                  </button>
                )}

                <button
                  type="button"
                  data-testid="chroma-quick-copy-css-btn"
                  onClick={() => void handleQuickCopyCss()}
                  title="Copy Ready-to-Use CSS Gradient to Clipboard"
                  className="h-8 px-2.5 rounded-xl bg-white/88 dark:bg-[#2C2C2E]/90 border border-black/10 dark:border-white/12 shadow-sm text-[11px] font-medium text-[#1D1D1F] dark:text-white hover:border-[#007AFF] flex items-center gap-1.5 transition-colors"
                >
                  {copiedQuickCss ? (
                    <Check className="w-3.5 h-3.5 text-[#34C759]" />
                  ) : (
                    <Copy className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                  )}
                  <span>{copiedQuickCss ? 'Copied CSS' : 'Copy CSS'}</span>
                </button>

                {shape === 'text' && (
                  <div
                    data-testid="chroma-wcag-badge"
                    className="bg-white/88 dark:bg-[#2C2C2E]/90 border border-black/10 dark:border-white/12 shadow-sm rounded-xl px-2.5 h-8 flex items-center gap-2 text-[11px]"
                  >
                    <span className="text-[#6E6E73] dark:text-[#98989D]">WCAG</span>
                    <span className="font-mono font-semibold tabular-nums">
                      {contrastInfo.ratio.toFixed(1)}:1
                    </span>
                    <span
                      className={`px-1.5 py-0.5 rounded text-[10px] font-semibold ${
                        contrastInfo.badge === 'Fail'
                          ? 'bg-[#FF3B30]/15 text-[#FF3B30]'
                          : 'bg-[#34C759]/15 text-[#34C759]'
                      }`}
                    >
                      {contrastInfo.badge}
                    </span>
                    <button
                      type="button"
                      onClick={handleAutoFixContrast}
                      title="Auto-Fix Contrast for WCAG AA"
                      className="h-6 px-1.5 rounded-md bg-[#007AFF]/15 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF] hover:text-white flex items-center gap-1 transition-colors"
                    >
                      <Wand2 className="w-3 h-3" />
                      <span>Fix</span>
                    </button>
                  </div>
                )}
              </div>
            </div>

            {/* Interactive Preview Stage */}
            <div
              ref={stageRef}
              onMouseMove={(e) => {
                if (!mouseReactive || !stageRef.current) return;
                const rect = stageRef.current.getBoundingClientRect();
                const nx = ((e.clientX - rect.left) / rect.width - 0.5) * 16;
                const ny = ((e.clientY - rect.top) / rect.height - 0.5) * 16;
                setMouseOffset({ x: nx, y: ny });
              }}
              onMouseLeave={() => {
                if (mouseReactive) setMouseOffset({ x: 0, y: 0 });
              }}
              style={visionFilterStyle}
              className={`relative overflow-hidden shadow-2xl transition-all duration-300 border border-black/10 dark:border-white/15 ${
                shape === 'rounded'
                  ? 'w-full max-w-[680px] aspect-[16/10] rounded-3xl'
                  : shape === 'circle'
                  ? 'w-[min(420px,78vw)] aspect-square rounded-full'
                  : shape === 'full'
                  ? 'w-full h-full rounded-xl'
                  : 'w-full max-w-[680px] aspect-[16/10] rounded-3xl flex items-center justify-center'
              }`}
            >
              {/* Base Canvas Backdrop */}
              <div
                className="absolute inset-0"
                style={{ backgroundColor: isDark ? '#0D1117' : '#F8FAFC' }}
              />

              {/* Multi-Layer True Z-Order Renderer (CSS + Volumetric Canvas2D Aurora) */}
              {shape !== 'text' && (
                <div className="absolute inset-0 overflow-hidden">
                  {reversedLayers.map((layer, idx) => {
                    if (!layer.visible) return null;
                    if (layer.type === 'aurora') {
                      return (
                        <canvas
                          key={layer.id}
                          data-testid="chroma-aurora-canvas"
                          ref={(el) => {
                            if (el) auroraCanvasMapRef.current.set(layer.id, el);
                            else auroraCanvasMapRef.current.delete(layer.id);
                          }}
                          className="absolute inset-0 w-full h-full pointer-events-none block"
                          style={{
                            mixBlendMode: layer.blendMode as React.CSSProperties['mixBlendMode'],
                            opacity: clampNum(layer.opacity, 0, 1),
                          }}
                        />
                      );
                    }
                    if (layer.type === 'stripes') {
                      return (
                        <canvas
                          key={layer.id}
                          data-testid="chroma-ribbon-canvas"
                          ref={(el) => {
                            if (el) ribbonCanvasMapRef.current.set(layer.id, el);
                            else ribbonCanvasMapRef.current.delete(layer.id);
                          }}
                          className="absolute inset-0 w-full h-full pointer-events-none block"
                          style={{
                            mixBlendMode: layer.blendMode as React.CSSProperties['mixBlendMode'],
                            opacity: clampNum(layer.opacity, 0, 1),
                          }}
                        />
                      );
                    }
                    const bgParts = buildLayerBackgroundParts(layer);
                    const canCssAnim =
                      animState.status !== 'stopped' &&
                      !['blob', 'liquid', 'mesh', 'aurora', 'stripes'].includes(layer.type);
                    const cssAnimStyle: React.CSSProperties = {};
                    if (canCssAnim) {
                      const dur = `${animDurationSec + idx * 2}s`;
                      if (animState.style === 'drift') {
                        const sz = 120 + animState.intensity;
                        cssAnimStyle.backgroundSize = `${sz}% ${sz}%`;
                        cssAnimStyle.animation = `chroma-drift ${dur} ease infinite alternate`;
                      } else if (animState.style === 'breathe') {
                        cssAnimStyle.backgroundPosition = 'center';
                        cssAnimStyle.animation = `chroma-breathe ${dur} ease-in-out infinite alternate`;
                        (cssAnimStyle as Record<string, string>)['--chroma-breathe'] = `${
                          100 + animState.intensity
                        }%`;
                      } else if (animState.style === 'pulse') {
                        cssAnimStyle.animation = `chroma-pulse ${dur} ease-in-out infinite alternate`;
                        (cssAnimStyle as Record<string, string>)['--chroma-scale'] = (
                          1 +
                          animState.intensity / 250
                        ).toFixed(2);
                        (cssAnimStyle as Record<string, string>)['--chroma-pulse-opacity'] = Math.max(
                          0.35,
                          1 - animState.intensity / 220
                        ).toFixed(2);
                      } else if (animState.style === 'hue') {
                        cssAnimStyle.animation = `chroma-hue ${dur} ease-in-out infinite alternate`;
                        (cssAnimStyle as Record<string, string>)['--chroma-hue'] = `${Math.round(
                          animState.intensity * 3.6
                        )}deg`;
                      }
                      cssAnimStyle.animationPlayState =
                        animState.status === 'paused' ? 'paused' : 'running';
                    }

                    const parallaxTransform =
                      mouseReactive && (layer.type === 'blob' || layer.type === 'liquid')
                        ? `translate3d(${mouseOffset.x}px, ${mouseOffset.y}px, 0)`
                        : undefined;

                    return (
                      <div
                        key={layer.id}
                        className="absolute inset-0"
                        style={{
                          backgroundImage: bgParts.backgroundImage,
                          backgroundColor: bgParts.backgroundColor,
                          backgroundSize: cssAnimStyle.backgroundSize ?? '100% 100%',
                          backgroundPosition: cssAnimStyle.backgroundPosition ?? '50% 50%',
                          backgroundRepeat: 'no-repeat',
                          mixBlendMode: layer.blendMode as React.CSSProperties['mixBlendMode'],
                          opacity: layer.opacity,
                          filter: layer.type === 'liquid' ? 'url(#chroma-liquid-filter)' : undefined,
                          transform: parallaxTransform,
                          ...cssAnimStyle,
                        }}
                      />
                    );
                  })}
                </div>
              )}

              {/* Editable Text Mask Preview */}
              {shape === 'text' && (
                <div
                  contentEditable
                  suppressContentEditableWarning
                  spellCheck={false}
                  onInput={(e) => setTextContent(e.currentTarget.textContent || 'Chroma Studio')}
                  className="relative z-10 px-6 text-center text-5xl sm:text-7xl font-black tracking-tight leading-none outline-none bg-clip-text text-transparent select-text"
                  style={{
                    backgroundImage: textLayerCss !== 'none' ? textLayerCss : undefined,
                    WebkitBackgroundClip: 'text',
                  }}
                >
                  Chroma Studio
                </div>
              )}

              {/* Post-Processing Texture Overlay */}
              {postFx !== 'none' && fxIntensity > 0 && (
                postFx === 'grain' ? (
                  <div
                    data-testid="chroma-grain-overlay"
                    className="absolute inset-0 pointer-events-none z-10"
                    style={{
                      backgroundImage: buildRibbonGrainSvgUrl(fxIntensity),
                      backgroundSize: '120px 120px',
                      mixBlendMode: 'overlay',
                    }}
                  />
                ) : (
                  <div
                    className={`absolute inset-0 pointer-events-none z-10 ${
                      postFx === 'halftone' ? 'chroma-fx-halftone' : 'chroma-fx-dither'
                    }`}
                    style={{ opacity: clampNum(fxIntensity / 100, 0, 1) }}
                  />
                )
              )}

              {/* Interactive Draggable Stage Handles (Linear/Ribbon/Aurora Angle, Radial/Conic/Aurora Center, Mesh 2D, Blob, Liquid) */}
              {showStageHandles && shape !== 'text' && activeLayer && activeLayer.visible && (
                <div className="absolute inset-0 z-20 pointer-events-none">
                  {/* Linear, Ribbon & Aurora Angle Vector Handle */}
                  {(activeLayer.type === 'linear' ||
                    activeLayer.type === 'stripes' ||
                    activeLayer.type === 'aurora') && (
                    <>
                      <svg className="absolute inset-0 w-full h-full pointer-events-none opacity-80">
                        <line
                          x1={`${
                            (activeLayer.type === 'aurora' ? activeLayer.settings.posX : 50) -
                            Math.cos(((activeLayer.settings.angle - 90) * Math.PI) / 180) * 28
                          }%`}
                          y1={`${
                            (activeLayer.type === 'aurora' ? activeLayer.settings.posY : 50) -
                            Math.sin(((activeLayer.settings.angle - 90) * Math.PI) / 180) * 28
                          }%`}
                          x2={`${
                            (activeLayer.type === 'aurora' ? activeLayer.settings.posX : 50) +
                            Math.cos(((activeLayer.settings.angle - 90) * Math.PI) / 180) * 28
                          }%`}
                          y2={`${
                            (activeLayer.type === 'aurora' ? activeLayer.settings.posY : 50) +
                            Math.sin(((activeLayer.settings.angle - 90) * Math.PI) / 180) * 28
                          }%`}
                          stroke="rgba(255,255,255,0.75)"
                          strokeWidth="1.5"
                          strokeDasharray="4 4"
                        />
                        {activeLayer.type !== 'aurora' && (
                          <circle
                            cx="50%"
                            cy="50%"
                            r="4"
                            fill="rgba(255,255,255,0.85)"
                            stroke="#007AFF"
                            strokeWidth="1.5"
                          />
                        )}
                      </svg>
                      <button
                        type="button"
                        data-testid="chroma-linear-angle-handle"
                        aria-label={`Drag Linear Angle Handle (${activeLayer.settings.angle} degrees)`}
                        onMouseDown={(e) => {
                          e.preventDefault();
                          e.stopPropagation();
                          handleStageHandleDrag(e.clientX, e.clientY, 'angle');
                        }}
                        onTouchStart={(e) => {
                          e.stopPropagation();
                          const t = e.touches[0];
                          if (t) handleStageHandleDrag(t.clientX, t.clientY, 'angle');
                        }}
                        style={{
                          left: `${clampNum(
                            (activeLayer.type === 'aurora' ? activeLayer.settings.posX : 50) +
                              Math.cos(((activeLayer.settings.angle - 90) * Math.PI) / 180) * 28,
                            6,
                            94
                          )}%`,
                          top: `${clampNum(
                            (activeLayer.type === 'aurora' ? activeLayer.settings.posY : 50) +
                              Math.sin(((activeLayer.settings.angle - 90) * Math.PI) / 180) * 28,
                            6,
                            94
                          )}%`,
                        }}
                        className="pointer-events-auto absolute -translate-x-1/2 -translate-y-1/2 px-2 h-6 rounded-full bg-white/95 text-[#1D1D1F] border-2 border-[#007AFF] shadow-md text-[10px] font-mono font-bold flex items-center justify-center cursor-grab active:cursor-grabbing hover:scale-110 transition-transform touch-none"
                      >
                        {activeLayer.settings.angle}°
                      </button>
                    </>
                  )}

                  {/* Radial, Conic & Aurora Center Handle */}
                  {(activeLayer.type === 'radial' ||
                    activeLayer.type === 'conic' ||
                    activeLayer.type === 'aurora') && (
                    <button
                      type="button"
                      data-testid="chroma-center-handle"
                      aria-label="Drag Gradient Center Handle"
                      onMouseDown={(e) => {
                        e.preventDefault();
                        e.stopPropagation();
                        handleStageHandleDrag(e.clientX, e.clientY, 'center');
                      }}
                      onTouchStart={(e) => {
                        e.stopPropagation();
                        const t = e.touches[0];
                        if (t) handleStageHandleDrag(t.clientX, t.clientY, 'center');
                      }}
                      style={{
                        left: `${activeLayer.settings.posX}%`,
                        top: `${activeLayer.settings.posY}%`,
                      }}
                      className="pointer-events-auto absolute -translate-x-1/2 -translate-y-1/2 w-6 h-6 rounded-full bg-white/90 border-2 border-[#007AFF] shadow-md cursor-grab active:cursor-grabbing hover:scale-110 transition-transform touch-none"
                    />
                  )}

                  {/* 2D Mesh Warp Nodes */}
                  {activeLayer.type === 'mesh' &&
                    ensureMeshPoints(
                      Math.max(2, activeLayer.settings.meshCols || 3),
                      Math.max(2, activeLayer.settings.meshRows || 3),
                      activeLayer.settings.meshPoints
                    ).map((pt, idx) => {
                      const stop = activeLayer.stops[idx] || activeLayer.stops[0];
                      const isAct = idx === activeStopIndex;
                      return (
                        <button
                          key={`${activeLayer.id}-mesh-pt-${idx}`}
                          type="button"
                          data-testid={`chroma-mesh-handle-${idx}`}
                          aria-label={`Drag Mesh Node ${idx + 1}`}
                          onMouseDown={(e) => {
                            e.preventDefault();
                            e.stopPropagation();
                            handleStageHandleDrag(e.clientX, e.clientY, 'mesh', idx);
                          }}
                          onTouchStart={(e) => {
                            e.stopPropagation();
                            const t = e.touches[0];
                            if (t) handleStageHandleDrag(t.clientX, t.clientY, 'mesh', idx);
                          }}
                          style={{
                            left: `${pt.x}%`,
                            top: `${pt.y}%`,
                            backgroundColor: `rgb(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)})`,
                          }}
                          className={`pointer-events-auto absolute -translate-x-1/2 -translate-y-1/2 w-5 h-5 rounded-full border-2 shadow-md cursor-grab active:cursor-grabbing transition-transform touch-none ${
                            isAct
                              ? 'border-white ring-2 ring-[#007AFF] scale-125 z-20'
                              : 'border-white/85 hover:scale-110 z-10'
                          }`}
                        />
                      );
                    })}

                  {/* Blob & Liquid Handles */}
                  {(activeLayer.type === 'blob' || activeLayer.type === 'liquid') &&
                    activeLayer.settings.blobs.map((b, idx) => {
                      const stop = activeLayer.stops[idx] || activeLayer.stops[0];
                      const isAct = idx === activeLayer.settings.activeBlobIdx;
                      return (
                        <React.Fragment key={`${activeLayer.id}-blob-${idx}`}>
                          {isAct && (
                            <div
                              style={{
                                left: `${b.x}%`,
                                top: `${b.y}%`,
                                width: `${b.width * 1.4}%`,
                                height: `${b.height * 1.4}%`,
                              }}
                              className="absolute -translate-x-1/2 -translate-y-1/2 rounded-full border border-dashed border-white/75 pointer-events-none"
                            />
                          )}
                          <button
                            type="button"
                            data-testid={`chroma-blob-handle-${idx}`}
                            aria-label={`Drag Blob ${idx + 1}`}
                            onMouseDown={(e) => {
                              e.preventDefault();
                              e.stopPropagation();
                              handleStageHandleDrag(e.clientX, e.clientY, 'blob', idx);
                            }}
                            onTouchStart={(e) => {
                              e.stopPropagation();
                              const t = e.touches[0];
                              if (t) handleStageHandleDrag(t.clientX, t.clientY, 'blob', idx);
                            }}
                            style={{
                              left: `${b.x}%`,
                              top: `${b.y}%`,
                              backgroundColor: `rgb(${Math.round(stop.r)},${Math.round(stop.g)},${Math.round(stop.b)})`,
                            }}
                            className={`pointer-events-auto absolute -translate-x-1/2 -translate-y-1/2 w-6 h-6 rounded-full border-2 shadow-md cursor-grab active:cursor-grabbing transition-transform touch-none ${
                              isAct
                                ? 'border-white ring-2 ring-[#007AFF] scale-115'
                                : 'border-white/80 hover:scale-110'
                            }`}
                          />
                        </React.Fragment>
                      );
                    })}
                </div>
              )}

              {/* Live A/B Split Compare Overlay */}
              {abCompareActive && pinnedSnapshots[0] && (
                <div
                  data-testid="chroma-ab-compare-overlay"
                  className="absolute inset-0 z-30 pointer-events-none select-none"
                >
                  <div
                    className="absolute inset-0 bg-cover bg-center"
                    style={{
                      backgroundImage: `url(${pinnedSnapshots[0].dataUrl})`,
                      clipPath: `inset(0 ${100 - abSplitPercent}% 0 0)`,
                    }}
                  />
                  {/* Vertical Wipe Divider Line */}
                  <div
                    style={{ left: `${abSplitPercent}%` }}
                    className="absolute top-0 bottom-0 w-0.5 bg-white shadow-[0_0_8px_rgba(0,0,0,0.65)] -translate-x-1/2"
                  >
                    <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-6 h-6 rounded-full bg-white text-[#1D1D1F] border-2 border-[#007AFF] shadow-md flex items-center justify-center">
                      <ArrowLeftRight className="w-3 h-3 text-[#007AFF]" />
                    </div>
                  </div>
                  {/* A / B Badges */}
                  <span className="absolute bottom-3 left-3 px-2 py-0.5 rounded-md bg-black/70 text-white text-[10px] font-mono font-semibold">
                    PINNED A · {pinnedSnapshots[0].label}
                  </span>
                  <span className="absolute bottom-3 right-3 px-2 py-0.5 rounded-md bg-[#007AFF]/90 text-white text-[10px] font-mono font-semibold">
                    LIVE B
                  </span>
                  {/* Interactive Range Scrubber */}
                  <input
                    type="range"
                    min={5}
                    max={95}
                    value={abSplitPercent}
                    aria-label="A/B Split Compare Wipe Position"
                    data-testid="chroma-ab-split-slider"
                    onChange={(e) => setAbSplitPercent(Number(e.target.value))}
                    className="pointer-events-auto absolute inset-0 w-full h-full opacity-0 cursor-ew-resize"
                  />
                </div>
              )}
            </div>

            {/* Session Pinned Snapshot Filmstrip */}
            {pinnedSnapshots.length > 0 && (
              <div
                data-testid="chroma-snapshot-filmstrip"
                className="mt-2.5 flex items-center gap-1.5 px-2.5 py-1.5 rounded-xl bg-white/85 dark:bg-[#2C2C2E]/90 border border-black/10 dark:border-white/12 shadow-sm max-w-full overflow-x-auto"
              >
                <span className="text-[10px] font-semibold uppercase tracking-wider text-[#6E6E73] dark:text-[#98989D] pr-1 shrink-0">
                  Snapshots ({pinnedSnapshots.length})
                </span>
                {pinnedSnapshots.map((item, idx) => (
                  <button
                    key={item.id}
                    type="button"
                    data-testid={`chroma-snapshot-item-${idx}`}
                    onClick={() => {
                      restoreSnapshot(item.snapshot);
                      onToast(`Restored snapshot "${item.label}"`, 'info');
                    }}
                    title={`Click to restore ${item.label}`}
                    className={`group relative h-7 pl-1 pr-2 rounded-lg border flex items-center gap-1.5 text-[10px] font-medium shrink-0 transition-all ${
                      idx === 0 && abCompareActive
                        ? 'border-[#007AFF] bg-[#007AFF]/12 text-[#007AFF] dark:text-[#0A84FF]'
                        : 'border-black/10 dark:border-white/15 bg-black/[0.03] dark:bg-white/[0.05] hover:border-[#007AFF]'
                    }`}
                  >
                    <span
                      className="w-5 h-5 rounded bg-cover bg-center border border-black/10 dark:border-white/15 shrink-0"
                      style={{ backgroundImage: `url(${item.dataUrl})` }}
                    />
                    <span className="max-w-[96px] truncate">{item.label}</span>
                  </button>
                ))}
                <button
                  type="button"
                  onClick={() => {
                    setPinnedSnapshots([]);
                    setAbCompareActive(false);
                  }}
                  title="Clear Session Snapshots"
                  className="h-6 px-1.5 rounded-md text-[10px] text-[#86868B] hover:text-[#FF3B30] transition-colors shrink-0"
                >
                  Clear
                </button>
              </div>
            )}

            {/* Mobile Quick Stage Action Bar */}
            <div className="mt-3 flex lg:hidden flex-wrap items-center justify-center gap-1.5 w-full">
              <button
                type="button"
                onClick={() => void handleApplyToDesignCanvas('artboard')}
                className="h-8 px-2.5 rounded-lg bg-white/85 dark:bg-[#2C2C2E] border border-black/10 dark:border-white/15 text-[11px] font-medium flex items-center gap-1"
              >
                <Layers className="w-3.5 h-3.5 text-[#007AFF]" />
                <span>Set Frame BG</span>
              </button>
              {hasSelection && (
                <button
                  type="button"
                  onClick={() => void handleApplyToDesignCanvas('selection')}
                  className="h-8 px-2.5 rounded-lg bg-[#007AFF]/15 text-[#007AFF] dark:text-[#0A84FF] text-[11px] font-semibold flex items-center gap-1"
                >
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>Apply Selection</span>
                </button>
              )}
              <button
                type="button"
                onClick={() => void handleApplyToDesignCanvas('layer')}
                className="h-8 px-3 rounded-lg bg-[#007AFF] text-white text-[11px] font-semibold flex items-center gap-1"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>Insert Layer</span>
              </button>
            </div>

            {/* Bottom Stage Quick Shortcut Hint */}
            <div className="mt-2.5 hidden sm:flex items-center gap-3 text-[11px] text-[#6E6E73] dark:text-[#98989D]">
              <span>
                <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">N</kbd> Add Layer
              </span>
              <span>·</span>
              <span>
                <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">R</kbd> Randomize
              </span>
              <span>·</span>
              <span>
                <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">H</kbd> Harmony
              </span>
              <span>·</span>
              <span>
                <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">1–4</kbd> Shape
              </span>
              <span>·</span>
              <span>
                <kbd className="font-mono font-semibold text-[#1D1D1F] dark:text-white">⌘↵</kbd> Insert into Canvas
              </span>
            </div>
          </main>

          {/* RIGHT PANEL: Multi-Layer Stack, Engine Controls & Pro HSV Color Picker */}
          <aside
            className={`${
              mobileTab === 'layers' ? 'flex w-full' : 'hidden'
            } lg:flex lg:w-[330px] xl:w-[350px] flex-col border-l border-black/[0.08] dark:border-white/[0.1] bg-white/50 dark:bg-[#1C1C1E]/60 min-h-0 shrink-0`}
          >
            {/* Layers Header */}
            <div className="px-3.5 py-2.5 border-b border-black/[0.08] dark:border-white/[0.1] flex items-center justify-between gap-2 shrink-0">
              <span className="text-[11px] font-semibold uppercase tracking-wider text-[#6E6E73] dark:text-[#98989D]">
                Gradient Layers ({layers.length})
              </span>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={handleRandomize}
                  title="Randomize Mix (R)"
                  className="h-7 px-2 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[11px] font-medium flex items-center gap-1 transition-colors"
                >
                  <Shuffle className="w-3 h-3" />
                  <span>Mix</span>
                </button>
                <button
                  type="button"
                  onClick={handleAddLayer}
                  title="Add Gradient Layer (N)"
                  className="h-7 px-2.5 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white text-[11px] font-semibold flex items-center gap-1 transition-colors"
                >
                  <Plus className="w-3 h-3" />
                  <span>Add</span>
                </button>
              </div>
            </div>

            {/* Layer Cards List + Active Layer Inspector */}
            <div className="flex-1 studio-scroll p-3 space-y-2.5">
              {layers.map((layer, index) => {
                const isAct = layer.id === activeLayer?.id;
                return (
                  <div
                    key={layer.id}
                    className={`rounded-xl border transition-colors ${
                      isAct
                        ? 'bg-white/85 dark:bg-[#2C2C2E]/90 border-[#007AFF] dark:border-[#0A84FF]'
                        : 'bg-white/45 dark:bg-white/[0.04] border-black/[0.08] dark:border-white/[0.1] hover:border-black/20 dark:hover:border-white/20'
                    }`}
                  >
                    {/* Layer Row Header */}
                    <div
                      onClick={() => setActiveLayerId(layer.id)}
                      className="px-2.5 py-2 flex items-center gap-2 cursor-pointer"
                    >
                      <div
                        className="w-5 h-5 rounded-md border border-black/15 dark:border-white/20 shrink-0"
                        style={{
                          backgroundImage: `linear-gradient(135deg, ${layer.stops
                            .slice(0, 3)
                            .map((s) => `rgb(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)})`)
                            .join(', ')})`,
                        }}
                      />
                      <input
                        type="text"
                        value={layer.name}
                        onClick={(e) => e.stopPropagation()}
                        onChange={(e) =>
                          updateLayer(layer.id, (l) => ({ ...l, name: e.target.value }))
                        }
                        aria-label="Gradient Layer Name"
                        className="flex-1 min-w-0 bg-transparent text-[12px] font-medium text-[#1D1D1F] dark:text-white focus:outline-none truncate"
                      />
                      <span className="text-[10px] uppercase font-mono text-[#86868B] shrink-0">
                        {layer.type}
                      </span>
                      <div className="flex items-center gap-0.5 shrink-0" onClick={(e) => e.stopPropagation()}>
                        <button
                          type="button"
                          onClick={() => handleDuplicateLayer(layer, index)}
                          title="Duplicate Layer"
                          aria-label="Duplicate Layer"
                          className="p-1 rounded text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white"
                        >
                          <Copy className="w-3 h-3" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleMoveLayer(index, -1)}
                          disabled={index === 0}
                          aria-label="Move Layer Up"
                          className="p-1 rounded text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white disabled:opacity-25"
                        >
                          <ArrowUp className="w-3 h-3" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleMoveLayer(index, 1)}
                          disabled={index === layers.length - 1}
                          aria-label="Move Layer Down"
                          className="p-1 rounded text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white disabled:opacity-25"
                        >
                          <ArrowDown className="w-3 h-3" />
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            updateLayer(layer.id, (l) => ({ ...l, visible: !l.visible }), true)
                          }
                          aria-label={layer.visible ? 'Hide Layer' : 'Show Layer'}
                          className="p-1 rounded text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white"
                        >
                          {layer.visible ? (
                            <Eye className="w-3.5 h-3.5" />
                          ) : (
                            <EyeOff className="w-3.5 h-3.5 opacity-50" />
                          )}
                        </button>
                        {layers.length > 1 && (
                          <button
                            type="button"
                            onClick={() => handleDeleteLayer(layer.id)}
                            aria-label="Delete Layer"
                            className="p-1 rounded text-[#86868B] hover:text-[#FF3B30]"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        )}
                      </div>
                    </div>

                    {/* Expanded Inspector for Active Layer */}
                    {isAct && (
                      <div className="px-3 pb-3 pt-2 border-t border-black/[0.07] dark:border-white/[0.09] space-y-3">
                        {/* 7 Engine Selector Grid */}
                        <div className="grid grid-cols-4 gap-1">
                          {ENGINE_OPTIONS.map((eng) => (
                            <button
                              key={eng.id}
                              type="button"
                              onClick={() => handleSetEngine(layer.id, eng.id)}
                              className={`h-7 rounded-lg text-[11px] font-medium transition-colors ${
                                layer.type === eng.id
                                  ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                                  : 'bg-black/[0.05] dark:bg-white/[0.07] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                              }`}
                            >
                              {eng.label}
                            </button>
                          ))}
                        </div>

                        {/* Blend Mode & Opacity */}
                        <div className="grid grid-cols-2 gap-2 items-center">
                          <select
                            aria-label="Layer Blend Mode"
                            value={layer.blendMode}
                            onChange={(e) =>
                              updateLayer(
                                layer.id,
                                (l) => ({ ...l, blendMode: e.target.value }),
                                true
                              )
                            }
                            className="h-7 px-2 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] border border-black/[0.08] dark:border-white/[0.1] text-[11px] text-[#1D1D1F] dark:text-white focus:outline-none"
                          >
                            <option value="normal">Normal</option>
                            <option value="screen">Screen</option>
                            <option value="multiply">Multiply</option>
                            <option value="overlay">Overlay</option>
                            <option value="color-dodge">Color Dodge</option>
                            <option value="difference">Difference</option>
                          </select>

                          <div className="flex items-center gap-1.5">
                            <StudioSlider
                              min={0}
                              max={100}
                              value={Math.round(layer.opacity * 100)}
                              ariaLabel="Layer Opacity"
                              onChange={(v) =>
                                updateLayer(layer.id, (l) => ({ ...l, opacity: v / 100 }))
                              }
                              className="flex-1"
                            />
                            <div className="flex items-center h-6 px-1.5 rounded-md bg-black/[0.05] dark:bg-white/[0.08] border border-black/[0.08] dark:border-white/[0.1]">
                              <input
                                type="number"
                                min={0}
                                max={100}
                                aria-label="Layer Opacity Percentage"
                                data-testid="chroma-layer-opacity-input"
                                value={Math.round(layer.opacity * 100)}
                                onChange={(e) => {
                                  const raw = Number(e.target.value);
                                  if (!Number.isNaN(raw)) {
                                    const clamped = clampNum(Math.round(raw), 0, 100);
                                    updateLayer(
                                      layer.id,
                                      (l) => ({ ...l, opacity: clamped / 100 }),
                                      true
                                    );
                                  }
                                }}
                                className="w-7 bg-transparent text-[11px] font-mono tabular-nums text-right text-[#1D1D1F] dark:text-white focus:outline-none [appearance:textfield] [&::-webkit-outer-spin-button]:appearance-none [&::-webkit-inner-spin-button]:appearance-none"
                              />
                              <span className="text-[10px] font-mono text-[#86868B] ml-0.5">%</span>
                            </div>
                          </div>
                        </div>

                        {/* Engine-Specific Controls */}
                        {(layer.type === 'linear' ||
                          layer.type === 'conic' ||
                          layer.type === 'stripes' ||
                          layer.type === 'aurora') && (
                          <div className="space-y-1.5">
                            <div className="flex items-center justify-between text-[11px] text-[#6E6E73] dark:text-[#98989D]">
                              <span>{layer.type === 'aurora' ? 'Flow Angle' : 'Angle'}</span>
                              <span className="font-mono tabular-nums">{layer.settings.angle}°</span>
                            </div>
                            <StudioSlider
                              min={0}
                              max={360}
                              value={layer.settings.angle}
                              ariaLabel="Gradient Angle"
                              onChange={(v) =>
                                updateLayer(layer.id, (l) => ({
                                  ...l,
                                  settings: { ...l.settings, angle: v },
                                }))
                              }
                            />
                            {/* Quick Angle Preset Chips */}
                            <div className="grid grid-cols-8 gap-1 pt-0.5">
                              {[0, 45, 90, 135, 180, 225, 270, 315].map((deg) => (
                                <button
                                  key={deg}
                                  type="button"
                                  onClick={() =>
                                    updateLayer(
                                      layer.id,
                                      (l) => ({
                                        ...l,
                                        settings: { ...l.settings, angle: deg },
                                      }),
                                      true
                                    )
                                  }
                                  className={`h-5 rounded text-[9px] font-mono transition-colors ${
                                    layer.settings.angle === deg
                                      ? 'bg-[#007AFF] text-white'
                                      : 'bg-black/[0.05] dark:bg-white/[0.07] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                                  }`}
                                >
                                  {deg}°
                                </button>
                              ))}
                            </div>
                          </div>
                        )}

                        {layer.type === 'stripes' && (
                          <div className="grid grid-cols-2 gap-2 p-2 rounded-xl bg-black/[0.03] dark:bg-white/[0.04]">
                            <div className="space-y-1">
                              <div className="flex justify-between text-[10px] text-[#86868B]">
                                <span>Softness</span>
                                <span className="font-mono tabular-nums">{layer.settings.softness ?? 24}%</span>
                              </div>
                              <StudioSlider
                                min={0}
                                max={100}
                                value={layer.settings.softness ?? 24}
                                ariaLabel="Ribbon Softness"
                                onChange={(v) =>
                                  updateLayer(layer.id, (l) => ({
                                    ...l,
                                    settings: { ...l.settings, softness: v },
                                  }))
                                }
                              />
                            </div>
                            <div className="space-y-1">
                              <div className="flex justify-between text-[10px] text-[#86868B]">
                                <span>Wave Bend</span>
                                <span className="font-mono tabular-nums">{layer.settings.wave ?? 14}%</span>
                              </div>
                              <StudioSlider
                                min={0}
                                max={100}
                                value={layer.settings.wave ?? 14}
                                ariaLabel="Ribbon Wave"
                                onChange={(v) =>
                                  updateLayer(layer.id, (l) => ({
                                    ...l,
                                    settings: { ...l.settings, wave: v },
                                  }))
                                }
                              />
                            </div>
                          </div>
                        )}

                        {layer.type === 'radial' && (
                          <div className="grid grid-cols-2 gap-2">
                            <div className="space-y-1">
                              <div className="flex justify-between text-[10px] text-[#86868B]">
                                <span>Radius W</span>
                                <span className="font-mono">{layer.settings.width}%</span>
                              </div>
                              <StudioSlider
                                min={10}
                                max={160}
                                value={layer.settings.width}
                                ariaLabel="Radial Width"
                                onChange={(v) =>
                                  updateLayer(layer.id, (l) => ({
                                    ...l,
                                    settings: { ...l.settings, width: v },
                                  }))
                                }
                              />
                            </div>
                            <div className="space-y-1">
                              <div className="flex justify-between text-[10px] text-[#86868B]">
                                <span>Radius H</span>
                                <span className="font-mono">{layer.settings.height}%</span>
                              </div>
                              <StudioSlider
                                min={10}
                                max={160}
                                value={layer.settings.height}
                                ariaLabel="Radial Height"
                                onChange={(v) =>
                                  updateLayer(layer.id, (l) => ({
                                    ...l,
                                    settings: { ...l.settings, height: v },
                                  }))
                                }
                              />
                            </div>
                          </div>
                        )}

                        {/* Repeat Pattern & Cycle Size for Linear, Radial, Conic */}
                        {(layer.type === 'linear' ||
                          layer.type === 'radial' ||
                          layer.type === 'conic') && (
                          <div className="p-2 rounded-xl bg-black/[0.03] dark:bg-white/[0.04] space-y-1.5">
                            <div className="flex items-center justify-between">
                              <span className="text-[11px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                                Repeat Pattern
                              </span>
                              <button
                                type="button"
                                role="switch"
                                aria-checked={layer.settings.repeat}
                                data-testid="chroma-repeat-toggle"
                                onClick={() =>
                                  updateLayer(
                                    layer.id,
                                    (l) => ({
                                      ...l,
                                      settings: {
                                        ...l.settings,
                                        repeat: !l.settings.repeat,
                                        repeatSize: l.settings.repeatSize ?? 25,
                                      },
                                    }),
                                    true
                                  )
                                }
                                className={`w-8 h-4.5 rounded-full transition-colors relative ${
                                  layer.settings.repeat
                                    ? 'bg-[#007AFF]'
                                    : 'bg-black/15 dark:bg-white/20'
                                }`}
                              >
                                <span
                                  className={`absolute top-0.5 w-3.5 h-3.5 rounded-full bg-white shadow-xs transition-transform ${
                                    layer.settings.repeat ? 'left-4' : 'left-0.5'
                                  }`}
                                />
                              </button>
                            </div>
                            {layer.settings.repeat && (
                              <div className="space-y-1 pt-0.5">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Cycle Size</span>
                                  <span className="font-mono">{layer.settings.repeatSize ?? 25}%</span>
                                </div>
                                <StudioSlider
                                  min={8}
                                  max={60}
                                  value={layer.settings.repeatSize ?? 25}
                                  ariaLabel="Repeating Gradient Cycle Size"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, repeatSize: v },
                                    }))
                                  }
                                />
                              </div>
                            )}
                          </div>
                        )}

                        {layer.type === 'mesh' && (
                          <div className="space-y-2">
                            <div className="grid grid-cols-2 gap-2">
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Columns</span>
                                  <span className="font-mono">{layer.settings.meshCols}</span>
                                </div>
                                <StudioSlider
                                  min={2}
                                  max={5}
                                  value={layer.settings.meshCols}
                                  ariaLabel="Mesh Columns"
                                  onChange={(v) => {
                                    updateLayer(
                                      layer.id,
                                      (l) => {
                                        const total = v * l.settings.meshRows;
                                        const stops = [...l.stops];
                                        while (stops.length < total) {
                                          const [r, g, b] = hsvToRgb(Math.random(), 0.72, 0.92);
                                          stops.push({ r, g, b, a: 1, pos: 50 });
                                        }
                                        return {
                                          ...l,
                                          stops: stops.slice(0, total),
                                          settings: {
                                            ...l.settings,
                                            meshCols: v,
                                            meshPoints: ensureMeshPoints(v, l.settings.meshRows),
                                            activeStopIdx: Math.min(l.settings.activeStopIdx, total - 1),
                                          },
                                        };
                                      },
                                      true
                                    );
                                  }}
                                />
                              </div>
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Rows</span>
                                  <span className="font-mono">{layer.settings.meshRows}</span>
                                </div>
                                <StudioSlider
                                  min={2}
                                  max={5}
                                  value={layer.settings.meshRows}
                                  ariaLabel="Mesh Rows"
                                  onChange={(v) => {
                                    updateLayer(
                                      layer.id,
                                      (l) => {
                                        const total = l.settings.meshCols * v;
                                        const stops = [...l.stops];
                                        while (stops.length < total) {
                                          const [r, g, b] = hsvToRgb(Math.random(), 0.72, 0.92);
                                          stops.push({ r, g, b, a: 1, pos: 50 });
                                        }
                                        return {
                                          ...l,
                                          stops: stops.slice(0, total),
                                          settings: {
                                            ...l.settings,
                                            meshRows: v,
                                            meshPoints: ensureMeshPoints(l.settings.meshCols, v),
                                            activeStopIdx: Math.min(l.settings.activeStopIdx, total - 1),
                                          },
                                        };
                                      },
                                      true
                                    );
                                  }}
                                />
                              </div>
                            </div>
                            <div className="flex items-center gap-1.5">
                              <button
                                type="button"
                                data-testid="chroma-mesh-warp-btn"
                                onClick={() =>
                                  updateLayer(
                                    layer.id,
                                    (l) => ({
                                      ...l,
                                      settings: {
                                        ...l.settings,
                                        meshPoints: ensureMeshPoints(
                                          l.settings.meshCols,
                                          l.settings.meshRows,
                                          undefined,
                                          14
                                        ),
                                      },
                                    }),
                                    true
                                  )
                                }
                                className="flex-1 h-6 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] text-[10px] font-medium flex items-center justify-center gap-1"
                              >
                                <Shuffle className="w-3 h-3" /> Warp Mesh
                              </button>
                              <button
                                type="button"
                                data-testid="chroma-mesh-reset-btn"
                                onClick={() =>
                                  updateLayer(
                                    layer.id,
                                    (l) => ({
                                      ...l,
                                      settings: {
                                        ...l.settings,
                                        meshPoints: ensureMeshPoints(
                                          l.settings.meshCols,
                                          l.settings.meshRows
                                        ),
                                      },
                                    }),
                                    true
                                  )
                                }
                                className="flex-1 h-6 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] text-[10px] font-medium flex items-center justify-center gap-1"
                              >
                                <RotateCcw className="w-3 h-3" /> Reset Grid
                              </button>
                            </div>
                          </div>
                        )}

                        {layer.type === 'aurora' && (
                          <div className="space-y-2.5 p-2 rounded-xl bg-black/[0.03] dark:bg-white/[0.04]">
                            {/* Aurora Style Sub-Presets */}
                            <div className="space-y-1">
                              <span className="text-[10px] font-semibold uppercase tracking-wider text-[#86868B]">
                                Aurora Physics Mode
                              </span>
                              <div className="grid grid-cols-2 gap-1">
                                {AURORA_STYLE_PRESETS.map((mode) => {
                                  const isMatch =
                                    layer.settings.waves === mode.waves &&
                                    (layer.settings.softness ?? 46) === mode.softness &&
                                    (layer.settings.distortion ?? 58) === mode.distortion;
                                  return (
                                    <button
                                      key={mode.id}
                                      type="button"
                                      data-testid={`chroma-aurora-mode-${mode.id}`}
                                      onClick={() =>
                                        updateLayer(
                                          layer.id,
                                          (l) => ({
                                            ...l,
                                            settings: {
                                              ...l.settings,
                                              waves: mode.waves,
                                              brightness: mode.brightness,
                                              complexity: mode.complexity,
                                              speed: mode.speed,
                                              softness: mode.softness,
                                              distortion: mode.distortion,
                                              angle: mode.angle,
                                            },
                                          }),
                                          true
                                        )
                                      }
                                      className={`h-6 px-2 rounded-lg text-[10px] font-medium transition-colors truncate ${
                                        isMatch
                                          ? 'bg-[#007AFF] text-white'
                                          : 'bg-black/[0.05] dark:bg-white/[0.07] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                                      }`}
                                    >
                                      {mode.label}
                                    </button>
                                  );
                                })}
                              </div>
                            </div>

                            <div className="grid grid-cols-2 gap-2">
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Waves</span>
                                  <span className="font-mono tabular-nums">{layer.settings.waves}</span>
                                </div>
                                <StudioSlider
                                  min={1}
                                  max={8}
                                  value={layer.settings.waves}
                                  ariaLabel="Aurora Waves"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, waves: v },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Brightness</span>
                                  <span className="font-mono tabular-nums">{layer.settings.brightness}%</span>
                                </div>
                                <StudioSlider
                                  min={20}
                                  max={100}
                                  value={layer.settings.brightness}
                                  ariaLabel="Aurora Brightness"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, brightness: v },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Complexity</span>
                                  <span className="font-mono tabular-nums">{layer.settings.complexity}</span>
                                </div>
                                <StudioSlider
                                  min={10}
                                  max={100}
                                  value={layer.settings.complexity}
                                  ariaLabel="Aurora Complexity"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, complexity: v },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Flow Speed</span>
                                  <span className="font-mono tabular-nums">{layer.settings.speed}</span>
                                </div>
                                <StudioSlider
                                  min={10}
                                  max={100}
                                  value={layer.settings.speed}
                                  ariaLabel="Aurora Speed"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, speed: v },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Curtain Softness</span>
                                  <span className="font-mono tabular-nums">{layer.settings.softness ?? 46}%</span>
                                </div>
                                <StudioSlider
                                  min={0}
                                  max={100}
                                  value={layer.settings.softness ?? 46}
                                  ariaLabel="Aurora Softness"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, softness: v },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-1">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Ray Shimmer</span>
                                  <span className="font-mono tabular-nums">{layer.settings.distortion ?? 58}%</span>
                                </div>
                                <StudioSlider
                                  min={0}
                                  max={100}
                                  value={layer.settings.distortion ?? 58}
                                  ariaLabel="Aurora Ray Shimmer"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, distortion: v },
                                    }))
                                  }
                                />
                              </div>
                            </div>

                            {/* Night Sky Base Backdrop Toggle + Color Picker */}
                            <div className="flex items-center justify-between pt-1 border-t border-black/[0.06] dark:border-white/[0.08]">
                              <span className="text-[10px] text-[#86868B]">Night Sky Backdrop</span>
                              <div className="flex items-center gap-2">
                                {layer.settings.useBlobBg && (
                                  <input
                                    type="color"
                                    aria-label="Aurora Night Sky Color"
                                    value={layer.settings.blobBgHex || '#050816'}
                                    onChange={(e) =>
                                      updateLayer(layer.id, (l) => ({
                                        ...l,
                                        settings: { ...l.settings, blobBgHex: e.target.value },
                                      }))
                                    }
                                    className="w-5 h-5 rounded cursor-pointer border-0 bg-transparent"
                                  />
                                )}
                                <button
                                  type="button"
                                  role="switch"
                                  aria-checked={layer.settings.useBlobBg}
                                  data-testid="chroma-aurora-backdrop-toggle"
                                  onClick={() =>
                                    updateLayer(
                                      layer.id,
                                      (l) => ({
                                        ...l,
                                        settings: {
                                          ...l.settings,
                                          useBlobBg: !l.settings.useBlobBg,
                                          blobBgHex: l.settings.blobBgHex || '#050816',
                                        },
                                      }),
                                      true
                                    )
                                  }
                                  className={`w-8 h-4.5 rounded-full transition-colors relative ${
                                    layer.settings.useBlobBg
                                      ? 'bg-[#007AFF]'
                                      : 'bg-black/15 dark:bg-white/20'
                                  }`}
                                >
                                  <span
                                    className={`absolute top-0.5 w-3.5 h-3.5 rounded-full bg-white shadow-xs transition-transform ${
                                      layer.settings.useBlobBg ? 'left-4' : 'left-0.5'
                                    }`}
                                  />
                                </button>
                              </div>
                            </div>
                          </div>
                        )}

                        {(layer.type === 'blob' || layer.type === 'liquid') && activeBlob && (
                          <div className="space-y-2 p-2 rounded-xl bg-black/[0.04] dark:bg-white/[0.04]">
                            <div className="flex items-center justify-between gap-2">
                              <span className="text-[11px] font-medium">
                                Blob #{layer.settings.activeBlobIdx + 1} of {layer.settings.blobs.length}
                              </span>
                              <div className="flex items-center gap-1">
                                <button
                                  type="button"
                                  onClick={() => {
                                    const [r, g, b] = hsvToRgb(Math.random(), 0.78, 0.94);
                                    updateLayer(
                                      layer.id,
                                      (l) => {
                                        const nextBlobs = [
                                          ...l.settings.blobs,
                                          {
                                            x: Math.round(25 + Math.random() * 50),
                                            y: Math.round(25 + Math.random() * 50),
                                            width: 48,
                                            height: 48,
                                            feather: 100,
                                            opacity: 1,
                                          },
                                        ];
                                        const nextStops = [
                                          ...l.stops,
                                          { r, g, b, a: 1, pos: 50 },
                                        ];
                                        return {
                                          ...l,
                                          stops: nextStops,
                                          settings: {
                                            ...l.settings,
                                            blobs: nextBlobs,
                                            activeBlobIdx: nextBlobs.length - 1,
                                            activeStopIdx: nextBlobs.length - 1,
                                          },
                                        };
                                      },
                                      true
                                    );
                                  }}
                                  className="h-6 px-2 rounded-md bg-[#007AFF] text-white text-[10px] font-medium flex items-center gap-0.5"
                                >
                                  <Plus className="w-3 h-3" /> Blob
                                </button>
                                {layer.settings.blobs.length > 1 && (
                                  <button
                                    type="button"
                                    onClick={() =>
                                      updateLayer(
                                        layer.id,
                                        (l) => {
                                          const bi = l.settings.activeBlobIdx;
                                          const nextBlobs = l.settings.blobs.filter((_, i) => i !== bi);
                                          const nextStops = l.stops.filter((_, i) => i !== bi);
                                          const nextIdx = Math.max(0, bi - 1);
                                          return {
                                            ...l,
                                            stops: nextStops.length ? nextStops : l.stops,
                                            settings: {
                                              ...l.settings,
                                              blobs: nextBlobs,
                                              activeBlobIdx: nextIdx,
                                              activeStopIdx: nextIdx,
                                            },
                                          };
                                        },
                                        true
                                      )
                                    }
                                    aria-label="Delete Active Blob"
                                    className="h-6 w-6 rounded-md text-[#86868B] hover:text-[#FF3B30] flex items-center justify-center"
                                  >
                                    <Trash2 className="w-3 h-3" />
                                  </button>
                                )}
                              </div>
                            </div>

                            <div className="grid grid-cols-2 gap-2">
                              <div className="space-y-0.5">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Width</span>
                                  <span className="font-mono">{activeBlob.width}%</span>
                                </div>
                                <StudioSlider
                                  min={10}
                                  max={120}
                                  value={activeBlob.width}
                                  ariaLabel="Blob Width"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: {
                                        ...l.settings,
                                        blobs: l.settings.blobs.map((b, i) =>
                                          i === l.settings.activeBlobIdx ? { ...b, width: v } : b
                                        ),
                                      },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-0.5">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Height</span>
                                  <span className="font-mono">{activeBlob.height}%</span>
                                </div>
                                <StudioSlider
                                  min={10}
                                  max={120}
                                  value={activeBlob.height}
                                  ariaLabel="Blob Height"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: {
                                        ...l.settings,
                                        blobs: l.settings.blobs.map((b, i) =>
                                          i === l.settings.activeBlobIdx ? { ...b, height: v } : b
                                        ),
                                      },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-0.5">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Feather</span>
                                  <span className="font-mono">{activeBlob.feather}%</span>
                                </div>
                                <StudioSlider
                                  min={5}
                                  max={100}
                                  value={activeBlob.feather}
                                  ariaLabel="Blob Feather"
                                  onChange={(v) =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: {
                                        ...l.settings,
                                        blobs: l.settings.blobs.map((b, i) =>
                                          i === l.settings.activeBlobIdx ? { ...b, feather: v } : b
                                        ),
                                      },
                                    }))
                                  }
                                />
                              </div>
                              <div className="space-y-0.5">
                                <div className="flex justify-between text-[10px] text-[#86868B]">
                                  <span>Base BG</span>
                                  <input
                                    type="checkbox"
                                    checked={layer.settings.useBlobBg}
                                    onChange={(e) =>
                                      updateLayer(
                                        layer.id,
                                        (l) => ({
                                          ...l,
                                          settings: { ...l.settings, useBlobBg: e.target.checked },
                                        }),
                                        true
                                      )
                                    }
                                    aria-label="Enable Blob Base Background"
                                  />
                                </div>
                                {layer.settings.useBlobBg && (
                                  <input
                                    type="color"
                                    value={layer.settings.blobBgHex || '#000000'}
                                    onChange={(e) =>
                                      updateLayer(layer.id, (l) => ({
                                        ...l,
                                        settings: { ...l.settings, blobBgHex: e.target.value },
                                      }))
                                    }
                                    aria-label="Blob Base Color"
                                    className="w-full h-6 rounded cursor-pointer border-0 bg-transparent"
                                  />
                                )}
                              </div>
                            </div>
                          </div>
                        )}

                        {/* Multi-Stop Gradient Track + 5-Mode Harmony & Stop Utilities */}
                        <div className="space-y-2 pt-1">
                          <div className="flex items-center justify-between gap-1">
                            <span className="text-[11px] font-medium text-[#6E6E73] dark:text-[#98989D]">
                              {layer.type === 'mesh'
                                ? `Mesh Nodes (${layer.stops.length})`
                                : `Color Stops (${layer.stops.length})`}
                            </span>
                            <div className="flex items-center gap-1">
                              <select
                                aria-label="Color Harmony Rule"
                                data-testid="chroma-harmony-select"
                                value={harmonyMode}
                                onChange={(e) => {
                                  const nextMode = e.target.value as ChromaHarmonyMode;
                                  setHarmonyMode(nextMode);
                                  handleAutoHarmony(nextMode);
                                }}
                                className="h-6 px-1.5 rounded-md bg-black/[0.05] dark:bg-white/[0.08] text-[10px] font-medium text-[#1D1D1F] dark:text-white focus:outline-none"
                              >
                                <option value="analogous">Analogous</option>
                                <option value="triadic">Triadic</option>
                                <option value="complementary">Complementary</option>
                                <option value="split-complementary">Split-Comp</option>
                                <option value="monochromatic">Monochrome</option>
                              </select>
                              <button
                                type="button"
                                data-testid="chroma-auto-harmony-btn"
                                onClick={() => handleAutoHarmony()}
                                title="Generate Color Harmony (H)"
                                className="h-6 px-2 rounded-md bg-[#007AFF]/12 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF] hover:text-white text-[10px] font-semibold flex items-center gap-1 transition-colors"
                              >
                                <Sparkles className="w-3 h-3" /> Harmony
                              </button>
                            </div>
                          </div>

                          {/* Stop Quick Action Bar (Reverse / Distribute / + Stop) */}
                          {layer.type !== 'mesh' && layer.type !== 'blob' && layer.type !== 'liquid' && (
                            <div className="flex items-center justify-between gap-1">
                              <div className="flex items-center gap-1">
                                <button
                                  type="button"
                                  data-testid="chroma-reverse-stops-btn"
                                  onClick={handleReverseStops}
                                  title="Reverse Stop Order"
                                  className="h-6 px-2 rounded-md bg-black/[0.04] dark:bg-white/[0.07] hover:bg-black/[0.08] text-[10px] font-medium text-[#1D1D1F] dark:text-white"
                                >
                                  ⇄ Reverse
                                </button>
                                <button
                                  type="button"
                                  data-testid="chroma-distribute-stops-btn"
                                  onClick={handleDistributeStops}
                                  title="Distribute Stops Evenly (0% - 100%)"
                                  className="h-6 px-2 rounded-md bg-black/[0.04] dark:bg-white/[0.07] hover:bg-black/[0.08] text-[10px] font-medium text-[#1D1D1F] dark:text-white"
                                >
                                  Distribute
                                </button>
                              </div>
                              <button
                                type="button"
                                data-testid="chroma-add-stop-btn"
                                onClick={handleAddInterpolatedStop}
                                title="Insert Interpolated Color Stop"
                                className="h-6 px-2 rounded-md bg-black/[0.04] dark:bg-white/[0.07] hover:bg-black/[0.08] text-[10px] font-medium text-[#007AFF] dark:text-[#0A84FF] flex items-center gap-0.5"
                              >
                                <Plus className="w-3 h-3" /> Stop
                              </button>
                            </div>
                          )}

                          {layer.type === 'mesh' ? (
                            <div
                              className="grid gap-1.5"
                              style={{
                                gridTemplateColumns: `repeat(${Math.max(2, layer.settings.meshCols)}, minmax(0, 1fr))`,
                              }}
                            >
                              {layer.stops.map((s, idx) => (
                                <button
                                  key={idx}
                                  type="button"
                                  onClick={() =>
                                    updateLayer(layer.id, (l) => ({
                                      ...l,
                                      settings: { ...l.settings, activeStopIdx: idx },
                                    }))
                                  }
                                  aria-label={`Select Mesh Node ${idx + 1}`}
                                  style={{
                                    backgroundColor: `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a})`,
                                  }}
                                  className={`h-7 rounded-lg border-2 transition-transform ${
                                    idx === activeStopIndex
                                      ? 'border-white ring-2 ring-[#007AFF] scale-105'
                                      : 'border-black/15 dark:border-white/20'
                                  }`}
                                />
                              ))}
                            </div>
                          ) : (
                            <div
                              ref={stopTrackRef}
                              onClick={(e) => {
                                if (layer.type === 'blob' || layer.type === 'liquid') return;
                                if (!stopTrackRef.current) return;
                                const rect = stopTrackRef.current.getBoundingClientRect();
                                const pos = Math.round(
                                  clampNum(((e.clientX - rect.left) / rect.width) * 100, 0, 100)
                                );
                                updateLayer(
                                  layer.id,
                                  (l) => {
                                    const interp = interpolateStopAtPosition(l.stops, pos);
                                    return {
                                      ...l,
                                      stops: [...l.stops, interp],
                                      settings: { ...l.settings, activeStopIdx: l.stops.length },
                                    };
                                  },
                                  true
                                );
                              }}
                              className="relative h-6 rounded-lg chroma-checker border border-black/15 dark:border-white/20 cursor-crosshair"
                            >
                              <div
                                className="absolute inset-0 rounded-lg pointer-events-none"
                                style={{
                                  backgroundImage: `linear-gradient(90deg, ${[...layer.stops]
                                    .sort((a, b) => a.pos - b.pos)
                                    .map(
                                      (s) =>
                                        `rgba(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)},${s.a}) ${s.pos}%`
                                    )
                                    .join(', ')})`,
                                }}
                              />
                              {layer.stops.map((s, idx) => {
                                const isSel = idx === activeStopIndex;
                                return (
                                  <button
                                    key={idx}
                                    type="button"
                                    aria-label={`Color Stop ${idx + 1}`}
                                    onClick={(e) => {
                                      e.stopPropagation();
                                      updateLayer(layer.id, (l) => ({
                                        ...l,
                                        settings: {
                                          ...l.settings,
                                          activeStopIdx: idx,
                                          activeBlobIdx:
                                            l.type === 'blob' || l.type === 'liquid'
                                              ? Math.min(idx, l.settings.blobs.length - 1)
                                              : l.settings.activeBlobIdx,
                                        },
                                      }));
                                    }}
                                    onMouseDown={(e) => {
                                      e.stopPropagation();
                                      updateLayer(layer.id, (l) => ({
                                        ...l,
                                        settings: {
                                          ...l.settings,
                                          activeStopIdx: idx,
                                          activeBlobIdx:
                                            l.type === 'blob' || l.type === 'liquid'
                                              ? Math.min(idx, l.settings.blobs.length - 1)
                                              : l.settings.activeBlobIdx,
                                        },
                                      }));
                                      if (layer.type === 'blob' || layer.type === 'liquid') return;
                                      startPointerDrag(
                                        (cx) => {
                                          const track = stopTrackRef.current;
                                          if (!track) return;
                                          const rect = track.getBoundingClientRect();
                                          const pos = Math.round(
                                            clampNum(((cx - rect.left) / rect.width) * 100, 0, 100)
                                          );
                                          updateLayer(layer.id, (l) => ({
                                            ...l,
                                            stops: l.stops.map((st, i) =>
                                              i === idx ? { ...st, pos } : st
                                            ),
                                          }));
                                        },
                                        () => commitHistory(layersRef.current, activeLayerId)
                                      );
                                    }}
                                    onTouchStart={(e) => {
                                      e.stopPropagation();
                                      updateLayer(layer.id, (l) => ({
                                        ...l,
                                        settings: {
                                          ...l.settings,
                                          activeStopIdx: idx,
                                          activeBlobIdx:
                                            l.type === 'blob' || l.type === 'liquid'
                                              ? Math.min(idx, l.settings.blobs.length - 1)
                                              : l.settings.activeBlobIdx,
                                        },
                                      }));
                                      if (layer.type === 'blob' || layer.type === 'liquid') return;
                                      startPointerDrag(
                                        (cx) => {
                                          const track = stopTrackRef.current;
                                          if (!track) return;
                                          const rect = track.getBoundingClientRect();
                                          const pos = Math.round(
                                            clampNum(((cx - rect.left) / rect.width) * 100, 0, 100)
                                          );
                                          updateLayer(layer.id, (l) => ({
                                            ...l,
                                            stops: l.stops.map((st, i) =>
                                              i === idx ? { ...st, pos } : st
                                            ),
                                          }));
                                        },
                                        () => commitHistory(layersRef.current, activeLayerId)
                                      );
                                    }}
                                    style={{
                                      left: `${s.pos}%`,
                                      backgroundColor: `rgb(${Math.round(s.r)},${Math.round(s.g)},${Math.round(s.b)})`,
                                    }}
                                    className={`absolute top-1/2 -translate-x-1/2 -translate-y-1/2 w-5 h-7 rounded-md border-2 shadow-sm transition-transform touch-none ${
                                      isSel
                                        ? 'border-white ring-2 ring-[#007AFF] z-20 scale-110'
                                        : 'border-white/90 z-10'
                                    }`}
                                  />
                                );
                              })}
                            </div>
                          )}
                        </div>

                        {/* Pro 2D HSV Color Picker */}
                        <div className="space-y-2 pt-1">
                          {/* Saturation / Value Square */}
                          <div
                            ref={svBoxRef}
                            onMouseDown={(e) => {
                              handleSvPointer(e.clientX, e.clientY);
                              startPointerDrag(handleSvPointer, () =>
                                commitHistory(layersRef.current, activeLayerId)
                              );
                            }}
                            onTouchStart={(e) => {
                              const t = e.touches[0];
                              if (!t) return;
                              handleSvPointer(t.clientX, t.clientY);
                              startPointerDrag(handleSvPointer, () =>
                                commitHistory(layersRef.current, activeLayerId)
                              );
                            }}
                            style={{
                              backgroundColor: `hsl(${Math.round(displayHue * 360)}, 100%, 50%)`,
                            }}
                            className="relative h-28 w-full rounded-xl overflow-hidden cursor-crosshair border border-black/15 dark:border-white/15 select-none touch-none"
                          >
                            <div
                              className="absolute inset-0"
                              style={{
                                backgroundImage: 'linear-gradient(to right, #ffffff, transparent)',
                              }}
                            />
                            <div
                              className="absolute inset-0"
                              style={{
                                backgroundImage: 'linear-gradient(to top, #000000, transparent)',
                              }}
                            />
                            <div
                              style={{
                                left: `${activeSat * 100}%`,
                                top: `${(1 - activeVal) * 100}%`,
                                backgroundColor: `rgb(${Math.round(activeStop.r)},${Math.round(activeStop.g)},${Math.round(activeStop.b)})`,
                              }}
                              className="absolute -translate-x-1/2 -translate-y-1/2 w-4 h-4 rounded-full border-2 border-white shadow-md pointer-events-none"
                            />
                          </div>

                          {/* Hue Slider Track */}
                          <div
                            ref={hueTrackRef}
                            onMouseDown={(e) => {
                              handleHuePointer(e.clientX);
                              startPointerDrag(
                                (cx) => handleHuePointer(cx),
                                () => commitHistory(layersRef.current, activeLayerId)
                              );
                            }}
                            onTouchStart={(e) => {
                              const t = e.touches[0];
                              if (!t) return;
                              handleHuePointer(t.clientX);
                              startPointerDrag(
                                (cx) => handleHuePointer(cx),
                                () => commitHistory(layersRef.current, activeLayerId)
                              );
                            }}
                            style={{
                              backgroundImage:
                                'linear-gradient(to right, #ff0000, #ffff00, #00ff00, #00ffff, #0000ff, #ff00ff, #ff0000)',
                            }}
                            className="relative h-4 rounded-full cursor-pointer border border-black/15 dark:border-white/15 touch-none"
                          >
                            <div
                              style={{ left: `${displayHue * 100}%` }}
                              className="absolute top-1/2 -translate-x-1/2 -translate-y-1/2 w-4 h-4 rounded-full bg-white border border-black/25 shadow-sm pointer-events-none"
                            />
                          </div>

                          {/* Alpha Slider Track */}
                          <div
                            ref={alphaTrackRef}
                            onMouseDown={(e) => {
                              handleAlphaPointer(e.clientX);
                              startPointerDrag(
                                (cx) => handleAlphaPointer(cx),
                                () => commitHistory(layersRef.current, activeLayerId)
                              );
                            }}
                            onTouchStart={(e) => {
                              const t = e.touches[0];
                              if (!t) return;
                              handleAlphaPointer(t.clientX);
                              startPointerDrag(
                                (cx) => handleAlphaPointer(cx),
                                () => commitHistory(layersRef.current, activeLayerId)
                              );
                            }}
                            className="relative h-4 rounded-full chroma-checker cursor-pointer border border-black/15 dark:border-white/15 overflow-hidden touch-none"
                          >
                            <div
                              className="absolute inset-0 pointer-events-none"
                              style={{
                                backgroundImage: `linear-gradient(to right, rgba(${Math.round(activeStop.r)},${Math.round(activeStop.g)},${Math.round(activeStop.b)},0), rgb(${Math.round(activeStop.r)},${Math.round(activeStop.g)},${Math.round(activeStop.b)}))`,
                              }}
                            />
                            <div
                              style={{ left: `${activeStop.a * 100}%` }}
                              className="absolute top-1/2 -translate-x-1/2 -translate-y-1/2 w-4 h-4 rounded-full bg-white border border-black/25 shadow-sm pointer-events-none"
                            />
                          </div>

                          {/* Hex + Stop Position + Alpha Numeric Inputs */}
                          <div className="grid grid-cols-[1fr_64px_64px_28px] gap-1 items-center">
                            <label className="flex items-center gap-1 h-8 px-2 rounded-lg bg-black/[0.04] dark:bg-white/[0.07] border border-black/[0.08] dark:border-white/[0.12]">
                              <span className="text-[11px] font-mono text-[#86868B]">#</span>
                              <input
                                type="text"
                                aria-label="Stop Hex Color"
                                value={rgbToHex(activeStop.r, activeStop.g, activeStop.b)}
                                onChange={(e) => {
                                  const rgb = hexToRgb(e.target.value);
                                  if (rgb) updateActiveStop({ r: rgb[0], g: rgb[1], b: rgb[2] }, true);
                                }}
                                className="w-full bg-transparent text-[11px] font-mono uppercase text-[#1D1D1F] dark:text-white focus:outline-none"
                              />
                            </label>

                            <label
                              title="Stop Position (%)"
                              className="flex items-center justify-between h-8 px-1.5 rounded-lg bg-black/[0.04] dark:bg-white/[0.07] border border-black/[0.08] dark:border-white/[0.12]"
                            >
                              <input
                                type="number"
                                min={0}
                                max={100}
                                disabled={
                                  layer.type === 'mesh' ||
                                  layer.type === 'blob' ||
                                  layer.type === 'liquid'
                                }
                                aria-label="Stop Position Percent"
                                value={Math.round(activeStop.pos)}
                                onChange={(e) =>
                                  updateActiveStop(
                                    { pos: clampNum(Number(e.target.value) || 0, 0, 100) },
                                    true
                                  )
                                }
                                className="w-full bg-transparent text-[11px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none disabled:opacity-40 [appearance:textfield] [&::-webkit-outer-spin-button]:appearance-none [&::-webkit-inner-spin-button]:appearance-none"
                              />
                              <span className="text-[9px] text-[#86868B] shrink-0">P%</span>
                            </label>

                            <label
                              title="Stop Opacity (%)"
                              className="flex items-center justify-between h-8 px-1.5 rounded-lg bg-black/[0.04] dark:bg-white/[0.07] border border-black/[0.08] dark:border-white/[0.12]"
                            >
                              <input
                                type="number"
                                min={0}
                                max={100}
                                aria-label="Stop Alpha Percent"
                                value={Math.round(activeStop.a * 100)}
                                onChange={(e) =>
                                  updateActiveStop(
                                    { a: clampNum(Number(e.target.value) || 0, 0, 100) / 100 },
                                    true
                                  )
                                }
                                className="w-full bg-transparent text-[11px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none [appearance:textfield] [&::-webkit-outer-spin-button]:appearance-none [&::-webkit-inner-spin-button]:appearance-none"
                              />
                              <span className="text-[9px] text-[#86868B] shrink-0">A%</span>
                            </label>

                            <button
                              type="button"
                              onClick={handleDeleteActiveStop}
                              disabled={layer.stops.length <= 2 || layer.type === 'mesh'}
                              title="Delete Active Stop (⌫)"
                              aria-label="Delete Active Color Stop"
                              className="h-8 w-7 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#FF3B30] hover:bg-black/[0.05] dark:hover:bg-white/[0.08] disabled:opacity-25 transition-colors"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                            </button>
                          </div>
                        </div>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </aside>
        </div>
      </div>

      {/* 15-Platform Developer Handoff & Multi-Asset Export Sub-Modal */}
      {handoffOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Developer Handoff and Export"
          data-testid="chroma-handoff-modal"
          className="fixed inset-0 z-[75] flex items-center justify-center p-3 sm:p-6 bg-black/55"
          onMouseDown={(e) => {
            if (e.target === e.currentTarget) setHandoffOpen(false);
          }}
        >
          <div className="w-full max-w-[840px] max-h-[82vh] mac-glass-window rounded-2xl overflow-hidden flex flex-col text-[#1D1D1F] dark:text-[#F5F5F7]">
            <div className="bg-white/55 dark:bg-[#1C1C1E]/60 border-b border-black/[0.08] dark:border-white/[0.1] px-4 py-3 flex items-center justify-between gap-2 shrink-0">
              <div className="flex items-center gap-2">
                <Code2 className="w-4 h-4 text-[#007AFF] dark:text-[#0A84FF]" />
                <span className="text-[14px] font-semibold">
                  15-Platform Developer Handoff &amp; Export
                </span>
              </div>
              <button
                type="button"
                onClick={() => setHandoffOpen(false)}
                aria-label="Close Developer Handoff"
                className="h-7 w-7 rounded-lg flex items-center justify-center text-[#86868B] hover:bg-black/5 dark:hover:bg-white/10"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Platform Tabs */}
            <div className="px-4 py-2.5 border-b border-black/[0.08] dark:border-white/[0.1] flex flex-wrap gap-1.5 shrink-0">
              {HANDOFF_TABS.map((t) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setHandoffTab(t.id)}
                  className={`h-7 px-2.5 rounded-lg text-[11px] font-medium transition-colors ${
                    handoffTab === t.id
                      ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                      : 'bg-black/[0.05] dark:bg-white/[0.08] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>

            {/* Code Block */}
            <div className="flex-1 studio-scroll p-4">
              <pre className="p-4 rounded-xl bg-[#141416] text-[#E5E5EA] font-mono text-[12px] leading-relaxed overflow-x-auto border border-white/10">
                <code>{handoffCode}</code>
              </pre>
            </div>

            {/* Export Actions Footer */}
            <div className="px-4 py-3 border-t border-black/[0.08] dark:border-white/[0.1] flex flex-wrap items-center justify-between gap-2 shrink-0">
              <div className="flex flex-wrap items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => handleDownloadRaster('png')}
                  className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[12px] font-medium flex items-center gap-1.5 transition-colors"
                >
                  <Download className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>PNG (1080p)</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleDownloadRaster('jpeg')}
                  className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[12px] font-medium flex items-center gap-1.5 transition-colors"
                >
                  <Download className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>JPG</span>
                </button>
                <button
                  type="button"
                  onClick={handleDownloadSvg}
                  className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[12px] font-medium flex items-center gap-1.5 transition-colors"
                >
                  <Download className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>SVG</span>
                </button>
                <button
                  type="button"
                  onClick={() =>
                    handleExportWorkspaceJson(activeLayer?.name || 'chroma-work', layersRef.current, shape)
                  }
                  className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[12px] font-medium flex items-center gap-1.5 transition-colors"
                >
                  <FileJson className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
                  <span>JSON</span>
                </button>
                <button
                  type="button"
                  data-testid="chroma-export-zip-btn"
                  onClick={handleDownloadZipBundle}
                  title="Download ZIP bundle containing 1080p PNG, SVG, CSS, Tailwind, SwiftUI, Compose & JSON"
                  className="h-8 px-2.5 rounded-lg bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF] hover:text-white text-[12px] font-semibold flex items-center gap-1.5 transition-colors"
                >
                  <Archive className="w-3.5 h-3.5" />
                  <span>ZIP Bundle</span>
                </button>
              </div>

              <button
                type="button"
                onClick={() => void handleCopyCode()}
                className="h-8 px-3.5 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white text-[12px] font-semibold flex items-center gap-1.5 transition-colors"
              >
                {copiedCode ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
                <span>{copiedCode ? 'Copied' : 'Copy Code'}</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
