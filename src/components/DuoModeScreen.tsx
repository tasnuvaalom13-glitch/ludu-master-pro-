import React, { useState } from 'react';
import { ArrowLeft, Bot, Play, Users } from 'lucide-react';
import { COLOR_META } from '../game/boardGeometry';
import type { AiDifficulty, DiceMode, PlayerConfig, UserProfile } from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';
import { PlayerAvatar } from './PlayerAvatar';

interface DuoModeScreenProps {
  userProfile: UserProfile;
  difficulty: AiDifficulty;
  selectedDiceMode: DiceMode;
  onSelectDifficulty: (d: AiDifficulty) => void;
  onSelectDiceMode: (diceMode: DiceMode) => void;
  onStartDuoMatch: (
    subMode: 'DUO_AI' | 'DUO_LOCAL',
    players: PlayerConfig[],
    difficulty: AiDifficulty
  ) => void;
  onBack: () => void;
}

export const DuoModeScreen: React.FC<DuoModeScreenProps> = ({
  userProfile,
  difficulty,
  selectedDiceMode,
  onSelectDifficulty,
  onSelectDiceMode,
  onStartDuoMatch,
  onBack,
}) => {
  const [subMode, setSubMode] = useState<'DUO_AI' | 'DUO_LOCAL'>('DUO_AI');
  const initialP1 =
    userProfile.name && userProfile.name !== 'Champion'
      ? userProfile.name
      : 'Player 1';
  const [player1Name, setPlayer1Name] = useState(initialP1);
  const [player2Name, setPlayer2Name] = useState('Player 2');

  const handleStart = () => {
    const p1: PlayerConfig = {
      color: 'RED',
      name: player1Name.trim() || 'Player 1',
      isComputer: false,
      avatarId: userProfile.avatarId,
    };
    const p2: PlayerConfig = {
      color: 'YELLOW',
      name: player2Name.trim() || 'Player 2',
      isComputer: subMode === 'DUO_AI',
      avatarId: subMode === 'DUO_AI' ? 3 : (userProfile.avatarId + 1) % 8,
    };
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

        {/* Seat Names */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-2.5">
            <div className="flex items-center gap-2.5">
              <PlayerAvatar avatarId={userProfile.avatarId} size="sm" />
              <span
                className="w-3 h-3 rounded-full"
                style={{ backgroundColor: COLOR_META.RED.primary }}
              />
              <span className="font-display text-sm font-bold text-white">
                Player 1 · Ruby Red
              </span>
            </div>
            <input
              type="text"
              maxLength={16}
              value={player1Name}
              onChange={(e) => setPlayer1Name(e.target.value)}
              placeholder="Player 1"
              className="w-full min-h-[44px] px-3.5 rounded-xl bg-[#101C36] border border-white/15 text-white text-sm font-medium focus:outline-none focus:border-[#F4C45E]"
            />
          </div>

          <div className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-2.5">
            <div className="flex items-center gap-2.5">
              <PlayerAvatar
                avatarId={subMode === 'DUO_AI' ? 3 : (userProfile.avatarId + 1) % 8}
                size="sm"
              />
              <span
                className="w-3 h-3 rounded-full"
                style={{ backgroundColor: COLOR_META.YELLOW.primary }}
              />
              <span className="font-display text-sm font-bold text-white">
                {subMode === 'DUO_AI' ? 'Player 2 (CPU) · Royal Yellow' : 'Player 2 · Royal Yellow'}
              </span>
            </div>
            <input
              type="text"
              maxLength={16}
              value={player2Name}
              onChange={(e) => setPlayer2Name(e.target.value)}
              placeholder="Player 2"
              className="w-full min-h-[44px] px-3.5 rounded-xl bg-[#101C36] border border-white/15 text-white text-sm font-medium focus:outline-none focus:border-[#F4C45E]"
            />
          </div>
        </div>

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
    </main>
  );
};
