'use client';

import React, { useEffect, useMemo, useRef } from 'react';
import {
  BG_01_PARAMS,
  RIBBON_INITIAL_WAVE_CLOCK,
  buildRibbonFieldCssGradient,
  buildRibbonGrainSvgUrl,
  parseRibbonHex,
  renderRibbonFieldToContext,
  type RibbonColorSpec,
  type RibbonStop,
} from '@/lib/studio/ribbonFieldEngine';

export interface Bg01RibbonFieldProps {
  colors?: RibbonColorSpec[];
  angle?: number;
  centerX?: number;
  centerY?: number;
  softness?: number;
  wave?: number;
  grain?: number;
  animated?: boolean;
  speed?: number;
  motionAmount?: number;
  motionReverse?: boolean;
  seed?: number;
  backdrop?: string;
  className?: string;
  children?: React.ReactNode;
}

/**
 * Recreates the "BG_01" Ribbon Field gradient from 21st.dev.
 * Uses an unquantised requestAnimationFrame loop with zero-snap start at ph=0:
 * - angle sway: angle + sin(spin * 0.6) * 28 * amt
 * - wave clock: 20.75 + ph * 1.2
 * - cross-axis sine bend: (wave / 100) * 0.35 * sin(cross * 2.4 * 2π + clock)
 */
export function Bg01RibbonField({
  colors = BG_01_PARAMS.colors,
  angle = BG_01_PARAMS.angle,
  centerX = BG_01_PARAMS.centerX,
  centerY = BG_01_PARAMS.centerY,
  softness = BG_01_PARAMS.softness,
  wave = BG_01_PARAMS.wave,
  grain = BG_01_PARAMS.grain,
  animated = BG_01_PARAMS.animated,
  speed = BG_01_PARAMS.speed,
  motionAmount = BG_01_PARAMS.motionAmount,
  motionReverse = BG_01_PARAMS.motionReverse,
  seed = BG_01_PARAMS.seed,
  backdrop = BG_01_PARAMS.backdrop,
  className = '',
  children,
}: Bg01RibbonFieldProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const scratchRef = useRef<HTMLCanvasElement | null>(null);

  const stops: RibbonStop[] = useMemo(
    () =>
      colors.map((c) => {
        const [r, g, b] = parseRibbonHex(c.hex);
        return { r, g, b, a: 1, pos: c.pos, name: c.name, id: c.id };
      }),
    [colors]
  );

  const fallbackCss = useMemo(
    () => buildRibbonFieldCssGradient(stops, angle, softness),
    [stops, angle, softness]
  );

  const grainSvgUrl = useMemo(() => buildRibbonGrainSvgUrl(grain), [grain]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    if (!scratchRef.current && typeof document !== 'undefined') {
      scratchRef.current = document.createElement('canvas');
    }

    let rafId = 0;
    let startMs: number | null = null;
    let lastPaintMs = 0;

    const paint = (elapsedSec: number) => {
      const w = Math.max(1, Math.round(canvas.clientWidth || 640));
      const h = Math.max(1, Math.round(canvas.clientHeight || 400));
      if (canvas.width !== w || canvas.height !== h) {
        canvas.width = w;
        canvas.height = h;
      }
      renderRibbonFieldToContext(ctx, w, h, {
        stops,
        angle,
        centerX,
        centerY,
        softness,
        wave,
        elapsedSec,
        speed,
        motionAmount,
        motionReverse,
        baseWaveClock: RIBBON_INITIAL_WAVE_CLOCK,
        grain: 0, // Crisp SVG fractalNoise overlay sits above canvas for zero scaling blur
        seed,
        backdrop,
        scratchCanvas: scratchRef.current,
        maxRenderDim: 560,
      });
    };

    paint(0);

    if (animated && (wave > 0 || motionAmount > 0)) {
      const tick = (now: number) => {
        if (startMs === null) startMs = now;
        if (now - lastPaintMs >= 24) {
          lastPaintMs = now;
          const elapsedSec = (now - startMs) / 1000;
          paint(elapsedSec);
        }
        rafId = window.requestAnimationFrame(tick);
      };
      rafId = window.requestAnimationFrame(tick);
    }

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, [
    stops,
    angle,
    centerX,
    centerY,
    softness,
    wave,
    animated,
    speed,
    motionAmount,
    motionReverse,
    seed,
    backdrop,
  ]);

  return (
    <div
      data-testid="bg-01-ribbon-field"
      className={`relative overflow-hidden ${className}`}
      style={{
        backgroundColor: backdrop,
        backgroundImage: fallbackCss,
      }}
    >
      <canvas
        ref={canvasRef}
        aria-hidden="true"
        className="absolute inset-0 w-full h-full block pointer-events-none"
      />
      {grain > 0 && (
        <div
          aria-hidden="true"
          className="absolute inset-0 pointer-events-none"
          style={{
            backgroundImage: grainSvgUrl,
            backgroundSize: '120px 120px',
            mixBlendMode: 'overlay',
          }}
        />
      )}
      {children && <div className="relative z-10 w-full h-full">{children}</div>}
    </div>
  );
}

export default Bg01RibbonField;
