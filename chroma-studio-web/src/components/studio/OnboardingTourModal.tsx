'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  Check,
  Compass,
  ExternalLink,
  GraduationCap,
  Layers,
  PenTool,
  Play,
  RotateCcw,
  SlidersHorizontal,
  Sparkles,
  X,
} from 'lucide-react';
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
  Toast,
  Kbd,
  type Script,
} from '@/components/stageshow/kit';
import {
  ONBOARDING_TOUR_STEPS,
  type OnboardingStageId,
  type OnboardingTourAction,
} from '@/lib/studio/guideData';

interface OnboardingTourModalProps {
  open: boolean;
  isDark: boolean;
  onClose: () => void;
  onAction: (action: OnboardingTourAction) => void;
  onOpenFullTutorial: () => void;
}

/* -------------------------------------------------------------------------- */
/* STAGESHOW SCENE 1: Vector Drawer & All 11 Canvas Tools                     */
/* -------------------------------------------------------------------------- */

interface VectorDrawerSceneState {
  drawerOpen: boolean;
  activeTool: 'select' | 'pan' | 'pen' | 'draw';
  nodesCount: number;
  closedPath: boolean;
}

const VECTOR_SCENE_INITIAL: VectorDrawerSceneState = {
  drawerOpen: false,
  activeTool: 'select',
  nodesCount: 1,
  closedPath: false,
};

const vectorDrawerScript: Script<VectorDrawerSceneState> = async (a) => {
  await a.wait(500);
  await a.click({ at: 'open-vector-drawer', x: 0.55, y: 0.55 });
  await a.set({ drawerOpen: true });
  await a.wait(450);

  await a.click({ at: 'pick-pen-tool', x: 0.5, y: 0.5 });
  await a.set({ activeTool: 'pen', drawerOpen: false });
  await a.wait(350);

  await a.click({ at: 'node-2', x: 0.5, y: 0.5 });
  await a.set({ nodesCount: 2 });
  await a.wait(320);

  await a.click({ at: 'node-3', x: 0.5, y: 0.5 });
  await a.set({ nodesCount: 3 });
  await a.wait(320);

  await a.click({ at: 'node-close', x: 0.5, y: 0.5 });
  await a.set({ nodesCount: 4, closedPath: true });
  await a.wait(1250);

  await a.click({ at: 'tool-move-reset', x: 0.5, y: 0.5 });
  await a.set(VECTOR_SCENE_INITIAL);
  await a.move({ x: 515, y: 275 });
  await a.wait(450);
};

function VectorDrawerStage({ isDark, run }: { isDark: boolean; run: number }) {
  return (
    <Stage<VectorDrawerSceneState>
      key={`vec-${run}`}
      fill
      width={620}
      height={320}
      compact={{ below: 520, width: 350, height: 280 }}
      initial={VECTOR_SCENE_INITIAL}
      poster={{ drawerOpen: false, activeTool: 'pen', nodesCount: 4, closedPath: true }}
      script={vectorDrawerScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      ground={['#93c5fd', '#a5b4fc', '#e9d5ff']}
      cursor={{ at: { wide: { x: 515, y: 275 }, compact: { x: 280, y: 235 } }, style: 'real', ripple: true }}
    >
      {(s, _rect, layout) => {
        const compact = layout === 'compact';
        return (
          <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
            <Window
              title="NexGen Vector Workspace"
              style={{
                position: 'absolute',
                left: compact ? 10 : 20,
                top: compact ? 12 : 18,
                width: compact ? 330 : 580,
                height: compact ? 290 : 330,
                boxShadow: 'var(--ss-shadow-hero)',
              }}
              toolbar={
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <Button
                    size="small"
                    variant={s.activeTool === 'select' ? 'primary' : 'secondary'}
                    data-target="tool-move-reset"
                  >
                    Move
                  </Button>
                  <Button
                    size="small"
                    variant={s.activeTool === 'pen' || s.drawerOpen ? 'primary' : 'secondary'}
                    data-target="open-vector-drawer"
                  >
                    Vector Drawer ▾
                  </Button>
                  {!compact && <Kbd keys={['B']} />}
                </div>
              }
            >
              <div
                style={{
                  position: 'relative',
                  height: '100%',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  background: isDark ? '#131316' : '#F6F7FA',
                }}
              >
                {/* Vector Path Canvas Card */}
                <div
                  style={{
                    position: 'relative',
                    width: compact ? 250 : 340,
                    height: compact ? 165 : 195,
                    borderRadius: 18,
                    border: '1px solid var(--ss-line)',
                    background: isDark ? 'rgba(28,28,30,0.85)' : '#FFFFFF',
                    boxShadow: '0 10px 26px rgba(0,122,255,0.08)',
                    overflow: 'hidden',
                  }}
                >
                  <svg
                    viewBox="0 0 320 180"
                    style={{ width: '100%', height: '100%', display: 'block' }}
                  >
                    {s.nodesCount >= 2 && (
                      <line
                        x1="74"
                        y1="126"
                        x2="156"
                        y2="46"
                        stroke="#007AFF"
                        strokeWidth="2.5"
                      />
                    )}
                    {s.nodesCount >= 3 && (
                      <line
                        x1="156"
                        y1="46"
                        x2="246"
                        y2="122"
                        stroke="#007AFF"
                        strokeWidth="2.5"
                      />
                    )}
                    {s.closedPath && (
                      <polygon
                        points="74,126 156,46 246,122"
                        fill="rgba(0,122,255,0.16)"
                        stroke="#007AFF"
                        strokeWidth="2.5"
                      />
                    )}
                    {/* Control Tangent Handles */}
                    {s.nodesCount >= 2 && (
                      <g stroke="#0A84FF" strokeWidth="1.2" opacity="0.7">
                        <line x1="116" y1="46" x2="196" y2="46" />
                        <circle cx="116" cy="46" r="3" fill="#FFFFFF" />
                        <circle cx="196" cy="46" r="3" fill="#FFFFFF" />
                      </g>
                    )}
                  </svg>

                  {/* Clickable Vector Anchor Nodes */}
                  <div
                    data-target="node-close"
                    style={{
                      position: 'absolute',
                      left: '23%',
                      top: '70%',
                      width: 14,
                      height: 14,
                      marginLeft: -7,
                      marginTop: -7,
                      borderRadius: 99,
                      background: s.closedPath ? '#007AFF' : '#FFFFFF',
                      border: '2.5px solid #007AFF',
                      boxShadow: '0 2px 6px rgba(0,122,255,0.35)',
                    }}
                  />
                  <div
                    data-target="node-2"
                    style={{
                      position: 'absolute',
                      left: '48.5%',
                      top: '25.5%',
                      width: 14,
                      height: 14,
                      marginLeft: -7,
                      marginTop: -7,
                      borderRadius: 99,
                      background: s.nodesCount >= 2 ? '#007AFF' : 'rgba(0,122,255,0.22)',
                      border: '2.5px solid #007AFF',
                    }}
                  />
                  <div
                    data-target="node-3"
                    style={{
                      position: 'absolute',
                      left: '76.5%',
                      top: '67.5%',
                      width: 14,
                      height: 14,
                      marginLeft: -7,
                      marginTop: -7,
                      borderRadius: 99,
                      background: s.nodesCount >= 3 ? '#007AFF' : 'rgba(0,122,255,0.22)',
                      border: '2.5px solid #007AFF',
                    }}
                  />

                  <div style={{ position: 'absolute', left: 12, top: 10, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Badge tone={s.closedPath ? 'accent' : 'neutral'}>
                      {s.closedPath ? 'Closed Vector Shape' : `Anchor Points: ${s.nodesCount}`}
                    </Badge>
                  </div>
                </div>

                {/* Floating Vector Drawer Menu */}
                <Popover
                  show={s.drawerOpen}
                  style={{
                    position: 'absolute',
                    right: compact ? 14 : 26,
                    top: 12,
                    width: 185,
                    padding: 8,
                  }}
                >
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                    <div
                      data-target="pick-pen-tool"
                      style={{
                        padding: '6px 10px',
                        borderRadius: 8,
                        background: '#007AFF',
                        color: '#FFFFFF',
                        fontSize: 12,
                        fontWeight: 600,
                        display: 'flex',
                        justifyContent: 'space-between',
                      }}
                    >
                      <span>Vector Pen</span>
                      <span>B</span>
                    </div>
                    <div style={{ padding: '5px 10px', fontSize: 12, display: 'flex', justifyContent: 'space-between', opacity: 0.75 }}>
                      <span>Vector Points</span>
                      <span>A</span>
                    </div>
                    <div style={{ padding: '5px 10px', fontSize: 12, display: 'flex', justifyContent: 'space-between', opacity: 0.75 }}>
                      <span>Freehand Pencil</span>
                      <span>P</span>
                    </div>
                    <div style={{ padding: '5px 10px', fontSize: 12, display: 'flex', justifyContent: 'space-between', opacity: 0.75 }}>
                      <span>Hand Pan Tool</span>
                      <span>H</span>
                    </div>
                  </div>
                </Popover>
              </div>
            </Window>
          </div>
        );
      }}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* STAGESHOW SCENE 2: Layer Panel & UI Kit Hierarchy                          */
/* -------------------------------------------------------------------------- */

interface LayerPanelSceneState {
  tab: 'assets' | 'layers';
  selectedLayer: 'hero' | 'navbar' | 'group';
  badgeVisible: boolean;
  grouped: boolean;
}

const LAYER_SCENE_INITIAL: LayerPanelSceneState = {
  tab: 'layers',
  selectedLayer: 'hero',
  badgeVisible: true,
  grouped: false,
};

const layerPanelScript: Script<LayerPanelSceneState> = async (a) => {
  await a.wait(500);
  await a.click({ at: 'layer-row-nav', x: 0.45, y: 0.5 });
  await a.set({ selectedLayer: 'navbar' });
  await a.wait(420);

  await a.click({ at: 'toggle-eye-btn', x: 0.5, y: 0.5 });
  await a.set({ badgeVisible: false });
  await a.wait(550);

  await a.click({ at: 'toggle-eye-btn', x: 0.5, y: 0.5 });
  await a.set({ badgeVisible: true });
  await a.wait(400);

  await a.click({ at: 'group-layers-btn', x: 0.5, y: 0.5 });
  await a.set({ grouped: true, selectedLayer: 'group' });
  await a.wait(1250);

  await a.click({ at: 'layer-row-hero', x: 0.4, y: 0.5 });
  await a.set(LAYER_SCENE_INITIAL);
  await a.move({ x: 500, y: 270 });
  await a.wait(450);
};

function LayerPanelStage({ isDark, run }: { isDark: boolean; run: number }) {
  return (
    <Stage<LayerPanelSceneState>
      key={`lay-${run}`}
      fill
      width={620}
      height={320}
      compact={{ below: 520, width: 350, height: 280 }}
      initial={LAYER_SCENE_INITIAL}
      poster={{ tab: 'layers', selectedLayer: 'group', badgeVisible: true, grouped: true }}
      script={layerPanelScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      ground={['#bfdbfe', '#ddd6fe', '#fbcfe8']}
      cursor={{ at: { wide: { x: 500, y: 270 }, compact: { x: 280, y: 235 } }, style: 'real', ripple: true }}
    >
      {(s, _rect, layout) => {
        const compact = layout === 'compact';
        return (
          <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
            <Window
              title="Layer Panel & Assets Drawer"
              style={{
                position: 'absolute',
                left: compact ? 10 : 20,
                top: compact ? 12 : 18,
                width: compact ? 330 : 580,
                height: compact ? 290 : 330,
                boxShadow: 'var(--ss-shadow-hero)',
              }}
              toolbar={
                <Button
                  size="small"
                  variant={s.grouped ? 'primary' : 'secondary'}
                  data-target="group-layers-btn"
                >
                  {s.grouped ? 'Grouped (⌘G)' : 'Group Selection'}
                </Button>
              }
            >
              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: compact ? '156px 1fr' : '225px 1fr',
                  height: '100%',
                }}
              >
                {/* Left Layer Tree */}
                <div
                  style={{
                    borderRight: '1px solid var(--ss-line)',
                    padding: 12,
                    display: 'flex',
                    flexDirection: 'column',
                    gap: 7,
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 4 }}>
                    <Text style={{ fontSize: 11, fontWeight: 600, color: isDark ? '#F5F5F7' : '#1D1D1F' }}>
                      Layers (3)
                    </Text>
                    <Kbd keys={['⌘', 'G']} />
                  </div>

                  {s.grouped && (
                    <div
                      style={{
                        padding: '6px 9px',
                        borderRadius: 9,
                        background: 'rgba(0,122,255,0.14)',
                        border: '1px solid rgba(0,122,255,0.35)',
                        fontSize: 12,
                        fontWeight: 600,
                        color: '#007AFF',
                      }}
                    >
                      ▾ Header Stack Group
                    </div>
                  )}

                  <div
                    data-target="layer-row-hero"
                    style={{
                      padding: '7px 9px',
                      marginLeft: s.grouped ? 10 : 0,
                      borderRadius: 9,
                      background:
                        s.selectedLayer === 'hero' ? 'rgba(0,122,255,0.14)' : 'var(--ss-surface-muted)',
                      fontSize: 12,
                      fontWeight: 500,
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                    }}
                  >
                    <span>Glass Metric Card</span>
                    <span style={{ fontSize: 10, opacity: 0.6 }}>●</span>
                  </div>

                  <div
                    data-target="layer-row-nav"
                    style={{
                      padding: '7px 9px',
                      marginLeft: s.grouped ? 10 : 0,
                      borderRadius: 9,
                      background:
                        s.selectedLayer === 'navbar' ? 'rgba(0,122,255,0.14)' : 'var(--ss-surface-muted)',
                      fontSize: 12,
                      fontWeight: 500,
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                    }}
                  >
                    <span>Status Pill</span>
                    <button
                      type="button"
                      data-target="toggle-eye-btn"
                      style={{
                        border: 'none',
                        background: 'transparent',
                        fontSize: 11,
                        fontWeight: 600,
                        color: s.badgeVisible ? '#007AFF' : '#86868B',
                        cursor: 'pointer',
                      }}
                    >
                      {s.badgeVisible ? 'Eye' : 'Hidden'}
                    </button>
                  </div>

                  <Bar w="78%" h={7} />
                </div>

                {/* Live Artboard Preview Reflecting Layer State */}
                <div
                  style={{
                    position: 'relative',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    padding: 16,
                    background: isDark ? '#141417' : '#F4F5F8',
                  }}
                >
                  <div
                    style={{
                      width: '100%',
                      maxWidth: 270,
                      padding: 16,
                      borderRadius: 18,
                      background: isDark ? '#1C1C1E' : '#FFFFFF',
                      border:
                        s.grouped || s.selectedLayer === 'hero'
                          ? '2px solid #007AFF'
                          : '1px solid var(--ss-line)',
                      boxShadow: '0 12px 28px rgba(0,0,0,0.08)',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 10,
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                      <Text style={{ fontSize: 13, fontWeight: 600, color: isDark ? '#F5F5F7' : '#1D1D1F' }}>
                        Apple Pay Card
                      </Text>
                      {s.badgeVisible && <Badge tone="accent">Active</Badge>}
                    </div>
                    <Bar w="84%" h={8} />
                    <Bar w="56%" h={8} />
                  </div>
                </div>
              </div>
            </Window>
          </div>
        );
      }}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* STAGESHOW SCENE 3: Real Frosted Blur & 4-Corner Radius Handles             */
/* -------------------------------------------------------------------------- */

interface BlurSceneState {
  radius: number;
  blur: number;
}

const BLUR_SCENE_INITIAL: BlurSceneState = {
  radius: 10,
  blur: 2,
};

const blurSceneScript: Script<BlurSceneState> = async (a) => {
  await a.wait(500);
  await a.move({ at: 'corner-drag-pt', x: 0.5, y: 0.5 });
  await a.drag(
    { at: 'corner-drag-dest', x: 0.5, y: 0.5 },
    (_at, _from, t) => {
      a.put({ radius: Math.round(10 + t * 22) });
    },
    { duration: 700, cursor: 'preserve' }
  );
  await a.wait(400);

  await a.move({ at: 'blur-slider-knob', x: 0.5, y: 0.5 });
  await a.drag(
    { at: 'blur-slider-max', x: 0.9, y: 0.5 },
    (_at, _from, t) => {
      a.put({ blur: Math.round(2 + t * 22) });
    },
    { duration: 750, cursor: 'preserve' }
  );
  await a.wait(1250);

  await a.click({ at: 'reset-blur-btn', x: 0.5, y: 0.5 });
  await a.set(BLUR_SCENE_INITIAL);
  await a.move({ x: 510, y: 270 });
  await a.wait(450);
};

function BlurEffectsStage({ isDark, run }: { isDark: boolean; run: number }) {
  return (
    <Stage<BlurSceneState>
      key={`blur-${run}`}
      fill
      width={620}
      height={320}
      compact={{ below: 520, width: 350, height: 280 }}
      initial={BLUR_SCENE_INITIAL}
      poster={{ radius: 32, blur: 24 }}
      script={blurSceneScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      ground={['#93c5fd', '#c4b5fd', '#fbcfe8']}
      cursor={{ at: { wide: { x: 510, y: 270 }, compact: { x: 280, y: 235 } }, style: 'real', ripple: true }}
    >
      {(s, _rect, layout) => {
        const compact = layout === 'compact';
        const pct = ((s.blur - 2) / 22) * 100;
        return (
          <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
            <Window
              title="Real Backdrop Blur & Corner Radius"
              style={{
                position: 'absolute',
                left: compact ? 10 : 20,
                top: compact ? 12 : 18,
                width: compact ? 330 : 580,
                height: compact ? 290 : 330,
                boxShadow: 'var(--ss-shadow-hero)',
              }}
              toolbar={
                <Button size="small" variant="secondary" data-target="reset-blur-btn">
                  Reset Style
                </Button>
              }
            >
              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: compact ? '1fr 132px' : '1fr 196px',
                  height: '100%',
                }}
              >
                {/* Translucent Glass Card over Vibrant Spheres */}
                <div
                  style={{
                    position: 'relative',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    overflow: 'hidden',
                  }}
                >
                  <div
                    style={{
                      position: 'absolute',
                      width: 112,
                      height: 112,
                      borderRadius: 999,
                      left: '20%',
                      top: '18%',
                      background: 'linear-gradient(135deg, #007AFF, #AF52DE)',
                    }}
                  />
                  <div
                    style={{
                      position: 'absolute',
                      width: 96,
                      height: 96,
                      borderRadius: 24,
                      right: '18%',
                      bottom: '16%',
                      background: 'linear-gradient(135deg, #FF2D55, #FF9500)',
                    }}
                  />

                  <div
                    style={{
                      position: 'relative',
                      width: compact ? 168 : 230,
                      height: compact ? 124 : 148,
                      borderRadius: s.radius,
                      background: isDark ? 'rgba(34,34,38,0.52)' : 'rgba(255,255,255,0.58)',
                      backdropFilter: `blur(${s.blur}px) saturate(180%)`,
                      WebkitBackdropFilter: `blur(${s.blur}px) saturate(180%)`,
                      border: '2px solid #007AFF',
                      padding: 16,
                      display: 'flex',
                      flexDirection: 'column',
                      justifyContent: 'space-between',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <Text style={{ fontSize: 13, fontWeight: 600, color: isDark ? '#FFFFFF' : '#1D1D1F' }}>
                        macOS Glass
                      </Text>
                      <Badge tone="accent">
                        <Count value={s.radius} format={(n) => `${Math.round(n)}px`} />
                      </Badge>
                    </div>
                    <Bar w="74%" h={7} />

                    {/* 4 Corner Radius Points */}
                    <div
                      data-target="corner-drag-pt"
                      style={{
                        position: 'absolute',
                        right: 10,
                        top: 10,
                        width: 11,
                        height: 11,
                        borderRadius: 99,
                        background: '#FFFFFF',
                        border: '2.5px solid #007AFF',
                      }}
                    />
                    <div
                      data-target="corner-drag-dest"
                      style={{
                        position: 'absolute',
                        right: 26,
                        top: 26,
                        width: 6,
                        height: 6,
                        opacity: 0,
                      }}
                    />
                  </div>
                </div>

                {/* Right Blur & Radius Sliders */}
                <div
                  style={{
                    borderLeft: '1px solid var(--ss-line)',
                    padding: 14,
                    display: 'flex',
                    flexDirection: 'column',
                    gap: 14,
                  }}
                >
                  <div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
                      <Text style={{ fontSize: 11, fontWeight: 600, color: isDark ? '#F5F5F7' : '#1D1D1F' }}>
                        Corner Radius
                      </Text>
                      <span style={{ fontSize: 11, fontWeight: 600, color: isDark ? '#98989D' : '#6E6E73' }}>
                        <Count value={s.radius} format={(n) => `${Math.round(n)} px`} />
                      </span>
                    </div>
                    <Bar w="100%" h={6} />
                  </div>

                  <div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                      <Text style={{ fontSize: 11, fontWeight: 600, color: isDark ? '#F5F5F7' : '#1D1D1F' }}>
                        Glass Blur
                      </Text>
                      <span style={{ fontSize: 11, fontWeight: 600, color: '#0A84FF' }}>
                        <Count value={s.blur} format={(n) => `${Math.round(n)} px`} />
                      </span>
                    </div>
                    <div
                      data-target="blur-slider-max"
                      style={{
                        position: 'relative',
                        height: 8,
                        borderRadius: 99,
                        background: 'var(--ss-surface-muted)',
                      }}
                    >
                      <div
                        style={{
                          width: `${pct}%`,
                          height: '100%',
                          borderRadius: 99,
                          background: '#007AFF',
                        }}
                      />
                      <div
                        data-target="blur-slider-knob"
                        style={{
                          position: 'absolute',
                          left: `${pct}%`,
                          top: '50%',
                          transform: 'translate(-50%, -50%)',
                          width: 15,
                          height: 15,
                          borderRadius: 99,
                          background: '#FFFFFF',
                          border: '2px solid #007AFF',
                        }}
                      />
                    </div>
                  </div>
                </div>
              </div>
            </Window>
          </div>
        );
      }}
    </Stage>
  );
}

/* -------------------------------------------------------------------------- */
/* STAGESHOW SCENE 4: Responsive Preview Player & Multi-Format Export         */
/* -------------------------------------------------------------------------- */

interface PreviewExportSceneState {
  fitMode: 'Fit' | 'Fill';
  screen: 'home' | 'detail';
  exported: boolean;
}

const PREVIEW_SCENE_INITIAL: PreviewExportSceneState = {
  fitMode: 'Fit',
  screen: 'home',
  exported: false,
};

const previewExportScript: Script<PreviewExportSceneState> = async (a) => {
  await a.wait(500);
  await a.click({ at: 'proto-cta-btn', x: 0.5, y: 0.5 });
  await a.set({ screen: 'detail' });
  await a.wait(600);

  await a.click({ at: 'fit-fill-toggle', x: 0.5, y: 0.5 });
  await a.set({ fitMode: 'Fill' });
  await a.wait(550);

  await a.click({ at: 'export-oscln-btn', x: 0.5, y: 0.5 });
  await a.set({ exported: true });
  await a.wait(1300);

  await a.click({ at: 'fit-fill-toggle', x: 0.5, y: 0.5 });
  await a.set(PREVIEW_SCENE_INITIAL);
  await a.move({ x: 510, y: 270 });
  await a.wait(450);
};

function PreviewExportStage({ isDark, run }: { isDark: boolean; run: number }) {
  return (
    <Stage<PreviewExportSceneState>
      key={`prev-${run}`}
      fill
      width={620}
      height={320}
      compact={{ below: 520, width: 350, height: 280 }}
      initial={PREVIEW_SCENE_INITIAL}
      poster={{ fitMode: 'Fill', screen: 'detail', exported: true }}
      script={previewExportScript}
      theme={isDark ? 'dark' : 'light'}
      greys="cool"
      accent="#007AFF"
      ground={['#a5b4fc', '#93c5fd', '#c4b5fd']}
      cursor={{ at: { wide: { x: 510, y: 270 }, compact: { x: 280, y: 235 } }, style: 'real', ripple: true }}
    >
      {(s, _rect, layout) => {
        const compact = layout === 'compact';
        return (
          <div style={{ position: 'relative', width: '100%', height: '100%', overflow: 'hidden' }}>
            <Window
              title="Responsive Preview & Asset Export"
              style={{
                position: 'absolute',
                left: compact ? 10 : 20,
                top: compact ? 12 : 18,
                width: compact ? 330 : 580,
                height: compact ? 290 : 330,
                boxShadow: 'var(--ss-shadow-hero)',
              }}
              toolbar={
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <Button
                    size="small"
                    variant={s.fitMode === 'Fill' ? 'primary' : 'secondary'}
                    data-target="fit-fill-toggle"
                  >
                    Scale: {s.fitMode}
                  </Button>
                  <Button size="small" variant="primary" data-target="export-oscln-btn">
                    Export .oscln
                  </Button>
                </div>
              }
            >
              <div
                style={{
                  position: 'relative',
                  height: '100%',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: 20,
                  padding: 14,
                }}
              >
                <Phone
                  width={compact ? 175 : 210}
                  frame="pro"
                  dark={isDark}
                  wallpaper={isDark ? '#1c1c1e' : '#f5f5f7'}
                  style={{
                    transform: s.fitMode === 'Fill' ? 'scale(1.04)' : 'scale(1)',
                    transition: 'transform 220ms ease',
                  }}
                >
                  <div style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
                    <Badge tone="accent">
                      {s.screen === 'home' ? 'Screen 01 · Home' : 'Screen 02 · Checkout'}
                    </Badge>
                    <Text style={{ fontSize: 13, fontWeight: 600, color: isDark ? '#F5F5F7' : '#1D1D1F' }}>
                      {s.screen === 'home' ? 'Interactive Flow' : 'Order Confirmed'}
                    </Text>
                    <Bar w="80%" h={7} />
                    <div data-target="proto-cta-btn" style={{ marginTop: 6 }}>
                      <Button size="small" variant="primary">
                        {s.screen === 'home' ? 'Tap Hotspot →' : 'Connected ✓'}
                      </Button>
                    </div>
                  </div>
                </Phone>

                {!compact && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8, width: 190 }}>
                    <Text style={{ fontSize: 11, fontWeight: 600, color: isDark ? '#F5F5F7' : '#1D1D1F' }}>
                      Production Formats
                    </Text>
                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 6 }}>
                      <Badge tone="neutral">PNG 2x</Badge>
                      <Badge tone="neutral">SVG Vector</Badge>
                      <Badge tone="neutral">JSON Spec</Badge>
                      <Badge tone="accent">.oscln Project</Badge>
                    </div>
                  </div>
                )}

                <Toast
                  show={s.exported}
                  style={{ position: 'absolute', right: 16, bottom: 14, zIndex: 10 }}
                >
                  Exported Focus_Studio.oscln & PNG
                </Toast>
              </div>
            </Window>
          </div>
        );
      }}
    </Stage>
  );
}

export default function OnboardingTourModal({
  open,
  isDark,
  onClose,
  onAction,
  onOpenFullTutorial,
}: OnboardingTourModalProps) {
  const [stepIndex, setStepIndex] = useState(0);
  const [replayCount, setReplayCount] = useState(0);
  const [completedSteps, setCompletedSteps] = useState<number[]>([0]);

  const handleReplay = useCallback(() => {
    setReplayCount((n) => n + 1);
  }, []);

  useEffect(() => {
    if (!open) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onClose();
      } else if (e.key === 'ArrowRight') {
        setStepIndex((prev) => {
          const next = Math.min(ONBOARDING_TOUR_STEPS.length - 1, prev + 1);
          setCompletedSteps((seen) => (seen.includes(next) ? seen : [...seen, next]));
          return next;
        });
      } else if (e.key === 'ArrowLeft') {
        setStepIndex((prev) => Math.max(0, prev - 1));
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [open, onClose]);

  if (!open) return null;

  const step = ONBOARDING_TOUR_STEPS[stepIndex] ?? ONBOARDING_TOUR_STEPS[0];
  const isFirst = stepIndex === 0;
  const isLast = stepIndex === ONBOARDING_TOUR_STEPS.length - 1;

  const goToStep = (idx: number) => {
    setStepIndex(idx);
    setCompletedSteps((seen) => (seen.includes(idx) ? seen : [...seen, idx]));
  };

  const renderStageForStep = (id: OnboardingStageId) => {
    switch (id) {
      case 'vector-drawer':
        return <VectorDrawerStage isDark={isDark} run={replayCount} />;
      case 'layer-panel':
        return <LayerPanelStage isDark={isDark} run={replayCount} />;
      case 'blur-effects':
        return <BlurEffectsStage isDark={isDark} run={replayCount} />;
      case 'preview-export':
        return <PreviewExportStage isDark={isDark} run={replayCount} />;
    }
  };

  const getStepIcon = (id: OnboardingStageId) => {
    switch (id) {
      case 'vector-drawer':
        return PenTool;
      case 'layer-panel':
        return Layers;
      case 'blur-effects':
        return SlidersHorizontal;
      case 'preview-export':
        return Play;
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Workspace Onboarding Tour"
      data-testid="onboarding-tour-modal"
      className="fixed inset-0 z-[98] flex items-center justify-center p-2.5 sm:p-5 bg-black/50 dark:bg-black/70"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="w-full max-w-3xl max-h-[92dvh] flex flex-col rounded-[22px] mac-glass-window overflow-hidden shadow-2xl border border-black/10 dark:border-white/15">
        {/* Top macOS Title Bar */}
        <div className="shrink-0 px-4 sm:px-5 py-3 border-b border-black/[0.08] dark:border-white/[0.1] flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] text-white flex items-center justify-center shrink-0 shadow-xs">
              <Compass className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <h2 className="text-[14px] sm:text-[15px] font-semibold tracking-tight text-[#1D1D1F] dark:text-white truncate">
                  NexGen Workspace Onboarding Tour
                </h2>
              </div>
              <p className="text-[11px] sm:text-[12px] text-[#86868B] dark:text-[#98989D] truncate">
                Step {stepIndex + 1} of {ONBOARDING_TOUR_STEPS.length} · {step.spotlightArea}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={() => {
                onClose();
                onOpenFullTutorial();
              }}
              data-testid="onboarding-open-tutorial-btn"
              className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <GraduationCap className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
              <span className="hidden sm:inline">4-Part Tutorial</span>
            </button>

            <Link
              href="/help"
              onClick={onClose}
              data-testid="onboarding-open-help-link"
              className="h-8 px-2.5 rounded-lg bg-black/[0.05] dark:bg-white/[0.08] hover:bg-black/[0.09] dark:hover:bg-white/[0.13] text-[#1D1D1F] dark:text-white text-[12px] font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <BookOpen className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF]" />
              <span className="hidden md:inline">User Guide</span>
              <ExternalLink className="w-3 h-3 opacity-60" />
            </Link>

            <button
              type="button"
              onClick={onClose}
              aria-label="Close Onboarding Tour"
              data-testid="close-onboarding-tour-btn"
              className="w-8 h-8 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.06] dark:hover:bg-white/[0.08] transition-colors"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Stepper Pills Row */}
        <div className="shrink-0 px-4 sm:px-5 py-2.5 border-b border-black/[0.06] dark:border-white/[0.08] flex items-center gap-1.5 overflow-x-auto no-scrollbar">
          {ONBOARDING_TOUR_STEPS.map((item, idx) => {
            const active = idx === stepIndex;
            const visited = completedSteps.includes(idx) && !active;
            const StepIcon = getStepIcon(item.id);
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => goToStep(idx)}
                data-testid={`onboarding-step-tab-${idx + 1}`}
                className={`h-8 px-3 rounded-lg text-[12px] font-medium flex items-center gap-1.5 whitespace-nowrap shrink-0 transition-all ${
                  active
                    ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white shadow-xs'
                    : 'bg-black/[0.04] dark:bg-white/[0.06] text-[#1D1D1F] dark:text-[#E5E5EA] hover:bg-black/[0.08] dark:hover:bg-white/[0.1]'
                }`}
              >
                <StepIcon className="w-3.5 h-3.5" />
                <span>{item.label}</span>
                {visited && <Check className="w-3 h-3 text-[#34C759]" />}
              </button>
            );
          })}
        </div>

        {/* Main Walkthrough Body */}
        <div className="flex-1 overflow-y-auto p-4 sm:p-5 space-y-4">
          {/* Live Stageshow Animated Stage */}
          <div className="relative rounded-2xl overflow-hidden border border-[#D2D2D7]/80 dark:border-[#38383A] bg-[#F2F2F7] dark:bg-[#111113] shadow-[0_8px_28px_rgba(0,0,0,0.06)]">
            {renderStageForStep(step.id)}
            <button
              type="button"
              onClick={handleReplay}
              aria-label="Replay tour step animation"
              className="absolute bottom-2.5 right-2.5 z-20 h-7 px-2.5 rounded-lg bg-white/88 dark:bg-[#1C1C1E]/88 backdrop-blur-md border border-black/10 dark:border-white/12 text-[11px] font-medium text-[#1D1D1F] dark:text-[#F5F5F7] hover:bg-white dark:hover:bg-[#2C2C2E] flex items-center gap-1.5 transition-colors shadow-xs"
            >
              <RotateCcw className="w-3 h-3" />
              <span>Replay</span>
            </button>
          </div>

          {/* Step Narrative + Quick Highlights */}
          <div className="space-y-3">
            <div className="space-y-1">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#007AFF] dark:text-[#0A84FF]">
                {step.stepNumber} · {step.spotlightArea}
              </div>
              <h3 className="text-[16px] sm:text-[18px] font-semibold tracking-tight text-[#1D1D1F] dark:text-white">
                {step.title}
              </h3>
              <p className="text-[12px] sm:text-[13px] text-[#6E6E73] dark:text-[#98989D] leading-relaxed">
                {step.description}
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
              {step.highlights.map((h) => (
                <div
                  key={h.label}
                  className="px-3 py-2 rounded-xl bg-black/[0.03] dark:bg-white/[0.04] border border-black/[0.06] dark:border-white/[0.08] flex items-center justify-between gap-2"
                >
                  <span className="text-[12px] font-medium text-[#1D1D1F] dark:text-white truncate">
                    {h.label}
                  </span>
                  {h.shortcut && (
                    <kbd className="px-1.5 py-0.5 rounded-md bg-white dark:bg-[#2C2C2E] border border-[#D2D2D7] dark:border-[#48484A] text-[10px] font-mono text-[#1D1D1F] dark:text-[#F5F5F7] shrink-0">
                      {h.shortcut}
                    </kbd>
                  )}
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Bottom Action Footer */}
        <div className="shrink-0 px-4 sm:px-5 py-3 border-t border-black/[0.08] dark:border-white/[0.1] flex flex-wrap items-center justify-between gap-2 bg-white/40 dark:bg-[#1C1C1E]/40">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => {
                onAction(step.action);
                onClose();
              }}
              data-testid="onboarding-try-step-btn"
              className="h-9 px-3.5 rounded-xl bg-[#007AFF]/12 dark:bg-[#0A84FF]/20 text-[#007AFF] dark:text-[#0A84FF] hover:bg-[#007AFF]/20 dark:hover:bg-[#0A84FF]/30 text-[12px] sm:text-[13px] font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <Sparkles className="w-3.5 h-3.5" />
              <span>{step.actionLabel}</span>
            </button>

            <button
              type="button"
              onClick={onClose}
              data-testid="onboarding-skip-btn"
              className="h-9 px-2.5 rounded-xl text-[12px] font-medium text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white transition-colors"
            >
              Skip Tour
            </button>
          </div>

          <div className="flex items-center gap-2 ml-auto">
            <button
              type="button"
              disabled={isFirst}
              onClick={() => goToStep(Math.max(0, stepIndex - 1))}
              className="h-9 px-3 rounded-xl bg-black/[0.05] dark:bg-white/[0.08] text-[#1D1D1F] dark:text-white text-[12px] sm:text-[13px] font-medium flex items-center gap-1.5 disabled:opacity-40 hover:bg-black/[0.09] dark:hover:bg-white/[0.13] transition-colors"
            >
              <ArrowLeft className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">Back</span>
            </button>

            {isLast ? (
              <button
                type="button"
                onClick={onClose}
                data-testid="onboarding-finish-btn"
                className="h-9 px-4 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] text-white text-[12px] sm:text-[13px] font-semibold hover:brightness-105 transition-all whitespace-nowrap"
              >
                Finish Tour
              </button>
            ) : (
              <button
                type="button"
                onClick={() => goToStep(Math.min(ONBOARDING_TOUR_STEPS.length - 1, stepIndex + 1))}
                data-testid="onboarding-next-btn"
                className="h-9 px-4 rounded-xl bg-[#007AFF] dark:bg-[#0A84FF] text-white text-[12px] sm:text-[13px] font-semibold flex items-center gap-1.5 hover:brightness-105 transition-all whitespace-nowrap"
              >
                <span>Next</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
