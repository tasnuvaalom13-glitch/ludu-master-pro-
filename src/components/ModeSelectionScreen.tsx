import React from 'react';
import { ArrowLeft, Bot, ChevronRight, Users } from 'lucide-react';
import type { AiDifficulty, DiceMode, GameMode } from '../game/types';
import { DiceModeSelector } from './DiceModeSelector';

interface ModeSelectionScreenProps {
  selectedMode: GameMode;
  selectedDifficulty: AiDifficulty;
  selectedDiceMode: DiceMode;
  onSelectMode: (mode: GameMode) => void;
  onSelectDifficulty: (diff: AiDifficulty) => void;
  onSelectDiceMode: (diceMode: DiceMode) => void;
  onContinue: () => void;
  onBack: () => void;
}

export const ModeSelectionScreen: React.FC<ModeSelectionScreenProps> = ({
  selectedMode,
  selectedDifficulty,
  selectedDiceMode,
  onSelectMode,
  onSelectDifficulty,
  onSelectDiceMode,
  onContinue,
  onBack,
}) => {
  return (
    <main className="min-h-dvh w-full luxury-navy-bg text-white flex flex-col items-center justify-center px-4 py-8 sm:px-8">
      <div className="w-full max-w-2xl flex flex-col gap-6">
        <div className="flex items-center justify-between gap-4">
          <button
            type="button"
            onClick={onBack}
            className="min-h-[44px] px-4 py-2 rounded-xl luxury-card border border-[#D9A94A]/35 text-white font-medium text-sm transition-colors inline-flex items-center gap-2 cursor-pointer whitespace-nowrap shrink-0"
          >
            <ArrowLeft className="w-4 h-4 text-[#F4C45E] shrink-0" />
            <span>Home</span>
          </button>
          <span className="text-sm text-slate-300 font-medium whitespace-nowrap">
            Step 1 of 2
          </span>
        </div>

        <div className="flex flex-col gap-2">
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-white tracking-tight">
            Choose Game Mode
          </h1>
          <p className="text-sm sm:text-base text-slate-300">
            Select tactical play against offline AI opponents or Local Multiplayer pass-and-play.
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <button
            type="button"
            onClick={() => onSelectMode('VS_COMPUTER')}
            className={`text-left rounded-2xl p-6 transition-all duration-150 cursor-pointer flex flex-col justify-between gap-5 min-h-[175px] border ${
              selectedMode === 'VS_COMPUTER'
                ? 'bg-gradient-to-br from-[#20B981]/85 to-[#127853]/95 border-[#F4C45E] shadow-[0_10px_28px_rgba(32,185,129,0.22)]'
                : 'luxury-card border-white/15 opacity-85 hover:opacity-100'
            }`}
          >
            <div className="w-12 h-12 rounded-xl bg-white/15 flex items-center justify-center text-white">
              <Bot className="w-6 h-6" />
            </div>
            <div className="flex flex-col gap-1.5">
              <h2 className="font-display text-xl font-bold text-white">
                Vs Computer
              </h2>
              <p className="text-sm text-white/85 leading-relaxed">
                Face smart offline AI opponents across Easy, Medium, or Hard difficulty.
              </p>
            </div>
          </button>

          <button
            type="button"
            onClick={() => onSelectMode('LOCAL_MULTIPLAYER')}
            className={`text-left rounded-2xl p-6 transition-all duration-150 cursor-pointer flex flex-col justify-between gap-5 min-h-[175px] border ${
              selectedMode === 'LOCAL_MULTIPLAYER'
                ? 'bg-gradient-to-br from-[#358CEB]/85 to-[#1B58A6]/95 border-[#F4C45E] shadow-[0_10px_28px_rgba(53,140,235,0.22)]'
                : 'luxury-card border-white/15 opacity-85 hover:opacity-100'
            }`}
          >
            <div className="w-12 h-12 rounded-xl bg-white/15 flex items-center justify-center text-[#F4C45E]">
              <Users className="w-6 h-6" />
            </div>
            <div className="flex flex-col gap-1.5">
              <h2 className="font-display text-xl font-bold text-white">
                Local Multiplayer
              </h2>
              <p className="text-sm text-white/85 leading-relaxed">
                3 to 4 players taking turns together on the same device.
              </p>
            </div>
          </button>
        </div>

        {selectedMode === 'VS_COMPUTER' && (
          <div className="luxury-card rounded-2xl border border-white/15 p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div>
              <h3 className="font-display text-base font-bold text-white">
                Computer Difficulty
              </h3>
              <p className="text-xs text-slate-300 mt-0.5">
                Difficulty adjusts AI tactics only — dice odds remain 100% fair.
              </p>
            </div>
            <div className="grid grid-cols-3 gap-1.5 p-1 bg-[#101C36] rounded-xl border border-white/15 shrink-0">
              {(['EASY', 'MEDIUM', 'HARD'] as AiDifficulty[]).map((diff) => (
                <button
                  key={diff}
                  type="button"
                  onClick={() => onSelectDifficulty(diff)}
                  className={`min-h-[40px] px-3.5 py-1.5 rounded-lg text-xs font-bold transition-colors cursor-pointer whitespace-nowrap ${
                    selectedDifficulty === diff
                      ? 'bg-[#F4C45E] text-[#101C36]'
                      : 'text-slate-300 hover:text-white'
                  }`}
                >
                  {diff.charAt(0) + diff.slice(1).toLowerCase()}
                </button>
              ))}
            </div>
          </div>
        )}

        <DiceModeSelector
          selectedDiceMode={selectedDiceMode}
          onSelectDiceMode={onSelectDiceMode}
        />

        <button
          type="button"
          onClick={onContinue}
          className="luxury-btn w-full min-h-[54px] px-6 py-3.5 rounded-2xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-lg flex items-center justify-center gap-2 cursor-pointer whitespace-nowrap"
        >
          <span>Select Players</span>
          <ChevronRight className="w-5 h-5 shrink-0" />
        </button>
      </div>
    </main>
  );
};
