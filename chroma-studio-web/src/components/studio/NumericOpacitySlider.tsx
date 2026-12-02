'use client';

import React, { useRef, useState } from 'react';
import {
  clampOpacityPercent,
  parseOpacityInput,
  stepOpacityPercent,
} from '@/lib/studio/math';
import StudioSlider from './StudioSlider';

interface NumericOpacitySliderProps {
  value: number;
  onChange: (percent: number) => void;
  objectKey?: string;
  label?: string;
  sliderAriaLabel?: string;
  inputAriaLabel?: string;
  compact?: boolean;
}

export default function NumericOpacitySlider({
  value,
  onChange,
  objectKey = 'selected',
  label = 'Opacity',
  sliderAriaLabel = 'Opacity slider',
  inputAriaLabel = 'Opacity percentage',
  compact = false,
}: NumericOpacitySliderProps) {
  const clamped = clampOpacityPercent(value);
  const [draftState, setDraftState] = useState<{ key: string; text: string } | null>(null);
  const initialOnFocusRef = useRef<number>(clamped);

  const activeDraft =
    draftState && draftState.key === objectKey ? draftState.text : null;
  const displayValue = activeDraft !== null ? activeDraft : String(clamped);

  const handleSliderChange = (next: number) => {
    const safe = clampOpacityPercent(next);
    setDraftState(null);
    onChange(safe);
  };

  const handleInputFocus = (e: React.FocusEvent<HTMLInputElement>) => {
    initialOnFocusRef.current = clamped;
    setDraftState({ key: objectKey, text: String(clamped) });
    e.currentTarget.select();
  };

  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const raw = e.target.value;
    setDraftState({ key: objectKey, text: raw });
    const parsed = parseOpacityInput(raw);
    if (parsed !== null) {
      onChange(parsed);
    }
  };

  const commitInput = () => {
    if (activeDraft !== null) {
      const parsed = parseOpacityInput(activeDraft);
      if (parsed !== null) {
        onChange(parsed);
      }
    }
    setDraftState(null);
  };

  const handleInputKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'ArrowUp' || e.key === 'ArrowDown') {
      e.preventDefault();
      const delta = (e.key === 'ArrowUp' ? 1 : -1) * (e.shiftKey ? 10 : 1);
      const next = stepOpacityPercent(clamped, delta);
      setDraftState({ key: objectKey, text: String(next) });
      onChange(next);
      return;
    }
    if (e.key === 'Enter') {
      e.preventDefault();
      commitInput();
      e.currentTarget.blur();
      return;
    }
    if (e.key === 'Escape') {
      e.preventDefault();
      const revert = clampOpacityPercent(initialOnFocusRef.current);
      setDraftState(null);
      onChange(revert);
      e.currentTarget.blur();
    }
  };

  return (
    <div className={compact ? 'space-y-1' : 'space-y-1.5'}>
      <div className="flex items-center justify-between gap-2">
        <span
          className={`${
            compact ? 'text-[10px]' : 'text-[11px]'
          } font-medium text-[#6E6E73] dark:text-[#98989D]`}
        >
          {label}
        </span>
        <div className="flex items-center h-7 w-[64px] px-2 rounded-lg bg-[#F5F5F7] dark:bg-[#2C2C2E] border border-[#D2D2D7]/80 dark:border-[#38383A] focus-within:border-[#007AFF] dark:focus-within:border-[#0A84FF] transition-colors">
          <input
            type="text"
            inputMode="numeric"
            aria-label={inputAriaLabel}
            value={displayValue}
            onFocus={handleInputFocus}
            onChange={handleInputChange}
            onBlur={commitInput}
            onKeyDown={handleInputKeyDown}
            className="w-full min-w-0 bg-transparent text-right text-[12px] font-mono tabular-nums text-[#1D1D1F] dark:text-white focus:outline-none"
          />
          <span
            aria-hidden="true"
            className="text-[10px] font-mono text-[#86868B] pl-0.5 select-none"
          >
            %
          </span>
        </div>
      </div>
      <div className="flex items-center">
        <StudioSlider
          min={0}
          max={100}
          step={1}
          value={clamped}
          ariaLabel={sliderAriaLabel}
          ariaValueText={`${clamped}%`}
          onChange={handleSliderChange}
          className="w-full"
        />
      </div>
    </div>
  );
}
