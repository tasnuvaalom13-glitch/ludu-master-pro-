import React, { useEffect, useRef } from 'react';
import { Award, Coins, Crown, Home, RotateCcw, Sparkles, Trophy } from 'lucide-react';
import { COLOR_META } from '../game/boardGeometry';
import { formatOrdinal, getPlayerRankings, getTeamId } from '../game/ludoEngine';
import type { GameState } from '../game/types';
import { PlayerAvatar } from './PlayerAvatar';

interface WinnerScreenProps {
  finalState: GameState;
  coinsEarned: number;
  xpEarned: number;
  animationsEnabled?: boolean;
  onPlayAgain: () => void;
  onContinueTournament?: () => void;
  onBackHome: () => void;
}

const CELEBRATION_COLORS = ['#F4C45E', '#FEF08A', '#20B981', '#358CEB', '#E74750', '#FFFFFF'];

export const WinnerScreen: React.FC<WinnerScreenProps> = ({
  finalState,
  coinsEarned,
  xpEarned,
  animationsEnabled = true,
  onPlayAgain,
  onContinueTournament,
  onBackHome,
}) => {
  const rankings = getPlayerRankings(finalState);
  const champion = rankings[0];
  const championMeta = COLOR_META[champion.player.color];
  const isTeamWin = finalState.mode === 'TEAM_2V2' && Boolean(finalState.winningTeam);
  const winningTeamPlayers = isTeamWin
    ? rankings.filter((r) => getTeamId(r.player.color) === finalState.winningTeam)
    : [];
  const topHumanEntry = !isTeamWin
    ? rankings.find((r) => !r.player.isComputer && r.humanFinishRank !== null) ??
      rankings.find((r) => !r.player.isComputer) ??
      null
    : null;

  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    if (!animationsEnabled) return;
    if (
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    ) {
      return;
    }

    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let animId = 0;
    let width = window.innerWidth;
    let height = window.innerHeight;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);

    const resize = () => {
      width = window.innerWidth;
      height = window.innerHeight;
      canvas.width = Math.floor(width * dpr);
      canvas.height = Math.floor(height * dpr);
      canvas.style.width = `${width}px`;
      canvas.style.height = `${height}px`;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();
    window.addEventListener('resize', resize);

    interface ConfettiPiece {
      x: number;
      y: number;
      vx: number;
      vy: number;
      w: number;
      h: number;
      rot: number;
      vrot: number;
      color: string;
    }

    interface FireworkParticle {
      x: number;
      y: number;
      vx: number;
      vy: number;
      alpha: number;
      decay: number;
      radius: number;
      color: string;
    }

    const confetti: ConfettiPiece[] = Array.from({ length: 58 }, (_, i) => ({
      x: Math.random() * width,
      y: -Math.random() * height,
      vx: (Math.random() - 0.5) * 1.4,
      vy: 1.6 + Math.random() * 2.1,
      w: 6 + (i % 4) * 2,
      h: 4 + (i % 3) * 1.5,
      rot: Math.random() * Math.PI * 2,
      vrot: (Math.random() - 0.5) * 0.12,
      color: CELEBRATION_COLORS[i % CELEBRATION_COLORS.length],
    }));

    const sparks: FireworkParticle[] = [];

    const spawnFirework = (cx: number, cy: number) => {
      const baseColor = CELEBRATION_COLORS[Math.floor(Math.random() * CELEBRATION_COLORS.length)];
      for (let i = 0; i < 24; i++) {
        const angle = (Math.PI * 2 * i) / 24 + (Math.random() - 0.5) * 0.18;
        const speed = 1.8 + Math.random() * 3.4;
        sparks.push({
          x: cx,
          y: cy,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          alpha: 1,
          decay: 0.015 + Math.random() * 0.012,
          radius: 1.8 + Math.random() * 2.1,
          color: i % 3 === 0 ? '#FEF08A' : baseColor,
        });
      }
    };

    // Launch initial victory bursts
    spawnFirework(width * 0.24, height * 0.24);
    spawnFirework(width * 0.76, height * 0.22);
    let frame = 0;

    const tick = () => {
      frame += 1;
      ctx.clearRect(0, 0, width, height);

      if (frame % 75 === 0 && sparks.length < 120) {
        spawnFirework(
          width * (0.18 + Math.random() * 0.64),
          height * (0.15 + Math.random() * 0.32)
        );
      }

      for (const c of confetti) {
        c.x += c.vx + Math.sin(frame * 0.03 + c.rot) * 0.35;
        c.y += c.vy;
        c.rot += c.vrot;
        if (c.y > height + 20) {
          c.y = -14;
          c.x = Math.random() * width;
        }
        ctx.save();
        ctx.translate(c.x, c.y);
        ctx.rotate(c.rot);
        ctx.fillStyle = c.color;
        ctx.globalAlpha = 0.88;
        ctx.fillRect(-c.w / 2, -c.h / 2, c.w, c.h);
        ctx.restore();
      }

      for (let i = sparks.length - 1; i >= 0; i--) {
        const s = sparks[i];
        s.x += s.vx;
        s.y += s.vy;
        s.vy += 0.045;
        s.alpha -= s.decay;
        if (s.alpha <= 0.02) {
          sparks.splice(i, 1);
          continue;
        }
        ctx.save();
        ctx.globalAlpha = s.alpha;
        ctx.fillStyle = s.color;
        ctx.beginPath();
        ctx.arc(s.x, s.y, s.radius, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      }

      animId = window.requestAnimationFrame(tick);
    };

    animId = window.requestAnimationFrame(tick);

    return () => {
      window.cancelAnimationFrame(animId);
      window.removeEventListener('resize', resize);
    };
  }, [animationsEnabled]);

  return (
    <main className="relative min-h-dvh w-full luxury-navy-bg text-white flex items-center justify-center px-4 py-8 sm:px-8 overflow-hidden">
      {/* Dimmed Atmospheric Overlay + Radial Gold Spotlight */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0"
        style={{
          background:
            'radial-gradient(circle at 50% 24%, rgba(244, 196, 94, 0.2) 0%, rgba(16, 28, 54, 0.52) 44%, rgba(5, 9, 20, 0.88) 100%)',
        }}
      />

      {/* Grand Victory Fireworks & Falling Confetti Canvas */}
      <canvas
        ref={canvasRef}
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 z-10"
      />

      <div
        className={`relative z-20 w-full max-w-lg luxury-card rounded-3xl border-2 border-[#F4C45E]/70 p-6 sm:p-8 flex flex-col gap-5 shadow-[0_26px_64px_rgba(3,7,18,0.85)] ${
          animationsEnabled ? 'animate-victory-card' : ''
        }`}
      >
        <div className="flex flex-col items-center text-center gap-3">
          {/* Glowing Title Banner */}
          <div className="inline-flex items-center gap-1.5 px-4 py-1 rounded-full bg-gradient-to-r from-[#D9A94A]/25 via-[#F4C45E]/35 to-[#D9A94A]/25 border border-[#F4C45E]/65">
            <Sparkles className="w-3.5 h-3.5 text-[#FEF08A]" />
            <span className="font-display text-xs font-extrabold tracking-[0.2em] uppercase text-[#FEF08A]">
              {isTeamWin ? 'TEAM VICTORY!' : 'CHAMPION!'}
            </span>
            <Sparkles className="w-3.5 h-3.5 text-[#FEF08A]" />
          </div>

          {/* Animated 2.5D Golden Trophy Medallion */}
          <div className={`relative my-1 ${animationsEnabled ? 'animate-trophy-entrance' : ''}`}>
            <div
              aria-hidden="true"
              className="absolute -inset-3 rounded-full blur-xl opacity-55"
              style={{
                background: 'radial-gradient(circle, rgba(244,196,94,0.85) 0%, transparent 72%)',
              }}
            />
            <div
              className={`relative w-20 h-20 rounded-3xl flex items-center justify-center border-2 border-[#FEF08A] shadow-[0_14px_30px_rgba(6,12,28,0.65)] ${
                animationsEnabled ? 'animate-trophy-float' : ''
              }`}
              style={{
                background: 'linear-gradient(155deg, #FEF08A 0%, #F4C45E 48%, #B88114 100%)',
              }}
            >
              <Trophy className="w-10 h-10 text-[#101C36] drop-shadow-sm" />
              <span
                className="absolute -bottom-2 -right-2 w-7 h-7 rounded-xl border-2 border-[#FEF08A] flex items-center justify-center shadow"
                style={{ backgroundColor: championMeta.primary }}
              >
                <Crown className="w-4 h-4 text-white" />
              </span>
            </div>
          </div>

          {/* Winner Banner with Actual Winner Avatar & Name / Team */}
          <div className="w-full rounded-2xl bg-[#101C36]/85 border border-[#F4C45E]/40 px-4 py-3 flex flex-col items-center">
            {isTeamWin && winningTeamPlayers.length > 0 ? (
              <div className="flex items-center justify-center gap-2.5 mb-2">
                {winningTeamPlayers.map((mate) => (
                  <PlayerAvatar
                    key={mate.player.color}
                    avatarId={mate.player.avatarId ?? 0}
                    customAvatarUrl={mate.player.customAvatarPath}
                    size="md"
                  />
                ))}
              </div>
            ) : (
              <div className="mb-2">
                <PlayerAvatar
                  avatarId={champion.player.avatarId ?? 0}
                  customAvatarUrl={champion.player.customAvatarPath}
                  size="lg"
                />
              </div>
            )}
            <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-white tracking-tight truncate max-w-full">
              {isTeamWin
                ? `Team ${finalState.winningTeam} Wins!`
                : `${champion.player.name} Wins!`}
            </h1>
            <p className="text-xs sm:text-sm text-slate-200 font-mono-num mt-1 truncate max-w-full">
              {isTeamWin
                ? `${winningTeamPlayers.map((w) => w.player.name).join(' & ')} · 8/8 Team Tokens · ${finalState.turnCount} turns`
                : `${championMeta.label} Corner · Completed in ${finalState.turnCount} turns`}
            </p>
          </div>
        </div>

        {/* Rewards Earned */}
        <div className="grid grid-cols-2 gap-3">
          <div className="rounded-2xl bg-[#101C36]/90 border border-[#F4C45E]/45 p-3.5 flex items-center justify-center gap-2.5">
            <Coins className="w-5 h-5 text-[#F4C45E] shrink-0" />
            <div className="text-left">
              <div className="text-[10px] uppercase tracking-wider text-slate-300">
                Coins Earned
              </div>
              <div className="font-mono-num text-lg font-extrabold text-[#F4C45E]">
                +{coinsEarned}
              </div>
            </div>
          </div>

          <div className="rounded-2xl bg-[#101C36]/90 border border-[#358CEB]/40 p-3.5 flex items-center justify-center gap-2.5">
            <Sparkles className="w-5 h-5 text-[#87BFF5] shrink-0" />
            <div className="text-left">
              <div className="text-[10px] uppercase tracking-wider text-slate-300">
                Profile XP
              </div>
              <div className="font-mono-num text-lg font-extrabold text-[#87BFF5]">
                +{xpEarned} XP
              </div>
            </div>
          </div>
        </div>

        {/* Rankings Table */}
        <div className="flex flex-col gap-1.5 rounded-2xl bg-[#101C36]/90 border border-white/15 p-3">
          {rankings.map((entry) => {
            const meta = COLOR_META[entry.player.color];
            const isTopHuman = Boolean(
              !isTeamWin &&
                topHumanEntry &&
                entry.player.color === topHumanEntry.player.color
            );
            const showHumanFinishBadge =
              !entry.player.isComputer && entry.humanFinishRank !== null;
            return (
              <div
                key={entry.player.color}
                className={`px-2.5 py-2.5 rounded-xl flex items-center justify-between gap-2.5 border ${
                  isTopHuman
                    ? 'bg-[#F4C45E]/12 border-[#F4C45E]/45'
                    : 'bg-white/[0.02] border-transparent'
                }`}
              >
                <div className="flex items-center gap-2 min-w-0">
                  <span className="font-mono-num text-sm font-bold text-[#F4C45E] w-6 shrink-0">
                    #{entry.rank}
                  </span>
                  <PlayerAvatar
                    avatarId={entry.player.avatarId ?? 0}
                    customAvatarUrl={entry.player.customAvatarPath}
                    size="sm"
                    className="!w-8 !h-8 shrink-0"
                  />
                  <span
                    className="w-2.5 h-2.5 rounded-full shrink-0 border border-white/40"
                    style={{ backgroundColor: meta.primary }}
                  />
                  <div className="min-w-0 flex flex-col">
                    <div className="flex items-center gap-1.5 min-w-0">
                      <span className="font-semibold text-sm text-white truncate">
                        {entry.player.name}
                      </span>
                      {finalState.mode === 'TEAM_2V2' && (
                        <span className="text-[10px] font-mono-num font-bold text-[#F4C45E] shrink-0">
                          T{getTeamId(entry.player.color)}
                        </span>
                      )}
                      {showHumanFinishBadge && entry.humanFinishRank !== null && (
                        <span className="inline-flex items-center gap-0.5 text-[10px] font-extrabold text-[#FEF08A] whitespace-nowrap shrink-0">
                          <Award className="w-3 h-3 text-[#F4C45E]" />
                          {formatOrdinal(entry.humanFinishRank)}
                        </span>
                      )}
                    </div>
                    {isTopHuman && (
                      <span className="text-[10px] font-semibold text-[#F4C45E]/90 leading-tight">
                        Top Human Player
                      </span>
                    )}
                  </div>
                </div>
                <div className="text-xs text-slate-300 font-mono-num whitespace-nowrap shrink-0">
                  {entry.stats.tokensHome}/4 Home · {entry.stats.captures} Cap · {entry.stats.sixesRolled} Sixes
                </div>
              </div>
            );
          })}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {onContinueTournament ? (
            <button
              type="button"
              onClick={onContinueTournament}
              className="luxury-btn min-h-[50px] px-5 py-3 rounded-xl bg-gradient-to-b from-[#F4C45E] to-[#D9A94A] text-[#101C36] font-display font-extrabold text-base inline-flex items-center justify-center gap-2 cursor-pointer whitespace-nowrap"
            >
              <Trophy className="w-4 h-4 shrink-0" />
              <span>View Bracket</span>
            </button>
          ) : (
            <button
              type="button"
              onClick={onPlayAgain}
              className="luxury-btn min-h-[50px] px-5 py-3 rounded-xl bg-gradient-to-b from-[#20B981] to-[#127853] text-white font-display font-extrabold text-base inline-flex items-center justify-center gap-2 cursor-pointer whitespace-nowrap"
            >
              <RotateCcw className="w-4 h-4 shrink-0" />
              <span>Play Again</span>
            </button>
          )}

          <button
            type="button"
            onClick={onBackHome}
            className="luxury-btn min-h-[50px] px-5 py-3 rounded-xl luxury-card border border-white/20 text-white font-display font-semibold text-base inline-flex items-center justify-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <Home className="w-4 h-4 shrink-0" />
            <span>Back to Home</span>
          </button>
        </div>
      </div>
    </main>
  );
};

