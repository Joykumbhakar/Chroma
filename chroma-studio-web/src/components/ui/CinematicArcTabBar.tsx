'use client';

import React, { useCallback, useEffect, useId, useLayoutEffect, useRef, useState, useSyncExternalStore } from 'react';
import {
  CINEMATIC_ARC_ACCENTS,
  CINEMATIC_ARC_DEFAULT_TABS,
  type CinematicArcAccent,
  type CinematicArcTabId,
  type CinematicArcTabItem,
  computeArcIndicatorTransform,
  getNextArcTabIndex,
} from '@/lib/studio/cinematicArcConfig';

const subscribeReducedMotion = (onStoreChange: () => void) => {
  if (typeof window === 'undefined' || !window.matchMedia) return () => {};
  const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
  mq.addEventListener('change', onStoreChange);
  return () => mq.removeEventListener('change', onStoreChange);
};

const getReducedMotionSnapshot = () =>
  typeof window !== 'undefined' && Boolean(window.matchMedia?.('(prefers-reduced-motion: reduce)').matches);

const getReducedMotionServerSnapshot = () => false;

export interface CinematicArcTabBarProps {
  tabs?: CinematicArcTabItem[];
  activeIndex?: number;
  defaultActiveIndex?: number;
  onChange?: (index: number, tab: CinematicArcTabItem) => void;
  accent?: CinematicArcAccent;
  surface?: 'light' | 'dark';
  size?: 'sm' | 'md';
  showLabels?: boolean;
  showBadges?: boolean;
  glowIntensity?: number;
  className?: string;
  ariaLabel?: string;
}

export default function CinematicArcTabBar({
  tabs = CINEMATIC_ARC_DEFAULT_TABS,
  activeIndex: controlledIndex,
  defaultActiveIndex = 0,
  onChange,
  accent = 'blue',
  surface = 'dark',
  size = 'md',
  showLabels = false,
  showBadges = false,
  glowIntensity = 1,
  className = '',
  ariaLabel = 'Profile Navigation',
}: CinematicArcTabBarProps) {
  const uid = useId().replace(/:/g, '');
  const id = (name: string) => `carc-${uid}-${name}`;

  const [internalIndex, setInternalIndex] = useState(defaultActiveIndex);
  const activeIndex = controlledIndex !== undefined ? controlledIndex : internalIndex;

  const navRef = useRef<HTMLElement>(null);
  const tabRefs = useRef<Array<HTMLButtonElement | null>>([]);
  const glideTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const prevIndexRef = useRef<number>(activeIndex);

  const [rigX, setRigX] = useState<number>(0);
  const [hasPositioned, setHasPositioned] = useState(false);
  const [isGliding, setIsGliding] = useState(false);
  const [glideSkew, setGlideSkew] = useState<number>(0);
  const [outgoingIndex, setOutgoingIndex] = useState<number | null>(null);
  const reducedMotion = useSyncExternalStore(
    subscribeReducedMotion,
    getReducedMotionSnapshot,
    getReducedMotionServerSnapshot
  );

  const palette = CINEMATIC_ARC_ACCENTS[accent] ?? CINEMATIC_ARC_ACCENTS.blue;
  const isDark = surface === 'dark';
  const isCompact = size === 'sm';
  const rigWidth = isCompact ? 86 : 138;
  const iconPx = isCompact ? 24 : 36;
  const clampedGlow = Math.min(Math.max(glowIntensity, 0.35), 1.35);

  const alignRig = useCallback(
    (index: number, animate: boolean, direction = 0, previousIndex: number | null = null) => {
      const navEl = navRef.current;
      const tabEl = tabRefs.current[index];
      if (!navEl || !tabEl) return;

      const navRect = navEl.getBoundingClientRect();
      const tabRect = tabEl.getBoundingClientRect();
      if (navRect.width === 0 || tabRect.width === 0) return;

      const nextX = computeArcIndicatorTransform(tabRect.left, tabRect.width, navRect.left, rigWidth);
      setRigX(nextX);

      if (!animate || reducedMotion) {
        setIsGliding(false);
        setGlideSkew(0);
        setOutgoingIndex(null);
        setHasPositioned(true);
        return;
      }

      setHasPositioned(true);
      const skew = direction > 0 ? -7 : direction < 0 ? 7 : 0;
      setGlideSkew(skew);
      setIsGliding(true);
      setOutgoingIndex(previousIndex);

      if (glideTimerRef.current) clearTimeout(glideTimerRef.current);
      glideTimerRef.current = setTimeout(() => {
        setGlideSkew(0);
        setIsGliding(false);
        setOutgoingIndex(null);
      }, 380);
    },
    [reducedMotion, rigWidth]
  );

  // Align when activeIndex changes
  useLayoutEffect(() => {
    const prev = prevIndexRef.current;
    const direction = Math.sign(activeIndex - prev);
    prevIndexRef.current = activeIndex;
    alignRig(activeIndex, hasPositioned && direction !== 0, direction, prev !== activeIndex ? prev : null);
  }, [activeIndex, alignRig, hasPositioned]);

  // Keep pixel-accurate centering on container resize
  useEffect(() => {
    const navEl = navRef.current;
    if (!navEl) return;
    let rafId: number | null = null;

    const scheduleAlign = () => {
      if (rafId) cancelAnimationFrame(rafId);
      rafId = requestAnimationFrame(() => alignRig(activeIndex, false));
    };

    scheduleAlign();
    if (typeof ResizeObserver !== 'undefined') {
      const observer = new ResizeObserver(scheduleAlign);
      observer.observe(navEl);
      return () => {
        observer.disconnect();
        if (rafId) cancelAnimationFrame(rafId);
      };
    }
    window.addEventListener('resize', scheduleAlign);
    return () => {
      window.removeEventListener('resize', scheduleAlign);
      if (rafId) cancelAnimationFrame(rafId);
    };
  }, [activeIndex, alignRig]);

  useEffect(() => {
    return () => {
      if (glideTimerRef.current) clearTimeout(glideTimerRef.current);
    };
  }, []);

  const activateTab = (nextIndex: number) => {
    const safeIdx = ((nextIndex % tabs.length) + tabs.length) % tabs.length;
    if (controlledIndex === undefined) {
      setInternalIndex(safeIdx);
    }
    onChange?.(safeIdx, tabs[safeIdx]);
  };

  const handleKeyDown = (e: React.KeyboardEvent, idx: number) => {
    const nextIdx = getNextArcTabIndex(idx, e.key, tabs.length);
    if (nextIdx === null) return;
    e.preventDefault();
    activateTab(nextIdx);
    tabRefs.current[nextIdx]?.focus();
  };

  const renderOutlineIcon = (tabId: CinematicArcTabId) => {
    switch (tabId) {
      case 'all-posts':
        return (
          <>
            <rect x="2.6" y="2.6" width="8.1" height="8.1" rx="2.35" />
            <rect x="13.3" y="2.6" width="8.1" height="8.1" rx="2.35" />
            <rect x="2.6" y="13.3" width="8.1" height="8.1" rx="2.35" />
            <rect x="13.3" y="13.3" width="8.1" height="8.1" rx="2.35" />
          </>
        );
      case 'posts':
        return (
          <>
            <rect x="2.6" y="2.6" width="18.8" height="18.8" rx="3.8" />
            <circle cx="8.6" cy="8.6" r="2.05" />
            <path d="M21.4 15.2l-3.3-3.3a2.4 2.4 0 0 0-3.4 0L6.2 21.4" />
          </>
        );
      case 'flash':
        return (
          <path d="M4.8 14.7 Q3.2 14.7 4.25 13.49 L13.32 3.06 Q14.5 1.7 14.2 3.47 L13.41 8.07 Q13.2 9.3 14.45 9.3 L19.2 9.3 Q20.8 9.3 19.75 10.51 L10.68 20.94 Q9.5 22.3 9.8 20.53 L10.59 15.93 Q10.8 14.7 9.55 14.7 Z" />
        );
      case 'remixes':
        return (
          <>
            <path d="M18.8 14.1c1.46-1.43 2.9-3.15 2.9-5.4A5.35 5.35 0 0 0 16.35 3.35c-1.72 0-2.92.48-4.35 1.95-1.43-1.47-2.63-1.95-4.35-1.95A5.35 5.35 0 0 0 2.3 8.7c0 2.25 1.44 3.97 2.9 5.4l5.85 5.85a1.35 1.35 0 0 0 1.9 0l5.85-5.85Z" />
            <path d="M12 5.3 9.1 8.2a2.1 2.1 0 0 0 0 2.98c.8.8 2.08.82 2.92.06l2.02-1.85a2.75 2.75 0 0 1 3.7 0l2.85 2.56" />
            <path d="m17.8 14.9-1.95-1.95" />
            <path d="m14.9 17.8-1.95-1.95" />
          </>
        );
      case 'saved':
        return (
          <path d="M4.5 5.8 A3.2 3.2 0 0 1 7.7 2.6 H16.3 A3.2 3.2 0 0 1 19.5 5.8 V19.6 Q19.5 21.4 17.9 20.45 L13.25 17.7 Q12 16.95 10.75 17.7 L6.1 20.45 Q4.5 21.4 4.5 19.6 Z" />
        );
    }
  };

  const renderActiveClayIcon = (tabId: CinematicArcTabId, isActive: boolean) => {
    const reflOpacity = isActive ? Math.min(1, 0.92 * clampedGlow) : 0;

    switch (tabId) {
      case 'all-posts':
        return (
          <>
            {/* Top-Left Clay Tile */}
            <g clipPath={`url(#${id('clip-grid-tl')})`}>
              <rect x="2.6" y="2.6" width="8.1" height="8.1" rx="2.35" fill={`url(#${id('clay-main')})`} />
              <circle cx="4.8" cy="4.6" r="4.8" fill={`url(#${id('clay-puff')})`} />
              <rect x="2.6" y="2.6" width="8.1" height="8.1" rx="2.35" fill={`url(#${id('clay-rim')})`} />
              <rect x="2.6" y="2.6" width="8.1" height="8.1" rx="2.35" stroke={palette.deepShadow} strokeWidth="2.1" filter={`url(#${id('blur-airbrush')})`} opacity="0.38" transform="translate(0.8, 0.9)" />
              <rect x="2.6" y="2.6" width="8.1" height="8.1" rx="2.35" stroke={palette.puffHighlight} strokeWidth="1.4" filter={`url(#${id('blur-soft')})`} opacity="0.65" transform="translate(-0.55, -0.6)" />
              <rect x="3.0" y="3.0" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-glow')})`} strokeWidth="1.2" filter={`url(#${id('blur-glass')})`} />
              <rect x="3.0" y="3.0" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-edge')})`} strokeWidth="0.68" />
              <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
                <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.28" />
              </g>
            </g>

            {/* Top-Right Pastel Clay Tile */}
            <g clipPath={`url(#${id('clip-grid-tr')})`}>
              <rect x="13.3" y="2.6" width="8.1" height="8.1" rx="2.35" fill={`url(#${id('clay-pastel')})`} />
              <circle cx="15.5" cy="4.6" r="4.8" fill={`url(#${id('clay-puff')})`} />
              <rect x="13.3" y="2.6" width="8.1" height="8.1" rx="2.35" stroke={palette.arcMid} strokeWidth="2.0" filter={`url(#${id('blur-airbrush')})`} opacity="0.32" transform="translate(0.8, 0.9)" />
              <rect x="13.3" y="2.6" width="8.1" height="8.1" rx="2.35" stroke="#FFFFFF" strokeWidth="1.35" filter={`url(#${id('blur-soft')})`} opacity="0.7" transform="translate(-0.55, -0.6)" />
              <rect x="13.7" y="3.0" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-glow')})`} strokeWidth="1.2" filter={`url(#${id('blur-glass')})`} />
              <rect x="13.7" y="3.0" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-edge')})`} strokeWidth="0.68" />
              <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
                <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.3" />
              </g>
            </g>

            {/* Bottom-Left Pastel Clay Tile */}
            <g clipPath={`url(#${id('clip-grid-bl')})`}>
              <rect x="2.6" y="13.3" width="8.1" height="8.1" rx="2.35" fill={`url(#${id('clay-pastel')})`} />
              <circle cx="4.8" cy="15.3" r="4.8" fill={`url(#${id('clay-puff')})`} />
              <rect x="2.6" y="13.3" width="8.1" height="8.1" rx="2.35" stroke={palette.arcMid} strokeWidth="2.0" filter={`url(#${id('blur-airbrush')})`} opacity="0.32" transform="translate(0.8, 0.9)" />
              <rect x="2.6" y="13.3" width="8.1" height="8.1" rx="2.35" stroke="#FFFFFF" strokeWidth="1.35" filter={`url(#${id('blur-soft')})`} opacity="0.7" transform="translate(-0.55, -0.6)" />
              <rect x="3.0" y="13.7" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-glow')})`} strokeWidth="1.2" filter={`url(#${id('blur-glass')})`} />
              <rect x="3.0" y="13.7" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-edge')})`} strokeWidth="0.68" />
              <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
                <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.74" />
                <rect x="2.9" y="13.6" width="7.5" height="7.5" rx="2.1" stroke={`url(#${id('arc-rim')})`} strokeWidth="1.1" filter={`url(#${id('blur-glass')})`} />
              </g>
            </g>

            {/* Bottom-Right Rich Clay Tile */}
            <g clipPath={`url(#${id('clip-grid-br')})`}>
              <rect x="13.3" y="13.3" width="8.1" height="8.1" rx="2.35" fill={`url(#${id('clay-rich')})`} />
              <circle cx="15.5" cy="15.3" r="4.8" fill={`url(#${id('clay-puff')})`} opacity="0.82" />
              <rect x="13.3" y="13.3" width="8.1" height="8.1" rx="2.35" fill={`url(#${id('clay-rim')})`} />
              <rect x="13.3" y="13.3" width="8.1" height="8.1" rx="2.35" stroke={palette.deepShadow} strokeWidth="2.1" filter={`url(#${id('blur-airbrush')})`} opacity="0.4" transform="translate(0.8, 0.9)" />
              <rect x="13.3" y="13.3" width="8.1" height="8.1" rx="2.35" stroke={palette.puffMid} strokeWidth="1.35" filter={`url(#${id('blur-soft')})`} opacity="0.58" transform="translate(-0.55, -0.6)" />
              <rect x="13.7" y="13.7" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-glow')})`} strokeWidth="1.2" filter={`url(#${id('blur-glass')})`} />
              <rect x="13.7" y="13.7" width="7.3" height="7.3" rx="2.0" stroke={`url(#${id('glass-edge')})`} strokeWidth="0.68" />
              <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
                <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.78" />
                <rect x="13.6" y="13.6" width="7.5" height="7.5" rx="2.1" stroke={`url(#${id('arc-rim')})`} strokeWidth="1.1" filter={`url(#${id('blur-glass')})`} />
              </g>
            </g>
          </>
        );

      case 'posts':
        return (
          <g clipPath={`url(#${id('clip-posts')})`}>
            <rect x="2.6" y="2.6" width="18.8" height="18.8" rx="3.8" fill={`url(#${id('clay-rich')})`} />
            <rect x="2.6" y="2.6" width="18.8" height="18.8" fill={`url(#${id('clay-puff')})`} opacity="0.68" />
            <path d="M21.4 15.2l-3.3-3.3a2.4 2.4 0 0 0-3.4 0L6.2 21.4L21.4 21.4Z" fill={palette.deepShadow} fillOpacity="0.34" filter={`url(#${id('blur-soft')})`} transform="translate(-0.55, -0.45)" />
            <g clipPath={`url(#${id('clip-posts-mountain')})`}>
              <path d="M21.4 15.2l-3.3-3.3a2.4 2.4 0 0 0-3.4 0L6.2 21.4L21.4 21.4Z" fill={`url(#${id('clay-pastel')})`} />
              <path d="M16.2 11.4 L21.4 15.2 L21.4 21.4 L14.2 21.4 Z" fill={`url(#${id('clay-main')})`} opacity="0.46" filter={`url(#${id('blur-soft')})`} />
              <path d="M21.4 15.2l-3.3-3.3a2.4 2.4 0 0 0-3.4 0L6.2 21.4L21.4 21.4Z" stroke={palette.midShadow} strokeWidth="2.1" filter={`url(#${id('blur-airbrush')})`} opacity="0.32" transform="translate(0.8, 0.9)" strokeLinejoin="round" />
              <path d="M21.4 15.2l-3.3-3.3a2.4 2.4 0 0 0-3.4 0L6.2 21.4L21.4 21.4Z" stroke="#FFFFFF" strokeWidth="1.35" filter={`url(#${id('blur-soft')})`} opacity="0.78" transform="translate(-0.45, -0.5)" strokeLinejoin="round" />
            </g>
            <circle cx="9.1" cy="9.2" r="2.2" fill={palette.deepShadow} fillOpacity="0.28" filter={`url(#${id('blur-soft')})`} />
            <g clipPath={`url(#${id('clip-posts-sun')})`}>
              <circle cx="8.6" cy="8.6" r="2.05" fill={`url(#${id('clay-pastel')})`} />
              <circle cx="8.6" cy="8.6" r="2.05" stroke={palette.arcMid} strokeWidth="1.15" filter={`url(#${id('blur-soft')})`} opacity="0.34" transform="translate(0.5, 0.55)" />
              <circle cx="7.9" cy="7.85" r="0.85" fill="#FFFFFF" fillOpacity="0.72" filter={`url(#${id('blur-glass')})`} />
            </g>
            <rect x="2.6" y="2.6" width="18.8" height="18.8" rx="3.8" stroke={palette.deepShadow} strokeWidth="2.4" filter={`url(#${id('blur-airbrush')})`} opacity="0.38" transform="translate(0.85, 0.95)" />
            <rect x="2.6" y="2.6" width="18.8" height="18.8" rx="3.8" stroke={palette.puffHighlight} strokeWidth="1.45" filter={`url(#${id('blur-soft')})`} opacity="0.62" transform="translate(-0.55, -0.6)" />
            <rect x="3.1" y="3.1" width="17.8" height="17.8" rx="3.35" stroke={`url(#${id('glass-glow')})`} strokeWidth="1.35" filter={`url(#${id('blur-glass')})`} />
            <rect x="3.1" y="3.1" width="17.8" height="17.8" rx="3.35" stroke={`url(#${id('glass-edge')})`} strokeWidth="0.78" />
            <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
              <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.74" />
              <rect x="2.95" y="2.95" width="18.1" height="18.1" rx="3.5" stroke={`url(#${id('arc-rim')})`} strokeWidth="1.2" filter={`url(#${id('blur-glass')})`} />
            </g>
          </g>
        );

      case 'flash': {
        const boltD =
          'M4.8 14.7 Q3.2 14.7 4.25 13.49 L13.32 3.06 Q14.5 1.7 14.2 3.47 L13.41 8.07 Q13.2 9.3 14.45 9.3 L19.2 9.3 Q20.8 9.3 19.75 10.51 L10.68 20.94 Q9.5 22.3 9.8 20.53 L10.59 15.93 Q10.8 14.7 9.55 14.7 Z';
        return (
          <g clipPath={`url(#${id('clip-flash')})`}>
            <path d={boltD} fill={`url(#${id('clay-main')})`} />
            <rect x="0" y="0" width="24" height="24" fill={`url(#${id('clay-puff')})`} />
            <rect x="0" y="0" width="24" height="24" fill={`url(#${id('clay-rim')})`} />
            <path d={boltD} stroke={palette.deepShadow} strokeWidth="2.3" filter={`url(#${id('blur-airbrush')})`} opacity="0.38" transform="translate(0.8, 0.9)" strokeLinejoin="round" />
            <path d={boltD} stroke={palette.puffHighlight} strokeWidth="1.45" filter={`url(#${id('blur-soft')})`} opacity="0.7" transform="translate(-0.55, -0.6)" strokeLinejoin="round" />
            <path d={boltD} stroke={`url(#${id('glass-glow')})`} strokeWidth="1.45" filter={`url(#${id('blur-glass')})`} strokeLinejoin="round" />
            <path d={boltD} stroke={`url(#${id('glass-edge')})`} strokeWidth="0.88" strokeLinejoin="round" />
            <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
              <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.76" />
              <path d={boltD} stroke={`url(#${id('arc-rim')})`} strokeWidth="1.25" filter={`url(#${id('blur-glass')})`} strokeLinejoin="round" />
            </g>
          </g>
        );
      }

      case 'remixes': {
        const heartD =
          'M18.8 14.1c1.46-1.43 2.9-3.15 2.9-5.4A5.35 5.35 0 0 0 16.35 3.35c-1.72 0-2.92.48-4.35 1.95-1.43-1.47-2.63-1.95-4.35-1.95A5.35 5.35 0 0 0 2.3 8.7c0 2.25 1.44 3.97 2.9 5.4l5.85 5.85a1.35 1.35 0 0 0 1.9 0l5.85-5.85Z';
        return (
          <g clipPath={`url(#${id('clip-remixes')})`}>
            <path d={heartD} fill={`url(#${id('clay-main')})`} />
            <rect x="0" y="0" width="24" height="24" fill={`url(#${id('lobe-left')})`} />
            <path d="M12 5.3 C10.4 7.3, 10.6 9.8, 12.6 11.4 L16 5.2 Z" fill={`url(#${id('heart-cleft')})`} filter={`url(#${id('blur-soft')})`} />
            <rect x="0" y="0" width="24" height="24" fill={`url(#${id('lobe-right')})`} />
            <rect x="0" y="0" width="24" height="24" fill={`url(#${id('clay-rim')})`} />
            <path d={heartD} stroke={palette.deepShadow} strokeWidth="2.4" filter={`url(#${id('blur-airbrush')})`} opacity="0.38" transform="translate(0.8, 0.9)" strokeLinejoin="round" />
            <path d={heartD} stroke={palette.puffHighlight} strokeWidth="1.45" filter={`url(#${id('blur-soft')})`} opacity="0.68" transform="translate(-0.55, -0.6)" strokeLinejoin="round" />
            <path d={heartD} stroke={`url(#${id('glass-glow')})`} strokeWidth="1.45" filter={`url(#${id('blur-glass')})`} strokeLinejoin="round" />
            <path d={heartD} stroke={`url(#${id('glass-edge')})`} strokeWidth="0.88" strokeLinejoin="round" />
            <g stroke={palette.deepShadow} strokeOpacity="0.36" strokeWidth="2.35" strokeLinecap="round" strokeLinejoin="round" filter={`url(#${id('blur-soft')})`} transform="translate(0.35, 0.55)">
              <path d="M12 5.3 9.1 8.2a2.1 2.1 0 0 0 0 2.98c.8.8 2.08.82 2.92.06l2.02-1.85a2.75 2.75 0 0 1 3.7 0l2.85 2.56" />
              <path d="m17.8 14.9-1.95-1.95" />
              <path d="m14.9 17.8-1.95-1.95" />
            </g>
            <g stroke={`url(#${id('handshake')})`} strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round">
              <path d="M12 5.3 9.1 8.2a2.1 2.1 0 0 0 0 2.98c.8.8 2.08.82 2.92.06l2.02-1.85a2.75 2.75 0 0 1 3.7 0l2.85 2.56" />
              <path d="m17.8 14.9-1.95-1.95" />
              <path d="m14.9 17.8-1.95-1.95" />
            </g>
            <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
              <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.74" />
              <path d={heartD} stroke={`url(#${id('arc-rim')})`} strokeWidth="1.25" filter={`url(#${id('blur-glass')})`} strokeLinejoin="round" />
            </g>
          </g>
        );
      }

      case 'saved': {
        const bookmarkD =
          'M4.5 5.8 A3.2 3.2 0 0 1 7.7 2.6 H16.3 A3.2 3.2 0 0 1 19.5 5.8 V19.6 Q19.5 21.4 17.9 20.45 L13.25 17.7 Q12 16.95 10.75 17.7 L6.1 20.45 Q4.5 21.4 4.5 19.6 Z';
        return (
          <g clipPath={`url(#${id('clip-saved')})`}>
            <path d={bookmarkD} fill={`url(#${id('clay-main')})`} />
            <rect x="0" y="0" width="24" height="24" fill={`url(#${id('clay-puff')})`} opacity="0.75" />
            <rect x="0" y="0" width="24" height="24" fill={`url(#${id('clay-rim')})`} />
            <rect x="4" y="7.5" width="16" height="2.2" fill={`url(#${id('overlap-shade')})`} filter={`url(#${id('blur-soft')})`} />
            <rect x="4" y="2.2" width="16" height="5.5" fill={`url(#${id('clay-pastel')})`} />
            <path d={bookmarkD} stroke={palette.deepShadow} strokeWidth="2.3" filter={`url(#${id('blur-airbrush')})`} opacity="0.36" transform="translate(0.8, 0.9)" strokeLinejoin="round" />
            <path d={bookmarkD} stroke={palette.puffHighlight} strokeWidth="1.45" filter={`url(#${id('blur-soft')})`} opacity="0.68" transform="translate(-0.55, -0.6)" strokeLinejoin="round" />
            <path d={bookmarkD} stroke={`url(#${id('glass-glow')})`} strokeWidth="1.45" filter={`url(#${id('blur-glass')})`} strokeLinejoin="round" />
            <path d={bookmarkD} stroke={`url(#${id('glass-edge')})`} strokeWidth="0.88" strokeLinejoin="round" />
            <g style={{ opacity: reflOpacity, transition: 'opacity 460ms cubic-bezier(0.22, 1, 0.36, 1) 100ms' }}>
              <rect x="0" y="0" width="24" height="24" fill={`url(#${id('arc-bounce')})`} opacity="0.76" />
              <path d={bookmarkD} stroke={`url(#${id('arc-rim')})`} strokeWidth="1.25" filter={`url(#${id('blur-glass')})`} strokeLinejoin="round" />
            </g>
          </g>
        );
      }
    }
  };

  const navHeight = isCompact ? (showLabels ? 62 : 54) : showLabels ? 96 : 86;
  const underlineW = isCompact ? (isGliding ? 36 : 28) : isGliding ? 62 : 46;

  return (
    <nav
      ref={navRef}
      aria-label={ariaLabel}
      style={{ height: navHeight }}
      className={`relative w-full select-none overflow-visible ${className}`}
    >
      {/* Scoped SVG Material & Filter Definitions */}
      <svg
        aria-hidden="true"
        width="24"
        height="24"
        viewBox="0 0 24 24"
        className="absolute -left-[9999px] -top-[9999px] opacity-0 pointer-events-none"
      >
        <defs>
          <radialGradient id={id('clay-main')} cx="26%" cy="22%" r="86%" fx="20%" fy="16%">
            <stop offset="0%" stopColor={palette.mainStops[0]} />
            <stop offset="26%" stopColor={palette.mainStops[1]} />
            <stop offset="58%" stopColor={palette.mainStops[2]} />
            <stop offset="86%" stopColor={palette.mainStops[3]} />
            <stop offset="100%" stopColor={palette.mainStops[4]} />
          </radialGradient>

          <radialGradient id={id('clay-pastel')} cx="26%" cy="22%" r="84%" fx="20%" fy="16%">
            <stop offset="0%" stopColor={palette.pastelStops[0]} />
            <stop offset="30%" stopColor={palette.pastelStops[1]} />
            <stop offset="66%" stopColor={palette.pastelStops[2]} />
            <stop offset="100%" stopColor={palette.pastelStops[3]} />
          </radialGradient>

          <radialGradient id={id('clay-rich')} cx="24%" cy="20%" r="88%" fx="20%" fy="15%">
            <stop offset="0%" stopColor={palette.richStops[0]} />
            <stop offset="32%" stopColor={palette.richStops[1]} />
            <stop offset="68%" stopColor={palette.richStops[2]} />
            <stop offset="100%" stopColor={palette.richStops[3]} />
          </radialGradient>

          <radialGradient id={id('clay-puff')} cx="24%" cy="20%" r="54%">
            <stop offset="0%" stopColor={palette.puffHighlight} stopOpacity="0.78" />
            <stop offset="46%" stopColor={palette.puffMid} stopOpacity="0.28" />
            <stop offset="100%" stopColor={palette.rimMid} stopOpacity="0" />
          </radialGradient>

          <radialGradient id={id('clay-rim')} cx="76%" cy="84%" r="48%">
            <stop offset="0%" stopColor={palette.rimGlow} stopOpacity="0.42" />
            <stop offset="55%" stopColor={palette.rimMid} stopOpacity="0.14" />
            <stop offset="100%" stopColor={palette.midShadow} stopOpacity="0" />
          </radialGradient>

          <radialGradient id={id('heart-cleft')} cx="46%" cy="32%" r="36%">
            <stop offset="0%" stopColor={palette.deepShadow} stopOpacity="0.38" />
            <stop offset="52%" stopColor={palette.midShadow} stopOpacity="0.14" />
            <stop offset="100%" stopColor={palette.arcMid} stopOpacity="0" />
          </radialGradient>

          <radialGradient id={id('lobe-left')} cx="26%" cy="28%" r="42%">
            <stop offset="0%" stopColor={palette.puffHighlight} stopOpacity="0.82" />
            <stop offset="50%" stopColor={palette.puffMid} stopOpacity="0.26" />
            <stop offset="100%" stopColor={palette.rimMid} stopOpacity="0" />
          </radialGradient>

          <radialGradient id={id('lobe-right')} cx="68%" cy="26%" r="38%">
            <stop offset="0%" stopColor={palette.puffMid} stopOpacity="0.6" />
            <stop offset="54%" stopColor={palette.rimGlow} stopOpacity="0.18" />
            <stop offset="100%" stopColor={palette.arcMid} stopOpacity="0" />
          </radialGradient>

          <linearGradient id={id('overlap-shade')} x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor={palette.deepShadow} stopOpacity="0.34" />
            <stop offset="100%" stopColor={palette.midShadow} stopOpacity="0" />
          </linearGradient>

          <linearGradient id={id('handshake')} x1="12%" y1="8%" x2="88%" y2="92%">
            <stop offset="0%" stopColor="#FFFFFF" />
            <stop offset="46%" stopColor={palette.mainStops[0]} />
            <stop offset="100%" stopColor={palette.glassTint} />
          </linearGradient>

          <linearGradient id={id('glass-edge')} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="1" />
            <stop offset="10%" stopColor={palette.puffHighlight} stopOpacity="0.92" />
            <stop offset="19%" stopColor={palette.glassTint} stopOpacity="0.24" />
            <stop offset="24%" stopColor={palette.rimGlow} stopOpacity="0" />
            <stop offset="76%" stopColor={palette.rimGlow} stopOpacity="0" />
            <stop offset="81%" stopColor={palette.glassTint} stopOpacity="0.28" />
            <stop offset="90%" stopColor={palette.puffHighlight} stopOpacity="0.88" />
            <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.98" />
          </linearGradient>

          <linearGradient id={id('glass-glow')} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.72" />
            <stop offset="13%" stopColor={palette.glassTint} stopOpacity="0.32" />
            <stop offset="23%" stopColor={palette.rimMid} stopOpacity="0" />
            <stop offset="77%" stopColor={palette.rimMid} stopOpacity="0" />
            <stop offset="87%" stopColor={palette.glassTint} stopOpacity="0.32" />
            <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.68" />
          </linearGradient>

          <radialGradient id={id('arc-bounce')} cx="50%" cy="108%" r="78%">
            <stop offset="0%" stopColor={palette.puffHighlight} stopOpacity="0.9" />
            <stop offset="32%" stopColor={palette.glassTint} stopOpacity="0.48" />
            <stop offset="66%" stopColor={palette.rimMid} stopOpacity="0.16" />
            <stop offset="100%" stopColor={palette.arcMid} stopOpacity="0" />
          </radialGradient>

          <linearGradient id={id('arc-rim')} x1="50%" y1="100%" x2="50%" y2="44%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.96" />
            <stop offset="34%" stopColor={palette.glassTint} stopOpacity="0.58" />
            <stop offset="70%" stopColor={palette.rimMid} stopOpacity="0.12" />
            <stop offset="100%" stopColor={palette.arcMid} stopOpacity="0" />
          </linearGradient>

          <radialGradient id={id('arc-volumetric')} cx="50%" cy="100%" r="82%" fx="50%" fy="100%">
            <stop offset="0%" stopColor={palette.arcHot} stopOpacity="0.82" />
            <stop offset="20%" stopColor={palette.arcMid} stopOpacity="0.46" />
            <stop offset="48%" stopColor={palette.midShadow} stopOpacity="0.18" />
            <stop offset="76%" stopColor={palette.arcDeep} stopOpacity="0.04" />
            <stop offset="100%" stopColor={palette.arcDeep} stopOpacity="0" />
          </radialGradient>

          <radialGradient id={id('arc-core')} cx="50%" cy="100%" r="60%" fx="50%" fy="100%">
            <stop offset="0%" stopColor={palette.puffHighlight} stopOpacity="0.92" />
            <stop offset="28%" stopColor={palette.rimGlow} stopOpacity="0.44" />
            <stop offset="64%" stopColor={palette.arcMid} stopOpacity="0.1" />
            <stop offset="100%" stopColor={palette.arcMid} stopOpacity="0" />
          </radialGradient>

          <linearGradient id={id('arc-sweep')} x1="0%" y1="50%" x2="100%" y2="50%">
            <stop offset="0%" stopColor={palette.arcMid} stopOpacity="0" />
            <stop offset="24%" stopColor={palette.rimMid} stopOpacity="0.38" />
            <stop offset="50%" stopColor={palette.mainStops[0]} stopOpacity="0.88" />
            <stop offset="76%" stopColor={palette.rimMid} stopOpacity="0.38" />
            <stop offset="100%" stopColor={palette.arcMid} stopOpacity="0" />
          </linearGradient>

          <filter id={id('blur-airbrush')} filterUnits="userSpaceOnUse" x="-4" y="-4" width="32" height="32">
            <feGaussianBlur stdDeviation="1.15" />
          </filter>
          <filter id={id('blur-soft')} filterUnits="userSpaceOnUse" x="-4" y="-4" width="32" height="32">
            <feGaussianBlur stdDeviation="0.6" />
          </filter>
          <filter id={id('blur-glass')} filterUnits="userSpaceOnUse" x="-4" y="-4" width="32" height="32">
            <feGaussianBlur stdDeviation="0.28" />
          </filter>
          <filter id={id('blur-arc')} x="-30%" y="-30%" width="160%" height="160%">
            <feGaussianBlur stdDeviation="4.8" />
          </filter>

          <clipPath id={id('clip-grid-tl')}><rect x="2.6" y="2.6" width="8.1" height="8.1" rx="2.35" /></clipPath>
          <clipPath id={id('clip-grid-tr')}><rect x="13.3" y="2.6" width="8.1" height="8.1" rx="2.35" /></clipPath>
          <clipPath id={id('clip-grid-bl')}><rect x="2.6" y="13.3" width="8.1" height="8.1" rx="2.35" /></clipPath>
          <clipPath id={id('clip-grid-br')}><rect x="13.3" y="13.3" width="8.1" height="8.1" rx="2.35" /></clipPath>
          <clipPath id={id('clip-posts')}><rect x="2.6" y="2.6" width="18.8" height="18.8" rx="3.8" /></clipPath>
          <clipPath id={id('clip-posts-mountain')}><path d="M21.4 15.2l-3.3-3.3a2.4 2.4 0 0 0-3.4 0L6.2 21.4L21.4 21.4Z" /></clipPath>
          <clipPath id={id('clip-posts-sun')}><circle cx="8.6" cy="8.6" r="2.05" /></clipPath>
          <clipPath id={id('clip-flash')}>
            <path d="M4.8 14.7 Q3.2 14.7 4.25 13.49 L13.32 3.06 Q14.5 1.7 14.2 3.47 L13.41 8.07 Q13.2 9.3 14.45 9.3 L19.2 9.3 Q20.8 9.3 19.75 10.51 L10.68 20.94 Q9.5 22.3 9.8 20.53 L10.59 15.93 Q10.8 14.7 9.55 14.7 Z" />
          </clipPath>
          <clipPath id={id('clip-remixes')}>
            <path d="M18.8 14.1c1.46-1.43 2.9-3.15 2.9-5.4A5.35 5.35 0 0 0 16.35 3.35c-1.72 0-2.92.48-4.35 1.95-1.43-1.47-2.63-1.95-4.35-1.95A5.35 5.35 0 0 0 2.3 8.7c0 2.25 1.44 3.97 2.9 5.4l5.85 5.85a1.35 1.35 0 0 0 1.9 0l5.85-5.85Z" />
          </clipPath>
          <clipPath id={id('clip-saved')}>
            <path d="M4.5 5.8 A3.2 3.2 0 0 1 7.7 2.6 H16.3 A3.2 3.2 0 0 1 19.5 5.8 V19.6 Q19.5 21.4 17.9 20.45 L13.25 17.7 Q12 16.95 10.75 17.7 L6.1 20.45 Q4.5 21.4 4.5 19.6 Z" />
          </clipPath>
        </defs>
      </svg>

      {/* Hairline bottom track */}
      <div
        aria-hidden="true"
        style={{
          backgroundColor: isDark ? 'rgba(255, 255, 255, 0.09)' : 'rgba(15, 23, 42, 0.08)',
        }}
        className="absolute left-0 right-0 bottom-0 h-px pointer-events-none z-[2]"
      />

      {/* Gliding Bottom Underline + Volumetric Cinematic Arc Light Rig */}
      <div
        aria-hidden="true"
        style={{
          width: rigWidth,
          height: navHeight,
          transform: `translate3d(${rigX}px, 0, 0)`,
          transition:
            hasPositioned && !reducedMotion
              ? 'transform 580ms cubic-bezier(0.22, 1, 0.36, 1)'
              : 'none',
          opacity: hasPositioned ? 1 : 0,
        }}
        className="absolute left-0 bottom-0 pointer-events-none z-[4] will-change-transform"
      >
        {/* Ambient Dome Glow */}
        <div
          style={{
            width: isCompact ? 64 : 102,
            height: isCompact ? 34 : 56,
            borderRadius: '50% 50% 0 0 / 100% 100% 0 0',
            background: `radial-gradient(ellipse 60% 88% at 50% 100%, rgba(${palette.arcMidRgb}, ${(0.48 * clampedGlow).toFixed(2)}) 0%, rgba(${palette.arcDeepRgb}, ${(0.22 * clampedGlow).toFixed(2)}) 44%, rgba(${palette.arcDeepRgb}, 0.05) 74%, rgba(${palette.arcDeepRgb}, 0) 100%)`,
            filter: isCompact ? 'blur(5px)' : 'blur(7px)',
            opacity: isDark ? 1 : 0.88,
          }}
          className="absolute left-1/2 bottom-0 -translate-x-1/2"
        />

        {/* Curved Volumetric SVG Arc Light Beam */}
        <svg
          viewBox="0 0 138 88"
          fill="none"
          preserveAspectRatio="none"
          style={{
            width: rigWidth,
            height: isCompact ? navHeight - 2 : 84,
            transform: `translateX(-50%) skewX(${glideSkew}deg) scale(${isGliding ? 1.15 : 1}, ${isGliding ? 0.84 : 1})`,
            transformOrigin: '50% 100%',
            opacity: Math.min(1, (isDark ? 1 : 0.94) * clampedGlow * (isGliding ? 0.78 : 1)),
            mixBlendMode: isDark ? 'screen' : 'normal',
            transition: reducedMotion
              ? 'none'
              : 'transform 420ms cubic-bezier(0.22, 1, 0.36, 1), opacity 360ms ease',
          }}
          className="absolute left-1/2 bottom-[1px]"
        >
          <path
            d="M40 88 C40 58, 20 32, 12 8 L126 8 C118 32, 98 58, 98 88 Z"
            fill={`url(#${id('arc-volumetric')})`}
            filter={`url(#${id('blur-arc')})`}
          />
          <path
            d="M46 88 C48 60, 36 38, 28 18 L110 18 C102 38, 90 60, 92 88 Z"
            fill={`url(#${id('arc-core')})`}
            filter={`url(#${id('blur-arc')})`}
          />
          <path
            d="M30 78 Q69 36 108 78"
            stroke={`url(#${id('arc-sweep')})`}
            strokeWidth="2.4"
            strokeLinecap="round"
            filter={`url(#${id('blur-arc')})`}
            opacity="0.9"
          />
          <path
            d="M42 82 Q69 52 96 82"
            stroke={`url(#${id('arc-sweep')})`}
            strokeWidth="1.6"
            strokeLinecap="round"
            opacity="0.72"
          />
        </svg>

        {/* Glowing Bottom Underline Pill */}
        <div
          style={{
            width: underlineW,
            height: isCompact ? 3 : 3.5,
            borderRadius: '999px 999px 1px 1px',
            background: `linear-gradient(90deg, rgba(${palette.arcDeepRgb}, 0.14) 0%, ${palette.deepShadow} 14%, ${palette.swatch} 34%, ${palette.arcHot} 50%, ${palette.swatch} 66%, ${palette.deepShadow} 86%, rgba(${palette.arcDeepRgb}, 0.14) 100%)`,
            boxShadow: `0 0 ${isCompact ? 8 : 12}px 1px rgba(${palette.arcDeepRgb}, ${(0.55 * clampedGlow).toFixed(2)}), 0 -3px ${isCompact ? 12 : 18}px 2px rgba(${palette.arcRgb}, ${(0.48 * clampedGlow).toFixed(2)})`,
            transition: reducedMotion ? 'none' : 'width 360ms cubic-bezier(0.22, 1, 0.36, 1)',
          }}
          className="absolute left-1/2 bottom-0 -translate-x-1/2"
        >
          <span
            style={{
              background: `linear-gradient(90deg, transparent, ${palette.puffHighlight} 50%, transparent)`,
            }}
            className="absolute left-[18%] right-[18%] top-0 h-[1.5px] rounded-full"
          />
        </div>
      </div>

      {/* 5-Column Profile Tab List */}
      <div
        role="tablist"
        aria-label={ariaLabel}
        style={{ gridTemplateColumns: `repeat(${tabs.length}, minmax(0, 1fr))` }}
        className={`relative z-10 grid w-full h-full ${isCompact ? 'px-1' : 'px-2'}`}
      >
        {tabs.map((tab, index) => {
          const isActive = index === activeIndex;
          return (
            <button
              key={tab.id}
              ref={(el) => {
                tabRefs.current[index] = el;
              }}
              type="button"
              role="tab"
              aria-selected={isActive}
              aria-label={tab.label}
              tabIndex={isActive ? 0 : -1}
              onClick={() => activateTab(index)}
              onKeyDown={(e) => handleKeyDown(e, index)}
              className="group relative flex flex-col items-center justify-center w-full h-full pb-1.5 border-0 bg-transparent cursor-pointer focus-visible:outline-none"
            >
              {/* Accessible focus ring */}
              <span
                aria-hidden="true"
                className="pointer-events-none absolute inset-x-1.5 inset-y-2 rounded-xl ring-0 group-focus-visible:ring-2 group-focus-visible:ring-[#007AFF]/60"
              />

              {/* Dual-State Icon Stage */}
              <span
                style={{ width: iconPx, height: iconPx }}
                className="relative flex items-center justify-center pointer-events-none transition-transform duration-150 group-active:scale-[0.92]"
              >
                {/* Localized luminous under-bounce */}
                <span
                  aria-hidden="true"
                  style={{
                    width: isCompact ? 24 : 34,
                    height: isCompact ? 9 : 12,
                    bottom: isCompact ? -4 : -6,
                    background: `radial-gradient(ellipse at 50% 50%, rgba(${palette.arcRgb}, ${(0.82 * clampedGlow).toFixed(2)}) 0%, rgba(${palette.arcMidRgb}, ${(0.34 * clampedGlow).toFixed(2)}) 52%, rgba(${palette.arcDeepRgb}, 0) 100%)`,
                    filter: 'blur(4px)',
                    opacity: isActive ? (isDark ? 0.95 : 0.82) : 0,
                    transform: `translateX(-50%) scale(${isActive ? 1 : 0.65})`,
                    transition: reducedMotion
                      ? 'none'
                      : 'opacity 440ms cubic-bezier(0.22, 1, 0.36, 1) 80ms, transform 520ms cubic-bezier(0.22, 1, 0.36, 1)',
                  }}
                  className="absolute left-1/2 rounded-full pointer-events-none"
                />

                {/* Inactive Outlined Icon */}
                <svg
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.85"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  shapeRendering="geometricPrecision"
                  style={{
                    width: iconPx,
                    height: iconPx,
                    color: isDark ? '#64748B' : '#94A3B8',
                    opacity: isActive ? 0 : 1,
                    transform: isActive ? 'translateY(2px) scale(0.84)' : 'translateY(0) scale(1)',
                    transition: reducedMotion
                      ? 'none'
                      : 'opacity 320ms cubic-bezier(0.22, 1, 0.36, 1), transform 420ms cubic-bezier(0.22, 1, 0.36, 1)',
                  }}
                  className="absolute inset-0 block"
                >
                  {renderOutlineIcon(tab.id)}
                </svg>

                {/* Active Sculpted Airbrushed Clay + Tiny Corner Glass Icon */}
                {(isActive || index === outgoingIndex) && (
                  <svg
                    viewBox="0 0 24 24"
                    fill="none"
                    shapeRendering="geometricPrecision"
                    style={{
                      width: iconPx,
                      height: iconPx,
                      opacity: isActive ? 1 : 0,
                      transform: isActive ? 'translateY(-2px) scale(1.06)' : 'translateY(5px) scale(0.82)',
                      transition: reducedMotion
                        ? 'none'
                        : 'opacity 360ms cubic-bezier(0.22, 1, 0.36, 1), transform 560ms cubic-bezier(0.22, 1.18, 0.36, 1)',
                    }}
                    className="absolute inset-0 block"
                  >
                    {renderActiveClayIcon(tab.id, isActive)}
                  </svg>
                )}

                {/* Optional Numeric Badge */}
                {showBadges && tab.badgeCount !== undefined && tab.badgeCount > 0 && (
                  <span
                    style={{
                      backgroundColor: isActive ? palette.swatch : isDark ? '#3A3A3C' : '#E5E5EA',
                      color: isActive ? '#FFFFFF' : isDark ? '#E5E5EA' : '#475569',
                    }}
                    className={`absolute -top-1 -right-2 min-w-[16px] h-[16px] px-1 rounded-full flex items-center justify-center font-semibold tabular-nums leading-none transition-colors ${
                      isCompact ? 'text-[8px] -right-1.5' : 'text-[9px]'
                    }`}
                  >
                    {tab.badgeCount > 99 ? '99+' : tab.badgeCount}
                  </span>
                )}
              </span>

              {/* Optional Subtle Apple HIG Label */}
              {showLabels && (
                <span
                  style={{
                    color: isActive
                      ? isDark
                        ? palette.labelDark
                        : palette.labelLight
                      : isDark
                      ? '#64748B'
                      : '#94A3B8',
                  }}
                  className={`mt-1 font-medium leading-none tracking-tight whitespace-nowrap transition-colors ${
                    isCompact ? 'text-[8.5px]' : 'text-[10.5px]'
                  }`}
                >
                  {tab.label}
                </span>
              )}
            </button>
          );
        })}
      </div>
    </nav>
  );
}
