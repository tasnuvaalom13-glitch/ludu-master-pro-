import React from 'react';
import { CheckCircle2, Dices, Sparkles } from 'lucide-react';
import type { DiceMode } from '../game/types';

interface DiceModeSelectorProps {
  selectedDiceMode: DiceMode;
  onSelectDiceMode: (mode: DiceMode) => void;
}

export const DiceModeSelector: React.FC<DiceModeSelectorProps> = ({
  selectedDiceMode,
  onSelectDiceMode,
}) => {
  return (
    <section
      aria-label="Dice Mode Selection"
      className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-3"
    >
      <div className="flex items-center justify-between gap-2">
        <h2 className="font-display text-sm sm:text-base font-bold text-[#F4C45E] uppercase tracking-wider">
          Dice Mode Selection
        </h2>
        <span className="text-[11px] text-slate-300">Applies to this match</span>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <button
          type="button"
          onClick={() => onSelectDiceMode('STANDARD_RANDOM')}
          aria-pressed={selectedDiceMode === 'STANDARD_RANDOM'}
          className={`text-left rounded-xl p-3.5 border-2 transition-all duration-150 cursor-pointer flex flex-col gap-2 ${
            selectedDiceMode === 'STANDARD_RANDOM'
              ? 'bg-gradient-to-br from-[#243F70] to-[#172849] border-[#F4C45E] shadow-[0_8px_20px_rgba(244,196,94,0.18)]'
              : 'bg-[#101C36]/80 border-white/12 opacity-85 hover:opacity-100 hover:border-white/30'
          }`}
        >
          <div className="flex items-center justify-between gap-2 w-full">
            <div className="flex items-center gap-2">
              <div
                className={`w-8 h-8 rounded-lg flex items-center justify-center border ${
                  selectedDiceMode === 'STANDARD_RANDOM'
                    ? 'bg-[#F4C45E]/20 border-[#F4C45E]/60 text-[#F4C45E]'
                    : 'bg-white/10 border-white/15 text-slate-200'
                }`}
              >
                <Dices className="w-4 h-4" />
              </div>
              <span className="font-display text-sm font-extrabold text-white tracking-tight">
                STANDARD RANDOM
              </span>
            </div>
            {selectedDiceMode === 'STANDARD_RANDOM' && (
              <CheckCircle2 className="w-4 h-4 text-[#F4C45E] shrink-0" />
            )}
          </div>
          <p className="text-xs text-slate-300 leading-relaxed">
            Equal 16.7% (1/6) chance for every roll 1–6 using the existing Standard Random Dice system.
          </p>
        </button>

        <button
          type="button"
          onClick={() => onSelectDiceMode('LUCKY_DICE')}
          aria-pressed={selectedDiceMode === 'LUCKY_DICE'}
          className={`text-left rounded-xl p-3.5 border-2 transition-all duration-150 cursor-pointer flex flex-col gap-2 ${
            selectedDiceMode === 'LUCKY_DICE'
              ? 'bg-gradient-to-br from-[#243F70] to-[#172849] border-[#F4C45E] shadow-[0_8px_20px_rgba(244,196,94,0.18)]'
              : 'bg-[#101C36]/80 border-white/12 opacity-85 hover:opacity-100 hover:border-white/30'
          }`}
        >
          <div className="flex items-center justify-between gap-2 w-full">
            <div className="flex items-center gap-2">
              <div
                className={`w-8 h-8 rounded-lg flex items-center justify-center border ${
                  selectedDiceMode === 'LUCKY_DICE'
                    ? 'bg-[#F4C45E]/20 border-[#F4C45E]/60 text-[#F4C45E]'
                    : 'bg-white/10 border-white/15 text-slate-200'
                }`}
              >
                <Sparkles className="w-4 h-4" />
              </div>
              <span className="font-display text-sm font-extrabold text-white tracking-tight">
                LUCKY DICE
              </span>
            </div>
            {selectedDiceMode === 'LUCKY_DICE' && (
              <CheckCircle2 className="w-4 h-4 text-[#F4C45E] shrink-0" />
            )}
          </div>
          <p className="text-xs text-slate-300 leading-relaxed">
            Existing progressive six probability based on consecutive non-six misses for each player.
          </p>
        </button>
      </div>
    </section>
  );
};
