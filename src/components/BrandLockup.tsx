import React from 'react';

interface BrandLockupProps {
  size?: 'sm' | 'md' | 'lg';
}

export const BrandLockup: React.FC<BrandLockupProps> = ({ size = 'md' }) => {
  const iconSize = size === 'lg' ? 64 : size === 'sm' ? 32 : 48;
  const titleClass =
    size === 'lg'
      ? 'text-3xl sm:text-4xl font-extrabold tracking-tight'
      : size === 'sm'
        ? 'text-[15px] sm:text-base font-extrabold tracking-tight'
        : 'text-2xl sm:text-3xl font-extrabold tracking-tight';

  return (
    <div className="inline-flex items-center gap-2.5 sm:gap-3.5 min-w-0">
      <svg
        width={iconSize}
        height={iconSize}
        viewBox="0 0 64 64"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        className="shrink-0 drop-shadow-[0_6px_16px_rgba(4,9,22,0.68)]"
      >
        <defs>
          <linearGradient id="crestBg2D" x1="4" y1="4" x2="60" y2="60" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#2E5499" />
            <stop offset="55%" stopColor="#172B54" />
            <stop offset="100%" stopColor="#0A142B" />
          </linearGradient>
          <linearGradient id="goldBorder2D" x1="0" y1="0" x2="64" y2="64" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#FEF08A" />
            <stop offset="45%" stopColor="#F4C45E" />
            <stop offset="100%" stopColor="#B88114" />
          </linearGradient>
          <linearGradient id="crestShine" x1="8" y1="6" x2="40" y2="38" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="rgba(255,255,255,0.28)" />
            <stop offset="100%" stopColor="rgba(255,255,255,0)" />
          </linearGradient>
        </defs>
        <rect
          x="3.5"
          y="3.5"
          width="57"
          height="57"
          rx="16"
          fill="url(#crestBg2D)"
          stroke="url(#goldBorder2D)"
          strokeWidth="2.6"
        />
        <rect
          x="7.5"
          y="7.5"
          width="49"
          height="49"
          rx="12.5"
          fill="url(#crestShine)"
          stroke="rgba(255,255,255,0.18)"
          strokeWidth="1"
        />
        <path d="M32 11L42 23H22L32 11Z" fill="#18C984" stroke="rgba(255,255,255,0.45)" strokeWidth="0.9" strokeLinejoin="round" />
        <path d="M53 32L41 42V22L53 32Z" fill="#F8CA3E" stroke="rgba(255,255,255,0.45)" strokeWidth="0.9" strokeLinejoin="round" />
        <path d="M32 53L22 41H42L32 53Z" fill="#2B89F5" stroke="rgba(255,255,255,0.45)" strokeWidth="0.9" strokeLinejoin="round" />
        <path d="M11 32L23 22V42L11 32Z" fill="#EF4452" stroke="rgba(255,255,255,0.45)" strokeWidth="0.9" strokeLinejoin="round" />
        <circle cx="32" cy="32" r="11" fill="#0F1D3B" stroke="url(#goldBorder2D)" strokeWidth="2.2" />
        <path
          d="M26 35.5L27.5 28L32 31.5L36.5 28L38 35.5H26Z"
          fill="url(#goldBorder2D)"
          stroke="#5E4008"
          strokeWidth="0.9"
          strokeLinejoin="round"
        />
        <circle cx="32" cy="27.2" r="1.4" fill="#FEF08A" />
        <circle cx="32" cy="33.2" r="1.3" fill="#EF4452" />
      </svg>
      <div className="flex flex-col text-left min-w-0">
        <span className={`${titleClass} font-display text-white leading-none whitespace-nowrap drop-shadow-[0_2px_6px_rgba(4,9,22,0.5)]`}>
          LUDO MASTER{' '}
          <span className="bg-gradient-to-b from-[#FEF08A] via-[#F4C45E] to-[#C88A16] bg-clip-text text-transparent">
            PRO
          </span>
        </span>
        {size !== 'sm' && (
          <span className="text-[11px] font-semibold tracking-[0.18em] uppercase text-[#F4C45E]/90 mt-1">
            Royal 2.5D Tabletop
          </span>
        )}
      </div>
    </div>
  );
};
