import React, { useState } from 'react';
import { ArrowLeft, Check, Coins, Swords, Trophy } from 'lucide-react';
import { getLevelFromXp } from '../game/storage';
import type { UserProfile } from '../game/types';
import { AVATAR_OPTIONS, PlayerAvatar } from './PlayerAvatar';

interface ProfileScreenProps {
  profile: UserProfile;
  onSaveProfile: (next: UserProfile) => void;
  onBack: () => void;
}

export const ProfileScreen: React.FC<ProfileScreenProps> = ({
  profile,
  onSaveProfile,
  onBack,
}) => {
  const [name, setName] = useState(profile.name);
  const [avatarId, setAvatarId] = useState(profile.avatarId);
  const [savedNotice, setSavedNotice] = useState(false);

  const lvl = getLevelFromXp(profile.xp);
  const winRate =
    profile.matchesPlayed > 0
      ? Math.round((profile.matchesWon / profile.matchesPlayed) * 100)
      : 0;

  const handleSave = () => {
    const cleaned = name.trim() || 'Player 1';
    onSaveProfile({
      ...profile,
      name: cleaned.slice(0, 18),
      avatarId,
    });
    setSavedNotice(true);
    window.setTimeout(() => setSavedNotice(false), 1800);
  };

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

          <div className="luxury-card rounded-xl border border-[#F4C45E]/45 px-4 py-2 flex items-center gap-2">
            <Coins className="w-4 h-4 text-[#F4C45E]" />
            <span className="font-mono-num text-sm font-bold text-[#F4C45E]">
              {profile.coins.toLocaleString()} Coins
            </span>
          </div>
        </div>

        {/* Profile Overview Banner */}
        <section className="luxury-card rounded-3xl border border-white/15 p-6 flex flex-col sm:flex-row items-center gap-5">
          <PlayerAvatar avatarId={avatarId} size="lg" />
          <div className="flex-1 w-full text-center sm:text-left">
            <div className="flex flex-wrap items-center justify-center sm:justify-start gap-2.5">
              <h1 className="font-display text-2xl font-extrabold text-white">
                {name.trim() || profile.name}
              </h1>
              <span className="font-mono-num text-sm font-bold text-[#F4C45E]">
                Level {lvl.level}
              </span>
            </div>
            <p className="text-xs text-slate-300 font-mono-num mt-1">
              XP {lvl.currentLevelXp} / {lvl.nextLevelXp} ({profile.xp} Total XP)
            </p>
            <div className="w-full h-2.5 rounded-full bg-[#101C36] border border-white/15 mt-2.5 overflow-hidden">
              <div
                className="h-full bg-gradient-to-r from-[#D9A94A] to-[#F4C45E] rounded-full transition-all duration-300"
                style={{ width: `${lvl.progressPct}%` }}
              />
            </div>
          </div>
        </section>

        {/* Stats Grid */}
        <section className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          {[
            { label: 'Matches', value: profile.matchesPlayed, icon: Swords, color: 'text-[#87BFF5]' },
            { label: 'Wins', value: profile.matchesWon, icon: Trophy, color: 'text-[#7CE0B8]' },
            { label: 'Win Rate', value: `${winRate}%`, icon: Check, color: 'text-[#F4C45E]' },
            { label: 'Cups Won', value: profile.tournamentsWon, icon: Trophy, color: 'text-[#F58E94]' },
          ].map((stat) => {
            const Icon = stat.icon;
            return (
              <div
                key={stat.label}
                className="luxury-card rounded-2xl border border-white/15 p-4 flex flex-col gap-1.5"
              >
                <div className="flex items-center justify-between">
                  <span className="text-xs text-slate-300">{stat.label}</span>
                  <Icon className={`w-4 h-4 ${stat.color}`} />
                </div>
                <span className="font-mono-num text-2xl font-extrabold text-white">
                  {stat.value}
                </span>
              </div>
            );
          })}
        </section>

        {/* Edit Name & Avatar */}
        <section className="luxury-card rounded-3xl border border-white/15 p-5 flex flex-col gap-4">
          <label className="flex flex-col gap-1.5">
            <span className="font-display text-sm font-bold text-white">
              Player Name
            </span>
            <input
              type="text"
              maxLength={18}
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full min-h-[46px] px-4 rounded-xl bg-[#101C36] border border-white/15 text-white text-sm font-semibold focus:outline-none focus:border-[#F4C45E]"
            />
          </label>

          <div className="flex flex-col gap-2">
            <span className="font-display text-sm font-bold text-white">
              Choose Avatar
            </span>
            <div className="grid grid-cols-4 sm:grid-cols-8 gap-2.5">
              {AVATAR_OPTIONS.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setAvatarId(opt.id)}
                  aria-label={opt.label}
                  className={`p-1.5 rounded-2xl border transition-all flex items-center justify-center cursor-pointer ${
                    avatarId === opt.id
                      ? 'border-[#F4C45E] bg-[#F4C45E]/20 scale-105'
                      : 'border-white/15 bg-[#101C36]/75 hover:border-[#F4C45E]/60'
                  }`}
                >
                  <PlayerAvatar avatarId={opt.id} size="sm" />
                </button>
              ))}
            </div>
          </div>

          <button
            type="button"
            onClick={handleSave}
            className="luxury-btn min-h-[50px] w-full rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-base cursor-pointer flex items-center justify-center gap-2"
          >
            {savedNotice ? (
              <>
                <Check className="w-5 h-5" />
                <span>Profile Saved</span>
              </>
            ) : (
              <span>Save Profile</span>
            )}
          </button>
        </section>
      </div>
    </main>
  );
};
