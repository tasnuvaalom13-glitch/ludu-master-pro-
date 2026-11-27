import React from 'react';
import {
  COLOR_META,
  COLOR_ORDER,
  HOME_COLUMN_COORDS,
  OUTER_TRACK_COORDS,
  STAR_TRACK_INDICES,
  getTokenBoardCoord,
} from '../game/boardGeometry';
import type { GameState, PlayerColor } from '../game/types';

interface LudoFallbackBoardProps {
  gameState: GameState;
  hopProgressOverride: Record<string, number>;
  animatingTokenId: string | null;
  smartMoveEnabled: boolean;
  onSelectToken: (tokenId: string) => void;
}

const YARD_DEFS: Array<{
  color: PlayerColor;
  x: number;
  y: number;
}> = [
  { color: 'RED', x: 0, y: 0 },
  { color: 'GREEN', x: 9, y: 0 },
  { color: 'YELLOW', x: 9, y: 9 },
  { color: 'BLUE', x: 0, y: 9 },
];

const YARD_SLOTS: Record<PlayerColor, Array<[number, number]>> = {
  RED: [
    [1.75, 1.75],
    [3.25, 1.75],
    [1.75, 3.25],
    [3.25, 3.25],
  ],
  GREEN: [
    [10.75, 1.75],
    [12.25, 1.75],
    [10.75, 3.25],
    [12.25, 3.25],
  ],
  YELLOW: [
    [10.75, 10.75],
    [12.25, 10.75],
    [10.75, 12.25],
    [12.25, 12.25],
  ],
  BLUE: [
    [1.75, 10.75],
    [3.25, 10.75],
    [1.75, 12.25],
    [3.25, 12.25],
  ],
};

function starPoints(cx: number, cy: number, outerR: number, innerR: number): string {
  const pts: string[] = [];
  for (let i = 0; i < 10; i++) {
    const angle = (i * Math.PI) / 5 - Math.PI / 2;
    const r = i % 2 === 0 ? outerR : innerR;
    pts.push(`${(cx + Math.cos(angle) * r).toFixed(3)},${(cy + Math.sin(angle) * r).toFixed(3)}`);
  }
  return pts.join(' ');
}

export const LudoFallbackBoard: React.FC<LudoFallbackBoardProps> = ({
  gameState,
  hopProgressOverride,
  animatingTokenId,
  smartMoveEnabled,
  onSelectToken,
}) => {
  const activePlayer = gameState.players[gameState.currentTurnIndex];
  const activeColors = new Set(gameState.players.map((p) => p.color));

  const tokenClusters = new Map<string, string[]>();
  const tokenCoords = new Map<string, { row: number; col: number; color: PlayerColor; progress: number }>();

  for (const color of COLOR_ORDER) {
    if (!activeColors.has(color)) continue;
    for (const token of gameState.tokens[color]) {
      const effProg = hopProgressOverride[token.id] ?? token.progress;
      const coord = getTokenBoardCoord(color, token.slotIndex, effProg);
      tokenCoords.set(token.id, { row: coord.row, col: coord.col, color, progress: effProg });
      const key = `${coord.row.toFixed(2)},${coord.col.toFixed(2)}`;
      const list = tokenClusters.get(key) ?? [];
      list.push(token.id);
      tokenClusters.set(key, list);
    }
  }

  return (
    <svg
      viewBox="-0.35 -0.35 15.7 15.7"
      className="w-full h-full block select-none"
      role="img"
      aria-label="3D-Styled Ludo Board"
    >
      <defs>
        <linearGradient id="boardRim" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#1E40AF" />
          <stop offset="100%" stopColor="#091A42" />
        </linearGradient>
        <linearGradient id="tileGloss" x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="100%" stopColor="#E2E8F0" />
        </linearGradient>
        <filter id="pawnShadow" x="-30%" y="-20%" width="160%" height="170%">
          <feDropShadow dx="0" dy="0.08" stdDeviation="0.07" floodColor="#020617" floodOpacity="0.55" />
        </filter>
        <radialGradient id="gradRED" cx="35%" cy="30%" r="70%">
          <stop offset="0%" stopColor="#FCA5A5" />
          <stop offset="45%" stopColor="#EF4444" />
          <stop offset="100%" stopColor="#991B1B" />
        </radialGradient>
        <radialGradient id="gradGREEN" cx="35%" cy="30%" r="70%">
          <stop offset="0%" stopColor="#86EFAC" />
          <stop offset="45%" stopColor="#22C55E" />
          <stop offset="100%" stopColor="#166534" />
        </radialGradient>
        <radialGradient id="gradYELLOW" cx="35%" cy="30%" r="70%">
          <stop offset="0%" stopColor="#FEF08A" />
          <stop offset="45%" stopColor="#FACC15" />
          <stop offset="100%" stopColor="#A16207" />
        </radialGradient>
        <radialGradient id="gradBLUE" cx="35%" cy="30%" r="70%">
          <stop offset="0%" stopColor="#93C5FD" />
          <stop offset="45%" stopColor="#3B82F6" />
          <stop offset="100%" stopColor="#1E40AF" />
        </radialGradient>
      </defs>

      {/* 3D Board Chassis */}
      <rect x="-0.32" y="-0.32" width="15.64" height="15.64" rx="0.65" fill="url(#boardRim)" stroke="#F59E0B" strokeWidth="0.08" />
      <rect x="0" y="0" width="15" height="15" rx="0.35" fill="#0F2963" />

      {/* 4 Colored 6x6 Home Bases */}
      {YARD_DEFS.map(({ color, x, y }) => {
        const meta = COLOR_META[color];
        const isTurn = activePlayer.color === color;
        return (
          <g key={color}>
            <rect
              x={x + 0.06}
              y={y + 0.06}
              width={5.88}
              height={5.88}
              rx={0.35}
              fill={meta.primary}
              stroke={isTurn ? '#FDE047' : meta.dark}
              strokeWidth={isTurn ? 0.14 : 0.06}
            />
            <rect
              x={x + 0.85}
              y={y + 0.85}
              width={4.3}
              height={4.3}
              rx={0.42}
              fill="#F8FAFC"
              stroke={meta.dark}
              strokeWidth={0.05}
            />
            {YARD_SLOTS[color].map(([cx, cy], sIdx) => (
              <g key={sIdx}>
                <circle cx={cx} cy={cy} r={0.5} fill={meta.primary} stroke="#F59E0B" strokeWidth={0.05} />
                <circle cx={cx} cy={cy} r={0.36} fill={meta.dark} opacity={0.35} />
              </g>
            ))}
          </g>
        );
      })}

      {/* 52 Outer Track Cells */}
      {OUTER_TRACK_COORDS.map((coord, idx) => {
        let fill = 'url(#tileGloss)';
        let isStart = false;
        if (idx === 0) {
          fill = COLOR_META.RED.primary;
          isStart = true;
        } else if (idx === 13) {
          fill = COLOR_META.GREEN.primary;
          isStart = true;
        } else if (idx === 26) {
          fill = COLOR_META.YELLOW.primary;
          isStart = true;
        } else if (idx === 39) {
          fill = COLOR_META.BLUE.primary;
          isStart = true;
        } else if (STAR_TRACK_INDICES.has(idx)) {
          fill = '#E2E8F0';
        }

        const isStar = STAR_TRACK_INDICES.has(idx) || isStart;
        return (
          <g key={`track-${idx}`}>
            <rect
              x={coord.col + 0.05}
              y={coord.row + 0.05}
              width={0.9}
              height={0.9}
              rx={0.12}
              fill={fill}
              stroke="#1E3A8A"
              strokeWidth={0.04}
            />
            {isStar && (
              <polygon
                points={starPoints(coord.col + 0.5, coord.row + 0.5, 0.28, 0.12)}
                fill={isStart ? '#FFFFFF' : '#F59E0B'}
              />
            )}
          </g>
        );
      })}

      {/* 4 Colored Home Columns */}
      {COLOR_ORDER.map((color) =>
        HOME_COLUMN_COORDS[color].map((coord, idx) => (
          <rect
            key={`hc-${color}-${idx}`}
            x={coord.col + 0.05}
            y={coord.row + 0.05}
            width={0.9}
            height={0.9}
            rx={0.12}
            fill={COLOR_META[color].primary}
            stroke={COLOR_META[color].dark}
            strokeWidth={0.04}
          />
        ))
      )}

      {/* Center 3x3 Finishing Area */}
      <g>
        <polygon points="6,6 6,9 7.5,7.5" fill={COLOR_META.RED.primary} stroke="#0F172A" strokeWidth={0.04} />
        <polygon points="6,6 9,6 7.5,7.5" fill={COLOR_META.GREEN.primary} stroke="#0F172A" strokeWidth={0.04} />
        <polygon points="9,6 9,9 7.5,7.5" fill={COLOR_META.YELLOW.primary} stroke="#0F172A" strokeWidth={0.04} />
        <polygon points="6,9 9,9 7.5,7.5" fill={COLOR_META.BLUE.primary} stroke="#0F172A" strokeWidth={0.04} />
        <circle cx={7.5} cy={7.5} r={0.55} fill="#F8FAFC" stroke="#F59E0B" strokeWidth={0.08} />
        <polygon points={starPoints(7.5, 7.5, 0.34, 0.15)} fill="#F59E0B" />
      </g>

      {/* Active Tokens (up to 16 tokens in 4P mode) */}
      {Array.from(tokenCoords.entries()).map(([id, info]) => {
        const key = `${info.row.toFixed(2)},${info.col.toFixed(2)}`;
        const cluster = tokenClusters.get(key) ?? [id];
        const idxInCluster = cluster.indexOf(id);
        let ox = 0;
        let oy = 0;
        let scale = 1;
        if (cluster.length > 1) {
          const angle = (idxInCluster / cluster.length) * Math.PI * 2;
          ox = Math.cos(angle) * 0.2;
          oy = Math.sin(angle) * 0.2;
          scale = 0.78;
        }

        const cx = info.col + 0.5 + ox;
        const cy = info.row + 0.5 + oy;
        const isValid =
          !activePlayer.isComputer &&
          gameState.turnPhase === 'WAITING_MOVE' &&
          gameState.validTokenIds.includes(id) &&
          !animatingTokenId;
        const isRec =
          isValid && smartMoveEnabled && gameState.recommendedTokenId === id;

        return (
          <g
            key={id}
            onClick={() => {
              if (isValid) onSelectToken(id);
            }}
            style={{ cursor: isValid ? 'pointer' : 'default' }}
            filter="url(#pawnShadow)"
          >
            {isRec && (
              <circle
                cx={cx}
                cy={cy}
                r={0.48 * scale}
                fill="none"
                stroke="#FACC15"
                strokeWidth={0.09}
              />
            )}
            {isValid && (
              <circle
                cx={cx}
                cy={cy}
                r={0.42 * scale}
                fill="none"
                stroke="#FFFFFF"
                strokeWidth={0.06}
              />
            )}
            <circle
              cx={cx}
              cy={cy}
              r={0.34 * scale}
              fill={`url(#grad${info.color})`}
              stroke="#FFFFFF"
              strokeWidth={0.045}
            />
            <circle
              cx={cx - 0.06 * scale}
              cy={cy - 0.08 * scale}
              r={0.14 * scale}
              fill="#FFFFFF"
              opacity={0.38}
            />
          </g>
        );
      })}
    </svg>
  );
};
