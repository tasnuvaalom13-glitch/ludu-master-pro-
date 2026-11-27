import React from 'react';
import { ArrowLeft, Bot, Play, User } from 'lucide-react';
import { COLOR_META } from '../game/boardGeometry';
import type { DiceMode, GameMode, PlayerConfig } from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';
import { PlayerAvatar } from './PlayerAvatar';

interface PlayerSelectionScreenProps {
  mode: GameMode;
  playerCount: 2 | 3 | 4;
  players: PlayerConfig[];
  selectedDiceMode: DiceMode;
  onChangePlayerCount: (count: 2 | 3 | 4) => void;
  onUpdatePlayer: (index: number, patch: Partial<PlayerConfig>) => void;
  onSelectDiceMode: (diceMode: DiceMode) => void;
  onStartMatch: () => void;
  onBack: () => void;
}

export const PlayerSelectionScreen: React.FC<PlayerSelectionScreenProps> = ({
  mode,
  playerCount,
  players,
  selectedDiceMode,
  onChangePlayerCount,
  onUpdatePlayer,
  onSelectDiceMode,
  onStartMatch,
  onBack,
}) => {
  const allowedCounts: Array<2 | 3 | 4> =
    mode === 'LOCAL_MULTIPLAYER' ? [3, 4] : [2, 3, 4];

  return (
    <main className="min-h-dvh w-full luxury-navy-bg text-white flex flex-col items-center justify-center px-4 py-8 sm:px-8">
      <div className="w-full max-w-2xl flex flex-col gap-6">
        <div className="flex items-center justify-between gap-4">
          <button
            type="button"
            onClick={onBack}
            className="min-h-[44px] px-4 py-2 rounded-xl luxury-card border border-[#D9A94A]/35 text-white font-medium text-sm inline-flex items-center gap-2 cursor-pointer whitespace-nowrap shrink-0"
          >
            <ArrowLeft className="w-4 h-4 text-[#F4C45E] shrink-0" />
            <span>Back</span>
          </button>
          <span className="text-sm text-slate-300 font-medium whitespace-nowrap">
            Step 2 of 2 ·{' '}
            {mode === 'VS_COMPUTER' ? 'Vs Computer' : 'Local Multiplayer'}
          </span>
        </div>

        <div className="flex flex-col gap-2">
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-white tracking-tight">
            Players & Corners
          </h1>
          <p className="text-sm sm:text-base text-slate-300">
            Customize names and assign human or computer seats around the 2D board.
          </p>
        </div>

        {/* Player count selector */}
        <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <span className="font-display text-base font-bold text-white">
            Number of Players
          </span>
          <div
            className={`grid gap-2 p-1 bg-[#101C36] rounded-xl border border-white/15 ${
              allowedCounts.length === 2 ? 'grid-cols-2' : 'grid-cols-3'
            }`}
          >
            {allowedCounts.map((count) => (
              <button
                key={count}
                type="button"
                onClick={() => onChangePlayerCount(count)}
                className={`min-h-[44px] px-4 py-2 rounded-lg text-sm font-bold transition-colors cursor-pointer whitespace-nowrap font-mono-num ${
                  playerCount === count
                    ? 'bg-[#F4C45E] text-[#101C36] shadow-sm'
                    : 'text-slate-300 hover:text-white'
                }`}
              >
                {count} Players
              </button>
            ))}
          </div>
        </div>

        {/* Player slot rows */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          {players.map((player, index) => {
            const meta = COLOR_META[player.color];
            return (
              <div
                key={player.color}
                className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-3"
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2.5">
                    <PlayerAvatar avatarId={player.avatarId ?? index} size="sm" />
                    <span
                      className="w-3.5 h-3.5 rounded-full shrink-0 border border-white/40"
                      style={{ backgroundColor: meta.primary }}
                      aria-hidden="true"
                    />
                    <span className="font-display font-bold text-sm text-white">
                      {meta.label}
                    </span>
                  </div>

                  <button
                    type="button"
                    onClick={() =>
                      onUpdatePlayer(index, {
                        isComputer: !player.isComputer,
                        name: player.name.trim() || `Player ${index + 1}`,
                      })
                    }
                    className={`min-h-[36px] px-3 py-1 rounded-lg text-xs font-semibold inline-flex items-center gap-1.5 transition-colors cursor-pointer border whitespace-nowrap shrink-0 ${
                      player.isComputer
                        ? 'bg-[#20B981]/20 border-[#20B981]/50 text-[#7CE0B8]'
                        : 'bg-[#358CEB]/20 border-[#358CEB]/50 text-[#87BFF5]'
                    }`}
                  >
                    {player.isComputer ? (
                      <>
                        <Bot className="w-3.5 h-3.5 shrink-0" />
                        <span>Computer</span>
                      </>
                    ) : (
                      <>
                        <User className="w-3.5 h-3.5 shrink-0" />
                        <span>Human</span>
                      </>
                    )}
                  </button>
                </div>

                <label className="flex flex-col gap-1">
                  <span className="sr-only">Player {index + 1} Name</span>
                  <input
                    type="text"
                    maxLength={16}
                    value={player.name}
                    onChange={(e) =>
                      onUpdatePlayer(index, { name: e.target.value })
                    }
                    placeholder={`Player ${index + 1}`}
                    className="w-full min-h-[44px] px-3.5 py-2 rounded-xl bg-[#101C36] border border-white/15 text-white text-sm font-medium focus:outline-none focus:border-[#F4C45E] transition-colors"
                  />
                </label>
              </div>
            );
          })}
        </div>

        <DiceModeSelector
          selectedDiceMode={selectedDiceMode}
          onSelectDiceMode={onSelectDiceMode}
        />

        <button
          type="button"
          onClick={onStartMatch}
          className="luxury-btn w-full min-h-[56px] px-6 py-3.5 rounded-2xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-xl flex items-center justify-center gap-2.5 cursor-pointer whitespace-nowrap"
        >
          <Play className="w-5 h-5 fill-current shrink-0" />
          <span>Start Match</span>
        </button>
      </div>
    </main>
  );
};
