import React, { useRef, useState } from 'react';
import {
  Check,
  ImagePlus,
  RotateCcw,
  Trash2,
  X,
} from 'lucide-react';
import { COLOR_META } from '../game/boardGeometry';
import {
  MAX_PLAYER_NAME_LENGTH,
  defaultSeatName,
  getDraftNameLength,
  hasDuplicatePlayerName,
  isDraftNameBlank,
  limitDraftPlayerName,
  sanitizePlayerName,
} from '../game/playerProfileUtils';
import type { PlayerColor } from '../game/types';
import { AVATAR_OPTIONS, PlayerAvatar } from './PlayerAvatar';

interface EditPlayerProfileModalProps {
  playerColor: PlayerColor;
  slotLabel: string;
  initialName: string;
  initialAvatarId: number;
  initialCustomAvatarPath?: string | null;
  otherPlayerNames: string[];
  onSave: (name: string, avatarId: number, customAvatarPath: string | null) => void;
  onRestoreDefault: () => void;
  onClose: () => void;
}

async function cropImageFileToSquareDataUrl(file: File): Promise<string> {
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

export const EditPlayerProfileModal: React.FC<EditPlayerProfileModalProps> = ({
  playerColor,
  slotLabel,
  initialName,
  initialAvatarId,
  initialCustomAvatarPath = null,
  otherPlayerNames,
  onSave,
  onRestoreDefault,
  onClose,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const meta = COLOR_META[playerColor];

  const [draftName, setDraftName] = useState(() => limitDraftPlayerName(initialName));
  const [draftAvatarId, setDraftAvatarId] = useState(initialAvatarId);
  const [draftCustomUrl, setDraftCustomUrl] = useState<string | null>(
    initialCustomAvatarPath ?? null
  );
  const [uploading, setUploading] = useState(false);
  const [imageError, setImageError] = useState<string | null>(null);

  const nameLen = getDraftNameLength(draftName);
  const blankName = isDraftNameBlank(draftName);
  const duplicateName = !blankName && hasDuplicatePlayerName(draftName, otherPlayerNames);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setUploading(true);
    setImageError(null);
    try {
      const dataUrl = await cropImageFileToSquareDataUrl(file);
      setDraftCustomUrl(dataUrl);
    } catch (err) {
      setImageError(err instanceof Error ? err.message : 'Unable to load image.');
    } finally {
      setUploading(false);
    }
  };

  const handleConfirmSave = () => {
    if (blankName || uploading) return;
    const cleaned = sanitizePlayerName(draftName, defaultSeatName(playerColor));
    onSave(cleaned, draftAvatarId, draftCustomUrl);
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-[#080F20]/85 flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Edit Player Profile"
    >
      <div className="w-full max-w-lg max-h-[90dvh] overflow-y-auto luxury-card rounded-3xl border border-[#F4C45E]/55 p-5 sm:p-6 flex flex-col gap-4 shadow-[0_24px_60px_rgba(3,7,18,0.85)]">
        {/* Header */}
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span
              className="w-3.5 h-3.5 rounded-full border border-white/50 shrink-0"
              style={{ backgroundColor: meta.primary }}
            />
            <div>
              <h2 className="font-display text-lg font-extrabold text-white leading-tight">
                Edit Player Profile
              </h2>
              <p className="text-xs text-[#F4C45E] font-medium">{slotLabel}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Cancel"
            className="w-9 h-9 rounded-xl bg-[#101C36] border border-white/15 flex items-center justify-center text-slate-300 hover:text-white cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Live Avatar Preview + Gallery Controls */}
        <div className="rounded-2xl bg-[#101C36]/90 border border-white/15 p-4 flex items-center gap-4">
          <PlayerAvatar
            avatarId={draftAvatarId}
            customAvatarUrl={draftCustomUrl}
            size="xl"
          />
          <div className="flex-1 min-w-0 flex flex-col gap-2">
            <div>
              <div className="font-display font-bold text-base text-white truncate">
                {draftName.trim() || defaultSeatName(playerColor)}
              </div>
              <div className="text-xs text-slate-300">
                {draftCustomUrl
                  ? 'Custom Gallery Photo'
                  : AVATAR_OPTIONS[((draftAvatarId % 12) + 12) % 12].label}
              </div>
            </div>

            <input
              ref={fileInputRef}
              type="file"
              accept="image/*"
              onChange={handleFileChange}
              className="hidden"
            />
            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                disabled={uploading}
                onClick={() => fileInputRef.current?.click()}
                className="min-h-[34px] px-3 py-1.5 rounded-xl bg-[#172849] hover:bg-[#243F70] border border-[#F4C45E]/60 text-[#F4C45E] text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer"
              >
                <ImagePlus className="w-3.5 h-3.5" />
                <span>{draftCustomUrl ? 'Change' : 'Choose from Gallery'}</span>
              </button>

              {draftCustomUrl && (
                <button
                  type="button"
                  onClick={() => {
                    setDraftCustomUrl(null);
                    setImageError(null);
                  }}
                  className="min-h-[34px] px-2.5 py-1.5 rounded-xl bg-[#E74750]/15 hover:bg-[#E74750]/25 border border-[#E74750]/50 text-[#F58E94] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Remove</span>
                </button>
              )}
            </div>
          </div>
        </div>

        {imageError && (
          <p className="text-xs text-[#F58E94] font-medium">{imageError}</p>
        )}

        {/* Name Field + Counter */}
        <label className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between text-xs font-semibold">
            <span className="text-white">Player Name (English, 123, বাংলা)</span>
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
            value={draftName}
            onChange={(e) => setDraftName(limitDraftPlayerName(e.target.value))}
            placeholder={defaultSeatName(playerColor)}
            className={`w-full min-h-[44px] px-3.5 rounded-xl bg-[#101C36] border text-white text-sm font-semibold focus:outline-none ${
              blankName
                ? 'border-[#E74750] focus:border-[#E74750]'
                : 'border-white/20 focus:border-[#F4C45E]'
            }`}
          />
          {blankName ? (
            <span className="text-[11px] text-[#F58E94]">
              Player name cannot be empty. Enter up to {MAX_PLAYER_NAME_LENGTH} characters.
            </span>
          ) : duplicateName ? (
            <span className="text-[11px] text-[#F4C45E]">
              Another seat also uses this name — player colors & badges keep turns distinct.
            </span>
          ) : null}
        </label>

        {/* Built-in Character Avatar Picker */}
        <div className="flex flex-col gap-2">
          <span className="font-display text-xs font-bold uppercase tracking-wider text-slate-300">
            Built-in Character Avatars
          </span>
          <div className="grid grid-cols-4 gap-2">
            {AVATAR_OPTIONS.map((opt) => {
              const selected = !draftCustomUrl && draftAvatarId === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => {
                    setDraftAvatarId(opt.id);
                    setDraftCustomUrl(null);
                    setImageError(null);
                  }}
                  className={`p-2 rounded-xl border flex flex-col items-center gap-1 transition-all cursor-pointer ${
                    selected
                      ? 'border-[#F4C45E] bg-[#F4C45E]/20'
                      : 'border-white/10 bg-[#101C36]/75 hover:border-[#F4C45E]/50'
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

        {/* Footer Buttons */}
        <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
          <button
            type="button"
            onClick={() => {
              onRestoreDefault();
              onClose();
            }}
            className="min-h-[40px] px-3 py-1.5 rounded-xl text-xs font-semibold text-slate-300 hover:text-white inline-flex items-center gap-1.5 cursor-pointer"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span>Restore Default</span>
          </button>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[42px] px-4 py-2 rounded-xl bg-[#101C36] border border-white/20 text-white text-sm font-semibold cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="button"
              disabled={blankName || uploading}
              onClick={handleConfirmSave}
              className="luxury-btn min-h-[42px] px-5 py-2 rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] disabled:opacity-45 text-[#101C36] text-sm font-extrabold inline-flex items-center gap-1.5 cursor-pointer"
            >
              <Check className="w-4 h-4" />
              <span>Save</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
