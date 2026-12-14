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
    size === 'md' ? 'w-14 h-14 sm:w-16 sm:h-16 rounded-2xl' : 'w-11 h-11 sm:w-12 sm:h-12 rounded-[13px]';
  const svgSize = size === 'md' ? 'w-10 h-10 sm:w-12 sm:h-12' : 'w-8 h-8 sm:w-9 sm:h-9';

  return (
    <button
      type="button"
      onClick={onRoll}
      disabled={!canRoll || rolling}
      aria-label={canRoll ? 'Roll dice' : `Dice showing ${displayValue}`}
      className={`group relative flex items-center justify-center shrink-0 transition-transform duration-150 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#F4C45E] ${boxSize} ${
        canRoll && !rolling
          ? 'cursor-pointer hover:scale-105 active:scale-95'
          : 'cursor-default opacity-75'
      } ${rolling ? 'animate-dice-tumble' : ''}`}
      style={{
        background: canRoll
          ? 'linear-gradient(155deg, #FFFFFF 0%, #F7FAFF 52%, #DCE5F2 100%)'
          : 'linear-gradient(155deg, #EEF3FA 0%, #CBD5E1 100%)',
        border: `2px solid ${canRoll ? '#F4C45E' : '#8A99B0'}`,
        boxShadow: canRoll
          ? '0 3px 0 #A5B4C9, 0 8px 18px rgba(4,9,22,0.58), inset 0 2px 0 rgba(255,255,255,0.98)'
          : '0 2px 0 #7E8CA1, 0 3px 8px rgba(4,9,22,0.35), inset 0 1px 0 rgba(255,255,255,0.65)',
      }}
    >
      {/* 2.5D concave pearl face dish */}
      <span
        aria-hidden="true"
        className="absolute inset-[3px] rounded-[9px] pointer-events-none"
        style={{
          background: canRoll
            ? 'radial-gradient(circle at 32% 26%, #FFFFFF 0%, #EFF4FB 68%, #DFE7F3 100%)'
            : 'radial-gradient(circle at 32% 26%, #F8FAFC 0%, #E2E8F0 72%, #CBD5E1 100%)',
          border: '1px solid rgba(255,255,255,0.85)',
        }}
      />

      {/* Glossy upper specular corner crescent */}
      <span
        aria-hidden="true"
        className="absolute top-[4px] left-[5px] right-[10px] h-[5px] rounded-full pointer-events-none"
        style={{
          background: 'linear-gradient(180deg, rgba(255,255,255,0.9) 0%, rgba(255,255,255,0) 100%)',
        }}
      />

      <svg viewBox="0 0 100 100" className={`relative z-10 ${svgSize}`} aria-hidden="true">
        {pips.map(([cx, cy], idx) => {
          const r = displayValue === 1 ? 13 : 9.1;
          const pipColor = displayValue === 1 ? colorMeta.primary : '#0D1830';
          return (
            <g key={idx}>
              {/* Bottom pip catchlight simulating recessed carving */}
              <circle cx={cx} cy={cy + 1.8} r={r * 1.04} fill="rgba(255,255,255,0.85)" />
              {/* Main carved pip */}
              <circle cx={cx} cy={cy} r={r} fill={pipColor} />
              {/* Subtle top-inner rim shade */}
              <circle
                cx={cx}
                cy={cy - 0.8}
                r={r * 0.72}
                fill={displayValue === 1 ? 'rgba(255,255,255,0.22)' : 'rgba(255,255,255,0.08)'}
              />
            </g>
          );
        })}
      </svg>

      {canRoll && !rolling && (
        <span
          className="absolute -inset-[4px] rounded-[16px] border-2 pointer-events-none animate-valid-ring"
          style={{ borderColor: '#F4C45E' }}
        />
      )}
    </button>
  );
};
