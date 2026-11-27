import React from 'react';
import { X } from 'lucide-react';

interface HowToPlayModalProps {
  onClose: () => void;
}

const RULES = [
  {
    title: '01. Leaving the Home Yard',
    body: 'Roll a 6 to move any token out of your colored Home Yard onto your Start Square. Rolling a 6 also grants a bonus roll.',
  },
  {
    title: '02. Capturing & Safe Zones',
    body: 'Land on an opponent token on a regular track square to send it back to its Home Yard and claim a bonus roll. Colored Start Squares and Star Squares protect tokens from capture.',
  },
  {
    title: '03. Progressive Lucky Dice',
    body: 'If enabled in Settings, consecutive non-6 rolls gently increase your chance of rolling a 6 (16.7% -> 20% -> 25% -> 33.3% -> 50% -> 60%), resetting immediately once you roll a 6.',
  },
  {
    title: '04. Smart Move & Modes',
    body: 'Smart Move highlights your strongest tactical token in gold while keeping every legal move open. Explore Duo Mode (2P), Offline Tournament, and Lucky 7 bonus rolls—all 100% offline.',
  },
  {
    title: '05. Reaching the Crown',
    body: 'Complete one full clockwise lap to enter your colored Home Column. Roll the exact number required to bring all 4 tokens into the Center Crown first to win.',
  },
];

export const HowToPlayModal: React.FC<HowToPlayModalProps> = ({ onClose }) => {
  return (
    <div
      className="fixed inset-0 z-50 bg-[#080F20]/85 flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="rules-title"
    >
      <div className="w-full max-w-lg rounded-3xl bg-[#172849] border border-[#D9A94A]/45 p-6 shadow-2xl flex flex-col gap-5 max-h-[90dvh] overflow-y-auto">
        <div className="flex items-center justify-between gap-4">
          <h2 id="rules-title" className="font-display text-2xl font-bold text-white">
            How to Play Ludo
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close rules"
            className="min-w-[44px] min-h-[44px] rounded-xl bg-[#243F70] hover:bg-[#2F4E8A] text-white flex items-center justify-center cursor-pointer transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex flex-col divide-y divide-white/10">
          {RULES.map((rule) => (
            <div key={rule.title} className="py-3.5 first:pt-0 last:pb-0">
              <h3 className="font-display text-base font-bold text-[#F4C45E]">
                {rule.title}
              </h3>
              <p className="text-sm text-slate-200 mt-1 leading-relaxed">
                {rule.body}
              </p>
            </div>
          ))}
        </div>

        <button
          type="button"
          onClick={onClose}
          className="luxury-btn w-full min-h-[48px] px-5 py-3 rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-bold text-base transition-colors cursor-pointer"
        >
          Got It
        </button>
      </div>
    </div>
  );
};
