/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { useCallback, useEffect, useState } from 'react';
import { AboutModal } from './components/AboutModal';
import { DuoModeScreen } from './components/DuoModeScreen';
import { GameBoardScreen } from './components/GameBoardScreen';
import { HomeScreen } from './components/HomeScreen';
import { HowToPlayModal } from './components/HowToPlayModal';
import { Lucky7Screen } from './components/Lucky7Screen';
import { ModeSelectionScreen } from './components/ModeSelectionScreen';
import { PlayerSelectionScreen } from './components/PlayerSelectionScreen';
import { ProfileScreen } from './components/ProfileScreen';
import { SettingsModal } from './components/SettingsModal';
import { SplashScreen } from './components/SplashScreen';
import { TeamModeScreen } from './components/TeamModeScreen';
import { TournamentScreen } from './components/TournamentScreen';
import { WinnerScreen } from './components/WinnerScreen';
import {
  buildDefaultPlayers,
  calculateMatchRewards,
  createInitialGameState,
  createTournamentBracket,
  getTeamId,
} from './game/ludoEngine';
import {
  defaultSeatAvatarId,
  defaultSeatName,
  sanitizePlayerName,
} from './game/playerProfileUtils';
import { soundFx } from './game/soundFx';
import {
  clearSavedMatch,
  loadProfile,
  loadSavedMatch,
  loadSeatProfiles,
  loadSettings,
  loadTournamentBracket,
  saveMatch,
  saveProfile,
  saveSeatProfiles,
  saveSettings,
  saveTournamentBracket,
} from './game/storage';
import type {
  AiDifficulty,
  AppScreen,
  DiceMode,
  GameMode,
  GameSettings,
  GameState,
  PlayerColor,
  PlayerConfig,
  SeatProfile,
  TeamControlMode,
  TournamentBracket,
  UserProfile,
} from './game/types';

export default function App() {
  const [screen, setScreen] = useState<AppScreen>('SPLASH');
  const [settings, setSettings] = useState<GameSettings>(() => loadSettings());
  const [profile, setProfile] = useState<UserProfile>(() => loadProfile());
  const [seatProfiles, setSeatProfiles] = useState<Record<PlayerColor, SeatProfile>>(() =>
    loadSeatProfiles(loadProfile())
  );
  const [savedMatch, setSavedMatch] = useState<GameState | null>(() => loadSavedMatch());
  const [tournament, setTournament] = useState<TournamentBracket>(() => {
    const existing = loadTournamentBracket();
    return existing ?? createTournamentBracket(loadProfile(), 'MEDIUM');
  });

  // Match setup state
  const [selectedMode, setSelectedMode] = useState<GameMode>('VS_COMPUTER');
  const [selectedDifficulty, setSelectedDifficulty] = useState<AiDifficulty>('MEDIUM');
  const [selectedDiceMode, setSelectedDiceMode] = useState<DiceMode>(() =>
    loadSettings().progressiveLuckyDice ? 'LUCKY_DICE' : 'STANDARD_RANDOM'
  );
  const [playerCount, setPlayerCount] = useState<2 | 3 | 4>(4);
  const [players, setPlayers] = useState<PlayerConfig[]>(() =>
    buildDefaultPlayers(4, 'VS_COMPUTER', loadProfile(), loadSeatProfiles(loadProfile()))
  );

  // Active & completed match state
  const [activeMatch, setActiveMatch] = useState<GameState | null>(null);
  const [finishedMatch, setFinishedMatch] = useState<GameState | null>(null);
  const [lastRewards, setLastRewards] = useState<{ coins: number; xp: number }>({
    coins: 0,
    xp: 0,
  });

  // Modals
  const [showSettings, setShowSettings] = useState(false);
  const [showRules, setShowRules] = useState(false);
  const [showAbout, setShowAbout] = useState(false);

  // Sync audio manager with settings & screen state
  useEffect(() => {
    soundFx.applySettings(settings);
  }, [settings]);

  useEffect(() => {
    if (
      screen === 'HOME' ||
      screen === 'MODE_SELECT' ||
      screen === 'DUO_MODE' ||
      screen === 'PLAYER_SELECT' ||
      screen === 'TOURNAMENT' ||
      screen === 'LUCKY_7' ||
      screen === 'PROFILE' ||
      screen === 'WINNER'
    ) {
      soundFx.setMusicTrack('MENU');
    } else if (screen === 'GAME_BOARD') {
      soundFx.setMusicTrack('GAMEPLAY');
    } else {
      soundFx.setMusicTrack(null);
    }
  }, [screen]);

  useEffect(() => {
    const unlock = () => soundFx.unlockFromGesture();
    window.addEventListener('pointerdown', unlock, { passive: true });
    window.addEventListener('keydown', unlock, { passive: true });
    return () => {
      window.removeEventListener('pointerdown', unlock);
      window.removeEventListener('keydown', unlock);
      soundFx.release();
    };
  }, []);

  const handleUpdateSettings = useCallback((next: GameSettings) => {
    setSettings(next);
    saveSettings(next);
    setSelectedDiceMode(next.progressiveLuckyDice ? 'LUCKY_DICE' : 'STANDARD_RANDOM');
  }, []);

  const handleSelectDiceMode = useCallback((diceMode: DiceMode) => {
    soundFx.buttonClick();
    setSelectedDiceMode(diceMode);
  }, []);

  const handleSaveSeatProfile = useCallback(
    (
      color: PlayerColor,
      name: string,
      avatarId: number,
      customAvatarPath: string | null
    ) => {
      const cleanName = sanitizePlayerName(name, defaultSeatName(color));
      const cleanAvatarId = ((Math.floor(avatarId) % 12) + 12) % 12;
      const isCustom =
        Boolean(customAvatarPath) ||
        cleanName !== defaultSeatName(color) ||
        cleanAvatarId !== defaultSeatAvatarId(color);

      const updatedSeats: Record<PlayerColor, SeatProfile> = {
        ...seatProfiles,
        [color]: {
          color,
          playerId: `player_${color.toLowerCase()}`,
          name: cleanName,
          avatarId: cleanAvatarId,
          customAvatarPath: customAvatarPath ?? null,
          isCustom,
        },
      };
      setSeatProfiles(updatedSeats);
      saveSeatProfiles(updatedSeats);

      let nextProfile = profile;
      if (color === 'RED') {
        nextProfile = {
          ...profile,
          name: cleanName,
          avatarId: cleanAvatarId,
          customAvatarPath: customAvatarPath ?? null,
        };
        setProfile(nextProfile);
        saveProfile(nextProfile);

        // Sync unstarted tournament bracket playerA
        if (!tournament.semi1.winnerName) {
          const syncedBracket: TournamentBracket = {
            ...tournament,
            semi1: {
              ...tournament.semi1,
              playerA: {
                ...tournament.semi1.playerA,
                name: cleanName,
                avatarId: cleanAvatarId,
                customAvatarPath: customAvatarPath ?? null,
              },
            },
          };
          setTournament(syncedBracket);
          saveTournamentBracket(syncedBracket);
        }
      }

      setPlayers((prev) =>
        prev.map((p) =>
          p.color === color
            ? {
                ...p,
                name: cleanName,
                avatarId: cleanAvatarId,
                customAvatarPath: customAvatarPath ?? null,
              }
            : p
        )
      );
    },
    [profile, seatProfiles, tournament]
  );

  const handleRestoreDefaultSeat = useCallback(
    (color: PlayerColor): SeatProfile => {
      const defName = defaultSeatName(color);
      const defAvatar = defaultSeatAvatarId(color);
      handleSaveSeatProfile(color, defName, defAvatar, null);
      return {
        color,
        playerId: `player_${color.toLowerCase()}`,
        name: defName,
        avatarId: defAvatar,
        customAvatarPath: null,
        isCustom: false,
      };
    },
    [handleSaveSeatProfile]
  );

  const handleSelectMode = useCallback(
    (mode: GameMode) => {
      soundFx.buttonClick();
      setSelectedMode(mode);
      const nextCount: 2 | 3 | 4 =
        mode === 'LOCAL_MULTIPLAYER' && playerCount < 3 ? 3 : playerCount;
      setPlayerCount(nextCount);
      setPlayers(buildDefaultPlayers(nextCount, mode, profile, seatProfiles));
    },
    [playerCount, profile, seatProfiles]
  );

  const handleChangePlayerCount = useCallback(
    (count: 2 | 3 | 4) => {
      soundFx.buttonClick();
      setPlayerCount(count);
      setPlayers(buildDefaultPlayers(count, selectedMode, profile, seatProfiles));
    },
    [profile, seatProfiles, selectedMode]
  );

  const handleUpdatePlayer = useCallback(
    (index: number, patch: Partial<PlayerConfig>) => {
      setPlayers((prev) =>
        prev.map((p, idx) => (idx === index ? { ...p, ...patch } : p))
      );
    },
    []
  );

  const launchMatch = useCallback((initial: GameState) => {
    saveMatch(initial);
    setSavedMatch(initial);
    setActiveMatch(initial);
    setFinishedMatch(null);
    setScreen('GAME_BOARD');
  }, []);

  const handleStartMatch = useCallback(() => {
    soundFx.buttonClick();
    soundFx.turnNotify();
    const cleanedPlayers = players.map((p, idx) => ({
      ...p,
      name: p.name.trim() || `Player ${idx + 1}`,
    }));
    launchMatch(
      createInitialGameState(
        cleanedPlayers,
        selectedMode,
        selectedDifficulty,
        undefined,
        undefined,
        undefined,
        selectedDiceMode
      )
    );
  }, [launchMatch, players, selectedDiceMode, selectedDifficulty, selectedMode]);

  const handleStartDuoMatch = useCallback(
    (
      subMode: 'DUO_AI' | 'DUO_LOCAL',
      duoPlayers: PlayerConfig[],
      diff: AiDifficulty
    ) => {
      soundFx.buttonClick();
      soundFx.turnNotify();
      launchMatch(
        createInitialGameState(
          duoPlayers,
          subMode,
          diff,
          undefined,
          undefined,
          undefined,
          selectedDiceMode
        )
      );
    },
    [launchMatch, selectedDiceMode]
  );

  const handleStartTeamMatch = useCallback(
    (
      teamControlMode: TeamControlMode,
      teamPlayers: PlayerConfig[],
      diff: AiDifficulty
    ) => {
      soundFx.buttonClick();
      soundFx.turnNotify();
      launchMatch(
        createInitialGameState(
          teamPlayers,
          'TEAM_2V2',
          diff,
          undefined,
          undefined,
          teamControlMode,
          selectedDiceMode
        )
      );
    },
    [launchMatch, selectedDiceMode]
  );

  const handleStartLucky7 = useCallback(
    (count: 2 | 3 | 4, diff: AiDifficulty) => {
      soundFx.buttonClick();
      soundFx.turnNotify();
      const l7Players = buildDefaultPlayers(count, 'LUCKY_7', profile, seatProfiles);
      launchMatch(
        createInitialGameState(
          l7Players,
          'LUCKY_7',
          diff,
          undefined,
          undefined,
          undefined,
          selectedDiceMode
        )
      );
    },
    [launchMatch, profile, seatProfiles, selectedDiceMode]
  );

  const handleStartTournamentMatch = useCallback(
    (stage: 'SEMI_1' | 'FINAL') => {
      soundFx.buttonClick();
      soundFx.turnNotify();
      const matchup = stage === 'SEMI_1' ? tournament.semi1 : tournament.finalMatch;
      if (!matchup) return;
      const tourPlayers: PlayerConfig[] = [
        {
          color: 'RED',
          name: matchup.playerA.name,
          isComputer: matchup.playerA.isComputer,
          avatarId: matchup.playerA.avatarId,
          customAvatarPath: matchup.playerA.customAvatarPath ?? null,
          playerId: matchup.playerA.playerId ?? 'tour_a',
        },
        {
          color: 'YELLOW',
          name: matchup.playerB.name,
          isComputer: matchup.playerB.isComputer,
          avatarId: matchup.playerB.avatarId,
          customAvatarPath: matchup.playerB.customAvatarPath ?? null,
          playerId: matchup.playerB.playerId ?? 'tour_b',
        },
      ];
      launchMatch(
        createInitialGameState(
          tourPlayers,
          'TOURNAMENT',
          tournament.difficulty,
          stage,
          undefined,
          undefined,
          selectedDiceMode
        )
      );
    },
    [launchMatch, selectedDiceMode, tournament]
  );

  const handleSimulateSemi2 = useCallback(() => {
    soundFx.buttonClick();
    const pickA = Math.random() < 0.5;
    const winner = pickA ? tournament.semi2.playerA : tournament.semi2.playerB;
    const winnerSide: 'A' | 'B' = pickA ? 'A' : 'B';
    const updatedSemi2 = {
      ...tournament.semi2,
      winnerName: winner.name,
      winnerSide,
    };
    const semi1HumanWon =
      tournament.semi1.winnerSide === 'A' ||
      (!tournament.semi1.winnerSide &&
        tournament.semi1.winnerName === tournament.semi1.playerA.name);
    const finalMatch = tournament.semi1.winnerName
      ? {
          matchId: `final_${Date.now()}`,
          stage: 'FINAL' as const,
          playerA: semi1HumanWon ? tournament.semi1.playerA : tournament.semi1.playerB,
          playerB: winner,
          winnerName: null,
          winnerSide: null,
        }
      : null;

    const nextBracket: TournamentBracket = {
      ...tournament,
      semi2: updatedSemi2,
      finalMatch,
    };
    setTournament(nextBracket);
    saveTournamentBracket(nextBracket);
  }, [tournament]);

  const handleResetBracket = useCallback(() => {
    soundFx.buttonClick();
    const fresh = createTournamentBracket(profile, tournament.difficulty);
    setTournament(fresh);
    saveTournamentBracket(fresh);
  }, [profile, tournament.difficulty]);

  const handleResumeSaved = useCallback(() => {
    if (!savedMatch) return;
    soundFx.buttonClick();
    soundFx.turnNotify();
    setActiveMatch(savedMatch);
    setScreen('GAME_BOARD');
  }, [savedMatch]);

  const handleDiscardSaved = useCallback(() => {
    soundFx.buttonClick();
    clearSavedMatch();
    setSavedMatch(null);
  }, []);

  const handleMatchStateChange = useCallback((next: GameState) => {
    setActiveMatch(next);
    if (next.turnPhase === 'GAME_OVER') {
      clearSavedMatch();
      setSavedMatch(null);
    } else {
      saveMatch(next);
      setSavedMatch(next);
    }
  }, []);

  const handleMatchFinished = useCallback(
    (finalState: GameState) => {
      clearSavedMatch();
      setSavedMatch(null);

      const winnerCfg = finalState.players.find(
        (p) => p.color === finalState.winnerColor
      );
      const humanWon =
        finalState.mode === 'LOCAL_MULTIPLAYER' ||
        finalState.mode === 'DUO_LOCAL' ||
        finalState.mode === 'PASS_AND_PLAY' ||
        (finalState.mode === 'TEAM_2V2' && finalState.winningTeam
          ? finalState.players.some(
              (p) => getTeamId(p.color) === finalState.winningTeam && !p.isComputer
            )
          : winnerCfg
            ? !winnerCfg.isComputer
            : false);

      const rewards = calculateMatchRewards(finalState, humanWon);
      const primaryColor = finalState.players[0].color;
      const primaryCaptures = finalState.stats[primaryColor]?.captures ?? 0;

      let wonTournamentCup = false;
      if (finalState.mode === 'TOURNAMENT' && finalState.tournamentStage) {
        if (finalState.tournamentStage === 'SEMI_1') {
          const winnerIsHumanSeat = finalState.winnerColor === 'RED';
          const semi1Win = winnerIsHumanSeat
            ? tournament.semi1.playerA.name
            : tournament.semi1.playerB.name;
          const semi1Side: 'A' | 'B' = winnerIsHumanSeat ? 'A' : 'B';

          const pickSemi2A =
            tournament.semi2.winnerSide !== null && tournament.semi2.winnerSide !== undefined
              ? tournament.semi2.winnerSide === 'A'
              : tournament.semi2.winnerName
                ? tournament.semi2.winnerName === tournament.semi2.playerA.name
                : Math.random() < 0.5;
          const semi2WinnerObj = pickSemi2A
            ? tournament.semi2.playerA
            : tournament.semi2.playerB;
          const semi2Side: 'A' | 'B' = pickSemi2A ? 'A' : 'B';

          const nextBracket: TournamentBracket = {
            ...tournament,
            semi1: { ...tournament.semi1, winnerName: semi1Win, winnerSide: semi1Side },
            semi2: {
              ...tournament.semi2,
              winnerName: semi2WinnerObj.name,
              winnerSide: semi2Side,
            },
            finalMatch: winnerIsHumanSeat
              ? {
                  matchId: `final_${Date.now()}`,
                  stage: 'FINAL',
                  playerA: tournament.semi1.playerA,
                  playerB: semi2WinnerObj,
                  winnerName: null,
                  winnerSide: null,
                }
              : null,
          };
          setTournament(nextBracket);
          saveTournamentBracket(nextBracket);
        } else if (finalState.tournamentStage === 'FINAL') {
          const winnerIsHumanSeat = finalState.winnerColor === 'RED';
          const champName = winnerIsHumanSeat
            ? tournament.finalMatch?.playerA.name ?? profile.name
            : tournament.finalMatch?.playerB.name ?? null;
          const champSide: 'A' | 'B' = winnerIsHumanSeat ? 'A' : 'B';
          wonTournamentCup = winnerIsHumanSeat;
          const nextBracket: TournamentBracket = {
            ...tournament,
            championName: champName,
            championSide: champSide,
            rewardClaimed: true,
          };
          setTournament(nextBracket);
          saveTournamentBracket(nextBracket);
        }
      }

      const finalCoins = rewards.coins + (wonTournamentCup ? 130 : 0);
      const updatedProfile: UserProfile = {
        ...profile,
        coins: profile.coins + finalCoins,
        xp: profile.xp + rewards.xp,
        matchesPlayed: profile.matchesPlayed + 1,
        matchesWon: profile.matchesWon + (humanWon ? 1 : 0),
        tournamentsWon: profile.tournamentsWon + (wonTournamentCup ? 1 : 0),
        totalCaptures: profile.totalCaptures + primaryCaptures,
      };
      setProfile(updatedProfile);
      saveProfile(updatedProfile);
      setLastRewards({ coins: finalCoins, xp: rewards.xp });
      setFinishedMatch(finalState);
      setScreen('WINNER');
    },
    [profile, tournament]
  );

  const handlePlayAgain = useCallback(() => {
    if (!finishedMatch) return;
    soundFx.buttonClick();
    soundFx.turnNotify();
    const rematch = createInitialGameState(
      finishedMatch.players,
      finishedMatch.mode,
      finishedMatch.difficulty,
      finishedMatch.tournamentStage,
      undefined,
      finishedMatch.teamControlMode,
      finishedMatch.diceMode
    );
    launchMatch(rematch);
  }, [finishedMatch, launchMatch]);

  return (
    <>
      <div
        key={`${screen}-${screen === 'GAME_BOARD' ? (activeMatch?.matchId ?? 'none') : screen === 'WINNER' ? (finishedMatch?.matchId ?? 'win') : 'ui'}`}
        className={settings.animationsEnabled ? 'screen-enter' : undefined}
      >
      {screen === 'SPLASH' && (
        <SplashScreen onFinish={() => setScreen('HOME')} />
      )}

      {screen === 'HOME' && (
        <HomeScreen
          profile={profile}
          language={settings.language}
          savedMatch={savedMatch}
          onSelectVsComputer={() => {
            soundFx.buttonClick();
            setSelectedMode('VS_COMPUTER');
            setPlayers(buildDefaultPlayers(playerCount, 'VS_COMPUTER', profile, seatProfiles));
            setScreen('MODE_SELECT');
          }}
          onSelectDuoMode={() => {
            soundFx.buttonClick();
            setScreen('DUO_MODE');
          }}
          onSelectLocalMultiplayer={() => {
            soundFx.buttonClick();
            setSelectedMode('LOCAL_MULTIPLAYER');
            const cnt: 3 | 4 = playerCount === 4 ? 4 : 3;
            setPlayerCount(cnt);
            setPlayers(buildDefaultPlayers(cnt, 'LOCAL_MULTIPLAYER', profile, seatProfiles));
            setScreen('PLAYER_SELECT');
          }}
          onSelectTeamMode={() => {
            soundFx.buttonClick();
            setScreen('TEAM_MODE');
          }}
          onSelectTournament={() => {
            soundFx.buttonClick();
            setScreen('TOURNAMENT');
          }}
          onSelectLucky7={() => {
            soundFx.buttonClick();
            setScreen('LUCKY_7');
          }}
          onOpenSettings={() => {
            soundFx.buttonClick();
            setShowSettings(true);
          }}
          onOpenProfile={() => {
            soundFx.buttonClick();
            setScreen('PROFILE');
          }}
          onResumeSaved={handleResumeSaved}
          onDiscardSaved={handleDiscardSaved}
          onOpenHowToPlay={() => {
            soundFx.buttonClick();
            setShowRules(true);
          }}
          onOpenAbout={() => {
            soundFx.buttonClick();
            setShowAbout(true);
          }}
        />
      )}

      {screen === 'MODE_SELECT' && (
        <ModeSelectionScreen
          selectedMode={selectedMode}
          selectedDifficulty={selectedDifficulty}
          selectedDiceMode={selectedDiceMode}
          onSelectMode={handleSelectMode}
          onSelectDifficulty={(diff) => {
            soundFx.buttonClick();
            setSelectedDifficulty(diff);
          }}
          onSelectDiceMode={handleSelectDiceMode}
          onContinue={() => {
            soundFx.buttonClick();
            setScreen('PLAYER_SELECT');
          }}
          onBack={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}

      {screen === 'DUO_MODE' && (
        <DuoModeScreen
          userProfile={profile}
          seatProfiles={seatProfiles}
          difficulty={selectedDifficulty}
          selectedDiceMode={selectedDiceMode}
          onSelectDifficulty={(diff) => {
            soundFx.buttonClick();
            setSelectedDifficulty(diff);
          }}
          onSelectDiceMode={handleSelectDiceMode}
          onSaveSeatProfile={handleSaveSeatProfile}
          onRestoreDefaultSeat={handleRestoreDefaultSeat}
          onStartDuoMatch={handleStartDuoMatch}
          onBack={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}

      {screen === 'TEAM_MODE' && (
        <TeamModeScreen
          userProfile={profile}
          seatProfiles={seatProfiles}
          difficulty={selectedDifficulty}
          selectedDiceMode={selectedDiceMode}
          onSelectDifficulty={(diff) => {
            soundFx.buttonClick();
            setSelectedDifficulty(diff);
          }}
          onSelectDiceMode={handleSelectDiceMode}
          onSaveSeatProfile={handleSaveSeatProfile}
          onRestoreDefaultSeat={handleRestoreDefaultSeat}
          onStartTeamMatch={handleStartTeamMatch}
          onBack={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}

      {screen === 'PLAYER_SELECT' && (
        <PlayerSelectionScreen
          mode={selectedMode}
          playerCount={playerCount}
          players={players}
          selectedDiceMode={selectedDiceMode}
          onChangePlayerCount={handleChangePlayerCount}
          onUpdatePlayer={handleUpdatePlayer}
          onSaveSeatProfile={handleSaveSeatProfile}
          onRestoreDefaultSeat={handleRestoreDefaultSeat}
          onSelectDiceMode={handleSelectDiceMode}
          onStartMatch={handleStartMatch}
          onBack={() => {
            soundFx.buttonClick();
            setScreen(selectedMode === 'LOCAL_MULTIPLAYER' ? 'HOME' : 'MODE_SELECT');
          }}
        />
      )}

      {screen === 'TOURNAMENT' && (
        <TournamentScreen
          bracket={tournament}
          selectedDiceMode={selectedDiceMode}
          onChangeDifficulty={(diff) => {
            soundFx.buttonClick();
            const next = { ...tournament, difficulty: diff };
            setTournament(next);
            saveTournamentBracket(next);
          }}
          onSelectDiceMode={handleSelectDiceMode}
          onPlayMatch={handleStartTournamentMatch}
          onSimulateSemi2={handleSimulateSemi2}
          onResetBracket={handleResetBracket}
          onBack={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}

      {screen === 'LUCKY_7' && (
        <Lucky7Screen
          difficulty={selectedDifficulty}
          selectedDiceMode={selectedDiceMode}
          onSelectDifficulty={(diff) => {
            soundFx.buttonClick();
            setSelectedDifficulty(diff);
          }}
          onSelectDiceMode={handleSelectDiceMode}
          onStartLucky7={handleStartLucky7}
          onBack={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}

      {screen === 'PROFILE' && (
        <ProfileScreen
          profile={profile}
          seatProfiles={seatProfiles}
          onSaveSeatProfile={(color, name, avatarId, customAvatarPath) => {
            soundFx.buttonClick();
            handleSaveSeatProfile(color, name, avatarId, customAvatarPath);
          }}
          onRestoreDefaultSeat={handleRestoreDefaultSeat}
          onBack={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}

      {screen === 'GAME_BOARD' && activeMatch && (
        <GameBoardScreen
          gameState={activeMatch}
          settings={settings}
          onStateChange={handleMatchStateChange}
          onMatchFinished={handleMatchFinished}
          onToggleSfx={() =>
            handleUpdateSettings({
              ...settings,
              sfxEnabled: !settings.sfxEnabled,
            })
          }
          onToggleMusic={() =>
            handleUpdateSettings({
              ...settings,
              musicEnabled: !settings.musicEnabled,
            })
          }
          onOpenSettings={() => {
            soundFx.buttonClick();
            setShowSettings(true);
          }}
          onOpenRules={() => {
            soundFx.buttonClick();
            setShowRules(true);
          }}
          onExitToHome={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}

      {screen === 'WINNER' && finishedMatch && (
        <WinnerScreen
          finalState={finishedMatch}
          coinsEarned={lastRewards.coins}
          xpEarned={lastRewards.xp}
          animationsEnabled={settings.animationsEnabled}
          onPlayAgain={handlePlayAgain}
          onContinueTournament={
            finishedMatch.mode === 'TOURNAMENT'
              ? () => {
                  soundFx.buttonClick();
                  setScreen('TOURNAMENT');
                }
              : undefined
          }
          onBackHome={() => {
            soundFx.buttonClick();
            setScreen('HOME');
          }}
        />
      )}
      </div>

      {showSettings && (
        <SettingsModal
          settings={settings}
          onUpdate={handleUpdateSettings}
          onClose={() => {
            soundFx.buttonClick();
            setShowSettings(false);
          }}
        />
      )}

      {showRules && (
        <HowToPlayModal
          onClose={() => {
            soundFx.buttonClick();
            setShowRules(false);
          }}
        />
      )}

      {showAbout && (
        <AboutModal
          onClose={() => {
            soundFx.buttonClick();
            setShowAbout(false);
          }}
        />
      )}
    </>
  );
}
