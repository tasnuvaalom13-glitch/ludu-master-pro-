import React from 'react';
import type { PlayerColor } from '../game/types';
import { COLOR_META } from '../game/boardGeometry';

interface DiceWidgetProps {
  value: number | null;
  rolling: boolean;
  canRoll: boolean;
  activeColor: PlayerColor;
  size?: 'sm' | 'md';
  onRoll: () => void;
}

const PIP_POSITIONS: Record<number, Array<[number, number]>> = {
  1: [[50, 50]],
  2: [
    [28, 28],
    [72, 72],
  ],
  3: [
    [28, 28],
    [50, 50],
    [72, 72],
  ],
  4: [
    [28, 28],
    [72, 28],
    [28, 72],
    [72, 72],
  ],
  5: [
    [28, 28],
    [72, 28],
    [50, 50],
    [28, 72],
    [72, 72],
  ],
  6: [
    [28, 24],
    [72, 24],
    [28, 50],
    [72, 50],
    [28, 76],
    [72, 76],
  ],
};

export const DiceWidget: React.FC<DiceWidgetProps> = ({
  value,
  rolling,
  canRoll,
  activeColor,
  size = 'sm',
  onRoll,
}) => {
  const displayValue = value ?? 6;
  const pips = PIP_POSITIONS[displayValue] ?? PIP_POSITIONS[6];
  const colorMeta = COLOR_META[activeColor];

  const boxSize =
    size === 'md' ? 'w-14 h-14 sm:w-16 sm:h-16 rounded-2xl' : 'w-11 h-11 sm:w-12 sm:h-12 rounded-xl';
  const svgSize = size === 'md' ? 'w-10 h-10 sm:w-12 sm:h-12' : 'w-8 h-8 sm:w-9 sm:h-9';

  return (
    <button
      type="button"
      onClick={onRoll}
      disabled={!canRoll || rolling}
      aria-label={canRoll ? 'Roll dice' : `Dice showing ${displayValue}`}
      className={`group relative flex items-center justify-center shrink-0 transition-transform duration-150 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#F4C45E] ${boxSize} ${
        canRoll && !rolling
          ? 'cursor-pointer hover:scale-105 active:scale-95 shadow-[0_7px_18px_rgba(4,9,22,0.58)]'
          : 'cursor-default opacity-70 shadow-[0_3px_8px_rgba(4,9,22,0.35)]'
      } ${rolling ? 'animate-dice-tumble' : ''}`}
      style={{
        background: canRoll
          ? 'linear-gradient(155deg, #FFFFFF 0%, #F4F7FB 58%, #DDE5F0 100%)'
          : 'linear-gradient(155deg, #E8EEF5 0%, #CBD5E1 100%)',
        border: `2px solid ${canRoll ? '#F4C45E' : '#94A3B8'}`,
        boxShadow: canRoll
          ? 'inset 0 2px 0 rgba(255,255,255,0.95), inset 0 -2px 0 rgba(15,23,42,0.14), 0 7px 16px rgba(4,9,22,0.52)'
          : 'inset 0 1px 0 rgba(255,255,255,0.6), inset 0 -1px 0 rgba(15,23,42,0.12)',
      }}
    >
      {/* Subtle 2.5D inner face well */}
      <span
        aria-hidden="true"
        className="absolute inset-[3px] rounded-[9px] pointer-events-none"
        style={{
          background: canRoll
            ? 'linear-gradient(160deg, rgba(255,255,255,0.9) 0%, rgba(235,241,249,0.55) 100%)'
            : 'linear-gradient(160deg, rgba(241,245,249,0.75) 0%, rgba(203,213,225,0.5) 100%)',
          border: '1px solid rgba(255,255,255,0.65)',
        }}
      />
      <svg viewBox="0 0 100 100" className={`relative z-10 ${svgSize}`} aria-hidden="true">
        {pips.map(([cx, cy], idx) => (
          <g key={idx}>
            <circle
              cx={cx}
              cy={cy + 1.6}
              r={displayValue === 1 ? 12.2 : 9}
              fill="rgba(255,255,255,0.75)"
            />
            <circle
              cx={cx}
              cy={cy}
              r={displayValue === 1 ? 12 : 8.8}
              fill={displayValue === 1 ? colorMeta.primary : '#101C36'}
            />
          </g>
        ))}
      </svg>
      {canRoll && !rolling && (
        <span
          className="absolute -inset-1 rounded-[15px] border-2 pointer-events-none animate-valid-ring"
          style={{ borderColor: '#F4C45E' }}
        />
      )}
    </button>
  );
};
