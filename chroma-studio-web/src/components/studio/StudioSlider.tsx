'use client';

import React from 'react';

interface StudioSliderProps {
  min: number;
  max: number;
  step?: number;
  value: number;
  onChange: (value: number) => void;
  ariaLabel?: string;
  ariaValueText?: string;
  className?: string;
}

export default function StudioSlider({
  min,
  max,
  step = 1,
  value,
  onChange,
  ariaLabel,
  ariaValueText,
  className = '',
}: StudioSliderProps) {
  const safeMax = max > min ? max : min + 1;
  const clamped = Math.max(min, Math.min(safeMax, Number.isFinite(value) ? value : min));
  const pct = ((clamped - min) / (safeMax - min)) * 100;

  return (
    <input
      type="range"
      min={min}
      max={max}
      step={step}
      value={clamped}
      aria-label={ariaLabel}
      aria-valuetext={ariaValueText}
      onChange={(e) => onChange(Number(e.target.value))}
      style={{ '--slider-pct': `${pct.toFixed(1)}%` } as React.CSSProperties}
      className={`studio-slider ${className}`}
    />
  );
}
