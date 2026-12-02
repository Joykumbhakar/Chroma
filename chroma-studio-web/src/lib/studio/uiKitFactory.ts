import { Circle, FabricObject, Gradient, Group, IText, Line, Path, Rect, Shadow } from 'fabric';
import type { TemplateId, UIKitItemMeta } from './types';
import type { StudioFabricObject } from './fabricExtensions';
import { buildBrandBottomNav, buildBrandButton, buildOscellionAsset, buildUnlockScreenElements } from './brandAssetsFactory';
import { UNLOCK_SCREEN_DESIGNS } from './brandAssetsData';

export const UI_KIT_CATALOG: UIKitItemMeta[] = [
  // Cards & Containers
  { id: 'card-basic', title: 'Standard Card', category: 'Cards & Containers', keywords: 'card container panel modal box', colSpan: 2 },
  { id: 'card-metric', title: 'Metric Summary Card', category: 'Cards & Containers', keywords: 'metric kpi stat analytics card chart', colSpan: 2 },
  { id: 'card-sheet', title: 'Action Sheet', category: 'Cards & Containers', keywords: 'sheet modal bottom drawer dialog popup', colSpan: 2 },

  // Navigation & Status
  { id: 'nav-cinematic-arc', title: 'Cinematic Arc Profile Nav', category: 'Navigation & Status', keywords: 'arc light clay tab bar profile nav underline beam glow', colSpan: 2 },
  { id: 'ios-status', title: 'iOS Status Bar', category: 'Navigation & Status', keywords: 'ios status bar dynamic island phone top', colSpan: 2 },
  { id: 'nav-glass', title: 'Translucent Navbar', category: 'Navigation & Status', keywords: 'navbar header navigation glass blur top bar', colSpan: 2 },
  { id: 'nav-segmented', title: 'Segmented Control', category: 'Navigation & Status', keywords: 'segmented tabs switcher filter navigation', colSpan: 2 },
  { id: 'bottom-nav', title: 'Bottom Tab Bar', category: 'Navigation & Status', keywords: 'bottom nav tab bar ios footer menu', colSpan: 2 },

  // Forms & Controls
  { id: 'button-primary', title: 'Primary Button', category: 'Forms & Controls', keywords: 'button primary filled cta action blue', colSpan: 1 },
  { id: 'button-outline', title: 'Tinted Button', category: 'Forms & Controls', keywords: 'button secondary outline tinted action', colSpan: 1 },
  { id: 'input-field', title: 'Text Input Field', category: 'Forms & Controls', keywords: 'input text field form entry', colSpan: 2 },
  { id: 'form-search', title: 'Search Field', category: 'Forms & Controls', keywords: 'search bar input filter query', colSpan: 2 },
  { id: 'form-password', title: 'Password Input', category: 'Forms & Controls', keywords: 'password lock secure input field', colSpan: 2 },
  { id: 'form-toggle', title: 'iOS Toggle Switch', category: 'Forms & Controls', keywords: 'toggle switch boolean settings control', colSpan: 2 },

  // Social & Media
  { id: 'social-post', title: 'Feed Post Card', category: 'Social & Media', keywords: 'social post card photo feed instagram', colSpan: 2 },
  { id: 'social-story', title: 'Story Avatar Ring', category: 'Social & Media', keywords: 'story ring avatar profile status', colSpan: 1 },
  { id: 'chat-bubble', title: 'Message Bubble', category: 'Social & Media', keywords: 'chat bubble message imessage conversation', colSpan: 1 },
  { id: 'social-profile', title: 'Profile Stats Row', category: 'Social & Media', keywords: 'profile stats followers posts header', colSpan: 2 },

  // Tracking & Progress
  { id: 'track-logistics', title: 'Delivery Timeline', category: 'Tracking & Progress', keywords: 'logistics shipping tracking timeline delivery', colSpan: 2 },
  { id: 'track-wizard', title: 'Step Indicator', category: 'Tracking & Progress', keywords: 'wizard steps onboarding progress stepper', colSpan: 2 },
  { id: 'track-progress', title: 'Progress Bar', category: 'Tracking & Progress', keywords: 'progress bar loading meter', colSpan: 2 },
];

export const STARTER_TEMPLATES: Array<{
  id: TemplateId;
  name: string;
  description: string;
  screensCount: number;
}> = [
  {
    id: 'ios-app-flow',
    name: 'iOS Health & Focus Flow',
    description: 'Two linked iPhone 16 Pro screens with interactive navigation ready to play.',
    screensCount: 2,
  },
  {
    id: 'social-feed',
    name: 'Editorial Social Feed',
    description: 'Mobile feed screen with stories, post card, and bottom tab navigation.',
    screensCount: 2,
  },
  {
    id: 'analytics-cards',
    name: 'iPad Analytics Workspace',
    description: 'Tablet layout featuring metric cards, progress indicators, and segmented tabs.',
    screensCount: 1,
  },
  {
    id: 'oscellion-home',
    name: 'Oscellion Home Studio',
    description: 'Aurora hero, New gradient & Pro Magic cards, works grid, and Liquid Glass dock.',
    screensCount: 2,
  },
  {
    id: 'oscellion-brand',
    name: 'Oscellion Vault & Brand Kit',
    description: 'Beveled Oscellion splash screen linked to Cobalt Unlock screen & iOS 26 dock.',
    screensCount: 2,
  },
  {
    id: 'blank-mobile',
    name: 'Blank iPhone 16 Pro',
    description: 'Clean single screen frame ready for custom design from scratch.',
    screensCount: 1,
  },
];

const FONT_UI =
  '-apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, Helvetica, Arial, sans-serif';

function assignMeta(obj: FabricObject, id: string, name: string, extra?: Partial<StudioFabricObject>): StudioFabricObject {
  const s = obj as StudioFabricObject;
  s.id = id;
  s.name = name;
  if (extra) {
    Object.assign(s, extra);
  }
  return s;
}

export function buildUIKitComponent(
  type: string,
  pos: { x: number; y: number },
  nextId: () => string
): Group | null {
  const pOpts = {
    fill: 'transparent',
    stroke: '#8E8E93',
    strokeWidth: 1.8,
    strokeLineCap: 'round' as const,
    strokeLineJoin: 'round' as const,
  };

  let objs: FabricObject[] = [];
  let groupName = 'UI Component';

  switch (type) {
    case 'card-basic': {
      const bg = new Rect({
        left: 0, top: 0, width: 320, height: 156, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 16, ry: 16,
        shadow: new Shadow({ color: 'rgba(0,0,0,0.22)', blur: 18, offsetX: 0, offsetY: 8 }),
      });
      const title = new IText('Design Review', { left: 20, top: 20, fontSize: 16, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const meta = new IText('Updated 12m ago · 4 screens', { left: 20, top: 44, fontSize: 12, fontFamily: FONT_UI, fill: '#98989D' });
      const desc = new IText('Clean grouped container with refined spacing\nand subtle border separation.', { left: 20, top: 76, fontSize: 13, fontFamily: FONT_UI, fill: '#D1D1D6', lineHeight: 1.45 });
      objs = [bg, title, meta, desc];
      groupName = 'Standard Card';
      break;
    }
    case 'card-metric': {
      const bg = new Rect({ left: 0, top: 0, width: 320, height: 128, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 16, ry: 16 });
      const label = new IText('Weekly Focus Time', { left: 20, top: 18, fontSize: 12, fontFamily: FONT_UI, fontWeight: '500', fill: '#98989D' });
      const val = new IText('18h 42m', { left: 20, top: 40, fontSize: 28, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
      const delta = new IText('+14% vs last week', { left: 20, top: 82, fontSize: 12, fontFamily: FONT_UI, fontWeight: '600', fill: '#30D158' });
      const bar1 = new Rect({ left: 210, top: 74, width: 12, height: 32, fill: '#3A3A3C', rx: 4, ry: 4 });
      const bar2 = new Rect({ left: 228, top: 58, width: 12, height: 48, fill: '#3A3A3C', rx: 4, ry: 4 });
      const bar3 = new Rect({ left: 246, top: 66, width: 12, height: 40, fill: '#3A3A3C', rx: 4, ry: 4 });
      const bar4 = new Rect({ left: 264, top: 44, width: 12, height: 62, fill: '#0A84FF', rx: 4, ry: 4 });
      const bar5 = new Rect({ left: 282, top: 34, width: 12, height: 72, fill: '#0A84FF', rx: 4, ry: 4 });
      objs = [bg, label, val, delta, bar1, bar2, bar3, bar4, bar5];
      groupName = 'Metric Summary Card';
      break;
    }
    case 'card-sheet': {
      const bg = new Rect({
        left: 0, top: 0, width: 353, height: 220, fill: '#1C1C1E', stroke: '#38383A', strokeWidth: 1, rx: 24, ry: 24,
        shadow: new Shadow({ color: 'rgba(0,0,0,0.45)', blur: 32, offsetX: 0, offsetY: 12 }),
      });
      const grabber = new Rect({ left: 158, top: 10, width: 38, height: 5, fill: '#48484A', rx: 2.5, ry: 2.5 });
      const title = new IText('Share Prototype', { left: 24, top: 32, fontSize: 18, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const body = new IText('Anyone with this link can preview and test\ninteractive screen flows.', { left: 24, top: 62, fontSize: 13, fontFamily: FONT_UI, fill: '#98989D', lineHeight: 1.4 });
      const btn = new Rect({ left: 24, top: 146, width: 305, height: 48, fill: '#0A84FF', rx: 12, ry: 12 });
      const btnText = new IText('Copy Share Link', { left: 120, top: 161, fontSize: 14, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      objs = [bg, grabber, title, body, btn, btnText];
      groupName = 'Action Sheet';
      break;
    }
    case 'ios-status': {
      const rect = new Rect({ left: 0, top: 0, width: 393, height: 52, fill: 'transparent' });
      const time = new IText('9:41', { left: 28, top: 17, fontSize: 15, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const island = new Rect({ left: 136, top: 10, width: 120, height: 34, fill: '#000000', rx: 17, ry: 17 });
      const cell = new Path('M2 20h.01M7 20v-4M12 20v-8M17 20V8M22 20V4', { ...pOpts, stroke: '#FFFFFF', scaleX: 0.62, scaleY: 0.62, left: 300, top: 18 });
      const wifi = new Path('M12 20h.01M2 8.82a15 15 0 0 1 20 0M5 12.86a11 11 0 0 1 14 0M8.5 16.43a6 6 0 0 1 7 0', { ...pOpts, stroke: '#FFFFFF', scaleX: 0.62, scaleY: 0.62, left: 322, top: 18 });
      const bat = new Rect({ left: 344, top: 19, width: 22, height: 11, fill: '#FFFFFF', rx: 3, ry: 3 });
      objs = [rect, time, island, cell, wifi, bat];
      groupName = 'iOS Status Bar';
      break;
    }
    case 'nav-glass': {
      const bg = new Rect({ left: 0, top: 0, width: 353, height: 56, fill: 'rgba(44, 44, 46, 0.72)', stroke: 'rgba(255,255,255,0.1)', strokeWidth: 1, rx: 16, ry: 16 });
      (bg as StudioFabricObject).backdropBlur = 16;
      const menuIcon = new Path('M4 6h16M4 12h16M4 18h16', { ...pOpts, stroke: '#FFFFFF', scaleX: 0.72, scaleY: 0.72, left: 18, top: 20 });
      const title = new IText('Overview', { left: 142, top: 18, fontSize: 15, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const avatar = new Circle({ left: 312, top: 14, radius: 14, fill: '#0A84FF' });
      objs = [bg, menuIcon, title, avatar];
      groupName = 'Translucent Navbar';
      break;
    }
    case 'nav-segmented': {
      const bg = new Rect({ left: 0, top: 0, width: 353, height: 38, fill: '#2C2C2E', rx: 10, ry: 10 });
      const active = new Rect({ left: 3, top: 3, width: 114, height: 32, fill: '#48484A', rx: 8, ry: 8 });
      const t1 = new IText('Daily', { left: 42, top: 11, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const t2 = new IText('Weekly', { left: 153, top: 11, fontSize: 13, fontFamily: FONT_UI, fontWeight: '500', fill: '#98989D' });
      const t3 = new IText('Monthly', { left: 266, top: 11, fontSize: 13, fontFamily: FONT_UI, fontWeight: '500', fill: '#98989D' });
      objs = [bg, active, t1, t2, t3];
      groupName = 'Segmented Control';
      break;
    }
    case 'bottom-nav': {
      const rect = new Rect({ left: 0, top: 0, width: 393, height: 82, fill: '#1C1C1E', stroke: '#38383A', strokeWidth: 1 });
      const indicator = new Rect({ left: 130, top: 69, width: 133, height: 5, fill: '#FFFFFF', rx: 2.5, ry: 2.5 });
      const icon1 = new Path('M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z', { ...pOpts, scaleX: 0.85, scaleY: 0.85, left: 42, top: 16, stroke: '#0A84FF' });
      const icon2 = new Path('M21 21l-4.3-4.3M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z', { ...pOpts, scaleX: 0.85, scaleY: 0.85, left: 142, top: 16 });
      const icon3 = new Path('M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9M13.73 21a2 2 0 0 1-3.46 0', { ...pOpts, scaleX: 0.85, scaleY: 0.85, left: 242, top: 16 });
      const icon4 = new Path('M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z', { ...pOpts, scaleX: 0.85, scaleY: 0.85, left: 334, top: 16 });
      objs = [rect, indicator, icon1, icon2, icon3, icon4];
      groupName = 'Bottom Tab Bar';
      break;
    }
    case 'button-primary': {
      const rect = new Rect({ left: 0, top: 0, width: 164, height: 48, fill: '#0A84FF', rx: 12, ry: 12 });
      const text = new IText('Continue', { left: 50, top: 14, fontSize: 15, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      objs = [rect, text];
      groupName = 'Primary Button';
      break;
    }
    case 'button-outline': {
      const rect = new Rect({ left: 0, top: 0, width: 164, height: 48, fill: 'rgba(10, 132, 255, 0.14)', stroke: '#0A84FF', strokeWidth: 1.5, rx: 12, ry: 12 });
      const text = new IText('Learn More', { left: 42, top: 14, fontSize: 15, fontFamily: FONT_UI, fontWeight: '600', fill: '#0A84FF' });
      objs = [rect, text];
      groupName = 'Tinted Button';
      break;
    }
    case 'input-field': {
      const rect = new Rect({ left: 0, top: 0, width: 320, height: 46, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 12, ry: 12 });
      const text = new IText('Email address', { left: 16, top: 14, fontSize: 14, fontFamily: FONT_UI, fill: '#8E8E93' });
      objs = [rect, text];
      groupName = 'Text Input Field';
      break;
    }
    case 'form-search': {
      const rect = new Rect({ left: 0, top: 0, width: 353, height: 40, fill: '#2C2C2E', rx: 12, ry: 12 });
      const icon = new Path('M21 21l-4.3-4.3M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z', { ...pOpts, left: 14, top: 11, scaleX: 0.72, scaleY: 0.72 });
      const text = new IText('Search', { left: 40, top: 11, fontSize: 14, fontFamily: FONT_UI, fill: '#8E8E93' });
      objs = [rect, icon, text];
      groupName = 'Search Field';
      break;
    }
    case 'form-password': {
      const rect = new Rect({ left: 0, top: 0, width: 320, height: 46, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 12, ry: 12 });
      const lockIcon = new Path('M7 11V7a5 5 0 0 1 10 0v4M5 11h14v10H5z', { ...pOpts, left: 14, top: 14, scaleX: 0.72, scaleY: 0.72 });
      const dots = new IText('••••••••••', { left: 42, top: 13, fontSize: 16, fontFamily: FONT_UI, fill: '#F5F5F7' });
      objs = [rect, lockIcon, dots];
      groupName = 'Password Input';
      break;
    }
    case 'form-toggle': {
      const track = new Rect({ left: 0, top: 0, width: 51, height: 31, fill: '#30D158', rx: 15.5, ry: 15.5 });
      const thumb = new Circle({
        left: 22, top: 2, radius: 13.5, fill: '#FFFFFF',
        shadow: new Shadow({ color: 'rgba(0,0,0,0.28)', blur: 5, offsetX: 0, offsetY: 2 }),
      });
      objs = [track, thumb];
      groupName = 'iOS Toggle Switch';
      break;
    }
    case 'social-post': {
      const bg = new Rect({ left: 0, top: 0, width: 353, height: 316, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 18, ry: 18 });
      const avatar = new Circle({ left: 16, top: 16, radius: 16, fill: '#0A84FF' });
      const name = new IText('Clara Chen', { left: 56, top: 17, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const time = new IText('San Francisco · 2h ago', { left: 56, top: 34, fontSize: 11, fontFamily: FONT_UI, fill: '#98989D' });
      const img = new Rect({ left: 12, top: 62, width: 329, height: 196, fill: '#3A3A3C', rx: 12, ry: 12 });
      const caption = new IText('Minimal studio desk setup in morning light.', { left: 16, top: 274, fontSize: 13, fontFamily: FONT_UI, fill: '#E5E5EA' });
      objs = [bg, avatar, name, time, img, caption];
      groupName = 'Feed Post Card';
      break;
    }
    case 'social-story': {
      const ring = new Circle({ left: 0, top: 0, radius: 34, fill: 'transparent', stroke: '#0A84FF', strokeWidth: 2.5 });
      const inner = new Circle({ left: 4, top: 4, radius: 30, fill: '#3A3A3C' });
      objs = [ring, inner];
      groupName = 'Story Avatar Ring';
      break;
    }
    case 'chat-bubble': {
      const bg = new Rect({ left: 0, top: 0, width: 236, height: 58, fill: '#0A84FF', rx: 18, ry: 18 });
      const txt = new IText('Prototype is ready for review!', { left: 16, top: 14, fontSize: 13, fontFamily: FONT_UI, fill: '#FFFFFF' });
      const time = new IText('10:42 AM', { left: 174, top: 36, fontSize: 10, fontFamily: FONT_UI, fill: 'rgba(255,255,255,0.75)' });
      objs = [bg, txt, time];
      groupName = 'Message Bubble';
      break;
    }
    case 'social-profile': {
      const bg = new Rect({ left: 0, top: 0, width: 353, height: 76, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 16, ry: 16 });
      const n1 = new IText('128', { left: 42, top: 17, fontSize: 17, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
      const t1 = new IText('Posts', { left: 42, top: 42, fontSize: 11, fontFamily: FONT_UI, fill: '#98989D' });
      const n2 = new IText('14.2K', { left: 146, top: 17, fontSize: 17, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
      const t2 = new IText('Followers', { left: 146, top: 42, fontSize: 11, fontFamily: FONT_UI, fill: '#98989D' });
      const n3 = new IText('312', { left: 266, top: 17, fontSize: 17, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
      const t3 = new IText('Following', { left: 266, top: 42, fontSize: 11, fontFamily: FONT_UI, fill: '#98989D' });
      objs = [bg, n1, t1, n2, t2, n3, t3];
      groupName = 'Profile Stats Row';
      break;
    }
    case 'track-logistics': {
      const bg = new Rect({ left: 0, top: 0, width: 353, height: 88, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 16, ry: 16 });
      const title = new IText('Order #8421 · Out for Delivery', { left: 18, top: 14, fontSize: 12, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const trackBg = new Line([40, 48, 312, 48], { stroke: '#48484A', strokeWidth: 3 });
      const trackActive = new Line([40, 48, 222, 48], { stroke: '#30D158', strokeWidth: 3 });
      const n1 = new Circle({ left: 32, top: 40, radius: 8, fill: '#30D158' });
      const n2 = new Circle({ left: 122, top: 40, radius: 8, fill: '#30D158' });
      const n3 = new Circle({ left: 214, top: 40, radius: 8, fill: '#30D158' });
      const n4 = new Circle({ left: 304, top: 40, radius: 8, fill: '#3A3A3C', stroke: '#636366', strokeWidth: 1.5 });
      const t1 = new IText('Placed', { left: 24, top: 62, fontSize: 10, fontFamily: FONT_UI, fill: '#30D158' });
      const t2 = new IText('Packed', { left: 114, top: 62, fontSize: 10, fontFamily: FONT_UI, fill: '#30D158' });
      const t3 = new IText('Transit', { left: 206, top: 62, fontSize: 10, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' });
      const t4 = new IText('Arrived', { left: 294, top: 62, fontSize: 10, fontFamily: FONT_UI, fill: '#8E8E93' });
      objs = [bg, title, trackBg, trackActive, n1, n2, n3, n4, t1, t2, t3, t4];
      groupName = 'Delivery Timeline';
      break;
    }
    case 'track-wizard': {
      const bg = new Rect({ left: 0, top: 0, width: 320, height: 52, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 14, ry: 14 });
      const line = new Line([40, 26, 280, 26], { stroke: '#48484A', strokeWidth: 2 });
      const lineActive = new Line([40, 26, 120, 26], { stroke: '#0A84FF', strokeWidth: 2 });
      const s1 = new Circle({ left: 28, top: 14, radius: 12, fill: '#0A84FF' });
      const s1T = new IText('1', { left: 36, top: 19, fontSize: 11, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
      const s2 = new Circle({ left: 108, top: 14, radius: 12, fill: '#0A84FF' });
      const s2T = new IText('2', { left: 116, top: 19, fontSize: 11, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
      const s3 = new Circle({ left: 188, top: 14, radius: 12, fill: '#3A3A3C' });
      const s3T = new IText('3', { left: 196, top: 19, fontSize: 11, fontFamily: FONT_UI, fill: '#98989D' });
      const s4 = new Circle({ left: 268, top: 14, radius: 12, fill: '#3A3A3C' });
      const s4T = new IText('4', { left: 276, top: 19, fontSize: 11, fontFamily: FONT_UI, fill: '#98989D' });
      objs = [bg, line, lineActive, s1, s1T, s2, s2T, s3, s3T, s4, s4T];
      groupName = 'Step Indicator';
      break;
    }
    case 'track-progress': {
      const bg = new Rect({ left: 0, top: 0, width: 280, height: 8, fill: '#3A3A3C', rx: 4, ry: 4 });
      const fill = new Rect({ left: 0, top: 0, width: 186, height: 8, fill: '#0A84FF', rx: 4, ry: 4 });
      objs = [bg, fill];
      groupName = 'Progress Bar';
      break;
    }
    default:
      return null;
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
  assignMeta(group, nextId(), groupName);
  return group;
}

export function buildTemplateObjects(
  templateId: TemplateId,
  nextObjId: () => string
): { artboards: Rect[]; elements: FabricObject[] } {
  const artboards: Rect[] = [];
  const elements: FabricObject[] = [];

  const makeScreen = (id: string, name: string, left: number, top: number, width: number, height: number, fill: string, rx = 36) => {
    const ab = new Rect({
      left,
      top,
      width,
      height,
      fill,
      rx,
      ry: rx,
      selectable: false,
      evented: false,
      shadow: new Shadow({ color: 'rgba(0,0,0,0.32)', blur: 48, offsetX: 0, offsetY: 18 }),
    });
    assignMeta(ab, id, name, { isArtboard: true });
    return ab;
  };

  if (templateId === 'blank-mobile') {
    artboards.push(makeScreen('artboard_1', 'Screen 1', 160, 80, 393, 852, '#1C1C1E'));
    return { artboards, elements };
  }

  if (templateId === 'oscellion-brand') {
    const ab1 = makeScreen('artboard_1', 'Oscellion Splash', 120, 80, 393, 852, '#0B0B0E');
    const ab2 = makeScreen('artboard_2', 'Vault Unlock', 613, 80, 393, 852, '#0B1D4A');
    artboards.push(ab1, ab2);

    const status1 = buildUIKitComponent('ios-status', { x: 120 + 196.5, y: 80 + 26 }, nextObjId);
    const heroCard = buildOscellionAsset('oscellion-dark-card', { x: 120 + 196.5, y: 290 }, nextObjId);
    const cta = buildBrandButton('btn-apple-primary', { x: 120 + 196.5, y: 520 }, nextObjId);
    if (cta) {
      assignMeta(cta, cta.get('id') || nextObjId(), 'Unlock Vault CTA', {
        protoTargetId: 'artboard_2',
        protoTransition: 'slide-up',
      });
    }
    const nav = buildBrandBottomNav('nav-apple-ios26', { x: 120 + 196.5, y: 80 + 852 - 52 }, nextObjId);

    const cobaltSpec = UNLOCK_SCREEN_DESIGNS[1];
    const unlockEls = buildUnlockScreenElements(cobaltSpec, { x: 613, y: 80 }, nextObjId, false);
    const backBtn = new Group(
      [
        new Rect({ left: 0, top: 0, width: 92, height: 34, fill: 'rgba(255,255,255,0.12)', rx: 10, ry: 10 }),
        new IText('← Back', { left: 18, top: 8, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' }),
      ],
      { left: 633, top: 136, subTargetCheck: true }
    );
    assignMeta(backBtn, nextObjId(), 'Back to Splash', {
      protoTargetId: 'artboard_1',
      protoTransition: 'fade',
    });

    [status1, heroCard, cta, nav, ...unlockEls, backBtn].forEach((el) => {
      if (el) elements.push(el);
    });
    return { artboards, elements };
  }

  if (templateId === 'oscellion-home') {
    const ab1 = makeScreen('artboard_1', 'Oscellion Home', 120, 80, 393, 852, '#0A0A0E');
    const ab2 = makeScreen('artboard_2', 'Chroma Editor', 613, 80, 393, 852, '#0D1117');
    artboards.push(ab1, ab2);

    // Screen 1: Oscellion Home (from HomeScreen.kt + HomeActivity.kt)
    const status1 = buildUIKitComponent('ios-status', { x: 120 + 196.5, y: 80 + 26 }, nextObjId);
    const homeHero = buildOscellionAsset('oscellion-home-hero', { x: 120 + 196.5, y: 80 + 194 }, nextObjId);
    assignMeta(homeHero, homeHero.get('id') || nextObjId(), 'Oscellion Home Aurora Hero', {
      protoTargetId: 'artboard_2',
      protoTransition: 'slide-left',
    });

    const worksHeading = assignMeta(
      new IText('Recent Works', {
        left: 140,
        top: 430,
        fontSize: 17,
        fontFamily: FONT_UI,
        fontWeight: '700',
        fill: '#FFFFFF',
      }),
      nextObjId(),
      'Recent Works Heading'
    );
    const viewBadge = assignMeta(
      new IText('Grid · 2 items', {
        left: 416,
        top: 434,
        fontSize: 11,
        fontFamily: FONT_UI,
        fontWeight: '500',
        fill: '#8E8E93',
      }),
      nextObjId(),
      'Works View Mode'
    );

    const workCard1 = buildOscellionAsset('oscellion-work-card', { x: 120 + 106, y: 572 }, nextObjId, {
      title: 'Aurora Silk 01',
      subtitle: 'Edited today · 1080p',
      layersLabel: '2 Lyr',
      gradStart: '#57C7FF',
      gradEnd: '#7B2CBF',
    });
    assignMeta(workCard1, workCard1.get('id') || nextObjId(), 'Aurora Silk 01 Card', {
      protoTargetId: 'artboard_2',
      protoTransition: 'slide-up',
    });
    const workCard2 = buildOscellionAsset('oscellion-work-card', { x: 120 + 288, y: 572 }, nextObjId, {
      title: 'Pro Magic 02',
      subtitle: 'Edited 12m ago · 4K',
      layersLabel: '3 Lyr',
      gradStart: '#FF4D9D',
      gradEnd: '#8C52FF',
    });
    assignMeta(workCard2, workCard2.get('id') || nextObjId(), 'Pro Magic 02 Card', {
      protoTargetId: 'artboard_2',
      protoTransition: 'slide-up',
    });

    const dock1 = buildBrandBottomNav('nav-oscellion-dock', { x: 120 + 196.5, y: 80 + 852 - 52 }, nextObjId);

    // Screen 2: Chroma Editor Preview
    const status2 = buildUIKitComponent('ios-status', { x: 613 + 196.5, y: 80 + 26 }, nextObjId);
    const backBtn = new Group(
      [
        new Rect({ left: 0, top: 0, width: 92, height: 34, fill: 'rgba(255,255,255,0.12)', rx: 12, ry: 12 }),
        new IText('← Home', { left: 16, top: 9, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' }),
      ],
      { left: 633, top: 142, subTargetCheck: true }
    );
    assignMeta(backBtn, nextObjId(), 'Back to Oscellion Home', {
      protoTargetId: 'artboard_1',
      protoTransition: 'fade',
    });
    const editorTitle = assignMeta(
      new IText('Pro Magic Mix', {
        left: 633,
        top: 192,
        fontSize: 26,
        fontFamily: FONT_UI,
        fontWeight: '700',
        fill: '#FFFFFF',
      }),
      nextObjId(),
      'Editor Title'
    );
    const editorPreview = assignMeta(
      new Rect({
        left: 633,
        top: 236,
        width: 353,
        height: 292,
        fill: new Gradient({
          type: 'linear',
          gradientUnits: 'percentage',
          coords: { x1: 0, y1: 0, x2: 1, y2: 1 },
          colorStops: [
            { offset: 0, color: '#FF4D9D' },
            { offset: 0.48, color: '#8C52FF' },
            { offset: 1, color: '#00D2FF' },
          ],
        }),
        stroke: 'rgba(255,255,255,0.22)',
        strokeWidth: 1,
        rx: 28,
        ry: 28,
      }),
      nextObjId(),
      'Gradient Stage Preview',
      {
        gradientEnabled: true,
        gradientStart: '#FF4D9D',
        gradientEnd: '#00D2FF',
        gradientAngle: 135,
      }
    );
    const layerRow1 = new Group(
      [
        new Rect({ left: 0, top: 0, width: 353, height: 42, fill: '#1C1C1E', stroke: 'rgba(255,255,255,0.1)', strokeWidth: 1, rx: 12, ry: 12 }),
        new Circle({ left: 14, top: 13, radius: 8, fill: '#FF4D9D' }),
        new IText('Iridescent Overlay', { left: 38, top: 13, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' }),
        new IText('Overlay · 72%', { left: 262, top: 14, fontSize: 11, fontFamily: FONT_UI, fontWeight: '500', fill: '#8E8E93' }),
      ],
      { left: 633, top: 544, subTargetCheck: true }
    );
    assignMeta(layerRow1, nextObjId(), 'Overlay Layer Row');
    const layerRow2 = new Group(
      [
        new Rect({ left: 0, top: 0, width: 353, height: 42, fill: '#1C1C1E', stroke: 'rgba(255,255,255,0.1)', strokeWidth: 1, rx: 12, ry: 12 }),
        new Circle({ left: 14, top: 13, radius: 8, fill: '#00D2FF' }),
        new IText('Pro Magic Aurora', { left: 38, top: 13, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' }),
        new IText('Screen · 100%', { left: 262, top: 14, fontSize: 11, fontFamily: FONT_UI, fontWeight: '500', fill: '#8E8E93' }),
      ],
      { left: 633, top: 594, subTargetCheck: true }
    );
    assignMeta(layerRow2, nextObjId(), 'Aurora Layer Row');
    const exportBtn = new Group(
      [
        new Rect({ left: 0, top: 0, width: 353, height: 52, fill: '#0381FE', rx: 16, ry: 16 }),
        new IText('Export 15-Platform Code & ZIP', {
          left: 74,
          top: 16,
          fontSize: 15,
          fontFamily: FONT_UI,
          fontWeight: '600',
          fill: '#FFFFFF',
        }),
      ],
      { left: 633, top: 654, subTargetCheck: true }
    );
    assignMeta(exportBtn, nextObjId(), 'Export Code CTA', {
      protoTargetId: 'artboard_1',
      protoTransition: 'fade',
    });
    const dock2 = buildBrandBottomNav('nav-oscellion-dock', { x: 613 + 196.5, y: 80 + 852 - 52 }, nextObjId);

    [
      status1,
      homeHero,
      worksHeading,
      viewBadge,
      workCard1,
      workCard2,
      dock1,
      status2,
      backBtn,
      editorTitle,
      editorPreview,
      layerRow1,
      layerRow2,
      exportBtn,
      dock2,
    ].forEach((el) => {
      if (el) elements.push(el);
    });
    return { artboards, elements };
  }

  if (templateId === 'analytics-cards') {
    const ab1 = makeScreen('artboard_1', 'iPad Overview', 120, 60, 768, 1024, '#1C1C1E', 28);
    artboards.push(ab1);

    const heading = new IText('Workspace Overview', { left: 160, top: 112, fontSize: 30, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
    assignMeta(heading, nextObjId(), 'Page Title');
    const sub = new IText('Track weekly output, focus sessions, and active milestones.', { left: 160, top: 154, fontSize: 15, fontFamily: FONT_UI, fill: '#98989D' });
    assignMeta(sub, nextObjId(), 'Subtitle');

    const seg = buildUIKitComponent('nav-segmented', { x: 160 + 176, y: 224 }, nextObjId);
    const metric1 = buildUIKitComponent('card-metric', { x: 160 + 160, y: 344 }, nextObjId);
    const metric2 = buildUIKitComponent('card-basic', { x: 160 + 508, y: 358 }, nextObjId);
    const tracker = buildUIKitComponent('track-logistics', { x: 160 + 176, y: 506 }, nextObjId);

    elements.push(heading, sub);
    if (seg) elements.push(seg);
    if (metric1) elements.push(metric1);
    if (metric2) elements.push(metric2);
    if (tracker) elements.push(tracker);
    return { artboards, elements };
  }

  if (templateId === 'social-feed') {
    const ab1 = makeScreen('artboard_1', 'Feed', 120, 80, 393, 852, '#1C1C1E');
    const ab2 = makeScreen('artboard_2', 'Profile', 613, 80, 393, 852, '#1C1C1E');
    artboards.push(ab1, ab2);

    const status1 = buildUIKitComponent('ios-status', { x: 120 + 196.5, y: 80 + 26 }, nextObjId);
    const title1 = new IText('Discover', { left: 144, top: 148, fontSize: 28, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
    assignMeta(title1, nextObjId(), 'Feed Heading');
    const story1 = buildUIKitComponent('social-story', { x: 178, y: 230 }, nextObjId);
    const story2 = buildUIKitComponent('social-story', { x: 264, y: 230 }, nextObjId);
    const post = buildUIKitComponent('social-post', { x: 120 + 196.5, y: 454 }, nextObjId);
    if (post) {
      assignMeta(post, post.get('id') || nextObjId(), 'Feed Post (Tap for Profile)', {
        protoTargetId: 'artboard_2',
        protoTransition: 'slide-left',
      });
    }
    const bottom1 = buildUIKitComponent('bottom-nav', { x: 120 + 196.5, y: 80 + 852 - 41 }, nextObjId);

    const status2 = buildUIKitComponent('ios-status', { x: 613 + 196.5, y: 80 + 26 }, nextObjId);
    const backBtn = new Group(
      [
        new Rect({ left: 0, top: 0, width: 92, height: 36, fill: '#2C2C2E', rx: 10, ry: 10 }),
        new IText('← Feed', { left: 18, top: 9, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#0A84FF' }),
      ],
      { left: 633, top: 146, subTargetCheck: true }
    );
    assignMeta(backBtn, nextObjId(), 'Back to Feed', {
      protoTargetId: 'artboard_1',
      protoTransition: 'fade',
    });
    const profileStats = buildUIKitComponent('social-profile', { x: 613 + 196.5, y: 254 }, nextObjId);
    const chat = buildUIKitComponent('chat-bubble', { x: 613 + 220, y: 364 }, nextObjId);
    const bottom2 = buildUIKitComponent('bottom-nav', { x: 613 + 196.5, y: 80 + 852 - 41 }, nextObjId);

    [status1, title1, story1, story2, post, bottom1, status2, backBtn, profileStats, chat, bottom2].forEach((el) => {
      if (el) elements.push(el);
    });
    return { artboards, elements };
  }

  // Default: 'ios-app-flow' — 2-Screen Apple HIG Prototype with working links
  const ab1 = makeScreen('artboard_1', 'Home', 120, 80, 393, 852, '#1C1C1E');
  const ab2 = makeScreen('artboard_2', 'Session Detail', 613, 80, 393, 852, '#1C1C1E');
  artboards.push(ab1, ab2);

  // Screen 1 elements
  const s1Status = buildUIKitComponent('ios-status', { x: 120 + 196.5, y: 80 + 26 }, nextObjId);
  const s1Kicker = new IText('Today · Friday', { left: 144, top: 144, fontSize: 13, fontFamily: FONT_UI, fontWeight: '500', fill: '#98989D' });
  assignMeta(s1Kicker, nextObjId(), 'Date Label');
  const s1Title = new IText('Focus Studio', { left: 144, top: 166, fontSize: 30, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
  assignMeta(s1Title, nextObjId(), 'Home Heading');
  const s1Seg = buildUIKitComponent('nav-segmented', { x: 120 + 196.5, y: 236 }, nextObjId);
  const s1Metric = buildUIKitComponent('card-metric', { x: 120 + 196.5, y: 344 }, nextObjId);
  const s1Card = buildUIKitComponent('card-basic', { x: 120 + 196.5, y: 508 }, nextObjId);

  const s1Cta = new Group(
    [
      new Rect({ left: 0, top: 0, width: 345, height: 52, fill: '#0A84FF', rx: 14, ry: 14 }),
      new IText('Open Focus Session  →', { left: 86, top: 16, fontSize: 15, fontFamily: FONT_UI, fontWeight: '600', fill: '#FFFFFF' }),
    ],
    { left: 144, top: 694, subTargetCheck: true }
  );
  assignMeta(s1Cta, nextObjId(), 'Start Session CTA', {
    protoTargetId: 'artboard_2',
    protoTransition: 'slide-left',
  });
  const s1Bottom = buildUIKitComponent('bottom-nav', { x: 120 + 196.5, y: 80 + 852 - 41 }, nextObjId);

  // Screen 2 elements
  const s2Status = buildUIKitComponent('ios-status', { x: 613 + 196.5, y: 80 + 26 }, nextObjId);
  const s2Back = new Group(
    [
      new Rect({ left: 0, top: 0, width: 96, height: 34, fill: '#2C2C2E', rx: 10, ry: 10 }),
      new IText('← Home', { left: 16, top: 8, fontSize: 13, fontFamily: FONT_UI, fontWeight: '600', fill: '#0A84FF' }),
    ],
    { left: 637, top: 146, subTargetCheck: true }
  );
  assignMeta(s2Back, nextObjId(), 'Back Button', {
    protoTargetId: 'artboard_1',
    protoTransition: 'fade',
  });
  const s2Title = new IText('Deep Work', { left: 637, top: 196, fontSize: 28, fontFamily: FONT_UI, fontWeight: '700', fill: '#FFFFFF' });
  assignMeta(s2Title, nextObjId(), 'Detail Title');
  const s2Ring = new Circle({ left: 719, top: 266, radius: 90, fill: 'transparent', stroke: '#0A84FF', strokeWidth: 8 });
  assignMeta(s2Ring, nextObjId(), 'Timer Ring');
  const s2Clock = new IText('24:00', { left: 760, top: 336, fontSize: 34, fontFamily: 'JetBrains Mono', fontWeight: '600', fill: '#FFFFFF' });
  assignMeta(s2Clock, nextObjId(), 'Timer Readout');
  const s2Progress = buildUIKitComponent('track-progress', { x: 613 + 196.5, y: 494 }, nextObjId);
  const s2ToggleRow = new Group(
    [
      new Rect({ left: 0, top: 0, width: 345, height: 56, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 14, ry: 14 }),
      new IText('Silence Notifications', { left: 18, top: 18, fontSize: 14, fontFamily: FONT_UI, fontWeight: '500', fill: '#FFFFFF' }),
      new Rect({ left: 278, top: 13, width: 51, height: 30, fill: '#30D158', rx: 15, ry: 15 }),
      new Circle({ left: 300, top: 15, radius: 13, fill: '#FFFFFF' }),
    ],
    { left: 637, top: 534, subTargetCheck: true }
  );
  assignMeta(s2ToggleRow, nextObjId(), 'Focus Mode Row');
  const s2Done = new Group(
    [
      new Rect({ left: 0, top: 0, width: 345, height: 52, fill: '#2C2C2E', stroke: '#38383A', strokeWidth: 1, rx: 14, ry: 14 }),
      new IText('End Session', { left: 126, top: 16, fontSize: 15, fontFamily: FONT_UI, fontWeight: '600', fill: '#FF453A' }),
    ],
    { left: 637, top: 702, subTargetCheck: true }
  );
  assignMeta(s2Done, nextObjId(), 'End Session Button', {
    protoTargetId: 'artboard_1',
    protoTransition: 'slide-up',
  });
  const s2Bottom = buildUIKitComponent('bottom-nav', { x: 613 + 196.5, y: 80 + 852 - 41 }, nextObjId);

  [
    s1Status, s1Kicker, s1Title, s1Seg, s1Metric, s1Card, s1Cta, s1Bottom,
    s2Status, s2Back, s2Title, s2Ring, s2Clock, s2Progress, s2ToggleRow, s2Done, s2Bottom,
  ].forEach((el) => {
    if (el) elements.push(el);
  });

  return { artboards, elements };
}
