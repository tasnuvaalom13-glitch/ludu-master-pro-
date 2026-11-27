import React, { useState } from 'react';
import { ArrowLeft, Coins, Play, Sparkles } from 'lucide-react';
import type { AiDifficulty, DiceMode } from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';

interface Lucky7ScreenProps {
  difficulty: AiDifficulty;
  selectedDiceMode: DiceMode;
  onSelectDifficulty: (d: AiDifficulty) => void;
  onSelectDiceMode: (diceMode: DiceMode) => void;
  onStartLucky7: (playerCount: 2 | 3 | 4, difficulty: AiDifficulty) => void;
  onBack: () => void;
}

export const Lucky7Screen: React.FC<Lucky7ScreenProps> = ({
  difficulty,
  selectedDiceMode,
  onSelectDifficulty,
  onSelectDiceMode,
  onStartLucky7,
  onBack,
}) => {
  const [playerCount, setPlayerCount] = useState<2 | 3 | 4>(4);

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

          <div className="luxury-card rounded-xl border border-[#F4C45E]/45 px-3.5 py-2 inline-flex items-center gap-2">
            <Coins className="w-4 h-4 text-[#F4C45E]" />
            <span className="font-mono-num text-xs font-bold text-[#F4C45E]">
              +25 Coins per 7/7 Trigger
            </span>
          </div>
        </div>

        <div className="flex flex-col gap-2">
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-white tracking-tight flex items-center gap-3">
            <Sparkles className="w-8 h-8 text-[#F4C45E] shrink-0" />
            <span>Lucky 7 (Offline)</span>
          </h1>
          <p className="text-sm text-slate-300 leading-relaxed">
            Every move charges your Lucky 7 Meter (+1 standard, +2 on 6s, captures, or Star safe squares). Reaching 7/7 grants an immediate Bonus Roll and +25 Gold Coins!
          </p>
        </div>

        <div className="luxury-card rounded-2xl border border-white/15 p-5 flex flex-col gap-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <span className="font-display text-base font-bold text-white">
              Opponents Count
            </span>
            <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[#101C36] border border-white/15">
              {([2, 3, 4] as const).map((cnt) => (
                <button
                  key={cnt}
                  type="button"
                  onClick={() => setPlayerCount(cnt)}
                  className={`min-h-[40px] px-4 py-1.5 rounded-lg text-xs font-bold font-mono-num cursor-pointer ${
                    playerCount === cnt
                      ? 'bg-[#E74750] text-white'
                      : 'text-slate-300 hover:text-white'
                  }`}
                >
                  {cnt} Players
                </button>
              ))}
            </div>
          </div>

          <div className="h-px bg-white/10" />

          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <span className="font-display text-base font-bold text-white">
              AI Difficulty
            </span>
            <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[#101C36] border border-white/15">
              {(['EASY', 'MEDIUM', 'HARD'] as AiDifficulty[]).map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => onSelectDifficulty(d)}
                  className={`min-h-[40px] px-4 py-1.5 rounded-lg text-xs font-bold cursor-pointer ${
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
        </div>

        <DiceModeSelector
          selectedDiceMode={selectedDiceMode}
          onSelectDiceMode={onSelectDiceMode}
        />

        <button
          type="button"
          onClick={() => onStartLucky7(playerCount, difficulty)}
          className="luxury-btn w-full min-h-[54px] px-6 py-3.5 rounded-2xl bg-gradient-to-b from-[#E74750] to-[#A3262E] text-white font-display font-extrabold text-lg flex items-center justify-center gap-2.5 cursor-pointer"
        >
          <Play className="w-5 h-5 fill-current" />
          <span>Start Lucky 7 Match</span>
        </button>
      </div>
    </main>
  );
};
