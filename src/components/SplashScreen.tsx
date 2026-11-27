import React, { useEffect } from 'react';
import { BrandLockup } from './BrandLockup';

interface SplashScreenProps {
  onFinish: () => void;
}

export const SplashScreen: React.FC<SplashScreenProps> = ({ onFinish }) => {
  useEffect(() => {
    const timer = window.setTimeout(() => {
      onFinish();
    }, 1600);
    return () => window.clearTimeout(timer);
  }, [onFinish]);

  return (
    <main
      onClick={onFinish}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onFinish();
        }
      }}
      className="min-h-dvh w-full luxury-navy-bg flex flex-col items-center justify-center px-6 py-10 cursor-pointer select-none focus-visible:outline-none"
    >
      <div className="w-full max-w-md flex flex-col items-center text-center gap-7">
        {/* Pure 2D Luxury Royal Crest Board Emblem */}
        <div className="relative w-44 h-44 sm:w-52 sm:h-52 rounded-3xl bg-gradient-to-br from-[#243F70] to-[#172849] border-2 border-[#F4C45E]/65 shadow-[0_20px_50px_rgba(5,10,24,0.65)] flex items-center justify-center p-5">
          <svg viewBox="0 0 120 120" className="w-full h-full" aria-hidden="true">
            <rect x="6" y="6" width="108" height="108" rx="22" fill="#101C36" stroke="#D9A94A" strokeWidth="2.5" />
            <rect x="14" y="14" width="38" height="38" rx="9" fill="#E74750" />
            <rect x="68" y="14" width="38" height="38" rx="9" fill="#20B981" />
            <rect x="14" y="68" width="38" height="38" rx="9" fill="#358CEB" />
            <rect x="68" y="68" width="38" height="38" rx="9" fill="#F5C842" />
            <rect x="21" y="21" width="24" height="24" rx="6" fill="#FFFFFF" />
            <rect x="75" y="21" width="24" height="24" rx="6" fill="#FFFFFF" />
            <rect x="21" y="75" width="24" height="24" rx="6" fill="#FFFFFF" />
            <rect x="75" y="75" width="24" height="24" rx="6" fill="#FFFFFF" />
            <polygon points="48,48 48,72 60,60" fill="#E74750" />
            <polygon points="48,48 72,48 60,60" fill="#20B981" />
            <polygon points="72,48 72,72 60,60" fill="#F5C842" />
            <polygon points="48,72 72,72 60,60" fill="#358CEB" />
            <circle cx="60" cy="60" r="11" fill="#FFFFFF" stroke="#F4C45E" strokeWidth="2.5" />
            <path d="M54 63L56 56L60 59.5L64 56L66 63H54Z" fill="#D9A94A" stroke="#172849" strokeWidth="1" strokeLinejoin="round" />
          </svg>
        </div>

        <div className="flex flex-col items-center gap-2.5">
          <BrandLockup size="lg" />
          <p className="text-sm text-slate-200/85 max-w-xs">
            Classic Tabletop Strategy · 100% Offline Play
          </p>
        </div>

        <div className="w-48 flex flex-col items-center gap-2">
          <div className="w-full h-1.5 rounded-full bg-[#172849] border border-[#D9A94A]/35 overflow-hidden">
            <div className="h-full bg-gradient-to-r from-[#D9A94A] to-[#F4C45E] rounded-full w-full" />
          </div>
          <span className="text-xs text-[#F4C45E]/85 font-medium">Tap anywhere to enter</span>
        </div>
      </div>
    </main>
  );
};
