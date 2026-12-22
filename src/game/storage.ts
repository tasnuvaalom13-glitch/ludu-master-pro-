import { deriveTokenStationZones } from './ludoEngine';
import {
  createDefaultSeatProfiles,
  defaultSeatAvatarId,
  defaultSeatName,
  sanitizePlayerName,
} from './playerProfileUtils';
import type {
  AiDifficulty,
  CategorySoundConfig,
  GameSettings,
  GameState,
  PlayerColor,
  SeatProfile,
  SoundCategoryId,
  TournamentBracket,
  UserProfile,
} from './types';

const SETTINGS_KEY = 'ludo_master_pro_settings_v2';
const LEGACY_SETTINGS_KEY = 'ludo_master_pro_settings_v1';
const SAVED_MATCH_KEY = 'ludo_master_pro_saved_match_v1';
const PROFILE_KEY = 'ludo_master_pro_profile_v1';
const SEAT_PROFILES_KEY = 'ludo_master_pro_seat_profiles_v1';
const TOURNAMENT_KEY = 'ludo_master_pro_tournament_v1';

export const SOUND_CATEGORIES: SoundCategoryId[] = [
  'diceRoll',
  'diceResult',
  'buttonClick',
  'tokenMove',
  'tokenCapture',
  'safeZone',
  'stationEntry',
  'humanPlayerComplete',
  'turnNotify',
  'victory',
  'backgroundMusic',
];

export function createDefaultSoundStudio(): Record<
  SoundCategoryId,
  CategorySoundConfig
> {
  return SOUND_CATEGORIES.reduce(
    (acc, id) => {
      acc[id] = {
        preset: 'classic',
        customFileName: null,
        volume: 1,
        muted: false,
      };
      return acc;
    },
    {} as Record<SoundCategoryId, CategorySoundConfig>
  );
}

export const DEFAULT_SETTINGS: GameSettings = {
  sfxEnabled: true,
  musicEnabled: true,
  masterVolume: 1,
  masterMuted: false,
  sfxVolume: 0.85,
  musicVolume: 0.5,
  soundStudio: createDefaultSoundStudio(),
  studioTheme: 'dark',
  vibrationVisualEnabled: true,
  vibrationEnabled: true,
  threeSixesForfeit: true,
  autoMoveSingleOption: false,
  aiSpeed: 'NORMAL',
  progressiveLuckyDice: true,
  showDiceProbability: true,
  smartMoveAssistant: true,
  graphicsQuality: 'HIGH',
  animationsEnabled: true,
  language: 'EN',
};

export const DEFAULT_PROFILE: UserProfile = {
  name: 'Player 1',
  avatarId: 0,
  customAvatarPath: null,
  coins: 500,
  xp: 120,
  matchesPlayed: 0,
  matchesWon: 0,
  tournamentsWon: 0,
  totalCaptures: 0,
};

export function normalizeDifficulty(raw: unknown): AiDifficulty {
  if (raw === 'EASY' || raw === 'CASUAL') return 'EASY';
  if (raw === 'MEDIUM') return 'MEDIUM';
  return 'HARD';
}

export function getLevelFromXp(xp: number): {
  level: number;
  currentLevelXp: number;
  nextLevelXp: number;
  progressPct: number;
} {
  const safeXp = Math.max(0, Math.floor(xp));
  const perLevel = 250;
  const level = 1 + Math.floor(safeXp / perLevel);
  const currentLevelXp = safeXp % perLevel;
  return {
    level,
    currentLevelXp,
    nextLevelXp: perLevel,
    progressPct: Math.min(100, Math.round((currentLevelXp / perLevel) * 100)),
  };
}

export function loadSettings(): GameSettings {
  try {
    const raw =
      localStorage.getItem(SETTINGS_KEY) ?? localStorage.getItem(LEGACY_SETTINGS_KEY);
    if (!raw) return DEFAULT_SETTINGS;
    const parsed = JSON.parse(raw) as Partial<GameSettings> & {
      soundEnabled?: boolean;
    };

    const defaultStudio = createDefaultSoundStudio();
    const mergedStudio = { ...defaultStudio };
    if (parsed.soundStudio) {
      for (const id of SOUND_CATEGORIES) {
        if (parsed.soundStudio[id]) {
          mergedStudio[id] = {
            ...defaultStudio[id],
            ...parsed.soundStudio[id],
          };
        }
      }
    }

    return {
      ...DEFAULT_SETTINGS,
      ...parsed,
      sfxEnabled:
        typeof parsed.sfxEnabled === 'boolean'
          ? parsed.sfxEnabled
          : typeof parsed.soundEnabled === 'boolean'
            ? parsed.soundEnabled
            : DEFAULT_SETTINGS.sfxEnabled,
      vibrationEnabled:
        typeof parsed.vibrationEnabled === 'boolean'
          ? parsed.vibrationEnabled
          : typeof parsed.vibrationVisualEnabled === 'boolean'
            ? parsed.vibrationVisualEnabled
            : DEFAULT_SETTINGS.vibrationEnabled,
      soundStudio: mergedStudio,
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

export function saveSettings(settings: GameSettings): void {
  try {
    localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
  } catch {
    // Ignore storage quota errors
  }
}

export function resetGameplayAndAudioSettings(): GameSettings {
  const fresh: GameSettings = {
    ...DEFAULT_SETTINGS,
    soundStudio: createDefaultSoundStudio(),
  };
  saveSettings(fresh);
  return fresh;
}

export function loadProfile(): UserProfile {
  try {
    const raw = localStorage.getItem(PROFILE_KEY);
    if (!raw) return DEFAULT_PROFILE;
    const parsed = JSON.parse(raw) as Partial<UserProfile>;
    const rawName = typeof parsed.name === 'string' ? parsed.name.trim() : '';
    const resolvedName =
      rawName && rawName !== 'Champion'
        ? sanitizePlayerName(rawName, DEFAULT_PROFILE.name)
        : DEFAULT_PROFILE.name;
    return {
      ...DEFAULT_PROFILE,
      ...parsed,
      name: resolvedName,
      avatarId:
        typeof parsed.avatarId === 'number'
          ? ((Math.floor(parsed.avatarId) % 12) + 12) % 12
          : DEFAULT_PROFILE.avatarId,
      customAvatarPath:
        typeof parsed.customAvatarPath === 'string' && parsed.customAvatarPath.trim().length > 0
          ? parsed.customAvatarPath
          : null,
      coins: typeof parsed.coins === 'number' ? Math.max(0, parsed.coins) : DEFAULT_PROFILE.coins,
      xp: typeof parsed.xp === 'number' ? Math.max(0, parsed.xp) : DEFAULT_PROFILE.xp,
    };
  } catch {
    return DEFAULT_PROFILE;
  }
}

export function saveProfile(profile: UserProfile): void {
  try {
    const sanitized: UserProfile = {
      ...profile,
      name: sanitizePlayerName(profile.name, DEFAULT_PROFILE.name),
      customAvatarPath: profile.customAvatarPath ?? null,
    };
    localStorage.setItem(PROFILE_KEY, JSON.stringify(sanitized));
    // Keep RED primary seat synchronized with UserProfile
    const seats = loadSeatProfiles(sanitized);
    seats.RED = {
      color: 'RED',
      playerId: 'player_red',
      name: sanitized.name,
      avatarId: sanitized.avatarId,
      customAvatarPath: sanitized.customAvatarPath ?? null,
      isCustom:
        Boolean(sanitized.customAvatarPath) ||
        sanitized.name !== defaultSeatName('RED') ||
        sanitized.avatarId !== defaultSeatAvatarId('RED'),
    };
    localStorage.setItem(SEAT_PROFILES_KEY, JSON.stringify(seats));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadSeatProfiles(profileOverride?: UserProfile): Record<PlayerColor, SeatProfile> {
  const baseProfile = profileOverride ?? loadProfile();
  const defaults = createDefaultSeatProfiles(
    baseProfile.name,
    baseProfile.avatarId,
    baseProfile.customAvatarPath ?? null
  );
  try {
    const raw = localStorage.getItem(SEAT_PROFILES_KEY);
    if (!raw) return defaults;
    const parsed = JSON.parse(raw) as Partial<Record<PlayerColor, Partial<SeatProfile>>>;
    const result = { ...defaults };
    for (const color of ['RED', 'GREEN', 'YELLOW', 'BLUE'] as PlayerColor[]) {
      const entry = parsed[color];
      if (!entry) continue;
      const cleanName = sanitizePlayerName(entry.name, defaultSeatName(color));
      const cleanAvatar =
        typeof entry.avatarId === 'number'
          ? ((Math.floor(entry.avatarId) % 12) + 12) % 12
          : defaultSeatAvatarId(color);
      const cleanCustom =
        typeof entry.customAvatarPath === 'string' && entry.customAvatarPath.trim().length > 0
          ? entry.customAvatarPath
          : null;
      result[color] = {
        color,
        playerId: entry.playerId || `player_${color.toLowerCase()}`,
        name: cleanName,
        avatarId: cleanAvatar,
        customAvatarPath: cleanCustom,
        isCustom:
          typeof entry.isCustom === 'boolean'
            ? entry.isCustom
            : Boolean(cleanCustom) ||
              cleanName !== defaultSeatName(color) ||
              cleanAvatar !== defaultSeatAvatarId(color),
      };
    }
    return result;
  } catch {
    return defaults;
  }
}

export function saveSeatProfiles(seats: Record<PlayerColor, SeatProfile>): void {
  try {
    const sanitized = { ...seats };
    for (const color of ['RED', 'GREEN', 'YELLOW', 'BLUE'] as PlayerColor[]) {
      const s = sanitized[color];
      if (!s) continue;
      const cleanName = sanitizePlayerName(s.name, defaultSeatName(color));
      sanitized[color] = {
        ...s,
        color,
        playerId: s.playerId || `player_${color.toLowerCase()}`,
        name: cleanName,
        avatarId: ((Math.floor(s.avatarId) % 12) + 12) % 12,
        customAvatarPath: s.customAvatarPath ?? null,
      };
    }
    localStorage.setItem(SEAT_PROFILES_KEY, JSON.stringify(sanitized));
    // Keep UserProfile synchronized with RED seat
    const red = sanitized.RED;
    if (red) {
      const currentProfile = loadProfile();
      const syncedProfile: UserProfile = {
        ...currentProfile,
        name: red.name,
        avatarId: red.avatarId,
        customAvatarPath: red.customAvatarPath ?? null,
      };
      localStorage.setItem(PROFILE_KEY, JSON.stringify(syncedProfile));
    }
  } catch {
    // Ignore storage quota errors
  }
}

export function loadSavedMatch(): GameState | null {
  try {
    const raw = localStorage.getItem(SAVED_MATCH_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as GameState;
    if (!parsed || parsed.turnPhase === 'GAME_OVER' || !parsed.players?.length) {
      return null;
    }
    const normalizedPhase =
      parsed.turnPhase === 'ANIMATING'
        ? parsed.diceValue !== null
          ? 'WAITING_MOVE'
          : 'WAITING_ROLL'
        : parsed.turnPhase;
    const sanitizedPlayers = parsed.players.map((p) => ({
      ...p,
      name: sanitizePlayerName(p.name, defaultSeatName(p.color)),
      avatarId: p.avatarId ?? defaultSeatAvatarId(p.color),
      customAvatarPath: p.customAvatarPath ?? null,
      playerId: p.playerId ?? `player_${p.color.toLowerCase()}`,
    }));
    const finishedOrder = Array.isArray(parsed.finishedOrder) ? parsed.finishedOrder : [];
    const humanColorSet = new Set(
      sanitizedPlayers.filter((p) => !p.isComputer).map((p) => p.color)
    );
    const savedHumanFinished = Array.isArray(parsed.humanFinishedOrder)
      ? parsed.humanFinishedOrder.filter((c) => humanColorSet.has(c))
      : [];
    const normalizedHumanFinished: PlayerColor[] = [];
    for (const c of savedHumanFinished) {
      if (!normalizedHumanFinished.includes(c)) normalizedHumanFinished.push(c);
    }
    // Backfill completed humans from older saves in finishedOrder order first
    for (const c of finishedOrder) {
      if (humanColorSet.has(c) && !normalizedHumanFinished.includes(c)) {
        normalizedHumanFinished.push(c);
      }
    }
    // Also detect any human who already has all 4 tokens home in older saves
    for (const p of sanitizedPlayers) {
      if (
        !p.isComputer &&
        !normalizedHumanFinished.includes(p.color) &&
        parsed.tokens?.[p.color]?.length === 4 &&
        parsed.tokens[p.color].every((t) => t.progress === 56)
      ) {
        normalizedHumanFinished.push(p.color);
      }
    }

    return {
      ...parsed,
      players: sanitizedPlayers,
      turnPhase: normalizedPhase,
      difficulty: normalizeDifficulty(parsed.difficulty),
      finishedOrder,
      humanFinishedOrder: normalizedHumanFinished,
      missCounters: parsed.missCounters ?? {
        RED: 0,
        GREEN: 0,
        YELLOW: 0,
        BLUE: 0,
      },
      lucky7Meter: parsed.lucky7Meter ?? {
        RED: 0,
        GREEN: 0,
        YELLOW: 0,
        BLUE: 0,
      },
      lucky7BonusCoinsEarned: parsed.lucky7BonusCoinsEarned ?? 0,
      recommendedTokenId: parsed.recommendedTokenId ?? null,
      tokenStationZones: parsed.tokens
        ? deriveTokenStationZones(parsed.tokens)
        : {},
    };
  } catch {
    return null;
  }
}

export function saveMatch(state: GameState): void {
  try {
    if (state.turnPhase === 'GAME_OVER') {
      localStorage.removeItem(SAVED_MATCH_KEY);
      return;
    }
    localStorage.setItem(SAVED_MATCH_KEY, JSON.stringify(state));
  } catch {
    // Ignore storage quota errors
  }
}

export function clearSavedMatch(): void {
  try {
    localStorage.removeItem(SAVED_MATCH_KEY);
  } catch {
    // Ignore storage errors
  }
}

export function loadTournamentBracket(): TournamentBracket | null {
  try {
    const raw = localStorage.getItem(TOURNAMENT_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as TournamentBracket;
  } catch {
    return null;
  }
}

export function saveTournamentBracket(bracket: TournamentBracket | null): void {
  try {
    if (!bracket) {
      localStorage.removeItem(TOURNAMENT_KEY);
      return;
    }
    localStorage.setItem(TOURNAMENT_KEY, JSON.stringify(bracket));
  } catch {
    // Ignore storage errors
  }
}
