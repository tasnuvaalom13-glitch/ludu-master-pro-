import React, { useState } from 'react';
import {
  ArrowLeft,
  Bot,
  CheckCircle2,
  Crown,
  LockOpen,
  Play,
  Shield,
  User,
  Users,
} from 'lucide-react';
import { COLOR_META } from '../game/boardGeometry';
import { buildDefaultTeamPlayers } from '../game/ludoEngine';
import type {
  AiDifficulty,
  DiceMode,
  PlayerConfig,
  TeamControlMode,
  UserProfile,
} from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';
import { PlayerAvatar } from './PlayerAvatar';

interface TeamModeScreenProps {
  userProfile: UserProfile;
  difficulty: AiDifficulty;
  selectedDiceMode: DiceMode;
  onSelectDifficulty: (diff: AiDifficulty) => void;
  onSelectDiceMode: (diceMode: DiceMode) => void;
  onStartTeamMatch: (
    teamControlMode: TeamControlMode,
    players: PlayerConfig[],
    difficulty: AiDifficulty
  ) => void;
  onBack: () => void;
}

export const TeamModeScreen: React.FC<TeamModeScreenProps> = ({
  userProfile,
  difficulty,
  selectedDiceMode,
  onSelectDifficulty,
  onSelectDiceMode,
  onStartTeamMatch,
  onBack,
}) => {
  const [teamControlMode, setTeamControlMode] =
    useState<TeamControlMode>('UNLOCK_PARTNER');
  const [players, setPlayers] = useState<PlayerConfig[]>(() =>
    buildDefaultTeamPlayers(userProfile)
  );

  const hasCpuPlayer = players.some((p) => p.isComputer);

  const applyRosterPreset = (preset: 'LOCAL_4' | 'HUMANS_VS_CPU' | 'SOLO_TEAM') => {
    setPlayers((prev) =>
      prev.map((p) => {
        if (preset === 'LOCAL_4') {
          return { ...p, isComputer: false };
        }
        if (preset === 'HUMANS_VS_CPU') {
          const isTeam2 = p.color === 'GREEN' || p.color === 'BLUE';
          return { ...p, isComputer: isTeam2 };
        }
        // SOLO_TEAM: Player 1 (RED) is human; partner YELLOW & opponents GREEN/BLUE are CPU
        return { ...p, isComputer: p.color !== 'RED' };
      })
    );
  };

  const updateSeat = (index: number, patch: Partial<PlayerConfig>) => {
    setPlayers((prev) =>
      prev.map((p, i) => (i === index ? { ...p, ...patch } : p))
    );
  };

  const handleStart = () => {
    const cleaned = players.map((p, idx) => ({
      ...p,
      name: p.name.trim() || `Player ${idx + 1}`,
    }));
    onStartTeamMatch(teamControlMode, cleaned, difficulty);
  };

  const team1Indices = [0, 2]; // RED + YELLOW (opposite corners)
  const team2Indices = [1, 3]; // GREEN + BLUE (opposite corners)

  return (
    <main className="min-h-dvh w-full luxury-navy-bg text-white flex flex-col items-center justify-center px-4 py-6 sm:px-8">
      <div className="w-full max-w-3xl flex flex-col gap-5">
        {/* Top Bar */}
        <div className="flex items-center justify-between gap-4">
          <button
            type="button"
            onClick={onBack}
            className="min-h-[44px] px-4 py-2 rounded-xl luxury-card border border-[#D9A94A]/35 text-white font-medium text-sm inline-flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <ArrowLeft className="w-4 h-4 text-[#F4C45E] shrink-0" />
            <span>Home</span>
          </button>
          <span className="text-xs sm:text-sm text-[#F4C45E] font-semibold whitespace-nowrap">
            2 VS 2 Team Mode · 8 Tokens to Win
          </span>
        </div>

        {/* Title */}
        <div className="flex flex-col gap-1.5">
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-white tracking-tight">
            2 VS 2 Team Mode
          </h1>
          <p className="text-sm text-slate-300">
            Opposite corners team up: <span className="text-white font-semibold">Team 1 (Red & Yellow)</span> vs{' '}
            <span className="text-white font-semibold">Team 2 (Green & Blue)</span>. Win when all 8 team tokens reach Home.
          </p>
        </div>

        {/* TEAM CONTROL SETTINGS SECTION */}
        <section aria-label="Team Control Settings" className="flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2">
            <h2 className="font-display text-base sm:text-lg font-bold text-[#F4C45E] uppercase tracking-wider">
              Team Control Settings
            </h2>
            <span className="text-xs text-slate-300">Choose 1 rule for this match</span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {/* OPTION 1: UNLOCK PARTNER CONTROL */}
            <button
              type="button"
              onClick={() => setTeamControlMode('UNLOCK_PARTNER')}
              aria-pressed={teamControlMode === 'UNLOCK_PARTNER'}
              className={`text-left rounded-2xl p-5 border-2 transition-all duration-150 cursor-pointer flex flex-col justify-between gap-4 ${
                teamControlMode === 'UNLOCK_PARTNER'
                  ? 'bg-gradient-to-br from-[#243F70] to-[#172849] border-[#F4C45E] shadow-[0_12px_28px_rgba(244,196,94,0.22)]'
                  : 'luxury-card border-white/15 opacity-85 hover:opacity-100 hover:border-white/30'
              }`}
            >
              <div className="flex items-start justify-between gap-3 w-full">
                <div
                  className={`w-12 h-12 rounded-xl flex items-center justify-center border ${
                    teamControlMode === 'UNLOCK_PARTNER'
                      ? 'bg-[#F4C45E]/20 border-[#F4C45E]/60 text-[#F4C45E]'
                      : 'bg-white/10 border-white/15 text-slate-200'
                  }`}
                >
                  <LockOpen className="w-6 h-6" />
                </div>

                <div
                  className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-bold border ${
                    teamControlMode === 'UNLOCK_PARTNER'
                      ? 'bg-[#F4C45E] text-[#101C36] border-[#F4C45E]'
                      : 'bg-[#101C36]/70 text-slate-300 border-white/15'
                  }`}
                >
                  {teamControlMode === 'UNLOCK_PARTNER' && (
                    <CheckCircle2 className="w-3.5 h-3.5 shrink-0" />
                  )}
                  <span>{teamControlMode === 'UNLOCK_PARTNER' ? 'SELECTED' : 'OPTION 1'}</span>
                </div>
              </div>

              <div>
                <h3 className="font-display text-lg font-extrabold text-white tracking-tight">
                  UNLOCK PARTNER CONTROL
                </h3>
                <p className="text-xs sm:text-sm text-slate-200/90 mt-1.5 leading-relaxed">
                  Control your partner&apos;s tokens after finishing all 4 of your own tokens.
                </p>
              </div>
            </button>

            {/* OPTION 2: FULL TEAM CONTROL */}
            <button
              type="button"
              onClick={() => setTeamControlMode('FULL_CONTROL')}
              aria-pressed={teamControlMode === 'FULL_CONTROL'}
              className={`text-left rounded-2xl p-5 border-2 transition-all duration-150 cursor-pointer flex flex-col justify-between gap-4 ${
                teamControlMode === 'FULL_CONTROL'
                  ? 'bg-gradient-to-br from-[#243F70] to-[#172849] border-[#F4C45E] shadow-[0_12px_28px_rgba(244,196,94,0.22)]'
                  : 'luxury-card border-white/15 opacity-85 hover:opacity-100 hover:border-white/30'
              }`}
            >
              <div className="flex items-start justify-between gap-3 w-full">
                <div
                  className={`w-12 h-12 rounded-xl flex items-center justify-center border ${
                    teamControlMode === 'FULL_CONTROL'
                      ? 'bg-[#F4C45E]/20 border-[#F4C45E]/60 text-[#F4C45E]'
                      : 'bg-white/10 border-white/15 text-slate-200'
                  }`}
                >
                  <Crown className="w-6 h-6" />
                </div>

                <div
                  className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-bold border ${
                    teamControlMode === 'FULL_CONTROL'
                      ? 'bg-[#F4C45E] text-[#101C36] border-[#F4C45E]'
                      : 'bg-[#101C36]/70 text-slate-300 border-white/15'
                  }`}
                >
                  {teamControlMode === 'FULL_CONTROL' && (
                    <CheckCircle2 className="w-3.5 h-3.5 shrink-0" />
                  )}
                  <span>{teamControlMode === 'FULL_CONTROL' ? 'SELECTED' : 'OPTION 2'}</span>
                </div>
              </div>

              <div>
                <h3 className="font-display text-lg font-extrabold text-white tracking-tight">
                  FULL TEAM CONTROL
                </h3>
                <p className="text-xs sm:text-sm text-slate-200/90 mt-1.5 leading-relaxed">
                  Both teammates can control all 8 team tokens from the beginning.
                </p>
              </div>
            </button>
          </div>
        </section>

        {/* Quick Setup Presets */}
        <div className="luxury-card rounded-2xl border border-white/15 p-3.5 flex flex-wrap items-center justify-between gap-2.5">
          <div className="flex items-center gap-2 text-xs font-bold text-slate-200">
            <Users className="w-4 h-4 text-[#F4C45E]" />
            <span>Quick Lineup:</span>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => applyRosterPreset('LOCAL_4')}
              className="px-3 py-1.5 rounded-lg bg-[#101C36] border border-white/15 hover:border-[#F4C45E]/70 text-xs font-semibold text-white cursor-pointer"
            >
              4 Local Players
            </button>
            <button
              type="button"
              onClick={() => applyRosterPreset('HUMANS_VS_CPU')}
              className="px-3 py-1.5 rounded-lg bg-[#101C36] border border-white/15 hover:border-[#F4C45E]/70 text-xs font-semibold text-white cursor-pointer"
            >
              2 Humans vs 2 CPU
            </button>
            <button
              type="button"
              onClick={() => applyRosterPreset('SOLO_TEAM')}
              className="px-3 py-1.5 rounded-lg bg-[#101C36] border border-white/15 hover:border-[#F4C45E]/70 text-xs font-semibold text-white cursor-pointer"
            >
              You + CPU vs 2 CPU
            </button>
          </div>
        </div>

        {/* Team 1 & Team 2 Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          {[
            { teamNum: 1, title: 'TEAM 1 · Opposite Corners', subtitle: 'Ruby Red + Royal Yellow', indices: team1Indices, border: 'border-[#F4C45E]/45' },
            { teamNum: 2, title: 'TEAM 2 · Opposite Corners', subtitle: 'Emerald Green + Sapphire Blue', indices: team2Indices, border: 'border-[#358CEB]/45' },
          ].map((team) => (
            <div
              key={team.teamNum}
              className={`luxury-card rounded-2xl border ${team.border} p-4 flex flex-col gap-3`}
            >
              <div className="flex items-center justify-between gap-2">
                <div>
                  <h3 className="font-display text-sm font-extrabold text-white">
                    {team.title}
                  </h3>
                  <p className="text-[11px] text-slate-300">{team.subtitle}</p>
                </div>
                <Shield
                  className={`w-5 h-5 ${
                    team.teamNum === 1 ? 'text-[#F4C45E]' : 'text-[#87BFF5]'
                  }`}
                />
              </div>

              {team.indices.map((seatIdx) => {
                const p = players[seatIdx];
                const meta = COLOR_META[p.color];
                return (
                  <div
                    key={p.color}
                    className="rounded-xl bg-[#101C36]/90 border border-white/10 p-2.5 flex flex-col gap-2"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <PlayerAvatar avatarId={p.avatarId ?? seatIdx} size="sm" className="!w-7 !h-7" />
                        <span
                          className="w-3 h-3 rounded-full border border-white/50 shrink-0"
                          style={{ backgroundColor: meta.primary }}
                        />
                        <span className="font-display text-xs font-bold text-white">
                          {meta.label}
                        </span>
                      </div>

                      <button
                        type="button"
                        onClick={() =>
                          updateSeat(seatIdx, { isComputer: !p.isComputer })
                        }
                        className={`min-h-[30px] px-2.5 py-1 rounded-lg text-[11px] font-semibold inline-flex items-center gap-1 cursor-pointer border ${
                          p.isComputer
                            ? 'bg-[#20B981]/20 border-[#20B981]/50 text-[#7CE0B8]'
                            : 'bg-[#358CEB]/20 border-[#358CEB]/50 text-[#87BFF5]'
                        }`}
                      >
                        {p.isComputer ? (
                          <>
                            <Bot className="w-3 h-3" />
                            <span>CPU</span>
                          </>
                        ) : (
                          <>
                            <User className="w-3 h-3" />
                            <span>Human</span>
                          </>
                        )}
                      </button>
                    </div>

                    <input
                      type="text"
                      maxLength={16}
                      value={p.name}
                      onChange={(e) => updateSeat(seatIdx, { name: e.target.value })}
                      placeholder={`Player ${seatIdx + 1}`}
                      className="w-full min-h-[38px] px-3 rounded-lg bg-[#172849] border border-white/10 text-white text-xs font-medium focus:outline-none focus:border-[#F4C45E]"
                    />
                  </div>
                );
              })}
            </div>
          ))}
        </div>

        {/* AI Difficulty if any CPU seat enabled */}
        {hasCpuPlayer && (
          <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <h3 className="font-display text-sm font-bold text-white">
                AI Teammate & Opponent Difficulty
              </h3>
              <p className="text-xs text-slate-300">
                Adjusts CPU tactics only — dice odds remain identical for all 4 seats.
              </p>
            </div>
            <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[#101C36] border border-white/15 shrink-0">
              {(['EASY', 'MEDIUM', 'HARD'] as AiDifficulty[]).map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => onSelectDifficulty(d)}
                  className={`min-h-[38px] px-3 py-1 rounded-lg text-xs font-bold cursor-pointer transition-colors ${
                    difficulty === d
                      ? 'bg-[#F4C45E] text-[#101C36]'
                      : 'text-slate-300 hover:text-white'
                  }`}
                >
                  {d.charAt(0) + d.slice(1).toLowerCase()}
                </button>
              ))}
            </div>
          </div>
        )}

        <DiceModeSelector
          selectedDiceMode={selectedDiceMode}
          onSelectDiceMode={onSelectDiceMode}
        />

        {/* Start Button */}
        <button
          type="button"
          onClick={handleStart}
          className="luxury-btn w-full min-h-[54px] px-6 py-3.5 rounded-2xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-lg flex items-center justify-center gap-2.5 cursor-pointer"
        >
          <Play className="w-5 h-5 fill-current shrink-0" />
          <span>Start 2v2 Team Match</span>
        </button>
      </div>
    </main>
  );
};
