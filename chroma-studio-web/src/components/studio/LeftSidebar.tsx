'use client';

import React, { useMemo, useState } from 'react';
import {
  ChevronDown,
  ChevronRight,
  Circle,
  Copy,
  Eye,
  EyeOff,
  Image as ImageIcon,
  Layers,
  Layout,
  Link2,
  Lock,
  PenTool,
  Plus,
  Search,
  SlidersHorizontal,
  Smile,
  Square,
  Star,
  Trash2,
  Triangle,
  Type,
  Unlock,
  Upload,
  X,
} from 'lucide-react';
import CinematicArcTabBar from '@/components/ui/CinematicArcTabBar';
import type {
  AssetPackTab,
  IconLibraryMap,
  LayerItem,
  LeftTab,
} from '@/lib/studio/types';
import { UI_KIT_CATALOG } from '@/lib/studio/uiKitFactory';
import {
  BRAND_BOTTOM_NAVS,
  BRAND_BUTTON_STYLES,
  BRAND_LOCKUP_ASSETS,
  OSCELLION_EMBLEM_PATH,
  UNLOCK_SCREEN_DESIGNS,
} from '@/lib/studio/brandAssetsData';
import { buildCustomIconSvg } from '@/lib/studio/iconsData';

interface LeftSidebarProps {
  isDark: boolean;
  activeTab: LeftTab;
  onChangeTab: (tab: LeftTab) => void;
  mobileOpen: boolean;
  onCloseMobile: () => void;
  onAddAsset: (assetId: string) => void;
  onOpenCinematicArcStudio: () => void;
  onAddUnlockAsScreen: (unlockId: string) => void;
  onDragStartAsset: (e: React.DragEvent, assetId: string) => void;
  iconLibrary: IconLibraryMap;
  onAddIcon: (svg: string, name: string) => void;
  onUploadIconsJson: (e: React.ChangeEvent<HTMLInputElement>) => void;
  layers: LayerItem[];
  onSelectLayer: (id: string) => void;
  onToggleLayerVisibility: (id: string) => void;
  onToggleLayerLock: (id: string) => void;
  onRenameLayer: (id: string, name: string) => void;
  onDuplicateLayer: (id: string) => void;
  onDeleteLayer: (id: string) => void;
  onReorderLayer: (fromZIndex: number, toZIndex: number) => void;
  onToggleGroupChildVisibility: (groupId: string, childIndex: number) => void;
}

function renderKitThumbnail(id: string) {
  switch (id) {
    case 'card-basic':
      return (
        <div className="w-full h-12 rounded-lg bg-[#EDEDF0] dark:bg-[#2C2C2E] p-2 flex flex-col justify-between">
          <div className="w-1/2 h-2 rounded bg-[#86868B]/40" />
          <div className="space-y-1">
            <div className="w-full h-1.5 rounded bg-[#86868B]/25" />
            <div className="w-2/3 h-1.5 rounded bg-[#86868B]/20" />
          </div>
        </div>
      );
    case 'card-metric':
      return (
        <div className="w-full h-12 rounded-lg bg-[#EDEDF0] dark:bg-[#2C2C2E] p-2 flex items-end justify-between">
          <div className="space-y-1">
            <div className="w-10 h-1.5 rounded bg-[#86868B]/30" />
            <div className="w-14 h-2.5 rounded bg-[#1D1D1F]/70 dark:bg-white/75" />
          </div>
          <div className="flex items-end gap-1 h-7">
            <div className="w-1.5 h-3 rounded-sm bg-[#86868B]/35" />
            <div className="w-1.5 h-5 rounded-sm bg-[#007AFF]/70" />
            <div className="w-1.5 h-7 rounded-sm bg-[#007AFF]" />
          </div>
        </div>
      );
    case 'button-primary':
      return (
        <div className="w-full h-7 rounded-lg bg-[#007AFF] dark:bg-[#0A84FF] flex items-center justify-center text-[10px] font-semibold text-white">
          Continue
        </div>
      );
    case 'button-outline':
      return (
        <div className="w-full h-7 rounded-lg bg-[#007AFF]/12 border border-[#007AFF]/40 flex items-center justify-center text-[10px] font-semibold text-[#007AFF] dark:text-[#0A84FF]">
          Tinted
        </div>
      );
    case 'ios-status':
      return (
        <div className="w-full h-8 rounded-lg bg-[#EDEDF0] dark:bg-[#2C2C2E] px-2 flex items-center justify-between">
          <span className="text-[9px] font-semibold font-mono text-[#1D1D1F] dark:text-white">9:41</span>
          <div className="w-10 h-3 rounded-full bg-[#1D1D1F] dark:bg-black" />
          <div className="w-3.5 h-2 rounded-sm bg-[#1D1D1F]/70 dark:bg-white/80" />
        </div>
      );
    case 'form-toggle':
      return (
        <div className="w-full h-7 flex items-center justify-end">
          <div className="w-9 h-5 rounded-full bg-[#34C759] p-0.5 flex justify-end">
            <div className="w-4 h-4 rounded-full bg-white shadow-xs" />
          </div>
        </div>
      );
    default:
      return (
        <div className="w-full h-9 rounded-lg bg-[#EDEDF0] dark:bg-[#2C2C2E] p-2 flex items-center gap-2">
          <div className="w-5 h-5 rounded-md bg-[#007AFF]/25 shrink-0" />
          <div className="flex-1 space-y-1">
            <div className="w-2/3 h-1.5 rounded bg-[#86868B]/40" />
            <div className="w-1/2 h-1.5 rounded bg-[#86868B]/25" />
          </div>
        </div>
      );
  }
}

function getLayerIcon(layer: LayerItem) {
  if (layer.isArtboard) return <Layout className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />;
  if (layer.customType === 'icon') return <Smile className="w-3.5 h-3.5 text-[#FF9500]" />;
  if (layer.customType === 'star') return <Star className="w-3.5 h-3.5 text-[#86868B]" />;
  if (layer.customType === 'path') return <PenTool className="w-3.5 h-3.5 text-[#86868B]" />;
  if (layer.type === 'i-text' || layer.type === 'text' || layer.type === 'textbox') {
    return <Type className="w-3.5 h-3.5 text-[#86868B]" />;
  }
  if (layer.type === 'group') return <Layers className="w-3.5 h-3.5 text-[#5856D6]" />;
  if (layer.type === 'image') return <ImageIcon className="w-3.5 h-3.5 text-[#34C759]" />;
  if (layer.type === 'circle') return <Circle className="w-3.5 h-3.5 text-[#86868B]" />;
  if (layer.type === 'triangle') return <Triangle className="w-3.5 h-3.5 text-[#86868B]" />;
  return <Square className="w-3.5 h-3.5 text-[#86868B]" />;
}

function svgToDataUri(svg: string, fallbackColor = '#86868B'): string {
  const colored = svg.replace(/currentColor/g, fallbackColor);
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(colored)}`;
}

const OSCELLION_PREVIEW_URI = svgToDataUri(
  `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#FFFFFF"/><stop offset="100%" stop-color="#B0B6C2"/></linearGradient></defs><path d="${OSCELLION_EMBLEM_PATH}" fill="url(#g)" fill-rule="evenodd"/></svg>`,
  '#FFFFFF'
);

export default function LeftSidebar({
  isDark,
  activeTab,
  onChangeTab,
  mobileOpen,
  onCloseMobile,
  onAddAsset,
  onOpenCinematicArcStudio,
  onAddUnlockAsScreen,
  onDragStartAsset,
  iconLibrary,
  onAddIcon,
  onUploadIconsJson,
  layers,
  onSelectLayer,
  onToggleLayerVisibility,
  onToggleLayerLock,
  onRenameLayer,
  onDuplicateLayer,
  onDeleteLayer,
  onReorderLayer,
  onToggleGroupChildVisibility,
}: LeftSidebarProps) {
  const [assetPack, setAssetPack] = useState<AssetPackTab>('uikit');
  const [assetSearch, setAssetSearch] = useState('');
  const [navCategory, setNavCategory] = useState<string>('All');
  const [unlockCategory, setUnlockCategory] = useState<string>('All');
  const [buttonVariantFilter, setButtonVariantFilter] = useState<'All' | 'Primary' | 'Secondary'>('All');

  const [iconSearch, setIconSearch] = useState('');
  const [showCustomIconForm, setShowCustomIconForm] = useState(false);
  const [customIconName, setCustomIconName] = useState('Custom Icon');
  const [customIconPath, setCustomIconPath] = useState('M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5');

  const [layerSearch, setLayerSearch] = useState('');
  const [expandedGroups, setExpandedGroups] = useState<Record<string, boolean>>({});
  const [editingLayerId, setEditingLayerId] = useState<string | null>(null);
  const [editingName, setEditingName] = useState('');
  const [dragSourceZ, setDragSourceZ] = useState<number | null>(null);
  const [dragOverId, setDragOverId] = useState<string | null>(null);

  const groupedKit = useMemo(() => {
    const q = assetSearch.trim().toLowerCase();
    const filtered = q
      ? UI_KIT_CATALOG.filter(
          (item) =>
            item.title.toLowerCase().includes(q) ||
            item.category.toLowerCase().includes(q) ||
            item.keywords.toLowerCase().includes(q)
        )
      : UI_KIT_CATALOG;
    const groups: Record<string, typeof UI_KIT_CATALOG> = {};
    for (const item of filtered) {
      if (!groups[item.category]) groups[item.category] = [];
      groups[item.category].push(item);
    }
    return Object.entries(groups);
  }, [assetSearch]);

  const filteredNavs = useMemo(() => {
    const q = assetSearch.trim().toLowerCase();
    return BRAND_BOTTOM_NAVS.filter((n) => {
      if (navCategory !== 'All' && n.category !== navCategory) return false;
      if (!q) return true;
      return (
        n.brand.toLowerCase().includes(q) ||
        n.subtitle.toLowerCase().includes(q) ||
        n.category.toLowerCase().includes(q)
      );
    });
  }, [assetSearch, navCategory]);

  const filteredUnlocks = useMemo(() => {
    const q = assetSearch.trim().toLowerCase();
    return UNLOCK_SCREEN_DESIGNS.filter((u) => {
      if (unlockCategory !== 'All' && u.category !== unlockCategory) return false;
      if (!q) return true;
      return (
        u.name.toLowerCase().includes(q) ||
        u.number.includes(q) ||
        u.category.toLowerCase().includes(q)
      );
    });
  }, [assetSearch, unlockCategory]);

  const filteredButtons = useMemo(() => {
    const q = assetSearch.trim().toLowerCase();
    return BRAND_BUTTON_STYLES.filter((b) => {
      if (buttonVariantFilter !== 'All' && b.variant !== buttonVariantFilter) return false;
      if (!q) return true;
      return (
        b.brand.toLowerCase().includes(q) ||
        b.label.toLowerCase().includes(q) ||
        b.variant.toLowerCase().includes(q)
      );
    });
  }, [assetSearch, buttonVariantFilter]);

  const filteredIcons = useMemo(() => {
    const q = iconSearch.trim().toLowerCase();
    const list: Array<{ name: string; svg: string; category: string }> = [];
    for (const [category, entries] of Object.entries(iconLibrary)) {
      for (const entry of entries) {
        if (!q || entry.name.toLowerCase().includes(q) || category.toLowerCase().includes(q)) {
          list.push({ ...entry, category });
        }
      }
    }
    return list.slice(0, 140);
  }, [iconLibrary, iconSearch]);

  const filteredLayers = useMemo(() => {
    const q = layerSearch.trim().toLowerCase();
    if (!q) return layers;
    return layers.filter(
      (l) => l.name.toLowerCase().includes(q) || l.type.toLowerCase().includes(q)
    );
  }, [layers, layerSearch]);

  return (
    <aside
      aria-label="Design Library and Layers"
      className={`fixed lg:relative inset-x-0 sm:inset-x-auto sm:left-0 lg:left-auto bottom-14 sm:top-12 lg:top-auto lg:bottom-auto z-30 w-full sm:w-[328px] lg:w-[272px] xl:w-[292px] h-[70dvh] sm:h-auto lg:h-full bg-white dark:bg-[#1C1C1E] border-t sm:border-t-0 sm:border-r border-[#D2D2D7] dark:border-[#38383A] rounded-t-2xl sm:rounded-none shadow-2xl lg:shadow-none flex flex-col shrink-0 transition-transform duration-200 ease-out ${
        mobileOpen
          ? 'translate-y-0 sm:translate-x-0'
          : 'translate-y-[115%] sm:translate-y-0 sm:-translate-x-full lg:translate-x-0'
      }`}
    >
      {/* Top 3 Segmented Tabs */}
      <div className="p-2.5 border-b border-[#D2D2D7] dark:border-[#38383A] flex items-center gap-2 shrink-0">
        <div
          role="tablist"
          aria-label="Sidebar sections"
          className="flex-1 grid grid-cols-3 p-0.5 rounded-lg bg-[#EDEDF0] dark:bg-[#2C2C2E]"
        >
          {(
            [
              { id: 'assets' as const, label: 'Assets' },
              { id: 'icons' as const, label: 'Icons' },
              { id: 'layers' as const, label: `Layers (${layers.length})` },
            ]
          ).map((tab) => {
            const selected = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={selected}
                onClick={() => onChangeTab(tab.id)}
                className={`py-1.5 px-1.5 rounded-md text-[11px] font-medium whitespace-nowrap truncate transition-colors ${
                  selected
                    ? 'bg-white dark:bg-[#48484A] text-[#1D1D1F] dark:text-white shadow-xs'
                    : 'text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>

        <button
          type="button"
          onClick={onCloseMobile}
          aria-label="Close Library Panel"
          className="lg:hidden h-8 w-8 rounded-lg flex items-center justify-center text-[#86868B] hover:bg-black/5 dark:hover:bg-white/10"
        >
          <X className="w-4 h-4" />
        </button>
      </div>

      {/* TAB 1: ASSETS LIBRARY (UI Kit + 25 Navs + 24 Unlocks + 100 Buttons + Brand Logos) */}
      {activeTab === 'assets' && (
        <div className="flex-1 flex flex-col overflow-hidden">
          {/* Asset Pack Selector */}
          <div className="px-2.5 pt-2.5 pb-2 border-b border-[#D2D2D7]/70 dark:border-[#38383A] space-y-2 shrink-0">
            <div className="flex items-center gap-1 overflow-x-auto no-scrollbar pb-0.5">
              {(
                [
                  { id: 'uikit', label: 'UI Kit' },
                  { id: 'brand-navs', label: `${BRAND_BOTTOM_NAVS.length} Navs` },
                  { id: 'unlock-screens', label: '24 Unlocks' },
                  { id: 'brand-buttons', label: '100 Buttons' },
                  { id: 'brand-logos', label: 'Oscellion' },
                ] as const
              ).map((pack) => (
                <button
                  key={pack.id}
                  type="button"
                  onClick={() => {
                    setAssetPack(pack.id);
                    setAssetSearch('');
                  }}
                  className={`px-2 py-1 rounded-lg text-[11px] font-medium whitespace-nowrap shrink-0 transition-colors ${
                    assetPack === pack.id
                      ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                      : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#6E6E73] dark:text-[#98989D] hover:text-[#1D1D1F] dark:hover:text-white'
                  }`}
                >
                  {pack.label}
                </button>
              ))}
            </div>

            <div className="relative">
              <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={assetSearch}
                onChange={(e) => setAssetSearch(e.target.value)}
                placeholder={
                  assetPack === 'brand-navs'
                    ? `Search ${BRAND_BOTTOM_NAVS.length} brand navs...`
                    : assetPack === 'unlock-screens'
                    ? 'Search 24 unlock themes...'
                    : assetPack === 'brand-buttons'
                    ? 'Search 100 brand buttons...'
                    : 'Search components...'
                }
                aria-label="Search assets"
                className="w-full h-8 pl-8 pr-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
              />
            </div>

            {/* Pack-specific filter row */}
            {assetPack === 'brand-navs' && (
              <div className="flex items-center gap-1 overflow-x-auto no-scrollbar">
                {['All', 'OS & Design', 'Social', 'Media', 'Fintech', 'Productivity'].map((cat) => (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => setNavCategory(cat)}
                    className={`px-2 py-0.5 rounded text-[10px] font-medium whitespace-nowrap shrink-0 ${
                      navCategory === cat
                        ? 'bg-[#1D1D1F] dark:bg-white text-white dark:text-[#1D1D1F]'
                        : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                    }`}
                  >
                    {cat}
                  </button>
                ))}
              </div>
            )}

            {assetPack === 'unlock-screens' && (
              <div className="flex items-center gap-1 overflow-x-auto no-scrollbar">
                {['All', 'Light & Frosted', 'Dark & OLED', 'Pastel & Smooth', 'Enterprise & Vault'].map(
                  (cat) => (
                    <button
                      key={cat}
                      type="button"
                      onClick={() => setUnlockCategory(cat)}
                      className={`px-2 py-0.5 rounded text-[10px] font-medium whitespace-nowrap shrink-0 ${
                        unlockCategory === cat
                          ? 'bg-[#1D1D1F] dark:bg-white text-white dark:text-[#1D1D1F]'
                          : 'text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                      }`}
                    >
                      {cat}
                    </button>
                  )
                )}
              </div>
            )}

            {assetPack === 'brand-buttons' && (
              <div className="grid grid-cols-3 gap-1">
                {(['All', 'Primary', 'Secondary'] as const).map((v) => (
                  <button
                    key={v}
                    type="button"
                    onClick={() => setButtonVariantFilter(v)}
                    className={`py-1 rounded text-[10px] font-medium ${
                      buttonVariantFilter === v
                        ? 'bg-[#1D1D1F] dark:bg-white text-white dark:text-[#1D1D1F]'
                        : 'bg-[#F5F5F7] dark:bg-[#2C2C2E] text-[#86868B]'
                    }`}
                  >
                    {v}
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* Scrollable Asset Pack Body */}
          <div className="flex-1 studio-scroll p-3 space-y-3">
            {/* Sub-pack 1: UI Kit */}
            {assetPack === 'uikit' &&
              (groupedKit.length === 0 ? (
                <div className="py-10 text-center text-[12px] text-[#86868B]">
                  No UI Kit components match &ldquo;{assetSearch}&rdquo;.
                </div>
              ) : (
                groupedKit.map(([category, items]) => (
                  <section key={category} className="space-y-2">
                    <h3 className="text-[11px] font-semibold text-[#86868B]">{category}</h3>
                    <div className="grid grid-cols-2 gap-2">
                      {items.map((item) =>
                        item.id === 'nav-cinematic-arc' ? (
                          <div
                            key={item.id}
                            draggable
                            onDragStart={(e) => onDragStartAsset(e, item.id)}
                            className="col-span-2 p-2.5 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF] dark:hover:border-[#0A84FF] transition-colors space-y-2"
                          >
                            <div
                              style={{ backgroundColor: isDark ? '#0B0C0F' : '#FFFFFF' }}
                              className="rounded-lg border border-black/[0.06] dark:border-white/[0.08] px-1 pt-1 overflow-hidden"
                            >
                              <CinematicArcTabBar
                                size="sm"
                                surface={isDark ? 'dark' : 'light'}
                                ariaLabel="Cinematic Arc Live Preview"
                              />
                            </div>
                            <div className="flex items-center justify-between gap-1.5">
                              <span
                                title={item.title}
                                className="text-[11px] font-medium text-[#1D1D1F] dark:text-[#F5F5F7] whitespace-nowrap"
                              >
                                Cinematic Arc
                              </span>
                              <div className="flex items-center gap-1 shrink-0">
                                <button
                                  type="button"
                                  onClick={onOpenCinematicArcStudio}
                                  aria-label="Customize Cinematic Arc Nav"
                                  className="h-6 px-2 rounded-md bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.1] dark:hover:bg-white/[0.14] text-[10px] font-medium text-[#1D1D1F] dark:text-white flex items-center gap-1 transition-colors"
                                >
                                  <SlidersHorizontal className="w-2.5 h-2.5" />
                                  Customize
                                </button>
                                <button
                                  type="button"
                                  onClick={() => onAddAsset(item.id)}
                                  aria-label="Insert Cinematic Arc Nav"
                                  className="h-6 px-2 rounded-md bg-[#007AFF] dark:bg-[#0A84FF] text-white text-[10px] font-semibold flex items-center gap-0.5 hover:opacity-95 transition-opacity"
                                >
                                  <Plus className="w-2.5 h-2.5" />
                                  Add
                                </button>
                              </div>
                            </div>
                          </div>
                        ) : (
                          <button
                            key={item.id}
                            type="button"
                            draggable
                            onDragStart={(e) => onDragStartAsset(e, item.id)}
                            onClick={() => onAddAsset(item.id)}
                            className={`${
                              item.colSpan === 1 ? 'col-span-1' : 'col-span-2'
                            } text-left p-2 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF] dark:hover:border-[#0A84FF] transition-colors flex flex-col gap-1.5 cursor-pointer`}
                          >
                            {renderKitThumbnail(item.id)}
                            <span className="text-[11px] font-medium text-[#1D1D1F] dark:text-[#F5F5F7] truncate w-full">
                              {item.title}
                            </span>
                          </button>
                        )
                      )}
                    </div>
                  </section>
                ))
              ))}

            {/* Sub-pack 2: Official Brand & Custom Bottom Navigations */}
            {assetPack === 'brand-navs' && (
              <div className="space-y-2">
                <p className="text-[10px] text-[#86868B]">
                  {filteredNavs.length} editable bottom bars · click or drag to canvas
                </p>
                {filteredNavs.map((nav) =>
                  nav.id === 'nav-cinematic-arc' ? (
                    <div
                      key={nav.id}
                      draggable
                      onDragStart={(e) => onDragStartAsset(e, nav.id)}
                      className="w-full p-2.5 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF] transition-colors space-y-2"
                    >
                      <div
                        style={{ backgroundColor: isDark ? '#0B0C0F' : '#FFFFFF' }}
                        className="rounded-lg border border-black/[0.06] dark:border-white/[0.08] px-1 pt-1 overflow-hidden"
                      >
                        <CinematicArcTabBar
                          size="sm"
                          surface={isDark ? 'dark' : 'light'}
                          ariaLabel="Cinematic Arc Navs Pack Preview"
                        />
                      </div>
                      <div className="flex items-center justify-between gap-2">
                        <div className="min-w-0">
                          <div className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white truncate">
                            {nav.brand}
                          </div>
                          <div className="text-[10px] text-[#86868B] truncate">{nav.subtitle}</div>
                        </div>
                        <div className="flex items-center gap-1 shrink-0">
                          <button
                            type="button"
                            onClick={onOpenCinematicArcStudio}
                            className="h-6 px-2 rounded-md bg-black/[0.06] dark:bg-white/[0.08] hover:bg-black/[0.12] dark:hover:bg-white/[0.14] text-[10px] font-medium text-[#1D1D1F] dark:text-white transition-colors"
                          >
                            Studio
                          </button>
                          <button
                            type="button"
                            onClick={() => onAddAsset(nav.id)}
                            className="h-6 px-2 rounded-md bg-[#007AFF] dark:bg-[#0A84FF] text-white text-[10px] font-semibold transition-opacity hover:opacity-95"
                          >
                            Insert
                          </button>
                        </div>
                      </div>
                    </div>
                  ) : (
                    <button
                      key={nav.id}
                      type="button"
                      draggable
                      onDragStart={(e) => onDragStartAsset(e, nav.id)}
                      onClick={() => onAddAsset(nav.id)}
                      className="w-full text-left p-2.5 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF] transition-colors space-y-2"
                    >
                      {/* Live Mini Bar Preview */}
                      <div className="flex items-center gap-1.5">
                        <div
                          style={{
                            backgroundColor: nav.barBg,
                            borderColor: nav.barBorder,
                            borderRadius: nav.floating ? 14 : 6,
                          }}
                          className="flex-1 h-9 px-2 border flex items-center justify-around"
                        >
                        {nav.tabs.map((tab, i) => (
                          <div key={i} className="flex flex-col items-center gap-0.5">
                            <span
                              style={{
                                backgroundColor: tab.active
                                  ? nav.activeColor
                                  : tab.isCenterAction
                                  ? nav.indicatorBg || nav.activeColor
                                  : nav.inactiveColor,
                              }}
                              className={`${
                                tab.isCenterAction ? 'w-5 h-3.5 rounded' : 'w-2.5 h-2.5 rounded-full'
                              }`}
                            />
                            {nav.showLabels && (
                              <span
                                style={{ color: tab.active ? nav.activeColor : nav.inactiveColor }}
                                className="text-[7px] font-semibold leading-none"
                              >
                                {tab.label.slice(0, 6)}
                              </span>
                            )}
                          </div>
                        ))}
                      </div>
                      {nav.detachedSearch && (
                        <div
                          style={{ backgroundColor: nav.barBg, borderColor: nav.barBorder }}
                          className="w-8 h-8 rounded-full border flex items-center justify-center shrink-0"
                        >
                          <Search className="w-3 h-3 text-white" />
                        </div>
                      )}
                    </div>
                    <div className="flex items-center justify-between gap-2">
                      <div className="min-w-0">
                        <div className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white truncate">
                          {nav.brand}
                        </div>
                        <div className="text-[10px] text-[#86868B] truncate">{nav.subtitle}</div>
                      </div>
                      <span className="text-[9px] font-medium px-1.5 py-0.5 rounded bg-black/5 dark:bg-white/10 text-[#6E6E73] dark:text-[#98989D] shrink-0">
                        {nav.category}
                      </span>
                    </div>
                  </button>
                  )
                )}
              </div>
            )}

            {/* Sub-pack 3: 24 App Unlock Screen Designs */}
            {assetPack === 'unlock-screens' && (
              <div className="space-y-2">
                <p className="text-[10px] text-[#86868B]">
                  {filteredUnlocks.length} unlock screens · click to insert or add as full screen
                </p>
                <div className="grid grid-cols-2 gap-2">
                  {filteredUnlocks.map((u) => (
                    <div
                      key={u.id}
                      draggable
                      onDragStart={(e) => onDragStartAsset(e, u.id)}
                      className="rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF] transition-colors overflow-hidden flex flex-col"
                    >
                      <button
                        type="button"
                        onClick={() => onAddAsset(u.id)}
                        className="w-full p-2 text-left space-y-1.5"
                      >
                        <div
                          style={{
                            background: `linear-gradient(${u.bgAngle}deg, ${u.bgStart}, ${u.bgEnd})`,
                            borderColor: u.badgeBorder,
                          }}
                          className="w-full h-24 rounded-lg border p-2 flex flex-col items-center justify-between"
                        >
                          <div
                            style={{ backgroundColor: u.badgeBg, borderColor: u.badgeBorder }}
                            className="w-5 h-5 rounded-md border flex items-center justify-center"
                          >
                            <Lock className="w-2.5 h-2.5" style={{ color: u.accentColor }} />
                          </div>
                          {/* Mini 4-digit PIN boxes */}
                          <div className="flex items-center gap-1">
                            {[0, 1, 2, 3].map((dot) => (
                              <span
                                key={dot}
                                style={{
                                  backgroundColor: u.pinBoxBg,
                                  borderColor: dot < 2 ? u.accentColor : u.pinBoxBorder,
                                }}
                                className="w-3.5 h-3.5 rounded border flex items-center justify-center"
                              >
                                {dot < 2 && (
                                  <span
                                    style={{ backgroundColor: u.pinFilledColor }}
                                    className="w-1.5 h-1.5 rounded-full"
                                  />
                                )}
                              </span>
                            ))}
                          </div>
                          {/* Mini keypad grid */}
                          <div className="grid grid-cols-3 gap-1">
                            {[1, 2, 3, 4, 5, 6].map((k) => (
                              <span
                                key={k}
                                style={{ backgroundColor: u.keyBg, borderColor: u.keyBorder }}
                                className="w-3 h-2 rounded-full border"
                              />
                            ))}
                          </div>
                        </div>
                        <div className="text-[10px] font-semibold text-[#1D1D1F] dark:text-white truncate">
                          {u.number} {u.name}
                        </div>
                      </button>
                      <div className="px-2 pb-2 pt-0.5 flex items-center justify-between gap-1">
                        <button
                          type="button"
                          onClick={() => onAddUnlockAsScreen(u.id)}
                          className="w-full h-6 rounded-md bg-[#007AFF]/12 hover:bg-[#007AFF]/20 text-[#007AFF] dark:text-[#0A84FF] text-[10px] font-semibold transition-colors"
                        >
                          + Add as Screen
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Sub-pack 4: 100 Brand Button Styles */}
            {assetPack === 'brand-buttons' && (
              <div className="space-y-2">
                <p className="text-[10px] text-[#86868B]">
                  Showing {filteredButtons.length} of 100 official brand buttons
                </p>
                <div className="space-y-1.5">
                  {filteredButtons.map((btn) => (
                    <button
                      key={btn.id}
                      type="button"
                      draggable
                      onDragStart={(e) => onDragStartAsset(e, btn.id)}
                      onClick={() => onAddAsset(btn.id)}
                      className="w-full p-2 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF] transition-colors flex flex-col gap-1.5 text-left"
                    >
                      <div
                        style={{
                          backgroundColor: btn.bg,
                          color: btn.textColor,
                          borderColor: btn.borderColor,
                          borderWidth: btn.borderWidth,
                          borderRadius: Math.min(btn.radius, 18),
                        }}
                        className="w-full h-8 px-3 flex items-center justify-center text-[11px] font-semibold truncate border"
                      >
                        {btn.label}
                      </div>
                      <div className="flex items-center justify-between text-[10px] px-0.5">
                        <span className="font-medium text-[#1D1D1F] dark:text-white">{btn.brand}</span>
                        <span className="text-[#86868B]">{btn.variant}</span>
                      </div>
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Sub-pack 5: Oscellion Brand & Home Studio Assets */}
            {assetPack === 'brand-logos' && (
              <div className="space-y-2.5">
                <p className="text-[10px] text-[#86868B]">
                  Oscellion Home Studio components, Liquid Glass dock &amp; beveled lockups
                </p>
                {BRAND_LOCKUP_ASSETS.map((asset) => (
                  <button
                    key={asset.id}
                    type="button"
                    draggable
                    onDragStart={(e) => onDragStartAsset(e, asset.id)}
                    onClick={() => onAddAsset(asset.id)}
                    className="w-full text-left p-2.5 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7]/70 dark:border-[#38383A]/80 hover:border-[#007AFF] transition-colors space-y-2"
                  >
                    {asset.variant === 'oscellion-home-hero' ? (
                      <div
                        className="w-full h-20 rounded-lg border border-white/15 p-2 flex flex-col justify-between overflow-hidden"
                        style={{
                          backgroundImage: 'linear-gradient(138deg, #13244D 0%, #4A1D7E 100%)',
                        }}
                      >
                        <div className="flex items-center justify-between">
                          <span className="text-[11px] font-bold text-white tracking-tight">
                            Oscellion<span className="text-[#0381FE]">.</span>
                          </span>
                          <span className="px-1.5 py-0.5 rounded-full bg-black/50 text-[8px] font-semibold text-white">
                            Pro Magic
                          </span>
                        </div>
                        <div className="grid grid-cols-2 gap-1.5">
                          <div className="h-7 rounded-md bg-white/15 border border-white/20 px-1.5 flex items-center text-[8px] font-semibold text-white">
                            + New gradient
                          </div>
                          <div
                            className="h-7 rounded-md border border-white/25 px-1.5 flex items-center text-[8px] font-semibold text-white"
                            style={{
                              backgroundImage: 'linear-gradient(132deg, #FF4D9D 0%, #00D2FF 100%)',
                            }}
                          >
                            Generate
                          </div>
                        </div>
                      </div>
                    ) : asset.variant === 'oscellion-pill-dock' ? (
                      <div className="w-full h-14 rounded-lg bg-[#0D0D12] border border-white/10 px-2.5 flex items-center justify-center">
                        <div className="w-full h-9 rounded-full bg-[#1C1C22]/90 border border-white/20 px-1.5 flex items-center justify-between">
                          <span className="h-6 px-2.5 rounded-full bg-[#0381FE] text-white text-[9px] font-bold flex items-center gap-1">
                            Home
                          </span>
                          <span className="w-2.5 h-2.5 rounded-full bg-white/35" />
                          <span className="w-2.5 h-2.5 rounded-full bg-white/35" />
                          <span className="w-2.5 h-2.5 rounded-full bg-white/35" />
                          <span className="w-2.5 h-2.5 rounded-full bg-white/35" />
                        </div>
                      </div>
                    ) : asset.variant === 'oscellion-work-card' ? (
                      <div className="w-full h-16 rounded-lg bg-[#16161A] border border-white/10 p-1.5 flex items-center gap-2">
                        <div
                          className="w-12 h-12 rounded-md shrink-0"
                          style={{
                            backgroundImage: 'linear-gradient(135deg, #57C7FF 0%, #7B2CBF 100%)',
                          }}
                        />
                        <div className="min-w-0 flex-1 space-y-1">
                          <div className="text-[10px] font-semibold text-white truncate">Aurora Silk 01</div>
                          <div className="flex items-center gap-1">
                            <span className="px-1.5 py-0.5 rounded bg-white/10 text-[8px] text-white/80">
                              Wallpaper
                            </span>
                            <span className="text-[8px] text-[#8E8E93]">2 Lyr</span>
                          </div>
                        </div>
                      </div>
                    ) : (
                      <div className="w-full h-16 rounded-lg bg-[#0B0B0E] border border-white/10 px-3 flex items-center justify-center gap-2.5">
                        {/* eslint-disable-next-line @next/next/no-img-element */}
                        <img src={OSCELLION_PREVIEW_URI} alt="" className="w-8 h-8" />
                        {asset.variant !== 'oscellion-emblem' && (
                          <span
                            className={`text-white font-semibold ${
                              asset.variant === 'oscellion-caps'
                                ? 'text-[14px] tracking-[0.18em]'
                                : 'text-[18px] tracking-tight'
                            }`}
                          >
                            {asset.variant === 'oscellion-caps' ? 'SCELLION' : 'scellion'}
                          </span>
                        )}
                      </div>
                    )}
                    <div>
                      <div className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                        {asset.name}
                      </div>
                      <div className="text-[10px] text-[#86868B]">{asset.subtitle}</div>
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* TAB 2: VECTOR ICONS + CUSTOM ICON CREATOR */}
      {activeTab === 'icons' && (
        <div className="flex-1 studio-scroll p-3 flex flex-col gap-3">
          <div className="relative">
            <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={iconSearch}
              onChange={(e) => setIconSearch(e.target.value)}
              placeholder="Search brand & system icons..."
              aria-label="Search vector icons"
              className="w-full h-8 pl-8 pr-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
            />
          </div>

          <div className="grid grid-cols-2 gap-1.5">
            <button
              type="button"
              onClick={() => setShowCustomIconForm((v) => !v)}
              className="h-8 px-2 rounded-lg bg-[#007AFF]/12 hover:bg-[#007AFF]/20 text-[#007AFF] dark:text-[#0A84FF] text-[11px] font-semibold flex items-center justify-center gap-1 transition-colors"
            >
              <Plus className="w-3.5 h-3.5" /> Create SVG Icon
            </button>
            <label className="h-8 px-2 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] border border-[#D2D2D7] dark:border-[#38383A] text-[11px] font-medium text-[#1D1D1F] dark:text-white flex items-center justify-center gap-1 cursor-pointer transition-colors">
              <Upload className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
              <span>Import JSON</span>
              <input
                type="file"
                accept=".json"
                onChange={onUploadIconsJson}
                className="hidden"
              />
            </label>
          </div>

          {showCustomIconForm && (
            <div className="p-2.5 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] border border-[#D2D2D7] dark:border-[#38383A] space-y-2">
              <div className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white">
                Custom SVG / Path Icon
              </div>
              <input
                type="text"
                value={customIconName}
                onChange={(e) => setCustomIconName(e.target.value)}
                placeholder="Icon name"
                className="w-full h-7 px-2 rounded-md bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7] dark:border-[#38383A] text-[11px] text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
              />
              <textarea
                rows={2}
                value={customIconPath}
                onChange={(e) => setCustomIconPath(e.target.value)}
                placeholder="Paste SVG <svg>...</svg> or path d='M...'"
                className="w-full p-1.5 rounded-md bg-white dark:bg-[#1C1C1E] border border-[#D2D2D7] dark:border-[#38383A] text-[10px] font-mono text-[#1D1D1F] dark:text-white focus:outline-none focus:border-[#007AFF]"
              />
              <button
                type="button"
                onClick={() => {
                  if (!customIconPath.trim()) return;
                  const svg = buildCustomIconSvg(customIconPath);
                  onAddIcon(svg, customIconName.trim() || 'Custom Icon');
                  setShowCustomIconForm(false);
                }}
                className="w-full h-7 rounded-md bg-[#007AFF] hover:bg-[#0066D6] text-white text-[11px] font-semibold"
              >
                Insert onto Canvas
              </button>
            </div>
          )}

          {filteredIcons.length === 0 ? (
            <div className="py-10 text-center text-[12px] text-[#86868B]">
              No icons match &ldquo;{iconSearch}&rdquo;.
            </div>
          ) : (
            <div className="grid grid-cols-4 gap-1.5 pb-4">
              {filteredIcons.map((icon, index) => (
                <button
                  key={`${icon.category}-${icon.name}-${index}`}
                  type="button"
                  onClick={() => onAddIcon(icon.svg, icon.name)}
                  title={`Insert ${icon.name}`}
                  aria-label={`Insert ${icon.name} icon`}
                  className="aspect-square p-1.5 rounded-xl bg-[#F5F5F7] dark:bg-[#242426] hover:bg-[#EDEDF0] dark:hover:bg-[#3A3A3C] border border-transparent hover:border-[#007AFF]/50 flex flex-col items-center justify-center gap-1 transition-colors"
                >
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img
                    src={svgToDataUri(icon.svg, '#8E8E93')}
                    alt=""
                    aria-hidden="true"
                    className="w-5 h-5 pointer-events-none"
                  />
                  <span className="text-[9px] text-[#6E6E73] dark:text-[#98989D] truncate w-full text-center">
                    {icon.name}
                  </span>
                </button>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 3: HIERARCHICAL LAYERS MANAGEMENT */}
      {activeTab === 'layers' && (
        <div className="flex-1 flex flex-col overflow-hidden">
          <div className="p-2.5 pb-1.5">
            <div className="relative">
              <Search className="w-3.5 h-3.5 text-[#86868B] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={layerSearch}
                onChange={(e) => setLayerSearch(e.target.value)}
                placeholder="Filter layers..."
                aria-label="Filter layers"
                className="w-full h-8 pl-8 pr-2.5 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] text-[12px] text-[#1D1D1F] dark:text-white placeholder:text-[#86868B] focus:outline-none focus:border-[#007AFF]"
              />
            </div>
          </div>

          <div className="flex-1 studio-scroll px-2 pb-4 space-y-0.5" data-testid="layers-list">
            {filteredLayers.length === 0 ? (
              <div className="py-10 text-center text-[12px] text-[#86868B]">No layers found.</div>
            ) : (
              filteredLayers.map((layer) => {
                const isEditing = editingLayerId === layer.id;
                const hasChildren = Boolean(layer.children && layer.children.length > 0);
                const isExpanded = Boolean(expandedGroups[layer.id]);

                return (
                  <div key={layer.id} className="space-y-0.5">
                    <div
                      draggable={!layer.isArtboard && !isEditing}
                      onDragStart={() => setDragSourceZ(layer.zIndex)}
                      onDragOver={(e) => {
                        e.preventDefault();
                        setDragOverId(layer.id);
                      }}
                      onDragLeave={() => setDragOverId(null)}
                      onDrop={(e) => {
                        e.preventDefault();
                        setDragOverId(null);
                        if (dragSourceZ !== null && dragSourceZ !== layer.zIndex) {
                          onReorderLayer(dragSourceZ, layer.zIndex);
                        }
                        setDragSourceZ(null);
                      }}
                      className={`group flex items-center gap-1 px-1.5 py-1.5 rounded-lg transition-colors ${
                        layer.isSelected
                          ? 'bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF]'
                          : 'text-[#1D1D1F] dark:text-[#F5F5F7] hover:bg-black/[0.04] dark:hover:bg-white/[0.05]'
                      } ${!layer.visible ? 'opacity-45' : ''} ${
                        dragOverId === layer.id ? 'border-t-2 border-[#007AFF]' : ''
                      }`}
                    >
                      {hasChildren ? (
                        <button
                          type="button"
                          onClick={() =>
                            setExpandedGroups((prev) => ({
                              ...prev,
                              [layer.id]: !prev[layer.id],
                            }))
                          }
                          aria-label={`Toggle children of ${layer.name}`}
                          className="w-4 h-4 flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white shrink-0"
                        >
                          {isExpanded ? (
                            <ChevronDown className="w-3 h-3" />
                          ) : (
                            <ChevronRight className="w-3 h-3" />
                          )}
                        </button>
                      ) : (
                        <span className="w-4 shrink-0" />
                      )}

                      <button
                        type="button"
                        onClick={() => onSelectLayer(layer.id)}
                        onDoubleClick={() => {
                          setEditingLayerId(layer.id);
                          setEditingName(layer.name);
                        }}
                        className="flex-1 min-w-0 flex items-center gap-1.5 text-left"
                      >
                        <span className="shrink-0">{getLayerIcon(layer)}</span>
                        {isEditing ? (
                          <input
                            type="text"
                            value={editingName}
                            autoFocus
                            onChange={(e) => setEditingName(e.target.value)}
                            onBlur={() => {
                              if (editingName.trim()) onRenameLayer(layer.id, editingName.trim());
                              setEditingLayerId(null);
                            }}
                            onKeyDown={(e) => {
                              if (e.key === 'Enter') {
                                if (editingName.trim()) onRenameLayer(layer.id, editingName.trim());
                                setEditingLayerId(null);
                              } else if (e.key === 'Escape') {
                                setEditingLayerId(null);
                              }
                            }}
                            onClick={(e) => e.stopPropagation()}
                            className="w-full px-1.5 py-0.5 text-[12px] bg-white dark:bg-[#1C1C1E] border border-[#007AFF] rounded text-[#1D1D1F] dark:text-white focus:outline-none"
                          />
                        ) : (
                          <span className="text-[12px] font-medium truncate">{layer.name}</span>
                        )}
                      </button>

                      {layer.hasProtoLink && (
                        <Link2
                          aria-label="Linked prototype trigger"
                          className="w-3 h-3 text-[#007AFF] dark:text-[#0A84FF] shrink-0"
                        />
                      )}

                      {!layer.isArtboard && (
                        <div className="flex items-center gap-0.5 shrink-0">
                          <button
                            type="button"
                            onClick={() => onDuplicateLayer(layer.id)}
                            aria-label={`Duplicate ${layer.name}`}
                            title="Duplicate"
                            className="h-5 w-5 rounded flex items-center justify-center opacity-0 group-hover:opacity-100 text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white transition-opacity"
                          >
                            <Copy className="w-3 h-3" />
                          </button>
                          <button
                            type="button"
                            onClick={() => onToggleLayerLock(layer.id)}
                            aria-label={`${layer.locked ? 'Unlock' : 'Lock'} ${layer.name}`}
                            className={`h-5 w-5 rounded flex items-center justify-center transition-opacity ${
                              layer.locked
                                ? 'opacity-100 text-[#FF3B30] dark:text-[#FF453A]'
                                : 'opacity-0 group-hover:opacity-100 text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                            }`}
                          >
                            {layer.locked ? (
                              <Lock className="w-3 h-3" />
                            ) : (
                              <Unlock className="w-3 h-3" />
                            )}
                          </button>
                          <button
                            type="button"
                            onClick={() => onToggleLayerVisibility(layer.id)}
                            aria-label={`${layer.visible ? 'Hide' : 'Show'} ${layer.name}`}
                            className={`h-5 w-5 rounded flex items-center justify-center transition-opacity ${
                              !layer.visible
                                ? 'opacity-100 text-[#86868B]'
                                : 'opacity-0 group-hover:opacity-100 text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white'
                            }`}
                          >
                            {layer.visible ? (
                              <Eye className="w-3 h-3" />
                            ) : (
                              <EyeOff className="w-3 h-3" />
                            )}
                          </button>
                          <button
                            type="button"
                            onClick={() => onDeleteLayer(layer.id)}
                            aria-label={`Delete ${layer.name}`}
                            title="Delete"
                            className="h-5 w-5 rounded flex items-center justify-center opacity-0 group-hover:opacity-100 text-[#86868B] hover:text-[#FF3B30] transition-opacity"
                          >
                            <Trash2 className="w-3 h-3" />
                          </button>
                        </div>
                      )}
                    </div>

                    {/* Expandable Group Sub-Layers */}
                    {hasChildren && isExpanded && (
                      <div className="ml-5 pl-2 border-l border-[#D2D2D7] dark:border-[#38383A] space-y-0.5 py-0.5">
                        {layer.children!.map((child) => (
                          <div
                            key={child.index}
                            className={`flex items-center justify-between gap-2 px-1.5 py-1 rounded-md text-[11px] hover:bg-black/[0.04] dark:hover:bg-white/[0.05] ${
                              !child.visible ? 'opacity-45' : ''
                            }`}
                          >
                            <div className="flex items-center gap-1.5 min-w-0">
                              <span
                                style={{
                                  backgroundColor:
                                    child.fill && child.fill !== 'transparent'
                                      ? child.fill
                                      : child.stroke || '#8E8E93',
                                }}
                                className="w-2.5 h-2.5 rounded-full border border-black/20 dark:border-white/20 shrink-0"
                              />
                              <span className="truncate text-[#6E6E73] dark:text-[#D1D1D6]">
                                {child.name}
                              </span>
                            </div>
                            <button
                              type="button"
                              onClick={() => onToggleGroupChildVisibility(layer.id, child.index)}
                              aria-label={`Toggle ${child.name} visibility`}
                              className="text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white shrink-0"
                            >
                              {child.visible ? (
                                <Eye className="w-3 h-3" />
                              ) : (
                                <EyeOff className="w-3 h-3" />
                              )}
                            </button>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                );
              })
            )}
          </div>
        </div>
      )}
    </aside>
  );
}
