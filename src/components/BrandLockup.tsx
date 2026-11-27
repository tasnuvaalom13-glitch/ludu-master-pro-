import React from 'react';

interface BrandLockupProps {
  size?: 'sm' | 'md' | 'lg';
}

export const BrandLockup: React.FC<BrandLockupProps> = ({ size = 'md' }) => {
  const iconSize = size === 'lg' ? 60 : size === 'sm' ? 34 : 46;
  const titleClass =
    size === 'lg'
      ? 'text-3xl sm:text-4xl font-extrabold tracking-tight'
      : size === 'sm'
        ? 'text-lg font-bold tracking-tight'
        : 'text-2xl sm:text-3xl font-extrabold tracking-tight';

  return (
    <div className="inline-flex items-center gap-3.5">
      <svg
        width={iconSize}
        height={iconSize}
        viewBox="0 0 64 64"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        className="shrink-0 drop-shadow-[0_6px_16px_rgba(8,14,32,0.55)]"
      >
        <defs>
          <linearGradient id="crestBg2D" x1="4" y1="4" x2="60" y2="60" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#243F70" />
            <stop offset="100%" stopColor="#101C36" />
          </linearGradient>
          <linearGradient id="goldBorder2D" x1="0" y1="0" x2="64" y2="64" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#F4C45E" />
            <stop offset="100%" stopColor="#D9A94A" />
          </linearGradient>
        </defs>
        <rect x="4" y="4" width="56" height="56" rx="16" fill="url(#crestBg2D)" stroke="url(#goldBorder2D)" strokeWidth="2.6" />
        <rect x="8.5" y="8.5" width="47" height="47" rx="12" fill="none" stroke="rgba(255,255,255,0.12)" strokeWidth="1" />
        <path d="M32 12L41 23H23L32 12Z" fill="#20B981" />
        <path d="M52 32L41 41V23L52 32Z" fill="#F5C842" />
        <path d="M32 52L23 41H41L32 52Z" fill="#358CEB" />
        <path d="M12 32L23 23V41L12 32Z" fill="#E74750" />
        <circle cx="32" cy="32" r="10.5" fill="#FFFFFF" stroke="#F4C45E" strokeWidth="2.2" />
        <path
          d="M27 35L28.5 29L32 32L35.5 29L37 35H27Z"
          fill="#D9A94A"
          stroke="#172849"
          strokeWidth="1"
          strokeLinejoin="round"
        />
      </svg>
      <div className="flex flex-col text-left">
        <span className={`${titleClass} font-display text-white leading-none whitespace-nowrap`}>
          LUDO MASTER <span className="text-[#F4C45E]">PRO</span>
        </span>
        {size !== 'sm' && (
          <span className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#F4C45E]/90 mt-1">
            Premium 2D Edition
          </span>
        )}
      </div>
    </div>
  );
};
