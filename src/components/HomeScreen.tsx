import React from 'react';
import {
  BookOpen,
  Bot,
  Coins,
  Cpu,
  Info,
  RotateCcw,
  Settings,
  Shield,
  Sparkles,
  Swords,
  Trophy,
  User,
  Users,
} from 'lucide-react';
import { getUiStrings } from '../game/i18n';
import { getLevelFromXp } from '../game/storage';
import type { AppLanguage, GameState, UserProfile } from '../game/types';
import { BrandLockup } from './BrandLockup';
import { PlayerAvatar } from './PlayerAvatar';

interface HomeScreenProps {
  profile: UserProfile;
  language: AppLanguage;
  savedMatch: GameState | null;
  onSelectVsComputer: () => void;
  onSelectDuoMode: () => void;
  onSelectLocalMultiplayer: () => void;
  onSelectTeamMode: () => void;
  onSelectTournament: () => void;
  onSelectLucky7: () => void;
  onOpenSettings: () => void;
  onOpenProfile: () => void;
  onResumeSaved: () => void;
  onDiscardSaved: () => void;
  onOpenHowToPlay: () => void;
  onOpenAbout: () => void;
}

export const HomeScreen: React.FC<HomeScreenProps> = ({
  profile,
  language,
  savedMatch,
  onSelectVsComputer,
  onSelectDuoMode,
  onSelectLocalMultiplayer,
  onSelectTeamMode,
  onSelectTournament,
  onSelectLucky7,
  onOpenSettings,
  onOpenProfile,
  onResumeSaved,
  onDiscardSaved,
  onOpenHowToPlay,
  onOpenAbout,
}) => {
  const t = getUiStrings(language);
  const lvl = getLevelFromXp(profile.xp);

  return (
    <main className="min-h-dvh w-full luxury-navy-bg text-white flex flex-col items-center px-4 py-6 sm:px-8">
      <div className="w-full max-w-4xl flex flex-col gap-5">
        {/* Top Bar: Luxury Profile Card + Gold Coins */}
        <header className="flex flex-wrap items-center justify-between gap-3">
          <button
            type="button"
            onClick={onOpenProfile}
            className="luxury-card rounded-2xl border border-[#D9A94A]/40 px-3.5 py-2.5 flex items-center gap-3 cursor-pointer hover:border-[#F4C45E] transition-colors text-left"
          >
            <PlayerAvatar
              avatarId={profile.avatarId}
              customAvatarUrl={profile.customAvatarPath}
              size="md"
            />
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <span className="font-display font-bold text-base text-white truncate max-w-[140px]">
                  {profile.name}
                </span>
                <span className="text-xs font-mono-num font-bold text-[#F4C45E]">
                  {t.level} {lvl.level}
                </span>
              </div>
              <div className="w-28 h-1.5 rounded-full bg-[#101C36] mt-1 overflow-hidden border border-white/10">
                <div
                  className="h-full bg-gradient-to-r from-[#D9A94A] to-[#F4C45E] rounded-full"
                  style={{ width: `${lvl.progressPct}%` }}
                />
              </div>
            </div>
          </button>

          <div className="flex items-center gap-2.5">
            <div
              className="luxury-card rounded-2xl border border-[#F4C45E]/55 px-4 py-2.5 flex items-center gap-2.5"
              aria-label={`Gold Coins: ${profile.coins}`}
            >
              <Coins className="w-5 h-5 text-[#F4C45E] shrink-0" />
              <div className="flex flex-col leading-none">
                <span className="text-[10px] uppercase tracking-wider text-slate-300 font-semibold">
                  {t.coins}
                </span>
                <span className="font-mono-num font-bold text-base text-[#F4C45E]">
                  {profile.coins.toLocaleString()}
                </span>
              </div>
            </div>

            <button
              type="button"
              onClick={onOpenHowToPlay}
              aria-label={t.howToPlay}
              className="luxury-card min-w-[44px] min-h-[44px] rounded-2xl border border-white/15 flex items-center justify-center cursor-pointer hover:border-[#F4C45E]/60 transition-colors"
            >
              <BookOpen className="w-5 h-5 text-[#F4C45E]" />
            </button>
            <button
              type="button"
              onClick={onOpenAbout}
              aria-label={t.about}
              className="luxury-card min-w-[44px] min-h-[44px] rounded-2xl border border-white/15 flex items-center justify-center cursor-pointer hover:border-[#F4C45E]/60 transition-colors"
            >
              <Info className="w-5 h-5 text-slate-200" />
            </button>
          </div>
        </header>

        {/* Center Hero Logo */}
        <section className="flex flex-col items-center text-center py-2 gap-2">
          <BrandLockup size="lg" />
          <p className="text-xs sm:text-sm text-slate-300 max-w-lg">
            Classic 2D Tabletop · Offline Modes · Progressive Lucky Dice · Sound Studio
          </p>
        </section>

        {/* Resume Unfinished Match Card */}
        {savedMatch && (
          <section
            aria-label="Unfinished match"
            className="luxury-card rounded-2xl border border-[#F4C45E]/55 p-4 sm:p-5 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4"
          >
            <div>
              <div className="flex items-center gap-3">
                <h2 className="font-display text-lg font-bold text-white">
                  Unfinished Match
                </h2>
                <button
                  type="button"
                  onClick={onDiscardSaved}
                  className="text-xs font-medium text-slate-300 hover:text-white underline cursor-pointer"
                >
                  Discard
                </button>
              </div>
              <p className="text-xs sm:text-sm text-slate-300 font-mono-num mt-0.5">
                {savedMatch.players.length} Players · Turn {savedMatch.turnCount} ·{' '}
                {savedMatch.mode.replace('_', ' ')}
              </p>
            </div>

            <button
              type="button"
              onClick={onResumeSaved}
              className="luxury-btn w-full sm:w-auto min-h-[46px] px-5 py-2.5 rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-bold text-sm inline-flex items-center justify-center gap-2 cursor-pointer whitespace-nowrap"
            >
              <RotateCcw className="w-4 h-4 shrink-0" />
              <span>{t.resumeMatch}</span>
            </button>
          </section>
        )}

        {/* 7 Official Offline Home Menu Cards */}
        <section
          aria-label="Game Modes and Menu"
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3.5"
        >
          {/* 1. VS COMPUTER */}
          <button
            type="button"
            onClick={onSelectVsComputer}
            className="luxury-btn text-left rounded-2xl p-5 bg-gradient-to-br from-[#20B981] to-[#127853] border border-white/20 flex flex-col justify-between gap-4 min-h-[126px] cursor-pointer"
          >
            <div className="flex items-center justify-between w-full">
              <div className="w-11 h-11 rounded-xl bg-[#101C36]/25 flex items-center justify-center border border-white/15">
                <Bot className="w-6 h-6 text-white" />
              </div>
              <Cpu className="w-5 h-5 text-white/80" />
            </div>
            <div>
              <h2 className="font-display font-extrabold text-lg text-white leading-tight">
                {t.vsComputer}
              </h2>
              <p className="text-xs text-white/85 mt-1">
                Play offline against Easy, Medium, or Hard AI
              </p>
            </div>
          </button>

          {/* 2. DUO MODE */}
          <button
            type="button"
            onClick={onSelectDuoMode}
            className="luxury-btn text-left rounded-2xl p-5 bg-gradient-to-br from-[#358CEB] to-[#1B58A6] border border-white/20 flex flex-col justify-between gap-4 min-h-[126px] cursor-pointer"
          >
            <div className="flex items-center justify-between w-full">
              <div className="w-11 h-11 rounded-xl bg-[#101C36]/25 flex items-center justify-center border border-white/15">
                <Swords className="w-6 h-6 text-white" />
              </div>
              <span className="text-xs font-mono-num font-bold text-white/90">2P</span>
            </div>
            <div>
              <h2 className="font-display font-extrabold text-lg text-white leading-tight">
                {t.duoMode}
              </h2>
              <p className="text-xs text-white/85 mt-1">
                1v1 vs Computer or Two-Player Local Pass & Play
              </p>
            </div>
          </button>

          {/* 3. LOCAL MULTIPLAYER */}
          <button
            type="button"
            onClick={onSelectLocalMultiplayer}
            className="luxury-btn text-left rounded-2xl p-5 bg-gradient-to-br from-[#F4C45E] to-[#D9A94A] border border-white/30 flex flex-col justify-between gap-4 min-h-[126px] cursor-pointer"
          >
            <div className="flex items-center justify-between w-full">
              <div className="w-11 h-11 rounded-xl bg-[#101C36]/15 flex items-center justify-center border border-[#101C36]/15">
                <Users className="w-6 h-6 text-[#101C36]" />
              </div>
              <span className="text-xs font-mono-num font-bold text-[#101C36]">3–4P</span>
            </div>
            <div>
              <h2 className="font-display font-extrabold text-lg text-[#101C36] leading-tight">
                {t.localMultiplayer}
              </h2>
              <p className="text-xs text-[#101C36]/85 font-medium mt-1">
                Classic family tabletop Ludo on one device
              </p>
            </div>
          </button>

          {/* 3B. 2 VS 2 TEAM MODE */}
          <button
            type="button"
            onClick={onSelectTeamMode}
            className="luxury-btn text-left rounded-2xl p-5 bg-gradient-to-br from-[#6D28D9] to-[#4C1D95] border border-[#F4C45E]/45 flex flex-col justify-between gap-4 min-h-[126px] cursor-pointer"
          >
            <div className="flex items-center justify-between w-full">
              <div className="w-11 h-11 rounded-xl bg-[#F4C45E]/15 flex items-center justify-center border border-[#F4C45E]/35">
                <Shield className="w-6 h-6 text-[#F4C45E]" />
              </div>
              <span className="text-xs font-mono-num font-bold text-[#F4C45E]">2v2 Teams</span>
            </div>
            <div>
              <h2 className="font-display font-extrabold text-lg text-white leading-tight">
                {t.teamMode}
              </h2>
              <p className="text-xs text-white/85 mt-1">
                Partner up opposite corners with Unlock Partner or Full Control
              </p>
            </div>
          </button>

          {/* 4. TOURNAMENT (OFFLINE) */}
          <button
            type="button"
            onClick={onSelectTournament}
            className="luxury-btn text-left rounded-2xl p-5 bg-gradient-to-br from-[#243F70] to-[#172849] border border-[#D9A94A]/50 flex flex-col justify-between gap-4 min-h-[126px] cursor-pointer"
          >
            <div className="flex items-center justify-between w-full">
              <div className="w-11 h-11 rounded-xl bg-[#F4C45E]/15 flex items-center justify-center border border-[#F4C45E]/35">
                <Trophy className="w-6 h-6 text-[#F4C45E]" />
              </div>
              <span className="text-xs font-mono-num font-bold text-[#F4C45E]">+250 Coins</span>
            </div>
            <div>
              <h2 className="font-display font-extrabold text-lg text-white leading-tight">
                {t.tournament}
              </h2>
              <p className="text-xs text-slate-300 mt-1">
                4-player offline knockout cup & trophy bracket
              </p>
            </div>
          </button>

          {/* 5. LUCKY 7 (OFFLINE) */}
          <button
            type="button"
            onClick={onSelectLucky7}
            className="luxury-btn text-left rounded-2xl p-5 bg-gradient-to-br from-[#E74750] to-[#A3262E] border border-white/20 flex flex-col justify-between gap-4 min-h-[126px] cursor-pointer"
          >
            <div className="flex items-center justify-between w-full">
              <div className="w-11 h-11 rounded-xl bg-[#101C36]/25 flex items-center justify-center border border-white/15">
                <Sparkles className="w-6 h-6 text-[#F4C45E]" />
              </div>
              <span className="text-xs font-mono-num font-bold text-[#F4C45E]">7/7 Boost</span>
            </div>
            <div>
              <h2 className="font-display font-extrabold text-lg text-white leading-tight">
                {t.lucky7}
              </h2>
              <p className="text-xs text-white/85 mt-1">
                Fill the Lucky 7 meter for bonus rolls & gold coins
              </p>
            </div>
          </button>

          {/* 6 & 7: SETTINGS + PROFILE */}
          <div className="grid grid-cols-2 gap-3.5">
            <button
              type="button"
              onClick={onOpenSettings}
              className="luxury-btn text-left rounded-2xl p-4 luxury-card border border-white/15 flex flex-col justify-between gap-3 min-h-[126px] cursor-pointer hover:border-[#F4C45E]/60"
            >
              <div className="w-10 h-10 rounded-xl bg-[#358CEB]/20 border border-[#358CEB]/35 flex items-center justify-center">
                <Settings className="w-5 h-5 text-[#87BFF5]" />
              </div>
              <div>
                <h2 className="font-display font-extrabold text-base text-white leading-tight">
                  {t.settings}
                </h2>
                <p className="text-[11px] text-slate-300 mt-0.5">
                  Sound Studio & Rules
                </p>
              </div>
            </button>

            <button
              type="button"
              onClick={onOpenProfile}
              className="luxury-btn text-left rounded-2xl p-4 luxury-card border border-white/15 flex flex-col justify-between gap-3 min-h-[126px] cursor-pointer hover:border-[#F4C45E]/60"
            >
              <div className="w-10 h-10 rounded-xl bg-[#F4C45E]/15 border border-[#F4C45E]/35 flex items-center justify-center">
                <User className="w-5 h-5 text-[#F4C45E]" />
              </div>
              <div>
                <h2 className="font-display font-extrabold text-base text-white leading-tight">
                  {t.profile}
                </h2>
                <p className="text-[11px] text-slate-300 mt-0.5">
                  Avatar & Stats
                </p>
              </div>
            </button>
          </div>
        </section>

        <footer className="text-center text-xs text-slate-300/75 pt-1">
          100% Offline Gameplay · Local Save & Profile · Classic 2D Board
        </footer>
      </div>
    </main>
  );
};
