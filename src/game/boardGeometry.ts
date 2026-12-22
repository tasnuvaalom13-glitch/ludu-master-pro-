import type { PlayerColor } from './types';

export interface GridCoord {
  row: number;
  col: number;
}

export const COLOR_ORDER: PlayerColor[] = ['RED', 'GREEN', 'YELLOW', 'BLUE'];

export const COLOR_START_OFFSET: Record<PlayerColor, number> = {
  RED: 0,
  GREEN: 13,
  YELLOW: 26,
  BLUE: 39,
};

/**
 * Global indices (0..51) on the main outer track that are safe from capture.
 * Includes the 4 colored Start Squares (0, 13, 26, 39) and 4 Star Squares (8, 21, 34, 47).
 */
export const SAFE_TRACK_INDICES = new Set<number>([0, 8, 13, 21, 26, 34, 39, 47]);
export const STAR_TRACK_INDICES = new Set<number>([8, 21, 34, 47]);

/**
 * 52-cell clockwise outer track on a 15x15 Ludo grid (0-indexed rows and cols).
 */
export const OUTER_TRACK_COORDS: GridCoord[] = [
  // Red arm (moving right) -> index 0..4
  { row: 6, col: 1 }, // 0: RED START
  { row: 6, col: 2 },
  { row: 6, col: 3 },
  { row: 6, col: 4 },
  { row: 6, col: 5 },
  // Up top arm left col -> index 5..10
  { row: 5, col: 6 },
  { row: 4, col: 6 },
  { row: 3, col: 6 },
  { row: 2, col: 6 }, // 8: STAR SAFE
  { row: 1, col: 6 },
  { row: 0, col: 6 },
  // Top middle -> index 11
  { row: 0, col: 7 },
  // Down top arm right col -> index 12..17
  { row: 0, col: 8 },
  { row: 1, col: 8 }, // 13: GREEN START
  { row: 2, col: 8 },
  { row: 3, col: 8 },
  { row: 4, col: 8 },
  { row: 5, col: 8 },
  // Right arm top row -> index 18..23
  { row: 6, col: 9 },
  { row: 6, col: 10 },
  { row: 6, col: 11 },
  { row: 6, col: 12 }, // 21: STAR SAFE
  { row: 6, col: 13 },
  { row: 6, col: 14 },
  // Right middle -> index 24
  { row: 7, col: 14 },
  // Right arm bottom row -> index 25..30
  { row: 8, col: 14 },
  { row: 8, col: 13 }, // 26: YELLOW START
  { row: 8, col: 12 },
  { row: 8, col: 11 },
  { row: 8, col: 10 },
  { row: 8, col: 9 },
  // Down bottom arm right col -> index 31..36
  { row: 9, col: 8 },
  { row: 10, col: 8 },
  { row: 11, col: 8 },
  { row: 12, col: 8 }, // 34: STAR SAFE
  { row: 13, col: 8 },
  { row: 14, col: 8 },
  // Bottom middle -> index 37
  { row: 14, col: 7 },
  // Up bottom arm left col -> index 38..43
  { row: 14, col: 6 },
  { row: 13, col: 6 }, // 39: BLUE START
  { row: 12, col: 6 },
  { row: 11, col: 6 },
  { row: 10, col: 6 },
  { row: 9, col: 6 },
  // Left arm bottom row -> index 44..49
  { row: 8, col: 5 },
  { row: 8, col: 4 },
  { row: 8, col: 3 },
  { row: 8, col: 2 }, // 47: STAR SAFE
  { row: 8, col: 1 },
  { row: 8, col: 0 },
  // Left middle -> index 50
  { row: 7, col: 0 },
  // Top-left connector -> index 51
  { row: 6, col: 0 },
];

export const HOME_COLUMN_COORDS: Record<PlayerColor, GridCoord[]> = {
  RED: [
    { row: 7, col: 1 },
    { row: 7, col: 2 },
    { row: 7, col: 3 },
    { row: 7, col: 4 },
    { row: 7, col: 5 },
  ],
  GREEN: [
    { row: 1, col: 7 },
    { row: 2, col: 7 },
    { row: 3, col: 7 },
    { row: 4, col: 7 },
    { row: 5, col: 7 },
  ],
  YELLOW: [
    { row: 7, col: 13 },
    { row: 7, col: 12 },
    { row: 7, col: 11 },
    { row: 7, col: 10 },
    { row: 7, col: 9 },
  ],
  BLUE: [
    { row: 13, col: 7 },
    { row: 12, col: 7 },
    { row: 11, col: 7 },
    { row: 10, col: 7 },
    { row: 9, col: 7 },
  ],
};

/**
 * Fractional coordinates (in 0..15 space) for the 4 token slots inside each 6x6 home yard.
 */
export const YARD_SLOT_COORDS: Record<PlayerColor, GridCoord[]> = {
  RED: [
    { row: 1.75, col: 1.75 },
    { row: 1.75, col: 3.25 },
    { row: 3.25, col: 1.75 },
    { row: 3.25, col: 3.25 },
  ],
  GREEN: [
    { row: 1.75, col: 10.75 },
    { row: 1.75, col: 12.25 },
    { row: 3.25, col: 10.75 },
    { row: 3.25, col: 12.25 },
  ],
  YELLOW: [
    { row: 10.75, col: 10.75 },
    { row: 10.75, col: 12.25 },
    { row: 12.25, col: 10.75 },
    { row: 12.25, col: 12.25 },
  ],
  BLUE: [
    { row: 10.75, col: 1.75 },
    { row: 10.75, col: 3.25 },
    { row: 12.25, col: 1.75 },
    { row: 12.25, col: 3.25 },
  ],
};

/**
 * Fractional coordinates inside each player's triangle in the 3x3 center home (rows 6..9, cols 6..9).
 */
export const FINISHED_TRIANGLE_COORDS: Record<PlayerColor, GridCoord> = {
  RED: { row: 7.0, col: 6.15 },
  GREEN: { row: 6.15, col: 7.0 },
  YELLOW: { row: 7.0, col: 7.85 },
  BLUE: { row: 7.85, col: 7.0 },
};

export function getGlobalTrackIndex(color: PlayerColor, progress: number): number | null {
  if (progress < 0 || progress > 50) return null;
  return (COLOR_START_OFFSET[color] + progress) % 52;
}

/**
 * Maps a 52-cell outer track index (0..51) to its strictly-open Station Zone
 * computed from COLOR_START_OFFSET in normal clockwise movement order, excluding
 * both boundary token-entry cells:
 * - RED: 1..12    (after RED entry 0, before GREEN entry 13)
 * - GREEN: 14..25 (after GREEN entry 13, before YELLOW entry 26)
 * - YELLOW: 27..38 (after YELLOW entry 26, before BLUE entry 39)
 * - BLUE: 40..51  (after BLUE entry 39, before RED entry 0)
 * Token-entry cells (0, 13, 26, 39) return null.
 */
export function getStationZoneForTrackIndex(
  trackIndex: number | null
): PlayerColor | null {
  if (trackIndex === null) return null;
  const idx = ((trackIndex % 52) + 52) % 52;
  const ordered = [...COLOR_ORDER].sort(
    (a, b) => COLOR_START_OFFSET[a] - COLOR_START_OFFSET[b]
  );
  for (let i = 0; i < ordered.length; i++) {
    const owner = ordered[i];
    const start = COLOR_START_OFFSET[owner];
    const nextStart = COLOR_START_OFFSET[ordered[(i + 1) % ordered.length]];
    const zoneLength = (nextStart - start + 52) % 52;
    const offsetFromStart = (idx - start + 52) % 52;
    if (offsetFromStart === 0) return null; // Token-entry cell excluded
    if (offsetFromStart > 0 && offsetFromStart < zoneLength) {
      return owner;
    }
  }
  return null;
}

/**
 * Returns the Station Zone for a token at the given progress, or null when in Home Yard (-1),
 * Colored Home Column (51..55), or Finished (56).
 */
export function getTokenStationZone(
  color: PlayerColor,
  progress: number
): PlayerColor | null {
  return getStationZoneForTrackIndex(getGlobalTrackIndex(color, progress));
}

export function getTokenBoardCoord(
  color: PlayerColor,
  slotIndex: number,
  progress: number
): GridCoord {
  if (progress < 0) {
    return YARD_SLOT_COORDS[color][slotIndex];
  }
  if (progress <= 50) {
    const trackIndex = (COLOR_START_OFFSET[color] + progress) % 52;
    return OUTER_TRACK_COORDS[trackIndex];
  }
  if (progress <= 55) {
    return HOME_COLUMN_COORDS[color][progress - 51];
  }
  return FINISHED_TRIANGLE_COORDS[color];
}

export const COLOR_META: Record<
  PlayerColor,
  {
    label: string;
    primary: string;
    dark: string;
    light: string;
    softBg: string;
    ring: string;
    text: string;
  }
> = {
  RED: {
    label: 'Ruby Red',
    primary: '#E74750',
    dark: '#A3262E',
    light: '#F58E94',
    softBg: 'rgba(231, 71, 80, 0.16)',
    ring: 'ring-[#E74750]',
    text: 'text-[#F58E94]',
  },
  GREEN: {
    label: 'Emerald Green',
    primary: '#20B981',
    dark: '#127853',
    light: '#7CE0B8',
    softBg: 'rgba(32, 185, 129, 0.16)',
    ring: 'ring-[#20B981]',
    text: 'text-[#7CE0B8]',
  },
  YELLOW: {
    label: 'Royal Yellow',
    primary: '#F5C842',
    dark: '#B88A14',
    light: '#FAE187',
    softBg: 'rgba(245, 200, 66, 0.16)',
    ring: 'ring-[#F5C842]',
    text: 'text-[#F4C45E]',
  },
  BLUE: {
    label: 'Sapphire Blue',
    primary: '#358CEB',
    dark: '#1B58A6',
    light: '#87BFF5',
    softBg: 'rgba(53, 140, 235, 0.16)',
    ring: 'ring-[#358CEB]',
    text: 'text-[#87BFF5]',
  },
};
