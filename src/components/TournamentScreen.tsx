import React from 'react';
import { ArrowLeft, Coins, Play, RotateCcw, Trophy } from 'lucide-react';
import type { AiDifficulty, DiceMode, TournamentBracket } from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';
import { PlayerAvatar } from './PlayerAvatar';

interface TournamentScreenProps {
  bracket: TournamentBracket;
  selectedDiceMode: DiceMode;
  onChangeDifficulty: (d: AiDifficulty) => void;
  onSelectDiceMode: (diceMode: DiceMode) => void;
  onPlayMatch: (stage: 'SEMI_1' | 'FINAL') => void;
  onSimulateSemi2: () => void;
  onResetBracket: () => void;
  onBack: () => void;
}

export const TournamentScreen: React.FC<TournamentScreenProps> = ({
  bracket,
  selectedDiceMode,
  onChangeDifficulty,
  onSelectDiceMode,
  onPlayMatch,
  onSimulateSemi2,
  onResetBracket,
  onBack,
}) => {
  const semi1Done = Boolean(bracket.semi1.winnerName);
  const semi2Done = Boolean(bracket.semi2.winnerName);
  const semi1WonByHuman =
    bracket.semi1.winnerSide === 'A' ||
    (!bracket.semi1.winnerSide &&
      bracket.semi1.winnerName === bracket.semi1.playerA.name);
  const canPlayFinal =
    semi1Done && semi2Done && semi1WonByHuman && !bracket.championName;

  return (
    <main className="min-h-dvh w-full luxury-navy-bg text-white flex flex-col items-center justify-center px-4 py-8 sm:px-8">
      <div className="w-full max-w-2xl flex flex-col gap-6">
        <div className="flex items-center justify-between gap-4">
          <button
            type="button"
            onClick={onBack}
            className="min-h-[44px] px-4 py-2 rounded-xl luxury-card border border-[#D9A94A]/35 text-white font-medium text-sm inline-flex items-center gap-2 cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4 text-[#F4C45E] shrink-0" />
            <span>Home</span>
          </button>

          <button
            type="button"
            onClick={onResetBracket}
            className="min-h-[44px] px-4 py-2 rounded-xl luxury-card border border-white/15 text-slate-200 hover:text-white font-medium text-xs inline-flex items-center gap-1.5 cursor-pointer"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span>New Cup</span>
          </button>
        </div>

        <div className="flex items-start justify-between gap-4 flex-wrap">
          <div>
            <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-white tracking-tight flex items-center gap-3">
              <Trophy className="w-8 h-8 text-[#F4C45E] shrink-0" />
              <span>Offline Cup</span>
            </h1>
            <p className="text-sm text-slate-300 mt-1">
              Win Semifinal 1 and the Championship Final to earn +250 Gold Coins.
            </p>
          </div>

          <div className="luxury-card rounded-2xl border border-[#F4C45E]/45 px-4 py-2.5 flex items-center gap-2">
            <Coins className="w-4 h-4 text-[#F4C45E]" />
            <span className="font-mono-num text-sm font-bold text-[#F4C45E]">
              Prize: 250 Coins
            </span>
          </div>
        </div>

        {/* Difficulty */}
        {!semi1Done && (
          <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <span className="font-display text-sm font-bold text-white">
              Tournament AI Difficulty
            </span>
            <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[#101C36] border border-white/15">
              {(['EASY', 'MEDIUM', 'HARD'] as AiDifficulty[]).map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => onChangeDifficulty(d)}
                  className={`min-h-[38px] px-3 py-1 rounded-lg text-xs font-bold cursor-pointer ${
                    bracket.difficulty === d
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

        {/* Bracket Matches */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          {/* Semifinal 1 */}
          <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-wider text-[#F4C45E]">
                Semifinal 1
              </span>
              {bracket.semi1.winnerName && (
                <span className="text-xs font-semibold text-[#7CE0B8]">
                  Winner: {bracket.semi1.winnerName}
                </span>
              )}
            </div>

            <div className="flex flex-col gap-2">
              {[
                { p: bracket.semi1.playerA, side: 'A' as const },
                { p: bracket.semi1.playerB, side: 'B' as const },
              ].map(({ p, side }) => {
                const isWinner = bracket.semi1.winnerSide
                  ? bracket.semi1.winnerSide === side
                  : bracket.semi1.winnerName === p.name;
                return (
                  <div
                    key={`${side}_${p.playerId ?? p.name}`}
                    className={`rounded-xl px-3 py-2 flex items-center justify-between border ${
                      isWinner
                        ? 'bg-[#20B981]/20 border-[#20B981]/60'
                        : 'bg-[#101C36]/85 border-white/10'
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <PlayerAvatar
                        avatarId={p.avatarId}
                        customAvatarUrl={p.customAvatarPath}
                        size="sm"
                      />
                      <span className="text-sm font-semibold text-white truncate">
                        {p.name}
                      </span>
                    </div>
                  </div>
                );
              })}
            </div>

            {!semi1Done && (
              <button
                type="button"
                onClick={() => onPlayMatch('SEMI_1')}
                className="luxury-btn min-h-[44px] w-full rounded-xl bg-gradient-to-b from-[#20B981] to-[#127853] text-white font-display font-bold text-sm inline-flex items-center justify-center gap-2 cursor-pointer"
              >
                <Play className="w-4 h-4 fill-current" />
                <span>Play Semifinal 1</span>
              </button>
            )}
          </div>

          {/* Semifinal 2 */}
          <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-wider text-[#87BFF5]">
                Semifinal 2
              </span>
              {bracket.semi2.winnerName && (
                <span className="text-xs font-semibold text-[#F4C45E]">
                  Winner: {bracket.semi2.winnerName}
                </span>
              )}
            </div>

            <div className="flex flex-col gap-2">
              {[
                { p: bracket.semi2.playerA, side: 'A' as const },
                { p: bracket.semi2.playerB, side: 'B' as const },
              ].map(({ p, side }) => {
                const isWinner = bracket.semi2.winnerSide
                  ? bracket.semi2.winnerSide === side
                  : bracket.semi2.winnerName === p.name;
                return (
                  <div
                    key={`${side}_${p.playerId ?? p.name}`}
                    className={`rounded-xl px-3 py-2 flex items-center justify-between border ${
                      isWinner
                        ? 'bg-[#F4C45E]/20 border-[#F4C45E]/60'
                        : 'bg-[#101C36]/85 border-white/10'
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <PlayerAvatar
                        avatarId={p.avatarId}
                        customAvatarUrl={p.customAvatarPath}
                        size="sm"
                      />
                      <span className="text-sm font-semibold text-white truncate">
                        {p.name}
                      </span>
                    </div>
                  </div>
                );
              })}
            </div>

            {!semi2Done && (
              <button
                type="button"
                onClick={onSimulateSemi2}
                className="luxury-btn min-h-[44px] w-full rounded-xl bg-gradient-to-b from-[#358CEB] to-[#1B58A6] text-white font-display font-bold text-sm cursor-pointer"
              >
                Draw Semifinal 2 Winner
              </button>
            )}
          </div>
        </div>

        {/* Championship Final */}
        <div className="luxury-card rounded-2xl border border-[#F4C45E]/45 p-5 flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <h2 className="font-display text-lg font-bold text-white flex items-center gap-2">
              <Trophy className="w-5 h-5 text-[#F4C45E]" />
              <span>Championship Final</span>
            </h2>
            {bracket.championName && (
              <span className="text-sm font-bold text-[#F4C45E]">
                Champion: {bracket.championName}
              </span>
            )}
          </div>

          {bracket.finalMatch ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {[
                { p: bracket.finalMatch.playerA, side: 'A' as const },
                { p: bracket.finalMatch.playerB, side: 'B' as const },
              ].map(({ p, side }) => {
                const isChamp = bracket.championSide
                  ? bracket.championSide === side
                  : bracket.championName === p.name;
                return (
                  <div
                    key={`${side}_${p.playerId ?? p.name}`}
                    className={`rounded-xl px-3.5 py-2.5 flex items-center gap-2.5 border ${
                      isChamp
                        ? 'bg-[#F4C45E]/20 border-[#F4C45E]'
                        : 'bg-[#101C36]/85 border-white/15'
                    }`}
                  >
                    <PlayerAvatar
                      avatarId={p.avatarId}
                      customAvatarUrl={p.customAvatarPath}
                      size="sm"
                    />
                    <span className="text-sm font-bold text-white truncate">
                      {p.name}
                    </span>
                  </div>
                );
              })}
            </div>
          ) : (
            <p className="text-xs text-slate-300">
              Complete both semifinals to unlock the Championship Final match.
            </p>
          )}

          {canPlayFinal && (
            <button
              type="button"
              onClick={() => onPlayMatch('FINAL')}
              className="luxury-btn min-h-[50px] w-full rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-base inline-flex items-center justify-center gap-2 cursor-pointer"
            >
              <Play className="w-5 h-5 fill-current" />
              <span>Play Championship Final</span>
            </button>
          )}

          {semi1Done && !semi1WonByHuman && (
            <div className="rounded-xl bg-[#E74750]/20 border border-[#E74750]/45 p-3 flex items-center justify-between gap-3">
              <span className="text-xs text-white/90">
                Eliminated in Semifinal 1. Start a New Cup to try again!
              </span>
              <button
                type="button"
                onClick={onResetBracket}
                className="min-h-[38px] px-3.5 rounded-lg bg-[#F4C45E] text-[#101C36] font-bold text-xs cursor-pointer shrink-0"
              >
                New Cup
              </button>
            </div>
          )}
        </div>
      </div>
    </main>
  );
};
