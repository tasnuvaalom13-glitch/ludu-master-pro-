import React, { useRef, useState } from 'react';
import {
  Award,
  Bell,
  Dices,
  FileAudio,
  Flag,
  Footprints,
  Moon,
  MousePointerClick,
  Music,
  Play,
  RotateCcw,
  Shield,
  SlidersHorizontal,
  Sun,
  Swords,
  Trophy,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { LANGUAGE_LABELS } from '../game/i18n';
import { soundFx } from '../game/soundFx';
import {
  createDefaultSoundStudio,
  resetGameplayAndAudioSettings,
} from '../game/storage';
import type {
  AppLanguage,
  GameSettings,
  GraphicsQuality,
  SoundCategoryId,
  SoundLibraryPreset,
} from '../game/types';

interface SettingsModalProps {
  settings: GameSettings;
  onUpdate: (next: GameSettings) => void;
  onClose: () => void;
}

const CATEGORY_META: Array<{
  id: SoundCategoryId;
  title: string;
  subtitle: string;
  icon: React.FC<{ className?: string }>;
}> = [
  {
    id: 'diceRoll',
    title: 'Dice Roll Sound',
    subtitle: 'Tumbling die rattle before landing',
    icon: Dices,
  },
  {
    id: 'diceResult',
    title: 'Dice Result Sound',
    subtitle: 'Chime when the rolled number settles',
    icon: SlidersHorizontal,
  },
  {
    id: 'buttonClick',
    title: 'Button Click Sound',
    subtitle: 'Menu navigation and button taps',
    icon: MousePointerClick,
  },
  {
    id: 'tokenMove',
    title: 'Token Movement Sound',
    subtitle: 'Step hops along the board track',
    icon: Footprints,
  },
  {
    id: 'tokenCapture',
    title: 'Token Capture Sound',
    subtitle: 'Knockout impact when capturing an opponent',
    icon: Swords,
  },
  {
    id: 'safeZone',
    title: 'Safe Zone Sound',
    subtitle: 'Arrival chime on Star or Start safe squares',
    icon: Shield,
  },
  {
    id: 'stationEntry',
    title: 'Station Entry Sound',
    subtitle: 'Alert when entering an opponent station zone',
    icon: Flag,
  },
  {
    id: 'turnNotify',
    title: 'Player Turn Sound',
    subtitle: 'Alert when control passes to a player',
    icon: Bell,
  },
  {
    id: 'humanPlayerComplete',
    title: 'Player Finish Sound',
    subtitle: 'Celebration when a human player finishes all 4 tokens',
    icon: Award,
  },
  {
    id: 'victory',
    title: 'Victory Sound',
    subtitle: 'Celebration fanfare when a player wins',
    icon: Trophy,
  },
  {
    id: 'backgroundMusic',
    title: 'Background Music',
    subtitle: 'Menu and gameplay ambient soundtrack',
    icon: Music,
  },
];

const BUILTIN_PRESETS: Array<{ id: Exclude<SoundLibraryPreset, 'custom'>; label: string }> = [
  { id: 'classic', label: 'Classic' },
  { id: 'modern', label: 'Modern' },
  { id: 'premium', label: 'Premium' },
];

export const SettingsModal: React.FC<SettingsModalProps> = ({
  settings,
  onUpdate,
  onClose,
}) => {
  const [activeTab, setActiveTab] = useState<'gameplay' | 'studio'>('gameplay');
  const [importError, setImportError] = useState<string | null>(null);
  const [pendingCategory, setPendingCategory] = useState<SoundCategoryId | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const isLight = settings.studioTheme === 'light';

  const modalShell = isLight
    ? 'bg-slate-50 border-slate-300 text-slate-900'
    : 'bg-[#172849] border-[#D9A94A]/35 text-slate-50';
  const cardSurface = isLight
    ? 'bg-white border-slate-200'
    : 'bg-[#101C36] border-[#F4C45E]/20';
  const subSurface = isLight
    ? 'bg-slate-100 border-slate-200'
    : 'bg-[#243F70]/60 border-[#D9A94A]/25';
  const mutedText = isLight ? 'text-slate-600' : 'text-slate-300';
  const headingText = isLight ? 'text-slate-900' : 'text-white';

  const handleOpenPicker = (category: SoundCategoryId) => {
    setImportError(null);
    setPendingCategory(category);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
      fileInputRef.current.click();
    }
  };

  const handleFileSelected = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    const target = pendingCategory;
    setPendingCategory(null);
    if (!file || !target) return;

    try {
      const { fileName } = await soundFx.importCustomAudio(target, file);
      const currentCfg = settings.soundStudio[target];
      onUpdate({
        ...settings,
        soundStudio: {
          ...settings.soundStudio,
          [target]: {
            ...currentCfg,
            preset: 'custom',
            customFileName: fileName,
            muted: false,
          },
        },
      });
    } catch (err) {
      setImportError(
        err instanceof Error ? err.message : 'Unable to load the selected audio file.'
      );
    }
  };

  const handleSelectPreset = (
    category: SoundCategoryId,
    preset: Exclude<SoundLibraryPreset, 'custom'>
  ) => {
    setImportError(null);
    const currentCfg = settings.soundStudio[category];
    onUpdate({
      ...settings,
      soundStudio: {
        ...settings.soundStudio,
        [category]: {
          ...currentCfg,
          preset,
        },
      },
    });
  };

  const handleUpdateCategory = (
    category: SoundCategoryId,
    patch: Partial<GameSettings['soundStudio'][SoundCategoryId]>
  ) => {
    const currentCfg = settings.soundStudio[category];
    onUpdate({
      ...settings,
      soundStudio: {
        ...settings.soundStudio,
        [category]: {
          ...currentCfg,
          ...patch,
        },
      },
    });
  };

  const handleResetCategory = async (category: SoundCategoryId) => {
    setImportError(null);
    await soundFx.clearCustomAudio(category);
    onUpdate({
      ...settings,
      soundStudio: {
        ...settings.soundStudio,
        [category]: {
          preset: 'classic',
          customFileName: null,
          volume: 1,
          muted: false,
        },
      },
    });
  };

  const handleResetAllStudio = async () => {
    setImportError(null);
    await Promise.all(CATEGORY_META.map((c) => soundFx.clearCustomAudio(c.id)));
    onUpdate({
      ...settings,
      masterVolume: 1,
      masterMuted: false,
      sfxEnabled: true,
      musicEnabled: true,
      sfxVolume: 0.85,
      musicVolume: 0.5,
      soundStudio: createDefaultSoundStudio(),
    });
  };

  const handleResetAllSettings = async () => {
    setImportError(null);
    await Promise.all(CATEGORY_META.map((c) => soundFx.clearCustomAudio(c.id)));
    onUpdate(resetGameplayAndAudioSettings());
  };

  const renderSwitch = (
    checked: boolean,
    onToggle: () => void,
    label: string
  ) => (
    <button
      type="button"
      role="switch"
      aria-label={label}
      aria-checked={checked}
      onClick={onToggle}
      className={`min-w-[52px] h-8 rounded-full p-1 transition-colors cursor-pointer shrink-0 ${
        checked ? 'bg-amber-400' : 'bg-slate-600'
      }`}
    >
      <span
        className={`block w-6 h-6 rounded-full bg-white shadow transition-transform duration-150 ${
          checked ? 'translate-x-5' : 'translate-x-0'
        }`}
      />
    </button>
  );

  return (
    <div
      className="fixed inset-0 z-50 bg-black/80 flex items-center justify-center p-3 sm:p-5"
      role="dialog"
      aria-modal="true"
      aria-labelledby="settings-title"
    >
      <input
        ref={fileInputRef}
        type="file"
        accept=".mp3,.wav,.ogg,audio/mpeg,audio/wav,audio/ogg"
        onChange={handleFileSelected}
        className="hidden"
      />

      <div
        className={`w-full max-w-2xl rounded-3xl border shadow-2xl flex flex-col max-h-[92dvh] transition-colors duration-150 ${modalShell}`}
      >
        {/* Header */}
        <div className="px-5 sm:px-6 pt-5 pb-3 flex items-center justify-between gap-4 border-b border-[#D9A94A]/20">
          <div>
            <h2 id="settings-title" className={`font-display text-2xl font-extrabold ${headingText}`}>
              Settings
            </h2>
            <p className={`text-xs ${mutedText}`}>
              Visuals, Lucky Dice, Smart Move & Custom Sound Studio
            </p>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={() =>
                onUpdate({
                  ...settings,
                  studioTheme: isLight ? 'dark' : 'light',
                })
              }
              aria-label={isLight ? 'Switch to dark appearance' : 'Switch to light appearance'}
              className={`min-w-[44px] min-h-[44px] rounded-xl border flex items-center justify-center cursor-pointer transition-colors ${subSurface}`}
            >
              {isLight ? (
                <Moon className="w-4 h-4 text-slate-700" />
              ) : (
                <Sun className="w-4 h-4 text-amber-300" />
              )}
            </button>
            <button
              type="button"
              onClick={() => {
                soundFx.stopPreview();
                onClose();
              }}
              aria-label="Close settings"
              className={`min-w-[44px] min-h-[44px] rounded-xl border flex items-center justify-center cursor-pointer transition-colors ${subSurface}`}
            >
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Navigation Tabs */}
        <div className="px-5 sm:px-6 pt-3">
          <div className={`grid grid-cols-2 gap-1 p-1 rounded-xl border ${subSurface}`}>
            <button
              type="button"
              onClick={() => setActiveTab('gameplay')}
              className={`min-h-[40px] rounded-lg text-sm font-bold transition-colors cursor-pointer whitespace-nowrap ${
                activeTab === 'gameplay'
                  ? 'bg-[#F4C45E] text-[#101C36]'
                  : `${mutedText} hover:opacity-85`
              }`}
            >
              Visual & Gameplay
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('studio')}
              className={`min-h-[40px] rounded-lg text-sm font-bold transition-colors cursor-pointer whitespace-nowrap ${
                activeTab === 'studio'
                  ? 'bg-[#F4C45E] text-[#101C36]'
                  : `${mutedText} hover:opacity-85`
              }`}
            >
              Sound Studio
            </button>
          </div>
        </div>

        {/* Body */}
        <div className="flex-1 overflow-y-auto px-5 sm:px-6 py-4 flex flex-col gap-4">
          {activeTab === 'gameplay' ? (
            <>
              {/* Quick Volume Controls */}
              <section className={`rounded-2xl border p-4 flex flex-col gap-3 ${cardSurface}`}>
                <h3 className={`font-display text-base font-bold ${headingText}`}>
                  Quick Audio Controls
                </h3>
                <label className="flex items-center justify-between gap-3">
                  <span className="text-xs font-semibold w-32 shrink-0">Music Volume</span>
                  <input
                    type="range"
                    min={0}
                    max={100}
                    value={Math.round(settings.musicVolume * 100)}
                    onChange={(e) =>
                      onUpdate({ ...settings, musicVolume: Number(e.target.value) / 100 })
                    }
                    className="flex-1 accent-amber-400 cursor-pointer"
                  />
                  <span className="text-xs font-mono-num w-10 text-right">
                    {Math.round(settings.musicVolume * 100)}%
                  </span>
                </label>

                <label className="flex items-center justify-between gap-3">
                  <span className="text-xs font-semibold w-32 shrink-0">SFX Volume</span>
                  <input
                    type="range"
                    min={0}
                    max={100}
                    value={Math.round(settings.sfxVolume * 100)}
                    onChange={(e) =>
                      onUpdate({ ...settings, sfxVolume: Number(e.target.value) / 100 })
                    }
                    className="flex-1 accent-sky-400 cursor-pointer"
                  />
                  <span className="text-xs font-mono-num w-10 text-right">
                    {Math.round(settings.sfxVolume * 100)}%
                  </span>
                </label>
              </section>

              {/* Lucky Dice & Smart Move */}
              <section className={`rounded-2xl border p-4 flex flex-col divide-y divide-sky-400/15 ${cardSurface}`}>
                <div className="py-3 first:pt-0 flex flex-col gap-2.5">
                  <div>
                    <div className="text-sm font-bold">Dice System Mode</div>
                    <div className={`text-xs ${mutedText}`}>
                      {settings.progressiveLuckyDice
                        ? 'Progressive Lucky Dice active: 6 probability rises fairly from 16.7% to 60% per miss streak for every player'
                        : 'Standard Random Dice active: strictly equal 16.7% (1/6) chance for every face 1–6'}
                    </div>
                  </div>
                  <div className={`grid grid-cols-2 gap-1.5 p-1 rounded-xl border ${subSurface}`}>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdate({ ...settings, progressiveLuckyDice: false })
                      }
                      className={`min-h-[38px] px-3 rounded-lg text-xs font-bold cursor-pointer transition-colors ${
                        !settings.progressiveLuckyDice
                          ? 'bg-amber-400 text-slate-950'
                          : mutedText
                      }`}
                    >
                      Standard Random (1/6)
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdate({ ...settings, progressiveLuckyDice: true })
                      }
                      className={`min-h-[38px] px-3 rounded-lg text-xs font-bold cursor-pointer transition-colors ${
                        settings.progressiveLuckyDice
                          ? 'bg-amber-400 text-slate-950'
                          : mutedText
                      }`}
                    >
                      Progressive Lucky Dice
                    </button>
                  </div>
                </div>

                <div className="py-3 flex items-center justify-between gap-4">
                  <div>
                    <div className="text-sm font-bold">Show Dice Probability</div>
                    <div className={`text-xs ${mutedText}`}>
                      Display next-roll 6 chance % and miss streak on the board
                    </div>
                  </div>
                  {renderSwitch(
                    settings.showDiceProbability,
                    () =>
                      onUpdate({
                        ...settings,
                        showDiceProbability: !settings.showDiceProbability,
                      }),
                    'Toggle Show Dice Probability'
                  )}
                </div>

                <div className="py-3 last:pb-0 flex items-center justify-between gap-4">
                  <div>
                    <div className="text-sm font-bold">Smart Move Assistant</div>
                    <div className={`text-xs ${mutedText}`}>
                      Highlight the highest-scoring tactical 2D token with a golden halo
                    </div>
                  </div>
                  {renderSwitch(
                    settings.smartMoveAssistant,
                    () =>
                      onUpdate({
                        ...settings,
                        smartMoveAssistant: !settings.smartMoveAssistant,
                      }),
                    'Toggle Smart Move Assistant'
                  )}
                </div>
              </section>

              {/* Visual Quality, Animations, Vibration, Language */}
              <section className={`rounded-2xl border p-4 flex flex-col divide-y divide-[#D9A94A]/15 ${cardSurface}`}>
                <div className="py-3 first:pt-0 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <div className="text-sm font-bold">Visual Quality</div>
                    <div className={`text-xs ${mutedText}`}>
                      Adjust crisp highlights, subtle shadows, and rendering detail
                    </div>
                  </div>
                  <div className={`grid grid-cols-3 gap-1 p-1 rounded-xl border shrink-0 ${subSurface}`}>
                    {(['LOW', 'MEDIUM', 'HIGH'] as GraphicsQuality[]).map((q) => (
                      <button
                        key={q}
                        type="button"
                        onClick={() => onUpdate({ ...settings, graphicsQuality: q })}
                        className={`min-h-[36px] px-3 rounded-lg text-xs font-bold cursor-pointer ${
                          settings.graphicsQuality === q
                            ? 'bg-[#F4C45E] text-[#101C36]'
                            : mutedText
                        }`}
                      >
                        {q.charAt(0) + q.slice(1).toLowerCase()}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="py-3 flex items-center justify-between gap-4">
                  <div>
                    <div className="text-sm font-bold">Smooth Animations</div>
                    <div className={`text-xs ${mutedText}`}>
                      Smooth token glides, die tumbling, and celebration accents
                    </div>
                  </div>
                  {renderSwitch(
                    settings.animationsEnabled,
                    () =>
                      onUpdate({
                        ...settings,
                        animationsEnabled: !settings.animationsEnabled,
                      }),
                    'Toggle Animations'
                  )}
                </div>

                <div className="py-3 flex items-center justify-between gap-4">
                  <div>
                    <div className="text-sm font-bold">Vibration Feedback</div>
                    <div className={`text-xs ${mutedText}`}>
                      Haptic vibration on dice 6s, captures, and victories
                    </div>
                  </div>
                  {renderSwitch(
                    settings.vibrationEnabled,
                    () =>
                      onUpdate({
                        ...settings,
                        vibrationEnabled: !settings.vibrationEnabled,
                      }),
                    'Toggle Vibration'
                  )}
                </div>

                <div className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <div className="text-sm font-bold">Language</div>
                    <div className={`text-xs ${mutedText}`}>
                      Offline interface translation
                    </div>
                  </div>
                  <select
                    value={settings.language}
                    onChange={(e) =>
                      onUpdate({
                        ...settings,
                        language: e.target.value as AppLanguage,
                      })
                    }
                    className={`min-h-[40px] px-3 rounded-xl border text-xs font-bold cursor-pointer ${subSurface}`}
                  >
                    {(Object.keys(LANGUAGE_LABELS) as AppLanguage[]).map((code) => (
                      <option key={code} value={code}>
                        {LANGUAGE_LABELS[code]}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="py-3 flex items-center justify-between gap-4">
                  <div>
                    <div className="text-sm font-bold">Three-6s Forfeit Rule</div>
                    <div className={`text-xs ${mutedText}`}>
                      Rolling three consecutive 6s passes the turn
                    </div>
                  </div>
                  {renderSwitch(
                    settings.threeSixesForfeit,
                    () =>
                      onUpdate({
                        ...settings,
                        threeSixesForfeit: !settings.threeSixesForfeit,
                      }),
                    'Toggle Three 6s Rule'
                  )}
                </div>

                <div className="py-3 flex items-center justify-between gap-4">
                  <div>
                    <div className="text-sm font-bold">Auto-Move Single Choice</div>
                    <div className={`text-xs ${mutedText}`}>
                      Automatically move when only one token can move
                    </div>
                  </div>
                  {renderSwitch(
                    settings.autoMoveSingleOption,
                    () =>
                      onUpdate({
                        ...settings,
                        autoMoveSingleOption: !settings.autoMoveSingleOption,
                      }),
                    'Toggle Auto-Move Single Choice'
                  )}
                </div>

                <div className="py-3 last:pb-0 flex items-center justify-between gap-4">
                  <div>
                    <div className="text-sm font-bold">Computer Turn Pace</div>
                    <div className={`text-xs ${mutedText}`}>
                      Speed of AI rolls and token hops
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        aiSpeed: settings.aiSpeed === 'NORMAL' ? 'FAST' : 'NORMAL',
                      })
                    }
                    className={`min-h-[40px] px-4 py-1.5 rounded-xl border text-xs font-bold cursor-pointer whitespace-nowrap shrink-0 ${subSurface}`}
                  >
                    {settings.aiSpeed === 'NORMAL' ? 'Normal' : 'Fast'}
                  </button>
                </div>
              </section>

              <button
                type="button"
                onClick={handleResetAllSettings}
                className={`min-h-[44px] w-full px-4 py-2.5 rounded-xl border text-xs font-bold inline-flex items-center justify-center gap-2 cursor-pointer ${subSurface}`}
              >
                <RotateCcw className="w-4 h-4 text-amber-400" />
                <span>Reset All Settings to Default</span>
              </button>
            </>
          ) : (
            <>
              {importError && (
                <div
                  role="alert"
                  className="rounded-xl border border-red-500/50 bg-red-500/15 px-4 py-3 text-xs font-medium text-red-400"
                >
                  {importError}
                </div>
              )}

              {/* Master Audio & Global Buses */}
              <section
                aria-label="Master audio controls"
                className={`rounded-2xl border p-4 sm:p-5 flex flex-col gap-4 ${cardSurface}`}
              >
                <div className="flex items-center justify-between gap-3">
                  <div>
                    <h3 className={`font-display text-base font-bold ${headingText}`}>
                      Master Audio Mix
                    </h3>
                    <p className={`text-xs ${mutedText}`}>
                      Master level plus separate Sound Effects and Music buses
                    </p>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdate({ ...settings, masterMuted: !settings.masterMuted })
                      }
                      aria-label={settings.masterMuted ? 'Unmute master audio' : 'Mute master audio'}
                      className={`min-w-[44px] min-h-[44px] rounded-xl border flex items-center justify-center cursor-pointer transition-colors ${subSurface}`}
                    >
                      {settings.masterMuted ? (
                        <VolumeX className="w-4 h-4 text-red-400" />
                      ) : (
                        <Volume2 className="w-4 h-4 text-emerald-400" />
                      )}
                    </button>
                    <button
                      type="button"
                      onClick={handleResetAllStudio}
                      className={`min-h-[44px] px-3 rounded-xl border text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer transition-colors whitespace-nowrap ${subSurface}`}
                    >
                      <RotateCcw className="w-3.5 h-3.5 text-amber-400 shrink-0" />
                      <span>Reset Audio</span>
                    </button>
                  </div>
                </div>

                {/* Master Volume */}
                <label className="flex items-center justify-between gap-3">
                  <span className="text-xs font-semibold w-28 shrink-0">Master Volume</span>
                  <input
                    type="range"
                    min={0}
                    max={100}
                    value={Math.round(settings.masterVolume * 100)}
                    onChange={(e) =>
                      onUpdate({
                        ...settings,
                        masterVolume: Number(e.target.value) / 100,
                      })
                    }
                    className="flex-1 accent-amber-400 cursor-pointer"
                  />
                  <span className="text-xs font-mono-num w-10 text-right shrink-0">
                    {Math.round(settings.masterVolume * 100)}%
                  </span>
                </label>

                <div className="h-px bg-sky-400/15" />

                <div className="flex flex-col gap-2.5">
                  <div className="flex items-center justify-between gap-4">
                    <div>
                      <div className="text-sm font-semibold">Sound Effects</div>
                      <div className={`text-xs ${mutedText}`}>Global toggle for all gameplay SFX</div>
                    </div>
                    {renderSwitch(
                      settings.sfxEnabled,
                      () => onUpdate({ ...settings, sfxEnabled: !settings.sfxEnabled }),
                      'Toggle SFX'
                    )}
                  </div>
                  {settings.sfxEnabled && (
                    <label className="flex items-center justify-between gap-3">
                      <span className={`text-xs w-28 shrink-0 ${mutedText}`}>SFX Volume</span>
                      <input
                        type="range"
                        min={0}
                        max={100}
                        value={Math.round(settings.sfxVolume * 100)}
                        onChange={(e) =>
                          onUpdate({
                            ...settings,
                            sfxVolume: Number(e.target.value) / 100,
                          })
                        }
                        className="flex-1 accent-sky-400 cursor-pointer"
                      />
                      <span className="text-xs font-mono-num w-10 text-right shrink-0">
                        {Math.round(settings.sfxVolume * 100)}%
                      </span>
                    </label>
                  )}
                </div>

                <div className="h-px bg-sky-400/15" />

                <div className="flex flex-col gap-2.5">
                  <div className="flex items-center justify-between gap-4">
                    <div>
                      <div className="text-sm font-semibold">Background Music</div>
                      <div className={`text-xs ${mutedText}`}>Global toggle for menu & match soundtrack</div>
                    </div>
                    {renderSwitch(
                      settings.musicEnabled,
                      () => onUpdate({ ...settings, musicEnabled: !settings.musicEnabled }),
                      'Toggle Background Music'
                    )}
                  </div>
                  {settings.musicEnabled && (
                    <label className="flex items-center justify-between gap-3">
                      <span className={`text-xs w-28 shrink-0 ${mutedText}`}>Music Volume</span>
                      <input
                        type="range"
                        min={0}
                        max={100}
                        value={Math.round(settings.musicVolume * 100)}
                        onChange={(e) =>
                          onUpdate({
                            ...settings,
                            musicVolume: Number(e.target.value) / 100,
                          })
                        }
                        className="flex-1 accent-amber-400 cursor-pointer"
                      />
                      <span className="text-xs font-mono-num w-10 text-right shrink-0">
                        {Math.round(settings.musicVolume * 100)}%
                      </span>
                    </label>
                  )}
                </div>
              </section>

              {/* 9 Category Sound Studio Cards */}
              <div className="grid grid-cols-1 gap-3">
                {CATEGORY_META.map((cat) => {
                  const cfg = settings.soundStudio[cat.id];
                  const Icon = cat.icon;
                  const customReady =
                    cfg.preset !== 'custom' || soundFx.hasValidCustomAudio(cat.id);

                  const sourceText =
                    cfg.preset === 'custom'
                      ? customReady
                        ? `Custom file: ${cfg.customFileName ?? 'Imported Audio'}`
                        : `Missing file (${cfg.customFileName ?? 'custom'}) · Fallback: Classic`
                      : `Built-in Library · ${
                          cfg.preset.charAt(0).toUpperCase() + cfg.preset.slice(1)
                        }`;

                  return (
                    <section
                      key={cat.id}
                      aria-label={cat.title}
                      className={`rounded-2xl border p-4 flex flex-col gap-3 transition-colors ${cardSurface}`}
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex items-start gap-3 min-w-0">
                          <div
                            className={`w-10 h-10 rounded-xl border flex items-center justify-center shrink-0 ${subSurface}`}
                          >
                            <Icon
                              className={`w-5 h-5 ${
                                cat.id === 'backgroundMusic'
                                  ? 'text-amber-400'
                                  : 'text-sky-400'
                              }`}
                            />
                          </div>
                          <div className="min-w-0">
                            <h3 className={`font-display text-sm sm:text-base font-bold ${headingText}`}>
                              {cat.title}
                            </h3>
                            <p className={`text-xs truncate ${mutedText}`}>{sourceText}</p>
                          </div>
                        </div>

                        <button
                          type="button"
                          onClick={() =>
                            handleUpdateCategory(cat.id, { muted: !cfg.muted })
                          }
                          aria-label={cfg.muted ? `Unmute ${cat.title}` : `Mute ${cat.title}`}
                          className={`min-w-[44px] min-h-[44px] rounded-xl border flex items-center justify-center cursor-pointer transition-colors shrink-0 ${subSurface}`}
                        >
                          {cfg.muted ? (
                            <VolumeX className="w-4 h-4 text-red-400" />
                          ) : (
                            <Volume2 className="w-4 h-4 text-emerald-400" />
                          )}
                        </button>
                      </div>

                      <div className="flex items-center justify-between gap-3">
                        <span className="text-xs font-semibold">
                          {cat.id === 'stationEntry' ? 'Enable Station Entry Sound' : 'Sound Enabled'}
                        </span>
                        {renderSwitch(
                          !cfg.muted,
                          () => handleUpdateCategory(cat.id, { muted: !cfg.muted }),
                          `Toggle ${cat.title}`
                        )}
                      </div>

                      <div className={`grid grid-cols-3 gap-1 p-1 rounded-xl border ${subSurface}`}>
                        {BUILTIN_PRESETS.map((preset) => (
                          <button
                            key={preset.id}
                            type="button"
                            onClick={() => handleSelectPreset(cat.id, preset.id)}
                            className={`min-h-[36px] rounded-lg text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap ${
                              cfg.preset === preset.id
                                ? 'bg-amber-400 text-slate-950'
                                : `${mutedText} hover:opacity-85`
                            }`}
                          >
                            {preset.label}
                          </button>
                        ))}
                      </div>

                      <label className="flex items-center justify-between gap-3">
                        <span className={`text-xs w-20 shrink-0 ${mutedText}`}>Volume</span>
                        <input
                          type="range"
                          min={0}
                          max={100}
                          value={Math.round(cfg.volume * 100)}
                          onChange={(e) =>
                            handleUpdateCategory(cat.id, {
                              volume: Number(e.target.value) / 100,
                            })
                          }
                          className="flex-1 accent-amber-400 cursor-pointer"
                        />
                        <span className="text-xs font-mono-num w-10 text-right shrink-0">
                          {Math.round(cfg.volume * 100)}%
                        </span>
                      </label>

                      <div className="flex flex-wrap items-center gap-2">
                        <button
                          type="button"
                          onClick={() => soundFx.previewCategory(cat.id)}
                          className="min-h-[40px] px-3.5 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-semibold inline-flex items-center justify-center gap-1.5 cursor-pointer transition-colors whitespace-nowrap flex-1"
                        >
                          <Play className="w-3.5 h-3.5 fill-current shrink-0" />
                          <span>Preview</span>
                        </button>

                        <button
                          type="button"
                          onClick={() => handleOpenPicker(cat.id)}
                          className={`min-h-[40px] px-3.5 py-2 rounded-xl border text-xs font-semibold inline-flex items-center justify-center gap-1.5 cursor-pointer transition-colors whitespace-nowrap flex-1 ${subSurface}`}
                        >
                          <FileAudio className="w-3.5 h-3.5 text-amber-400 shrink-0" />
                          <span>Change Sound</span>
                        </button>

                        <button
                          type="button"
                          onClick={() => handleResetCategory(cat.id)}
                          className={`min-h-[40px] px-3 py-2 rounded-xl border text-xs font-semibold inline-flex items-center justify-center gap-1.5 cursor-pointer transition-colors whitespace-nowrap ${subSurface}`}
                        >
                          <RotateCcw className="w-3.5 h-3.5 shrink-0" />
                          <span>Reset Default</span>
                        </button>
                      </div>
                    </section>
                  );
                })}
              </div>
            </>
          )}
        </div>

        {/* Footer */}
        <div className="px-5 sm:px-6 py-4 border-t border-[#D9A94A]/20">
          <button
            type="button"
            onClick={() => {
              soundFx.stopPreview();
              onClose();
            }}
            className="luxury-btn w-full min-h-[48px] px-5 py-3 rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-base cursor-pointer"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};
