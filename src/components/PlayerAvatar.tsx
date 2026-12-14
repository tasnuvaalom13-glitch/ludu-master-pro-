import React from 'react';

export interface AvatarCharacterOption {
  id: number;
  label: string;
  bgGradient: string;
  accentColor: string;
}

export const AVATAR_OPTIONS: AvatarCharacterOption[] = [
  { id: 0, label: 'Royal King', bgGradient: 'from-purple-900 to-indigo-950', accentColor: '#F4C45E' },
  { id: 1, label: 'Queen Aria', bgGradient: 'from-pink-900 to-rose-950', accentColor: '#FBBF24' },
  { id: 2, label: 'Cyber Ninja', bgGradient: 'from-emerald-900 to-teal-950', accentColor: '#34D399' },
  { id: 3, label: 'Capt. Blaze', bgGradient: 'from-red-800 to-rose-950', accentColor: '#FB923C' },
  { id: 4, label: 'Nova Star', bgGradient: 'from-violet-900 to-indigo-950', accentColor: '#38BDF8' },
  { id: 5, label: 'Mystic Sage', bgGradient: 'from-blue-900 to-slate-950', accentColor: '#FACC15' },
  { id: 6, label: 'Ace Pilot', bgGradient: 'from-sky-800 to-slate-950', accentColor: '#F59E0B' },
  { id: 7, label: 'Jade Striker', bgGradient: 'from-emerald-800 to-green-950', accentColor: '#6EE7B7' },
  { id: 8, label: 'Sunny Champ', bgGradient: 'from-amber-700 to-amber-950', accentColor: '#FEF08A' },
  { id: 9, label: 'Mecha Bot', bgGradient: 'from-slate-700 to-slate-950', accentColor: '#22D3EE' },
  { id: 10, label: 'Bengal Tiger', bgGradient: 'from-orange-700 to-orange-950', accentColor: '#FDE047' },
  { id: 11, label: 'Shadow Knight', bgGradient: 'from-blue-800 to-indigo-950', accentColor: '#F4C45E' },
];

const CharacterPortraitSvg: React.FC<{ id: number }> = ({ id }) => {
  switch (id) {
    case 0: // Royal King
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="22" ry="13" fill="#991B1B" />
          <circle cx="32" cy="33" r="14" fill="#F6C6A5" />
          <path d="M19 35 Q32 52 45 35 Q32 45 19 35 Z" fill="#451A03" />
          <circle cx="27" cy="31" r="2.1" fill="#1E293B" />
          <circle cx="37" cy="31" r="2.1" fill="#1E293B" />
          <path d="M18 22 L20 10 L27 17 L32 8 L37 17 L44 10 L46 22 Z" fill="#F4C45E" />
          <circle cx="32" cy="17" r="2.3" fill="#EF4444" />
        </svg>
      );
    case 1: // Queen Aria
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <circle cx="32" cy="35" r="20" fill="#7C2D12" />
          <ellipse cx="32" cy="57" rx="21" ry="12" fill="#BE185D" />
          <circle cx="32" cy="34" r="13.5" fill="#FFD8C2" />
          <path d="M18 30 A14 14 0 0 1 46 30 Z" fill="#7C2D12" />
          <circle cx="27" cy="34" r="2" fill="#1E293B" />
          <circle cx="37" cy="34" r="2" fill="#1E293B" />
          <path d="M27 38 Q32 42 37 38" stroke="#BE185D" strokeWidth="1.8" fill="none" strokeLinecap="round" />
          <path d="M21 21 L27 15 L32 10 L37 15 L43 21 Z" fill="#FDE047" />
          <circle cx="32" cy="17" r="2" fill="#38BDF8" />
        </svg>
      );
    case 2: // Cyber Ninja
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="22" ry="12" fill="#0F172A" />
          <circle cx="32" cy="32" r="16" fill="#1E293B" />
          <rect x="18" y="25" width="28" height="9" rx="4" fill="#020617" />
          <circle cx="26" cy="29.5" r="2.7" fill="#34D399" />
          <circle cx="38" cy="29.5" r="2.7" fill="#34D399" />
          <rect x="22" y="17" width="20" height="4.5" rx="1.5" fill="#94A3B8" />
        </svg>
      );
    case 3: // Capt. Blaze
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="22" ry="12" fill="#7F1D1D" />
          <circle cx="32" cy="34" r="14" fill="#D99A73" />
          <path d="M17 29 L19 15 L27 19 L32 9 L38 18 L46 14 L46 29 Z" fill="#1F2937" />
          <rect x="18" y="23" width="28" height="4.5" rx="2" fill="#F97316" />
          <circle cx="27" cy="34" r="2.1" fill="#0F172A" />
          <circle cx="37" cy="34" r="2.1" fill="#0F172A" />
          <path d="M26 39 Q32 43 38 39" stroke="#FFFFFF" strokeWidth="1.8" fill="none" strokeLinecap="round" />
        </svg>
      );
    case 4: // Nova Star
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="21" ry="12" fill="#312E81" />
          <circle cx="17" cy="20" r="7" fill="#1E1B4B" />
          <circle cx="47" cy="20" r="7" fill="#1E1B4B" />
          <circle cx="32" cy="33" r="13.5" fill="#FFD8C2" />
          <path d="M14 32 A18 18 0 0 1 50 32" stroke="#38BDF8" strokeWidth="3.5" fill="none" strokeLinecap="round" />
          <rect x="12" y="28" width="6" height="11" rx="3" fill="#38BDF8" />
          <rect x="46" y="28" width="6" height="11" rx="3" fill="#38BDF8" />
          <circle cx="27" cy="33" r="2" fill="#1E293B" />
          <circle cx="37" cy="33" r="2" fill="#1E293B" />
          <path d="M27 37 Q32 41 37 37" stroke="#F43F5E" strokeWidth="1.8" fill="none" strokeLinecap="round" />
        </svg>
      );
    case 5: // Mystic Sage
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="21" ry="12" fill="#1D4ED8" />
          <circle cx="32" cy="34" r="13" fill="#F6C6A5" />
          <path d="M20 35 L32 54 L44 35 Z" fill="#E2E8F0" />
          <path d="M15 24 L32 7 L49 24 Z" fill="#312E81" />
          <rect x="13" y="22" width="38" height="4" rx="2" fill="#FACC15" />
          <circle cx="26" cy="32" r="3.6" stroke="#FACC15" strokeWidth="1.5" fill="none" />
          <circle cx="38" cy="32" r="3.6" stroke="#FACC15" strokeWidth="1.5" fill="none" />
        </svg>
      );
    case 6: // Ace Pilot
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="22" ry="12" fill="#0F172A" />
          <rect x="21" y="44" width="22" height="9" rx="4" fill="#F59E0B" />
          <circle cx="32" cy="31" r="15" fill="#78350F" />
          <circle cx="32" cy="35" r="12.5" fill="#F6C6A5" />
          <rect x="18" y="22" width="12" height="8" rx="3" fill="#FBBF24" stroke="#94A3B8" strokeWidth="1.5" />
          <rect x="34" y="22" width="12" height="8" rx="3" fill="#FBBF24" stroke="#94A3B8" strokeWidth="1.5" />
          <circle cx="27" cy="35" r="1.9" fill="#1E293B" />
          <circle cx="37" cy="35" r="1.9" fill="#1E293B" />
        </svg>
      );
    case 7: // Jade Striker
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="22" ry="12" fill="#065F46" />
          <circle cx="32" cy="34" r="14" fill="#D99A73" />
          <path d="M17 28 A15 15 0 0 1 47 28 Z" fill="#111827" />
          <rect x="17" y="24" width="30" height="4.8" rx="2" fill="#10B981" />
          <circle cx="27" cy="34" r="2.1" fill="#0F172A" />
          <circle cx="37" cy="34" r="2.1" fill="#0F172A" />
          <line x1="27" y1="40" x2="37" y2="38.5" stroke="#7F1D1D" strokeWidth="1.8" strokeLinecap="round" />
        </svg>
      );
    case 8: // Sunny Champ
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="22" ry="12" fill="#B45309" />
          <circle cx="48" cy="29" r="7.5" fill="#92400E" />
          <circle cx="32" cy="34" r="13.5" fill="#FFD8C2" />
          <path d="M17 28 A15 15 0 0 1 47 28 Z" fill="#F59E0B" />
          <rect x="15" y="25" width="36" height="4" rx="2" fill="#FEF08A" />
          <circle cx="27" cy="34" r="2" fill="#1E293B" />
          <circle cx="37" cy="34" r="2" fill="#1E293B" />
          <path d="M27 38 Q32 42 37 38" stroke="#DC2626" strokeWidth="1.8" fill="none" strokeLinecap="round" />
        </svg>
      );
    case 9: // Mecha Bot
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <line x1="32" y1="9" x2="32" y2="18" stroke="#F4C45E" strokeWidth="2.5" strokeLinecap="round" />
          <circle cx="32" cy="9" r="3.5" fill="#22D3EE" />
          <ellipse cx="32" cy="57" rx="21" ry="12" fill="#475569" />
          <rect x="16" y="18" width="32" height="27" rx="9" fill="#CBD5E1" />
          <rect x="19" y="24" width="26" height="10" rx="4" fill="#0F172A" />
          <circle cx="26" cy="29" r="2.8" fill="#22D3EE" />
          <circle cx="38" cy="29" r="2.8" fill="#22D3EE" />
          <line x1="25" y1="39" x2="39" y2="39" stroke="#475569" strokeWidth="2.2" strokeLinecap="round" />
        </svg>
      );
    case 10: // Bengal Tiger
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <circle cx="19" cy="19" r="6" fill="#EA580C" />
          <circle cx="45" cy="19" r="6" fill="#EA580C" />
          <ellipse cx="32" cy="57" rx="21" ry="12" fill="#9A3412" />
          <circle cx="32" cy="33" r="15.5" fill="#F97316" />
          <ellipse cx="32" cy="39" rx="9.5" ry="6.5" fill="#FFF7ED" />
          <line x1="27" y1="19" x2="29" y2="24" stroke="#431407" strokeWidth="2" strokeLinecap="round" />
          <line x1="37" y1="19" x2="35" y2="24" stroke="#431407" strokeWidth="2" strokeLinecap="round" />
          <circle cx="26" cy="30" r="2.2" fill="#1E293B" />
          <circle cx="38" cy="30" r="2.2" fill="#1E293B" />
          <circle cx="32" cy="36" r="2.3" fill="#1E293B" />
        </svg>
      );
    default: // Shadow Knight
      return (
        <svg viewBox="0 0 64 64" className="w-full h-full">
          <ellipse cx="32" cy="57" rx="21" ry="12" fill="#1E3A8A" />
          <rect x="17" y="16" width="30" height="30" rx="11" fill="#64748B" />
          <rect x="29.5" y="10" width="5" height="15" rx="2" fill="#F4C45E" />
          <rect x="20" y="27" width="24" height="7" rx="3" fill="#0F172A" />
          <circle cx="26" cy="30.5" r="2.2" fill="#FDE047" />
          <circle cx="38" cy="30.5" r="2.2" fill="#FDE047" />
        </svg>
      );
  }
};

interface PlayerAvatarProps {
  avatarId?: number;
  customAvatarUrl?: string | null;
  size?: 'xs' | 'sm' | 'md' | 'lg' | 'xl';
  className?: string;
}

export const PlayerAvatar: React.FC<PlayerAvatarProps> = ({
  avatarId = 0,
  customAvatarUrl = null,
  size = 'md',
  className = '',
}) => {
  const [imgError, setImgError] = React.useState(false);

  React.useEffect(() => {
    setImgError(false);
  }, [customAvatarUrl]);

  const safeIdx =
    ((avatarId % AVATAR_OPTIONS.length) + AVATAR_OPTIONS.length) %
    AVATAR_OPTIONS.length;
  const preset = AVATAR_OPTIONS[safeIdx];

  const sizeClass =
    size === 'xs'
      ? 'w-7 h-7'
      : size === 'sm'
        ? 'w-9 h-9'
        : size === 'lg'
          ? 'w-16 h-16'
          : size === 'xl'
            ? 'w-20 h-20'
            : 'w-12 h-12';

  const showCustom = Boolean(customAvatarUrl && !imgError);

  return (
    <div
      className={`${sizeClass} rounded-full bg-gradient-to-br ${preset.bgGradient} border-2 border-[#F4C45E]/75 shadow-[0_6px_16px_rgba(0,0,0,0.45),inset_0_2px_4px_rgba(255,255,255,0.25)] overflow-hidden flex items-center justify-center shrink-0 ${className}`}
      aria-label={showCustom ? 'Custom player avatar' : preset.label}
    >
      {showCustom ? (
        <img
          src={customAvatarUrl ?? ''}
          alt="Player avatar"
          onError={() => setImgError(true)}
          className="w-full h-full object-cover"
        />
      ) : (
        <CharacterPortraitSvg id={safeIdx} />
      )}
    </div>
  );
};
