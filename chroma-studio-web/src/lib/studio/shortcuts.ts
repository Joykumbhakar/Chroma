export interface ShortcutItem {
  id: string;
  label: string;
  keys: string[];
  description?: string;
}

export interface ShortcutGroup {
  id: string;
  title: string;
  scope: 'design' | 'chroma';
  items: ShortcutItem[];
}

export const STUDIO_SHORTCUT_GROUPS: ShortcutGroup[] = [
  {
    id: 'tools',
    title: 'Canvas Tools',
    scope: 'design',
    items: [
      { id: 'select', label: 'Move / Select Tool', keys: ['V'] },
      { id: 'pan', label: 'Hand Tool (Pan Canvas)', keys: ['H'] },
      { id: 'pan-hold', label: 'Temporary Hand Pan (Hold)', keys: ['Space'] },
      { id: 'scale', label: 'Proportional Scale Tool', keys: ['U'] },
      { id: 'point-edit', label: 'Direct Select / Vector Points', keys: ['A'] },
      { id: 'pen', label: 'Vector Pen Tool (Click Points)', keys: ['B'] },
      { id: 'draw', label: 'Freehand Pencil Tool', keys: ['P'] },
      { id: 'eraser', label: 'Layer Eraser Tool', keys: ['E'] },
      { id: 'eyedropper', label: 'Color Eyedropper Sampler', keys: ['D'] },
      { id: 'zoom-tool', label: 'Zoom Tool (Click / ⌥Click)', keys: ['Z'] },
      { id: 'comment', label: 'Comment / Annotation Pin', keys: ['M'] },
      { id: 'proto', label: 'Prototype Link Mode', keys: ['K'] },
      { id: 'measure', label: 'Hold for Redline Spacing', keys: ['⌥'] },
    ],
  },
  {
    id: 'insert',
    title: 'Insert Shapes & Media',
    scope: 'design',
    items: [
      { id: 'rect', label: 'Add Rectangle', keys: ['R'] },
      { id: 'circle', label: 'Add Circle', keys: ['C'] },
      { id: 'line', label: 'Add Line Segment', keys: ['L'] },
      { id: 'text', label: 'Add Editable Text', keys: ['T'] },
      { id: 'frame', label: 'Add Screen Frame', keys: ['F'] },
      { id: 'image', label: 'Import Image', keys: ['I'] },
    ],
  },
  {
    id: 'edit',
    title: 'Edit, Layers & Masking',
    scope: 'design',
    items: [
      { id: 'undo', label: 'Undo', keys: ['⌘', 'Z'] },
      { id: 'redo', label: 'Redo', keys: ['⇧', '⌘', 'Z'] },
      { id: 'copy', label: 'Copy Layer', keys: ['⌘', 'C'] },
      { id: 'paste', label: 'Paste Layer', keys: ['⌘', 'V'] },
      { id: 'duplicate', label: 'Duplicate Selection', keys: ['⌘', 'D'] },
      { id: 'select-all', label: 'Select All Layers (Sync Corners)', keys: ['⌘', 'A'] },
      { id: 'group', label: 'Group Selection', keys: ['⌘', 'G'] },
      { id: 'ungroup', label: 'Ungroup Selection', keys: ['⇧', '⌘', 'G'] },
      { id: 'merge', label: 'Merge Selected into One Layer', keys: ['⌘', 'E'] },
      { id: 'mask', label: 'Mask with Bottom Layer', keys: ['⌘', 'M'] },
      { id: 'unmask', label: 'Release Mask', keys: ['⇧', '⌘', 'M'] },
      { id: 'lock', label: 'Lock / Unlock Selection', keys: ['⇧', '⌘', 'L'] },
      { id: 'hide', label: 'Show / Hide Selection', keys: ['⇧', '⌘', 'H'] },
      { id: 'delete', label: 'Delete Selection', keys: ['⌫'] },
    ],
  },
  {
    id: 'transform',
    title: 'Nudge, Align & Arrange',
    scope: 'design',
    items: [
      { id: 'nudge-1', label: 'Nudge Selection 1px', keys: ['↑', '↓', '←', '→'] },
      { id: 'nudge-10', label: 'Nudge Selection 10px', keys: ['⇧', 'Arrows'] },
      { id: 'align-l', label: 'Align Left', keys: ['⌥', 'A'] },
      { id: 'align-c', label: 'Align Horizontal Center', keys: ['⌥', 'H'] },
      { id: 'align-r', label: 'Align Right', keys: ['⌥', 'D'] },
      { id: 'align-t', label: 'Align Top', keys: ['⌥', 'W'] },
      { id: 'align-m', label: 'Align Vertical Middle', keys: ['⌥', 'V'] },
      { id: 'align-b', label: 'Align Bottom', keys: ['⌥', 'S'] },
      { id: 'flip-h', label: 'Flip Horizontal', keys: ['⇧', 'H'] },
      { id: 'flip-v', label: 'Flip Vertical', keys: ['⇧', 'V'] },
      { id: 'forward', label: 'Bring Forward / Send Backward', keys: [']', '['] },
      { id: 'front', label: 'Bring to Front / Send to Back', keys: ['⇧', '⌘', ']', '['] },
    ],
  },
  {
    id: 'view-file',
    title: 'Panels, View & File',
    scope: 'design',
    items: [
      { id: 'cmd', label: 'Command Palette', keys: ['⌘', 'K'] },
      { id: 'shortcuts', label: 'Keyboard Shortcuts Guide', keys: ['?'] },
      { id: 'chroma', label: 'Open Chroma Gradient Studio', keys: ['⇧', 'C'] },
      { id: 'styles', label: 'Toggle Floating Styles Window', keys: ['S'] },
      { id: 'theme', label: 'Toggle Dark / Light Mode', keys: ['⇧', 'D'] },
      { id: 'guides', label: 'Toggle Smart Guides', keys: ['G'] },
      { id: 'grid', label: 'Toggle 8pt Grid Snapping', keys: ['⇧', 'G'] },
      { id: 'zoom-fit', label: 'Zoom to Fit All Screens', keys: ['⇧', '1'] },
      { id: 'zoom-in', label: 'Zoom In / Out / 100%', keys: ['⌘', '+', '-', '0'] },
      { id: 'play', label: 'Play Interactive Prototype', keys: ['⌘', 'P'] },
      { id: 'save', label: 'Save Project (.oscln)', keys: ['⌘', 'S'] },
      { id: 'open', label: 'Open Project (.oscln / .json)', keys: ['⌘', 'O'] },
      { id: 'export', label: 'Export Assets / Frame Modal', keys: ['⇧', '⌘', 'E'] },
    ],
  },
];

export const CHROMA_SHORTCUT_GROUPS: ShortcutGroup[] = [
  {
    id: 'chroma-edit',
    title: 'Chroma Studio Controls',
    scope: 'chroma',
    items: [
      { id: 'c-add', label: 'Add Gradient Layer', keys: ['N'] },
      { id: 'c-rand', label: 'Randomize Multi-Layer Mix', keys: ['R'] },
      { id: 'c-harmony', label: 'Auto-Harmony Active Layer', keys: ['H'] },
      { id: 'c-play', label: 'Play / Pause Live Animation', keys: ['Space'] },
      { id: 'c-undo', label: 'Undo / Redo Chroma Change', keys: ['⌘', 'Z', '/', 'Y'] },
      { id: 'c-del-stop', label: 'Delete Active Color Stop', keys: ['⌫'] },
    ],
  },
  {
    id: 'chroma-preview',
    title: 'Preview Shapes & Export',
    scope: 'chroma',
    items: [
      { id: 'c-s1', label: 'Card Preview Shape', keys: ['1'] },
      { id: 'c-s2', label: 'Circle Preview Shape', keys: ['2'] },
      { id: 'c-s3', label: 'Full Bleed Preview', keys: ['3'] },
      { id: 'c-s4', label: 'Text Mask & Contrast Ratio', keys: ['4'] },
      { id: 'c-handoff', label: 'Open 14-Platform Developer Handoff', keys: ['E'] },
      { id: 'c-apply', label: 'Insert Gradient into Design Canvas', keys: ['⌘', '↵'] },
      { id: 'c-close', label: 'Close Chroma Studio', keys: ['Esc'] },
    ],
  },
];

export const ALL_SHORTCUT_GROUPS: ShortcutGroup[] = [
  ...STUDIO_SHORTCUT_GROUPS,
  ...CHROMA_SHORTCUT_GROUPS,
];

export function filterShortcutGroups(
  groups: ShortcutGroup[],
  query: string,
  scope: 'all' | 'design' | 'chroma' = 'all'
): ShortcutGroup[] {
  const q = query.trim().toLowerCase();
  return groups
    .filter((g) => scope === 'all' || g.scope === scope)
    .map((g) => ({
      ...g,
      items: q
        ? g.items.filter(
            (item) =>
              item.label.toLowerCase().includes(q) ||
              item.keys.join(' ').toLowerCase().includes(q) ||
              g.title.toLowerCase().includes(q)
          )
        : g.items,
    }))
    .filter((g) => g.items.length > 0);
}

export function computeArrowNudge(
  key: string,
  shiftKey: boolean
): { dx: number; dy: number } | null {
  const step = shiftKey ? 10 : 1;
  switch (key) {
    case 'ArrowLeft':
      return { dx: -step, dy: 0 };
    case 'ArrowRight':
      return { dx: step, dy: 0 };
    case 'ArrowUp':
      return { dx: 0, dy: -step };
    case 'ArrowDown':
      return { dx: 0, dy: step };
    default:
      return null;
  }
}
