import React from 'react';
import { X } from 'lucide-react';
import { BrandLockup } from './BrandLockup';

interface AboutModalProps {
  onClose: () => void;
}

export const AboutModal: React.FC<AboutModalProps> = ({ onClose }) => {
  return (
    <div
      className="fixed inset-0 z-50 bg-[#080F20]/85 flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="about-title"
    >
      <div className="w-full max-w-md rounded-3xl bg-[#172849] border border-[#D9A94A]/45 p-6 shadow-2xl flex flex-col gap-5">
        <div className="flex items-center justify-between gap-4">
          <h2 id="about-title" className="font-display text-2xl font-bold text-white">
            About
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close about dialog"
            className="min-w-[44px] min-h-[44px] rounded-xl bg-[#243F70] hover:bg-[#2F4E8A] text-white flex items-center justify-center cursor-pointer transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex flex-col gap-3">
          <BrandLockup size="sm" />
          <p className="text-sm text-slate-200 leading-relaxed">
            LUDO MASTER PRO – Premium 2D Edition is a complete offline tabletop arena featuring a classic 2D corner-panel board, Duo Mode, Offline Tournament, Lucky 7, Progressive Lucky Dice, Smart Move Assistant, and a 9-category Custom Sound Studio.
          </p>
          <p className="text-xs text-slate-300/80 leading-relaxed">
            All game rules, AI move evaluation, player profiles, gold coins, audio presets, and unfinished match saves operate 100% locally on your device with no internet connection or account required.
          </p>
        </div>

        <button
          type="button"
          onClick={onClose}
          className="luxury-btn w-full min-h-[48px] px-5 py-3 rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-bold text-base transition-colors cursor-pointer"
        >
          Close
        </button>
      </div>
    </div>
  );
};
