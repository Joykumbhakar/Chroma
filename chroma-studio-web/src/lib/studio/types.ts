export type StudioTool =
  | 'select'
  | 'pan'
  | 'scale'
  | 'point-edit'
  | 'pen'
  | 'draw'
  | 'eraser'
  | 'eyedropper'
  | 'zoom'
  | 'comment'
  | 'proto';

export type ProtoTransition = 'instant' | 'fade' | 'slide-left' | 'slide-up';

export type StrokeDashStyle = 'solid' | 'dashed' | 'dotted';

export type AlignDirection = 'left' | 'center' | 'right' | 'top' | 'middle' | 'bottom';
export type AlignTargetMode = 'auto' | 'selection' | 'frame';
export type DistributeAxis = 'horizontal' | 'vertical';
export type MaskShapeType = 'circle' | 'rounded' | 'pill' | 'star' | 'hexagon' | 'triangle';

export type ShapeType =
  | 'rect'
  | 'circle'
  | 'triangle'
  | 'star'
  | 'polygon'
  | 'line'
  | 'arrow'
  | 'pill'
  | 'ring';

export type LeftTab = 'assets' | 'icons' | 'layers';

export type AssetPackTab =
  | 'uikit'
  | 'brand-navs'
  | 'unlock-screens'
  | 'brand-buttons'
  | 'brand-logos';

export type InspectorTab = 'style' | 'points' | 'flow';

export type MobilePanel = 'left' | 'canvas' | 'right' | 'tools';

export type TemplateId =
  | 'ios-app-flow'
  | 'social-feed'
  | 'analytics-cards'
  | 'oscellion-home'
  | 'oscellion-brand'
  | 'blank-mobile';

export type CornerKey = 'tl' | 'tr' | 'br' | 'bl';

export interface CornerRadii {
  tl: number;
  tr: number;
  br: number;
  bl: number;
}

export interface CustomFontEntry {
  id: string;
  family: string;
  fileName: string;
  format: 'opentype' | 'truetype' | 'woff' | 'woff2';
  dataUrl: string;
}

export interface BorderSides {
  top: number;
  right: number;
  bottom: number;
  left: number;
}

export interface VectorPoint {
  x: number;
  y: number;
}

export interface VectorSegmentInfo {
  index: number;
  fromIndex: number;
  toIndex: number;
  length: number;
  angleDeg: number;
}

export interface BoundingBox {
  left: number;
  top: number;
  width: number;
  height: number;
}

export interface SmartGuideLine {
  type: 'v' | 'h';
  coord: number;
  start: number;
  end: number;
}

export interface RedlineSegment {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  distance: number;
}

export interface ArtboardSummary {
  id: string;
  name: string;
  left: number;
  top: number;
  width: number;
  height: number;
  fill: string;
  rx: number;
}

export interface LayerChildItem {
  index: number;
  name: string;
  type: string;
  fill: string;
  stroke: string;
  visible: boolean;
}

export interface LayerItem {
  id: string;
  name: string;
  type: string;
  customType?: string;
  isArtboard: boolean;
  visible: boolean;
  locked: boolean;
  isSelected: boolean;
  hasProtoLink: boolean;
  zIndex: number;
  children?: LayerChildItem[];
}

export interface SelectedObjectState {
  id: string;
  name: string;
  type: string;
  customType?: string;
  isGroup: boolean;
  isMultiSelection: boolean;
  selectionCount: number;
  isMasked: boolean;
  maskInverted: boolean;
  maskShape?: MaskShapeType;
  isText: boolean;
  isImage: boolean;
  isPolygon: boolean;
  isLine: boolean;
  isRectOrImage: boolean;
  supportsCornerRadius: boolean;
  canConvertToPoints: boolean;
  left: number;
  top: number;
  width: number;
  height: number;
  angle: number;
  flipX: boolean;
  flipY: boolean;
  opacity: number;
  blendMode: string;
  backdropBlur: number;
  layerBlur: number;
  fill: string;
  gradientEnabled: boolean;
  gradientStart: string;
  gradientEnd: string;
  gradientAngle: number;
  stroke: string;
  strokeWidth: number;
  strokeDashStyle: StrokeDashStyle;
  independentBorders: boolean;
  borderSides: BorderSides;
  rx: number;
  independentCorners: boolean;
  cornerRadii: CornerRadii;
  numPoints: number;
  points: VectorPoint[];
  fontFamily: string;
  fontWeight: string;
  fontSize: number;
  lineHeight: number;
  charSpacing: number;
  textAlign: string;
  underline: boolean;
  linethrough: boolean;
  // Outer Drop Shadow
  shadowEnabled: boolean;
  shadowX: number;
  shadowY: number;
  shadowBlur: number;
  shadowColor: string;
  shadowOpacity: number;
  // Inset (Inner) Shadow
  insetShadowEnabled: boolean;
  insetShadowX: number;
  insetShadowY: number;
  insetShadowBlur: number;
  insetShadowColor: string;
  insetShadowOpacity: number;
  // Bevel Edge
  bevelEnabled: boolean;
  bevelSize: number;
  bevelAngle: number;
  bevelStrength: number;
  bevelHighlightColor: string;
  bevelShadowColor: string;
  // Prototype Flow
  protoTargetId: string;
  protoTransition: ProtoTransition;
  // Group children for direct color/style customization without ungrouping
  groupChildren: LayerChildItem[];
}

export interface IconEntry {
  name: string;
  svg: string;
}

export type IconLibraryMap = Record<string, IconEntry[]>;

export interface UIKitItemMeta {
  id: string;
  title: string;
  category: string;
  keywords: string;
  colSpan?: 1 | 2;
}

export interface ToastItem {
  id: string;
  message: string;
  variant: 'info' | 'success' | 'error';
}

export interface ContextMenuState {
  visible: boolean;
  x: number;
  y: number;
  canvasX: number;
  canvasY: number;
  hasSelection: boolean;
  selectionCount: number;
  selectionLabel: string;
  isMergedLayer: boolean;
  isLocked: boolean;
  canGroup: boolean;
  canUngroup: boolean;
  canMask: boolean;
  isMasked: boolean;
  canDistribute: boolean;
  protoTargetId: string;
}

export type ExportFormat = 'png' | 'svg' | 'json' | 'oscellion';
export type ExportScope = 'selection' | 'frame' | 'project';
export type ExportScale = 1 | 2 | 3;

export interface ExportAssetOptions {
  format: ExportFormat;
  scope: ExportScope;
  scale: ExportScale;
  transparentBg: boolean;
  includeCss: boolean;
  filename: string;
}

export interface ExportPreviewInfo {
  dataUrl: string | null;
  width: number;
  height: number;
  objectCount: number;
  label: string;
  codeSnippet?: string;
}

