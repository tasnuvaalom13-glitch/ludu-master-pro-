import React from 'react';
import {
  Crown,
  Flame,
  Gem,
  Rocket,
  Shield,
  Sparkles,
  Swords,
  Zap,
} from 'lucide-react';

export const AVATAR_OPTIONS = [
  { id: 0, label: 'Royal Crown', bg: 'from-amber-400 to-orange-600', icon: Crown },
  { id: 1, label: 'Blue Bolt', bg: 'from-sky-400 to-blue-700', icon: Zap },
  { id: 2, label: 'Emerald Shield', bg: 'from-emerald-400 to-green-700', icon: Shield },
  { id: 3, label: 'Crimson Blade', bg: 'from-rose-400 to-red-700', icon: Swords },
  { id: 4, label: 'Solar Flame', bg: 'from-orange-400 to-red-600', icon: Flame },
  { id: 5, label: 'Sapphire Gem', bg: 'from-cyan-400 to-indigo-700', icon: Gem },
  { id: 6, label: 'Starlight', bg: 'from-violet-400 to-purple-700', icon: Sparkles },
  { id: 7, label: 'Nova Ace', bg: 'from-blue-400 to-cyan-600', icon: Rocket },
];

interface PlayerAvatarProps {
  avatarId?: number;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

export const PlayerAvatar: React.FC<PlayerAvatarProps> = ({
  avatarId = 0,
  size = 'md',
  className = '',
}) => {
  const safeIdx = Math.abs(avatarId) % AVATAR_OPTIONS.length;
  const preset = AVATAR_OPTIONS[safeIdx];
  const Icon = preset.icon;

  const sizeClass =
    size === 'sm'
      ? 'w-9 h-9 rounded-xl'
      : size === 'lg'
        ? 'w-16 h-16 rounded-2xl'
        : 'w-12 h-12 rounded-2xl';
  const iconClass =
    size === 'sm' ? 'w-4 h-4' : size === 'lg' ? 'w-8 h-8' : 'w-6 h-6';

  return (
    <div
      className={`${sizeClass} bg-gradient-to-br ${preset.bg} border-2 border-white/40 shadow-[0_6px_16px_rgba(0,0,0,0.45),inset_0_2px_4px_rgba(255,255,255,0.45)] flex items-center justify-center shrink-0 ${className}`}
      aria-label={preset.label}
    >
      <Icon className={`${iconClass} text-white drop-shadow`} />
    </div>
  );
};
