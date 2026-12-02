'use client';

import React, { useCallback, useState } from 'react';
import { RotateCcw } from 'lucide-react';
import {
  Stage,
  Window,
  Phone,
  Bar,
  Text,
  Button,
  Badge,
  Count,
  Popover,
  Menu,
  Segmented,
  Toast,
  Kbd,
  type Script,
} from '@/components/stageshow/kit';
import type { TutorialDemoId } from '@/lib/studio/guideData';

interface DemoCommonProps {
  isDark: boolean;
  caption?: string;
}

function DemoFrame({
  children,
  caption,
  onReplay,
}: {
  children: React.ReactNode;
  caption?: string;
  onReplay: () => void;
}) {
  return (
    <div className="w-full">
      <div className="relative rounded-2xl overflow-hidden border border-[#D2D2D7]/80 dark:border-[#38383A] bg-[#F2F2F7] dark:bg-[#111113] shadow-[0_8px_28px_rgba(0,0,0,0.06)] dark:shadow-[0_12px_32px_rgba(0,0,0,0.35)]">
        {children}
        <button
          type="button"
          onClick={onReplay}
          aria-label="Replay animation"
          title="Replay demo"
          className="absolute bottom-2.5 right-2.5 z-20 h-7 px-2.5 rounded-lg bg-white/86 dark:bg-[#1C1C1E]/86 backdrop-blur-md border border-black/10 dark:border-white/12 text-[11px] font-medium text-[#1D1D1F] dark:text-[#F5F5F7] hover:bg-white dark:hover:bg-[#2C2C2E] flex items-center gap-1.5 transition-colors shadow-xs"
        >
          <RotateCcw className="w-3 h-3" />
          <span>Replay</span>
        </button>
      </div>
      {caption && (
        <p className="mt-2.5 text-[12px] text-[#86868B] dark:text-[#98989D] leading-relaxed">
          {caption}
        </p>
      )}
    </div>
  );
}

/* -------------------------------------------------------------------------- */
/* DEMO 1: Tools, 4-Corner Radius Handles & Real Frosted Glass Blur           */
/* -------------------------------------------------------------------------- */

interface ToolsBlurState {
  tool: 'move' | 'hand';
  radius: number;
  blur: number;
  selected: boolean;
}

const TOOLS_BLUR_INITIAL: ToolsBlurState = {
  tool: 'move',
  radius: 12,
  blur: 0,
  selected: true,
};

const toolsBlurScript: Script<ToolsBlurState> = async (a) => {
  await a.wait(650);
  // Drag top-right corner radius point inward to round all 4 corners
  await a.move({ at: 'corner-handle', x: 0.5, y: 0.5 });
  await a.drag(
    { at: 'corner-target', x: 0.5, y: 0.5 },
    (_at, _from, t) => {
      a.put({ radius: Math.round(12 + t * 20) });
    },
    { duration: 750, cursor: 'preserve' }
  );
  await a.wait(500);

  // Slide the Blur control from 0px to 20px for frosted macOS translucency
  await a.move({ at: 'blur-knob', x: 0.5, y: 0.5 });
  await a.drag(
    { at: 'blur-track-end', x: 0.9, y: 0.5 },
    (_at, _from, t) => {
      a.put({ blur: Math.round(t * 20) });
    },
    { duration: 700, cursor: 'preserve' }
  );
  await a.wait(1400);

  // Switch briefly to Hand tool to show smooth tool switching, then click Reset for a clean loop seam
  await a.click({ at: 'tool-hand', x: 0.65, y: 0.55 });
  await a.set({ tool: 'hand' });
  await a.wait(550);

  await a.click({ at: 'reset-style', x: 0.72, y: 0.55 });
  await a.set({ tool: 'move', radius: 12, blur: 0 });
  await a.move({ x: 520, y: 290 });
  await a.wait(550);
};

export function ToolsAndBlurDemo({ isDark, caption }: DemoCommonProps) {
  const [run, setRun] = useState(0);
  const handleReplay = useCallback(() => setRun((n) => n + 1), []);

  return (
    <DemoFrame
      caption={caption}
      onReplay={handleReplay}
    >
      <Stage<ToolsBlurState>
        key={run}
        fill
        width={640}
        height={360}
        compact={{ below: 520, width: 358, height: 310 }}
        initial={TOOLS_BLUR_INITIAL}
        poster={{ tool: 'move', radius: 32, blur: 20, selected: true }}
        script={toolsBlurScript}
        theme={isDark ? 'dark' : 'light'}
        greys="cool"
        accent="#007AFF"
        ground={['#93c5fd', '#c4b5fd', '#fbcfe8']}
        cursor={{ at: { wide: { x: 520, y: 290 }, compact: { x: 290, y: 255 } }, style: 'real', ripple: true }}
      >
        {(s, _rect, layout) => {
          const compact = layout === 'compact';
          const blurPct = (s.blur / 20) * 100;
          return (
            <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
              {/* Pinned bottom-bleed NexGen Studio window so all toolbar buttons & inspector readouts stay 100% legible */}
              <Window
                title="NexGen Studio"
                style={{
                  position: 'absolute',
                  left: compact ? 12 : 24,
                  top: compact ? 14 : 22,
                  width: compact ? 334 : 592,
                  height: compact ? 324 : 374,
                  boxShadow: 'var(--ss-shadow-hero)',
                }}
                toolbar={
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Button
                      size="small"
                      variant={s.tool === 'move' ? 'primary' : 'secondary'}
                      data-target="tool-move"
                      data-cursor="hand"
                    >
                      Move
                    </Button>
                    <Button
                      size="small"
                      variant={s.tool === 'hand' ? 'primary' : 'secondary'}
                      data-target="tool-hand"
                      data-cursor="hand"
                    >
                      Hand
                    </Button>
                  </div>
                }
              >
                <div
                  style={{
                    display: 'grid',
                    gridTemplateColumns: compact ? '1fr 142px' : '116px 1fr 186px',
                    height: '100%',
                  }}
                >
                  {/* Quiet left layer column (hidden on compact) */}
                  {!compact && (
                    <div
                      style={{
                        borderRight: '1px solid var(--ss-line)',
                        padding: 12,
                        display: 'flex',
                        flexDirection: 'column',
                        gap: 10,
                        background: 'var(--ss-canvas)',
                      }}
                    >
                      <Bar w={52} h={6} tone={4} />
                      <div style={{ display: 'flex', flexDirection: 'column', gap: 8, marginTop: 4 }}>
                        <div
                          style={{
                            padding: '6px 8px',
                            borderRadius: 6,
                            background: 'var(--ss-accent-soft)',
                            display: 'flex',
                            alignItems: 'center',
                            gap: 6,
                          }}
                        >
                          <span style={{ width: 6, height: 6, borderRadius: 2, background: 'var(--ss-accent)' }} />
                          <Text style={{ fontSize: 11, fontWeight: 600, color: 'var(--ss-accent-text)' }}>
                            Glass Card
                          </Text>
                        </div>
                        <div style={{ padding: '4px 8px' }}><Bar w={68} h={6} tone={2} /></div>
                        <div style={{ padding: '4px 8px' }}><Bar w={56} h={6} tone={2} /></div>
                        <div style={{ padding: '4px 8px' }}><Bar w={72} h={6} tone={1} /></div>
                      </div>
                    </div>
                  )}

                  {/* Center Artboard Canvas */}
                  <div
                    style={{
                      position: 'relative',
                      background: isDark
                        ? 'radial-gradient(circle at 38% 36%, rgba(10,132,255,0.28), transparent 55%), radial-gradient(circle at 66% 62%, rgba(191,90,242,0.26), transparent 52%), #141416'
                        : 'radial-gradient(circle at 38% 36%, rgba(0,122,255,0.22), transparent 55%), radial-gradient(circle at 66% 62%, rgba(175,82,222,0.22), transparent 52%), #f3f4f8',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      overflow: 'hidden',
                    }}
                  >
                    {/* Crisp geometric badge behind glass card so real blur is unmistakably visible */}
                    <div
                      style={{
                        position: 'absolute',
                        width: 96,
                        height: 96,
                        borderRadius: 999,
                        background: 'linear-gradient(135deg, #007AFF, #AF52DE)',
                        transform: 'translate(-44px, -28px)',
                        opacity: 0.85,
                      }}
                    />
                    <div
                      style={{
                        position: 'absolute',
                        width: 72,
                        height: 72,
                        borderRadius: 20,
                        background: 'linear-gradient(135deg, #FF9500, #FF2D55)',
                        transform: 'translate(54px, 34px) rotate(14deg)',
                        opacity: 0.8,
                      }}
                    />

                    {/* Selected Glass Card with 4 interactive corner radius dots */}
                    <div
                      style={{
                        position: 'relative',
                        width: compact ? 164 : 210,
                        height: compact ? 124 : 144,
                        borderRadius: s.radius,
                        background: isDark ? 'rgba(36, 36, 40, 0.56)' : 'rgba(255, 255, 255, 0.62)',
                        backdropFilter: `blur(${s.blur}px) saturate(1.6)`,
                        WebkitBackdropFilter: `blur(${s.blur}px) saturate(1.6)`,
                        border: '1.5px solid #007AFF',
                        boxShadow: '0 12px 28px rgba(0,0,0,0.14)',
                        padding: 18,
                        display: 'flex',
                        flexDirection: 'column',
                        justifyContent: 'space-between',
                      }}
                    >
                      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                        <Text style={{ fontSize: 13, fontWeight: 600, color: 'var(--ss-text-strong)' }}>
                          Hero Card
                        </Text>
                        <Badge tone="accent">
                          <Count value={s.radius} format={(n) => `${Math.round(n)}px`} />
                        </Badge>
                      </div>
                      <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                        <Bar w={108} h={6} tone={3} />
                        <Bar w={76} h={6} tone={2} />
                      </div>

                      {/* 4 Corner Radius Drag Dots */}
                      {[
                        { key: 'tl', top: 10, left: 10 },
                        { key: 'tr', top: 10, right: 10 },
                        { key: 'bl', bottom: 10, left: 10 },
                        { key: 'br', bottom: 10, right: 10 },
                      ].map((dot) => (
                        <span
                          key={dot.key}
                          data-target={dot.key === 'tr' ? 'corner-handle' : undefined}
                          data-cursor={dot.key === 'tr' ? 'resize-nesw' : undefined}
                          style={{
                            position: 'absolute',
                            ...dot,
                            width: 10,
                            height: 10,
                            borderRadius: 999,
                            background: '#ffffff',
                            border: '2px solid #007AFF',
                            boxShadow: '0 1px 4px rgba(0,0,0,0.2)',
                          }}
                        />
                      ))}

                      {/* Invisible drag destination inside the top-right corner */}
                      <span
                        data-target="corner-target"
                        style={{
                          position: 'absolute',
                          top: 32,
                          right: 32,
                          width: 10,
                          height: 10,
                          pointerEvents: 'none',
                        }}
                      />
                    </div>
                  </div>

                  {/* Right Inspector Panel */}
                  <div
                    style={{
                      borderLeft: '1px solid var(--ss-line)',
                      background: 'var(--ss-surface)',
                      padding: compact ? 10 : 14,
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 14,
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                      <Text style={{ fontSize: 11, fontWeight: 600, color: 'var(--ss-text-strong)' }}>
                        Radius
                      </Text>
                      <span style={{ fontSize: 11, fontFamily: 'var(--ss-mono)', color: 'var(--ss-text)' }}>
                        <Count value={s.radius} format={(n) => `${Math.round(n)}px`} />
                      </span>
                    </div>

                    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                        <Text style={{ fontSize: 11, fontWeight: 600, color: 'var(--ss-text-strong)' }}>
                          Glass Blur
                        </Text>
                        <span style={{ fontSize: 11, fontFamily: 'var(--ss-mono)', color: 'var(--ss-accent-text)' }}>
                          <Count value={s.blur} format={(n) => `${Math.round(n)}px`} />
                        </span>
                      </div>
                      {/* macOS Precision Slider */}
                      <div
                        data-target="blur-track-end"
                        style={{
                          position: 'relative',
                          height: 16,
                          display: 'flex',
                          alignItems: 'center',
                        }}
                      >
                        <div
                          style={{
                            width: '100%',
                            height: 4,
                            borderRadius: 999,
                            background: 'var(--ss-ink-2)',
                            overflow: 'hidden',
                          }}
                        >
                          <div
                            style={{
                              width: `${blurPct}%`,
                              height: '100%',
                              background: 'var(--ss-accent)',
                            }}
                          />
                        </div>
                        <span
                          data-target="blur-knob"
                          data-cursor="hand"
                          style={{
                            position: 'absolute',
                            left: `calc(${blurPct}% - 7px)`,
                            width: 14,
                            height: 14,
                            borderRadius: 999,
                            background: '#ffffff',
                            border: '0.5px solid rgba(0,0,0,0.18)',
                            boxShadow: '0 2px 6px rgba(0,0,0,0.2)',
                          }}
                        />
                      </div>
                    </div>

                    <div style={{ display: 'flex', flexDirection: 'column', gap: 6, marginTop: 4 }}>
                      <Bar w="80%" h={6} tone={2} />
                      <Bar w="56%" h={6} tone={1} />
                    </div>

                    <div style={{ marginTop: 'auto', paddingBottom: 18 }}>
                      <Button
                        size="small"
                        variant="secondary"
                        data-target="reset-style"
                        data-cursor="hand"
                      >
                        Reset
                      </Button>
                    </div>
                  </div>
                </div>
              </Window>
            </div>
          );
        }}
      </Stage>
    </DemoFrame>
  );
}

/* -------------------------------------------------------------------------- */
/* DEMO 2: Chroma Gradient & Shader Studio + Insert to Canvas                 */
/* -------------------------------------------------------------------------- */

interface ChromaDemoState {
  preset: 'oceanic' | 'siri' | 'sunset';
  inserted: boolean;
}

const CHROMA_DEMO_INITIAL: ChromaDemoState = {
  preset: 'oceanic',
  inserted: false,
};

const CHROMA_BACKGROUNDS: Record<ChromaDemoState['preset'], string> = {
  oceanic:
    'radial-gradient(circle at 22% 28%, #38bdf8 0%, transparent 55%), radial-gradient(circle at 80% 72%, #2563eb 0%, transparent 58%), linear-gradient(135deg, #0ea5e9 0%, #1d4ed8 100%)',
  siri:
    'radial-gradient(circle at 24% 25%, #38bdf8 0%, transparent 52%), radial-gradient(circle at 78% 28%, #c084fc 0%, transparent 54%), radial-gradient(circle at 52% 84%, #fb7185 0%, transparent 58%), linear-gradient(135deg, #1e1b4b 0%, #312e81 100%)',
  sunset:
    'radial-gradient(circle at 24% 30%, #fb923c 0%, transparent 55%), radial-gradient(circle at 76% 74%, #ec4899 0%, transparent 58%), linear-gradient(135deg, #f97316 0%, #be185d 100%)',
};

const chromaDemoScript: Script<ChromaDemoState> = async (a) => {
  await a.wait(700);
  await a.click({ at: 'preset-siri', x: 0.72, y: 0.55 });
  await a.set({ preset: 'siri' });
  await a.wait(650);

  await a.click({ at: 'insert-layer', x: 0.78, y: 0.55 });
  await a.set({ inserted: true });
  await a.wait(1500);

  await a.click({ at: 'preset-oceanic', x: 0.72, y: 0.55 });
  await a.set({ preset: 'oceanic', inserted: false });
  await a.move({ x: 520, y: 295 });
  await a.wait(600);
};

export function ChromaGradientDemo({ isDark, caption }: DemoCommonProps) {
  const [run, setRun] = useState(0);
  const handleReplay = useCallback(() => setRun((n) => n + 1), []);

  return (
    <DemoFrame caption={caption} onReplay={handleReplay}>
      <Stage<ChromaDemoState>
        key={run}
        fill
        width={640}
        height={360}
        compact={{ below: 520, width: 358, height: 310 }}
        initial={CHROMA_DEMO_INITIAL}
        poster={{ preset: 'siri', inserted: true }}
        script={chromaDemoScript}
        theme={isDark ? 'dark' : 'light'}
        greys="cool"
        accent="#007AFF"
        ground={['#818cf8', '#f472b6', '#60a5fa']}
        cursor={{ at: { wide: { x: 520, y: 295 }, compact: { x: 290, y: 255 } }, style: 'real', ripple: true }}
      >
        {(s, _rect, layout) => {
          const compact = layout === 'compact';
          return (
            <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
              <Window
                title="Chroma Studio"
                style={{
                  position: 'absolute',
                  left: compact ? 12 : 24,
                  top: compact ? 14 : 22,
                  width: compact ? 334 : 592,
                  height: compact ? 324 : 374,
                  boxShadow: 'var(--ss-shadow-hero)',
                }}
                toolbar={
                  <Button
                    size="small"
                    variant="primary"
                    data-target="insert-layer"
                    data-cursor="hand"
                  >
                    Insert Layer
                  </Button>
                }
              >
                <div
                  style={{
                    display: 'grid',
                    gridTemplateColumns: compact ? '132px 1fr' : '188px 1fr',
                    height: '100%',
                  }}
                >
                  {/* Left Presets & Engine Controls */}
                  <div
                    style={{
                      borderRight: '1px solid var(--ss-line)',
                      padding: compact ? 10 : 14,
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 10,
                      background: 'var(--ss-surface)',
                    }}
                  >
                    <Text style={{ fontSize: 11, fontWeight: 600, color: 'var(--ss-text-strong)' }}>
                      Apple Presets
                    </Text>

                    {(
                      [
                        { id: 'oceanic' as const, label: 'Oceanic', swatch: 'linear-gradient(135deg,#38bdf8,#1d4ed8)' },
                        { id: 'siri' as const, label: 'Siri Glass', swatch: 'linear-gradient(135deg,#38bdf8,#c084fc,#fb7185)' },
                        { id: 'sunset' as const, label: 'Sunset', swatch: 'linear-gradient(135deg,#fb923c,#ec4899)' },
                      ]
                    ).map((item) => {
                      const active = s.preset === item.id;
                      return (
                        <div
                          key={item.id}
                          data-target={`preset-${item.id}`}
                          data-cursor="hand"
                          style={{
                            display: 'flex',
                            alignItems: 'center',
                            gap: 8,
                            padding: '7px 8px',
                            borderRadius: 8,
                            border: active ? '1.5px solid var(--ss-accent)' : '1px solid var(--ss-line)',
                            background: active ? 'var(--ss-accent-soft)' : 'transparent',
                            transition: 'background 0.2s ease, border-color 0.2s ease',
                          }}
                        >
                          <span
                            style={{
                              width: 18,
                              height: 18,
                              borderRadius: 6,
                              background: item.swatch,
                              flex: 'none',
                            }}
                          />
                          <Text
                            style={{
                              fontSize: 11,
                              fontWeight: active ? 600 : 500,
                              color: active ? 'var(--ss-accent-text)' : 'var(--ss-text-strong)',
                            }}
                          >
                            {item.label}
                          </Text>
                        </div>
                      );
                    })}

                    <div style={{ marginTop: 6, display: 'flex', flexDirection: 'column', gap: 6 }}>
                      <Bar w="70%" h={6} tone={2} />
                      <Bar w="52%" h={6} tone={1} />
                    </div>
                  </div>

                  {/* Right Live Shader Canvas */}
                  <div
                    style={{
                      position: 'relative',
                      padding: compact ? 14 : 22,
                      background: 'var(--ss-canvas)',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 12,
                    }}
                  >
                    <div
                      style={{
                        position: 'relative',
                        width: compact ? 196 : 340,
                        height: compact ? 176 : 210,
                        borderRadius: 18,
                        background: CHROMA_BACKGROUNDS[s.preset],
                        boxShadow: '0 16px 36px rgba(0,0,0,0.18)',
                        transition: 'background 0.45s ease',
                        overflow: 'hidden',
                        display: 'flex',
                        alignItems: 'flex-end',
                        padding: 16,
                      }}
                    >
                      <div
                        style={{
                          padding: '6px 10px',
                          borderRadius: 10,
                          background: 'rgba(255,255,255,0.2)',
                          backdropFilter: 'blur(12px)',
                          color: '#ffffff',
                          fontSize: 11,
                          fontWeight: 600,
                        }}
                      >
                        Mesh · AAA 9.2:1
                      </div>
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                      <Bar w={92} h={6} tone={3} />
                      <Bar w={56} h={6} tone={2} />
                    </div>
                  </div>
                </div>
              </Window>

              <Toast
                show={s.inserted}
                style={{ position: 'absolute', left: compact ? 86 : 230, bottom: 18, zIndex: 10 }}
              >
                Inserted onto Frame
              </Toast>
            </div>
          );
        }}
      </Stage>
    </DemoFrame>
  );
}

/* -------------------------------------------------------------------------- */
/* DEMO 3: Auto-Align, Shape Masking & Live iPhone Prototype Device Pair      */
/* -------------------------------------------------------------------------- */

interface AlignProtoState {
  aligned: boolean;
  masked: boolean;
  screen: 'cart' | 'done';
}

const ALIGN_PROTO_INITIAL: AlignProtoState = {
  aligned: false,
  masked: false,
  screen: 'cart',
};

const alignProtoScript: Script<AlignProtoState> = async (a) => {
  await a.wait(650);
  await a.click({ at: 'btn-align', x: 0.72, y: 0.55 });
  await a.set({ aligned: true });
  await a.wait(650);

  await a.click({ at: 'btn-mask', x: 0.72, y: 0.55 });
  await a.set({ masked: true });
  await a.wait(650);

  await a.click({ at: 'btn-play', x: 0.75, y: 0.55 });
  await a.set({ screen: 'done' });
  await a.wait(1600);

  await a.click({ at: 'btn-reset-flow', x: 0.72, y: 0.55 });
  await a.set({ aligned: false, masked: false, screen: 'cart' });
  await a.move({ x: 350, y: 300 });
  await a.wait(550);
};

export function AlignMaskProtoDemo({ isDark, caption }: DemoCommonProps) {
  const [run, setRun] = useState(0);
  const handleReplay = useCallback(() => setRun((n) => n + 1), []);

  return (
    <DemoFrame caption={caption} onReplay={handleReplay}>
      <Stage<AlignProtoState>
        key={run}
        fill
        width={640}
        height={360}
        compact={{ below: 520, width: 358, height: 320 }}
        initial={ALIGN_PROTO_INITIAL}
        poster={{ aligned: true, masked: true, screen: 'done' }}
        script={alignProtoScript}
        theme={isDark ? 'dark' : 'light'}
        greys="cool"
        accent="#007AFF"
        ground={['#93c5fd', '#a7f3d0', '#ddd6fe']}
        cursor={{ at: { wide: { x: 350, y: 300 }, compact: { x: 260, y: 265 } }, style: 'real', ripple: true }}
      >
        {(s, _rect, layout) => {
          const compact = layout === 'compact';
          return (
            <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
              {/* Desktop Studio Window on left, cropped at bottom */}
              <Window
                title="Flow Canvas"
                style={{
                  position: 'absolute',
                  left: compact ? 12 : 24,
                  top: compact ? 16 : 24,
                  width: compact ? 336 : 454,
                  height: compact ? 324 : 368,
                  boxShadow: 'var(--ss-shadow-hero)',
                }}
                toolbar={
                  <div style={{ display: 'flex', alignItems: 'center', gap: 5 }}>
                    <Button
                      size="small"
                      variant={s.aligned ? 'primary' : 'secondary'}
                      data-target="btn-align"
                      data-cursor="hand"
                    >
                      Align
                    </Button>
                    <Button
                      size="small"
                      variant={s.masked ? 'primary' : 'secondary'}
                      data-target="btn-mask"
                      data-cursor="hand"
                    >
                      Mask
                    </Button>
                    <Button
                      size="small"
                      variant={s.screen === 'done' ? 'primary' : 'secondary'}
                      data-target="btn-play"
                      data-cursor="hand"
                    >
                      Play
                    </Button>
                  </div>
                }
              >
                <div
                  style={{
                    position: 'relative',
                    height: '100%',
                    padding: 20,
                    background: 'var(--ss-canvas)',
                    display: 'flex',
                    flexDirection: 'column',
                    gap: 14,
                  }}
                >
                  {/* Layer 1: Avatar Mask Target */}
                  <div
                    style={{
                      width: 60,
                      height: 60,
                      borderRadius: s.masked ? 999 : 12,
                      background: 'linear-gradient(135deg, #007AFF, #5856D6)',
                      transform: `translateX(${s.aligned ? (compact ? 116 : 154) : 18}px)`,
                      transition: 'transform 0.45s cubic-bezier(0.22,1,0.36,1), border-radius 0.4s ease',
                      boxShadow: '0 6px 16px rgba(0,122,255,0.28)',
                    }}
                  />

                  {/* Layer 2: Card Row */}
                  <div
                    style={{
                      width: compact ? 180 : 210,
                      height: 44,
                      borderRadius: 12,
                      background: 'var(--ss-surface)',
                      border: '1px solid var(--ss-line)',
                      padding: '0 12px',
                      display: 'flex',
                      alignItems: 'center',
                      gap: 10,
                      transform: `translateX(${s.aligned ? (compact ? 56 : 79) : 112}px)`,
                      transition: 'transform 0.45s cubic-bezier(0.22,1,0.36,1)',
                    }}
                  >
                    <Bar w={84} h={7} tone={4} />
                    <Bar w={40} h={6} tone={2} />
                  </div>

                  {/* Layer 3: CTA Pill */}
                  <div
                    style={{
                      width: 124,
                      height: 34,
                      borderRadius: 10,
                      background: 'var(--ss-accent)',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      transform: `translateX(${s.aligned ? (compact ? 84 : 122) : 44}px)`,
                      transition: 'transform 0.45s cubic-bezier(0.22,1,0.36,1)',
                    }}
                  >
                    <Text style={{ fontSize: 11, fontWeight: 600, color: '#ffffff' }}>Continue</Text>
                  </div>

                  <div style={{ marginTop: 12 }}>
                    <Button
                      size="small"
                      variant="ghost"
                      data-target="btn-reset-flow"
                      data-cursor="hand"
                    >
                      Undo
                    </Button>
                  </div>
                </div>
              </Window>

              {/* Straddling iPhone Live Prototype Preview (device-pair framing on wide) */}
              {!compact && (
                <div
                  style={{
                    position: 'absolute',
                    right: 22,
                    top: 48,
                    zIndex: 4,
                    filter: 'drop-shadow(0 18px 34px rgba(0,0,0,0.22))',
                  }}
                >
                  <Phone
                    width={196}
                    frame="pro"
                    dark={isDark}
                    wallpaper={isDark ? '#1c1c1e' : '#f5f5f7'}
                  >
                    <div
                      style={{
                        padding: '28px 24px',
                        display: 'flex',
                        flexDirection: 'column',
                        alignItems: 'center',
                        gap: 20,
                        textAlign: 'center',
                      }}
                    >
                      <div
                        style={{
                          width: 96,
                          height: 96,
                          borderRadius: s.masked ? 999 : 22,
                          background:
                            s.screen === 'done'
                              ? 'linear-gradient(135deg, #34C759, #30D158)'
                              : 'linear-gradient(135deg, #007AFF, #5856D6)',
                          transition: 'border-radius 0.4s ease, background 0.35s ease',
                        }}
                      />
                      <Text style={{ fontSize: 24, fontWeight: 700, color: isDark ? '#fff' : '#1d1d1f' }}>
                        {s.screen === 'done' ? 'Flow Ready' : 'Preview'}
                      </Text>
                      <Badge tone={s.screen === 'done' ? 'success' : 'accent'}>
                        {s.screen === 'done' ? 'Screen 2' : 'Screen 1'}
                      </Badge>
                      <div style={{ width: '100%', display: 'flex', flexDirection: 'column', gap: 12, marginTop: 8 }}>
                        <Bar w="100%" h={14} tone={2} r={7} />
                        <Bar w="78%" h={12} tone={1} r={6} />
                      </div>
                    </div>
                  </Phone>
                </div>
              )}
            </div>
          );
        }}
      </Stage>
    </DemoFrame>
  );
}

/* -------------------------------------------------------------------------- */
/* DEMO 4: Command Palette (⌘K) & Native .oscln / PNG / SVG Export           */
/* -------------------------------------------------------------------------- */

interface CommandExportState {
  paletteOpen: boolean;
  exportOpen: boolean;
  formatIdx: number;
  saved: boolean;
}

const COMMAND_EXPORT_INITIAL: CommandExportState = {
  paletteOpen: false,
  exportOpen: false,
  formatIdx: 0,
  saved: false,
};

const commandExportScript: Script<CommandExportState> = async (a) => {
  await a.wait(550);
  await a.key('cmd+k');
  await a.set({ paletteOpen: true });
  await a.wait(500);

  await a.click({ at: 'cmd-export', x: 0.72, y: 0.55 });
  await a.set({ paletteOpen: false, exportOpen: true });
  await a.wait(450);

  await a.click({ at: 'fmt-oscln', x: 0.55, y: 0.55 });
  await a.set({ formatIdx: 2 });
  await a.wait(450);

  await a.click({ at: 'btn-download', x: 0.75, y: 0.55 });
  await a.set({ saved: true });
  await a.wait(1350);

  await a.key('escape');
  await a.set({ paletteOpen: false, exportOpen: false, formatIdx: 0, saved: false });
  await a.move({ x: 520, y: 280 });
  await a.wait(550);
};

export function CommandExportDemo({ isDark, caption }: DemoCommonProps) {
  const [run, setRun] = useState(0);
  const handleReplay = useCallback(() => setRun((n) => n + 1), []);

  return (
    <DemoFrame caption={caption} onReplay={handleReplay}>
      <Stage<CommandExportState>
        key={run}
        fill
        width={640}
        height={360}
        compact={{ below: 520, width: 358, height: 310 }}
        initial={COMMAND_EXPORT_INITIAL}
        poster={{ paletteOpen: false, exportOpen: true, formatIdx: 2, saved: true }}
        script={commandExportScript}
        theme={isDark ? 'dark' : 'light'}
        greys="cool"
        accent="#007AFF"
        keys="bottom-left"
        cursor={{ at: { wide: { x: 520, y: 280 }, compact: { x: 285, y: 245 } }, style: 'real', ripple: true }}
      >
        {(s, _rect, layout) => {
          const compact = layout === 'compact';
          const formatName = s.formatIdx === 0 ? 'PNG @2x' : s.formatIdx === 1 ? 'SVG Vector' : '.oscln Project';
          return (
            <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
              <Window
                title="Project Workspace"
                style={{
                  position: 'absolute',
                  left: compact ? 12 : 24,
                  top: compact ? 14 : 22,
                  width: compact ? 334 : 592,
                  height: compact ? 324 : 374,
                  boxShadow: 'var(--ss-shadow-hero)',
                }}
                toolbar={<Kbd keys={['⌘', 'K']} />}
              >
                <div
                  style={{
                    position: 'relative',
                    height: '100%',
                    padding: 20,
                    background: 'var(--ss-canvas)',
                  }}
                >
                  {/* Subtle background artboard skeleton */}
                  <div
                    style={{
                      width: compact ? 220 : 340,
                      height: 220,
                      borderRadius: 16,
                      background: 'var(--ss-surface)',
                      border: '1px solid var(--ss-line)',
                      padding: 18,
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 12,
                      opacity: s.paletteOpen || s.exportOpen ? 0.45 : 1,
                      transition: 'opacity 0.25s ease',
                    }}
                  >
                    <Bar w={110} h={10} tone={4} />
                    <Bar w="85%" h={7} tone={2} />
                    <Bar w="62%" h={7} tone={2} />
                    <div style={{ display: 'flex', gap: 10, marginTop: 12 }}>
                      <Bar w={84} h={68} tone={1} r={10} />
                      <Bar w={84} h={68} tone={1} r={10} />
                    </div>
                  </div>

                  {/* Frosted Command Palette Popover */}
                  <Popover
                    show={s.paletteOpen}
                    origin="top"
                    style={{
                      position: 'absolute',
                      left: compact ? 26 : 124,
                      top: 26,
                      width: compact ? 264 : 330,
                      padding: 8,
                    }}
                  >
                    <div
                      style={{
                        padding: '6px 8px 8px',
                        borderBottom: '1px solid var(--ss-line)',
                        marginBottom: 4,
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                      }}
                    >
                      <Text style={{ fontSize: 12, color: 'var(--ss-text)' }}>Search commands…</Text>
                      <Kbd keys={['ESC']} plain />
                    </div>
                    <Menu
                      value={0}
                      items={[
                        'Export Assets & .oscln',
                        'Open Chroma Studio',
                        'Keyboard Shortcuts',
                      ]}
                      targets={['cmd-export', 'cmd-chroma', 'cmd-keys']}
                    />
                  </Popover>

                  {/* Export Dialog Popover */}
                  <Popover
                    show={s.exportOpen}
                    origin="top"
                    style={{
                      position: 'absolute',
                      left: compact ? 24 : 136,
                      top: 30,
                      width: compact ? 268 : 316,
                      padding: 14,
                    }}
                  >
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                        <Text style={{ fontSize: 13, fontWeight: 600, color: 'var(--ss-text-strong)' }}>
                          Export Selection
                        </Text>
                        <Badge tone="accent">{formatName}</Badge>
                      </div>
                      <Segmented
                        items={['PNG', 'SVG', '.oscln']}
                        value={s.formatIdx}
                        targets={['fmt-png', 'fmt-svg', 'fmt-oscln']}
                      />
                      <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                        <Button
                          size="small"
                          variant="primary"
                          data-target="btn-download"
                          data-cursor="hand"
                        >
                          Download
                        </Button>
                      </div>
                    </div>
                  </Popover>
                </div>
              </Window>

              <Toast
                show={s.saved}
                style={{ position: 'absolute', right: 24, bottom: 18, zIndex: 10 }}
              >
                Saved design.oscln
              </Toast>
            </div>
          );
        }}
      </Stage>
    </DemoFrame>
  );
}

export function StudioTutorialDemoSwitch({
  demoId,
  isDark,
  caption,
}: {
  demoId: TutorialDemoId;
  isDark: boolean;
  caption?: string;
}) {
  if (demoId === 'chroma') return <ChromaGradientDemo isDark={isDark} caption={caption} />;
  if (demoId === 'align-mask-proto') return <AlignMaskProtoDemo isDark={isDark} caption={caption} />;
  if (demoId === 'command-export') return <CommandExportDemo isDark={isDark} caption={caption} />;
  return <ToolsAndBlurDemo isDark={isDark} caption={caption} />;
}
