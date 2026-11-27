import type {
  AiDifficulty,
  CategorySoundConfig,
  GameSettings,
  GameState,
  SoundCategoryId,
  TournamentBracket,
  UserProfile,
} from './types';

const SETTINGS_KEY = 'ludo_master_pro_settings_v2';
const LEGACY_SETTINGS_KEY = 'ludo_master_pro_settings_v1';
const SAVED_MATCH_KEY = 'ludo_master_pro_saved_match_v1';
const PROFILE_KEY = 'ludo_master_pro_profile_v1';
const TOURNAMENT_KEY = 'ludo_master_pro_tournament_v1';

export const SOUND_CATEGORIES: SoundCategoryId[] = [
  'diceRoll',
  'diceResult',
  'buttonClick',
  'tokenMove',
  'tokenCapture',
  'safeZone',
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
    return {
      ...DEFAULT_PROFILE,
      ...parsed,
      name:
        typeof parsed.name === 'string' &&
        parsed.name.trim().length > 0 &&
        parsed.name.trim() !== 'Champion'
          ? parsed.name.slice(0, 18)
          : DEFAULT_PROFILE.name,
      coins: typeof parsed.coins === 'number' ? Math.max(0, parsed.coins) : DEFAULT_PROFILE.coins,
      xp: typeof parsed.xp === 'number' ? Math.max(0, parsed.xp) : DEFAULT_PROFILE.xp,
    };
  } catch {
    return DEFAULT_PROFILE;
  }
}

export function saveProfile(profile: UserProfile): void {
  try {
    localStorage.setItem(PROFILE_KEY, JSON.stringify(profile));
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
    return {
      ...parsed,
      turnPhase: normalizedPhase,
      difficulty: normalizeDifficulty(parsed.difficulty),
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
