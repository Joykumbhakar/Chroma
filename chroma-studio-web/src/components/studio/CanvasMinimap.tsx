'use client';

import React, { useMemo, useRef } from 'react';
import { Compass, Maximize2, X } from 'lucide-react';
import {
  computeMinimapProjection,
  minimapPointToWorld,
  type MinimapViewportWorld,
  type MinimapWorldItem,
} from '@/lib/studio/layoutGrid';

interface CanvasMinimapProps {
  open: boolean;
  items: MinimapWorldItem[];
  viewport: MinimapViewportWorld;
  zoomPercent: number;
  onPanToWorldPoint: (worldX: number, worldY: number) => void;
  onFocusArtboard: (artboardId: string) => void;
  onZoomToFit: () => void;
  onClose: () => void;
}

const MAP_WIDTH = 228;
const MAP_HEIGHT = 136;

export default function CanvasMinimap({
  open,
  items,
  viewport,
  zoomPercent,
  onPanToWorldPoint,
  onFocusArtboard,
  onZoomToFit,
  onClose,
}: CanvasMinimapProps) {
  const draggingRef = useRef(false);
  const svgRef = useRef<SVGSVGElement | null>(null);

  const projection = useMemo(
    () => computeMinimapProjection(items, viewport, MAP_WIDTH, MAP_HEIGHT, 12),
    [items, viewport]
  );

  const artboards = useMemo(() => items.filter((item) => item.isArtboard), [items]);

  if (!open) return null;

  const panFromClientEvent = (clientX: number, clientY: number) => {
    const svg = svgRef.current;
    if (!svg) return;
    const rect = svg.getBoundingClientRect();
    const mx = clientX - rect.left;
    const my = clientY - rect.top;
    const worldPt = minimapPointToWorld(mx, my, projection);
    onPanToWorldPoint(worldPt.x, worldPt.y);
  };

  return (
    <section
      aria-label="Canvas Minimap Navigator"
      data-testid="canvas-minimap"
      className="hidden lg:flex flex-col w-[248px] mac-glass-menu rounded-2xl border border-black/10 dark:border-white/12 shadow-xl overflow-hidden absolute bottom-16 right-4 z-30 select-none"
    >
      {/* Header */}
      <div className="px-2.5 py-1.5 border-b border-black/[0.08] dark:border-white/[0.08] flex items-center justify-between gap-2">
        <div className="flex items-center gap-1.5 min-w-0">
          <Compass className="w-3.5 h-3.5 text-[#007AFF] dark:text-[#0A84FF] shrink-0" />
          <span className="text-[11px] font-semibold text-[#1D1D1F] dark:text-white truncate">
            Navigator
          </span>
          <span className="text-[10px] font-mono tabular-nums text-[#86868B]">
            {zoomPercent}%
          </span>
        </div>
        <div className="flex items-center gap-0.5 shrink-0">
          <button
            type="button"
            onClick={onZoomToFit}
            aria-label="Fit All Artboards in Viewport"
            title="Zoom to Fit (⇧1)"
            className="h-6 w-6 rounded-md flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.05] dark:hover:bg-white/[0.08] transition-colors"
          >
            <Maximize2 className="w-3 h-3" />
          </button>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Canvas Navigator"
            title="Close Navigator (⇧M)"
            className="h-6 w-6 rounded-md flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/[0.05] dark:hover:bg-white/[0.08] transition-colors"
          >
            <X className="w-3 h-3" />
          </button>
        </div>
      </div>

      {/* Interactive Scaled Viewport Map */}
      <div className="p-2.5 bg-[#E5E5EA]/70 dark:bg-[#141416]/85">
        <svg
          ref={svgRef}
          width={MAP_WIDTH}
          height={MAP_HEIGHT}
          viewBox={`0 0 ${MAP_WIDTH} ${MAP_HEIGHT}`}
          role="application"
          aria-label="Drag to pan canvas viewport"
          data-testid="canvas-minimap-surface"
          onPointerDown={(e) => {
            draggingRef.current = true;
            e.currentTarget.setPointerCapture(e.pointerId);
            panFromClientEvent(e.clientX, e.clientY);
          }}
          onPointerMove={(e) => {
            if (!draggingRef.current) return;
            panFromClientEvent(e.clientX, e.clientY);
          }}
          onPointerUp={(e) => {
            draggingRef.current = false;
            if (e.currentTarget.hasPointerCapture(e.pointerId)) {
              e.currentTarget.releasePointerCapture(e.pointerId);
            }
          }}
          className="w-full h-[136px] rounded-xl bg-[#EFEFF4] dark:bg-[#1C1C1E] border border-black/[0.08] dark:border-white/[0.08] cursor-crosshair block"
        >
          {/* Artboards first */}
          {projection.items
            .filter((item) => item.isArtboard)
            .map((ab) => (
              <rect
                key={ab.id}
                x={ab.x}
                y={ab.y}
                width={ab.width}
                height={ab.height}
                rx={2.5}
                fill={ab.fill || '#2C2C2E'}
                stroke={ab.isActive ? '#0A84FF' : 'rgba(142,142,147,0.45)'}
                strokeWidth={ab.isActive ? 1.4 : 0.8}
              />
            ))}

          {/* Top-level objects inside artboards */}
          {projection.items
            .filter((item) => !item.isArtboard)
            .map((obj) => (
              <rect
                key={obj.id}
                x={obj.x}
                y={obj.y}
                width={obj.width}
                height={obj.height}
                rx={1}
                fill={obj.fill || '#8E8E93'}
                fillOpacity={0.75}
              />
            ))}

          {/* Live Viewport Reticle */}
          <rect
            x={projection.viewport.x}
            y={projection.viewport.y}
            width={projection.viewport.width}
            height={projection.viewport.height}
            rx={3}
            fill="rgba(0, 122, 255, 0.14)"
            stroke="#0A84FF"
            strokeWidth={1.5}
          />
        </svg>
      </div>

      {/* Quick Artboard Focus Strip */}
      {artboards.length > 0 && (
        <div className="px-2.5 py-2 border-t border-black/[0.08] dark:border-white/[0.08] flex items-center gap-1 overflow-x-auto">
          {artboards.map((ab) => (
            <button
              key={ab.id}
              type="button"
              data-testid={`minimap-focus-${ab.id}`}
              onClick={() => onFocusArtboard(ab.id)}
              title={`Center viewport on ${ab.name}`}
              className={`h-6 px-2 rounded-md text-[10px] font-medium whitespace-nowrap shrink-0 transition-colors ${
                ab.isActive
                  ? 'bg-[#007AFF] dark:bg-[#0A84FF] text-white'
                  : 'bg-black/[0.05] dark:bg-white/[0.08] text-[#1D1D1F] dark:text-[#EBEBF5] hover:bg-black/[0.1] dark:hover:bg-white/[0.14]'
              }`}
            >
              {ab.name}
            </button>
          ))}
        </div>
      )}
    </section>
  );
}
