import type { BorderSides, CornerRadii, ProtoTransition, StrokeDashStyle } from './types';
import { computeBevelOffsets, hexToRgba } from './math';

export interface CssObjectDescriptor {
  name: string;
  type: string;
  isArtboard?: boolean;
  left: number;
  top: number;
  width: number;
  height: number;
  fill?: string;
  gradientEnabled?: boolean;
  gradientStart?: string;
  gradientEnd?: string;
  gradientAngle?: number;
  stroke?: string;
  strokeWidth?: number;
  strokeDashStyle?: StrokeDashStyle;
  independentBorders?: boolean;
  borderSides?: BorderSides;
  rx?: number;
  independentCorners?: boolean;
  cornerRadii?: CornerRadii;
  backdropBlur?: number;
  layerBlur?: number;
  opacity?: number;
  angle?: number;
  flipX?: boolean;
  flipY?: boolean;
  shadow?: {
    offsetX: number;
    offsetY: number;
    blur: number;
    color: string;
  } | null;
  insetShadow?: {
    offsetX: number;
    offsetY: number;
    blur: number;
    color: string;
  } | null;
  bevel?: {
    size: number;
    angle: number;
    strength: number;
    highlightColor: string;
    shadowColor: string;
  } | null;
  fontFamily?: string;
  fontSize?: number;
  fontWeight?: string | number;
  lineHeight?: number;
  charSpacing?: number;
  textAlign?: string;
  underline?: boolean;
  linethrough?: boolean;
}

export function generateObjectCSS(target: CssObjectDescriptor): string {
  const lines: string[] = [];
  const isText = target.type === 'i-text' || target.type === 'text' || target.type === 'textbox';

  lines.push(`width: ${Math.round(target.width)}px;`);
  lines.push(`height: ${Math.round(target.height)}px;`);

  if (!target.isArtboard) {
    lines.push('position: absolute;');
    lines.push(`left: ${Math.round(target.left)}px;`);
    lines.push(`top: ${Math.round(target.top)}px;`);
  }

  if (target.gradientEnabled && target.gradientStart && target.gradientEnd && !isText) {
    const deg = Math.round(target.gradientAngle ?? 135);
    lines.push(`background: linear-gradient(${deg}deg, ${target.gradientStart}, ${target.gradientEnd});`);
  } else if (target.fill && target.fill !== 'transparent') {
    lines.push(isText ? `color: ${target.fill};` : `background-color: ${target.fill};`);
  }

  const borderStyle = target.strokeDashStyle ?? 'solid';
  if (target.independentBorders && target.borderSides && target.stroke && target.stroke !== 'transparent') {
    const b = target.borderSides;
    if (b.top > 0) lines.push(`border-top: ${b.top}px ${borderStyle} ${target.stroke};`);
    if (b.right > 0) lines.push(`border-right: ${b.right}px ${borderStyle} ${target.stroke};`);
    if (b.bottom > 0) lines.push(`border-bottom: ${b.bottom}px ${borderStyle} ${target.stroke};`);
    if (b.left > 0) lines.push(`border-left: ${b.left}px ${borderStyle} ${target.stroke};`);
  } else if (target.stroke && target.stroke !== 'transparent' && (target.strokeWidth ?? 0) > 0) {
    lines.push(`border: ${target.strokeWidth}px ${borderStyle} ${target.stroke};`);
  }

  if (target.independentCorners && target.cornerRadii) {
    const cr = target.cornerRadii;
    lines.push(
      `border-radius: ${Math.round(cr.tl)}px ${Math.round(cr.tr)}px ${Math.round(cr.br)}px ${Math.round(cr.bl)}px;`
    );
  } else if ((target.rx ?? 0) > 0) {
    lines.push(`border-radius: ${Math.round(target.rx ?? 0)}px;`);
  }

  if ((target.backdropBlur ?? 0) > 0) {
    lines.push(`backdrop-filter: blur(${Math.round(target.backdropBlur ?? 0)}px);`);
    lines.push(`-webkit-backdrop-filter: blur(${Math.round(target.backdropBlur ?? 0)}px);`);
  }

  if ((target.layerBlur ?? 0) > 0) {
    lines.push(`filter: blur(${Math.round(target.layerBlur ?? 0)}px);`);
  }

  if (target.opacity !== undefined && target.opacity < 1) {
    lines.push(`opacity: ${target.opacity.toFixed(2)};`);
  }

  const shadows: string[] = [];
  if (target.shadow) {
    shadows.push(
      `${Math.round(target.shadow.offsetX)}px ${Math.round(target.shadow.offsetY)}px ${Math.round(target.shadow.blur)}px ${target.shadow.color}`
    );
  }
  if (target.insetShadow) {
    shadows.push(
      `inset ${Math.round(target.insetShadow.offsetX)}px ${Math.round(target.insetShadow.offsetY)}px ${Math.round(target.insetShadow.blur)}px ${target.insetShadow.color}`
    );
  }
  if (target.bevel && target.bevel.size > 0) {
    const { hx, hy, sx, sy } = computeBevelOffsets(target.bevel.size, target.bevel.angle);
    const hi = hexToRgba(target.bevel.highlightColor, target.bevel.strength);
    const lo = hexToRgba(target.bevel.shadowColor, target.bevel.strength);
    shadows.push(`inset ${hx}px ${hy}px ${Math.max(1, Math.round(target.bevel.size))}px ${hi}`);
    shadows.push(`inset ${sx}px ${sy}px ${Math.max(1, Math.round(target.bevel.size))}px ${lo}`);
  }
  if (shadows.length > 0) {
    lines.push(`box-shadow: ${shadows.join(', ')};`);
  }

  const transforms: string[] = [];
  if (target.angle && Math.round(target.angle) !== 0) {
    transforms.push(`rotate(${Math.round(target.angle)}deg)`);
  }
  if (target.flipX) transforms.push('scaleX(-1)');
  if (target.flipY) transforms.push('scaleY(-1)');
  if (transforms.length > 0) {
    lines.push(`transform: ${transforms.join(' ')};`);
  }

  if (isText) {
    if (target.fontFamily) lines.push(`font-family: '${target.fontFamily}', sans-serif;`);
    if (target.fontSize) lines.push(`font-size: ${Math.round(target.fontSize)}px;`);
    if (target.fontWeight) lines.push(`font-weight: ${target.fontWeight};`);
    if (target.lineHeight) lines.push(`line-height: ${Number(target.lineHeight).toFixed(2)};`);
    if (target.charSpacing) {
      lines.push(`letter-spacing: ${(target.charSpacing / 1000).toFixed(3)}em;`);
    }
    if (target.textAlign) lines.push(`text-align: ${target.textAlign};`);
    const decorations: string[] = [];
    if (target.underline) decorations.push('underline');
    if (target.linethrough) decorations.push('line-through');
    if (decorations.length > 0) lines.push(`text-decoration: ${decorations.join(' ')};`);
  }

  const safeName = (target.name || target.type || 'Element').replace(/\*\//g, '');
  return `/* ${safeName} */\n.element {\n  ${lines.join('\n  ')}\n}`;
}

export interface ExportedHotspot {
  left: number;
  top: number;
  width: number;
  height: number;
  targetId: string;
  transition: ProtoTransition;
  label: string;
}

export interface ExportedScreen {
  id: string;
  name: string;
  width: number;
  height: number;
  fill: string;
  dataUrl: string;
  hotspots: ExportedHotspot[];
}

function escapeHtml(input: string): string {
  return input
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function buildExportedHtmlApp(screens: ExportedScreen[], projectTitle: string): string {
  const safeTitle = escapeHtml(projectTitle || 'Interactive Prototype');
  const first = screens[0];
  const frameW = first ? Math.round(first.width) : 393;
  const frameH = first ? Math.round(first.height) : 852;

  const screensMarkup = screens
    .map((screen, index) => {
      const hotspotsMarkup = screen.hotspots
        .map(
          (h) =>
            `<button class="hotspot" style="left:${Math.round(h.left)}px;top:${Math.round(h.top)}px;width:${Math.round(h.width)}px;height:${Math.round(h.height)}px;" onclick="navigateTo('${escapeHtml(h.targetId)}','${escapeHtml(h.transition)}')" aria-label="${escapeHtml(h.label)}"></button>`
        )
        .join('\n        ');

      return `<div class="screen ${index === 0 ? 'active' : ''}" id="${escapeHtml(screen.id)}" data-width="${Math.round(screen.width)}" data-height="${Math.round(screen.height)}" style="background-image:url('${screen.dataUrl}');background-color:${escapeHtml(screen.fill)};">
        ${hotspotsMarkup}
      </div>`;
    })
    .join('\n      ');

  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>${safeTitle}</title>
  <style>
    * { box-sizing: border-box; }
    body {
      margin: 0;
      min-height: 100vh;
      background: #141416;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      font-family: -apple-system, BlinkMacSystemFont, "SF Pro Text", "Plus Jakarta Sans", sans-serif;
      color: #f5f5f7;
      padding: 24px;
    }
    .toolbar {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 16px;
      font-size: 13px;
      color: #98989d;
    }
    .toolbar button {
      background: #2c2c2e;
      color: #ffffff;
      border: 1px solid #38383a;
      border-radius: 10px;
      padding: 6px 12px;
      font-size: 12px;
      cursor: pointer;
    }
    .toolbar button:hover { background: #3a3a3c; }
    #device-frame {
      position: relative;
      width: ${frameW}px;
      height: ${frameH}px;
      border-radius: 36px;
      border: 8px solid #2c2c2e;
      overflow: hidden;
      background: #000;
      box-shadow: 0 24px 64px rgba(0, 0, 0, 0.55);
      transition: width 0.25s ease, height 0.25s ease;
    }
    .screen {
      position: absolute;
      inset: 0;
      background-size: cover;
      background-position: center;
      opacity: 0;
      pointer-events: none;
      transform: translate3d(0, 0, 0);
      transition: opacity 0.25s cubic-bezier(0.16, 1, 0.3, 1), transform 0.28s cubic-bezier(0.16, 1, 0.3, 1);
    }
    .screen.active {
      opacity: 1;
      pointer-events: auto;
      z-index: 2;
    }
    .screen.enter-slide-left { transform: translate3d(32px, 0, 0); opacity: 0; }
    .screen.enter-slide-up { transform: translate3d(0, 32px, 0); opacity: 0; }
    .hotspot {
      position: absolute;
      background: transparent;
      border: none;
      border-radius: 10px;
      cursor: pointer;
      padding: 0;
    }
    .show-hotspots .hotspot {
      background: rgba(0, 122, 255, 0.18);
      outline: 1.5px solid rgba(0, 122, 255, 0.8);
    }
  </style>
</head>
<body>
  <div class="toolbar">
    <span>${safeTitle}</span>
    <button type="button" onclick="goBack()">Back</button>
    <button type="button" onclick="toggleHotspots()">Highlight Hotspots</button>
  </div>
  <div id="device-frame">
    ${screensMarkup}
  </div>
  <script>
    var historyStack = ['${first ? escapeHtml(first.id) : ''}'];
    function navigateTo(targetId, transition, pushHistory) {
      if (pushHistory === undefined) pushHistory = true;
      var target = document.getElementById(targetId);
      if (!target) return;
      var frame = document.getElementById('device-frame');
      frame.style.width = target.getAttribute('data-width') + 'px';
      frame.style.height = target.getAttribute('data-height') + 'px';
      document.querySelectorAll('.screen').forEach(function(s) {
        s.classList.remove('active', 'enter-slide-left', 'enter-slide-up');
      });
      if (transition === 'slide-left') target.classList.add('enter-slide-left');
      if (transition === 'slide-up') target.classList.add('enter-slide-up');
      if (transition === 'instant') {
        target.style.transition = 'none';
        target.classList.add('active');
        void target.offsetWidth;
        target.style.transition = '';
      } else {
        requestAnimationFrame(function() {
          target.classList.remove('enter-slide-left', 'enter-slide-up');
          target.classList.add('active');
        });
      }
      if (pushHistory && historyStack[historyStack.length - 1] !== targetId) {
        historyStack.push(targetId);
      }
    }
    function goBack() {
      if (historyStack.length <= 1) return;
      historyStack.pop();
      navigateTo(historyStack[historyStack.length - 1], 'fade', false);
    }
    function toggleHotspots() {
      document.getElementById('device-frame').classList.toggle('show-hotspots');
    }
  </script>
</body>
</html>`;
}
