'use client';

import React from 'react';
import {
  Badge,
  Bar,
  Button,
  Count,
  Field,
  Kbd,
  Phone,
  Row,
  Segmented,
  Stage,
  Text,
  Toggle,
  Window,
  type Point,
  type Script,
} from '@/components/stageshow/kit';
import type { HoverGuideDemoKind } from '@/lib/studio/hoverGuideTour';

interface HoverGuideStageshowProps {
  kind: HoverGuideDemoKind;
  toolId: string;
  isDark: boolean;
}

const STAGE_W = 328;
const STAGE_H = 164;

/* -------------------------------------------------------------------------- */
/* 1. SELECT & 4-CORNER RADIUS DRAG ('select')                                */
/* -------------------------------------------------------------------------- */

interface SelectScene {
  selected: boolean;
  radius: number;
}
const SELECT_INIT: SelectScene = { selected: false, radius: 8 };
const SELECT_REST: Point = { x: 268, y: 128 };

const selectScript: Script<SelectScene> = async (a) => {
  await a.wait(280);
  await a.click('sel-card');
  await a.set({ selected: true });
  await a.wait(240);
  await a.move('corner-handle');
  await a.drag(
    { x: 118, y: 86 },
    (_at, _from, t) => {
      a.put({ radius: Math.round(8 + t * 18) });
    },
    { duration: 480 }
  );
  await a.wait(850);
  await a.set(SELECT_INIT);
  await a.move(SELECT_REST, { duration: 320 });
  await a.wait(220);
};

function SelectStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<SelectScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={SELECT_INIT}
      poster={{ selected: true, radius: 26 }}
      script={selectScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: SELECT_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Canvas · Select"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Badge tone={s.selected ? 'accent' : 'neutral'} dot={s.selected}>
                <Count value={s.radius} format={(n) => `R ${Math.round(n)}px`} />
              </Badge>
              <Kbd keys={['V']} />
            </div>
          }
        >
          <div
            style={{
              position: 'relative',
              height: '100%',
              padding: '14px 16px',
              display: 'flex',
              alignItems: 'center',
              gap: 14,
            }}
          >
            {/* Focal Selectable Card */}
            <div
              data-target="sel-card"
              data-cursor="hand"
              style={{
                position: 'relative',
                width: 172,
                height: 96,
                borderRadius: s.radius,
                padding: '12px 14px',
                background: isDark ? 'rgba(10,132,255,0.16)' : 'rgba(0,122,255,0.10)',
                border: s.selected ? '1.8px solid #007AFF' : '1px solid var(--ss-line)',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
                transition: 'border-color 180ms ease, background 180ms ease',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                <Text style={{ fontSize: 11, fontWeight: 600 }}>
                  Hero Card
                </Text>
                <Bar w={24} h={5} tone={2} />
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 5 }}>
                <Bar w={112} h={6} tone={3} />
                <Bar w={78} h={5} tone={2} />
              </div>

              {/* 4-Corner Radius Handle */}
              <span
                data-target="corner-handle"
                data-cursor="hand"
                style={{
                  position: 'absolute',
                  left: 10,
                  top: 10,
                  width: 9,
                  height: 9,
                  borderRadius: 99,
                  background: '#FFFFFF',
                  border: '2px solid #007AFF',
                  opacity: s.selected ? 1 : 0,
                  transform: s.selected ? 'scale(1)' : 'scale(0.6)',
                  transition: 'opacity 160ms ease, transform 160ms ease',
                }}
              />
            </div>

            {/* Quiet Inspector Readout */}
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 8 }}>
              <Bar w={68} h={5} tone={2} />
              <Bar w={88} h={7} tone={3} />
              <Bar w={54} h={5} tone={2} />
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 2. HAND PAN & VIEWPORT ZOOM ('pan')                                        */
/* -------------------------------------------------------------------------- */

interface PanScene {
  offsetX: number;
  zoom: number;
}
const PAN_INIT: PanScene = { offsetX: 0, zoom: 75 };
const PAN_REST: Point = { x: 224, y: 98 };

const panScript: Script<PanScene> = async (a) => {
  await a.wait(260);
  await a.key('space');
  await a.drag(
    { x: 118, y: 92 },
    (_at, _from, t) => {
      a.put({ offsetX: Math.round(-56 * t) });
    },
    { duration: 540 }
  );
  await a.wait(240);
  await a.click('zoom-fit-pill');
  await a.set({ offsetX: -24, zoom: 100 });
  await a.wait(820);
  await a.set(PAN_INIT);
  await a.move(PAN_REST, { duration: 300 });
  await a.wait(200);
};

function PanStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<PanScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={PAN_INIT}
      poster={{ offsetX: -36, zoom: 100 }}
      script={panScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: PAN_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Infinite Canvas"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant={s.zoom === 100 ? 'primary' : 'secondary'}
              data-target="zoom-fit-pill"
            >
              <Count value={s.zoom} format={(n) => `${Math.round(n)}%`} />
            </Button>
          }
        >
          <div
            style={{
              position: 'relative',
              height: '100%',
              overflow: 'hidden',
              padding: '12px 16px',
            }}
          >
            <div
              style={{
                display: 'flex',
                gap: 14,
                transform: `translate3d(${s.offsetX}px, 0, 0)`,
              }}
            >
              {['Home', 'Detail', 'Profile'].map((name, idx) => (
                <div
                  key={name}
                  style={{
                    width: 112,
                    height: 118,
                    flexShrink: 0,
                    borderRadius: 12,
                    padding: 10,
                    background: isDark ? '#1E1E22' : '#FFFFFF',
                    border: idx === 1 ? '1.5px solid #007AFF' : '1px solid var(--ss-line)',
                    display: 'flex',
                    flexDirection: 'column',
                    gap: 7,
                  }}
                >
                  <Text style={{ fontSize: 10, fontWeight: 600 }} tone={idx === 1 ? 4 : 3}>
                    {name}
                  </Text>
                  <Bar w={72} h={6} tone={3} />
                  <Bar w={84} h={28} tone={1} />
                  <Bar w={56} h={5} tone={2} />
                </div>
              ))}
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 3. VECTOR PEN & NODE PATHS ('vector')                                      */
/* -------------------------------------------------------------------------- */

interface VectorScene {
  pts: number;
  closed: boolean;
}
const VECTOR_INIT: VectorScene = { pts: 1, closed: false };
const VECTOR_REST: Point = { x: 68, y: 118 };

const vectorScript: Script<VectorScene> = async (a) => {
  await a.wait(240);
  await a.click('v-pt-2');
  await a.set({ pts: 2 });
  await a.wait(220);
  await a.click('v-pt-3');
  await a.set({ pts: 3 });
  await a.wait(220);
  await a.click('v-pt-1');
  await a.set({ pts: 3, closed: true });
  await a.wait(860);
  await a.set(VECTOR_INIT);
  await a.move(VECTOR_REST, { duration: 300 });
  await a.wait(200);
};

function VectorStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<VectorScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={VECTOR_INIT}
      poster={{ pts: 3, closed: true }}
      script={vectorScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: VECTOR_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Vector Pen"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Badge tone={s.closed ? 'accent' : 'neutral'} dot={s.closed}>
                {s.closed ? 'Closed Path' : `${s.pts} Anchors`}
              </Badge>
              <Kbd keys={['B']} />
            </div>
          }
        >
          <div style={{ position: 'relative', width: '100%', height: 126 }}>
            <svg viewBox="0 0 310 126" style={{ width: '100%', height: '100%', display: 'block' }}>
              {s.pts >= 2 && (
                <line x1="62" y1="94" x2="154" y2="30" stroke="#007AFF" strokeWidth="2.2" />
              )}
              {s.pts >= 3 && (
                <line x1="154" y1="30" x2="246" y2="92" stroke="#007AFF" strokeWidth="2.2" />
              )}
              {s.closed && (
                <polygon
                  points="62,94 154,30 246,92"
                  fill="rgba(0,122,255,0.16)"
                  stroke="#007AFF"
                  strokeWidth="2.2"
                />
              )}
              {s.pts >= 2 && (
                <g stroke="#0A84FF" strokeWidth="1.2" opacity="0.75">
                  <line x1="114" y1="30" x2="194" y2="30" />
                  <circle cx="114" cy="30" r="2.8" fill="#FFFFFF" />
                  <circle cx="194" cy="30" r="2.8" fill="#FFFFFF" />
                </g>
              )}
            </svg>

            {/* 3 Vector Anchor Points */}
            {[
              { id: 'v-pt-1', left: 62, top: 94, active: true },
              { id: 'v-pt-2', left: 154, top: 30, active: s.pts >= 2 },
              { id: 'v-pt-3', left: 246, top: 92, active: s.pts >= 3 },
            ].map((pt) => (
              <span
                key={pt.id}
                data-target={pt.id}
                data-cursor="crosshair"
                style={{
                  position: 'absolute',
                  left: pt.left - 6,
                  top: pt.top - 6,
                  width: 12,
                  height: 12,
                  borderRadius: 99,
                  background: pt.active ? '#007AFF' : '#FFFFFF',
                  border: '2.2px solid #007AFF',
                  transition: 'background 150ms ease, transform 150ms ease',
                }}
              />
            ))}
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 4. SHAPE, TEXT & GLASS BLUR ('shape')                                      */
/* -------------------------------------------------------------------------- */

interface ShapeScene {
  inserted: boolean;
  glass: boolean;
}
const SHAPE_INIT: ShapeScene = { inserted: false, glass: false };
const SHAPE_REST: Point = { x: 242, y: 24 };

const shapeScript: Script<ShapeScene> = async (a) => {
  await a.wait(250);
  await a.click('add-layer-btn');
  await a.set({ inserted: true });
  await a.wait(320);
  await a.click('glass-switch');
  await a.set({ glass: true });
  await a.wait(880);
  await a.set(SHAPE_INIT);
  await a.move(SHAPE_REST, { duration: 300 });
  await a.wait(200);
};

function ShapeStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<ShapeScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={SHAPE_INIT}
      poster={{ inserted: true, glass: true }}
      script={shapeScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: SHAPE_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Insert Layer"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant={s.inserted ? 'primary' : 'secondary'}
              data-target="add-layer-btn"
            >
              {s.inserted ? 'Added ✓' : '+ Add Layer'}
            </Button>
          }
        >
          <div style={{ padding: '12px 14px', display: 'flex', alignItems: 'center', gap: 12 }}>
            {/* Artboard Preview Slot */}
            <div
              style={{
                width: 158,
                height: 98,
                borderRadius: 14,
                padding: 12,
                background: s.glass
                  ? 'linear-gradient(135deg, rgba(0,122,255,0.28), rgba(88,86,214,0.28))'
                  : isDark
                  ? 'rgba(255,255,255,0.05)'
                  : 'rgba(0,0,0,0.03)',
                border: s.inserted ? '1.6px solid #007AFF' : '1px dashed var(--ss-line)',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
                opacity: s.inserted ? 1 : 0.55,
                transform: s.inserted ? 'scale(1)' : 'scale(0.95)',
                transition: 'all 240ms cubic-bezier(0.22, 1, 0.36, 1)',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                <Text style={{ fontSize: 11, fontWeight: 600 }}>
                  Glass Card
                </Text>
                <Badge tone={s.glass ? 'accent' : 'neutral'}>
                  {s.glass ? '24px' : 'Solid'}
                </Badge>
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 5 }}>
                <Bar w={104} h={6} tone={3} />
                <Bar w={72} h={5} tone={2} />
              </div>
            </div>

            {/* Frosted Glass Toggle Row */}
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                <Text style={{ fontSize: 11, fontWeight: 500 }}>
                  Glass Blur
                </Text>
                <Toggle on={s.glass} data-target="glass-switch" data-cursor="hand" />
              </div>
              <Bar w={92} h={5} tone={2} />
              <Bar w={68} h={5} tone={1} />
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 5. AUTO-ALIGN, SMART PACK & 16PX REDLINES ('align')                        */
/* -------------------------------------------------------------------------- */

interface AlignScene {
  packed: boolean;
}
const ALIGN_INIT: AlignScene = { packed: false };
const ALIGN_REST: Point = { x: 248, y: 24 };

const alignScript: Script<AlignScene> = async (a) => {
  await a.wait(300);
  await a.click('tidy-row-btn');
  await a.set({ packed: true });
  await a.wait(1050);
  await a.set(ALIGN_INIT);
  await a.move(ALIGN_REST, { duration: 300 });
  await a.wait(220);
};

function AlignStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<AlignScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={ALIGN_INIT}
      poster={{ packed: true }}
      script={alignScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: ALIGN_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Auto-Layout"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant={s.packed ? 'primary' : 'secondary'}
              data-target="tidy-row-btn"
            >
              {s.packed ? 'Packed 16px' : 'Tidy Row'}
            </Button>
          }
        >
          <div style={{ position: 'relative', height: 120, padding: '16px' }}>
            {/* Magenta Alignment Centerline */}
            <div
              style={{
                position: 'absolute',
                left: 14,
                right: 28,
                top: 62,
                height: 1,
                background: '#FF2D55',
                opacity: s.packed ? 0.85 : 0,
                transition: 'opacity 220ms ease',
              }}
            />

            {[0, 1, 2].map((i) => {
              const scatteredTop = i === 0 ? 14 : i === 1 ? 42 : 10;
              const scatteredLeft = i === 0 ? 16 : i === 1 ? 114 : 204;
              const packedLeft = 18 + i * 94;
              return (
                <div
                  key={i}
                  style={{
                    position: 'absolute',
                    left: s.packed ? packedLeft : scatteredLeft,
                    top: s.packed ? 24 : scatteredTop,
                    width: 78,
                    height: 76,
                    borderRadius: 11,
                    padding: 9,
                    background: isDark ? 'rgba(10,132,255,0.16)' : 'rgba(0,122,255,0.10)',
                    border: '1.5px solid #007AFF',
                    display: 'flex',
                    flexDirection: 'column',
                    justifyContent: 'space-between',
                    transition: 'all 380ms cubic-bezier(0.22, 1, 0.36, 1)',
                  }}
                >
                  <Bar w={26} h={6} tone={3} />
                  <Bar w={48} h={5} tone={2} />
                </div>
              );
            })}
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 6. SHAPE & LAYER MASKING ('mask')                                          */
/* -------------------------------------------------------------------------- */

interface MaskScene {
  masked: boolean;
}
const MASK_INIT: MaskScene = { masked: false };
const MASK_REST: Point = { x: 244, y: 24 };

const maskScript: Script<MaskScene> = async (a) => {
  await a.wait(280);
  await a.click('mask-clip-btn');
  await a.set({ masked: true });
  await a.wait(1000);
  await a.set(MASK_INIT);
  await a.move(MASK_REST, { duration: 300 });
  await a.wait(220);
};

function MaskStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<MaskScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={MASK_INIT}
      poster={{ masked: true }}
      script={maskScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: MASK_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Clip Mask"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant={s.masked ? 'primary' : 'secondary'}
              data-target="mask-clip-btn"
            >
              {s.masked ? 'Clipped ✓' : 'Mask ⌘M'}
            </Button>
          }
        >
          <div
            style={{
              height: 120,
              padding: '12px 16px',
              display: 'flex',
              alignItems: 'center',
              gap: 16,
            }}
          >
            <div
              style={{
                width: s.masked ? 84 : 138,
                height: 84,
                borderRadius: s.masked ? 999 : 12,
                background: 'linear-gradient(135deg, #38BDF8 0%, #6366F1 52%, #A855F7 100%)',
                border: '2px solid #007AFF',
                transition: 'all 420ms cubic-bezier(0.22, 1, 0.36, 1)',
              }}
            />
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 8 }}>
              <Badge tone={s.masked ? 'accent' : 'neutral'} dot={s.masked}>
                {s.masked ? 'Circle Mask' : 'Raw Photo'}
              </Badge>
              <Bar w={92} h={6} tone={3} />
              <Bar w={64} h={5} tone={2} />
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 7. CHROMA 7-ENGINE GRADIENT STUDIO ('chroma')                              */
/* -------------------------------------------------------------------------- */

interface ChromaScene {
  engine: number;
  applied: boolean;
}
const CHROMA_INIT: ChromaScene = { engine: 0, applied: false };
const CHROMA_REST: Point = { x: 146, y: 56 };

const chromaScript: Script<ChromaScene> = async (a) => {
  await a.wait(260);
  await a.click('eng-aurora');
  await a.set({ engine: 1 });
  await a.wait(320);
  await a.click('apply-shader-btn');
  await a.set({ applied: true });
  await a.wait(900);
  await a.set(CHROMA_INIT);
  await a.move(CHROMA_REST, { duration: 300 });
  await a.wait(200);
};

function ChromaStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<ChromaScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={CHROMA_INIT}
      poster={{ engine: 1, applied: true }}
      script={chromaScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: CHROMA_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Chroma Studio"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant={s.applied ? 'primary' : 'secondary'}
              data-target="apply-shader-btn"
            >
              {s.applied ? 'Applied ✓' : 'Apply Fill'}
            </Button>
          }
        >
          <div style={{ padding: '10px 14px', display: 'flex', flexDirection: 'column', gap: 10 }}>
            <Segmented
              items={['Ribbon', 'Aurora', 'Mesh']}
              value={s.engine}
              targets={['eng-ribbon', 'eng-aurora', 'eng-mesh']}
              cursor="hand"
            />
            <div
              style={{
                height: 68,
                borderRadius: 12,
                padding: '10px 12px',
                background:
                  s.engine === 0
                    ? 'linear-gradient(32deg, #FFFFFF 0%, #5667FF 36%, #78B8F9 68%, #4D2FF9 100%)'
                    : 'linear-gradient(125deg, #0B1220 0%, #10B981 38%, #38BDF8 68%, #6366F1 100%)',
                display: 'flex',
                alignItems: 'flex-end',
                justifyContent: 'space-between',
                transition: 'background 360ms ease',
              }}
            >
              <Badge tone="neutral">{s.engine === 0 ? 'BG_01 Ribbon' : 'Borealis Wave'}</Badge>
              <Kbd keys={['⇧', 'C']} />
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 8. DESIGN TOKENS & WCAG CONTRAST AUDIT ('tokens')                          */
/* -------------------------------------------------------------------------- */

interface TokensScene {
  fixed: boolean;
  ratio: number;
}
const TOKENS_INIT: TokensScene = { fixed: false, ratio: 3 };
const TOKENS_REST: Point = { x: 242, y: 24 };

const tokensScript: Script<TokensScene> = async (a) => {
  await a.wait(280);
  await a.click('fix-contrast-btn');
  await a.set({ fixed: true, ratio: 9 });
  await a.wait(980);
  await a.set(TOKENS_INIT);
  await a.move(TOKENS_REST, { duration: 300 });
  await a.wait(220);
};

function TokensStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<TokensScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={TOKENS_INIT}
      poster={{ fixed: true, ratio: 9 }}
      script={tokensScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: TOKENS_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="HIG Tokens"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant={s.fixed ? 'primary' : 'secondary'}
              data-target="fix-contrast-btn"
            >
              {s.fixed ? 'AAA Fixed ✓' : 'Auto-Fix'}
            </Button>
          }
        >
          <div style={{ padding: '12px 14px', display: 'flex', flexDirection: 'column', gap: 10 }}>
            <Row
              pad={8}
              selected={s.fixed}
              lead={
                <span
                  style={{
                    width: 24,
                    height: 24,
                    borderRadius: 7,
                    background: '#007AFF',
                    display: 'block',
                  }}
                />
              }
              title={<Text style={{ fontWeight: 600 }}>Headline Label</Text>}
              subtitle={<Bar w={84} h={5} tone={2} />}
              meta={
                <Badge tone={s.fixed ? 'success' : 'warning'} dot>
                  <Count value={s.ratio} format={(n) => `${Math.round(n)}.4:1`} />
                </Badge>
              }
            />
            <div style={{ display: 'flex', alignItems: 'center', gap: 6, paddingLeft: 6 }}>
              {['#007AFF', '#5856D6', '#34C759', '#FF9500', '#FF2D55'].map((hex) => (
                <span
                  key={hex}
                  style={{
                    width: 16,
                    height: 16,
                    borderRadius: 5,
                    background: hex,
                  }}
                />
              ))}
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 9. ARTBOARD LAYOUT GRID & IOS SAFE AREAS ('grid')                          */
/* -------------------------------------------------------------------------- */

interface GridScene {
  gridOn: boolean;
  preset: number;
}
const GRID_INIT: GridScene = { gridOn: false, preset: 0 };
const GRID_REST: Point = { x: 256, y: 54 };

const gridScript: Script<GridScene> = async (a) => {
  await a.wait(260);
  await a.click('toggle-grid-switch');
  await a.set({ gridOn: true });
  await a.wait(320);
  await a.click('grid-seg-1');
  await a.set({ preset: 1 });
  await a.wait(880);
  await a.set(GRID_INIT);
  await a.move(GRID_REST, { duration: 300 });
  await a.wait(200);
};

function GridStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<GridScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={GRID_INIT}
      poster={{ gridOn: true, preset: 0 }}
      script={gridScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: GRID_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
          {/* Cropped iPhone Frame on Left */}
          <Phone
            width={142}
            frame="bezel"
            dark={isDark}
            style={{
              position: 'absolute',
              left: 14,
              top: 10,
            }}
          >
            <div style={{ position: 'relative', width: '100%', height: '100%', padding: '68px 20px 24px' }}>
              {/* 4-Column Overlay Bands */}
              {s.gridOn && (
                <div
                  style={{
                    position: 'absolute',
                    inset: '62px 18px 34px 18px',
                    display: 'grid',
                    gridTemplateColumns: s.preset === 0 ? 'repeat(4, 1fr)' : 'repeat(2, 1fr)',
                    gap: 10,
                    pointerEvents: 'none',
                  }}
                >
                  {(s.preset === 0 ? [0, 1, 2, 3] : [0, 1]).map((col) => (
                    <div
                      key={col}
                      style={{
                        height: '100%',
                        background: 'rgba(10,132,255,0.22)',
                        borderLeft: '1.5px solid rgba(10,132,255,0.55)',
                        borderRight: '1.5px solid rgba(10,132,255,0.55)',
                      }}
                    />
                  ))}
                </div>
              )}
              <Bar w={220} h={18} tone={3} />
              <div style={{ height: 16 }} />
              <Bar w={320} h={110} tone={2} />
            </div>
          </Phone>

          {/* Inspector Control Satellite on Right */}
          <div
            style={{
              position: 'absolute',
              left: 170,
              top: 18,
              width: 146,
              borderRadius: 14,
              padding: 12,
              background: isDark ? '#1E1E22' : '#FFFFFF',
              border: '1px solid var(--ss-line)',
              display: 'flex',
              flexDirection: 'column',
              gap: 10,
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
              <Text style={{ fontSize: 11, fontWeight: 600 }}>
                Layout Grid
              </Text>
              <Toggle on={s.gridOn} data-target="toggle-grid-switch" data-cursor="hand" />
            </div>
            <Segmented
              items={['4-Col', 'Safe']}
              value={s.preset}
              targets={['grid-seg-0', 'grid-seg-1']}
              cursor="hand"
            />
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
              <Badge tone={s.gridOn ? 'accent' : 'neutral'}>59pt Top</Badge>
              <Kbd keys={['⇧', 'L']} />
            </div>
          </div>
        </div>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 10. INFINITE CANVAS NAVIGATOR MINIMAP ('minimap')                          */
/* -------------------------------------------------------------------------- */

interface MinimapScene {
  activeScreen: number;
  reticleX: number;
}
const MINIMAP_INIT: MinimapScene = { activeScreen: 0, reticleX: 16 };
const MINIMAP_REST: Point = { x: 84, y: 86 };

const minimapScript: Script<MinimapScene> = async (a) => {
  await a.wait(260);
  await a.move('reticle-box');
  await a.drag(
    { x: 158, y: 86 },
    (_at, _from, t) => {
      a.put({
        reticleX: Math.round(16 + t * 76),
        activeScreen: t > 0.55 ? 1 : 0,
      });
    },
    { duration: 520 }
  );
  await a.wait(850);
  await a.set(MINIMAP_INIT);
  await a.move(MINIMAP_REST, { duration: 300 });
  await a.wait(200);
};

function MinimapStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<MinimapScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={MINIMAP_INIT}
      poster={{ activeScreen: 1, reticleX: 92 }}
      script={minimapScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: MINIMAP_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Navigator"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Badge tone="accent">{s.activeScreen === 0 ? 'Home' : 'Detail'}</Badge>
              <Kbd keys={['⇧', 'M']} />
            </div>
          }
        >
          <div style={{ padding: '12px 14px', display: 'flex', alignItems: 'center', gap: 14 }}>
            {/* Minimap Radar Box */}
            <div
              style={{
                position: 'relative',
                width: 178,
                height: 92,
                borderRadius: 12,
                background: isDark ? '#141417' : '#F1F3F9',
                border: '1px solid var(--ss-line)',
                overflow: 'hidden',
              }}
            >
              {/* Two Mini Artboards */}
              <div
                style={{
                  position: 'absolute',
                  left: 26,
                  top: 14,
                  width: 44,
                  height: 64,
                  borderRadius: 5,
                  background: isDark ? '#26262B' : '#FFFFFF',
                  border: '1px solid var(--ss-line)',
                }}
              />
              <div
                style={{
                  position: 'absolute',
                  left: 102,
                  top: 14,
                  width: 44,
                  height: 64,
                  borderRadius: 5,
                  background: isDark ? '#26262B' : '#FFFFFF',
                  border: '1px solid var(--ss-line)',
                }}
              />
              {/* Draggable Viewport Reticle */}
              <div
                data-target="reticle-box"
                data-cursor="hand"
                style={{
                  position: 'absolute',
                  left: s.reticleX,
                  top: 10,
                  width: 66,
                  height: 72,
                  borderRadius: 7,
                  background: 'rgba(0,122,255,0.16)',
                  border: '1.8px solid #007AFF',
                }}
              />
            </div>

            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 8 }}>
              <Bar w={76} h={6} tone={3} />
              <Bar w={58} h={5} tone={2} />
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 11. VERSION CHECKPOINTS & UNDO HISTORY ('history')                         */
/* -------------------------------------------------------------------------- */

interface HistoryScene {
  restored: boolean;
}
const HISTORY_INIT: HistoryScene = { restored: false };
const HISTORY_REST: Point = { x: 256, y: 74 };

const historyScript: Script<HistoryScene> = async (a) => {
  await a.wait(280);
  await a.click('restore-v2-btn');
  await a.set({ restored: true });
  await a.wait(960);
  await a.set(HISTORY_INIT);
  await a.move(HISTORY_REST, { duration: 300 });
  await a.wait(220);
};

function HistoryStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<HistoryScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={HISTORY_INIT}
      poster={{ restored: true }}
      script={historyScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: HISTORY_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Checkpoints"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={<Kbd keys={['⇧', 'S']} />}
        >
          <div style={{ padding: '10px 12px', display: 'flex', flexDirection: 'column', gap: 6 }}>
            <Row
              pad={8}
              selected={s.restored}
              title={<Text style={{ fontWeight: 600 }}>v2.0 Glass Hero</Text>}
              subtitle={<Bar w={92} h={5} tone={2} />}
            >
              <Button
                size="small"
                variant={s.restored ? 'primary' : 'secondary'}
                data-target="restore-v2-btn"
              >
                {s.restored ? 'Active ✓' : 'Restore'}
              </Button>
            </Row>
            <Row
              pad={8}
              selected={!s.restored}
              title={<Text style={{ fontWeight: 500 }}>v1.0 Base Frame</Text>}
              meta={<Badge tone="neutral">2m ago</Badge>}
            />
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 12. MULTI-FORMAT ASSET EXPORT ('export')                                   */
/* -------------------------------------------------------------------------- */

interface ExportScene {
  fmt: number;
  done: boolean;
}
const EXPORT_INIT: ExportScene = { fmt: 0, done: false };
const EXPORT_REST: Point = { x: 238, y: 56 };

const exportScript: Script<ExportScene> = async (a) => {
  await a.wait(250);
  await a.click('exp-oscln');
  await a.set({ fmt: 2 });
  await a.wait(280);
  await a.click('export-now-btn');
  await a.set({ done: true });
  await a.wait(900);
  await a.set(EXPORT_INIT);
  await a.move(EXPORT_REST, { duration: 300 });
  await a.wait(200);
};

function ExportStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<ExportScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={EXPORT_INIT}
      poster={{ fmt: 2, done: true }}
      script={exportScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: EXPORT_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Export Asset"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant="primary"
              data-target="export-now-btn"
            >
              {s.done ? 'Saved ✓' : 'Export'}
            </Button>
          }
        >
          <div style={{ padding: '12px 14px', display: 'flex', flexDirection: 'column', gap: 12 }}>
            <Segmented
              items={['PNG 2x', 'SVG', '.oscln']}
              value={s.fmt}
              targets={['exp-png', 'exp-svg', 'exp-oscln']}
              cursor="hand"
            />
            <Row
              pad={8}
              selected={s.done}
              title={<Text style={{ fontWeight: 600 }}>Focus Studio</Text>}
              meta={
                <Badge tone={s.done ? 'success' : 'accent'} dot={s.done}>
                  {s.fmt === 2 ? 'Bundle' : 'Retina'}
                </Badge>
              }
            />
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 13. PROTOTYPE LINK & LIVE IPHONE PLAYER ('proto')                          */
/* -------------------------------------------------------------------------- */

interface ProtoScene {
  linked: boolean;
  playing: boolean;
}
const PROTO_INIT: ProtoScene = { linked: false, playing: false };
const PROTO_REST: Point = { x: 108, y: 92 };

const protoScript: Script<ProtoScene> = async (a) => {
  await a.wait(250);
  await a.click('wire-hotspot');
  await a.set({ linked: true });
  await a.wait(320);
  await a.click('play-flow-btn');
  await a.set({ playing: true });
  await a.wait(920);
  await a.set(PROTO_INIT);
  await a.move(PROTO_REST, { duration: 300 });
  await a.wait(200);
};

function ProtoStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<ProtoScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={PROTO_INIT}
      poster={{ linked: true, playing: true }}
      script={protoScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: PROTO_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Prototype Flow"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={
            <Button
              size="small"
              variant={s.playing ? 'primary' : 'secondary'}
              data-target="play-flow-btn"
            >
              {s.playing ? 'Live ⌘P' : 'Play'}
            </Button>
          }
        >
          <div
            style={{
              position: 'relative',
              height: 120,
              padding: '14px 16px',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
            }}
          >
            {/* Origin Screen Frame */}
            <div
              style={{
                position: 'relative',
                width: 104,
                height: 86,
                borderRadius: 11,
                padding: 10,
                background: isDark ? '#1E1E22' : '#FFFFFF',
                border: '1px solid var(--ss-line)',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
              }}
            >
              <Bar w={52} h={6} tone={3} />
              <div
                data-target="wire-hotspot"
                data-cursor="hand"
                style={{
                  height: 22,
                  borderRadius: 6,
                  background: '#007AFF',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <span style={{ fontSize: 9.5, fontWeight: 600, color: '#FFFFFF' }}>
                  Continue →
                </span>
              </div>
            </div>

            {/* Animated Prototype Flow Noodle */}
            <svg
              viewBox="0 0 74 40"
              style={{
                width: 74,
                height: 40,
                opacity: s.linked ? 1 : 0.25,
                transition: 'opacity 240ms ease',
              }}
            >
              <path
                d="M 2 24 C 28 24, 44 14, 70 14"
                fill="none"
                stroke="#007AFF"
                strokeWidth="2.2"
                strokeDasharray={s.linked ? 'none' : '4 3'}
              />
              <circle cx="70" cy="14" r="3.5" fill="#007AFF" />
            </svg>

            {/* Destination Screen Frame */}
            <div
              style={{
                width: 104,
                height: 86,
                borderRadius: 11,
                padding: 10,
                background: s.playing
                  ? isDark
                    ? 'rgba(10,132,255,0.22)'
                    : 'rgba(0,122,255,0.12)'
                  : isDark
                  ? '#1E1E22'
                  : '#FFFFFF',
                border: s.linked ? '1.6px solid #007AFF' : '1px solid var(--ss-line)',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
                transition: 'all 260ms ease',
              }}
            >
              <Badge tone={s.playing ? 'accent' : 'neutral'}>
                {s.playing ? 'Active' : 'Target'}
              </Badge>
              <Bar w={68} h={6} tone={3} />
            </div>
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* 14. COMMAND PALETTE & SHORTCUTS ('command')                                */
/* -------------------------------------------------------------------------- */

interface CommandScene {
  query: string;
  picked: boolean;
}
const COMMAND_INIT: CommandScene = { query: '', picked: false };
const COMMAND_REST: Point = { x: 244, y: 98 };

const commandScript: Script<CommandScene> = async (a) => {
  await a.wait(220);
  await a.key('cmd+k');
  await a.type('query', 'chroma', { interval: 42 });
  await a.wait(220);
  await a.click('cmd-hit-row');
  await a.set({ picked: true });
  await a.wait(840);
  await a.set(COMMAND_INIT);
  await a.move(COMMAND_REST, { duration: 280 });
  await a.wait(200);
};

function CommandStage({ isDark }: { isDark: boolean }) {
  return (
    <Stage<CommandScene>
      fill
      width={STAGE_W}
      height={STAGE_H}
      initial={COMMAND_INIT}
      poster={{ query: 'chroma', picked: true }}
      script={commandScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      cursor={{ at: COMMAND_REST, style: 'real', ripple: true }}
    >
      {(s) => (
        <Window
          title="Command Palette"
          chrome="hairline"
          style={{
            position: 'absolute',
            left: 10,
            top: 8,
            width: 334,
            height: 176,
          }}
          toolbar={<Kbd keys={['⌘', 'K']} />}
        >
          <div style={{ padding: '10px 12px', display: 'flex', flexDirection: 'column', gap: 8 }}>
            <Field
              value={s.query}
              placeholder="Search tools & actions…"
              focused={!s.picked}
            />
            <Row
              pad={8}
              selected={s.picked || s.query.length >= 3}
              data-target="cmd-hit-row"
              data-cursor="hand"
              title={<Text style={{ fontWeight: 600 }}>Open Chroma Studio</Text>}
              meta={<Kbd keys={['⇧', 'C']} />}
            />
          </div>
        </Window>
      )}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* MAIN DISPATCHER                                                            */
/* -------------------------------------------------------------------------- */

export default function HoverGuideStageshow({
  kind,
  toolId,
  isDark,
}: HoverGuideStageshowProps) {
  return (
    <div
      key={`stageshow-${toolId}-${kind}`}
      data-testid="hover-guide-stageshow"
      data-stageshow-kind={kind}
      className="relative w-full h-[164px] rounded-xl overflow-hidden border border-black/10 dark:border-white/12 bg-[#F2F4F8] dark:bg-[#151518]"
    >
      {kind === 'select' && <SelectStage isDark={isDark} />}
      {kind === 'pan' && <PanStage isDark={isDark} />}
      {kind === 'vector' && <VectorStage isDark={isDark} />}
      {kind === 'shape' && <ShapeStage isDark={isDark} />}
      {kind === 'align' && <AlignStage isDark={isDark} />}
      {kind === 'mask' && <MaskStage isDark={isDark} />}
      {kind === 'chroma' && <ChromaStage isDark={isDark} />}
      {kind === 'tokens' && <TokensStage isDark={isDark} />}
      {kind === 'grid' && <GridStage isDark={isDark} />}
      {kind === 'minimap' && <MinimapStage isDark={isDark} />}
      {kind === 'history' && <HistoryStage isDark={isDark} />}
      {kind === 'export' && <ExportStage isDark={isDark} />}
      {kind === 'proto' && <ProtoStage isDark={isDark} />}
      {kind === 'command' && <CommandStage isDark={isDark} />}
    </div>
  );
}
