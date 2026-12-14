import type { PlayerColor, SeatProfile } from './types';

export const MAX_PLAYER_NAME_LENGTH = 12;

export function defaultSeatName(color: PlayerColor): string {
  switch (color) {
    case 'RED':
      return 'Player 1';
    case 'GREEN':
      return 'Player 2';
    case 'YELLOW':
      return 'Player 3';
    case 'BLUE':
      return 'Player 4';
  }
}

export function defaultSeatAvatarId(color: PlayerColor): number {
  switch (color) {
    case 'RED':
      return 0;
    case 'GREEN':
      return 2;
    case 'YELLOW':
      return 4;
    case 'BLUE':
      return 6;
  }
}

export function createDefaultSeatProfiles(
  primaryName = 'Player 1',
  primaryAvatarId = 0,
  primaryCustomAvatar: string | null = null
): Record<PlayerColor, SeatProfile> {
  return {
    RED: {
      color: 'RED',
      playerId: 'player_red',
      name: sanitizePlayerName(primaryName, 'Player 1'),
      avatarId: primaryAvatarId,
      customAvatarPath: primaryCustomAvatar,
      isCustom:
        Boolean(primaryCustomAvatar) ||
        (primaryName.trim().length > 0 && primaryName.trim() !== 'Player 1'),
    },
    GREEN: {
      color: 'GREEN',
      playerId: 'player_green',
      name: 'Player 2',
      avatarId: 2,
      customAvatarPath: null,
      isCustom: false,
    },
    YELLOW: {
      color: 'YELLOW',
      playerId: 'player_yellow',
      name: 'Player 3',
      avatarId: 4,
      customAvatarPath: null,
      isCustom: false,
    },
    BLUE: {
      color: 'BLUE',
      playerId: 'player_blue',
      name: 'Player 4',
      avatarId: 6,
      customAvatarPath: null,
      isCustom: false,
    },
  };
}

/**
 * Supports English, numbers, Bangla, and international Unicode scripts.
 * Trims leading/trailing spaces, enforces 12-character max length,
 * and returns the non-empty fallback when blank.
 */
export function sanitizePlayerName(
  raw: string | undefined | null,
  fallback = 'Player 1'
): string {
  const trimmed = (raw ?? '').trim();
  if (!trimmed) {
    return Array.from(fallback.trim()).slice(0, MAX_PLAYER_NAME_LENGTH).join('') || 'Player 1';
  }
  const capped = Array.from(trimmed).slice(0, MAX_PLAYER_NAME_LENGTH).join('').trimEnd();
  return capped || Array.from(fallback.trim()).slice(0, MAX_PLAYER_NAME_LENGTH).join('') || 'Player 1';
}

export function limitDraftPlayerName(raw: string): string {
  const singleLine = raw.replace(/[\r\n]/g, '');
  return Array.from(singleLine).slice(0, MAX_PLAYER_NAME_LENGTH).join('');
}

export function getDraftNameLength(raw: string): number {
  return Array.from(raw).length;
}

export function isDraftNameBlank(raw: string): boolean {
  return raw.trim().length === 0;
}

export function hasDuplicatePlayerName(
  candidateName: string,
  otherNames: string[]
): boolean {
  const normalized = candidateName.trim().toLowerCase();
  if (!normalized) return false;
  return otherNames.some((n) => n.trim().toLowerCase() === normalized);
}
