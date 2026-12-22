export type PlayerColor = 'RED' | 'GREEN' | 'YELLOW' | 'BLUE';

export type GameMode =
  | 'VS_COMPUTER'
  | 'DUO_AI'
  | 'DUO_LOCAL'
  | 'LOCAL_MULTIPLAYER'
  | 'TEAM_2V2'
  | 'TOURNAMENT'
  | 'LUCKY_7'
  | 'PASS_AND_PLAY'; // kept for backwards compatibility with saved matches

export type TeamControlMode = 'UNLOCK_PARTNER' | 'FULL_CONTROL';

export type DiceMode = 'STANDARD_RANDOM' | 'LUCKY_DICE';

export type AiDifficulty = 'EASY' | 'MEDIUM' | 'HARD';

export type GraphicsQuality = 'LOW' | 'MEDIUM' | 'HIGH';

export type AppLanguage = 'EN' | 'HI' | 'ES' | 'BN';

export type AppScreen =
  | 'SPLASH'
  | 'HOME'
  | 'MODE_SELECT'
  | 'DUO_MODE'
  | 'TEAM_MODE'
  | 'PLAYER_SELECT'
  | 'TOURNAMENT'
  | 'LUCKY_7'
  | 'PROFILE'
  | 'GAME_BOARD'
  | 'WINNER';

export type TurnPhase = 'WAITING_ROLL' | 'WAITING_MOVE' | 'ANIMATING' | 'GAME_OVER';

export interface TokenState {
  id: string;
  color: PlayerColor;
  slotIndex: number; // 0..3 within player's 4 tokens
  /**
   * -1 = inside home yard
   * 0..50 = outer 52-cell main track (relative to color's start square)
   * 51..55 = colored home column
   * 56 = finished in center home
   */
  progress: number;
}

export interface PlayerConfig {
  color: PlayerColor;
  name: string;
  isComputer: boolean;
  avatarId?: number;
  customAvatarPath?: string | null;
  playerId?: string;
}

export interface SeatProfile {
  color: PlayerColor;
  playerId: string;
  name: string;
  avatarId: number;
  customAvatarPath: string | null;
  isCustom: boolean;
}

export interface PlayerStats {
  captures: number;
  sixesRolled: number;
  tokensHome: number;
  finishOrder: number | null; // 1 = 1st place, 2 = 2nd, etc.
}

export type SoundCategoryId =
  | 'diceRoll'
  | 'diceResult'
  | 'buttonClick'
  | 'tokenMove'
  | 'tokenCapture'
  | 'safeZone'
  | 'stationEntry'
  | 'humanPlayerComplete'
  | 'turnNotify'
  | 'victory'
  | 'backgroundMusic';

export type SoundLibraryPreset = 'classic' | 'modern' | 'premium' | 'custom';

export interface CategorySoundConfig {
  preset: SoundLibraryPreset;
  customFileName: string | null;
  volume: number; // 0..1
  muted: boolean;
}

export interface UserProfile {
  name: string;
  avatarId: number;
  customAvatarPath?: string | null;
  coins: number;
  xp: number;
  matchesPlayed: number;
  matchesWon: number;
  tournamentsWon: number;
  totalCaptures: number;
}

export interface TournamentParticipant {
  name: string;
  isComputer: boolean;
  avatarId: number;
  customAvatarPath?: string | null;
  playerId?: string;
}

export interface TournamentMatchInfo {
  matchId: string;
  stage: 'SEMI_1' | 'SEMI_2' | 'FINAL';
  playerA: TournamentParticipant;
  playerB: TournamentParticipant;
  winnerName: string | null;
  winnerSide?: 'A' | 'B' | null;
}

export interface TournamentBracket {
  id: string;
  difficulty: AiDifficulty;
  semi1: TournamentMatchInfo;
  semi2: TournamentMatchInfo;
  finalMatch: TournamentMatchInfo | null;
  championName: string | null;
  championSide?: 'A' | 'B' | null;
  rewardClaimed: boolean;
}

export interface GameSettings {
  sfxEnabled: boolean;
  musicEnabled: boolean;
  masterVolume: number; // 0..1
  masterMuted: boolean;
  sfxVolume: number; // 0..1
  musicVolume: number; // 0..1
  soundStudio: Record<SoundCategoryId, CategorySoundConfig>;
  studioTheme: 'dark' | 'light';
  vibrationVisualEnabled: boolean;
  vibrationEnabled: boolean;
  threeSixesForfeit: boolean;
  autoMoveSingleOption: boolean;
  aiSpeed: 'NORMAL' | 'FAST';
  progressiveLuckyDice: boolean;
  showDiceProbability: boolean;
  smartMoveAssistant: boolean;
  graphicsQuality: GraphicsQuality;
  animationsEnabled: boolean;
  language: AppLanguage;
}

export interface GameState {
  matchId: string;
  mode: GameMode;
  difficulty: AiDifficulty;
  players: PlayerConfig[];
  tokens: Record<PlayerColor, TokenState[]>;
  stats: Record<PlayerColor, PlayerStats>;
  missCounters: Record<PlayerColor, number>;
  recommendedTokenId: string | null;
  lucky7Meter: Record<PlayerColor, number>;
  lucky7BonusCoinsEarned: number;
  tournamentStage?: 'SEMI_1' | 'SEMI_2' | 'FINAL';
  teamControlMode?: TeamControlMode;
  diceMode?: DiceMode;
  winningTeam?: 1 | 2 | null;
  currentTurnIndex: number;
  turnPhase: TurnPhase;
  diceValue: number | null;
  consecutiveSixes: number;
  validTokenIds: string[];
  turnCount: number;
  lastEventMessage: string;
  winnerColor: PlayerColor | null;
  finishedOrder: PlayerColor[];
  humanFinishedOrder?: PlayerColor[];
  tokenStationZones?: Record<string, PlayerColor | null>;
  updatedAt: number;
}

export interface HumanCompletionEvent {
  color: PlayerColor;
  rank: number;
  name: string;
  avatarId?: number;
  customAvatarPath?: string | null;
}

export interface MoveOutcome {
  nextState: GameState;
  deployed: boolean;
  capturedToken: { color: PlayerColor; id: string } | null;
  landedOnSafeSquare: boolean;
  reachedHome: boolean;
  extraTurn: boolean;
  matchFinished: boolean;
  lucky7Triggered: boolean;
  enteredOpponentStationZone: PlayerColor | null;
  humanPlayerJustFinished: HumanCompletionEvent | null;
}
