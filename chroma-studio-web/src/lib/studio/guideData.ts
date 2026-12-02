export type TutorialDemoId = 'tools-blur' | 'chroma' | 'align-mask-proto' | 'command-export';

export type TutorialTryAction =
  | 'tool-hand'
  | 'tool-pen'
  | 'open-styles'
  | 'open-chroma'
  | 'open-export'
  | 'open-shortcuts';

export interface TutorialChapter {
  id: string;
  number: string;
  title: string;
  shortTitle: string;
  tagline: string;
  demoId: TutorialDemoId;
  steps: Array<{
    title: string;
    detail: string;
    keys?: string[];
  }>;
  tryLabel: string;
  tryAction: TutorialTryAction;
}

export interface ToolGuideItem {
  id: string;
  name: string;
  shortcut: string;
  category: 'Navigation' | 'Transform' | 'Vector' | 'Utility';
  summary: string;
  tip: string;
}

export interface QuickStartStep {
  step: string;
  title: string;
  detail: string;
  shortcut?: string;
}

export const QUICK_START_STEPS: QuickStartStep[] = [
  {
    step: '01',
    title: 'Start with a Frame or Template',
    detail:
      'Open the NexGen menu to launch a ready-made iOS Flow, Bento Dashboard, or blank canvas, or press F to insert a new responsive artboard.',
    shortcut: 'F',
  },
  {
    step: '02',
    title: 'Design with 11 Pro Canvas Tools',
    detail:
      'Switch effortlessly between Move (V), Hand Pan (H or Space), Vector Pen (B), Pencil (P), Eyedropper (D), and Comment Pins (M). Drag corner dots to sculpt radii.',
    shortcut: 'V / H',
  },
  {
    step: '03',
    title: 'Style with Glass Blur & Chroma Studio',
    detail:
      'Apply real macOS backdrop blur, import custom .otf/.ttf fonts, or press Shift+C to craft 7-engine multi-layer shaders in Chroma Gradient Studio.',
    shortcut: '⇧C',
  },
  {
    step: '04',
    title: 'Prototype & Export Anywhere',
    detail:
      'Wire interactive screen links with K, preview live on an interactive iPhone frame, and export crisp PNG, SVG, JSON, HTML5, or native .oscln project files.',
    shortcut: '⇧⌘E',
  },
];

export const TOOL_GUIDE_ITEMS: ToolGuideItem[] = [
  {
    id: 'select',
    name: 'Move / Select',
    shortcut: 'V',
    category: 'Transform',
    summary: 'Select, drag, resize, marquee-select, and sculpt 4-corner radius points.',
    tip: 'Right-click any selection for Merge, Mask, Align, and Prototype options.',
  },
  {
    id: 'pan',
    name: 'Hand Tool (Pan)',
    shortcut: 'H',
    category: 'Navigation',
    summary: 'Glide smoothly across the infinite workspace without moving layers.',
    tip: 'Hold Spacebar at any time to temporarily pan while using another tool.',
  },
  {
    id: 'scale',
    name: 'Proportional Scale',
    shortcut: 'U',
    category: 'Transform',
    summary: 'Lock aspect ratio automatically while scaling icons, cards, and UI groups.',
    tip: 'Great for resizing multi-layer components without stretching text or icons.',
  },
  {
    id: 'point-edit',
    name: 'Vector Points',
    shortcut: 'A',
    category: 'Vector',
    summary: 'Direct-select and drag individual vertices on polygons and custom paths.',
    tip: 'Click a shape, press A, and drag any blue anchor node to reshape its silhouette.',
  },
  {
    id: 'pen',
    name: 'Vector Pen',
    shortcut: 'B',
    category: 'Vector',
    summary: 'Plot crisp custom vector polygons and line segments point-by-point.',
    tip: 'Click the first anchor node or press Enter to close and commit your path.',
  },
  {
    id: 'draw',
    name: 'Freehand Pencil',
    shortcut: 'P',
    category: 'Vector',
    summary: 'Sketch organic annotations, arrows, and signatures directly on frames.',
    tip: 'Adjust stroke thickness and ink color from the inspector or Eyedropper.',
  },
  {
    id: 'eraser',
    name: 'Layer Eraser',
    shortcut: 'E',
    category: 'Utility',
    summary: 'Click or drag across unwanted elements to remove them immediately.',
    tip: 'Undo any accidental erase instantly with ⌘Z.',
  },
  {
    id: 'eyedropper',
    name: 'Color Eyedropper',
    shortcut: 'D',
    category: 'Utility',
    summary: 'Sample any pixel on the canvas with a live zoomed color loupe.',
    tip: 'Automatically applies the sampled hex to your active layer and copies it.',
  },
  {
    id: 'zoom',
    name: 'Zoom Tool',
    shortcut: 'Z',
    category: 'Navigation',
    summary: 'Click to zoom in around the cursor, or Option+Click to zoom out.',
    tip: 'Press ⇧1 to fit all artboards cleanly into view, or ⌘0 for 100%.',
  },
  {
    id: 'comment',
    name: 'Comment Pin',
    shortcut: 'M',
    category: 'Utility',
    summary: 'Drop numbered Apple-style review pins anywhere on a screen.',
    tip: 'Double-click the note label on any pin to edit review feedback inline.',
  },
  {
    id: 'proto',
    name: 'Prototype Link',
    shortcut: 'K',
    category: 'Utility',
    summary: 'Draw interactive navigation wires from buttons and cards to target frames.',
    tip: 'Press ⌘P to launch the live interactive iPhone prototype player.',
  },
];

export const TUTORIAL_CHAPTERS: TutorialChapter[] = [
  {
    id: 'workspace-tools',
    number: '01',
    title: 'Workspace, Corner Points & Real Blur',
    shortTitle: 'Tools & Blur',
    tagline: 'Sculpt rounded corners directly on canvas and apply live macOS frosted glass blur.',
    demoId: 'tools-blur',
    steps: [
      {
        title: 'Switch tools effortlessly',
        detail: 'Use Move (V) and Hand (H) side-by-side in the top bar, or open All Tools for Pen, Pencil, Eraser, Eyedropper, Zoom, and Comment Pins.',
        keys: ['V', 'H'],
      },
      {
        title: 'Drag 4-corner radius handles',
        detail: 'Select any shape, card, image, or component and drag a blue corner handle inward. Select All to round every layer simultaneously.',
        keys: ['⌘A'],
      },
      {
        title: 'Dial in real frosted glass blur',
        detail: 'Use the Blur slider in the right Inspector or open the floating macOS Styles window (S) to layer soft backdrop translucency.',
        keys: ['S'],
      },
    ],
    tryLabel: 'Try Hand Pan Tool',
    tryAction: 'tool-hand',
  },
  {
    id: 'chroma-studio',
    number: '02',
    title: 'Chroma Gradient & Shader Studio',
    shortTitle: 'Chroma Studio',
    tagline: 'Build multi-layer 7-engine gradients, extract image palettes, and ship 14-platform code.',
    demoId: 'chroma',
    steps: [
      {
        title: 'Launch Chroma Studio anywhere',
        detail: 'Click Chroma in the top toolbar, the Fill inspector header, or press Shift+C to open the full multi-layer gradient engine.',
        keys: ['⇧', 'C'],
      },
      {
        title: 'Stack 7 render engines + post-FX',
        detail: 'Combine Linear, Radial, Conic, Mesh, Blob, Aurora, and Liquid layers with live Grain, Halftone, or Dither post-processing and WCAG contrast checks.',
        keys: ['R'],
      },
      {
        title: 'Send directly to your Design Frame',
        detail: 'Click Insert Layer, Apply to Selection, or Set Frame BG to drop crisp high-DPI gradient fills onto your artboard, or press E for 14-platform code.',
        keys: ['E'],
      },
    ],
    tryLabel: 'Open Chroma Studio',
    tryAction: 'open-chroma',
  },
  {
    id: 'align-mask-proto',
    number: '03',
    title: 'Auto-Align, Masking & iOS Prototypes',
    shortTitle: 'Align & Flows',
    tagline: 'Snap layouts cleanly, clip layers with precision masks, and test live interactive flows.',
    demoId: 'align-mask-proto',
    steps: [
      {
        title: 'Context-aware Auto-Align & Distribute',
        detail: 'Select one layer to align relative to its Frame, or multi-select layers to align and distribute evenly via the Align toolbar menu or Option+WASD shortcuts.',
        keys: ['⌥', 'H'],
      },
      {
        title: 'Shape & Layer Masking',
        detail: 'Clip photos or cards into Circles, Capsules, Stars, or custom shapes from the Mask menu or right-click context menu. Invert or Release masks anytime.',
        keys: ['⇧⌘M'],
      },
      {
        title: 'Connect & preview live iOS flows',
        detail: 'Press K to wire any button to another artboard, then press ⌘P to interact with your prototype inside a live device frame.',
        keys: ['K', '⌘P'],
      },
    ],
    tryLabel: 'Try Vector Pen Tool',
    tryAction: 'tool-pen',
  },
  {
    id: 'command-export',
    number: '04',
    title: 'Command Palette, Shortcuts & .oscln Export',
    shortTitle: 'Export & Keys',
    tagline: 'Work at keyboard speed and export production PNG, SVG, JSON, and native .oscln files.',
    demoId: 'command-export',
    steps: [
      {
        title: 'Navigate anything with Command Palette',
        detail: 'Press ⌘K to search tools, insert shapes, open templates, import .otf/.ttf custom fonts, or trigger exports without leaving the keyboard.',
        keys: ['⌘', 'K'],
      },
      {
        title: 'Export selected layers or entire frames',
        detail: 'Open Export (⇧⌘E) to download 1x–4x PNG, clean vector SVG, raw JSON specs, or save your complete editable project as a .oscln file.',
        keys: ['⇧', '⌘', 'E'],
      },
      {
        title: 'Reference every shortcut anytime',
        detail: 'Press ? or ⌘/ from anywhere in the studio to open the searchable macOS Shortcuts Cheat Sheet covering both Canvas and Chroma Studio.',
        keys: ['?'],
      },
    ],
    tryLabel: 'Open Export Dialog',
    tryAction: 'open-export',
  },
];

export function filterToolGuideItems(items: ToolGuideItem[], query: string): ToolGuideItem[] {
  const q = query.trim().toLowerCase();
  if (!q) return items;
  return items.filter(
    (item) =>
      item.name.toLowerCase().includes(q) ||
      item.shortcut.toLowerCase().includes(q) ||
      item.category.toLowerCase().includes(q) ||
      item.summary.toLowerCase().includes(q) ||
      item.tip.toLowerCase().includes(q)
  );
}

export function getTutorialChapterById(id: string): TutorialChapter {
  return TUTORIAL_CHAPTERS.find((c) => c.id === id) ?? TUTORIAL_CHAPTERS[0];
}

export const ONBOARDING_TOUR_STORAGE_KEY = 'nexgen_onboarding_tour_seen_v1';

export type OnboardingStageId =
  | 'vector-drawer'
  | 'layer-panel'
  | 'blur-effects'
  | 'preview-export';

export type OnboardingTourAction =
  | 'try-vector-pen'
  | 'open-layers'
  | 'open-blur-styles'
  | 'launch-preview';

export interface OnboardingTourStep {
  id: OnboardingStageId;
  stepNumber: string;
  label: string;
  spotlightArea: string;
  title: string;
  description: string;
  highlights: Array<{ label: string; shortcut?: string }>;
  actionLabel: string;
  action: OnboardingTourAction;
}

export const ONBOARDING_TOUR_STEPS: OnboardingTourStep[] = [
  {
    id: 'vector-drawer',
    stepNumber: '01',
    label: 'Vector Drawer',
    spotlightArea: 'Top Toolbar · All 11 Canvas Tools',
    title: 'Draw with the Vector Drawer & Precision Tools',
    description:
      'Switch between Move (V), Hand Pan (H), Vector Pen (B), Freehand Pencil (P), Vector Points (A), Eyedropper (D), and 9 parametric shapes from the top bar or the mobile Tools sheet.',
    highlights: [
      { label: 'Vector Pen & Bézier Points', shortcut: 'B' },
      { label: 'Move & Hand Canvas Pan', shortcut: 'V · H' },
      { label: 'Freehand Pencil & Eraser', shortcut: 'P · E' },
    ],
    actionLabel: 'Try Vector Pen',
    action: 'try-vector-pen',
  },
  {
    id: 'layer-panel',
    stepNumber: '02',
    label: 'Layer Panel',
    spotlightArea: 'Left Sidebar · Assets, Icons & Layers',
    title: 'Organize Layers, UI Kits & Vector Icons',
    description:
      'Browse iOS UI Kits, 25 Brand Navs, 24 Unlock Screens, and 100 Buttons in Assets, then manage hierarchy, visibility, locks, grouping, and reordering right inside the Layer Panel.',
    highlights: [
      { label: 'Drag or tap to insert UI kits' },
      { label: 'Toggle eye visibility & lock layers', shortcut: '⌘L' },
      { label: 'Merge or Group selections', shortcut: '⌘G' },
    ],
    actionLabel: 'Open Layer Panel',
    action: 'open-layers',
  },
  {
    id: 'blur-effects',
    stepNumber: '03',
    label: 'Blur & Radii',
    spotlightArea: 'Right Inspector · Styles & Chroma Lab',
    title: 'Sculpt Corner Radii, Real Blur & Chroma Glass',
    description:
      'Drag the 4 live corner points on any shape or component to round corners on canvas, dial in real macOS frosted backdrop blur, import .otf/.ttf fonts, or layer 7-engine Chroma shaders.',
    highlights: [
      { label: 'Live 4-corner radius handles', shortcut: '⌘A' },
      { label: 'Real frosted Glass & Layer Blur', shortcut: 'S' },
      { label: '7-Engine Chroma Gradient Studio', shortcut: '⇧C' },
    ],
    actionLabel: 'Open Blur & Styles',
    action: 'open-blur-styles',
  },
  {
    id: 'preview-export',
    stepNumber: '04',
    label: 'Preview & Export',
    spotlightArea: 'Top Right · Live Preview & Mobile Dock',
    title: 'Preview Interactively on Any Screen & Export',
    description:
      'Tap Play to test clickable iOS prototype flows in Fit, 100%, or edge-to-edge Fill mode on desktop or mobile, then export crisp PNG, SVG, JSON, or native .oscln project files.',
    highlights: [
      { label: 'Interactive Prototype Player', shortcut: '⌘P' },
      { label: 'Full mobile Tools, Library & Inspector dock' },
      { label: 'Export PNG, SVG, JSON & .oscln', shortcut: '⇧⌘E' },
    ],
    actionLabel: 'Launch Preview',
    action: 'launch-preview',
  },
];

export function getOnboardingStepByIndex(index: number): OnboardingTourStep {
  const clamped = Math.max(0, Math.min(ONBOARDING_TOUR_STEPS.length - 1, index));
  return ONBOARDING_TOUR_STEPS[clamped];
}

export function shouldAutoShowOnboardingTour(params: {
  hasSeenTour: boolean;
  searchQuery?: string;
}): boolean {
  const query = params.searchQuery || '';
  if (query.includes('tour=1')) return true;
  if (query.includes('autostart=1')) return false;
  return !params.hasSeenTour;
}

