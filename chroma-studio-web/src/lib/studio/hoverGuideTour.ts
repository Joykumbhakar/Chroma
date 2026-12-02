export type HoverGuideCategory =
  | 'Navigation'
  | 'Transform'
  | 'Vector'
  | 'Insert'
  | 'Layout'
  | 'Style'
  | 'Studio'
  | 'Export';

export type HoverGuideDemoKind =
  | 'select'
  | 'pan'
  | 'vector'
  | 'shape'
  | 'align'
  | 'mask'
  | 'chroma'
  | 'tokens'
  | 'grid'
  | 'minimap'
  | 'history'
  | 'export'
  | 'proto'
  | 'command';

export interface HoverGuideToolEntry {
  id: string;
  name: string;
  shortcut?: string;
  category: HoverGuideCategory;
  summary: string;
  tip: string;
  demoKind: HoverGuideDemoKind;
}

export const HOVER_GUIDE_STORAGE_KEY = 'nexgen_hover_guide_enabled_v1';

export const HOVER_GUIDE_TOOLS: Record<string, HoverGuideToolEntry> = {
  select: {
    id: 'select',
    name: 'Move / Select Tool',
    shortcut: 'V',
    category: 'Transform',
    summary: 'Select, reposition, resize, marquee-select layers, and drag 4-corner radius handles.',
    tip: 'Right-click any layer for Merge, Mask, Copy Style, and Prototype Link actions.',
    demoKind: 'select',
  },
  pan: {
    id: 'pan',
    name: 'Hand Pan Tool',
    shortcut: 'H',
    category: 'Navigation',
    summary: 'Glide smoothly across the infinite workspace without accidentally moving artboards.',
    tip: 'Hold Spacebar at any moment to pan temporarily from any active tool.',
    demoKind: 'pan',
  },
  'all-tools': {
    id: 'all-tools',
    name: 'All 11 Canvas Tools',
    shortcut: 'A · B · P',
    category: 'Vector',
    summary: 'Switch between Scale (U), Vector Points (A), Pen (B), Pencil (P), Eyedropper (D), and Comment Pins (M).',
    tip: 'Every canvas tool also responds to single-key shortcuts while working.',
    demoKind: 'vector',
  },
  pen: {
    id: 'pen',
    name: 'Vector Pen Tool',
    shortcut: 'B',
    category: 'Vector',
    summary: 'Plot crisp custom vector polygons and paths point-by-point directly on any frame.',
    tip: 'Click the starting anchor or press Enter to close and commit the vector path.',
    demoKind: 'vector',
  },
  draw: {
    id: 'draw',
    name: 'Freehand Pencil',
    shortcut: 'P',
    category: 'Vector',
    summary: 'Sketch organic strokes, annotations, and callout arrows directly over your design.',
    tip: 'Adjust stroke thickness and brush ink live from the right inspector.',
    demoKind: 'vector',
  },
  eyedropper: {
    id: 'eyedropper',
    name: 'Color Eyedropper',
    shortcut: 'D',
    category: 'Style',
    summary: 'Sample any exact pixel color from the canvas with a live magnified color badge.',
    tip: 'Automatically applies the sampled hex to your selected layer and copies it.',
    demoKind: 'chroma',
  },
  eraser: {
    id: 'eraser',
    name: 'Layer Eraser',
    shortcut: 'E',
    category: 'Transform',
    summary: 'Click or swipe across unwanted elements to remove them instantly from the artboard.',
    tip: 'Press ⌘Z at any time to restore an erased layer cleanly.',
    demoKind: 'select',
  },
  zoom: {
    id: 'zoom',
    name: 'Canvas Zoom Tool',
    shortcut: 'Z',
    category: 'Navigation',
    summary: 'Click anywhere on the canvas to zoom in around the cursor, or Option+Click to zoom out.',
    tip: 'Press ⇧1 to fit all screen frames cleanly inside your viewport.',
    demoKind: 'pan',
  },
  proto: {
    id: 'proto',
    name: 'Prototype Link Mode',
    shortcut: 'K',
    category: 'Studio',
    summary: 'Wire interactive navigation flows from buttons and cards directly to destination frames.',
    tip: 'Press ⌘P to test every wired hotspot inside the live interactive iPhone player.',
    demoKind: 'proto',
  },
  artboard: {
    id: 'artboard',
    name: 'Add Screen Frame',
    shortcut: 'F',
    category: 'Insert',
    summary: 'Insert a new iOS, iPad, or Desktop artboard frame beside your current screens.',
    tip: 'Pick device dimensions or toggle Layout Grids in the right Artboard Inspector.',
    demoKind: 'grid',
  },
  rect: {
    id: 'rect',
    name: 'Rectangle Shape',
    shortcut: 'R',
    category: 'Insert',
    summary: 'Drop a crisp vector rectangle card into the active screen frame.',
    tip: 'Drag any blue corner dot on-canvas to sculpt rounded corners smoothly.',
    demoKind: 'shape',
  },
  circle: {
    id: 'circle',
    name: 'Circle / Avatar Shape',
    shortcut: 'C',
    category: 'Insert',
    summary: 'Insert a geometric circle ideal for avatars, icon badges, and status indicators.',
    tip: 'Use the Mask tool (⌘M) to clip photos cleanly inside circles.',
    demoKind: 'shape',
  },
  'more-shapes': {
    id: 'more-shapes',
    name: 'Parametric Shape Library',
    category: 'Insert',
    summary: 'Insert Stars, Hexagons, Triangles, Capsules, Donut Rings, Lines, and Arrows.',
    tip: 'Press A on any polygon to edit individual vertex points directly on screen.',
    demoKind: 'shape',
  },
  text: {
    id: 'text',
    name: 'Editable Typography',
    shortcut: 'T',
    category: 'Insert',
    summary: 'Add crisp editable text layers with full font, weight, tracking, and line-height controls.',
    tip: 'Import custom .otf or .ttf fonts from the NexGen project menu anytime.',
    demoKind: 'shape',
  },
  image: {
    id: 'image',
    name: 'Import Image Asset',
    shortcut: 'I',
    category: 'Insert',
    summary: 'Place PNG, JPEG, WebP, or SVG graphics onto your active frame with crop and mask support.',
    tip: 'Select an image and choose Crop or Quick Shape Mask to frame it cleanly.',
    demoKind: 'mask',
  },
  align: {
    id: 'align',
    name: 'Auto-Align & Smart Pack',
    shortcut: '⌥A/H/D',
    category: 'Layout',
    summary: 'Align layers to the active frame or selection, distribute evenly, or run Auto-Layout & Repeat Grid.',
    tip: 'Select 2+ layers for Tidy Row/Stack/Grid packing, or 1 layer to Repeat Grid clone.',
    demoKind: 'align',
  },
  mask: {
    id: 'mask',
    name: 'Shape & Layer Masking',
    shortcut: '⌘M',
    category: 'Layout',
    summary: 'Clip images and cards into Circles, Capsules, Stars, or custom multi-layer mask silhouettes.',
    tip: 'Invert or release any mask non-destructively with ⇧⌘M.',
    demoKind: 'mask',
  },
  chroma: {
    id: 'chroma',
    name: 'Chroma Gradient Studio',
    shortcut: '⇧C',
    category: 'Style',
    summary: 'Craft 7-engine multi-layer shaders (Ribbon Field, Aurora, Mesh, Liquid, Blob) and export CSS/Code.',
    tip: 'Send rendered gradients directly to your selected shape or active artboard background.',
    demoKind: 'chroma',
  },
  tokens: {
    id: 'tokens',
    name: 'Design Tokens & WCAG Audit',
    shortcut: '⇧T',
    category: 'Style',
    summary: 'Apply Apple HIG semantic color & typography tokens, remap themes, and auto-fix WCAG contrast.',
    tip: 'Run a live contrast scan to fix low-contrast text across all frames in one click.',
    demoKind: 'tokens',
  },
  styles: {
    id: 'styles',
    name: 'Floating Styles & Blur Window',
    shortcut: 'S',
    category: 'Style',
    summary: 'Pop out a movable macOS glass inspector for fills, frosted backdrop blur, bevels, and shadows.',
    tip: 'Use ⌥⌘C and ⌥⌘V to copy and paste complete visual styles between layers.',
    demoKind: 'chroma',
  },
  undo: {
    id: 'undo',
    name: 'Undo Action',
    shortcut: '⌘Z',
    category: 'Studio',
    summary: 'Step backward safely through your canvas edits, layout changes, and style pastes.',
    tip: 'Use Version Checkpoints (⇧S) to bookmark named milestones across sessions.',
    demoKind: 'history',
  },
  redo: {
    id: 'redo',
    name: 'Redo Action',
    shortcut: '⇧⌘Z',
    category: 'Studio',
    summary: 'Re-apply the last undone edit without losing layer hierarchy or prototype links.',
    tip: 'Every canvas operation keeps full Undo and Redo fidelity.',
    demoKind: 'history',
  },
  'version-history': {
    id: 'version-history',
    name: 'Workspace Version Checkpoints',
    shortcut: '⇧S',
    category: 'Studio',
    summary: 'Save named project snapshots with notes, filter history, download JSON, and restore safely.',
    tip: 'Restoring a checkpoint always pushes your current canvas onto Undo first.',
    demoKind: 'history',
  },
  theme: {
    id: 'theme',
    name: 'Studio Appearance Theme',
    shortcut: '⇧D',
    category: 'Studio',
    summary: 'Toggle the workspace chrome cleanly between Dark Mode and Light Mode.',
    tip: 'Your artboard designs remain untouched while inspecting in either lighting mode.',
    demoKind: 'tokens',
  },
  export: {
    id: 'export',
    name: 'Multi-Format Asset Export',
    shortcut: '⇧⌘E',
    category: 'Export',
    summary: 'Export selections or full frames as 1x–4x PNG, crisp SVG, JSON spec, or native .oscln.',
    tip: 'Right-click any layer for 1-click Quick PNG (2x) or Quick SVG downloads.',
    demoKind: 'export',
  },
  play: {
    id: 'play',
    name: 'Interactive Prototype Player',
    shortcut: '⌘P',
    category: 'Export',
    summary: 'Test your clickable screen flows inside an interactive device frame with smooth transitions.',
    tip: 'Switch between Fit, 100%, and edge-to-edge Fill inside the player toolbar.',
    demoKind: 'proto',
  },
  commands: {
    id: 'commands',
    name: 'Command Palette',
    shortcut: '⌘K',
    category: 'Studio',
    summary: 'Search and trigger any tool, shape, template, layout grid, or export right from the keyboard.',
    tip: 'Type partial keywords like "chroma", "grid", or "checkpoint" for instant access.',
    demoKind: 'command',
  },
  shortcuts: {
    id: 'shortcuts',
    name: 'Keyboard Shortcuts Guide',
    shortcut: '?',
    category: 'Studio',
    summary: 'Browse every Design Studio and Chroma Gradient shortcut in a searchable cheat sheet.',
    tip: 'Press ? anytime outside text fields to open or close the shortcut reference.',
    demoKind: 'command',
  },
  'smart-guides': {
    id: 'smart-guides',
    name: 'Smart Alignment Guides',
    shortcut: 'G',
    category: 'Layout',
    summary: 'Display live magenta edge and center snap guides while dragging elements across frames.',
    tip: 'Hold Option/Alt while hovering another layer to inspect exact redline pixel distances.',
    demoKind: 'align',
  },
  'grid-snap': {
    id: 'grid-snap',
    name: '8pt Pixel Grid Snapping',
    shortcut: '⇧G',
    category: 'Layout',
    summary: 'Snap layer positions and vector pen points automatically to an 8pt spatial rhythm.',
    tip: 'Combine with Artboard Layout Grids (⇧L) for Apple HIG-aligned mobile layouts.',
    demoKind: 'grid',
  },
  'layout-grid': {
    id: 'layout-grid',
    name: 'Layout Grid & iOS Safe Areas',
    shortcut: '⇧L',
    category: 'Layout',
    summary: 'Overlay live non-destructive 4/8/12-column grids, 8pt baselines, and iOS Dynamic Island safe areas.',
    tip: 'Deselect layers to customize column count, margins, gutters, and opacity in the inspector.',
    demoKind: 'grid',
  },
  minimap: {
    id: 'minimap',
    name: 'Infinite Canvas Minimap',
    shortcut: '⇧M',
    category: 'Navigation',
    summary: 'View all artboards at a glance, drag the viewport reticle to pan, or jump to any screen.',
    tip: 'Click any screen button along the bottom of the minimap to center it instantly.',
    demoKind: 'minimap',
  },
  'zoom-fit': {
    id: 'zoom-fit',
    name: 'Zoom to Fit All Screens',
    shortcut: '⇧1',
    category: 'Navigation',
    summary: 'Automatically center and scale the viewport so every artboard fits cleanly on screen.',
    tip: 'Press ⌘0 to return to crisp 100% pixel zoom.',
    demoKind: 'minimap',
  },
  pwa: {
    id: 'pwa',
    name: 'Install App & Offline PWA Hub',
    category: 'Studio',
    summary: 'Install NexGen Design OS as a standalone desktop or iOS app with offline app-shell caching and local auto-save.',
    tip: 'Click to trigger native installation, inspect offline cache readiness, or sync an instant device backup.',
    demoKind: 'export',
  },
};

export function getHoverGuideTool(id: string | null | undefined): HoverGuideToolEntry | null {
  if (!id) return null;
  return HOVER_GUIDE_TOOLS[id] ?? null;
}

export interface HoverRect {
  left: number;
  top: number;
  width: number;
  height: number;
}

export interface HoverGuidePosition {
  left: number;
  top: number;
  placement: 'bottom' | 'top';
  arrowX: number;
}

/**
 * Computes a viewport-clamped anchor position for the Hover Guide Tour overlay card
 * directly below (for top-toolbar tools) or above (for bottom-bar tools) the hovered control.
 */
export function computeHoverGuidePosition(
  targetRect: HoverRect,
  cardSize: { width: number; height: number },
  viewport: { width: number; height: number },
  gap = 12
): HoverGuidePosition {
  const margin = 12;
  const targetCenterX = targetRect.left + targetRect.width / 2;
  const targetBottom = targetRect.top + targetRect.height;

  const spaceBelow = viewport.height - targetBottom - margin;
  const spaceAbove = targetRect.top - margin;

  let placement: 'bottom' | 'top' = 'bottom';
  let top = targetBottom + gap;

  if (spaceBelow < cardSize.height + gap && spaceAbove >= spaceBelow) {
    placement = 'top';
    top = targetRect.top - cardSize.height - gap;
  }

  top = Math.max(margin, Math.min(viewport.height - cardSize.height - margin, top));

  const rawLeft = targetCenterX - cardSize.width / 2;
  const left = Math.max(margin, Math.min(viewport.width - cardSize.width - margin, rawLeft));

  // Clamp arrow inside the card edges so it always points smoothly to the tool
  const arrowX = Math.max(18, Math.min(cardSize.width - 18, targetCenterX - left));

  return {
    left: Math.round(left),
    top: Math.round(top),
    placement,
    arrowX: Math.round(arrowX),
  };
}

export function computeTourProgress(
  exploredIds: string[],
  totalCount = Object.keys(HOVER_GUIDE_TOOLS).length
): { explored: number; total: number; percent: number } {
  const safeTotal = Math.max(1, totalCount);
  const uniqueCount = new Set(exploredIds.filter((id) => Boolean(HOVER_GUIDE_TOOLS[id]))).size;
  const explored = Math.min(safeTotal, uniqueCount);
  const percent = Math.round((explored / safeTotal) * 100);
  return { explored, total: safeTotal, percent };
}
