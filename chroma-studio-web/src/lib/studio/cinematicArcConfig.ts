export type CinematicArcAccent = 'blue' | 'violet' | 'emerald' | 'amber' | 'rose';

export type CinematicArcTabId = 'all-posts' | 'posts' | 'flash' | 'remixes' | 'saved';

export interface CinematicArcTabItem {
  id: CinematicArcTabId;
  label: string;
  badgeCount?: number;
}

export interface CinematicArcPalette {
  id: CinematicArcAccent;
  name: string;
  swatch: string;
  // Primary airbrushed clay 5-stop radial gradient
  mainStops: [string, string, string, string, string];
  // Pastel clay 4-stop radial gradient
  pastelStops: [string, string, string, string];
  // Rich saturated clay 4-stop radial gradient
  richStops: [string, string, string, string];
  // Velvet puff & ambient rim
  puffHighlight: string;
  puffMid: string;
  rimGlow: string;
  rimMid: string;
  // Volume shadow & stroke depth
  deepShadow: string;
  midShadow: string;
  // Tiny glass edge refraction
  glassTint: string;
  // Bottom-up arc reflection & beam colors
  arcHot: string;
  arcMid: string;
  arcDeep: string;
  arcRgb: string;
  arcMidRgb: string;
  arcDeepRgb: string;
  // Active label tint
  labelLight: string;
  labelDark: string;
}

export const CINEMATIC_ARC_DEFAULT_TABS: CinematicArcTabItem[] = [
  { id: 'all-posts', label: 'All Posts', badgeCount: 12 },
  { id: 'posts', label: 'Posts' },
  { id: 'flash', label: 'Flash', badgeCount: 3 },
  { id: 'remixes', label: 'Remixes', badgeCount: 5 },
  { id: 'saved', label: 'Saved' },
];

export const CINEMATIC_ARC_ACCENTS: Record<CinematicArcAccent, CinematicArcPalette> = {
  blue: {
    id: 'blue',
    name: 'Blue Clay',
    swatch: '#3B82F6',
    mainStops: ['#E0F2FE', '#93C5FD', '#4A8BF7', '#2563EB', '#1D4ED8'],
    pastelStops: ['#F0F9FF', '#DBEAFE', '#93C5FD', '#60A5FA'],
    richStops: ['#A5C9FF', '#4A8BF7', '#2563EB', '#1E40AF'],
    puffHighlight: '#F8FCFF',
    puffMid: '#DBEAFE',
    rimGlow: '#93C5FD',
    rimMid: '#60A5FA',
    deepShadow: '#1D4ED8',
    midShadow: '#2563EB',
    glassTint: '#BAE6FD',
    arcHot: '#DBEAFE',
    arcMid: '#60A5FA',
    arcDeep: '#1D4ED8',
    arcRgb: '147, 197, 253',
    arcMidRgb: '59, 130, 246',
    arcDeepRgb: '37, 99, 235',
    labelLight: '#1D4ED8',
    labelDark: '#93C5FD',
  },
  violet: {
    id: 'violet',
    name: 'Indigo Clay',
    swatch: '#7C3AED',
    mainStops: ['#F3E8FF', '#C4B5FD', '#8B5CF6', '#6D28D9', '#5B21B6'],
    pastelStops: ['#FAF5FF', '#EDE9FE', '#C4B5FD', '#A78BFA'],
    richStops: ['#DDD6FE', '#8B5CF6', '#6D28D9', '#4C1D95'],
    puffHighlight: '#FCF8FF',
    puffMid: '#EDE9FE',
    rimGlow: '#C4B5FD',
    rimMid: '#A78BFA',
    deepShadow: '#5B21B6',
    midShadow: '#6D28D9',
    glassTint: '#DDD6FE',
    arcHot: '#EDE9FE',
    arcMid: '#A78BFA',
    arcDeep: '#5B21B6',
    arcRgb: '196, 181, 253',
    arcMidRgb: '139, 92, 246',
    arcDeepRgb: '109, 40, 217',
    labelLight: '#6D28D9',
    labelDark: '#C4B5FD',
  },
  emerald: {
    id: 'emerald',
    name: 'Mint Clay',
    swatch: '#10B981',
    mainStops: ['#ECFDF5', '#6EE7B7', '#10B981', '#059669', '#047857'],
    pastelStops: ['#F0FDF4', '#D1FAE5', '#6EE7B7', '#34D399'],
    richStops: ['#A7F3D0', '#10B981', '#059669', '#065F46'],
    puffHighlight: '#F7FEF9',
    puffMid: '#D1FAE5',
    rimGlow: '#6EE7B7',
    rimMid: '#34D399',
    deepShadow: '#047857',
    midShadow: '#059669',
    glassTint: '#A7F3D0',
    arcHot: '#D1FAE5',
    arcMid: '#34D399',
    arcDeep: '#047857',
    arcRgb: '110, 231, 183',
    arcMidRgb: '16, 185, 129',
    arcDeepRgb: '5, 150, 105',
    labelLight: '#047857',
    labelDark: '#6EE7B7',
  },
  amber: {
    id: 'amber',
    name: 'Amber Clay',
    swatch: '#F59E0B',
    mainStops: ['#FFFBEB', '#FCD34D', '#F59E0B', '#D97706', '#B45309'],
    pastelStops: ['#FFFDF2', '#FEF3C7', '#FCD34D', '#FBBF24'],
    richStops: ['#FDE68A', '#F59E0B', '#D97706', '#92400E'],
    puffHighlight: '#FFFDF7',
    puffMid: '#FEF3C7',
    rimGlow: '#FCD34D',
    rimMid: '#FBBF24',
    deepShadow: '#B45309',
    midShadow: '#D97706',
    glassTint: '#FDE68A',
    arcHot: '#FEF3C7',
    arcMid: '#FBBF24',
    arcDeep: '#B45309',
    arcRgb: '252, 211, 77',
    arcMidRgb: '245, 158, 11',
    arcDeepRgb: '217, 119, 6',
    labelLight: '#B45309',
    labelDark: '#FCD34D',
  },
  rose: {
    id: 'rose',
    name: 'Rose Clay',
    swatch: '#F43F5E',
    mainStops: ['#FFF1F2', '#FDA4AF', '#FB7185', '#E11D48', '#BE123C'],
    pastelStops: ['#FFF5F6', '#FFE4E6', '#FDA4AF', '#FB7185'],
    richStops: ['#FECDD3', '#F43F5E', '#E11D48', '#9F1239'],
    puffHighlight: '#FFF8F9',
    puffMid: '#FFE4E6',
    rimGlow: '#FDA4AF',
    rimMid: '#FB7185',
    deepShadow: '#BE123C',
    midShadow: '#E11D48',
    glassTint: '#FECDD3',
    arcHot: '#FFE4E6',
    arcMid: '#FB7185',
    arcDeep: '#BE123C',
    arcRgb: '253, 164, 175',
    arcMidRgb: '244, 63, 94',
    arcDeepRgb: '225, 29, 72',
    labelLight: '#BE123C',
    labelDark: '#FDA4AF',
  },
};

export const CINEMATIC_ARC_ACCENT_LIST: CinematicArcPalette[] = [
  CINEMATIC_ARC_ACCENTS.blue,
  CINEMATIC_ARC_ACCENTS.violet,
  CINEMATIC_ARC_ACCENTS.emerald,
  CINEMATIC_ARC_ACCENTS.amber,
  CINEMATIC_ARC_ACCENTS.rose,
];

/**
 * Computes pixel-accurate translateX for the gliding underline + cinematic arc light rig
 * so its center aligns exactly with the active tab center.
 */
export function computeArcIndicatorTransform(
  tabLeft: number,
  tabWidth: number,
  navLeft: number,
  rigWidth: number
): number {
  const safeRigWidth = rigWidth > 0 ? rigWidth : 140;
  const targetCenterX = tabLeft - navLeft + tabWidth / 2;
  return Math.round((targetCenterX - safeRigWidth / 2) * 100) / 100;
}

/**
 * Resolves accessible keyboard navigation (ArrowRight, ArrowLeft, Home, End)
 * for the profile tab bar. Returns null for unrelated keys.
 */
export function getNextArcTabIndex(
  currentIndex: number,
  key: string,
  totalTabs: number
): number | null {
  if (totalTabs <= 0) return null;
  if (key === 'ArrowRight') return (currentIndex + 1) % totalTabs;
  if (key === 'ArrowLeft') return (currentIndex - 1 + totalTabs) % totalTabs;
  if (key === 'Home') return 0;
  if (key === 'End') return totalTabs - 1;
  return null;
}

export interface CinematicArcCodeOptions {
  accent: CinematicArcAccent;
  surface: 'light' | 'dark';
  showLabels: boolean;
  showBadges: boolean;
  glowIntensity: number;
  activeIndex: number;
}

export function generateCinematicArcReactCode(options: CinematicArcCodeOptions): string {
  const { accent, surface, showLabels, showBadges, glowIntensity, activeIndex } = options;
  return `import { useState } from 'react';
import CinematicArcTabBar from '@/components/ui/CinematicArcTabBar';

export function ProfileNavigation() {
  const [activeTab, setActiveTab] = useState(${activeIndex});

  return (
    <CinematicArcTabBar
      activeIndex={activeTab}
      onChange={setActiveTab}
      accent="${accent}"
      surface="${surface}"
      showLabels={${showLabels}}
      showBadges={${showBadges}}
      glowIntensity={${Number(glowIntensity.toFixed(2))}}
    />
  );
}`;
}
