import {
  COLOR_ORDER,
  SAFE_TRACK_INDICES,
  getGlobalTrackIndex,
  getTokenStationZone,
} from './boardGeometry';
import {
  defaultSeatAvatarId,
  defaultSeatName,
  sanitizePlayerName,
} from './playerProfileUtils';
import type {
  AiDifficulty,
  DiceMode,
  GameMode,
  GameSettings,
  GameState,
  MoveOutcome,
  PlayerColor,
  PlayerConfig,
  PlayerStats,
  SeatProfile,
  TeamControlMode,
  TokenState,
  TournamentBracket,
  UserProfile,
} from './types';

export function getPartnerColor(color: PlayerColor): PlayerColor {
  if (color === 'RED') return 'YELLOW';
  if (color === 'YELLOW') return 'RED';
  if (color === 'GREEN') return 'BLUE';
  return 'GREEN';
}

export function getTeamId(color: PlayerColor): 1 | 2 {
  return color === 'RED' || color === 'YELLOW' ? 1 : 2;
}

export function getTeamColors(teamId: 1 | 2): [PlayerColor, PlayerColor] {
  return teamId === 1 ? ['RED', 'YELLOW'] : ['GREEN', 'BLUE'];
}

export function isSameTeam(
  state: Pick<GameState, 'mode'>,
  a: PlayerColor,
  b: PlayerColor
): boolean {
  if (a === b) return true;
  if (state.mode !== 'TEAM_2V2') return false;
  return getTeamId(a) === getTeamId(b);
}

export function hasFinishedAllOwnTokens(
  state: Pick<GameState, 'tokens'>,
  color: PlayerColor
): boolean {
  return state.tokens[color].every((t) => t.progress === 56);
}

export function formatOrdinal(rank: number): string {
  const n = Math.max(1, Math.floor(rank));
  const mod100 = n % 100;
  if (mod100 >= 11 && mod100 <= 13) return `${n}th`;
  switch (n % 10) {
    case 1:
      return `${n}st`;
    case 2:
      return `${n}nd`;
    case 3:
      return `${n}rd`;
    default:
      return `${n}th`;
  }
}

export function getHumanFinishRank(
  state: Pick<GameState, 'players' | 'humanFinishedOrder'>,
  color: PlayerColor
): number | null {
  const player = state.players.find((p) => p.color === color);
  if (!player || player.isComputer) return null;
  const idx = (state.humanFinishedOrder ?? []).indexOf(color);
  return idx >= 0 ? idx + 1 : null;
}

export function getTeamTokensHomeCount(
  state: Pick<GameState, 'tokens'>,
  teamId: 1 | 2
): number {
  const [c1, c2] = getTeamColors(teamId);
  return (
    state.tokens[c1].filter((t) => t.progress === 56).length +
    state.tokens[c2].filter((t) => t.progress === 56).length
  );
}

export function getControllableColors(
  state: Pick<GameState, 'mode' | 'teamControlMode' | 'tokens'>,
  activeColor: PlayerColor
): PlayerColor[] {
  if (state.mode !== 'TEAM_2V2') {
    return [activeColor];
  }
  const partner = getPartnerColor(activeColor);
  const controlMode = state.teamControlMode ?? 'UNLOCK_PARTNER';
  if (controlMode === 'FULL_CONTROL') {
    return [activeColor, partner];
  }
  // UNLOCK_PARTNER: strictly own tokens until all 4 personal tokens reach Home (56)
  return hasFinishedAllOwnTokens(state, activeColor) ? [partner] : [activeColor];
}

export function buildDefaultTeamPlayers(
  userProfile?: UserProfile,
  seatProfiles?: Record<PlayerColor, SeatProfile>
): PlayerConfig[] {
  const redSeat = seatProfiles?.RED;
  const greenSeat = seatProfiles?.GREEN;
  const yellowSeat = seatProfiles?.YELLOW;
  const blueSeat = seatProfiles?.BLUE;

  const customProfileName =
    userProfile?.name?.trim() &&
    userProfile.name.trim() !== 'Champion' &&
    userProfile.name.trim() !== 'Player 1'
      ? sanitizePlayerName(userProfile.name, 'Player 1')
      : null;

  return [
    {
      color: 'RED',
      name: redSeat
        ? sanitizePlayerName(redSeat.name, 'Player 1')
        : customProfileName ?? 'Player 1',
      isComputer: false,
      avatarId: redSeat ? redSeat.avatarId : userProfile ? userProfile.avatarId : 0,
      customAvatarPath:
        redSeat?.customAvatarPath ?? userProfile?.customAvatarPath ?? null,
      playerId: redSeat?.playerId ?? 'player_red',
    },
    {
      color: 'GREEN',
      name:
        greenSeat && greenSeat.isCustom
          ? sanitizePlayerName(greenSeat.name, 'Opponent 1')
          : 'Opponent 1',
      isComputer: false,
      avatarId: greenSeat ? greenSeat.avatarId : 2,
      customAvatarPath: greenSeat?.customAvatarPath ?? null,
      playerId: greenSeat?.playerId ?? 'player_green',
    },
    {
      color: 'YELLOW',
      name:
        yellowSeat && yellowSeat.isCustom
          ? sanitizePlayerName(yellowSeat.name, 'Partner 1')
          : 'Partner 1',
      isComputer: false,
      avatarId: yellowSeat ? yellowSeat.avatarId : 4,
      customAvatarPath: yellowSeat?.customAvatarPath ?? null,
      playerId: yellowSeat?.playerId ?? 'player_yellow',
    },
    {
      color: 'BLUE',
      name:
        blueSeat && blueSeat.isCustom
          ? sanitizePlayerName(blueSeat.name, 'Opponent 2')
          : 'Opponent 2',
      isComputer: false,
      avatarId: blueSeat ? blueSeat.avatarId : 6,
      customAvatarPath: blueSeat?.customAvatarPath ?? null,
      playerId: blueSeat?.playerId ?? 'player_blue',
    },
  ];
}

/**
 * Progressive Lucky Dice probability of rolling a 6 based on consecutive non-6 misses.
 * Fair and identical for both human and computer players.
 */
export function getSixProbability(consecutiveMisses: number): number {
  const misses = Math.max(0, Math.floor(consecutiveMisses));
  if (misses === 0) return 1 / 6; // 16.67%
  if (misses === 1) return 0.2;   // 20.00%
  if (misses === 2) return 0.25;  // 25.00%
  if (misses === 3) return 1 / 3; // 33.33%
  if (misses === 4) return 0.5;   // 50.00%
  return 0.6;                     // 60.00% for 5+ misses
}

function secureRandomUnit(): number {
  if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') {
    const buf = new Uint32Array(1);
    crypto.getRandomValues(buf);
    return buf[0] / 4294967296;
  }
  return Math.random();
}

/**
 * Unbiased uniform integer in [0, maxExclusive) using rejection sampling
 * on 32-bit crypto random values to eliminate modulo bias.
 */
export function secureRandomInt(maxExclusive: number): number {
  if (maxExclusive <= 1) return 0;
  if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') {
    const range = 0x100000000;
    const limit = range - (range % maxExclusive);
    const buf = new Uint32Array(1);
    let r = 0;
    do {
      crypto.getRandomValues(buf);
      r = buf[0];
    } while (r >= limit);
    return r % maxExclusive;
  }
  return Math.floor(Math.random() * maxExclusive);
}

/**
 * Rolls a 1..6 die using Progressive Lucky Dice when enabled, or exact uniform 1/6 otherwise.
 * Identical rules apply to human and computer players with zero player-based bias.
 */
export function rollProgressiveDie(
  consecutiveMisses: number,
  progressiveEnabled: boolean,
  randomFn?: () => number
): { value: number; sixProbability: number } {
  if (!progressiveEnabled) {
    const value = randomFn
      ? Math.min(6, Math.max(1, Math.floor(Math.min(0.999999999, Math.max(0, randomFn())) * 6) + 1))
      : secureRandomInt(6) + 1;
    return { value, sixProbability: 1 / 6 };
  }

  const sixProb = getSixProbability(consecutiveMisses);
  const unit = randomFn ? randomFn() : secureRandomUnit();
  const r = Math.min(0.999999999, Math.max(0, unit));

  if (r < sixProb) {
    return { value: 6, sixProbability: sixProb };
  }

  const nonSixSpan = 1 - sixProb;
  const bucket = Math.floor(((r - sixProb) / nonSixSpan) * 5);
  const value = Math.min(5, Math.max(1, bucket + 1));
  return { value, sixProbability: sixProb };
}

/**
 * Resolves which of the two existing dice modes applies to the current match.
 * If the match stored a diceMode selection at setup, it stays consistent for the entire match.
 */
export function isLuckyDiceActive(
  state: Pick<GameState, 'diceMode'>,
  settings: Pick<GameSettings, 'progressiveLuckyDice'>
): boolean {
  if (state.diceMode === 'STANDARD_RANDOM') return false;
  if (state.diceMode === 'LUCKY_DICE') return true;
  return settings.progressiveLuckyDice;
}

export function buildDefaultPlayers(
  playerCount: 2 | 3 | 4,
  mode: GameMode,
  userProfile?: UserProfile,
  seatProfiles?: Record<PlayerColor, SeatProfile>
): PlayerConfig[] {
  const activeColors: PlayerColor[] =
    playerCount === 2
      ? ['RED', 'YELLOW']
      : playerCount === 3
        ? ['RED', 'GREEN', 'YELLOW']
        : ['RED', 'GREEN', 'YELLOW', 'BLUE'];

  const isAiMode =
    mode === 'VS_COMPUTER' || mode === 'DUO_AI' || mode === 'LUCKY_7' || mode === 'TOURNAMENT';

  const customProfileName =
    userProfile?.name?.trim() &&
    userProfile.name.trim() !== 'Champion' &&
    userProfile.name.trim() !== 'Player 1'
      ? sanitizePlayerName(userProfile.name, 'Player 1')
      : null;

  return activeColors.map((color, idx) => {
    const isBot = isAiMode && idx > 0;
    const seat = seatProfiles?.[color];
    const neutralName = `Player ${idx + 1}`;
    const resolvedName = seat
      ? seat.isCustom || idx === 0
        ? sanitizePlayerName(seat.name, neutralName)
        : neutralName
      : idx === 0 && !isBot && customProfileName
        ? customProfileName
        : neutralName;
    const resolvedAvatarId = seat
      ? seat.avatarId
      : idx === 0 && !isBot && userProfile
        ? userProfile.avatarId
        : defaultSeatAvatarId(color);
    const resolvedCustomAvatar = seat
      ? seat.customAvatarPath
      : idx === 0 && !isBot && userProfile
        ? (userProfile.customAvatarPath ?? null)
        : null;
    return {
      color,
      name: resolvedName,
      isComputer: isBot,
      avatarId: resolvedAvatarId,
      customAvatarPath: resolvedCustomAvatar,
      playerId: seat?.playerId ?? `player_${color.toLowerCase()}`,
    };
  });
}

export function createInitialGameState(
  players: PlayerConfig[],
  mode: GameMode,
  difficulty: AiDifficulty,
  tournamentStage?: 'SEMI_1' | 'SEMI_2' | 'FINAL',
  randomIntFn: (maxExclusive: number) => number = secureRandomInt,
  teamControlMode?: TeamControlMode,
  diceMode?: DiceMode
): GameState {
  const sanitizedPlayers: PlayerConfig[] = players.map((p) => ({
    ...p,
    name: sanitizePlayerName(p.name, defaultSeatName(p.color)),
    avatarId: p.avatarId ?? defaultSeatAvatarId(p.color),
    customAvatarPath: p.customAvatarPath ?? null,
    playerId: p.playerId ?? `player_${p.color.toLowerCase()}`,
  }));

  const tokens: Record<PlayerColor, TokenState[]> = {
    RED: [],
    GREEN: [],
    YELLOW: [],
    BLUE: [],
  };

  const stats: Record<PlayerColor, PlayerStats> = {
    RED: { captures: 0, sixesRolled: 0, tokensHome: 0, finishOrder: null },
    GREEN: { captures: 0, sixesRolled: 0, tokensHome: 0, finishOrder: null },
    YELLOW: { captures: 0, sixesRolled: 0, tokensHome: 0, finishOrder: null },
    BLUE: { captures: 0, sixesRolled: 0, tokensHome: 0, finishOrder: null },
  };

  for (const color of COLOR_ORDER) {
    tokens[color] = [0, 1, 2, 3].map((slotIndex) => ({
      id: `${color}_${slotIndex}`,
      color,
      slotIndex,
      progress: -1,
    }));
  }

  let randomizedPlayers: PlayerConfig[];
  if (mode === 'TEAM_2V2') {
    // Preserve clockwise seating [RED, GREEN, YELLOW, BLUE] so teammates are opposite
    // and turns always alternate Team 1 -> Team 2 -> Team 1 -> Team 2, while rotating
    // the starting seat uniformly (25% chance each) for fair first-turn selection.
    const clockwise = COLOR_ORDER.map((c) => sanitizedPlayers.find((p) => p.color === c)).filter(
      (p): p is PlayerConfig => Boolean(p)
    );
    const ordered = clockwise.length === 4 ? clockwise : [...sanitizedPlayers];
    const startOffset = ordered.length > 0 ? randomIntFn(ordered.length) : 0;
    randomizedPlayers = [
      ...ordered.slice(startOffset),
      ...ordered.slice(0, startOffset),
    ];
  } else {
    // Unbiased Fisher-Yates shuffle gives every player exact 1/N chance to start first
    // and randomizes the turn order independently on every new match.
    randomizedPlayers = [...sanitizedPlayers];
    for (let i = randomizedPlayers.length - 1; i > 0; i--) {
      const j = randomIntFn(i + 1);
      const tmp = randomizedPlayers[i];
      randomizedPlayers[i] = randomizedPlayers[j];
      randomizedPlayers[j] = tmp;
    }
  }

  return {
    matchId: `match_${Date.now()}_${secureRandomInt(100000)}`,
    mode,
    difficulty,
    players: randomizedPlayers,
    tokens,
    stats,
    missCounters: { RED: 0, GREEN: 0, YELLOW: 0, BLUE: 0 },
    recommendedTokenId: null,
    lucky7Meter: { RED: 0, GREEN: 0, YELLOW: 0, BLUE: 0 },
    lucky7BonusCoinsEarned: 0,
    tournamentStage,
    teamControlMode: mode === 'TEAM_2V2' ? (teamControlMode ?? 'UNLOCK_PARTNER') : undefined,
    diceMode,
    winningTeam: null,
    currentTurnIndex: 0,
    turnPhase: 'WAITING_ROLL',
    diceValue: null,
    consecutiveSixes: 0,
    validTokenIds: [],
    turnCount: 1,
    lastEventMessage: `${randomizedPlayers[0].name} rolls first`,
    winnerColor: null,
    finishedOrder: [],
    humanFinishedOrder: [],
    tokenStationZones: deriveTokenStationZones(tokens),
    updatedAt: Date.now(),
  };
}

export function deriveTokenStationZones(
  tokens: Record<PlayerColor, TokenState[]>
): Record<string, PlayerColor | null> {
  const map: Record<string, PlayerColor | null> = {};
  for (const color of COLOR_ORDER) {
    for (const tok of tokens[color] ?? []) {
      map[tok.id] = getTokenStationZone(tok.color, tok.progress);
    }
  }
  return map;
}

export function detectStationZoneStep(
  tokenColor: PlayerColor,
  oldProgress: number,
  newProgress: number,
  previousZone: PlayerColor | null
): { entryStep: number | null; enteredZone: PlayerColor | null } {
  if (oldProgress < 0) {
    return { entryStep: null, enteredZone: null };
  }
  let runningZone: PlayerColor | null =
    previousZone ?? getTokenStationZone(tokenColor, oldProgress);
  let entryStep: number | null = null;
  let enteredZone: PlayerColor | null = null;
  for (let step = oldProgress + 1; step <= newProgress; step++) {
    const stepZone = getTokenStationZone(tokenColor, step);
    if (stepZone !== runningZone) {
      if (stepZone !== null && stepZone !== tokenColor && enteredZone === null) {
        entryStep = step;
        enteredZone = stepZone;
      }
      runningZone = stepZone;
    }
  }
  return { entryStep, enteredZone };
}

export function createTournamentBracket(
  userProfile: UserProfile,
  difficulty: AiDifficulty
): TournamentBracket {
  return {
    id: `tour_${Date.now()}`,
    difficulty,
    semi1: {
      matchId: `semi1_${Date.now()}`,
      stage: 'SEMI_1',
      playerA: {
        name: sanitizePlayerName(userProfile.name, 'Player 1'),
        isComputer: false,
        avatarId: userProfile.avatarId,
        customAvatarPath: userProfile.customAvatarPath ?? null,
        playerId: 'player_red',
      },
      playerB: {
        name: 'Bot Sapphire',
        isComputer: true,
        avatarId: 3,
        customAvatarPath: null,
        playerId: 'tour_bot_sapphire',
      },
      winnerName: null,
      winnerSide: null,
    },
    semi2: {
      matchId: `semi2_${Date.now()}`,
      stage: 'SEMI_2',
      playerA: {
        name: 'Bot Emerald',
        isComputer: true,
        avatarId: 4,
        customAvatarPath: null,
        playerId: 'tour_bot_emerald',
      },
      playerB: {
        name: 'Bot Royal',
        isComputer: true,
        avatarId: 5,
        customAvatarPath: null,
        playerId: 'tour_bot_royal',
      },
      winnerName: null,
      winnerSide: null,
    },
    finalMatch: null,
    championName: null,
    championSide: null,
    rewardClaimed: false,
  };
}

export function getValidTokenIds(
  state: GameState,
  color: PlayerColor,
  diceValue: number
): string[] {
  const controllable = getControllableColors(state, color);
  const valid: string[] = [];
  for (const c of controllable) {
    for (const token of state.tokens[c]) {
      if (token.progress === 56) continue;
      if (token.progress === -1) {
        if (diceValue === 6) valid.push(token.id);
      } else if (token.progress + diceValue <= 56) {
        valid.push(token.id);
      }
    }
  }
  return valid;
}

export function getNextActivePlayerIndex(
  state: GameState,
  fromIndex: number,
  finishedOrder: PlayerColor[],
  humanFinishedOrder: PlayerColor[] = state.humanFinishedOrder ?? []
): number {
  const total = state.players.length;
  if (state.mode === 'TEAM_2V2') {
    // In 2v2 Team Mode, all 4 players remain in turn rotation until an entire team finishes all 8 tokens
    return (fromIndex + 1) % total;
  }
  for (let offset = 1; offset <= total; offset++) {
    const candidateIdx = (fromIndex + offset) % total;
    const candidate = state.players[candidateIdx];
    const isCompletedHuman =
      !candidate.isComputer &&
      (humanFinishedOrder.includes(candidate.color) ||
        hasFinishedAllOwnTokens(state, candidate.color));
    if (!finishedOrder.includes(candidate.color) && !isCompletedHuman) {
      return candidateIdx;
    }
  }
  return fromIndex;
}

function findTokenAcrossColors(
  tokens: Record<PlayerColor, TokenState[]>,
  tokenId: string
): TokenState | undefined {
  for (const color of COLOR_ORDER) {
    const found = tokens[color].find((t) => t.id === tokenId);
    if (found) return found;
  }
  return undefined;
}

/**
 * Evaluates a candidate token move tactically for Smart Move Recommendation & Hard/Medium AI.
 */
export function scoreTokenMove(
  state: GameState,
  _activeColor: PlayerColor,
  token: TokenState,
  diceValue: number
): number {
  const tokenColor = token.color;
  const oldProgress = token.progress;
  const newProgress = oldProgress === -1 ? 0 : oldProgress + diceValue;
  let score = 0;

  // 1. Finishing a token into Center Home
  if (newProgress === 56) score += 135;

  // 2. Entering the safe colored Home Column
  if (oldProgress <= 50 && newProgress >= 51 && newProgress < 56) score += 82;

  // 3. Capturing an opposing team token on an unprotected square (never teammates)
  const newTrack = getGlobalTrackIndex(tokenColor, newProgress);
  if (newTrack !== null && !SAFE_TRACK_INDICES.has(newTrack)) {
    for (const opp of state.players) {
      if (isSameTeam(state, tokenColor, opp.color)) continue;
      const hitsOpponent = state.tokens[opp.color].some(
        (ot) => getGlobalTrackIndex(opp.color, ot.progress) === newTrack
      );
      if (hitsOpponent) {
        score += 105;
        break;
      }
    }
  }

  // 4. Deploying a new token out of Yard
  if (oldProgress === -1) score += 62;

  // 5. Landing on a Star or Start safe square
  if (newTrack !== null && SAFE_TRACK_INDICES.has(newTrack)) score += 45;

  // 6. Caution when leaving an existing safe square or stepping into an opponent's 1..6 range
  const oldTrack = getGlobalTrackIndex(tokenColor, oldProgress);
  if (oldTrack !== null && SAFE_TRACK_INDICES.has(oldTrack)) {
    score -= 12;
  }

  if (newTrack !== null && !SAFE_TRACK_INDICES.has(newTrack)) {
    for (const opp of state.players) {
      if (isSameTeam(state, tokenColor, opp.color)) continue;
      for (const ot of state.tokens[opp.color]) {
        const oppTrack = getGlobalTrackIndex(opp.color, ot.progress);
        if (oppTrack === null) continue;
        const dist = (newTrack - oppTrack + 52) % 52;
        if (dist >= 1 && dist <= 6) {
          score -= 26;
        }
      }
    }
  }

  // 7. Slight preference for advancing the leading piece
  score += newProgress * 0.45;
  return score;
}

export function computeSmartMoveRecommendation(
  state: GameState,
  color: PlayerColor,
  diceValue: number,
  validTokenIds: string[]
): string | null {
  if (validTokenIds.length === 0) return null;
  if (validTokenIds.length === 1) return validTokenIds[0];

  let bestId = validTokenIds[0];
  let bestScore = -Infinity;

  for (const id of validTokenIds) {
    const token = findTokenAcrossColors(state.tokens, id);
    if (!token) continue;
    const score = scoreTokenMove(state, color, token, diceValue);
    if (score > bestScore) {
      bestScore = score;
      bestId = id;
    }
  }

  return bestId;
}

export function applyDiceRoll(
  state: GameState,
  rolledValue: number,
  settings: GameSettings
): { nextState: GameState; autoAdvanceTurn: boolean } {
  const activePlayer = state.players[state.currentTurnIndex];
  const color = activePlayer.color;
  const newSixesCount = rolledValue === 6 ? state.consecutiveSixes + 1 : 0;

  // Update per-player Progressive Lucky Dice miss counter identically for humans & AI
  const updatedMissCounters: Record<PlayerColor, number> = {
    ...state.missCounters,
    [color]: rolledValue === 6 ? 0 : (state.missCounters?.[color] ?? 0) + 1,
  };

  const nextStats: Record<PlayerColor, PlayerStats> = {
    ...state.stats,
    [color]: {
      ...state.stats[color],
      sixesRolled: state.stats[color].sixesRolled + (rolledValue === 6 ? 1 : 0),
    },
  };

  // Three consecutive 6s rule
  if (settings.threeSixesForfeit && newSixesCount >= 3) {
    const nextIdx = getNextActivePlayerIndex(
      state,
      state.currentTurnIndex,
      state.finishedOrder
    );
    return {
      autoAdvanceTurn: true,
      nextState: {
        ...state,
        stats: nextStats,
        missCounters: updatedMissCounters,
        recommendedTokenId: null,
        diceValue: rolledValue,
        consecutiveSixes: 0,
        validTokenIds: [],
        turnPhase: 'WAITING_ROLL',
        currentTurnIndex: nextIdx,
        turnCount: state.turnCount + 1,
        lastEventMessage: `${activePlayer.name} rolled three 6s — turn passed`,
        updatedAt: Date.now(),
      },
    };
  }

  const validTokenIds = getValidTokenIds(state, color, rolledValue);

  if (validTokenIds.length === 0) {
    const nextIdx = getNextActivePlayerIndex(
      state,
      state.currentTurnIndex,
      state.finishedOrder
    );
    return {
      autoAdvanceTurn: true,
      nextState: {
        ...state,
        stats: nextStats,
        missCounters: updatedMissCounters,
        recommendedTokenId: null,
        diceValue: rolledValue,
        consecutiveSixes: 0,
        validTokenIds: [],
        turnPhase: 'WAITING_ROLL',
        currentTurnIndex: nextIdx,
        turnCount: state.turnCount + 1,
        lastEventMessage: `${activePlayer.name} rolled ${rolledValue} — no legal moves`,
        updatedAt: Date.now(),
      },
    };
  }

  const recommendedTokenId =
    !activePlayer.isComputer && settings.smartMoveAssistant
      ? computeSmartMoveRecommendation(state, color, rolledValue, validTokenIds)
      : null;

  return {
    autoAdvanceTurn: false,
    nextState: {
      ...state,
      stats: nextStats,
      missCounters: updatedMissCounters,
      recommendedTokenId,
      diceValue: rolledValue,
      consecutiveSixes: newSixesCount,
      validTokenIds,
      turnPhase: 'WAITING_MOVE',
      lastEventMessage: `${activePlayer.name} rolled ${rolledValue}`,
      updatedAt: Date.now(),
    },
  };
}

export function executeTokenMove(state: GameState, tokenId: string): MoveOutcome {
  const activePlayer = state.players[state.currentTurnIndex];
  const moverColor = activePlayer.color;
  const diceValue = state.diceValue ?? 0;
  const controllableColors = getControllableColors(state, moverColor);

  const updatedTokens: Record<PlayerColor, TokenState[]> = {
    RED: state.tokens.RED.map((t) => ({ ...t })),
    GREEN: state.tokens.GREEN.map((t) => ({ ...t })),
    YELLOW: state.tokens.YELLOW.map((t) => ({ ...t })),
    BLUE: state.tokens.BLUE.map((t) => ({ ...t })),
  };

  let targetToken: TokenState | undefined;
  for (const c of controllableColors) {
    const found = updatedTokens[c].find((t) => t.id === tokenId);
    if (found) {
      targetToken = found;
      break;
    }
  }
  if (!targetToken) {
    throw new Error(`Token ${tokenId} not found or not controllable by ${moverColor}`);
  }
  const isLegalMove =
    targetToken.progress !== 56 &&
    (targetToken.progress === -1
      ? diceValue === 6
      : diceValue > 0 && targetToken.progress + diceValue <= 56);
  if (!isLegalMove) {
    throw new Error(`Token ${tokenId} is not a legal move for ${moverColor} with roll ${diceValue}`);
  }

  const tokenColor = targetToken.color;
  const movingPartnerToken = tokenColor !== moverColor;

  const wasInYard = targetToken.progress === -1;
  const oldProgress = targetToken.progress;
  const newProgress = wasInYard ? 0 : oldProgress + diceValue;
  const prevZone = getTokenStationZone(tokenColor, oldProgress);
  const { enteredZone: enteredOpponentStationZone } = detectStationZoneStep(
    tokenColor,
    oldProgress,
    newProgress,
    prevZone
  );
  targetToken.progress = newProgress;

  const deployed = wasInYard;
  const reachedHome = oldProgress < 56 && newProgress === 56;
  let capturedToken: { color: PlayerColor; id: string } | null = null;

  // Check captures on main outer track (0..50) if not on a safe square (never capture teammates!)
  const landingTrackIndex = getGlobalTrackIndex(tokenColor, newProgress);
  const landedOnSafeSquare =
    landingTrackIndex !== null && SAFE_TRACK_INDICES.has(landingTrackIndex);
  if (landingTrackIndex !== null && !landedOnSafeSquare) {
    for (const opponent of state.players) {
      if (isSameTeam(state, tokenColor, opponent.color)) continue;
      for (const oppToken of updatedTokens[opponent.color]) {
        const oppTrack = getGlobalTrackIndex(opponent.color, oppToken.progress);
        if (oppTrack === landingTrackIndex) {
          oppToken.progress = -1;
          capturedToken = { color: opponent.color, id: oppToken.id };
          break;
        }
      }
      if (capturedToken) break;
    }
  }

  const updatedStationZones: Record<string, PlayerColor | null> =
    deriveTokenStationZones(updatedTokens);

  // Lucky 7 Offline mode bonus meter: increments by +1 on moves, +2 on captures/safe zones/6s
  const prevMeter = state.lucky7Meter?.[moverColor] ?? 0;
  let nextMeter = prevMeter;
  let lucky7Triggered = false;
  let bonusCoinsDelta = 0;

  if (state.mode === 'LUCKY_7') {
    const gain =
      (capturedToken ? 2 : 0) +
      (landedOnSafeSquare && !deployed ? 2 : 0) +
      (diceValue === 6 ? 2 : 1);
    nextMeter = prevMeter + gain;
    if (nextMeter >= 7) {
      lucky7Triggered = true;
      nextMeter = nextMeter - 7;
      if (!activePlayer.isComputer) {
        bonusCoinsDelta = 25;
      }
    }
  }

  const updatedLucky7Meter: Record<PlayerColor, number> = {
    ...(state.lucky7Meter ?? { RED: 0, GREEN: 0, YELLOW: 0, BLUE: 0 }),
    [moverColor]: nextMeter,
  };

  const tokenOwnerHomeCount = updatedTokens[tokenColor].filter((t) => t.progress === 56).length;
  const tokenOwner = state.players.find((p) => p.color === tokenColor);
  const isHumanOwner = Boolean(tokenOwner && !tokenOwner.isComputer);

  const finishedOrder = [...state.finishedOrder];
  const tokenOwnerJustFinished =
    tokenOwnerHomeCount === 4 && !finishedOrder.includes(tokenColor);
  if (tokenOwnerJustFinished) {
    finishedOrder.push(tokenColor);
  }

  // Human-only completion ranking (strictly ignores computer players)
  const humanFinishedOrder = [...(state.humanFinishedOrder ?? [])].filter((c) => {
    const p = state.players.find((pl) => pl.color === c);
    return Boolean(p && !p.isComputer);
  });
  let humanPlayerJustFinished: MoveOutcome['humanPlayerJustFinished'] = null;
  if (isHumanOwner && tokenOwnerHomeCount === 4 && !humanFinishedOrder.includes(tokenColor)) {
    humanFinishedOrder.push(tokenColor);
    const humanRank = humanFinishedOrder.length;
    humanPlayerJustFinished = {
      color: tokenColor,
      rank: humanRank,
      name: tokenOwner!.name,
      avatarId: tokenOwner!.avatarId,
      customAvatarPath: tokenOwner!.customAvatarPath ?? null,
    };
  }

  const nextStats: Record<PlayerColor, PlayerStats> = {
    ...state.stats,
  };
  // Update token owner's home progress & finish order
  const recordedHumanRank = isHumanOwner
    ? humanFinishedOrder.indexOf(tokenColor) + 1
    : 0;
  nextStats[tokenColor] = {
    ...nextStats[tokenColor],
    tokensHome: tokenOwnerHomeCount,
    finishOrder:
      isHumanOwner && recordedHumanRank > 0
        ? recordedHumanRank
        : tokenOwnerJustFinished
          ? finishedOrder.length
          : nextStats[tokenColor].finishOrder,
  };
  // Credit capture to active mover
  if (capturedToken) {
    nextStats[moverColor] = {
      ...nextStats[moverColor],
      captures: nextStats[moverColor].captures + 1,
    };
  }

  const humanPlayers = state.players.filter((p) => !p.isComputer);
  const allHumansFinished =
    humanPlayers.length > 0 &&
    humanPlayers.every((p) => humanFinishedOrder.includes(p.color));
  const computerJustFinished =
    tokenOwnerJustFinished && Boolean(tokenOwner && tokenOwner.isComputer);

  let matchFinished = false;
  let winnerColor: PlayerColor | null = null;
  let winningTeam: 1 | 2 | null = null;

  if (state.mode === 'TEAM_2V2') {
    const teamId = getTeamId(tokenColor);
    const [tColorA, tColorB] = getTeamColors(teamId);
    const teamAllHome =
      updatedTokens[tColorA].every((t) => t.progress === 56) &&
      updatedTokens[tColorB].every((t) => t.progress === 56);
    if (teamAllHome) {
      matchFinished = true;
      winningTeam = teamId;
      winnerColor = moverColor;
    }
  } else if (computerJustFinished) {
    // Preserve exact existing computer finishing & match-ending behavior
    matchFinished = true;
    winnerColor = finishedOrder[0] ?? tokenColor;
  } else if (humanPlayers.length > 0) {
    // Match ends for human players once ALL participating human players complete all 4 tokens
    matchFinished = allHumansFinished;
    winnerColor = matchFinished ? (humanFinishedOrder[0] ?? finishedOrder[0] ?? null) : null;
  } else {
    // Pure computer match fallback preserves existing behavior
    matchFinished = finishedOrder.length >= 1;
    winnerColor = matchFinished ? finishedOrder[0] : null;
  }

  const unlockedPartnerThisMove =
    !matchFinished &&
    state.mode === 'TEAM_2V2' &&
    tokenOwnerJustFinished &&
    tokenColor === moverColor &&
    ((state.teamControlMode ?? 'UNLOCK_PARTNER') === 'UNLOCK_PARTNER' ||
      !activePlayer.isComputer);

  // Bonus turn on rolling 6, capturing an opponent, reaching home, or triggering Lucky 7
  // Note: completed human players in non-2v2 modes never get another turn and are skipped.
  const activePlayerCompletedNonTeam =
    state.mode !== 'TEAM_2V2' &&
    !activePlayer.isComputer &&
    (humanFinishedOrder.includes(moverColor) ||
      updatedTokens[moverColor].every((t) => t.progress === 56));

  const extraTurn =
    !matchFinished &&
    !unlockedPartnerThisMove &&
    !activePlayerCompletedNonTeam &&
    !(state.mode !== 'TEAM_2V2' && tokenOwnerJustFinished) &&
    (diceValue === 6 || capturedToken !== null || reachedHome || lucky7Triggered);

  const nextTurnIndex = matchFinished
    ? state.currentTurnIndex
    : extraTurn
      ? state.currentTurnIndex
      : getNextActivePlayerIndex(
          { ...state, tokens: updatedTokens },
          state.currentTurnIndex,
          finishedOrder,
          humanFinishedOrder
        );

  const partnerTag = movingPartnerToken ? ` (Partner ${tokenColor})` : '';
  let eventMessage = `${activePlayer.name} moved${partnerTag} forward ${diceValue}`;
  if (deployed) eventMessage = `${activePlayer.name} deployed a token${partnerTag}`;
  if (capturedToken) eventMessage = `${activePlayer.name} captured an opponent — bonus roll`;
  if (reachedHome && !matchFinished) eventMessage = `${activePlayer.name} reached Home${partnerTag} — bonus roll`;
  if (lucky7Triggered && !matchFinished) {
    eventMessage = `${activePlayer.name} hit Lucky 7 — bonus roll${bonusCoinsDelta > 0 ? ` +${bonusCoinsDelta} Coins` : ''}`;
  }
  if (unlockedPartnerThisMove) {
    eventMessage = `${activePlayer.name} finished all 4 tokens — Partner Control Unlocked!`;
  } else if (humanPlayerJustFinished && !matchFinished) {
    eventMessage = `${humanPlayerJustFinished.name} finished ${formatOrdinal(humanPlayerJustFinished.rank)}!`;
  } else if (matchFinished && state.mode === 'TEAM_2V2' && winningTeam) {
    eventMessage = `Team ${winningTeam} (${winningTeam === 1 ? 'Red & Yellow' : 'Green & Blue'}) wins!`;
  } else if (matchFinished) {
    const winCfg = state.players.find((p) => p.color === winnerColor) ?? activePlayer;
    eventMessage = `${winCfg.name} wins the match`;
  } else if (diceValue === 6 && extraTurn && !capturedToken && !reachedHome && !lucky7Triggered) {
    eventMessage = `${activePlayer.name} rolled 6 — bonus roll`;
  }

  const nextState: GameState = {
    ...state,
    tokens: updatedTokens,
    stats: nextStats,
    lucky7Meter: updatedLucky7Meter,
    lucky7BonusCoinsEarned: (state.lucky7BonusCoinsEarned ?? 0) + bonusCoinsDelta,
    recommendedTokenId: null,
    currentTurnIndex: nextTurnIndex,
    turnPhase: matchFinished ? 'GAME_OVER' : 'WAITING_ROLL',
    diceValue: null,
    consecutiveSixes: extraTurn && diceValue === 6 ? state.consecutiveSixes : 0,
    validTokenIds: [],
    turnCount: extraTurn ? state.turnCount : state.turnCount + 1,
    lastEventMessage: eventMessage,
    winnerColor,
    winningTeam,
    finishedOrder,
    humanFinishedOrder,
    tokenStationZones: updatedStationZones,
    updatedAt: Date.now(),
  };

  return {
    nextState,
    deployed,
    capturedToken,
    landedOnSafeSquare,
    reachedHome,
    extraTurn,
    matchFinished,
    lucky7Triggered,
    enteredOpponentStationZone,
    humanPlayerJustFinished,
  };
}

/**
 * Evaluates all legal moves and returns a token ID based on AI difficulty (EASY, MEDIUM, HARD).
 */
export function pickBestAiMove(
  state: GameState,
  difficulty: AiDifficulty
): string {
  const validIds = state.validTokenIds;
  if (validIds.length <= 1) return validIds[0];

  if (difficulty === 'EASY' && Math.random() < 0.55) {
    return validIds[Math.floor(Math.random() * validIds.length)];
  }
  if (difficulty === 'MEDIUM' && Math.random() < 0.2) {
    return validIds[Math.floor(Math.random() * validIds.length)];
  }

  const activeColor = state.players[state.currentTurnIndex].color;
  const diceValue = state.diceValue ?? 0;

  let bestId = validIds[0];
  let bestScore = -Infinity;

  for (const id of validIds) {
    const token = findTokenAcrossColors(state.tokens, id);
    if (!token) continue;
    const score = scoreTokenMove(state, activeColor, token, diceValue);
    if (score > bestScore) {
      bestScore = score;
      bestId = id;
    }
  }

  return bestId;
}

export interface PlayerRankingEntry {
  player: PlayerConfig;
  stats: PlayerStats;
  rank: number;
  progressScore: number;
  humanFinishRank: number | null;
}

export function getPlayerRankings(state: GameState): PlayerRankingEntry[] {
  const humanOrder = state.humanFinishedOrder ?? [];
  const entries = state.players.map((player) => {
    const tokens = state.tokens[player.color];
    const stats = state.stats[player.color];
    const progressScore = tokens.reduce(
      (sum, t) => sum + (t.progress === -1 ? 0 : t.progress + 1),
      0
    );
    const humanIdx = !player.isComputer ? humanOrder.indexOf(player.color) : -1;
    const humanFinishRank = humanIdx >= 0 ? humanIdx + 1 : null;
    return { player, stats, progressScore, humanFinishRank };
  });

  entries.sort((a, b) => {
    if (state.mode === 'TEAM_2V2' && state.winningTeam) {
      const aWinTeam = getTeamId(a.player.color) === state.winningTeam ? 1 : 0;
      const bWinTeam = getTeamId(b.player.color) === state.winningTeam ? 1 : 0;
      if (bWinTeam !== aWinTeam) return bWinTeam - aWinTeam;
    }
    if (a.player.color === state.winnerColor) return -1;
    if (b.player.color === state.winnerColor) return 1;
    if (state.mode !== 'TEAM_2V2') {
      const aFin = a.humanFinishRank;
      const bFin = b.humanFinishRank;
      if (aFin !== null && bFin !== null) return aFin - bFin;
      if (aFin !== null) return -1;
      if (bFin !== null) return 1;
    }
    if (b.stats.tokensHome !== a.stats.tokensHome) {
      return b.stats.tokensHome - a.stats.tokensHome;
    }
    return b.progressScore - a.progressScore;
  });

  return entries.map((entry, idx) => ({
    ...entry,
    rank: idx + 1,
  }));
}

export function calculateMatchRewards(
  state: GameState,
  humanWon: boolean
): { coins: number; xp: number } {
  const difficultyMultiplier =
    state.difficulty === 'HARD' ? 1.5 : state.difficulty === 'MEDIUM' ? 1.2 : 1;
  const modeBonus =
    state.mode === 'TOURNAMENT'
      ? 120
      : state.mode === 'LUCKY_7'
        ? 45 + (state.lucky7BonusCoinsEarned ?? 0)
        : 0;
  const baseCoins = humanWon ? 80 : 25;
  const baseXp = humanWon ? 90 : 35;

  return {
    coins: Math.round(baseCoins * difficultyMultiplier) + modeBonus,
    xp: Math.round(baseXp * difficultyMultiplier),
  };
}
