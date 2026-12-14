import React, { useState } from 'react';
import { ArrowLeft, Bot, Pencil, Play, User } from 'lucide-react';
import { COLOR_META } from '../game/boardGeometry';
import {
  MAX_PLAYER_NAME_LENGTH,
  defaultSeatAvatarId,
  defaultSeatName,
  getDraftNameLength,
  hasDuplicatePlayerName,
  isDraftNameBlank,
  limitDraftPlayerName,
  sanitizePlayerName,
} from '../game/playerProfileUtils';
import type { DiceMode, GameMode, PlayerColor, PlayerConfig, SeatProfile } from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';
import { EditPlayerProfileModal } from './EditPlayerProfileModal';
import { PlayerAvatar } from './PlayerAvatar';

interface PlayerSelectionScreenProps {
  mode: GameMode;
  playerCount: 2 | 3 | 4;
  players: PlayerConfig[];
  selectedDiceMode: DiceMode;
  onChangePlayerCount: (count: 2 | 3 | 4) => void;
  onUpdatePlayer: (index: number, patch: Partial<PlayerConfig>) => void;
  onSaveSeatProfile: (
    color: PlayerColor,
    name: string,
    avatarId: number,
    customAvatarPath: string | null
  ) => void;
  onRestoreDefaultSeat: (color: PlayerColor) => SeatProfile;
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
  onSaveSeatProfile,
  onRestoreDefaultSeat,
  onSelectDiceMode,
  onStartMatch,
  onBack,
}) => {
  const [editingIndex, setEditingIndex] = useState<number | null>(null);
  const allowedCounts: Array<2 | 3 | 4> =
    mode === 'LOCAL_MULTIPLAYER' ? [3, 4] : [2, 3, 4];

  const resolvedNames = players.map((p, idx) =>
    sanitizePlayerName(p.name, `Player ${idx + 1}`)
  );
  const duplicateDetected = resolvedNames.some((n, i) =>
    hasDuplicatePlayerName(
      n,
      resolvedNames.filter((_, j) => j !== i)
    )
  );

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
            Customize names (up to {MAX_PLAYER_NAME_LENGTH} chars, English/বাংলা), choose avatars, and assign seats.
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
            const len = getDraftNameLength(player.name);
            const isBlank = isDraftNameBlank(player.name);
            return (
              <div
                key={player.color}
                className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-3"
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 min-w-0">
                    <PlayerAvatar
                      avatarId={player.avatarId ?? defaultSeatAvatarId(player.color)}
                      customAvatarUrl={player.customAvatarPath}
                      size="sm"
                    />
                    <span
                      className="w-3 h-3 rounded-full shrink-0 border border-white/40"
                      style={{ backgroundColor: meta.primary }}
                      aria-hidden="true"
                    />
                    <span className="font-display font-bold text-sm text-white truncate">
                      {meta.label}
                    </span>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() => setEditingIndex(index)}
                      aria-label={`Edit ${player.name} profile`}
                      className="min-h-[34px] px-2.5 py-1 rounded-lg bg-[#101C36] border border-[#F4C45E]/55 text-[#F4C45E] text-xs font-bold inline-flex items-center gap-1 cursor-pointer hover:bg-[#1E335C]"
                    >
                      <Pencil className="w-3 h-3" />
                      <span>Edit</span>
                    </button>

                    <button
                      type="button"
                      onClick={() =>
                        onUpdatePlayer(index, {
                          isComputer: !player.isComputer,
                          name: sanitizePlayerName(player.name, `Player ${index + 1}`),
                        })
                      }
                      className={`min-h-[34px] px-2.5 py-1 rounded-lg text-xs font-semibold inline-flex items-center gap-1 transition-colors cursor-pointer border whitespace-nowrap ${
                        player.isComputer
                          ? 'bg-[#20B981]/20 border-[#20B981]/50 text-[#7CE0B8]'
                          : 'bg-[#358CEB]/20 border-[#358CEB]/50 text-[#87BFF5]'
                      }`}
                    >
                      {player.isComputer ? (
                        <>
                          <Bot className="w-3.5 h-3.5 shrink-0" />
                          <span>CPU</span>
                        </>
                      ) : (
                        <>
                          <User className="w-3.5 h-3.5 shrink-0" />
                          <span>Human</span>
                        </>
                      )}
                    </button>
                  </div>
                </div>

                <label className="flex flex-col gap-1">
                  <div className="flex items-center justify-between text-[11px]">
                    <span className={isBlank ? 'text-[#F58E94]' : 'text-slate-400'}>
                      {isBlank ? `Defaults to Player ${index + 1}` : 'English / বাংলা'}
                    </span>
                    <span className="font-mono-num text-[#F4C45E]">
                      {len}/{MAX_PLAYER_NAME_LENGTH}
                    </span>
                  </div>
                  <input
                    type="text"
                    value={player.name}
                    onChange={(e) =>
                      onUpdatePlayer(index, {
                        name: limitDraftPlayerName(e.target.value),
                      })
                    }
                    placeholder={`Player ${index + 1}`}
                    className={`w-full min-h-[44px] px-3.5 py-2 rounded-xl bg-[#101C36] border text-white text-sm font-medium focus:outline-none transition-colors ${
                      isBlank
                        ? 'border-[#E74750] focus:border-[#E74750]'
                        : 'border-white/15 focus:border-[#F4C45E]'
                    }`}
                  />
                </label>
              </div>
            );
          })}
        </div>

        {duplicateDetected && (
          <div className="rounded-xl bg-[#F4C45E]/15 border border-[#F4C45E]/45 px-4 py-2.5 text-xs text-[#F4C45E]">
            Two or more players share the same display name. Colors and corner badges still keep every player distinct.
          </div>
        )}

        <DiceModeSelector
          selectedDiceMode={selectedDiceMode}
          onSelectDiceMode={onSelectDiceMode}
        />

        <button
          type="button"
          onClick={() => {
            players.forEach((p, idx) => {
              const clean = sanitizePlayerName(p.name, `Player ${idx + 1}`);
              onSaveSeatProfile(
                p.color,
                clean,
                p.avatarId ?? defaultSeatAvatarId(p.color),
                p.customAvatarPath ?? null
              );
            });
            onStartMatch();
          }}
          className="luxury-btn w-full min-h-[56px] px-6 py-3.5 rounded-2xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-xl flex items-center justify-center gap-2.5 cursor-pointer whitespace-nowrap"
        >
          <Play className="w-5 h-5 fill-current shrink-0" />
          <span>Start Match</span>
        </button>
      </div>

      {editingIndex !== null && players[editingIndex] && (
        <EditPlayerProfileModal
          playerColor={players[editingIndex].color}
          slotLabel={`${COLOR_META[players[editingIndex].color].label} Corner (${players[editingIndex].isComputer ? 'CPU' : 'Human'})`}
          initialName={players[editingIndex].name}
          initialAvatarId={
            players[editingIndex].avatarId ?? defaultSeatAvatarId(players[editingIndex].color)
          }
          initialCustomAvatarPath={players[editingIndex].customAvatarPath}
          otherPlayerNames={resolvedNames.filter((_, i) => i !== editingIndex)}
          onSave={(newName, newAvatarId, newCustomUrl) => {
            const target = players[editingIndex];
            onUpdatePlayer(editingIndex, {
              name: newName,
              avatarId: newAvatarId,
              customAvatarPath: newCustomUrl,
            });
            onSaveSeatProfile(target.color, newName, newAvatarId, newCustomUrl);
          }}
          onRestoreDefault={() => {
            const target = players[editingIndex];
            const restored = onRestoreDefaultSeat(target.color);
            onUpdatePlayer(editingIndex, {
              name: defaultSeatName(target.color),
              avatarId: restored.avatarId,
              customAvatarPath: restored.customAvatarPath,
            });
          }}
          onClose={() => setEditingIndex(null)}
        />
      )}
    </main>
  );
};

