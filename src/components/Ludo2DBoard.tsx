import React from 'react';
import {
  COLOR_ORDER,
  HOME_COLUMN_COORDS,
  OUTER_TRACK_COORDS,
  STAR_TRACK_INDICES,
  YARD_SLOT_COORDS,
  getTokenBoardCoord,
} from '../game/boardGeometry';
import { getControllableColors } from '../game/ludoEngine';
import type { GameState, PlayerColor } from '../game/types';

export interface CaptureEffect {
  attackerId: string;
  capturedId: string;
  row: number;
  col: number;
}

export interface ArrivalEffect {
  tokenId: string;
  reachedCenter: boolean;
}

export interface TokenFinishCelebration {
  tokenId: string;
  color: PlayerColor;
  slotIndex: number;
  ownerName: string;
  ownerAvatarId?: number;
  ownerCustomAvatarPath?: string | null;
  moverName: string;
  isPartnerToken: boolean;
  ownerHomeCount: number;
  teamHomeCount: number;
  teamId: 1 | 2;
  mode: GameState['mode'];
}

interface Ludo2DBoardProps {
  gameState: GameState;
  hopProgressOverride: Record<string, number>;
  animatingTokenId: string | null;
  selectedTokenId?: string | null;
  landingTokenId?: string | null;
  isRolling?: boolean;
  capturingEffect?: CaptureEffect | null;
  arrivalEffect?: ArrivalEffect | null;
  finishCelebration?: TokenFinishCelebration | null;
  smartMoveEnabled: boolean;
  animationsEnabled: boolean;
  celebrationActive?: boolean;
  onSelectToken: (tokenId: string) => void;
}

interface StudioColorSpec {
  highlight: string;
  mid: string;
  deep: string;
  rimBounce: string;
  outline: string;
  softWash: string;
}

const STUDIO_PALETTE: Record<PlayerColor, StudioColorSpec> = {
  RED: {
    highlight: '#FF8590',
    mid: '#E52D3C',
    deep: '#96111D',
    rimBounce: '#FCA5A5',
    outline: '#590810',
    softWash: 'rgba(229, 45, 60, 0.17)',
  },
  GREEN: {
    highlight: '#7BF2B7',
    mid: '#14B877',
    deep: '#096844',
    rimBounce: '#6EE7B7',
    outline: '#043D28',
    softWash: 'rgba(20, 184, 119, 0.17)',
  },
  YELLOW: {
    highlight: '#FFF199',
    mid: '#F2C230',
    deep: '#AD7806',
    rimBounce: '#FDE68A',
    outline: '#634204',
    softWash: 'rgba(242, 194, 48, 0.21)',
  },
  BLUE: {
    highlight: '#85CAFF',
    mid: '#2178E6',
    deep: '#104596',
    rimBounce: '#93C5FD',
    outline: '#092758',
    softWash: 'rgba(33, 120, 230, 0.17)',
  },
};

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

// Directional entry arrow points inside home-turn entry cells (50=Red, 11=Green, 24=Yellow, 37=Blue)
const ENTRY_ARROWS: Array<{ trackIndex: number; color: PlayerColor; rotation: number }> = [
  { trackIndex: 50, color: 'RED', rotation: 0 },
  { trackIndex: 11, color: 'GREEN', rotation: 90 },
  { trackIndex: 24, color: 'YELLOW', rotation: 180 },
  { trackIndex: 37, color: 'BLUE', rotation: 270 },
];

// Starting square arrows (0=Red ->, 13=Green v, 26=Yellow <-, 39=Blue ^)
const START_ARROWS: Record<number, { color: PlayerColor; rotation: number }> = {
  0: { color: 'RED', rotation: 0 },
  13: { color: 'GREEN', rotation: 90 },
  26: { color: 'YELLOW', rotation: 180 },
  39: { color: 'BLUE', rotation: 270 },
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

export const Ludo2DBoard: React.FC<Ludo2DBoardProps> = ({
  gameState,
  hopProgressOverride,
  animatingTokenId,
  selectedTokenId = null,
  landingTokenId = null,
  isRolling = false,
  capturingEffect = null,
  arrivalEffect = null,
  finishCelebration = null,
  smartMoveEnabled,
  animationsEnabled,
  celebrationActive = false,
  onSelectToken,
}) => {
  const activePlayer = gameState.players[gameState.currentTurnIndex];
  const activeColors = new Set(gameState.players.map((p) => p.color));
  const controllableSet = new Set(
    getControllableColors(gameState, activePlayer.color)
  );
  const validSet = new Set(gameState.validTokenIds);

  const tokenClusters = new Map<string, string[]>();
  const tokenCoords = new Map<
    string,
    { row: number; col: number; color: PlayerColor; progress: number; slotIndex: number }
  >();

  for (const color of COLOR_ORDER) {
    if (!activeColors.has(color)) continue;
    for (const token of gameState.tokens[color]) {
      const effProg = hopProgressOverride[token.id] ?? token.progress;
      const coord = getTokenBoardCoord(color, token.slotIndex, effProg);
      tokenCoords.set(token.id, {
        row: coord.row,
        col: coord.col,
        color,
        progress: effProg,
        slotIndex: token.slotIndex,
      });
      const key = `${coord.row.toFixed(2)},${coord.col.toFixed(2)}`;
      const list = tokenClusters.get(key) ?? [];
      list.push(token.id);
      tokenClusters.set(key, list);
    }
  }

  return (
    <svg
      viewBox="-0.62 -0.62 16.24 16.24"
      className="w-full h-full block select-none"
      role="img"
      aria-label="LUDO MASTER PRO 2.5D Game Board"
    >
      <defs>
        {/* Board Housing & Bevel Gradients */}
        <linearGradient id="chassisOuter25D" x1="8%" y1="4%" x2="92%" y2="96%">
          <stop offset="0%" stopColor="#355B9E" />
          <stop offset="48%" stopColor="#1B3261" />
          <stop offset="100%" stopColor="#091329" />
        </linearGradient>
        <linearGradient id="chassisGloss25D" x1="0%" y1="0%" x2="70%" y2="70%">
          <stop offset="0%" stopColor="rgba(255,255,255,0.2)" />
          <stop offset="50%" stopColor="rgba(255,255,255,0.03)" />
          <stop offset="100%" stopColor="rgba(255,255,255,0)" />
        </linearGradient>
        <linearGradient id="goldBezel25D" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#FFF2B2" />
          <stop offset="35%" stopColor="#F4C45E" />
          <stop offset="70%" stopColor="#C99220" />
          <stop offset="100%" stopColor="#8F6312" />
        </linearGradient>
        <linearGradient id="boardBedGroove25D" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#CFD8E6" />
          <stop offset="100%" stopColor="#E5ECF6" />
        </linearGradient>

        {/* Tile Surface Gradients */}
        <linearGradient id="tileIvory25D" x1="12%" y1="5%" x2="88%" y2="95%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="55%" stopColor="#F7FAFF" />
          <stop offset="100%" stopColor="#E3EBF5" />
        </linearGradient>
        <linearGradient id="tileStarChampagne25D" x1="10%" y1="5%" x2="90%" y2="95%">
          <stop offset="0%" stopColor="#FFFDF4" />
          <stop offset="55%" stopColor="#FBEFC4" />
          <stop offset="100%" stopColor="#E8D490" />
        </linearGradient>
        <linearGradient id="yardIvoryPlatform25D" x1="10%" y1="5%" x2="90%" y2="95%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="58%" stopColor="#F8FAFD" />
          <stop offset="100%" stopColor="#E8EFF7" />
        </linearGradient>
        <linearGradient id="socketRecess25D" x1="15%" y1="15%" x2="85%" y2="85%">
          <stop offset="0%" stopColor="#CBD5E4" />
          <stop offset="45%" stopColor="#EEF3F9" />
          <stop offset="100%" stopColor="#FFFFFF" />
        </linearGradient>

        {/* Metallic Gold Star & Medallion */}
        <linearGradient id="metallicGoldStar25D" x1="15%" y1="5%" x2="85%" y2="95%">
          <stop offset="0%" stopColor="#FEF08A" />
          <stop offset="45%" stopColor="#F4C45E" />
          <stop offset="100%" stopColor="#B88114" />
        </linearGradient>
        <radialGradient id="medallionWell25D" cx="38%" cy="30%" r="74%">
          <stop offset="0%" stopColor="#345BA3" />
          <stop offset="60%" stopColor="#172D59" />
          <stop offset="100%" stopColor="#091329" />
        </radialGradient>
        <linearGradient id="crownGold2D" x1="15%" y1="0%" x2="85%" y2="100%">
          <stop offset="0%" stopColor="#FEF3A6" />
          <stop offset="48%" stopColor="#F4C45E" />
          <stop offset="100%" stopColor="#B88114" />
        </linearGradient>

        {/* Studio Gradients Per Color (Zones, Tiles, Triangles, Pawns) */}
        {COLOR_ORDER.map((c) => {
          const spec = STUDIO_PALETTE[c];
          return (
            <React.Fragment key={`defs-${c}`}>
              <linearGradient id={`yardSlab${c}`} x1="8%" y1="4%" x2="92%" y2="96%">
                <stop offset="0%" stopColor={spec.highlight} stopOpacity="0.92" />
                <stop offset="14%" stopColor={spec.mid} />
                <stop offset="78%" stopColor={spec.mid} />
                <stop offset="100%" stopColor={spec.deep} />
              </linearGradient>
              <linearGradient id={`tileColor${c}`} x1="10%" y1="5%" x2="90%" y2="95%">
                <stop offset="0%" stopColor={spec.highlight} />
                <stop offset="28%" stopColor={spec.mid} />
                <stop offset="100%" stopColor={spec.deep} />
              </linearGradient>
              <linearGradient id={`pawnBody${c}`} x1="0%" y1="15%" x2="100%" y2="85%">
                <stop offset="0%" stopColor={spec.deep} />
                <stop offset="24%" stopColor={spec.highlight} />
                <stop offset="52%" stopColor={spec.mid} />
                <stop offset="86%" stopColor={spec.deep} />
                <stop offset="100%" stopColor={spec.rimBounce} />
              </linearGradient>
              <radialGradient id={`pawnHead${c}`} cx="32%" cy="27%" r="72%">
                <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.95" />
                <stop offset="18%" stopColor={spec.highlight} />
                <stop offset="55%" stopColor={spec.mid} />
                <stop offset="88%" stopColor={spec.deep} />
                <stop offset="100%" stopColor={spec.rimBounce} />
              </radialGradient>
            </React.Fragment>
          );
        })}

        {/* Directional Pawn & Board Relief Shadows */}
        <filter id="boardAmbientShadow" x="-10%" y="-10%" width="125%" height="125%">
          <feDropShadow dx="0" dy="0.16" stdDeviation="0.14" floodColor="#040916" floodOpacity="0.62" />
        </filter>
        <filter id="yardPlatformShadow" x="-10%" y="-10%" width="125%" height="125%">
          <feDropShadow dx="0.03" dy="0.06" stdDeviation="0.045" floodColor="#071022" floodOpacity="0.34" />
        </filter>
        <filter id="medallionShadow" x="-25%" y="-25%" width="150%" height="150%">
          <feDropShadow dx="0.02" dy="0.07" stdDeviation="0.055" floodColor="#050B18" floodOpacity="0.52" />
        </filter>
        <filter id="pawnReliefShadow" x="-40%" y="-30%" width="180%" height="180%">
          <feDropShadow dx="0.03" dy="0.065" stdDeviation="0.045" floodColor="#060C1C" floodOpacity="0.46" />
        </filter>
      </defs>

      {/* 1. Physical Board Housing: Multi-Layer Beveled Chassis + Gold Inlay + Recessed Bed */}
      <g>
        {/* Bottom Extrusion Lip for Thick Physical Slab */}
        <rect
          x="-0.54"
          y="-0.44"
          width="16.08"
          height="16.04"
          rx="0.78"
          fill="#070E1F"
          filter="url(#boardAmbientShadow)"
        />
        {/* Main Beveled Royal Sapphire Frame */}
        <rect
          x="-0.54"
          y="-0.54"
          width="16.08"
          height="16.08"
          rx="0.76"
          fill="url(#chassisOuter25D)"
          stroke="rgba(255,255,255,0.26)"
          strokeWidth="0.045"
        />
        {/* Studio Specular Sheen Across Top-Left Frame */}
        <rect
          x="-0.54"
          y="-0.54"
          width="16.08"
          height="16.08"
          rx="0.76"
          fill="url(#chassisGloss25D)"
          pointerEvents="none"
        />
        {/* Metallic Brushed Gold Inlay Border */}
        <rect
          x="-0.31"
          y="-0.31"
          width="15.62"
          height="15.62"
          rx="0.54"
          fill="none"
          stroke="url(#goldBezel25D)"
          strokeWidth="0.105"
        />
        {/* Inner Recessed Tray Lip */}
        <rect
          x="-0.15"
          y="-0.15"
          width="15.3"
          height="15.3"
          rx="0.38"
          fill="#091329"
        />
        {/* Board Tile Groove Bed (clean separation between raised cells) */}
        <rect
          x="-0.06"
          y="-0.06"
          width="15.12"
          height="15.12"
          rx="0.28"
          fill="url(#boardBedGroove25D)"
          stroke="#64748B"
          strokeWidth="0.04"
        />
      </g>

      {/* 2. Four Layered 6x6 Home Bases */}
      {YARD_DEFS.map(({ color, x, y }) => {
        const spec = STUDIO_PALETTE[color];
        const isTurn = activePlayer.color === color;
        const isControllingPartnerYard =
          gameState.mode === 'TEAM_2V2' &&
          !isTurn &&
          controllableSet.has(color) &&
          gameState.tokens[activePlayer.color].every((t) => t.progress === 56);
        const slots = YARD_SLOT_COORDS[color];
        return (
          <g key={color}>
            {/* Subtle base drop shade */}
            <rect
              x={x + 0.07}
              y={y + 0.11}
              width={5.88}
              height={5.88}
              rx={0.36}
              fill="rgba(9, 16, 34, 0.3)"
            />
            {/* Main Raised Colored Slab */}
            <rect
              x={x + 0.045}
              y={y + 0.045}
              width={5.91}
              height={5.91}
              rx={0.36}
              fill={`url(#yardSlab${color})`}
              stroke={isTurn ? '#F4C45E' : isControllingPartnerYard ? '#5EEAD4' : spec.outline}
              strokeWidth={isTurn || isControllingPartnerYard ? 0.13 : 0.055}
            />
            {/* Subtle Glossy Corner Reflection */}
            <path
              d={`M ${x + 0.4} ${y + 0.1} H ${x + 4.35} Q ${x + 1.8} ${y + 1.3} ${x + 0.1} ${y + 3.8} V ${y + 0.4} Q ${x + 0.1} ${y + 0.1} ${x + 0.4} ${y + 0.1} Z`}
              fill="rgba(255,255,255,0.14)"
              pointerEvents="none"
            />
            {/* Top-Left Bevel Specular Highlight + Inner Trim */}
            <rect
              x={x + 0.14}
              y={y + 0.14}
              width={5.72}
              height={5.72}
              rx={0.28}
              fill="none"
              stroke={
                isTurn
                  ? 'rgba(254,240,138,0.58)'
                  : isControllingPartnerYard
                    ? 'rgba(94,234,212,0.58)'
                    : 'rgba(255,255,255,0.34)'
              }
              strokeWidth={0.042}
            />
            {/* Raised Ivory Token Courtyard Platform */}
            <rect
              x={x + 0.84}
              y={y + 0.84}
              width={4.32}
              height={4.32}
              rx={0.54}
              fill="url(#yardIvoryPlatform25D)"
              stroke={spec.deep}
              strokeWidth={0.052}
              filter="url(#yardPlatformShadow)"
            />
            <rect
              x={x + 0.92}
              y={y + 0.92}
              width={4.16}
              height={4.16}
              rx={0.46}
              fill="none"
              stroke="rgba(255,255,255,0.9)"
              strokeWidth={0.036}
            />

            {/* 4 Sculpted Concave Token Sockets */}
            {slots.map((slot, sIdx) => {
              const cx = slot.col + 0.5;
              const cy = slot.row + 0.5;
              return (
                <g key={sIdx}>
                  {/* Outer chamfered colored ring */}
                  <circle
                    cx={cx}
                    cy={cy}
                    r={0.54}
                    fill={spec.softWash}
                    stroke={spec.mid}
                    strokeWidth={0.065}
                  />
                  {/* Concave recessed inner socket dish */}
                  <circle
                    cx={cx}
                    cy={cy}
                    r={0.41}
                    fill="url(#socketRecess25D)"
                    stroke="rgba(15, 23, 42, 0.14)"
                    strokeWidth={0.03}
                  />
                  {/* Subtle metallic gold inner ring */}
                  <circle
                    cx={cx}
                    cy={cy}
                    r={0.32}
                    fill="none"
                    stroke="rgba(217, 169, 74, 0.45)"
                    strokeWidth={0.025}
                  />
                </g>
              );
            })}
          </g>
        );
      })}

      {/* 3. 52 Outer Track Cells (Raised Beveled 2.5D Tiles) */}
      {OUTER_TRACK_COORDS.map((coord, idx) => {
        const startArrow = START_ARROWS[idx];
        const entryArrow = ENTRY_ARROWS.find((e) => e.trackIndex === idx);
        const isStar = STAR_TRACK_INDICES.has(idx);

        let fill = 'url(#tileIvory25D)';
        let stroke = '#B8C4D4';
        let innerHighlight = 'rgba(255,255,255,0.85)';
        if (startArrow) {
          fill = `url(#tileColor${startArrow.color})`;
          stroke = STUDIO_PALETTE[startArrow.color].outline;
          innerHighlight = 'rgba(255,255,255,0.34)';
        } else if (isStar) {
          fill = 'url(#tileStarChampagne25D)';
          stroke = '#CFA03D';
          innerHighlight = 'rgba(255,255,255,0.75)';
        }

        const tx = coord.col + 0.04;
        const ty = coord.row + 0.04;
        const tw = 0.92;
        const cx = coord.col + 0.5;
        const cy = coord.row + 0.5;

        return (
          <g key={`track-${idx}`}>
            {/* Delicate tile relief shadow */}
            <rect
              x={tx + 0.02}
              y={ty + 0.035}
              width={tw}
              height={tw}
              rx={0.13}
              fill="rgba(15, 23, 42, 0.18)"
            />
            {/* Main Tile Surface */}
            <rect
              x={tx}
              y={ty}
              width={tw}
              height={tw}
              rx={0.13}
              fill={fill}
              stroke={stroke}
              strokeWidth={0.036}
            />
            {/* Top-Left Inner Bevel Specular Edge */}
            <path
              d={`M ${tx + 0.14} ${ty + tw - 0.1} L ${tx + 0.1} ${ty + 0.12} Q ${tx + 0.1} ${ty + 0.08} ${tx + 0.14} ${ty + 0.08} L ${tx + tw - 0.12} ${ty + 0.08}`}
              fill="none"
              stroke={innerHighlight}
              strokeWidth={0.032}
              strokeLinecap="round"
            />
            {/* Bottom-Right Subtle Shade Bevel */}
            <path
              d={`M ${tx + tw - 0.08} ${ty + 0.14} L ${tx + tw - 0.08} ${ty + tw - 0.12} Q ${tx + tw - 0.08} ${ty + tw - 0.08} ${tx + tw - 0.12} ${ty + tw - 0.08} L ${tx + 0.14} ${ty + tw - 0.08}`}
              fill="none"
              stroke="rgba(15, 23, 42, 0.14)"
              strokeWidth={0.028}
              strokeLinecap="round"
            />

            {/* Starting Square Polished White Arrow */}
            {startArrow && (
              <g transform={`translate(${cx}, ${cy}) rotate(${startArrow.rotation})`}>
                <path
                  d="M-0.23 0.025 H0.17 M0.02 -0.14 L0.21 0.025 L0.02 0.185"
                  fill="none"
                  stroke="rgba(0,0,0,0.28)"
                  strokeWidth={0.11}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
                <path
                  d="M-0.23 0 H0.17 M0.02 -0.16 L0.21 0 L0.02 0.16"
                  fill="none"
                  stroke="#FFFFFF"
                  strokeWidth={0.095}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </g>
            )}

            {/* Metallic Gold Safe Zone Star */}
            {isStar && (
              <g>
                <polygon
                  points={starPoints(cx + 0.015, cy + 0.03, 0.31, 0.135)}
                  fill="rgba(113, 63, 18, 0.3)"
                />
                <polygon
                  points={starPoints(cx, cy, 0.31, 0.135)}
                  fill="url(#metallicGoldStar25D)"
                  stroke="#8C5E08"
                  strokeWidth={0.026}
                  strokeLinejoin="round"
                />
                <polygon
                  points={starPoints(cx, cy - 0.01, 0.19, 0.08)}
                  fill="rgba(255,255,255,0.38)"
                />
              </g>
            )}

            {/* Home Entry Directional Chevron */}
            {entryArrow && (
              <g transform={`translate(${cx}, ${cy}) rotate(${entryArrow.rotation})`}>
                <path
                  d="M-0.19 0.02 H0.16 M0.02 -0.12 L0.19 0.02 L0.02 0.15"
                  fill="none"
                  stroke="rgba(15,23,42,0.18)"
                  strokeWidth={0.09}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
                <path
                  d="M-0.19 0 H0.16 M0.02 -0.135 L0.19 0 L0.02 0.135"
                  fill="none"
                  stroke={STUDIO_PALETTE[entryArrow.color].mid}
                  strokeWidth={0.082}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </g>
            )}
          </g>
        );
      })}

      {/* 4. Four Colored Home Paths (Raised Beveled Player Tiles) */}
      {COLOR_ORDER.map((color) => {
        const homeRot =
          color === 'RED' ? 0 : color === 'GREEN' ? 90 : color === 'YELLOW' ? 180 : 270;
        return HOME_COLUMN_COORDS[color].map((coord, idx) => {
          const tx = coord.col + 0.04;
          const ty = coord.row + 0.04;
          const tw = 0.92;
          const cx = coord.col + 0.5;
          const cy = coord.row + 0.5;
          const spec = STUDIO_PALETTE[color];
          return (
            <g key={`hc-${color}-${idx}`}>
              <rect
                x={tx + 0.02}
                y={ty + 0.035}
                width={tw}
                height={tw}
                rx={0.13}
                fill="rgba(15, 23, 42, 0.24)"
              />
              <rect
                x={tx}
                y={ty}
                width={tw}
                height={tw}
                rx={0.13}
                fill={`url(#tileColor${color})`}
                stroke={spec.outline}
                strokeWidth={0.036}
              />
              <path
                d={`M ${tx + 0.14} ${ty + tw - 0.1} L ${tx + 0.1} ${ty + 0.12} Q ${tx + 0.1} ${ty + 0.08} ${tx + 0.14} ${ty + 0.08} L ${tx + tw - 0.12} ${ty + 0.08}`}
                fill="none"
                stroke="rgba(255,255,255,0.42)"
                strokeWidth={0.032}
                strokeLinecap="round"
              />
              <path
                d={`M ${tx + tw - 0.08} ${ty + 0.14} L ${tx + tw - 0.08} ${ty + tw - 0.12} Q ${tx + tw - 0.08} ${ty + tw - 0.08} ${tx + tw - 0.12} ${ty + tw - 0.08} L ${tx + 0.14} ${ty + tw - 0.08}`}
                fill="none"
                stroke="rgba(0,0,0,0.22)"
                strokeWidth={0.028}
                strokeLinecap="round"
              />
              {/* Subtle Homeward Directional Chevron */}
              <g transform={`translate(${cx}, ${cy}) rotate(${homeRot})`}>
                <path
                  d="M -0.09 -0.14 L 0.1 0 L -0.09 0.14"
                  fill="none"
                  stroke="rgba(255,255,255,0.28)"
                  strokeWidth={0.065}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </g>
            </g>
          );
        });
      })}

      {/* 5. Central 3x3 Four-Color Finishing Area + Layered Gold Crown Medallion */}
      <g>
        <rect
          x="6.03"
          y="6.03"
          width="2.94"
          height="2.94"
          rx="0.08"
          fill="#091329"
        />
        <polygon points="6,6 6,9 7.5,7.5" fill="url(#tileColorRED)" stroke="rgba(255,255,255,0.88)" strokeWidth={0.055} strokeLinejoin="round" />
        <polygon points="6,6 9,6 7.5,7.5" fill="url(#tileColorGREEN)" stroke="rgba(255,255,255,0.88)" strokeWidth={0.055} strokeLinejoin="round" />
        <polygon points="9,6 9,9 7.5,7.5" fill="url(#tileColorYELLOW)" stroke="rgba(255,255,255,0.88)" strokeWidth={0.055} strokeLinejoin="round" />
        <polygon points="6,9 9,9 7.5,7.5" fill="url(#tileColorBLUE)" stroke="rgba(255,255,255,0.88)" strokeWidth={0.055} strokeLinejoin="round" />

        {/* Subtle Inner Frame Around Finishing Area */}
        <rect
          x="6.04"
          y="6.04"
          width="2.92"
          height="2.92"
          fill="none"
          stroke="url(#goldBezel25D)"
          strokeWidth={0.072}
        />

        {/* Raised Royal Centerpiece Medallion */}
        <g filter="url(#medallionShadow)">
          <circle cx={7.5} cy={7.5} r={0.68} fill="url(#goldBezel25D)" stroke="#5E4008" strokeWidth={0.032} />
          <circle cx={7.5} cy={7.5} r={0.55} fill="url(#medallionWell25D)" stroke="rgba(255,255,255,0.28)" strokeWidth={0.025} />
          <circle cx={7.5} cy={7.5} r={0.47} fill="none" stroke="rgba(244,196,94,0.42)" strokeWidth={0.02} />
          {/* Delicate 8-point starburst accent lines inside medallion */}
          {[0, 45, 90, 135].map((deg) => (
            <line
              key={deg}
              x1={7.5 - Math.cos((deg * Math.PI) / 180) * 0.43}
              y1={7.5 - Math.sin((deg * Math.PI) / 180) * 0.43}
              x2={7.5 + Math.cos((deg * Math.PI) / 180) * 0.43}
              y2={7.5 + Math.sin((deg * Math.PI) / 180) * 0.43}
              stroke="rgba(244,196,94,0.16)"
              strokeWidth={0.018}
            />
          ))}
        </g>

        {/* Sculpted 5-Point Royal Metallic Gold Center Crown with Gem Inlays */}
        <g transform="translate(7.5, 7.52)">
          <path
            d="M -0.25 0.15 L -0.31 -0.12 L -0.14 0 L 0 -0.24 L 0.14 0 L 0.31 -0.12 L 0.25 0.15 Z"
            fill="url(#crownGold2D)"
            stroke="#5E4008"
            strokeWidth={0.028}
            strokeLinejoin="round"
          />
          <rect
            x={-0.25}
            y={0.14}
            width={0.5}
            height={0.082}
            rx={0.024}
            fill="url(#goldBezel25D)"
            stroke="#5E4008"
            strokeWidth={0.024}
          />
          {/* Pearl Crown Tip Gems */}
          <circle cx={-0.31} cy={-0.13} r={0.04} fill="#FEF08A" stroke="#5E4008" strokeWidth={0.018} />
          <circle cx={0} cy={-0.25} r={0.048} fill="#FEF08A" stroke="#5E4008" strokeWidth={0.018} />
          <circle cx={0.31} cy={-0.13} r={0.04} fill="#FEF08A" stroke="#5E4008" strokeWidth={0.018} />
          {/* Royal Band Jewels (Ruby, Sapphire, Emerald) */}
          <circle cx={0} cy={0.05} r={0.042} fill="#E52D3C" stroke="#5E4008" strokeWidth={0.012} />
          <circle cx={-0.12} cy={0.075} r={0.028} fill="#2178E6" stroke="#5E4008" strokeWidth={0.01} />
          <circle cx={0.12} cy={0.075} r={0.028} fill="#14B877" stroke="#5E4008" strokeWidth={0.01} />
        </g>
      </g>

      {/* 6. Premium 2.5D Glossy Ludo Pawns */}
      {Array.from(tokenCoords.entries())
        .map(([id, info]) => {
          const key = `${info.row.toFixed(2)},${info.col.toFixed(2)}`;
          const cluster = tokenClusters.get(key) ?? [id];
          const idxInCluster = cluster.indexOf(id);
          let ox = 0;
          let oy = 0;
          let scale = info.progress < 0 ? 1.1 : 1.02;
          if (cluster.length > 1 && info.progress >= 0) {
            const angle = (idxInCluster / cluster.length) * Math.PI * 2 - Math.PI / 4;
            const spread = info.progress === 56 ? 0.145 : cluster.length === 2 ? 0.185 : 0.215;
            ox = Math.cos(angle) * spread;
            oy = Math.sin(angle) * spread;
            scale = info.progress === 56 ? 0.62 : cluster.length === 2 ? 0.78 : 0.69;
          }

          const cx = info.col + 0.5 + ox;
          const cy = info.row + 0.5 + oy;

          const isValid =
            gameState.turnPhase === 'WAITING_MOVE' &&
            gameState.diceValue !== null &&
            controllableSet.has(info.color) &&
            validSet.has(id) &&
            !isRolling &&
            animatingTokenId === null &&
            selectedTokenId === null;
          const canHumanTap = isValid && !activePlayer.isComputer;

          const isSelectedOrMoving = selectedTokenId === id || animatingTokenId === id;
          const isFinishCelebrating = finishCelebration?.tokenId === id;
          const isLanding = landingTokenId === id && !isSelectedOrMoving && !isValid && !isFinishCelebrating;
          const isCapturedBurst = capturingEffect?.capturedId === id;
          const isArrival = arrivalEffect?.tokenId === id && !isFinishCelebrating;
          const isRec =
            isValid && smartMoveEnabled && gameState.recommendedTokenId === id;

          return {
            id,
            info,
            cx,
            cy,
            scale,
            isValid,
            canHumanTap,
            isSelectedOrMoving,
            isFinishCelebrating,
            isLanding,
            isCapturedBurst,
            isArrival,
            isRec,
          };
        })
        .sort((a, b) => {
          const prioA = a.isFinishCelebrating ? 4 : a.isSelectedOrMoving ? 3 : a.isValid ? 2 : a.isCapturedBurst ? 1 : 0;
          const prioB = b.isFinishCelebrating ? 4 : b.isSelectedOrMoving ? 3 : b.isValid ? 2 : b.isCapturedBurst ? 1 : 0;
          if (prioA !== prioB) return prioA - prioB;
          return a.cy - b.cy;
        })
        .map(({ id, info, cx, cy, scale, isValid, canHumanTap, isSelectedOrMoving, isFinishCelebrating, isLanding, isCapturedBurst, isArrival, isRec }) => {
          const spec = STUDIO_PALETTE[info.color];
          const pawnScale =
            scale *
            (isCapturedBurst ? 0.5 : isSelectedOrMoving ? 1.14 : isArrival ? 1.09 : 1);
          // Slight graceful vertical hop lift when actively moving between cells
          const hopLift = isSelectedOrMoving && animatingTokenId === id && animationsEnabled ? -0.11 : 0;

          return (
            <g
              key={id}
              onClick={() => {
                if (canHumanTap) onSelectToken(id);
              }}
              style={{
                transform: `translate(${cx}px, ${cy}px)`,
                transition: animationsEnabled
                  ? 'transform 115ms cubic-bezier(0.22, 1, 0.36, 1)'
                  : undefined,
                cursor: canHumanTap ? 'pointer' : 'default',
                opacity: isCapturedBurst ? 0.32 : 1,
              }}
            >
              {/* Soft selection aura under actively selected / gliding pawn */}
              {isSelectedOrMoving && (
                <ellipse
                  cx={0}
                  cy={0.28 * pawnScale}
                  rx={0.42 * pawnScale}
                  ry={0.16 * pawnScale}
                  fill={spec.mid}
                  opacity={0.28}
                />
              )}

              {/* Subtle Home Path Entry Shimmer (distinct from full Token Finish Celebration) */}
              {isArrival && (
                <g className={animationsEnabled ? 'animate-arrival-pop' : undefined}>
                  <circle
                    cx={0}
                    cy={0}
                    r={0.44 * scale}
                    fill="none"
                    stroke={spec.highlight}
                    strokeWidth={0.068 * scale}
                  />
                </g>
              )}

              {/* Special Token Finish Celebration Radial Burst & Confetti Particles */}
              {isFinishCelebrating && (
                <g pointerEvents="none">
                  <g className={animationsEnabled ? 'animate-finish-sunburst' : undefined}>
                    <circle
                      cx={0}
                      cy={0}
                      r={1.15}
                      fill="rgba(244, 196, 94, 0.22)"
                    />
                    <circle
                      cx={0}
                      cy={0}
                      r={0.85}
                      fill="none"
                      stroke="#FEF08A"
                      strokeWidth={0.09}
                    />
                    <polygon
                      points={starPoints(0, 0, 1.32, 0.56)}
                      fill="rgba(244, 196, 94, 0.34)"
                      stroke="#FEF08A"
                      strokeWidth={0.04}
                    />
                  </g>
                  {[
                    { dx: '-1.35px', dy: '-1.45px', color: '#F4C45E', star: true },
                    { dx: '1.38px', dy: '-1.35px', color: '#20B981', star: false },
                    { dx: '1.52px', dy: '0.35px', color: '#358CEB', star: true },
                    { dx: '-1.48px', dy: '0.45px', color: '#E74750', star: false },
                    { dx: '0.15px', dy: '-1.75px', color: '#FEF08A', star: true },
                    { dx: '-0.85px', dy: '-1.65px', color: '#358CEB', star: false },
                    { dx: '0.92px', dy: '-1.62px', color: '#E74750', star: true },
                    { dx: '-1.05px', dy: '1.22px', color: '#F4C45E', star: true },
                    { dx: '1.08px', dy: '1.18px', color: '#20B981', star: false },
                    { dx: '0px', dy: '1.48px', color: '#FEF08A', star: true },
                  ].map((p, pIdx) => (
                    <g
                      key={pIdx}
                      className={animationsEnabled ? 'animate-finish-particle' : undefined}
                      style={{ '--dx': p.dx, '--dy': p.dy } as React.CSSProperties}
                    >
                      {p.star ? (
                        <polygon
                          points={starPoints(0, 0, 0.21, 0.09)}
                          fill={p.color}
                          stroke="#FFFFFF"
                          strokeWidth={0.025}
                        />
                      ) : (
                        <rect
                          x={-0.11}
                          y={-0.065}
                          width={0.22}
                          height={0.13}
                          rx={0.03}
                          fill={p.color}
                          stroke="#FFFFFF"
                          strokeWidth={0.02}
                        />
                      )}
                    </g>
                  ))}
                </g>
              )}

              {/* Capture Impact Shockwave */}
              {isCapturedBurst && (
                <g className={animationsEnabled ? 'animate-capture-burst' : undefined}>
                  <circle
                    cx={0}
                    cy={0}
                    r={0.5 * scale}
                    fill="none"
                    stroke="#F87171"
                    strokeWidth={0.085 * scale}
                  />
                </g>
              )}

              {/* Pawn Vector Silhouette Group */}
              <g
                transform={`scale(${pawnScale})`}
                style={{
                  transition: animationsEnabled
                    ? 'transform 140ms cubic-bezier(0.22, 1, 0.36, 1)'
                    : undefined,
                }}
              >
                {/* Generous invisible hit area covering pawn + crown for easy tapping */}
                {isValid && (
                  <circle cx={0} cy={-0.1} r={0.58} fill="transparent" />
                )}

                {/* Crisp Golden Turn Halo on Tile for Legally Movable Pawns */}
                {isValid && (
                  <ellipse
                    cx={0}
                    cy={0.285}
                    rx={0.44}
                    ry={0.18}
                    fill={isRec ? 'rgba(254, 240, 138, 0.24)' : 'rgba(244, 196, 94, 0.16)'}
                    stroke={isRec ? '#FEF08A' : '#F4C45E'}
                    strokeWidth={0.032}
                  />
                )}

                {/* Soft Grounded Directional Contact Shadow */}
                <ellipse
                  cx={0.025}
                  cy={0.305}
                  rx={0.34}
                  ry={0.12}
                  fill="rgba(6, 12, 28, 0.44)"
                  className={isValid && animationsEnabled ? 'animate-pawn-shadow-bounce' : undefined}
                />

                {/* Bouncing / Hop-Lift / Landing-Bounce Wrapper */}
                <g
                  transform={
                    hopLift !== 0
                      ? `translate(0, ${hopLift})`
                      : isValid && !animationsEnabled
                        ? 'translate(0, -0.09)'
                        : undefined
                  }
                >
                  <g
                    className={
                      isFinishCelebrating && animationsEnabled
                        ? 'animate-finish-pawn-pop'
                        : isValid && animationsEnabled
                          ? 'animate-pawn-bounce'
                          : isLanding && animationsEnabled
                            ? 'animate-pawn-land'
                            : undefined
                    }
                  >
                    {/* 2.5D Pedestal Lower Foot Thickness Lip */}
                    <path
                      d="M -0.295 0.22
                         C -0.295 0.295, -0.165 0.355, 0 0.355
                         C 0.165 0.355, 0.295 0.295, 0.295 0.22
                         L 0.295 0.175
                         C 0.295 0.245, 0.165 0.3, 0 0.3
                         C -0.165 0.3, -0.295 0.245, -0.295 0.175 Z"
                      fill={spec.outline}
                      stroke="rgba(255,255,255,0.88)"
                      strokeWidth={0.042}
                      strokeLinejoin="round"
                    />

                    {/* Sculpted Tapered Pawn Body + Flared Pedestal Skirt */}
                    <path
                      d="M -0.295 0.205
                         C -0.295 0.125, -0.195 0.068, -0.145 -0.032
                         C -0.12 -0.082, -0.105 -0.105, -0.105 -0.132
                         L 0.105 -0.132
                         C 0.105 -0.105, 0.12 -0.082, 0.145 -0.032
                         C 0.195 0.068, 0.295 0.125, 0.295 0.205
                         C 0.295 0.268, 0.165 0.312, 0 0.312
                         C -0.165 0.312, -0.295 0.268, -0.295 0.205 Z"
                      fill={`url(#pawnBody${info.color})`}
                      stroke="rgba(255,255,255,0.88)"
                      strokeWidth={0.044}
                      strokeLinejoin="round"
                    />
                    <path
                      d="M -0.295 0.205
                         C -0.295 0.125, -0.195 0.068, -0.145 -0.032
                         C -0.12 -0.082, -0.105 -0.105, -0.105 -0.132
                         L 0.105 -0.132
                         C 0.105 -0.105, 0.12 -0.082, 0.145 -0.032
                         C 0.195 0.068, 0.295 0.125, 0.295 0.205
                         C 0.295 0.268, 0.165 0.312, 0 0.312
                         C -0.165 0.312, -0.295 0.268, -0.295 0.205 Z"
                      fill={`url(#pawnBody${info.color})`}
                      stroke={spec.outline}
                      strokeWidth={0.03}
                      strokeLinejoin="round"
                      filter="url(#pawnReliefShadow)"
                    />

                    {/* Pedestal Upper Bevel Specular Arc */}
                    <path
                      d="M -0.22 0.215 C -0.12 0.258, 0.12 0.258, 0.22 0.215"
                      fill="none"
                      stroke="rgba(255,255,255,0.52)"
                      strokeWidth={0.025}
                      strokeLinecap="round"
                    />

                    {/* Left Flank Glossy Reflection Ribbon */}
                    <path
                      d="M -0.168 0.17 C -0.14 0.085, -0.085 0.005, -0.062 -0.085"
                      fill="none"
                      stroke="rgba(255,255,255,0.44)"
                      strokeWidth={0.04}
                      strokeLinecap="round"
                    />

                    {/* Stepped Torus Neck Collar Ring */}
                    <ellipse
                      cx={0}
                      cy={-0.11}
                      rx={0.155}
                      ry={0.048}
                      fill={`url(#pawnBody${info.color})`}
                      stroke={spec.outline}
                      strokeWidth={0.026}
                    />
                    <path
                      d="M -0.1 -0.12 C -0.03 -0.136, 0.03 -0.136, 0.1 -0.12"
                      fill="none"
                      stroke="rgba(255,255,255,0.58)"
                      strokeWidth={0.02}
                      strokeLinecap="round"
                    />

                    {/* Smooth 3D-Look Spherical Head */}
                    <circle
                      cx={0}
                      cy={-0.24}
                      r={0.182}
                      fill={`url(#pawnHead${info.color})`}
                      stroke="rgba(255,255,255,0.9)"
                      strokeWidth={0.044}
                    />
                    <circle
                      cx={0}
                      cy={-0.24}
                      r={0.182}
                      fill={`url(#pawnHead${info.color})`}
                      stroke={spec.outline}
                      strokeWidth={0.028}
                    />

                    {/* Glossy Upper Specular Crescent + Pinpoint Glint */}
                    <ellipse
                      cx={-0.062}
                      cy={-0.305}
                      rx={0.068}
                      ry={0.038}
                      transform="rotate(-26 -0.062 -0.305)"
                      fill="#FFFFFF"
                      opacity={0.72}
                    />
                    <circle
                      cx={-0.085}
                      cy={-0.322}
                      r={0.021}
                      fill="#FFFFFF"
                      opacity={0.92}
                    />

                    {/* Subtle Token Number Badge when Legally Movable */}
                    {isValid && (
                      <text
                        x={0}
                        y={0.18}
                        textAnchor="middle"
                        fontSize={0.18}
                        fontWeight="800"
                        fill="#FFFFFF"
                        stroke={spec.outline}
                        strokeWidth={0.024}
                        paintOrder="stroke"
                      >
                        {info.slotIndex + 1}
                      </text>
                    )}

                    {/* Rotating Golden Crown directly above every legally movable pawn's head */}
                    {isValid && (
                      <g transform="translate(0, -0.575)">
                        <g className={animationsEnabled ? 'animate-crown-spin' : undefined}>
                          <rect x={-0.16} y={-0.16} width={0.32} height={0.32} fill="transparent" />
                          <path
                            d="M -0.105 0.06 L -0.13 -0.06 L -0.055 -0.002 L 0 -0.114 L 0.055 -0.002 L 0.13 -0.06 L 0.105 0.06 Z"
                            fill="none"
                            stroke="#FFFFFF"
                            strokeWidth={0.04}
                            strokeLinejoin="round"
                          />
                          <rect
                            x={-0.105}
                            y={0.056}
                            width={0.21}
                            height={0.038}
                            rx={0.014}
                            fill="none"
                            stroke="#FFFFFF"
                            strokeWidth={0.034}
                          />
                          <path
                            d="M -0.105 0.06 L -0.13 -0.06 L -0.055 -0.002 L 0 -0.114 L 0.055 -0.002 L 0.13 -0.06 L 0.105 0.06 Z"
                            fill="url(#crownGold2D)"
                            stroke="#713F12"
                            strokeWidth={0.022}
                            strokeLinejoin="round"
                          />
                          <rect
                            x={-0.105}
                            y={0.056}
                            width={0.21}
                            height={0.038}
                            rx={0.014}
                            fill="url(#crownGold2D)"
                            stroke="#713F12"
                            strokeWidth={0.02}
                          />
                          <circle cx={-0.13} cy={-0.062} r={0.023} fill="#FEF08A" stroke="#713F12" strokeWidth={0.015} />
                          <circle cx={0} cy={-0.116} r={0.026} fill="#FEF08A" stroke="#713F12" strokeWidth={0.015} />
                          <circle cx={0.13} cy={-0.062} r={0.023} fill="#FEF08A" stroke="#713F12" strokeWidth={0.015} />
                          <circle cx={0} cy={0.018} r={0.024} fill={isRec ? '#FFFFFF' : '#D92B3A'} stroke="#713F12" strokeWidth={0.011} />
                          <circle cx={-0.058} cy={0.03} r={0.016} fill="#2574D9" />
                          <circle cx={0.058} cy={0.03} r={0.016} fill="#16A36E" />
                        </g>
                      </g>
                    )}
                  </g>
                </g>
              </g>
            </g>
          );
        })}

      {/* Lightweight 2D Celebration Accents on Win */}
      {celebrationActive && (
        <g pointerEvents="none">
          {[
            [2.4, 2.4, '#F4C45E'],
            [12.6, 2.4, '#16A36E'],
            [2.4, 12.6, '#2574D9'],
            [12.6, 12.6, '#D92B3A'],
            [7.5, 1.5, '#F4C45E'],
            [7.5, 13.5, '#F4C45E'],
          ].map(([sx, sy, scolor], i) => (
            <polygon
              key={i}
              points={starPoints(Number(sx), Number(sy), 0.36, 0.15)}
              fill={String(scolor)}
              stroke="#FFFFFF"
              strokeWidth={0.03}
            />
          ))}
        </g>
      )}
    </svg>
  );
};
