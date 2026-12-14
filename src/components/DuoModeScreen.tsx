import React, { useState } from 'react';
import { ArrowLeft, Bot, Pencil, Play, Users } from 'lucide-react';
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
import type {
  AiDifficulty,
  DiceMode,
  PlayerColor,
  PlayerConfig,
  SeatProfile,
  UserProfile,
} from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';
import { EditPlayerProfileModal } from './EditPlayerProfileModal';
import { PlayerAvatar } from './PlayerAvatar';

interface DuoModeScreenProps {
  userProfile: UserProfile;
  seatProfiles: Record<PlayerColor, SeatProfile>;
  difficulty: AiDifficulty;
  selectedDiceMode: DiceMode;
  onSelectDifficulty: (d: AiDifficulty) => void;
  onSelectDiceMode: (diceMode: DiceMode) => void;
  onSaveSeatProfile: (
    color: PlayerColor,
    name: string,
    avatarId: number,
    customAvatarPath: string | null
  ) => void;
  onRestoreDefaultSeat: (color: PlayerColor) => SeatProfile;
  onStartDuoMatch: (
    subMode: 'DUO_AI' | 'DUO_LOCAL',
    players: PlayerConfig[],
    difficulty: AiDifficulty
  ) => void;
  onBack: () => void;
}

export const DuoModeScreen: React.FC<DuoModeScreenProps> = ({
  userProfile,
  seatProfiles,
  difficulty,
  selectedDiceMode,
  onSelectDifficulty,
  onSelectDiceMode,
  onSaveSeatProfile,
  onRestoreDefaultSeat,
  onStartDuoMatch,
  onBack,
}) => {
  const [subMode, setSubMode] = useState<'DUO_AI' | 'DUO_LOCAL'>('DUO_AI');

  const redSeat = seatProfiles.RED;
  const yellowSeat = seatProfiles.YELLOW;

  const [p1Draft, setP1Draft] = useState<PlayerConfig>(() => ({
    color: 'RED',
    name: sanitizePlayerName(redSeat?.name ?? userProfile.name, 'Player 1'),
    isComputer: false,
    avatarId: redSeat?.avatarId ?? userProfile.avatarId,
    customAvatarPath: redSeat?.customAvatarPath ?? userProfile.customAvatarPath ?? null,
    playerId: 'player_red',
  }));
  const [p2Draft, setP2Draft] = useState<PlayerConfig>(() => ({
    color: 'YELLOW',
    name: yellowSeat?.isCustom ? sanitizePlayerName(yellowSeat.name, 'Player 2') : 'Player 2',
    isComputer: true,
    avatarId: yellowSeat?.avatarId ?? defaultSeatAvatarId('YELLOW'),
    customAvatarPath: yellowSeat?.customAvatarPath ?? null,
    playerId: 'player_yellow',
  }));
  const [editingSeat, setEditingSeat] = useState<'RED' | 'YELLOW' | null>(null);

  const p1Resolved = sanitizePlayerName(p1Draft.name, 'Player 1');
  const p2Resolved = sanitizePlayerName(p2Draft.name, 'Player 2');
  const hasDuplicate = p1Resolved.toLowerCase() === p2Resolved.toLowerCase();

  const handleStart = () => {
    const p1: PlayerConfig = {
      ...p1Draft,
      color: 'RED',
      name: p1Resolved,
      isComputer: false,
    };
    const p2: PlayerConfig = {
      ...p2Draft,
      color: 'YELLOW',
      name: p2Resolved,
      isComputer: subMode === 'DUO_AI',
    };
    onSaveSeatProfile('RED', p1.name, p1.avatarId ?? 0, p1.customAvatarPath ?? null);
    onSaveSeatProfile('YELLOW', p2.name, p2.avatarId ?? 4, p2.customAvatarPath ?? null);
    onStartDuoMatch(subMode, [p1, p2], difficulty);
  };

  return (
    <main className="min-h-dvh w-full luxury-navy-bg text-white flex flex-col items-center justify-center px-4 py-8 sm:px-8">
      <div className="w-full max-w-2xl flex flex-col gap-6">
        <div className="flex items-center justify-between gap-4">
          <button
            type="button"
            onClick={onBack}
            className="min-h-[44px] px-4 py-2 rounded-xl luxury-card border border-[#D9A94A]/35 text-white font-medium text-sm inline-flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <ArrowLeft className="w-4 h-4 text-[#F4C45E] shrink-0" />
            <span>Home</span>
          </button>
          <span className="text-sm text-slate-300 font-semibold">
            2-Player Head-to-Head · 50/50 First Turn
          </span>
        </div>

        <div className="flex flex-col gap-1.5">
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-white tracking-tight">
            Duo Mode (2 Players)
          </h1>
          <p className="text-sm text-slate-300">
            Opposite corners (Ruby Red vs Royal Yellow). Starting player is chosen randomly 50/50 every match.
          </p>
        </div>

        {/* Duo Sub-mode Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <button
            type="button"
            onClick={() => setSubMode('DUO_AI')}
            className={`text-left rounded-2xl p-5 border transition-all cursor-pointer flex flex-col gap-3.5 ${
              subMode === 'DUO_AI'
                ? 'bg-gradient-to-br from-[#358CEB]/85 to-[#1B58A6]/95 border-[#F4C45E] shadow-[0_10px_28px_rgba(53,140,235,0.22)]'
                : 'luxury-card border-white/15 opacity-85 hover:opacity-100'
            }`}
          >
            <div className="w-11 h-11 rounded-xl bg-white/15 flex items-center justify-center">
              <Bot className="w-6 h-6 text-[#F4C45E]" />
            </div>
            <div>
              <h2 className="font-display text-lg font-bold text-white">
                Player vs Computer
              </h2>
              <p className="text-xs text-white/85 mt-1 leading-relaxed">
                Face 1 fair offline AI opponent with adjustable Easy, Medium, or Hard tactics and identical dice rules.
              </p>
            </div>
          </button>

          <button
            type="button"
            onClick={() => setSubMode('DUO_LOCAL')}
            className={`text-left rounded-2xl p-5 border transition-all cursor-pointer flex flex-col gap-3.5 ${
              subMode === 'DUO_LOCAL'
                ? 'bg-gradient-to-br from-[#358CEB]/85 to-[#1B58A6]/95 border-[#F4C45E] shadow-[0_10px_28px_rgba(53,140,235,0.22)]'
                : 'luxury-card border-white/15 opacity-85 hover:opacity-100'
            }`}
          >
            <div className="w-11 h-11 rounded-xl bg-white/15 flex items-center justify-center">
              <Users className="w-6 h-6 text-[#7CE0B8]" />
            </div>
            <div>
              <h2 className="font-display text-lg font-bold text-white">
                Two Player Local Mode
              </h2>
              <p className="text-xs text-white/85 mt-1 leading-relaxed">
                Pass-and-play on the same device with clear corner turn banners and full classic Ludo rules.
              </p>
            </div>
          </button>
        </div>

        {/* Difficulty Picker (when Player vs Computer) */}
        {subMode === 'DUO_AI' && (
          <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <h3 className="font-display text-base font-bold text-white">
                Computer Difficulty
              </h3>
              <p className="text-xs text-slate-300">
                Difficulty adjusts move tactics only — dice odds remain 100% identical.
              </p>
            </div>
            <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[#101C36] border border-white/15 shrink-0">
              {(['EASY', 'MEDIUM', 'HARD'] as AiDifficulty[]).map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => onSelectDifficulty(d)}
                  className={`min-h-[40px] px-3.5 py-1.5 rounded-lg text-xs font-bold cursor-pointer transition-colors ${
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

        {/* Seat Names & Avatars */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          {[
            { draft: p1Draft, setter: setP1Draft, seat: 'RED' as const, label: 'Player 1 · Ruby Red', fallback: 'Player 1' },
            {
              draft: p2Draft,
              setter: setP2Draft,
              seat: 'YELLOW' as const,
              label: subMode === 'DUO_AI' ? 'Player 2 (CPU) · Royal Yellow' : 'Player 2 · Royal Yellow',
              fallback: 'Player 2',
            },
          ].map(({ draft, setter, seat, label, fallback }) => {
            const len = getDraftNameLength(draft.name);
            const isBlank = isDraftNameBlank(draft.name);
            return (
              <div
                key={seat}
                className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-2.5"
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 min-w-0">
                    <PlayerAvatar
                      avatarId={draft.avatarId ?? defaultSeatAvatarId(seat)}
                      customAvatarUrl={draft.customAvatarPath}
                      size="sm"
                    />
                    <span
                      className="w-3 h-3 rounded-full shrink-0"
                      style={{ backgroundColor: COLOR_META[seat].primary }}
                    />
                    <span className="font-display text-sm font-bold text-white truncate">
                      {label}
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => setEditingSeat(seat)}
                    aria-label={`Edit ${label}`}
                    className="min-h-[32px] px-2.5 py-1 rounded-lg bg-[#101C36] border border-[#F4C45E]/55 text-[#F4C45E] text-xs font-bold inline-flex items-center gap-1 cursor-pointer shrink-0"
                  >
                    <Pencil className="w-3 h-3" />
                    <span>Edit</span>
                  </button>
                </div>
                <input
                  type="text"
                  value={draft.name}
                  onChange={(e) =>
                    setter((prev) => ({
                      ...prev,
                      name: limitDraftPlayerName(e.target.value),
                    }))
                  }
                  placeholder={fallback}
                  className={`w-full min-h-[44px] px-3.5 rounded-xl bg-[#101C36] border text-white text-sm font-medium focus:outline-none ${
                    isBlank
                      ? 'border-[#E74750] focus:border-[#E74750]'
                      : 'border-white/15 focus:border-[#F4C45E]'
                  }`}
                />
                <div className="flex items-center justify-between text-[11px]">
                  <span className={isBlank ? 'text-[#F58E94]' : 'text-slate-400'}>
                    {isBlank ? `Defaults to ${fallback}` : 'English / বাংলা'}
                  </span>
                  <span className="font-mono-num text-[#F4C45E]">
                    {len}/{MAX_PLAYER_NAME_LENGTH}
                  </span>
                </div>
              </div>
            );
          })}
        </div>

        {hasDuplicate && (
          <div className="rounded-xl bg-[#F4C45E]/15 border border-[#F4C45E]/45 px-4 py-2.5 text-xs text-[#F4C45E]">
            Both players have the same name. Corner colors & badges will still keep turns distinct.
          </div>
        )}

        <DiceModeSelector
          selectedDiceMode={selectedDiceMode}
          onSelectDiceMode={onSelectDiceMode}
        />

        <button
          type="button"
          onClick={handleStart}
          className="luxury-btn w-full min-h-[54px] px-6 py-3.5 rounded-2xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-lg flex items-center justify-center gap-2.5 cursor-pointer"
        >
          <Play className="w-5 h-5 fill-current" />
          <span>Start Duo Match</span>
        </button>
      </div>

      {editingSeat && (
        <EditPlayerProfileModal
          playerColor={editingSeat}
          slotLabel={editingSeat === 'RED' ? 'Player 1 · Ruby Red' : 'Player 2 · Royal Yellow'}
          initialName={editingSeat === 'RED' ? p1Draft.name : p2Draft.name}
          initialAvatarId={
            (editingSeat === 'RED' ? p1Draft.avatarId : p2Draft.avatarId) ??
            defaultSeatAvatarId(editingSeat)
          }
          initialCustomAvatarPath={
            editingSeat === 'RED' ? p1Draft.customAvatarPath : p2Draft.customAvatarPath
          }
          otherPlayerNames={[editingSeat === 'RED' ? p2Resolved : p1Resolved]}
          onSave={(newName, newAvatarId, newCustomUrl) => {
            onSaveSeatProfile(editingSeat, newName, newAvatarId, newCustomUrl);
            if (editingSeat === 'RED') {
              setP1Draft((prev) => ({
                ...prev,
                name: newName,
                avatarId: newAvatarId,
                customAvatarPath: newCustomUrl,
              }));
            } else {
              setP2Draft((prev) => ({
                ...prev,
                name: newName,
                avatarId: newAvatarId,
                customAvatarPath: newCustomUrl,
              }));
            }
          }}
          onRestoreDefault={() => {
            const restored = onRestoreDefaultSeat(editingSeat);
            if (editingSeat === 'RED') {
              setP1Draft((prev) => ({
                ...prev,
                name: restored.name,
                avatarId: restored.avatarId,
                customAvatarPath: restored.customAvatarPath,
              }));
            } else {
              setP2Draft((prev) => ({
                ...prev,
                name: defaultSeatName('YELLOW'),
                avatarId: restored.avatarId,
                customAvatarPath: restored.customAvatarPath,
              }));
            }
          }}
          onClose={() => setEditingSeat(null)}
        />
      )}
    </main>
  );
};

