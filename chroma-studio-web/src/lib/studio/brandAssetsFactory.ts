import { Circle, FabricObject, Gradient, Group, IText, Path, Rect, Shadow } from 'fabric';
import {
  BRAND_BOTTOM_NAVS,
  BRAND_BUTTON_STYLES,
  OSCELLION_EMBLEM_PATH,
  UNLOCK_SCREEN_DESIGNS,
  type BrandNavTabItem,
  type UnlockScreenSpec,
} from './brandAssetsData';
import type { StudioFabricObject } from './fabricExtensions';
import { createLinearGradientFill } from './fabricExtensions';
import { CINEMATIC_ARC_ACCENTS, type CinematicArcAccent } from './cinematicArcConfig';

const FONT_UI =
  '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif';

function assignMeta(
  obj: FabricObject,
  id: string,
  name: string,
  extra?: Partial<StudioFabricObject>
): StudioFabricObject {
  const s = obj as StudioFabricObject;
  s.id = id;
  s.name = name;
  if (extra) Object.assign(s, extra);
  return s;
}

const TAB_ICON_PATHS: Record<BrandNavTabItem['iconKey'], string> = {
  home: 'M3 10.5 12 3l9 7.5V20a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 20z',
  search: 'M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14Zm10 17-4.3-4.3',
  compass: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20Zm3.8 6.2-2.1 5.5-5.5 2.1 2.1-5.5 5.5-2.1Z',
  library: 'M4 5v14M9 5v14M14 5l4.5 14',
  plus: 'M12 5v14M5 12h14',
  reels: 'M4 4h16v16H4zM4 9h16M10 12.5l4.5 2.5-4.5 2.5v-5Z',
  user: 'M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8Z',
  shorts: 'M15.5 3.5 7 8.5v4l2.5 1.5-2.5 1.5v5l8.5-5v-4l-2.5-1.5 2.5-1.5v-5Z',
  subs: 'M5 4h14M3 8h18M4 12h16v8H4z',
  heart: 'M19.5 12.6 12 20l-7.5-7.4a5 5 0 0 1 7.5-6.6 5 5 0 0 1 7.5 6.6Z',
  trips: 'M12 2 5 18l7-3 7 3L12 2Z',
  chat: 'M21 11.5a8.4 8.4 0 0 1-8.5 8.5 8.4 8.4 0 0 1-3.8-.9L3 21l1.9-5.7a8.5 8.5 0 1 1 16.1-3.8Z',
  grid: 'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z',
  car: 'M5 11l2-5h10l2 5M4 11h16v6H4zM7 17v2M17 17v2',
  wallet: 'M3 6h18v12H3zM15 12h4',
  chart: 'M6 20V14M12 20V6M18 20V10',
  inbox: 'M3 12l2-7h14l2 7v7H3v-7Zm0 0h5l2 3h4l2-3h5',
  doc: 'M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z',
  target: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20Zm0 6a4 4 0 1 0 0 8 4 4 0 0 0 0-8Z',
  bell: 'M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9',
  call: 'M22 16.9v3a2 2 0 0 1-2.2 2A19.8 19.8 0 0 1 3.1 5.2 2 2 0 0 1 5.1 3h3l1.5 4.5-2.2 1.8a16 16 0 0 0 7.3 7.3l1.8-2.2Z',
  status: 'M12 3a9 9 0 1 0 9 9M12 7v5l3 2',
  grok: 'M4 20 20 4M6 6l12 12',
  camera: 'M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z',
  pin: 'M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z',
  play: 'M6 4l14 8-14 8V4Z',
  trophy: 'M8 21h8M12 17v4M7 4h10v6a5 5 0 0 1-10 0V4Z',
  dumbbell: 'M6 7v10M18 7v10M3 9v6M21 9v6M6 12h12',
  card: 'M2 5h20v14H2zM2 10h20',
  send: 'M22 2 11 13M22 2l-7 20-4-9-9-4 20-7Z',
  dollar: 'M12 2v20M17 6H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6',
  layers: 'M12 2 2 7l10 5 10-5-10-5ZM2 12l10 5 10-5M2 17l10 5 10-5',
  sparkles: 'M12 3l2.2 6.8L21 12l-6.8 2.2L12 21l-2.2-6.8L3 12l6.8-2.2L12 3Z',
  cart: 'M3 4h2l2.4 10h11.2l2-7H7M9 20a1 1 0 1 0 0-2 1 1 0 0 0 0 2Zm9 0a1 1 0 1 0 0-2 1 1 0 0 0 0 2Z',
  menu: 'M4 6h16M4 12h16M4 18h16',
};

export interface CinematicArcCanvasOptions {
  accent?: CinematicArcAccent;
  activeIndex?: number;
  showLabels?: boolean;
  surface?: 'light' | 'dark';
}

export function buildBrandBottomNav(
  navId: string,
  pos: { x: number; y: number },
  nextId: () => string,
  arcOptions?: CinematicArcCanvasOptions
): Group | null {
  const spec = BRAND_BOTTOM_NAVS.find((n) => n.id === navId);
  if (!spec) return null;

  const totalW = spec.floating ? 361 : 393;
  const barW = spec.detachedSearch ? totalW - 64 : totalW;
  const barH = spec.floating ? 62 : 76;
  const objs: FabricObject[] = [];

  // Main bar container
  const bg = new Rect({
    left: 0,
    top: 0,
    width: barW,
    height: barH,
    fill: spec.barBg,
    stroke: spec.barBorder,
    strokeWidth: 1,
    rx: spec.barRadius,
    ry: spec.barRadius,
    shadow: spec.floating
      ? new Shadow({ color: 'rgba(0,0,0,0.28)', blur: 24, offsetX: 0, offsetY: 10 })
      : undefined,
  });
  assignMeta(bg, nextId(), `${spec.brand} Bar Surface`, {
    backdropBlur: spec.styleVariant === 'floating-capsule' ? 18 : 0,
  });
  objs.push(bg);

  // Detached Liquid Glass search orb for Apple iOS 26
  if (spec.detachedSearch) {
    const orb = new Circle({
      left: barW + 10,
      top: 4,
      radius: 27,
      fill: spec.barBg,
      stroke: spec.barBorder,
      strokeWidth: 1,
      shadow: new Shadow({ color: 'rgba(0,0,0,0.28)', blur: 20, offsetX: 0, offsetY: 8 }),
    });
    assignMeta(orb, nextId(), 'Search Orb');
    const searchIcon = new Path(TAB_ICON_PATHS.search, {
      left: barW + 27,
      top: 21,
      fill: 'transparent',
      stroke: '#FFFFFF',
      strokeWidth: 2,
      strokeLineCap: 'round',
      strokeLineJoin: 'round',
      scaleX: 0.85,
      scaleY: 0.85,
    });
    assignMeta(searchIcon, nextId(), 'Search Icon');
    objs.push(orb, searchIcon);
  }

  // Bespoke Cinematic Arc Light Profile Tab Navigation (Airbrushed Clay + Corner Glass + Volumetric Arc Beam)
  if (spec.id === 'nav-cinematic-arc') {
    const palette = CINEMATIC_ARC_ACCENTS[arcOptions?.accent ?? 'blue'] ?? CINEMATIC_ARC_ACCENTS.blue;
    const isDarkSurface = (arcOptions?.surface ?? 'dark') === 'dark';
    const showArcLabels = Boolean(arcOptions?.showLabels);
    const activeIdx = Math.min(Math.max(arcOptions?.activeIndex ?? 0, 0), 4);

    const arcBarW = 361;
    const arcBarH = showArcLabels ? 82 : 72;
    const arcObjs: FabricObject[] = [];

    // Subtle transparent-friendly neutral stage surface
    const surfaceBg = new Rect({
      left: 0,
      top: 0,
      width: arcBarW,
      height: arcBarH,
      fill: isDarkSurface ? '#0B0C0F' : '#FFFFFF',
      rx: 16,
      ry: 16,
    });
    assignMeta(surfaceBg, nextId(), 'Cinematic Arc Surface');
    arcObjs.push(surfaceBg);

    // Hairline bottom rail
    const rail = new Rect({
      left: 0,
      top: arcBarH - 1,
      width: arcBarW,
      height: 1,
      fill: isDarkSurface ? 'rgba(255,255,255,0.1)' : 'rgba(15,23,42,0.09)',
    });
    assignMeta(rail, nextId(), 'Bottom Hairline Rail');
    arcObjs.push(rail);

    const tabLabels = ['All Posts', 'Posts', 'Flash', 'Remixes', 'Saved'];
    const padX = 8;
    const slotW = (arcBarW - padX * 2) / 5;
    const activeCenterX = padX + slotW * activeIdx + slotW / 2;

    // Wide Volumetric Arc Light Cone rising from the glowing underline
    const coneW = 112;
    const coneLeft = Math.max(0, Math.min(arcBarW - coneW, activeCenterX - coneW / 2));
    const arcCone = new Rect({
      left: coneLeft,
      top: 4,
      width: coneW,
      height: arcBarH - 5,
      fill: new Gradient({
        type: 'radial',
        gradientUnits: 'percentage',
        coords: { x1: 0.5, y1: 1, r1: 0.04, x2: 0.5, y2: 1, r2: 0.78 },
        colorStops: [
          { offset: 0, color: `rgba(${palette.arcRgb}, ${isDarkSurface ? 0.58 : 0.44})` },
          { offset: 0.36, color: `rgba(${palette.arcMidRgb}, ${isDarkSurface ? 0.24 : 0.18})` },
          { offset: 0.72, color: `rgba(${palette.arcDeepRgb}, 0.05)` },
          { offset: 1, color: `rgba(${palette.arcDeepRgb}, 0)` },
        ],
      }),
    });
    assignMeta(arcCone, nextId(), 'Cinematic Arc Volumetric Beam');
    arcObjs.push(arcCone);

    // Glowing bottom underline pill + top specular filament
    const underlinePill = new Rect({
      left: Math.round(activeCenterX - 22),
      top: arcBarH - 3.5,
      width: 44,
      height: 3.5,
      rx: 2,
      ry: 2,
      fill: createLinearGradientFill(palette.deepShadow, palette.arcHot, 90),
      shadow: new Shadow({
        color: `rgba(${palette.arcMidRgb}, 0.65)`,
        blur: 14,
        offsetX: 0,
        offsetY: -2,
      }),
    });
    assignMeta(underlinePill, nextId(), 'Glowing Underline Indicator');
    arcObjs.push(underlinePill);

    const clayPaths = [
      // 0: All Posts 2x2 rounded grid
      'M3 3h7.5v7.5H3zM13.5 3H21v7.5h-7.5zM3 13.5h7.5V21H3zM13.5 13.5H21V21h-7.5z',
      // 1: Posts framed photo
      'M3 6.5A3.5 3.5 0 0 1 6.5 3h11A3.5 3.5 0 0 1 21 6.5v11a3.5 3.5 0 0 1-3.5 3.5h-11A3.5 3.5 0 0 1 3 17.5z',
      // 2: Flash rounded bolt
      'M4.8 14.7 Q3.2 14.7 4.25 13.49 L13.32 3.06 Q14.5 1.7 14.2 3.47 L13.41 8.07 Q13.2 9.3 14.45 9.3 L19.2 9.3 Q20.8 9.3 19.75 10.51 L10.68 20.94 Q9.5 22.3 9.8 20.53 L10.59 15.93 Q10.8 14.7 9.55 14.7 Z',
      // 3: Remixes clay heart
      'M18.8 14.1c1.46-1.43 2.9-3.15 2.9-5.4A5.35 5.35 0 0 0 16.35 3.35c-1.72 0-2.92.48-4.35 1.95-1.43-1.47-2.63-1.95-4.35-1.95A5.35 5.35 0 0 0 2.3 8.7c0 2.25 1.44 3.97 2.9 5.4l5.85 5.85a1.35 1.35 0 0 0 1.9 0l5.85-5.85Z',
      // 4: Saved ribbon bookmark
      'M4.5 5.8 A3.2 3.2 0 0 1 7.7 2.6 H16.3 A3.2 3.2 0 0 1 19.5 5.8 V19.6 Q19.5 21.4 17.9 20.45 L13.25 17.7 Q12 16.95 10.75 17.7 L6.1 20.45 Q4.5 21.4 4.5 19.6 Z',
    ];

    const outlinePaths = [
      clayPaths[0],
      'M3 6.5A3.5 3.5 0 0 1 6.5 3h11A3.5 3.5 0 0 1 21 6.5v11a3.5 3.5 0 0 1-3.5 3.5h-11A3.5 3.5 0 0 1 3 17.5zM8.5 8.5a1.8 1.8 0 1 0 0 .01zM21 15l-3.5-3.5-8.5 9.5',
      clayPaths[2],
      clayPaths[3],
      clayPaths[4],
    ];

    tabLabels.forEach((lblText, idx) => {
      const cx = padX + slotW * idx + slotW / 2;
      const isActive = idx === activeIdx;
      const iconTop = showArcLabels ? 16 : 21;

      if (isActive) {
        const clayIcon = new Path(clayPaths[idx], {
          left: Math.round(cx - 13),
          top: iconTop - 2,
          fill: createLinearGradientFill(palette.mainStops[0], palette.mainStops[4], 138),
          stroke: 'rgba(255,255,255,0.65)',
          strokeWidth: 0.9,
          strokeLineJoin: 'round',
          scaleX: 1.1,
          scaleY: 1.1,
          shadow: new Shadow({
            color: `rgba(${palette.arcMidRgb}, 0.55)`,
            blur: 14,
            offsetX: 0,
            offsetY: 5,
          }),
        });
        assignMeta(clayIcon, nextId(), `${lblText} Clay Icon`, {
          gradientEnabled: true,
          gradientStart: palette.mainStops[0],
          gradientEnd: palette.mainStops[4],
          gradientAngle: 138,
        });
        arcObjs.push(clayIcon);
      } else {
        const outIcon = new Path(outlinePaths[idx], {
          left: Math.round(cx - 12),
          top: iconTop,
          fill: 'transparent',
          stroke: isDarkSurface ? '#64748B' : '#94A3B8',
          strokeWidth: 1.85,
          strokeLineCap: 'round',
          strokeLineJoin: 'round',
          scaleX: 1.0,
          scaleY: 1.0,
        });
        assignMeta(outIcon, nextId(), `${lblText} Outline Icon`);
        arcObjs.push(outIcon);
      }

      if (showArcLabels) {
        const lbl = new IText(lblText, {
          left: Math.round(cx),
          top: 50,
          fontSize: 10,
          fontFamily: FONT_UI,
          fontWeight: isActive ? '600' : '500',
          fill: isActive
            ? isDarkSurface
              ? palette.labelDark
              : palette.labelLight
            : isDarkSurface
            ? '#64748B'
            : '#94A3B8',
          originX: 'center',
        });
        const halfW = (lbl.width || 30) / 2;
        lbl.set({ originX: 'left', left: Math.round(cx - halfW) });
        assignMeta(lbl, nextId(), `${lblText} Label`);
        arcObjs.push(lbl);
      }
    });

    const arcGroup = new Group(arcObjs, {
      left: pos.x,
      top: pos.y,
      subTargetCheck: true,
    });
    arcGroup.set({
      left: Math.round(pos.x - arcGroup.getScaledWidth() / 2),
      top: Math.round(pos.y - arcGroup.getScaledHeight() / 2),
    });
    assignMeta(arcGroup, nextId(), `Cinematic Arc Nav (${palette.name})`, {
      customType: 'brand-nav',
    });
    return arcGroup;
  }

  // Special layout for Oscellion Floating Liquid Glass Pill Bottom Nav (from HomeActivity.kt):
  // Active tab expands into a horizontal glossy pill showing icon + bold label; inactive tabs are compact circular icons.
  if (spec.id === 'nav-oscellion-dock') {
    const dockW = 361;
    const dockH = 64;
    bg.set({ width: dockW, height: dockH, rx: 32, ry: 32, strokeWidth: 1.25 });
    const innerShine = new Rect({
      left: 1,
      top: 1,
      width: dockW - 2,
      height: dockH / 2,
      fill: 'rgba(255,255,255,0.06)',
      rx: 31,
      ry: 31,
    });
    assignMeta(innerShine, nextId(), 'Liquid Glass Highlight');
    objs.push(innerShine);

    const activePillW = 114;
    const inactiveCount = Math.max(1, spec.tabs.length - 1);
    const padX = 8;
    const remainingW = dockW - padX * 2 - activePillW;
    const inactiveSlotW = remainingW / inactiveCount;
    let cursorX = padX;

    spec.tabs.forEach((tab) => {
      const isActive = Boolean(tab.active);
      if (isActive) {
        const pill = new Rect({
          left: Math.round(cursorX),
          top: 8,
          width: activePillW,
          height: 48,
          fill: createLinearGradientFill('#0A84FF', '#0381FE', 135),
          stroke: 'rgba(255,255,255,0.28)',
          strokeWidth: 1,
          rx: 24,
          ry: 24,
          shadow: new Shadow({ color: 'rgba(3,129,254,0.38)', blur: 16, offsetX: 0, offsetY: 6 }),
        });
        assignMeta(pill, nextId(), `${tab.label} Active Capsule`);
        const icon = new Path(TAB_ICON_PATHS[tab.iconKey] || TAB_ICON_PATHS.home, {
          left: Math.round(cursorX + 18),
          top: 22,
          fill: 'transparent',
          stroke: '#FFFFFF',
          strokeWidth: 2.2,
          strokeLineCap: 'round',
          strokeLineJoin: 'round',
          scaleX: 0.82,
          scaleY: 0.82,
        });
        assignMeta(icon, nextId(), `${tab.label} Icon`);
        const label = new IText(tab.label, {
          left: Math.round(cursorX + 46),
          top: 24,
          fontSize: 13,
          fontFamily: FONT_UI,
          fontWeight: '700',
          fill: '#FFFFFF',
        });
        assignMeta(label, nextId(), `${tab.label} Label`);
        objs.push(pill, icon, label);
        cursorX += activePillW;
      } else {
        const cx = cursorX + inactiveSlotW / 2;
        const icon = new Path(TAB_ICON_PATHS[tab.iconKey] || TAB_ICON_PATHS.compass, {
          left: Math.round(cx - 9),
          top: 23,
          fill: 'transparent',
          stroke: spec.inactiveColor,
          strokeWidth: 1.8,
          strokeLineCap: 'round',
          strokeLineJoin: 'round',
          scaleX: 0.8,
          scaleY: 0.8,
        });
        assignMeta(icon, nextId(), `${tab.label} Icon`);
        objs.push(icon);
        cursorX += inactiveSlotW;
      }
    });

    const dockGroup = new Group(objs, {
      left: pos.x,
      top: pos.y,
      subTargetCheck: true,
    });
    dockGroup.set({
      left: Math.round(pos.x - dockGroup.getScaledWidth() / 2),
      top: Math.round(pos.y - dockGroup.getScaledHeight() / 2),
    });
    assignMeta(dockGroup, nextId(), `${spec.brand} Dock`, { customType: 'brand-nav' });
    return dockGroup;
  }

  const slotW = barW / spec.tabs.length;

  spec.tabs.forEach((tab, idx) => {
    const centerX = slotW * idx + slotW / 2;
    const isActive = Boolean(tab.active);
    const color = isActive ? spec.activeColor : spec.inactiveColor;

    // Minimal top active accent line (Amazon style)
    if (spec.styleVariant === 'minimal-line' && isActive) {
      const topLine = new Rect({
        left: Math.round(centerX - 24),
        top: 0,
        width: 48,
        height: 3.5,
        fill: spec.indicatorBg || spec.activeColor,
        rx: 2,
        ry: 2,
      });
      assignMeta(topLine, nextId(), 'Active Line');
      objs.push(topLine);
    }

    // Pill indicator background (M3, WhatsApp, Floating Capsules, Discord, Linear)
    if (
      isActive &&
      spec.indicatorBg &&
      !tab.isCenterAction &&
      spec.styleVariant !== 'minimal-line'
    ) {
      const pillW = spec.floating ? Math.min(72, slotW - 10) : 56;
      const pillH = spec.floating ? barH - 12 : 30;
      const pillTop = spec.floating ? 6 : 10;
      const pill = new Rect({
        left: Math.round(centerX - pillW / 2),
        top: pillTop,
        width: pillW,
        height: pillH,
        fill: spec.indicatorBg,
        rx: pillH / 2,
        ry: pillH / 2,
      });
      assignMeta(pill, nextId(), 'Active Pill');
      objs.push(pill);
    }

    // Center highlighted CTA (TikTok, YouTube, Cash App, Instagram Create)
    if (tab.isCenterAction) {
      const ctaW = 42;
      const ctaH = 30;
      const ctaBg = new Rect({
        left: Math.round(centerX - ctaW / 2),
        top: Math.round((barH - ctaH) / 2 - (spec.showLabels ? 4 : 0)),
        width: ctaW,
        height: ctaH,
        fill: spec.indicatorBg || spec.activeColor,
        rx: 10,
        ry: 10,
      });
      assignMeta(ctaBg, nextId(), `${tab.label} Action Pill`);
      objs.push(ctaBg);
    }

    const iconY = spec.showLabels
      ? spec.floating
        ? 14
        : 15
      : Math.round(barH / 2 - 10);

    const iconPath = new Path(TAB_ICON_PATHS[tab.iconKey] || TAB_ICON_PATHS.home, {
      left: Math.round(centerX - 9),
      top: iconY,
      fill: 'transparent',
      stroke: tab.isCenterAction ? '#FFFFFF' : color,
      strokeWidth: isActive ? 2.1 : 1.75,
      strokeLineCap: 'round',
      strokeLineJoin: 'round',
      scaleX: 0.78,
      scaleY: 0.78,
    });
    assignMeta(iconPath, nextId(), `${tab.label} Icon`);
    objs.push(iconPath);

    if (tab.badge) {
      const badgeCircle = new Circle({
        left: Math.round(centerX + 5),
        top: iconY - 4,
        radius: 7.5,
        fill: '#FF3B30',
      });
      const badgeTxt = new IText(tab.badge, {
        left: Math.round(centerX + (tab.badge.length > 1 ? 7 : 9.5)),
        top: iconY - 2,
        fontSize: 9,
        fontFamily: FONT_UI,
        fontWeight: '700',
        fill: '#FFFFFF',
      });
      assignMeta(badgeCircle, nextId(), 'Badge Dot');
      assignMeta(badgeTxt, nextId(), 'Badge Count');
      objs.push(badgeCircle, badgeTxt);
    }

    if (spec.showLabels) {
      const lbl = new IText(tab.label, {
        left: Math.round(centerX),
        top: spec.floating ? 39 : 44,
        fontSize: 10,
        fontFamily: FONT_UI,
        fontWeight: isActive ? '600' : '500',
        fill: color,
        originX: 'center',
      });
      // Reset to top-left while preserving centered visual placement
      const halfW = (lbl.width || 30) / 2;
      lbl.set({ originX: 'left', left: Math.round(centerX - halfW) });
      assignMeta(lbl, nextId(), `${tab.label} Label`);
      objs.push(lbl);
    }
  });

  // Home indicator bar on docked bars
  if (!spec.floating) {
    const isLightBar = spec.barBg.toUpperCase().startsWith('#F') || spec.barBg.toUpperCase() === '#FFFFFF';
    const homeBar = new Rect({
      left: Math.round(barW / 2 - 64),
      top: barH - 10,
      width: 128,
      height: 4.5,
      fill: isLightBar ? '#1D1D1F' : '#FFFFFF',
      opacity: 0.35,
      rx: 2.25,
      ry: 2.25,
    });
    assignMeta(homeBar, nextId(), 'Home Indicator');
    objs.push(homeBar);
  }

  const group = new Group(objs, {
    left: pos.x,
    top: pos.y,
    subTargetCheck: true,
  });
  group.set({
    left: Math.round(pos.x - group.getScaledWidth() / 2),
    top: Math.round(pos.y - group.getScaledHeight() / 2),
  });
  assignMeta(group, nextId(), `${spec.brand} Bottom Nav`, { customType: 'brand-nav' });
  return group;
}

export function buildUnlockScreenElements(
  spec: UnlockScreenSpec,
  origin: { x: number; y: number },
  nextId: () => string,
  includeBackdrop: boolean
): FabricObject[] {
  const W = 393;
  const H = 852;
  const objs: FabricObject[] = [];

  if (includeBackdrop) {
    const bg = new Rect({
      left: origin.x,
      top: origin.y,
      width: W,
      height: H,
      fill: createLinearGradientFill(spec.bgStart, spec.bgEnd, spec.bgAngle),
      rx: 36,
      ry: 36,
      stroke: spec.badgeBorder,
      strokeWidth: 1,
      shadow: new Shadow({ color: 'rgba(0,0,0,0.32)', blur: 36, offsetX: 0, offsetY: 16 }),
    });
    assignMeta(bg, nextId(), `${spec.name} Backdrop`, {
      gradientEnabled: true,
      gradientStart: spec.bgStart,
      gradientEnd: spec.bgEnd,
      gradientAngle: spec.bgAngle,
    });
    objs.push(bg);
  }

  // Top iOS Status Row
  const statusTime = new IText('9:41', {
    left: origin.x + 30,
    top: origin.y + 20,
    fontSize: 14,
    fontFamily: FONT_UI,
    fontWeight: '600',
    fill: spec.titleColor,
  });
  const island = new Rect({
    left: origin.x + 136,
    top: origin.y + 12,
    width: 120,
    height: 32,
    fill: '#000000',
    rx: 16,
    ry: 16,
  });
  const bat = new Rect({
    left: origin.x + 340,
    top: origin.y + 22,
    width: 24,
    height: 11,
    fill: spec.titleColor,
    rx: 3,
    ry: 3,
  });
  assignMeta(statusTime, nextId(), 'Status Time');
  assignMeta(island, nextId(), 'Dynamic Island');
  assignMeta(bat, nextId(), 'Battery');
  objs.push(statusTime, island, bat);

  // Security Emblem Badge
  const badgeCircle = new Rect({
    left: origin.x + W / 2 - 32,
    top: origin.y + 92,
    width: 64,
    height: 64,
    fill: spec.badgeBg,
    stroke: spec.badgeBorder,
    strokeWidth: 1.5,
    rx: 20,
    ry: 20,
  });
  const lockIcon = new Path('M7 11V7a5 5 0 0 1 10 0v4M5 11h14v10H5z', {
    left: origin.x + W / 2 - 11,
    top: origin.y + 112,
    fill: 'transparent',
    stroke: spec.accentColor,
    strokeWidth: 2,
    strokeLineCap: 'round',
    strokeLineJoin: 'round',
    scaleX: 0.95,
    scaleY: 0.95,
  });
  assignMeta(badgeCircle, nextId(), 'Security Badge');
  assignMeta(lockIcon, nextId(), 'Lock Icon');
  objs.push(badgeCircle, lockIcon);

  // Title & Subtitle
  const title = new IText(spec.titleText, {
    left: origin.x + W / 2,
    top: origin.y + 178,
    fontSize: 24,
    fontFamily: FONT_UI,
    fontWeight: '700',
    fill: spec.titleColor,
  });
  title.set({ left: Math.round(origin.x + W / 2 - (title.width || 160) / 2) });
  assignMeta(title, nextId(), 'Unlock Title');

  const subtitle = new IText(spec.subtitleText, {
    left: origin.x + W / 2,
    top: origin.y + 212,
    fontSize: 13,
    fontFamily: FONT_UI,
    fontWeight: '500',
    fill: spec.subtitleColor,
  });
  subtitle.set({ left: Math.round(origin.x + W / 2 - (subtitle.width || 150) / 2) });
  assignMeta(subtitle, nextId(), 'Unlock Subtitle');
  objs.push(title, subtitle);

  // 4-Digit PIN Boxes (2 filled dots + 2 empty)
  const boxSize = 54;
  const boxGap = 14;
  const totalBoxesW = boxSize * 4 + boxGap * 3;
  const startBoxX = origin.x + (W - totalBoxesW) / 2;
  for (let i = 0; i < 4; i++) {
    const bx = Math.round(startBoxX + i * (boxSize + boxGap));
    const by = origin.y + 258;
    const isFilled = i < 2;
    const box = new Rect({
      left: bx,
      top: by,
      width: boxSize,
      height: boxSize,
      fill: spec.pinBoxBg,
      stroke: isFilled ? spec.accentColor : spec.pinBoxBorder,
      strokeWidth: isFilled ? 2 : 1.2,
      rx: spec.pinRadius,
      ry: spec.pinRadius,
    });
    assignMeta(box, nextId(), `PIN Slot ${i + 1}`);
    objs.push(box);

    if (isFilled) {
      const dot = new Circle({
        left: bx + boxSize / 2 - 6,
        top: by + boxSize / 2 - 6,
        radius: 6,
        fill: spec.pinFilledColor,
      });
      assignMeta(dot, nextId(), `PIN Dot ${i + 1}`);
      objs.push(dot);
    }
  }

  // Forgot Passcode Link
  const forgot = new IText('Forgot Passcode?', {
    left: origin.x + W / 2,
    top: origin.y + 332,
    fontSize: 12,
    fontFamily: FONT_UI,
    fontWeight: '600',
    fill: spec.accentColor,
  });
  forgot.set({ left: Math.round(origin.x + W / 2 - (forgot.width || 100) / 2) });
  assignMeta(forgot, nextId(), 'Forgot Passcode Link');
  objs.push(forgot);

  // 3×4 Dial Pad (1-9, Fingerprint, 0, Backspace)
  const keySize = 68;
  const colGap = 24;
  const rowGap = 18;
  const padW = keySize * 3 + colGap * 2;
  const startPadX = origin.x + (W - padW) / 2;
  const startPadY = origin.y + 388;

  const keys = [
    { label: '1', sub: '' },
    { label: '2', sub: 'ABC' },
    { label: '3', sub: 'DEF' },
    { label: '4', sub: 'GHI' },
    { label: '5', sub: 'JKL' },
    { label: '6', sub: 'MNO' },
    { label: '7', sub: 'PQRS' },
    { label: '8', sub: 'TUV' },
    { label: '9', sub: 'WXYZ' },
    { label: 'BIO', sub: '' },
    { label: '0', sub: '' },
    { label: 'DEL', sub: '' },
  ];

  keys.forEach((k, idx) => {
    const col = idx % 3;
    const row = Math.floor(idx / 3);
    const kx = Math.round(startPadX + col * (keySize + colGap));
    const ky = Math.round(startPadY + row * (keySize + rowGap));

    if (k.label === 'BIO') {
      const bioBtn = new Rect({
        left: kx,
        top: ky,
        width: keySize,
        height: keySize,
        fill: 'transparent',
        stroke: spec.badgeBorder,
        strokeWidth: 1,
        rx: spec.keyRadius,
        ry: spec.keyRadius,
      });
      const fpPath = new Path(
        'M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4M14 13.12c0 2.38 0 6.38-1 8.88M17.29 21.02c.12-.6.43-2.3.5-3.02M2 12a10 10 0 0 1 18-6M2 16h.01M21.8 16c.2-2 .131-5.354 0-6M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2M8.65 22c.21-.66.45-1.32.57-2M9 6.8a6 6 0 0 1 9 5.2v2',
        {
          left: kx + 22,
          top: ky + 22,
          fill: 'transparent',
          stroke: spec.accentColor,
          strokeWidth: 1.8,
          strokeLineCap: 'round',
          strokeLineJoin: 'round',
        }
      );
      assignMeta(bioBtn, nextId(), 'Biometric Button');
      assignMeta(fpPath, nextId(), 'Fingerprint Icon');
      objs.push(bioBtn, fpPath);
      return;
    }

    if (k.label === 'DEL') {
      const delPath = new Path('M21 4H8l-7 8 7 8h13a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zM18 9l-6 6M12 9l6 6', {
        left: kx + 22,
        top: ky + 23,
        fill: 'transparent',
        stroke: spec.subtitleColor,
        strokeWidth: 1.8,
        strokeLineCap: 'round',
        strokeLineJoin: 'round',
      });
      assignMeta(delPath, nextId(), 'Backspace Icon');
      objs.push(delPath);
      return;
    }

    const keyRect = new Rect({
      left: kx,
      top: ky,
      width: keySize,
      height: keySize,
      fill: spec.keyBg,
      stroke: spec.keyBorder,
      strokeWidth: 1,
      rx: spec.keyRadius,
      ry: spec.keyRadius,
    });
    assignMeta(keyRect, nextId(), `Key ${k.label}`);
    objs.push(keyRect);

    const numTxt = new IText(k.label, {
      left: kx + keySize / 2,
      top: k.sub ? ky + 14 : ky + 20,
      fontSize: 24,
      fontFamily: FONT_UI,
      fontWeight: '600',
      fill: spec.keyText,
    });
    numTxt.set({ left: Math.round(kx + keySize / 2 - (numTxt.width || 14) / 2) });
    assignMeta(numTxt, nextId(), `Digit ${k.label}`);
    objs.push(numTxt);

    if (k.sub) {
      const subTxt = new IText(k.sub, {
        left: kx + keySize / 2,
        top: ky + 43,
        fontSize: 9,
        fontFamily: FONT_UI,
        fontWeight: '600',
        charSpacing: 120,
        fill: spec.subtitleColor,
      });
      subTxt.set({ left: Math.round(kx + keySize / 2 - (subTxt.width || 24) / 2) });
      assignMeta(subTxt, nextId(), `Letters ${k.sub}`);
      objs.push(subTxt);
    }
  });

  // Home indicator
  const homeBar = new Rect({
    left: origin.x + W / 2 - 66,
    top: origin.y + H - 16,
    width: 132,
    height: 5,
    fill: spec.titleColor,
    opacity: 0.35,
    rx: 2.5,
    ry: 2.5,
  });
  assignMeta(homeBar, nextId(), 'Home Indicator');
  objs.push(homeBar);

  return objs;
}

export function buildUnlockScreenGroup(
  unlockId: string,
  pos: { x: number; y: number },
  nextId: () => string
): Group | null {
  const spec = UNLOCK_SCREEN_DESIGNS.find((u) => u.id === unlockId);
  if (!spec) return null;

  const elements = buildUnlockScreenElements(spec, { x: 0, y: 0 }, nextId, true);
  const group = new Group(elements, {
    left: pos.x,
    top: pos.y,
    subTargetCheck: true,
  });
  group.set({
    left: Math.round(pos.x - group.getScaledWidth() / 2),
    top: Math.round(pos.y - group.getScaledHeight() / 2),
  });
  assignMeta(group, nextId(), `Unlock: ${spec.name}`, { customType: 'unlock-screen' });
  return group;
}

export function buildBrandButton(
  buttonId: string,
  pos: { x: number; y: number },
  nextId: () => string
): Group | null {
  const spec = BRAND_BUTTON_STYLES.find((b) => b.id === buttonId);
  if (!spec) return null;

  const w = Math.max(176, Math.min(248, spec.label.length * 9 + 54));
  const h = 46;

  const rect = new Rect({
    left: 0,
    top: 0,
    width: w,
    height: h,
    fill: spec.bg,
    stroke: spec.borderColor,
    strokeWidth: spec.borderWidth,
    rx: spec.radius,
    ry: spec.radius,
    shadow: spec.shadowColor
      ? new Shadow({ color: spec.shadowColor, blur: 14, offsetX: 0, offsetY: 5 })
      : undefined,
  });
  assignMeta(rect, nextId(), `${spec.brand} Button Surface`);

  const text = new IText(spec.label, {
    left: w / 2,
    top: 14,
    fontSize: 14,
    fontFamily: FONT_UI,
    fontWeight: '600',
    fill: spec.textColor,
  });
  text.set({ left: Math.round(w / 2 - (text.width || 90) / 2) });
  assignMeta(text, nextId(), `${spec.brand} Button Label`);

  const group = new Group([rect, text], {
    left: pos.x,
    top: pos.y,
    subTargetCheck: true,
  });
  group.set({
    left: Math.round(pos.x - group.getScaledWidth() / 2),
    top: Math.round(pos.y - group.getScaledHeight() / 2),
  });
  assignMeta(group, nextId(), `${spec.brand} ${spec.variant} Button`, {
    customType: 'brand-button',
  });
  return group;
}

export interface OscellionWorkCardOptions {
  title?: string;
  subtitle?: string;
  layersLabel?: string;
  gradStart?: string;
  gradEnd?: string;
}

export function buildOscellionAsset(
  variant: string,
  pos: { x: number; y: number },
  nextId: () => string,
  workCardOptions?: OscellionWorkCardOptions
): Group {
  const makeEmblemLayers = (scale: number, offsetX: number, offsetY: number): FabricObject[] => {
    // Bottom-right metallic depth rim
    const depth = new Path(OSCELLION_EMBLEM_PATH, {
      left: offsetX + 2.5,
      top: offsetY + 3,
      scaleX: scale,
      scaleY: scale,
      fill: '#787882',
      opacity: 0.72,
    });
    assignMeta(depth, nextId(), 'Oscellion Bevel Depth');

    // Top-left crisp highlight rim
    const highlight = new Path(OSCELLION_EMBLEM_PATH, {
      left: offsetX - 1.5,
      top: offsetY - 1.5,
      scaleX: scale,
      scaleY: scale,
      fill: '#FFFFFF',
      opacity: 0.92,
    });
    assignMeta(highlight, nextId(), 'Oscellion Bevel Highlight');

    // Main brushed silver-to-white beveled face
    const face = new Path(OSCELLION_EMBLEM_PATH, {
      left: offsetX,
      top: offsetY,
      scaleX: scale,
      scaleY: scale,
      fill: new Gradient({
        type: 'linear',
        gradientUnits: 'percentage',
        coords: { x1: 0, y1: 0, x2: 1, y2: 1 },
        colorStops: [
          { offset: 0, color: '#FFFFFF' },
          { offset: 0.55, color: '#E8EAF0' },
          { offset: 1, color: '#B5BAC6' },
        ],
      }),
      shadow: new Shadow({ color: 'rgba(0,0,0,0.45)', blur: 18, offsetX: 0, offsetY: 8 }),
    });
    assignMeta(face, nextId(), 'Oscellion O Emblem', {
      gradientEnabled: true,
      gradientStart: '#FFFFFF',
      gradientEnd: '#B5BAC6',
      gradientAngle: 135,
    });

    return [depth, highlight, face];
  };

  let objs: FabricObject[] = [];
  let name = 'Oscellion Lockup';

  if (variant === 'oscellion-pill-dock') {
    const dock = buildBrandBottomNav('nav-oscellion-dock', pos, nextId);
    if (dock) return dock;
  }

  if (variant === 'oscellion-home-hero') {
    const heroW = 361;
    const heroH = 264;
    const bgCard = new Rect({
      left: 0,
      top: 0,
      width: heroW,
      height: heroH,
      fill: createLinearGradientFill('#13244D', '#4A1D7E', 138),
      stroke: 'rgba(255,255,255,0.16)',
      strokeWidth: 1,
      rx: 28,
      ry: 28,
      shadow: new Shadow({ color: 'rgba(49,76,235,0.32)', blur: 32, offsetX: 0, offsetY: 14 }),
    });
    assignMeta(bgCard, nextId(), 'Oscellion Aurora Hero Surface', {
      gradientEnabled: true,
      gradientStart: '#13244D',
      gradientEnd: '#4A1D7E',
      gradientAngle: 138,
    });

    // Soft inset radial sky glow clipped strictly inside the 361x264 rounded hero card (zero edge bleed)
    const auroraGlow = new Rect({
      left: 0,
      top: 0,
      width: heroW,
      height: heroH,
      rx: 28,
      ry: 28,
      fill: new Gradient({
        type: 'radial',
        gradientUnits: 'percentage',
        coords: { x1: 0.78, y1: 0.16, r1: 0.02, x2: 0.78, y2: 0.16, r2: 0.62 },
        colorStops: [
          { offset: 0, color: 'rgba(87, 199, 255, 0.42)' },
          { offset: 0.52, color: 'rgba(87, 199, 255, 0.14)' },
          { offset: 1, color: 'rgba(87, 199, 255, 0)' },
        ],
      }),
    });
    assignMeta(auroraGlow, nextId(), 'Aurora Sky Glow');

    const brandWord = assignMeta(
      new IText('Oscellion', {
        left: 20,
        top: 18,
        fontSize: 22,
        fontFamily: FONT_UI,
        fontWeight: '700',
        fill: '#FFFFFF',
      }),
      nextId(),
      'Oscellion Wordmark'
    );
    const brandDot = assignMeta(
      new Circle({ left: 118, top: 34, radius: 3.5, fill: '#0381FE' }),
      nextId(),
      'Oscellion Accent Dot'
    );

    const searchPill = assignMeta(
      new Rect({
        left: heroW - 88,
        top: 16,
        width: 32,
        height: 32,
        fill: 'rgba(255,255,255,0.14)',
        stroke: 'rgba(255,255,255,0.2)',
        strokeWidth: 1,
        rx: 16,
        ry: 16,
      }),
      nextId(),
      'Import Action Pill'
    );
    const searchIcon = assignMeta(
      new Path(TAB_ICON_PATHS.search, {
        left: heroW - 44,
        top: 24,
        fill: 'transparent',
        stroke: '#FFFFFF',
        strokeWidth: 2,
        scaleX: 0.72,
        scaleY: 0.72,
      }),
      nextId(),
      'Search Icon'
    );
    const searchOrb = assignMeta(
      new Rect({
        left: heroW - 50,
        top: 16,
        width: 32,
        height: 32,
        fill: 'rgba(255,255,255,0.14)',
        stroke: 'rgba(255,255,255,0.2)',
        strokeWidth: 1,
        rx: 16,
        ry: 16,
      }),
      nextId(),
      'Search Action Pill'
    );
    const importIcon = assignMeta(
      new Path(TAB_ICON_PATHS.plus, {
        left: heroW - 80,
        top: 24,
        fill: 'transparent',
        stroke: '#FFFFFF',
        strokeWidth: 2,
        scaleX: 0.72,
        scaleY: 0.72,
      }),
      nextId(),
      'Import Icon'
    );

    const heroTitle = assignMeta(
      new IText('Gradient create', {
        left: 20,
        top: 66,
        fontSize: 28,
        fontFamily: FONT_UI,
        fontWeight: '700',
        fill: '#FFFFFF',
      }),
      nextId(),
      'Hero Headline'
    );
    const heroSub = assignMeta(
      new IText('Get started  ›', {
        left: 20,
        top: 104,
        fontSize: 13,
        fontFamily: FONT_UI,
        fontWeight: '500',
        fill: 'rgba(255,255,255,0.78)',
      }),
      nextId(),
      'Hero Subtitle'
    );

    // Left Card: New gradient translucent glass card
    const newCard = assignMeta(
      new Rect({
        left: 18,
        top: 138,
        width: 158,
        height: 108,
        fill: 'rgba(255,255,255,0.14)',
        stroke: 'rgba(255,255,255,0.24)',
        strokeWidth: 1,
        rx: 20,
        ry: 20,
      }),
      nextId(),
      'New Gradient Card',
      { backdropBlur: 18 }
    );
    const newPlusCircle = assignMeta(
      new Circle({
        left: 32,
        top: 152,
        radius: 16,
        fill: 'rgba(255,255,255,0.2)',
      }),
      nextId(),
      'New Gradient Icon Bg'
    );
    const newPlus = assignMeta(
      new Path(TAB_ICON_PATHS.plus, {
        left: 40,
        top: 160,
        fill: 'transparent',
        stroke: '#FFFFFF',
        strokeWidth: 2.2,
        scaleX: 0.72,
        scaleY: 0.72,
      }),
      nextId(),
      'New Gradient Plus'
    );
    const newLabel = assignMeta(
      new IText('New gradient', {
        left: 32,
        top: 208,
        fontSize: 14,
        fontFamily: FONT_UI,
        fontWeight: '600',
        fill: '#FFFFFF',
      }),
      nextId(),
      'New Gradient Label'
    );

    // Right Card: Generate iridescent Pro Magic card + floating badge
    const genCard = assignMeta(
      new Rect({
        left: 185,
        top: 138,
        width: 158,
        height: 108,
        fill: createLinearGradientFill('#FF4D9D', '#00D2FF', 132),
        stroke: 'rgba(255,255,255,0.32)',
        strokeWidth: 1,
        rx: 20,
        ry: 20,
      }),
      nextId(),
      'Generate Magic Card',
      {
        gradientEnabled: true,
        gradientStart: '#FF4D9D',
        gradientEnd: '#00D2FF',
        gradientAngle: 132,
      }
    );
    const proBadge = assignMeta(
      new Rect({
        left: 256,
        top: 129,
        width: 76,
        height: 22,
        fill: '#0A0A0E',
        stroke: 'rgba(255,255,255,0.28)',
        strokeWidth: 1,
        rx: 11,
        ry: 11,
      }),
      nextId(),
      'Pro Magic Badge'
    );
    const proBadgeTxt = assignMeta(
      new IText('Pro Magic', {
        left: 268,
        top: 134,
        fontSize: 10,
        fontFamily: FONT_UI,
        fontWeight: '700',
        fill: '#FFFFFF',
      }),
      nextId(),
      'Pro Magic Label'
    );
    const genSpark = assignMeta(
      new Path(TAB_ICON_PATHS.sparkles, {
        left: 201,
        top: 158,
        fill: 'transparent',
        stroke: '#FFFFFF',
        strokeWidth: 2,
        scaleX: 0.85,
        scaleY: 0.85,
      }),
      nextId(),
      'Generate Sparkles'
    );
    const genLabel = assignMeta(
      new IText('Generate', {
        left: 200,
        top: 208,
        fontSize: 14,
        fontFamily: FONT_UI,
        fontWeight: '700',
        fill: '#FFFFFF',
      }),
      nextId(),
      'Generate Label'
    );

    objs = [
      bgCard,
      auroraGlow,
      brandWord,
      brandDot,
      searchPill,
      importIcon,
      searchOrb,
      searchIcon,
      heroTitle,
      heroSub,
      newCard,
      newPlusCircle,
      newPlus,
      newLabel,
      genCard,
      proBadge,
      proBadgeTxt,
      genSpark,
      genLabel,
    ];
    name = 'Oscellion Home Aurora Hero';
  } else if (variant === 'oscellion-work-card') {
    const cardW = 172;
    const cardH = 216;
    const shell = assignMeta(
      new Rect({
        left: 0,
        top: 0,
        width: cardW,
        height: cardH,
        fill: '#1C1C1E',
        stroke: 'rgba(255,255,255,0.12)',
        strokeWidth: 1,
        rx: 20,
        ry: 20,
      }),
      nextId(),
      'Work Card Shell'
    );
    const cardTitle = workCardOptions?.title || 'Aurora Silk 01';
    const cardSubtitle = workCardOptions?.subtitle || 'Edited today · 1080p';
    const cardLayers = workCardOptions?.layersLabel || '2 Lyr';
    const gStart = workCardOptions?.gradStart || '#57C7FF';
    const gEnd = workCardOptions?.gradEnd || '#7B2CBF';

    const art = assignMeta(
      new Rect({
        left: 8,
        top: 8,
        width: cardW - 16,
        height: 144,
        fill: createLinearGradientFill(gStart, gEnd, 135),
        rx: 14,
        ry: 14,
      }),
      nextId(),
      'Work Artwork Preview',
      {
        gradientEnabled: true,
        gradientStart: gStart,
        gradientEnd: gEnd,
        gradientAngle: 135,
      }
    );
    const badgeBg = assignMeta(
      new Rect({
        left: 16,
        top: 16,
        width: 66,
        height: 20,
        fill: 'rgba(0,0,0,0.48)',
        rx: 10,
        ry: 10,
      }),
      nextId(),
      'Wallpaper Badge'
    );
    const badgeTxt = assignMeta(
      new IText('Wallpaper', {
        left: 24,
        top: 20,
        fontSize: 9.5,
        fontFamily: FONT_UI,
        fontWeight: '600',
        fill: '#FFFFFF',
      }),
      nextId(),
      'Wallpaper Text'
    );
    const layerPill = assignMeta(
      new Rect({
        left: cardW - 58,
        top: 124,
        width: 44,
        height: 20,
        fill: 'rgba(0,0,0,0.52)',
        rx: 10,
        ry: 10,
      }),
      nextId(),
      'Layer Count Pill'
    );
    const layerTxt = assignMeta(
      new IText(cardLayers, {
        left: cardW - 49,
        top: 128,
        fontSize: 9.5,
        fontFamily: FONT_UI,
        fontWeight: '600',
        fill: '#FFFFFF',
      }),
      nextId(),
      'Layer Count Text'
    );
    const title = assignMeta(
      new IText(cardTitle, {
        left: 12,
        top: 162,
        fontSize: 13,
        fontFamily: FONT_UI,
        fontWeight: '600',
        fill: '#FFFFFF',
      }),
      nextId(),
      'Work Title'
    );
    const meta = assignMeta(
      new IText(cardSubtitle, {
        left: 12,
        top: 184,
        fontSize: 10.5,
        fontFamily: FONT_UI,
        fontWeight: '400',
        fill: '#8E8E93',
      }),
      nextId(),
      'Work Metadata'
    );
    objs = [shell, art, badgeBg, badgeTxt, layerPill, layerTxt, title, meta];
    name = 'Oscellion Gradient Work Card';
  } else if (variant === 'oscellion-emblem') {
    objs = makeEmblemLayers(0.18, 0, 0);
    name = 'Oscellion Beveled Emblem';
  } else if (variant === 'oscellion-caps') {
    objs = [
      ...makeEmblemLayers(0.11, 0, 0),
      assignMeta(
        new IText('SCELLION', {
          left: 84,
          top: 16,
          fontSize: 38,
          fontFamily: FONT_UI,
          fontWeight: '700',
          charSpacing: 160,
          fill: '#F5F5F7',
        }),
        nextId(),
        'SCELLION Wordmark'
      ),
    ];
    name = 'Oscellion Uppercase Lockup';
  } else if (variant === 'oscellion-dark-card') {
    const card = new Rect({
      left: 0,
      top: 0,
      width: 353,
      height: 210,
      fill: createLinearGradientFill('#141418', '#09090B', 145),
      stroke: '#2E2E34',
      strokeWidth: 1.5,
      rx: 24,
      ry: 24,
      shadow: new Shadow({ color: 'rgba(0,0,0,0.5)', blur: 32, offsetX: 0, offsetY: 14 }),
    });
    assignMeta(card, nextId(), 'Oscellion Obsidian Card', {
      gradientEnabled: true,
      gradientStart: '#141418',
      gradientEnd: '#09090B',
      gradientAngle: 145,
      bevelEnabled: true,
      bevelSize: 2,
      bevelAngle: 135,
      bevelStrength: 40,
      bevelHighlightColor: '#FFFFFF',
      bevelShadowColor: '#000000',
    });

    const emblem = makeEmblemLayers(0.11, 36, 48);
    const wordmark = assignMeta(
      new IText('scellion', {
        left: 118,
        top: 59,
        fontSize: 42,
        fontFamily: FONT_UI,
        fontWeight: '600',
        charSpacing: -20,
        fill: '#FFFFFF',
      }),
      nextId(),
      'scellion Wordmark'
    );
    const tagline = assignMeta(
      new IText('PRECISION DESIGN ARCHITECTURE', {
        left: 38,
        top: 148,
        fontSize: 10,
        fontFamily: 'JetBrains Mono',
        fontWeight: '500',
        charSpacing: 180,
        fill: '#8E8E93',
      }),
      nextId(),
      'Brand Tagline'
    );
    objs = [card, ...emblem, wordmark, tagline];
    name = 'Oscellion Hero Card';
  } else {
    // Classic oscellion-wordmark
    objs = [
      ...makeEmblemLayers(0.115, 0, 0),
      assignMeta(
        new IText('scellion', {
          left: 84,
          top: 12,
          fontSize: 44,
          fontFamily: FONT_UI,
          fontWeight: '600',
          charSpacing: -20,
          fill: '#FFFFFF',
        }),
        nextId(),
        'scellion Wordmark'
      ),
    ];
    name = 'Oscellion Classic Lockup';
  }

  const group = new Group(objs, {
    left: pos.x,
    top: pos.y,
    subTargetCheck: true,
  });
  group.set({
    left: Math.round(pos.x - group.getScaledWidth() / 2),
    top: Math.round(pos.y - group.getScaledHeight() / 2),
  });
  assignMeta(group, nextId(), name, { customType: 'brand-lockup' });
  return group;
}
