import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  Check,
  Coins,
  ImagePlus,
  RotateCcw,
  Swords,
  Trash2,
  Trophy,
} from 'lucide-react';
import { COLOR_META, COLOR_ORDER } from '../game/boardGeometry';
import {
  MAX_PLAYER_NAME_LENGTH,
  defaultSeatName,
  getDraftNameLength,
  hasDuplicatePlayerName,
  isDraftNameBlank,
  limitDraftPlayerName,
  sanitizePlayerName,
} from '../game/playerProfileUtils';
import { getLevelFromXp } from '../game/storage';
import type { PlayerColor, SeatProfile, UserProfile } from '../game/types';
import { AVATAR_OPTIONS, PlayerAvatar } from './PlayerAvatar';

interface ProfileScreenProps {
  profile: UserProfile;
  seatProfiles: Record<PlayerColor, SeatProfile>;
  onSaveSeatProfile: (
    color: PlayerColor,
    name: string,
    avatarId: number,
    customAvatarPath: string | null
  ) => void;
  onRestoreDefaultSeat: (color: PlayerColor) => SeatProfile;
  onBack: () => void;
}

async function cropProfileFileToDataUrl(file: File): Promise<string> {
  if (!file.type.startsWith('image/')) {
    throw new Error('Please choose a valid image file.');
  }
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Could not read the selected image.'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Selected file could not be decoded as an image.'));
      img.onload = () => {
        try {
          const side = Math.min(img.width, img.height);
          const sx = Math.max(0, Math.floor((img.width - side) / 2));
          const sy = Math.max(0, Math.floor((img.height - side) / 2));
          const outSize = Math.min(320, side);
          const canvas = document.createElement('canvas');
          canvas.width = outSize;
          canvas.height = outSize;
          const ctx = canvas.getContext('2d');
          if (!ctx) {
            reject(new Error('Canvas context unavailable.'));
            return;
          }
          ctx.drawImage(img, sx, sy, side, side, 0, 0, outSize, outSize);
          resolve(canvas.toDataURL('image/jpeg', 0.85));
        } catch {
          reject(new Error('Failed to crop image cleanly.'));
        }
      };
      img.src = String(reader.result);
    };
    reader.readAsDataURL(file);
  });
}

export const ProfileScreen: React.FC<ProfileScreenProps> = ({
  profile,
  seatProfiles,
  onSaveSeatProfile,
  onRestoreDefaultSeat,
  onBack,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [selectedSeat, setSelectedSeat] = useState<PlayerColor>('RED');
  const activeSeat = seatProfiles[selectedSeat];

  const [name, setName] = useState(() => limitDraftPlayerName(activeSeat.name));
  const [avatarId, setAvatarId] = useState(activeSeat.avatarId);
  const [customUrl, setCustomUrl] = useState<string | null>(activeSeat.customAvatarPath);
  const [imageError, setImageError] = useState<string | null>(null);
  const [savedNotice, setSavedNotice] = useState(false);

  useEffect(() => {
    setName(limitDraftPlayerName(activeSeat.name));
    setAvatarId(activeSeat.avatarId);
    setCustomUrl(activeSeat.customAvatarPath);
    setImageError(null);
  }, [activeSeat.avatarId, activeSeat.customAvatarPath, activeSeat.name, selectedSeat]);

  const lvl = getLevelFromXp(profile.xp);
  const winRate =
    profile.matchesPlayed > 0
      ? Math.round((profile.matchesWon / profile.matchesPlayed) * 100)
      : 0;

  const otherSeatNames = COLOR_ORDER.filter((c) => c !== selectedSeat).map(
    (c) => seatProfiles[c].name
  );
  const nameLen = getDraftNameLength(name);
  const blankError = isDraftNameBlank(name);
  const duplicateNotice = !blankError && hasDuplicatePlayerName(name, otherSeatNames);

  const handleGalleryUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setImageError(null);
    try {
      const dataUrl = await cropProfileFileToDataUrl(file);
      setCustomUrl(dataUrl);
      setSavedNotice(false);
    } catch (err) {
      setImageError(err instanceof Error ? err.message : 'Unable to load image.');
    }
  };

  const handleSave = () => {
    if (blankError) return;
    const cleaned = sanitizePlayerName(name, defaultSeatName(selectedSeat));
    onSaveSeatProfile(selectedSeat, cleaned, avatarId, customUrl);
    setName(cleaned);
    setSavedNotice(true);
    window.setTimeout(() => setSavedNotice(false), 1800);
  };

  const handleCancelDraft = () => {
    setName(limitDraftPlayerName(activeSeat.name));
    setAvatarId(activeSeat.avatarId);
    setCustomUrl(activeSeat.customAvatarPath);
    setImageError(null);
    setSavedNotice(false);
  };

  const handleRestore = () => {
    const restored = onRestoreDefaultSeat(selectedSeat);
    setName(restored.name);
    setAvatarId(restored.avatarId);
    setCustomUrl(restored.customAvatarPath);
    setImageError(null);
    setSavedNotice(false);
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
          <PlayerAvatar avatarId={avatarId} customAvatarUrl={customUrl} size="xl" />
          <div className="flex-1 w-full text-center sm:text-left min-w-0">
            <div className="flex flex-wrap items-center justify-center sm:justify-start gap-2.5">
              <h1 className="font-display text-2xl font-extrabold text-white truncate max-w-full">
                {name.trim() || activeSeat.name}
              </h1>
              <span className="font-mono-num text-sm font-bold text-[#F4C45E]">
                {selectedSeat === 'RED'
                  ? `Primary (P1) · Level ${lvl.level}`
                  : `${defaultSeatName(selectedSeat)} Seat · Level ${lvl.level}`}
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

        {/* Customize Any Player Seat */}
        <section className="luxury-card rounded-3xl border border-white/15 p-5 flex flex-col gap-4">
          <div className="flex flex-col gap-2">
            <span className="font-display text-sm font-bold text-white">
              Customize Any Player Seat
            </span>
            <div className="grid grid-cols-4 gap-2">
              {COLOR_ORDER.map((seat, idx) => {
                const meta = COLOR_META[seat];
                const selected = selectedSeat === seat;
                return (
                  <button
                    key={seat}
                    type="button"
                    onClick={() => {
                      setSelectedSeat(seat);
                      setSavedNotice(false);
                    }}
                    className={`min-h-[42px] px-2.5 py-2 rounded-xl border text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer transition-all ${
                      selected
                        ? 'border-[#F4C45E] bg-[#F4C45E]/20 text-white'
                        : 'border-white/15 bg-[#101C36]/80 text-slate-300 hover:border-white/30'
                    }`}
                  >
                    <span
                      className="w-2.5 h-2.5 rounded-full shrink-0 border border-white/40"
                      style={{ backgroundColor: meta.primary }}
                    />
                    <span>P{idx + 1}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <label className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between text-xs font-semibold">
              <span className="text-white">Display Name (English / বাংলা / 123)</span>
              <span
                className={`font-mono-num ${
                  nameLen >= MAX_PLAYER_NAME_LENGTH ? 'text-[#F4C45E]' : 'text-slate-300'
                }`}
              >
                {nameLen}/{MAX_PLAYER_NAME_LENGTH}
              </span>
            </div>
            <input
              type="text"
              value={name}
              onChange={(e) => {
                setName(limitDraftPlayerName(e.target.value));
                setSavedNotice(false);
              }}
              placeholder={defaultSeatName(selectedSeat)}
              className={`w-full min-h-[46px] px-4 rounded-xl bg-[#101C36] border text-white text-sm font-semibold focus:outline-none ${
                blankError
                  ? 'border-[#E74750] focus:border-[#E74750]'
                  : 'border-white/15 focus:border-[#F4C45E]'
              }`}
            />
            {blankError ? (
              <span className="text-[11px] text-[#F58E94]">
                Player name cannot be empty.
              </span>
            ) : duplicateNotice ? (
              <span className="text-[11px] text-[#F4C45E]">
                Another seat shares this name — seat colors keep turns clear.
              </span>
            ) : null}
          </label>

          {/* Gallery Photo Picker */}
          <input
            ref={fileInputRef}
            type="file"
            accept="image/*"
            onChange={handleGalleryUpload}
            className="hidden"
          />
          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="min-h-[40px] px-4 py-2 rounded-xl bg-[#101C36] hover:bg-[#1E335C] border border-[#358CEB]/60 text-[#87BFF5] text-xs font-bold inline-flex items-center gap-2 cursor-pointer"
            >
              <ImagePlus className="w-4 h-4" />
              <span>{customUrl ? 'Change Photo' : 'Choose from Gallery'}</span>
            </button>
            {customUrl && (
              <button
                type="button"
                onClick={() => {
                  setCustomUrl(null);
                  setImageError(null);
                  setSavedNotice(false);
                }}
                className="min-h-[40px] px-3.5 py-2 rounded-xl bg-[#E74750]/15 hover:bg-[#E74750]/25 border border-[#E74750]/50 text-[#F58E94] text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer"
              >
                <Trash2 className="w-4 h-4" />
                <span>Remove Avatar</span>
              </button>
            )}
          </div>
          {imageError && <p className="text-xs text-[#F58E94]">{imageError}</p>}

          <div className="flex flex-col gap-2">
            <span className="font-display text-sm font-bold text-white">
              Choose Built-in Character Avatar (12 Avatars)
            </span>
            <div className="grid grid-cols-4 sm:grid-cols-6 gap-2.5">
              {AVATAR_OPTIONS.map((opt) => {
                const selected = !customUrl && avatarId === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => {
                      setAvatarId(opt.id);
                      setCustomUrl(null);
                      setImageError(null);
                      setSavedNotice(false);
                    }}
                    aria-label={opt.label}
                    className={`p-2 rounded-2xl border transition-all flex flex-col items-center gap-1 cursor-pointer ${
                      selected
                        ? 'border-[#F4C45E] bg-[#F4C45E]/20 scale-105'
                        : 'border-white/15 bg-[#101C36]/75 hover:border-[#F4C45E]/60'
                    }`}
                  >
                    <PlayerAvatar avatarId={opt.id} size="sm" />
                    <span
                      className={`text-[10px] truncate max-w-full ${
                        selected ? 'text-[#F4C45E] font-bold' : 'text-slate-300'
                      }`}
                    >
                      {opt.label}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <button
              type="button"
              onClick={handleRestore}
              className="min-h-[44px] px-4 rounded-xl bg-[#101C36] border border-white/20 text-slate-200 hover:text-white text-xs font-bold inline-flex items-center justify-center gap-1.5 cursor-pointer"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Restore Default</span>
            </button>
            <button
              type="button"
              onClick={handleCancelDraft}
              className="min-h-[44px] px-4 rounded-xl bg-[#101C36] border border-white/20 text-slate-200 hover:text-white text-xs font-bold cursor-pointer"
            >
              Cancel
            </button>
          </div>

          <button
            type="button"
            disabled={blankError}
            onClick={handleSave}
            className="luxury-btn min-h-[50px] w-full rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] disabled:opacity-45 text-[#101C36] font-display font-extrabold text-base cursor-pointer flex items-center justify-center gap-2"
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

