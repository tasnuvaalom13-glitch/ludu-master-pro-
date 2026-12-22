import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  Award,
  BookOpen,
  Bot,
  Crown,
  Home,
  Music,
  Settings,
  Sparkles,
  User,
  Volume2,
  VolumeX,
} from 'lucide-react';
import {
  COLOR_META,
  COLOR_ORDER,
  getTokenBoardCoord,
} from '../game/boardGeometry';
import {
  applyDiceRoll,
  executeTokenMove,
  formatOrdinal,
  getControllableColors,
  getHumanFinishRank,
  getSixProbability,
  getTeamId,
  getTeamTokensHomeCount,
  hasFinishedAllOwnTokens,
  isLuckyDiceActive,
  pickBestAiMove,
  rollProgressiveDie,
} from '../game/ludoEngine';
import { soundFx } from '../game/soundFx';
import type {
  GameSettings,
  GameState,
  HumanCompletionEvent,
  PlayerColor,
  PlayerConfig,
} from '../game/types';
import { DiceWidget } from './DiceWidget';
import {
  Ludo2DBoard,
  type ArrivalEffect,
  type CaptureEffect,
  type TokenFinishCelebration,
} from './Ludo2DBoard';
import { PlayerAvatar } from './PlayerAvatar';

interface GameBoardScreenProps {
  gameState: GameState;
  settings: GameSettings;
  onStateChange: (next: GameState) => void;
  onMatchFinished: (finalState: GameState) => void;
  onToggleSfx: () => void;
  onToggleMusic: () => void;
  onOpenSettings: () => void;
  onOpenRules: () => void;
  onExitToHome: () => void;
}

export const GameBoardScreen: React.FC<GameBoardScreenProps> = ({
  gameState,
  settings,
  onStateChange,
  onMatchFinished,
  onToggleSfx,
  onToggleMusic,
  onOpenSettings,
  onOpenRules,
  onExitToHome,
}) => {
  const [rolling, setRolling] = useState(false);
  const [animatingTokenId, setAnimatingTokenId] = useState<string | null>(null);
  const [selectedTokenId, setSelectedTokenId] = useState<string | null>(null);
  const [hopProgressOverride, setHopProgressOverride] = useState<Record<string, number>>({});
  const [capturingEffect, setCapturingEffect] = useState<CaptureEffect | null>(null);
  const [arrivalEffect, setArrivalEffect] = useState<ArrivalEffect | null>(null);
  const [finishCelebration, setFinishCelebration] = useState<TokenFinishCelebration | null>(null);
  const [humanCompletionBanner, setHumanCompletionBanner] = useState<HumanCompletionEvent | null>(null);
  const [landingTokenId, setLandingTokenId] = useState<string | null>(null);
  const [confirmQuit, setConfirmQuit] = useState(false);
  const [celebrating, setCelebrating] = useState(false);
  const [lastDiceByColor, setLastDiceByColor] = useState<Partial<Record<PlayerColor, number>>>({});

  const stateRef = useRef(gameState);
  stateRef.current = gameState;
  const settingsRef = useRef(settings);
  settingsRef.current = settings;
  const timersRef = useRef<number[]>([]);
  const celebratedFinishTokensRef = useRef<Set<string>>(new Set());
  const celebratedHumanFinishColorsRef = useRef<Set<PlayerColor>>(new Set());
  const celebratedMatchWinRef = useRef<string | null>(null);
  const lastMatchIdRef = useRef<string | null>(null);
  const moveInFlightRef = useRef<string | null>(null);

  useEffect(() => {
    if (lastMatchIdRef.current !== gameState.matchId) {
      lastMatchIdRef.current = gameState.matchId;
      celebratedMatchWinRef.current = null;
      const preFinished = new Set<string>();
      for (const color of COLOR_ORDER) {
        for (const tok of gameState.tokens[color]) {
          if (tok.progress === 56) preFinished.add(tok.id);
        }
      }
      celebratedFinishTokensRef.current = preFinished;

      const preCompletedHumans = new Set<PlayerColor>(gameState.humanFinishedOrder ?? []);
      for (const p of gameState.players) {
        if (!p.isComputer && hasFinishedAllOwnTokens(gameState, p.color)) {
          preCompletedHumans.add(p.color);
        }
      }
      celebratedHumanFinishColorsRef.current = preCompletedHumans;

      setFinishCelebration(null);
      setHumanCompletionBanner(null);
      setArrivalEffect(null);
      setCapturingEffect(null);
      setCelebrating(false);
      moveInFlightRef.current = null;
    }
  }, [gameState]);

  const triggerVibration = useCallback((pattern: number | number[]) => {
    if (!settingsRef.current.vibrationEnabled) return;
    if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
      try {
        navigator.vibrate(pattern);
      } catch {
        // Ignore if unsupported
      }
    }
  }, []);

  const registerTimeout = useCallback((fn: () => void, ms: number) => {
    const id = window.setTimeout(fn, ms);
    timersRef.current.push(id);
    return id;
  }, []);

  useEffect(() => {
    return () => {
      timersRef.current.forEach((id) => window.clearTimeout(id));
      timersRef.current = [];
    };
  }, []);

  const activePlayer = gameState.players[gameState.currentTurnIndex];
  const activeColor = activePlayer.color;
  const currentMisses = gameState.missCounters?.[activeColor] ?? 0;
  const luckyDiceActive = isLuckyDiceActive(gameState, settings);
  const currentSixProb = luckyDiceActive
    ? getSixProbability(currentMisses)
    : 1 / 6;

  const canHumanRoll =
    !activePlayer.isComputer &&
    gameState.turnPhase === 'WAITING_ROLL' &&
    !rolling &&
    animatingTokenId === null;

  const commitMove = useCallback(
    (tokenId: string) => {
      const current = stateRef.current;
      if (
        current.turnPhase !== 'WAITING_MOVE' ||
        current.diceValue === null ||
        rolling ||
        animatingTokenId !== null ||
        moveInFlightRef.current !== null
      ) {
        return;
      }

      const active = current.players[current.currentTurnIndex];
      if (!current.validTokenIds.includes(tokenId)) {
        return;
      }
      const controllable = getControllableColors(current, active.color);
      let token = undefined;
      for (const c of controllable) {
        const found = current.tokens[c].find((tItem) => tItem.id === tokenId);
        if (found) {
          token = found;
          break;
        }
      }
      if (!token) {
        return;
      }

      const diceVal = current.diceValue;
      const startProgress = token.progress;
      const targetProgress = startProgress === -1 ? 0 : startProgress + diceVal;
      const enteredHomePath = startProgress <= 50 && targetProgress >= 51;
      const animOn = settingsRef.current.animationsEnabled;
      const stepDelay = !animOn ? 15 : settingsRef.current.aiSpeed === 'FAST' ? 75 : 110;

      const playOutcomeFeedback = (
        outcome: ReturnType<typeof executeTokenMove>,
        isFreshFinish: boolean,
        isFreshHumanComplete: boolean
      ) => {
        if (outcome.enteredOpponentStationZone !== null) {
          soundFx.stationEntry();
        }

        if (isFreshFinish) {
          soundFx.tokenFinish();
          if (!outcome.matchFinished && !isFreshHumanComplete) {
            triggerVibration([35, 25, 55]);
          }
        } else if (outcome.capturedToken) {
          soundFx.tokenCapture();
          triggerVibration([40, 30, 60]);
        } else if (outcome.landedOnSafeSquare && !outcome.deployed) {
          soundFx.safeZone();
        }

        if (isFreshHumanComplete) {
          const humanCompleteDelay = isFreshFinish && animOn ? 340 : 0;
          registerTimeout(() => {
            soundFx.humanPlayerComplete();
          }, humanCompleteDelay);
          if (!outcome.matchFinished) {
            triggerVibration([55, 35, 85]);
          }
        }

        if (outcome.matchFinished && celebratedMatchWinRef.current !== current.matchId) {
          celebratedMatchWinRef.current = current.matchId;
          setCelebrating(true);
          triggerVibration([80, 40, 120]);
          const winnerCfg = outcome.nextState.players.find(
            (p) => p.color === outcome.nextState.winnerColor
          );
          const humanWon =
            outcome.nextState.mode === 'LOCAL_MULTIPLAYER' ||
            outcome.nextState.mode === 'DUO_LOCAL' ||
            outcome.nextState.mode === 'PASS_AND_PLAY' ||
            (outcome.nextState.mode === 'TEAM_2V2' && outcome.nextState.winningTeam
              ? outcome.nextState.players.some(
                  (p) =>
                    getTeamId(p.color) === outcome.nextState.winningTeam &&
                    !p.isComputer
                )
              : winnerCfg
                ? !winnerCfg.isComputer
                : true);
          const winAudioDelay =
            isFreshHumanComplete && animOn
              ? 820
              : isFreshFinish && animOn
                ? 460
                : 0;
          registerTimeout(() => {
            if (humanWon) soundFx.winCelebration();
            else soundFx.loseGame();
          }, winAudioDelay);
        } else if (!outcome.matchFinished && outcome.nextState.currentTurnIndex !== current.currentTurnIndex) {
          if (isFreshHumanComplete && animOn) {
            registerTimeout(() => {
              soundFx.turnNotify();
            }, 780);
          } else {
            soundFx.turnNotify();
          }
        }
      };

      const finalizeOutcome = (outcome: ReturnType<typeof executeTokenMove>) => {
        setCapturingEffect(null);
        setHopProgressOverride({});
        setSelectedTokenId(null);
        setAnimatingTokenId(null);
        moveInFlightRef.current = null;

        const isFreshFinish =
          outcome.reachedHome && !celebratedFinishTokensRef.current.has(tokenId);
        if (isFreshFinish) {
          celebratedFinishTokensRef.current.add(tokenId);
          const ownerCfg = outcome.nextState.players.find((p) => p.color === token.color);
          const ownerHomeCount = outcome.nextState.stats[token.color]?.tokensHome ?? 1;
          const teamId = getTeamId(token.color);
          const teamHomeCount = getTeamTokensHomeCount(outcome.nextState, teamId);
          const finishData: TokenFinishCelebration = {
            tokenId,
            color: token.color,
            slotIndex: token.slotIndex,
            ownerName: ownerCfg?.name ?? COLOR_META[token.color].label,
            ownerAvatarId: ownerCfg?.avatarId ?? 0,
            ownerCustomAvatarPath: ownerCfg?.customAvatarPath ?? null,
            moverName: active.name,
            isPartnerToken: token.color !== active.color,
            ownerHomeCount,
            teamHomeCount,
            teamId,
            mode: outcome.nextState.mode,
          };
          setFinishCelebration(finishData);
          registerTimeout(() => {
            setFinishCelebration((cur) => (cur?.tokenId === tokenId ? null : cur));
          }, animOn ? 1350 : 950);
        } else if (animOn && enteredHomePath && !outcome.reachedHome) {
          // Subtle home-path entry shimmer only (never triggers finish celebration)
          setArrivalEffect({ tokenId, reachedCenter: false });
          registerTimeout(() => {
            setArrivalEffect((cur) => (cur?.tokenId === tokenId ? null : cur));
          }, 380);
        }

        const hcEvent = outcome.humanPlayerJustFinished;
        const isFreshHumanComplete = Boolean(
          hcEvent && !celebratedHumanFinishColorsRef.current.has(hcEvent.color)
        );
        if (isFreshHumanComplete && hcEvent) {
          celebratedHumanFinishColorsRef.current.add(hcEvent.color);
          const bannerDelay = isFreshFinish && animOn ? 320 : 0;
          registerTimeout(() => {
            setHumanCompletionBanner(hcEvent);
          }, bannerDelay);
          registerTimeout(() => {
            setHumanCompletionBanner((cur) =>
              cur?.color === hcEvent.color ? null : cur
            );
          }, bannerDelay + (animOn ? 2350 : 1500));
        }

        playOutcomeFeedback(outcome, isFreshFinish, isFreshHumanComplete);

        if (animOn && !isFreshFinish) {
          setLandingTokenId(tokenId);
          registerTimeout(() => setLandingTokenId((cur) => (cur === tokenId ? null : cur)), 280);
        }

        onStateChange(outcome.nextState);
        if (outcome.matchFinished) {
          const endDelay = animOn
            ? isFreshHumanComplete
              ? 1950
              : isFreshFinish
                ? 1350
                : 850
            : 220;
          registerTimeout(() => {
            onMatchFinished(outcome.nextState);
          }, endDelay);
        }
      };

      const finishMove = () => {
        const outcome = executeTokenMove(current, tokenId);
        if (animOn && outcome.capturedToken) {
          const coord = getTokenBoardCoord(token.color, token.slotIndex, targetProgress);
          setCapturingEffect({
            attackerId: tokenId,
            capturedId: outcome.capturedToken.id,
            row: coord.row,
            col: coord.col,
          });
          registerTimeout(() => finalizeOutcome(outcome), 260);
        } else {
          finalizeOutcome(outcome);
        }
      };

      // Immediately clear highlights & apply selection scale-up
      moveInFlightRef.current = tokenId;
      setSelectedTokenId(tokenId);
      setAnimatingTokenId(tokenId);

      if (!animOn) {
        const outcome = executeTokenMove(current, tokenId);
        if (outcome.deployed) soundFx.tokenEnter();
        else soundFx.tokenMove();
        finalizeOutcome(outcome);
        return;
      }

      if (startProgress === -1) {
        // Brief selection pop then glide smoothly onto Start Square
        registerTimeout(() => {
          setHopProgressOverride({ [tokenId]: 0 });
          soundFx.tokenEnter();
          registerTimeout(finishMove, 165);
        }, 70);
        return;
      }

      let step = startProgress + 1;
      const runHop = () => {
        setHopProgressOverride({ [tokenId]: step });
        soundFx.tokenMove();

        if (step < targetProgress) {
          step += 1;
          registerTimeout(runHop, stepDelay);
        } else {
          registerTimeout(finishMove, stepDelay);
        }
      };

      // Small selection beat so scale-up & glow are visible before gliding
      registerTimeout(runHop, 70);
    },
    [animatingTokenId, onMatchFinished, onStateChange, registerTimeout, rolling, triggerVibration]
  );

  const performRoll = useCallback(() => {
    const current = stateRef.current;
    if (current.turnPhase !== 'WAITING_ROLL' || rolling || animatingTokenId) return;

    setRolling(true);
    soundFx.diceRoll();

    const animOn = settingsRef.current.animationsEnabled;
    const rollDuration = !animOn ? 40 : settingsRef.current.aiSpeed === 'FAST' ? 260 : 380;
    registerTimeout(() => {
      const active = stateRef.current.players[stateRef.current.currentTurnIndex];
      const misses = stateRef.current.missCounters?.[active.color] ?? 0;
      const { value: rolled } = rollProgressiveDie(
        misses,
        isLuckyDiceActive(stateRef.current, settingsRef.current)
      );

      setLastDiceByColor((prev) => ({ ...prev, [active.color]: rolled }));
      if (rolled === 6) {
        triggerVibration(35);
      }
      soundFx.diceResult();

      const { nextState, autoAdvanceTurn } = applyDiceRoll(
        stateRef.current,
        rolled,
        settingsRef.current
      );
      setRolling(false);
      onStateChange(nextState);

      if (autoAdvanceTurn) {
        soundFx.turnNotify();
        return;
      }

      const currentPlayer = nextState.players[nextState.currentTurnIndex];
      if (
        !currentPlayer.isComputer &&
        settingsRef.current.autoMoveSingleOption &&
        nextState.validTokenIds.length === 1
      ) {
        const onlyTokenId = nextState.validTokenIds[0];
        registerTimeout(() => {
          commitMove(onlyTokenId);
        }, 360);
      }
    }, rollDuration);
  }, [animatingTokenId, commitMove, onStateChange, registerTimeout, rolling, triggerVibration]);

  // Computer AI turn driver
  useEffect(() => {
    if (gameState.turnPhase === 'GAME_OVER' || animatingTokenId || rolling) return;
    const player = gameState.players[gameState.currentTurnIndex];
    if (!player.isComputer) return;

    const thinkDelay = settings.aiSpeed === 'FAST' ? 300 : 540;

    if (gameState.turnPhase === 'WAITING_ROLL') {
      const id = registerTimeout(() => {
        performRoll();
      }, thinkDelay);
      return () => window.clearTimeout(id);
    }

    if (gameState.turnPhase === 'WAITING_MOVE' && gameState.validTokenIds.length > 0) {
      const id = registerTimeout(() => {
        const chosenId = pickBestAiMove(stateRef.current, stateRef.current.difficulty);
        commitMove(chosenId);
      }, thinkDelay);
      return () => window.clearTimeout(id);
    }
  }, [
    animatingTokenId,
    commitMove,
    gameState.currentTurnIndex,
    gameState.players,
    gameState.turnPhase,
    gameState.validTokenIds,
    performRoll,
    registerTimeout,
    rolling,
    settings.aiSpeed,
  ]);

  // Keyboard shortcut: Space/Enter to roll
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (confirmQuit) return;
      if ((e.key === ' ' || e.key === 'Enter') && canHumanRoll) {
        e.preventDefault();
        performRoll();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [canHumanRoll, confirmQuit, performRoll]);

  const playerByColor = (color: PlayerColor): PlayerConfig | undefined =>
    gameState.players.find((p) => p.color === color);

  const redPlayer = playerByColor('RED');
  const greenPlayer = playerByColor('GREEN');
  const bluePlayer = playerByColor('BLUE');
  const yellowPlayer = playerByColor('YELLOW');

  /**
   * Renders a corner Player Panel anchored beside that player's home corner.
   * Gives each seat a distinct color-tinted sapphire card identity and keeps dice inner-aligned.
   */
  const renderCornerPanel = (player: PlayerConfig | undefined, alignRight: boolean) => {
    if (!player) {
      return <div aria-hidden="true" className="min-h-[70px]" />;
    }

    const isTurn = player.color === activeColor && gameState.turnPhase !== 'GAME_OVER';
    const meta = COLOR_META[player.color];
    const pStats = gameState.stats[player.color];
    const humanFinishRank = !player.isComputer
      ? getHumanFinishRank(gameState, player.color)
      : null;
    const ownTokensDone = hasFinishedAllOwnTokens(gameState, player.color);
    const isPartnerUnlocked =
      gameState.mode === 'TEAM_2V2' && ownTokensDone;
    const playerCanRoll =
      isTurn &&
      !player.isComputer &&
      gameState.turnPhase === 'WAITING_ROLL' &&
      !rolling &&
      !animatingTokenId;
    const isRollingThisPlayer = isTurn && rolling;
    const displayedDie =
      isTurn && gameState.diceValue !== null
        ? gameState.diceValue
        : (lastDiceByColor[player.color] ?? 6);

    const seatWashMap: Record<PlayerColor, string> = {
      RED: isTurn ? 'rgba(229, 45, 60, 0.24)' : 'rgba(229, 45, 60, 0.10)',
      GREEN: isTurn ? 'rgba(20, 184, 119, 0.24)' : 'rgba(20, 184, 119, 0.10)',
      YELLOW: isTurn ? 'rgba(242, 194, 48, 0.24)' : 'rgba(242, 194, 48, 0.10)',
      BLUE: isTurn ? 'rgba(33, 120, 230, 0.26)' : 'rgba(33, 120, 230, 0.11)',
    };
    const seatBorderMap: Record<PlayerColor, string> = {
      RED: 'rgba(248, 113, 113, 0.42)',
      GREEN: 'rgba(52, 211, 153, 0.42)',
      YELLOW: 'rgba(250, 204, 21, 0.44)',
      BLUE: 'rgba(96, 165, 250, 0.44)',
    };

    const diceBox = (
      <DiceWidget
        value={displayedDie}
        rolling={isRollingThisPlayer}
        canRoll={playerCanRoll}
        activeColor={player.color}
        size="sm"
        onRoll={performRoll}
      />
    );

    const infoBlock = (
      <div className={`flex flex-col min-w-0 flex-1 ${alignRight ? 'items-end text-right' : 'items-start text-left'}`}>
        <div className={`flex items-center gap-1.5 w-full ${alignRight ? 'flex-row-reverse' : 'flex-row'}`}>
          <PlayerAvatar
            avatarId={player.avatarId ?? 0}
            customAvatarUrl={player.customAvatarPath}
            size="sm"
            className="!w-8 !h-8 sm:!w-9 sm:!h-9 !rounded-xl shrink-0"
          />
          <div className={`min-w-0 flex-1 ${alignRight ? 'text-right' : 'text-left'}`}>
            <div className={`flex items-center gap-1 ${alignRight ? 'justify-end' : 'justify-start'}`}>
              <span
                className="w-2.5 h-2.5 rounded-full shrink-0 border border-white/70"
                style={{ backgroundColor: meta.primary }}
              />
              <span className="font-display font-bold text-xs sm:text-sm text-white truncate">
                {player.name}
              </span>
              {player.isComputer ? (
                <Bot className="w-3 h-3 text-[#4ADE80] shrink-0" />
              ) : (
                <User className="w-3 h-3 text-[#F4C45E] shrink-0" />
              )}
            </div>
            <div className="text-[10px] sm:text-[11px] text-slate-200/85 font-mono-num truncate">
              {gameState.mode === 'TEAM_2V2' ? (
                <>
                  T{getTeamId(player.color)} ({getTeamTokensHomeCount(gameState, getTeamId(player.color))}/8) · {pStats.tokensHome}/4
                </>
              ) : gameState.mode === 'LUCKY_7' ? (
                <>Home {pStats.tokensHome}/4 · 7/7: {gameState.lucky7Meter?.[player.color] ?? 0}/7</>
              ) : (
                <>Home {pStats.tokensHome}/4 · Cap {pStats.captures}</>
              )}
            </div>
          </div>
        </div>

        <div className={`mt-1.5 flex items-center gap-1.5 w-full justify-between ${alignRight ? 'flex-row-reverse' : 'flex-row'}`}>
          <div className="flex items-center gap-1">
            {[0, 1, 2, 3].map((slot) => {
              const filled = slot < pStats.tokensHome;
              return (
                <span
                  key={slot}
                  className="w-2 h-1.5 rounded-full transition-colors"
                  style={{
                    backgroundColor: filled ? '#F4C45E' : 'rgba(255,255,255,0.2)',
                    boxShadow: filled ? '0 0 4px rgba(244,196,94,0.85)' : undefined,
                  }}
                />
              );
            })}
          </div>
          {isTurn ? (
            <span className="text-[10px] font-extrabold tracking-wider uppercase text-[#FEF08A] whitespace-nowrap">
              {isRollingThisPlayer
                ? 'ROLLING'
                : player.isComputer
                  ? 'THINKING'
                  : isPartnerUnlocked
                    ? gameState.turnPhase === 'WAITING_MOVE'
                      ? 'PICK PARTNER'
                      : 'PARTNER ROLL'
                    : gameState.turnPhase === 'WAITING_MOVE'
                      ? 'PICK PAWN'
                      : 'YOUR ROLL'}
            </span>
          ) : humanFinishRank !== null && isPartnerUnlocked ? (
            <span className="text-[10px] font-extrabold text-[#F4C45E] whitespace-nowrap inline-flex items-center gap-0.5">
              <span>{formatOrdinal(humanFinishRank).toUpperCase()}</span>
              <span className="text-[#7CE0B8]">· Partner</span>
            </span>
          ) : humanFinishRank !== null ? (
            <span className="text-[10px] font-extrabold tracking-wide text-[#F4C45E] whitespace-nowrap inline-flex items-center gap-0.5">
              <Award className="w-3 h-3 shrink-0" />
              <span>{formatOrdinal(humanFinishRank).toUpperCase()} DONE</span>
            </span>
          ) : isPartnerUnlocked ? (
            <span className="text-[10px] font-bold text-[#7CE0B8] whitespace-nowrap">
              Partner
            </span>
          ) : (
            <span className="text-[10px] font-medium text-slate-300/75 whitespace-nowrap">
              {player.isComputer ? 'CPU Ready' : 'Waiting'}
            </span>
          )}
        </div>
      </div>
    );

    return (
      <section
        aria-label={`${player.name} (${meta.label}) panel`}
        className={`rounded-2xl px-2.5 py-2 sm:px-3.5 sm:py-2.5 border transition-all duration-150 flex items-center gap-2 sm:gap-3 ${
          alignRight ? 'flex-row-reverse' : 'flex-row'
        } ${isTurn ? 'opacity-100' : 'opacity-88'}`}
        style={{
          background: isTurn
            ? `linear-gradient(155deg, ${seatWashMap[player.color]} 0%, rgba(28, 53, 102, 0.96) 52%, rgba(14, 27, 56, 0.98) 100%)`
            : `linear-gradient(155deg, ${seatWashMap[player.color]} 0%, rgba(18, 34, 68, 0.94) 56%, rgba(11, 21, 45, 0.97) 100%)`,
          borderColor: isTurn ? '#F4C45E' : seatBorderMap[player.color],
          borderWidth: isTurn ? '1.75px' : '1px',
          boxShadow: isTurn
            ? '0 10px 24px rgba(4, 9, 22, 0.56), 0 0 0 1px rgba(244, 196, 94, 0.3), inset 0 1px 0 rgba(255, 255, 255, 0.22)'
            : '0 6px 16px rgba(4, 9, 22, 0.36), inset 0 1px 0 rgba(255, 255, 255, 0.08)',
        }}
      >
        {infoBlock}
        {diceBox}
      </section>
    );
  };

  return (
    <div className="min-h-dvh w-full gaming-blue-bg text-white flex flex-col overflow-hidden">
      {/* Compact Premium Logo & Utility Header */}
      <header className="w-full max-w-[600px] mx-auto px-3 pt-2.5 pb-1.5 flex items-center justify-between gap-2 shrink-0">
        <button
          type="button"
          onClick={() => setConfirmQuit(true)}
          aria-label="Leave match to home"
          className="min-w-[42px] min-h-[40px] px-2.5 sm:px-3 rounded-xl bg-[#13254B]/90 hover:bg-[#1E3A73] text-white text-xs font-semibold inline-flex items-center gap-1.5 border border-[#F4C45E]/35 cursor-pointer transition-colors whitespace-nowrap shrink-0 shadow-[0_4px_12px_rgba(4,9,22,0.4)]"
        >
          <Home className="w-4 h-4 text-[#F4C45E] shrink-0" />
          <span className="hidden sm:inline">Home</span>
        </button>

        <div className="text-center min-w-0 flex-1 flex flex-col items-center">
          <div className="inline-flex items-center gap-1.5 max-w-full">
            <Crown className="w-3.5 h-3.5 sm:w-4 sm:h-4 text-[#F4C45E] shrink-0" />
            <span className="font-display font-extrabold text-sm sm:text-base tracking-tight text-white truncate leading-tight">
              LUDO MASTER{' '}
              <span className="bg-gradient-to-b from-[#FEF08A] via-[#F4C45E] to-[#C88A16] bg-clip-text text-transparent">
                PRO
              </span>
            </span>
          </div>
          <div className="flex items-center justify-center gap-1.5 text-[10px] sm:text-[11px] text-slate-300 font-mono-num truncate max-w-full">
            <span>Turn {gameState.turnCount}</span>
            <span aria-hidden="true">·</span>
            {gameState.mode === 'TEAM_2V2' && (
              <>
                <span className="text-[#87BFF5]">
                  {gameState.teamControlMode === 'FULL_CONTROL'
                    ? '2v2 Full'
                    : '2v2 Partner'}
                </span>
                <span aria-hidden="true">·</span>
              </>
            )}
            <span>{luckyDiceActive ? 'Lucky Dice' : 'Standard'}</span>
            {settings.showDiceProbability && (
              <>
                <span aria-hidden="true">·</span>
                <span className="text-[#F4C45E]">
                  6: {(currentSixProb * 100).toFixed(currentSixProb === 1 / 6 || currentSixProb === 1 / 3 ? 1 : 0)}%
                </span>
              </>
            )}
          </div>
        </div>

        <div className="flex items-center gap-1 shrink-0">
          <button
            type="button"
            onClick={onToggleSfx}
            aria-label={settings.sfxEnabled ? 'Mute sound effects' : 'Unmute sound effects'}
            className="min-w-[38px] min-h-[38px] rounded-xl bg-[#13254B]/90 hover:bg-[#1E3A73] flex items-center justify-center border border-white/15 cursor-pointer transition-colors"
          >
            {settings.sfxEnabled ? (
              <Volume2 className="w-4 h-4 text-[#20B981]" />
            ) : (
              <VolumeX className="w-4 h-4 text-slate-400" />
            )}
          </button>

          <button
            type="button"
            onClick={onToggleMusic}
            aria-label={settings.musicEnabled ? 'Mute background music' : 'Unmute background music'}
            className="min-w-[38px] min-h-[38px] rounded-xl bg-[#13254B]/90 hover:bg-[#1E3A73] flex items-center justify-center border border-white/15 cursor-pointer transition-colors"
          >
            <Music
              className={`w-4 h-4 ${
                settings.musicEnabled ? 'text-[#F4C45E]' : 'text-slate-500'
              }`}
            />
          </button>

          <button
            type="button"
            onClick={onOpenRules}
            aria-label="How to play"
            className="min-w-[38px] min-h-[38px] rounded-xl bg-[#13254B]/90 hover:bg-[#1E3A73] flex items-center justify-center border border-white/15 cursor-pointer transition-colors"
          >
            <BookOpen className="w-4 h-4 text-[#F4C45E]" />
          </button>

          <button
            type="button"
            onClick={onOpenSettings}
            aria-label="Settings"
            className="min-w-[38px] min-h-[38px] rounded-xl bg-[#13254B]/90 hover:bg-[#1E3A73] flex items-center justify-center border border-white/15 cursor-pointer transition-colors"
          >
            <Settings className="w-4 h-4 text-slate-200" />
          </button>
        </div>
      </header>

      {/* Main Arena: Clean Corner Player Panels Around Spacious Square 2.5D Ludo Board */}
      <main className="flex-1 w-full max-w-[600px] mx-auto px-2.5 sm:px-4 pb-3 flex flex-col items-center justify-center gap-2.5 min-h-0">
        {/* TOP CORNERS: RED (Top-Left) & GREEN (Top-Right) */}
        <div className="w-full grid grid-cols-2 gap-2 sm:gap-3 shrink-0">
          {renderCornerPanel(redPlayer, false)}
          {renderCornerPanel(greenPlayer, true)}
        </div>

        {/* CENTER: SQUARE 2.5D LUDO BOARD */}
        <div className="relative w-full max-w-[min(95vw,calc(100dvh-220px),540px)] aspect-square mx-auto rounded-2xl overflow-hidden shadow-[0_24px_54px_rgba(3,8,20,0.78)] shrink-0">
          <Ludo2DBoard
            gameState={gameState}
            hopProgressOverride={hopProgressOverride}
            animatingTokenId={animatingTokenId}
            selectedTokenId={selectedTokenId}
            landingTokenId={landingTokenId}
            isRolling={rolling}
            capturingEffect={capturingEffect}
            arrivalEffect={arrivalEffect}
            finishCelebration={finishCelebration}
            smartMoveEnabled={settings.smartMoveAssistant}
            animationsEnabled={settings.animationsEnabled}
            celebrationActive={celebrating}
            onSelectToken={commitMove}
          />

          {/* Non-blocking Floating Special Token Finish Celebration Banner */}
          {finishCelebration && (() => {
            const finishMeta = COLOR_META[finishCelebration.color];
            return (
              <div
                key={finishCelebration.tokenId}
                role="status"
                aria-live="polite"
                className={`pointer-events-none absolute inset-x-3 top-3 z-20 flex justify-center ${
                  settings.animationsEnabled ? 'animate-finish-banner' : ''
                }`}
              >
                <div
                  className="px-4 py-2.5 rounded-2xl border-2 border-[#F4C45E] shadow-[0_14px_30px_rgba(4,9,22,0.75)] flex items-center gap-3 max-w-full"
                  style={{
                    background:
                      'linear-gradient(180deg, rgba(36, 63, 112, 0.96) 0%, rgba(16, 28, 54, 0.97) 100%)',
                  }}
                >
                  <div className="relative shrink-0">
                    <PlayerAvatar
                      avatarId={finishCelebration.ownerAvatarId ?? 0}
                      customAvatarUrl={finishCelebration.ownerCustomAvatarPath}
                      size="sm"
                      className="!w-10 !h-10"
                    />
                    <span
                      className="absolute -bottom-1 -right-1 w-4.5 h-4.5 rounded-full border border-[#F4C45E] flex items-center justify-center shadow"
                      style={{ backgroundColor: finishMeta.primary }}
                    >
                      <Crown className="w-2.5 h-2.5 text-white" />
                    </span>
                  </div>
                  <div className="min-w-0 text-left">
                    <div className="flex items-center gap-1.5">
                      <Sparkles className="w-3.5 h-3.5 text-[#F4C45E] shrink-0" />
                      <span className="font-display font-extrabold text-xs sm:text-sm tracking-wide text-[#F4C45E] uppercase whitespace-nowrap">
                        Token Finished!
                      </span>
                    </div>
                    <p className="text-[11px] sm:text-xs font-semibold text-white truncate">
                      {finishCelebration.mode === 'TEAM_2V2'
                        ? `${finishCelebration.ownerName} (${finishCelebration.ownerHomeCount}/4) · Team ${finishCelebration.teamId}: ${finishCelebration.teamHomeCount}/8 Home${
                            finishCelebration.isPartnerToken
                              ? ` · by ${finishCelebration.moverName}`
                              : ''
                          }`
                        : `${finishCelebration.ownerName} · ${finishCelebration.ownerHomeCount}/4 Tokens Home`}
                    </p>
                  </div>
                </div>
              </div>
            );
          })()}

          {/* Non-blocking Floating Human Player Completion Rank Celebration Banner */}
          {humanCompletionBanner && (() => {
            const hcMeta = COLOR_META[humanCompletionBanner.color];
            const ordinal = formatOrdinal(humanCompletionBanner.rank).toUpperCase();
            return (
              <div
                key={`hc-${humanCompletionBanner.color}`}
                role="status"
                aria-live="assertive"
                className={`pointer-events-none absolute inset-x-3 ${
                  finishCelebration ? 'top-[76px]' : 'top-3'
                } z-30 flex justify-center ${
                  settings.animationsEnabled ? 'animate-finish-banner' : ''
                }`}
              >
                <div
                  className="px-4 py-2.5 rounded-2xl border-2 border-[#FEF08A] shadow-[0_16px_36px_rgba(4,9,22,0.82)] flex items-center gap-3 max-w-full"
                  style={{
                    background:
                      'linear-gradient(150deg, rgba(244, 196, 94, 0.28) 0%, rgba(28, 52, 98, 0.97) 48%, rgba(12, 23, 46, 0.98) 100%)',
                  }}
                >
                  <div className="relative shrink-0">
                    <PlayerAvatar
                      avatarId={humanCompletionBanner.avatarId}
                      customAvatarUrl={humanCompletionBanner.customAvatarPath}
                      size="sm"
                      className="!w-10 !h-10"
                    />
                    <span
                      className="absolute -bottom-1 -right-1 w-5 h-5 rounded-full border border-[#FEF08A] flex items-center justify-center shadow"
                      style={{ backgroundColor: hcMeta.primary }}
                    >
                      <Award className="w-3 h-3 text-white" />
                    </span>
                  </div>
                  <div className="min-w-0 text-left">
                    <div className="flex items-center gap-1.5">
                      <Sparkles className="w-3.5 h-3.5 text-[#FEF08A] shrink-0" />
                      <span className="font-display font-extrabold text-xs sm:text-sm tracking-wide text-[#FEF08A] uppercase whitespace-nowrap">
                        {ordinal} PLACE!
                      </span>
                    </div>
                    <p className="text-[11px] sm:text-xs font-semibold text-white truncate">
                      {humanCompletionBanner.name} finished all 4 tokens
                      {gameState.mode === 'TEAM_2V2' && gameState.turnPhase !== 'GAME_OVER'
                        ? gameState.teamControlMode === 'FULL_CONTROL'
                          ? ' · Partner tokens active'
                          : ' · Partner unlocked'
                        : ''}
                    </p>
                  </div>
                </div>
              </div>
            );
          })()}
        </div>

        {/* BOTTOM CORNERS: BLUE (Bottom-Left) & YELLOW (Bottom-Right) */}
        <div className="w-full grid grid-cols-2 gap-2 sm:gap-3 shrink-0">
          {renderCornerPanel(bluePlayer, false)}
          {renderCornerPanel(yellowPlayer, true)}
        </div>
      </main>

      {/* Quit Match Confirmation Modal */}
      {confirmQuit && (
        <div
          className="fixed inset-0 z-50 bg-[#080F20]/85 flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="quit-title"
        >
          <div className="w-full max-w-sm luxury-card rounded-3xl border border-[#D9A94A]/45 p-6 flex flex-col gap-4">
            <h2 id="quit-title" className="font-display text-xl font-bold text-white">
              Leave Match?
            </h2>
            <p className="text-sm text-slate-200 leading-relaxed">
              Your current match progress is saved locally on this device. You can resume anytime from the Home screen.
            </p>
            <div className="grid grid-cols-2 gap-3 pt-1">
              <button
                type="button"
                onClick={() => setConfirmQuit(false)}
                className="min-h-[46px] px-4 py-2.5 rounded-xl bg-[#101C36] border border-white/20 text-white font-semibold text-sm cursor-pointer"
              >
                Keep Playing
              </button>
              <button
                type="button"
                onClick={onExitToHome}
                className="luxury-btn min-h-[46px] px-4 py-2.5 rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-bold text-sm cursor-pointer"
              >
                Back to Home
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
