import {
  deleteCustomAudioFile,
  loadAllCustomAudioFiles,
  saveCustomAudioFile,
} from './soundStorage';
import { DEFAULT_SETTINGS } from './storage';
import type {
  GameSettings,
  SoundCategoryId,
  SoundLibraryPreset,
} from './types';

type SfxKey =
  | 'diceRoll'
  | 'diceResult'
  | 'buttonClick'
  | 'tokenMove'
  | 'tokenEnter'
  | 'tokenCapture'
  | 'safeZone'
  | 'stationEntry'
  | 'tokenFinish'
  | 'humanPlayerComplete'
  | 'turnNotify'
  | 'winCelebration'
  | 'loseGame';

type MusicTrack = 'MENU' | 'GAMEPLAY' | null;

const COOLDOWN_MS: Record<SfxKey, number> = {
  diceRoll: 180,
  diceResult: 80,
  buttonClick: 55,
  tokenMove: 45,
  tokenEnter: 120,
  tokenCapture: 150,
  safeZone: 150,
  stationEntry: 150,
  tokenFinish: 220,
  humanPlayerComplete: 600,
  turnNotify: 180,
  winCelebration: 700,
  loseGame: 700,
};

const SFX_TO_CATEGORY: Partial<Record<SfxKey, SoundCategoryId>> = {
  diceRoll: 'diceRoll',
  diceResult: 'diceResult',
  buttonClick: 'buttonClick',
  tokenMove: 'tokenMove',
  tokenCapture: 'tokenCapture',
  safeZone: 'safeZone',
  stationEntry: 'stationEntry',
  humanPlayerComplete: 'humanPlayerComplete',
  turnNotify: 'turnNotify',
  winCelebration: 'victory',
};

class WebSoundManager {
  private ctx: AudioContext | null = null;
  private sfxMasterGain: GainNode | null = null;
  private musicMasterGain: GainNode | null = null;

  private settings: GameSettings = DEFAULT_SETTINGS;

  private lastPlayedAt: Partial<Record<SfxKey, number>> = {};
  private activeNodes = new Map<SfxKey, AudioScheduledSourceNode[]>();

  // Imported custom audio cache
  private customBuffers = new Map<SoundCategoryId, AudioBuffer>();
  private customRawBytes = new Map<SoundCategoryId, ArrayBuffer>();
  private customMusicUrl: string | null = null;
  private customMusicElement: HTMLAudioElement | null = null;
  private previewMusicElement: HTMLAudioElement | null = null;

  private currentTrack: MusicTrack = null;
  private musicInterval: number | null = null;
  private musicStep = 0;

  constructor() {
    this.hydrateCustomAudio();
  }

  private async hydrateCustomAudio() {
    const stored = await loadAllCustomAudioFiles();
    for (const [cat, rec] of Object.entries(stored)) {
      if (!rec) continue;
      const category = cat as SoundCategoryId;
      if (category === 'backgroundMusic') {
        this.setCustomMusicBlob(rec.data, rec.mimeType);
      } else {
        this.customRawBytes.set(category, rec.data);
      }
    }
    this.refreshMusicSource();
  }

  private setCustomMusicBlob(data: ArrayBuffer, mimeType: string) {
    if (this.customMusicUrl) {
      URL.revokeObjectURL(this.customMusicUrl);
    }
    const blob = new Blob([data], { type: mimeType || 'audio/mpeg' });
    this.customMusicUrl = URL.createObjectURL(blob);
  }

  private ensureContext(): AudioContext | null {
    if (typeof window === 'undefined') return null;
    if (!this.ctx) {
      const AudioCtx =
        window.AudioContext ||
        (window as unknown as { webkitAudioContext?: typeof AudioContext })
          .webkitAudioContext;
      if (!AudioCtx) return null;
      this.ctx = new AudioCtx();
      this.sfxMasterGain = this.ctx.createGain();
      this.musicMasterGain = this.ctx.createGain();
      this.sfxMasterGain.connect(this.ctx.destination);
      this.musicMasterGain.connect(this.ctx.destination);
      this.syncMasterGains();
    }
    if (this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  private getEffectiveMusicVolume(): number {
    if (this.settings.masterMuted || !this.settings.musicEnabled) return 0;
    const cfg = this.settings.soundStudio.backgroundMusic;
    if (cfg?.muted) return 0;
    return Math.max(
      0,
      Math.min(
        1,
        this.settings.masterVolume *
          this.settings.musicVolume *
          (cfg?.volume ?? 1)
      )
    );
  }

  private getEffectiveSfxCategoryVolume(category?: SoundCategoryId): number {
    if (this.settings.masterMuted || !this.settings.sfxEnabled) return 0;
    if (!category) {
      return Math.max(
        0,
        Math.min(1, this.settings.masterVolume * this.settings.sfxVolume)
      );
    }
    const cfg = this.settings.soundStudio[category];
    if (cfg?.muted) return 0;
    return Math.max(
      0,
      Math.min(
        1,
        this.settings.masterVolume * this.settings.sfxVolume * (cfg?.volume ?? 1)
      )
    );
  }

  private syncMasterGains() {
    const musicVol = this.getEffectiveMusicVolume();
    if (this.ctx && this.sfxMasterGain && this.musicMasterGain) {
      const now = this.ctx.currentTime;
      const globalSfx =
        this.settings.masterMuted || !this.settings.sfxEnabled
          ? 0
          : this.settings.masterVolume * this.settings.sfxVolume;
      this.sfxMasterGain.gain.setTargetAtTime(globalSfx, now, 0.02);
      this.musicMasterGain.gain.setTargetAtTime(musicVol * 0.28, now, 0.05);
    }
    if (this.customMusicElement) {
      this.customMusicElement.volume = musicVol;
    }
  }

  applySettings(next: GameSettings) {
    const prevMusic = this.settings.soundStudio.backgroundMusic;
    this.settings = next;
    this.syncMasterGains();

    const nextMusic = next.soundStudio.backgroundMusic;
    const musicConfigChanged =
      prevMusic?.preset !== nextMusic?.preset ||
      prevMusic?.customFileName !== nextMusic?.customFileName;

    if (this.getEffectiveMusicVolume() <= 0.001) {
      this.stopMusicPlayback();
    } else if (musicConfigChanged) {
      this.refreshMusicSource();
    } else if (this.currentTrack && !this.isMusicPlaying()) {
      this.startMusicPlayback(this.currentTrack);
    }
  }

  private isMusicPlaying(): boolean {
    if (
      this.customMusicElement &&
      !this.customMusicElement.paused &&
      !this.customMusicElement.ended
    ) {
      return true;
    }
    return this.musicInterval !== null;
  }

  private refreshMusicSource() {
    if (!this.currentTrack) return;
    this.stopMusicPlayback();
    if (this.getEffectiveMusicVolume() > 0.001) {
      this.startMusicPlayback(this.currentTrack);
    }
  }

  async importCustomAudio(
    category: SoundCategoryId,
    file: File
  ): Promise<{ fileName: string }> {
    const ext = file.name.split('.').pop()?.toLowerCase() ?? '';
    const isValid =
      ['mp3', 'wav', 'ogg'].includes(ext) ||
      file.type.includes('mpeg') ||
      file.type.includes('wav') ||
      file.type.includes('ogg');

    if (!isValid) {
      throw new Error('Unsupported format. Please select an MP3, WAV, or OGG file.');
    }

    const record = await saveCustomAudioFile(category, file);
    if (category === 'backgroundMusic') {
      this.setCustomMusicBlob(record.data, record.mimeType);
    } else {
      this.customRawBytes.set(category, record.data);
      this.customBuffers.delete(category);
      const ctx = this.ensureContext();
      if (ctx) {
        const decoded = await ctx.decodeAudioData(record.data.slice(0));
        this.customBuffers.set(category, decoded);
      }
    }
    return { fileName: record.fileName };
  }

  async clearCustomAudio(category: SoundCategoryId): Promise<void> {
    this.customBuffers.delete(category);
    this.customRawBytes.delete(category);
    if (category === 'backgroundMusic') {
      if (this.customMusicElement) {
        this.customMusicElement.pause();
        this.customMusicElement = null;
      }
      if (this.customMusicUrl) {
        URL.revokeObjectURL(this.customMusicUrl);
        this.customMusicUrl = null;
      }
    }
    await deleteCustomAudioFile(category);
  }

  hasValidCustomAudio(category: SoundCategoryId): boolean {
    if (category === 'backgroundMusic') {
      return this.customMusicUrl !== null;
    }
    return this.customBuffers.has(category) || this.customRawBytes.has(category);
  }

  private async ensureDecodedCustomSfx(
    category: SoundCategoryId
  ): Promise<AudioBuffer | null> {
    const existing = this.customBuffers.get(category);
    if (existing) return existing;
    const raw = this.customRawBytes.get(category);
    const ctx = this.ensureContext();
    if (!raw || !ctx) return null;
    try {
      const decoded = await ctx.decodeAudioData(raw.slice(0));
      this.customBuffers.set(category, decoded);
      return decoded;
    } catch {
      return null;
    }
  }

  private canPlaySfx(key: SfxKey, stopPrevious: boolean): boolean {
    const category = SFX_TO_CATEGORY[key];
    if (this.getEffectiveSfxCategoryVolume(category) <= 0.001) return false;

    const now = performance.now();
    const last = this.lastPlayedAt[key] ?? 0;
    if (now - last < COOLDOWN_MS[key]) return false;
    this.lastPlayedAt[key] = now;

    if (stopPrevious) {
      this.stopSfxKey(key);
    }
    return true;
  }

  private stopSfxKey(key: SfxKey) {
    const prev = this.activeNodes.get(key);
    if (!prev) return;
    prev.forEach((node) => {
      try {
        node.stop();
        node.disconnect();
      } catch {
        // Ignore already stopped nodes
      }
    });
    this.activeNodes.delete(key);
  }

  private playCustomBuffer(
    key: SfxKey,
    buffer: AudioBuffer,
    categoryGain: number
  ) {
    const ctx = this.ensureContext();
    if (!ctx || !this.sfxMasterGain) return;

    const src = ctx.createBufferSource();
    const gain = ctx.createGain();
    src.buffer = buffer;
    gain.gain.value = categoryGain;

    src.connect(gain);
    gain.connect(this.sfxMasterGain);

    const bucket = this.activeNodes.get(key) ?? [];
    bucket.push(src);
    this.activeNodes.set(key, bucket);

    src.onended = () => {
      const list = this.activeNodes.get(key);
      if (list) {
        const filtered = list.filter((n) => n !== src);
        if (filtered.length === 0) this.activeNodes.delete(key);
        else this.activeNodes.set(key, filtered);
      }
    };
    src.start(ctx.currentTime);
  }

  private scheduleTone(
    key: SfxKey,
    freq: number,
    duration: number,
    type: OscillatorType = 'sine',
    peak = 0.14,
    delay = 0,
    endFreq?: number,
    categoryGain = 1
  ) {
    const ctx = this.ensureContext();
    if (!ctx || !this.sfxMasterGain) return;

    const start = ctx.currentTime + delay;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();

    osc.type = type;
    osc.frequency.setValueAtTime(freq, start);
    if (endFreq !== undefined) {
      osc.frequency.exponentialRampToValueAtTime(endFreq, start + duration);
    }

    const scaledPeak = Math.max(0.0002, peak * categoryGain);
    gain.gain.setValueAtTime(0.0001, start);
    gain.gain.exponentialRampToValueAtTime(scaledPeak, start + 0.012);
    gain.gain.exponentialRampToValueAtTime(0.0001, start + duration);

    osc.connect(gain);
    gain.connect(this.sfxMasterGain);

    const bucket = this.activeNodes.get(key) ?? [];
    bucket.push(osc);
    this.activeNodes.set(key, bucket);

    osc.onended = () => {
      const list = this.activeNodes.get(key);
      if (list) {
        const filtered = list.filter((item) => item !== osc);
        if (filtered.length === 0) this.activeNodes.delete(key);
        else this.activeNodes.set(key, filtered);
      }
    };

    osc.start(start);
    osc.stop(start + duration + 0.02);
  }

  private playSfxByCategory(
    key: SfxKey,
    stopPrevious: boolean,
    forcePreview = false
  ) {
    const category = SFX_TO_CATEGORY[key];
    if (!forcePreview && !this.canPlaySfx(key, stopPrevious)) return;
    if (forcePreview) this.stopSfxKey(key);

    const catCfg = category ? this.settings.soundStudio[category] : undefined;
    const catVol = forcePreview
      ? Math.max(0.5, catCfg?.volume ?? 1)
      : (catCfg?.volume ?? 1);
    const preset: SoundLibraryPreset = catCfg?.preset ?? 'classic';

    if (category && preset === 'custom') {
      const readyBuf = this.customBuffers.get(category);
      if (readyBuf) {
        this.playCustomBuffer(key, readyBuf, catVol);
        return;
      }
      if (this.customRawBytes.has(category)) {
        this.ensureDecodedCustomSfx(category).then((decoded) => {
          if (decoded) {
            this.playCustomBuffer(key, decoded, catVol);
          } else {
            this.playBuiltInSynth(key, 'classic', catVol);
          }
        });
        return;
      }
    }

    const effectivePreset = preset === 'custom' ? 'classic' : preset;
    this.playBuiltInSynth(key, effectivePreset, catVol);
  }

  private playBuiltInSynth(
    key: SfxKey,
    preset: Exclude<SoundLibraryPreset, 'custom'>,
    catVol: number
  ) {
    switch (key) {
      case 'diceRoll': {
        const base = preset === 'modern' ? 380 : preset === 'premium' ? 190 : 220;
        const oscType: OscillatorType = preset === 'modern' ? 'sine' : 'triangle';
        [0, 0.065, 0.13, 0.195].forEach((delay, idx) => {
          this.scheduleTone(
            key,
            base + idx * (preset === 'modern' ? 65 : 35),
            0.055,
            oscType,
            0.13,
            delay,
            undefined,
            catVol
          );
        });
        break;
      }
      case 'diceResult': {
        if (preset === 'modern') {
          this.scheduleTone(key, 880, 0.15, 'sine', 0.13, 0, 1046.5, catVol);
        } else if (preset === 'premium') {
          this.scheduleTone(key, 587.33, 0.22, 'sine', 0.12, 0, undefined, catVol);
          this.scheduleTone(key, 880, 0.22, 'sine', 0.1, 0.03, undefined, catVol);
        } else {
          this.scheduleTone(key, 660, 0.14, 'sine', 0.14, 0, undefined, catVol);
          this.scheduleTone(key, 990, 0.12, 'sine', 0.08, 0.02, undefined, catVol);
        }
        break;
      }
      case 'buttonClick': {
        if (preset === 'modern') {
          this.scheduleTone(key, 760, 0.05, 'sine', 0.1, 0, 480, catVol);
        } else if (preset === 'premium') {
          this.scheduleTone(key, 440, 0.07, 'triangle', 0.1, 0, 660, catVol);
        } else {
          this.scheduleTone(key, 520, 0.055, 'triangle', 0.1, 0, 340, catVol);
        }
        break;
      }
      case 'tokenMove': {
        if (preset === 'modern') {
          this.scheduleTone(key, 620, 0.075, 'sine', 0.12, 0, 780, catVol);
        } else if (preset === 'premium') {
          this.scheduleTone(key, 392, 0.09, 'triangle', 0.13, 0, 523.25, catVol);
        } else {
          this.scheduleTone(key, 460, 0.08, 'sine', 0.13, 0, 560, catVol);
        }
        break;
      }
      case 'tokenEnter': {
        this.scheduleTone(key, 392, 0.1, 'triangle', 0.14, 0, undefined, catVol);
        this.scheduleTone(key, 587.33, 0.16, 'triangle', 0.15, 0.075, undefined, catVol);
        break;
      }
      case 'tokenCapture': {
        if (preset === 'modern') {
          this.scheduleTone(key, 420, 0.2, 'sawtooth', 0.12, 0, 110, catVol);
        } else if (preset === 'premium') {
          this.scheduleTone(key, 310, 0.28, 'triangle', 0.16, 0, 75, catVol);
          this.scheduleTone(key, 155, 0.22, 'sine', 0.12, 0.04, 65, catVol);
        } else {
          this.scheduleTone(key, 260, 0.24, 'sawtooth', 0.14, 0, 85, catVol);
          this.scheduleTone(key, 140, 0.2, 'triangle', 0.16, 0.04, 70, catVol);
        }
        break;
      }
      case 'safeZone': {
        if (preset === 'modern') {
          this.scheduleTone(key, 659.25, 0.22, 'sine', 0.12, 0, undefined, catVol);
          this.scheduleTone(key, 987.77, 0.24, 'sine', 0.1, 0.04, undefined, catVol);
        } else if (preset === 'premium') {
          this.scheduleTone(key, 523.25, 0.26, 'sine', 0.11, 0, undefined, catVol);
          this.scheduleTone(key, 659.25, 0.26, 'sine', 0.1, 0.04, undefined, catVol);
          this.scheduleTone(key, 1046.5, 0.28, 'sine', 0.08, 0.08, undefined, catVol);
        } else {
          this.scheduleTone(key, 523.25, 0.22, 'sine', 0.12, 0, undefined, catVol);
          this.scheduleTone(key, 783.99, 0.25, 'sine', 0.11, 0.04, undefined, catVol);
        }
        break;
      }
      case 'stationEntry': {
        if (preset === 'modern') {
          this.scheduleTone(key, 740, 0.11, 'sine', 0.13, 0, undefined, catVol);
          this.scheduleTone(key, 1108.73, 0.18, 'sine', 0.12, 0.075, undefined, catVol);
        } else if (preset === 'premium') {
          this.scheduleTone(key, 587.33, 0.14, 'triangle', 0.13, 0, undefined, catVol);
          this.scheduleTone(key, 880, 0.18, 'sine', 0.12, 0.07, undefined, catVol);
          this.scheduleTone(key, 1174.66, 0.22, 'sine', 0.1, 0.14, undefined, catVol);
        } else {
          this.scheduleTone(key, 622.25, 0.11, 'triangle', 0.13, 0, undefined, catVol);
          this.scheduleTone(key, 932.33, 0.19, 'triangle', 0.12, 0.085, undefined, catVol);
        }
        break;
      }
      case 'tokenFinish': {
        this.stopSfxKey('tokenMove');
        const chimeNotes =
          preset === 'modern'
            ? [783.99, 1046.5, 1318.51]
            : preset === 'premium'
              ? [587.33, 783.99, 987.77, 1479.98]
              : [659.25, 880.0, 1174.66, 1760.0];
        chimeNotes.forEach((f, idx) => {
          this.scheduleTone(
            key,
            f,
            idx === chimeNotes.length - 1 ? 0.34 : 0.14,
            preset === 'modern' ? 'sine' : 'triangle',
            idx === chimeNotes.length - 1 ? 0.14 : 0.12,
            idx * 0.065,
            undefined,
            catVol
          );
        });
        break;
      }
      case 'humanPlayerComplete': {
        this.stopSfxKey('tokenMove');
        this.stopSfxKey('turnNotify');
        // Distinct rising celebratory flourish (richer than single tokenFinish, separate from full winCelebration)
        const flourishNotes =
          preset === 'modern'
            ? [523.25, 659.25, 783.99, 1046.5, 1318.51]
            : preset === 'premium'
              ? [440.0, 554.37, 659.25, 880.0, 1108.73]
              : [493.88, 622.25, 739.99, 987.77, 1244.51];
        flourishNotes.forEach((f, idx) => {
          this.scheduleTone(
            key,
            f,
            idx === flourishNotes.length - 1 ? 0.42 : 0.16,
            preset === 'modern' ? 'sine' : 'triangle',
            idx === flourishNotes.length - 1 ? 0.16 : 0.13,
            idx * 0.08,
            undefined,
            catVol
          );
        });
        const topDelay = (flourishNotes.length - 1) * 0.08;
        this.scheduleTone(key, flourishNotes[0], 0.38, 'sine', 0.09, topDelay, undefined, catVol);
        this.scheduleTone(key, flourishNotes[2], 0.38, 'sine', 0.08, topDelay, undefined, catVol);
        break;
      }
      case 'turnNotify': {
        if (preset === 'modern') {
          this.scheduleTone(key, 587.33, 0.1, 'sine', 0.1, 0, undefined, catVol);
          this.scheduleTone(key, 880, 0.14, 'sine', 0.1, 0.07, undefined, catVol);
        } else if (preset === 'premium') {
          this.scheduleTone(key, 440, 0.14, 'triangle', 0.11, 0, undefined, catVol);
          this.scheduleTone(key, 659.25, 0.18, 'triangle', 0.11, 0.08, undefined, catVol);
        } else {
          this.scheduleTone(key, 493.88, 0.1, 'sine', 0.1, 0, undefined, catVol);
          this.scheduleTone(key, 659.25, 0.14, 'sine', 0.11, 0.07, undefined, catVol);
        }
        break;
      }
      case 'winCelebration': {
        this.stopSfxKey('diceRoll');
        this.stopSfxKey('tokenMove');
        this.stopSfxKey('turnNotify');
        const notes =
          preset === 'modern'
            ? [587.33, 739.99, 880, 1174.66, 1479.98]
            : preset === 'premium'
              ? [523.25, 659.25, 783.99, 1046.5, 1318.5, 1567.98]
              : [523.25, 659.25, 783.99, 1046.5, 1318.5];
        notes.forEach((f, idx) => {
          this.scheduleTone(
            key,
            f,
            idx === notes.length - 1 ? 0.56 : 0.2,
            'triangle',
            0.16,
            idx * 0.105,
            undefined,
            catVol
          );
        });
        // Warm resolving victory chord beneath final note
        const finalDelay = (notes.length - 1) * 0.105;
        this.scheduleTone(key, 523.25, 0.52, 'sine', 0.09, finalDelay, undefined, catVol);
        this.scheduleTone(key, 659.25, 0.52, 'sine', 0.08, finalDelay, undefined, catVol);
        break;
      }
      case 'loseGame': {
        this.stopSfxKey('diceRoll');
        this.stopSfxKey('tokenMove');
        this.stopSfxKey('turnNotify');
        [392.0, 349.23, 311.13, 261.63].forEach((f, idx) => {
          this.scheduleTone(
            key,
            f,
            idx === 3 ? 0.36 : 0.18,
            'triangle',
            0.14,
            idx * 0.15,
            undefined,
            catVol
          );
        });
        break;
      }
    }
  }

  diceRoll() {
    this.playSfxByCategory('diceRoll', true);
  }
  diceResult() {
    this.playSfxByCategory('diceResult', true);
  }
  buttonClick() {
    this.playSfxByCategory('buttonClick', true);
  }
  tokenMove() {
    this.playSfxByCategory('tokenMove', false);
  }
  tokenEnter() {
    this.playSfxByCategory('tokenEnter', true);
  }
  tokenCapture() {
    this.playSfxByCategory('tokenCapture', true);
  }
  safeZone() {
    this.playSfxByCategory('safeZone', true);
  }
  stationEntry() {
    this.playSfxByCategory('stationEntry', true);
  }
  tokenFinish() {
    this.playSfxByCategory('tokenFinish', true);
  }
  humanPlayerComplete() {
    this.playSfxByCategory('humanPlayerComplete', true);
  }
  turnNotify() {
    this.playSfxByCategory('turnNotify', true);
  }
  winCelebration() {
    this.playSfxByCategory('winCelebration', true);
  }
  loseGame() {
    this.playSfxByCategory('loseGame', true);
  }

  previewCategory(category: SoundCategoryId) {
    this.unlockFromGesture();
    this.stopPreview();

    if (category === 'backgroundMusic') {
      const musicCfg = this.settings.soundStudio.backgroundMusic;
      const previewVol = Math.max(
        0.4,
        this.settings.masterVolume *
          this.settings.musicVolume *
          (musicCfg?.volume ?? 1)
      );

      if (musicCfg?.preset === 'custom' && this.customMusicUrl) {
        const audio = new Audio(this.customMusicUrl);
        audio.volume = previewVol;
        audio.play().catch(() => {});
        this.previewMusicElement = audio;
        window.setTimeout(() => {
          if (this.previewMusicElement === audio) {
            this.stopPreview();
          }
        }, 5000);
        return;
      }

      const ctx = this.ensureContext();
      if (!ctx || !this.musicMasterGain) return;
      const preset = musicCfg?.preset === 'custom' ? 'classic' : (musicCfg?.preset ?? 'classic');
      const chord =
        preset === 'modern'
          ? [329.63, 392.0, 493.88]
          : preset === 'premium'
            ? [220.0, 277.18, 329.63, 415.3]
            : [261.63, 329.63, 392.0];
      const now = ctx.currentTime;
      chord.forEach((f) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = preset === 'modern' ? 'triangle' : 'sine';
        osc.frequency.setValueAtTime(f, now);
        gain.gain.setValueAtTime(0.0001, now);
        gain.gain.linearRampToValueAtTime(0.11 * previewVol, now + 0.2);
        gain.gain.exponentialRampToValueAtTime(0.0001, now + 1.6);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(now);
        osc.stop(now + 1.65);
      });
      return;
    }

    const sfxEntry = Object.entries(SFX_TO_CATEGORY).find(
      ([, cat]) => cat === category
    );
    if (!sfxEntry) return;
    this.playSfxByCategory(sfxEntry[0] as SfxKey, true, true);
  }

  stopPreview() {
    if (this.previewMusicElement) {
      this.previewMusicElement.pause();
      this.previewMusicElement = null;
    }
  }

  setMusicTrack(track: MusicTrack) {
    if (this.currentTrack === track && this.isMusicPlaying()) return;
    this.currentTrack = track;
    this.stopMusicPlayback();
    if (track && this.getEffectiveMusicVolume() > 0.001) {
      this.startMusicPlayback(track);
    }
  }

  private startMusicPlayback(track: Exclude<MusicTrack, null>) {
    if (typeof window === 'undefined') return;
    this.stopMusicPlayback();

    const musicCfg = this.settings.soundStudio.backgroundMusic;
    const effectiveVol = this.getEffectiveMusicVolume();
    if (effectiveVol <= 0.001) return;

    if (musicCfg?.preset === 'custom' && this.customMusicUrl) {
      const audio = new Audio(this.customMusicUrl);
      audio.loop = true;
      audio.volume = effectiveVol;
      audio.play().catch(() => {});
      this.customMusicElement = audio;
      return;
    }

    const preset = musicCfg?.preset === 'custom' ? 'classic' : (musicCfg?.preset ?? 'classic');
    this.musicStep = 0;

    const menuChords =
      preset === 'modern'
        ? [
            [329.63, 392.0, 493.88],
            [293.66, 369.99, 440.0],
          ]
        : preset === 'premium'
          ? [
              [220.0, 277.18, 329.63],
              [196.0, 246.94, 293.66],
            ]
          : [
              [261.63, 329.63, 392.0],
              [220.0, 261.63, 329.63],
              [174.61, 220.0, 261.63],
              [196.0, 246.94, 293.66],
            ];

    const gameplayNotes =
      preset === 'modern'
        ? [246.94, 293.66, 329.63, 293.66, 220.0, 261.63, 329.63, 261.63]
        : preset === 'premium'
          ? [174.61, 220.0, 261.63, 220.0, 196.0, 246.94, 293.66, 246.94]
          : [196.0, 246.94, 293.66, 246.94, 220.0, 261.63, 329.63, 261.63];

    const playBeat = () => {
      if (this.getEffectiveMusicVolume() <= 0.001 || document.hidden) return;
      const ctx = this.ctx;
      if (!ctx || !this.musicMasterGain || ctx.state !== 'running') return;

      const now = ctx.currentTime;
      if (track === 'MENU') {
        const chord = menuChords[this.musicStep % menuChords.length];
        chord.forEach((freq) => {
          const osc = ctx.createOscillator();
          const gain = ctx.createGain();
          osc.type = preset === 'modern' ? 'triangle' : 'sine';
          osc.frequency.setValueAtTime(freq, now);
          gain.gain.setValueAtTime(0.0001, now);
          gain.gain.linearRampToValueAtTime(0.08, now + 0.35);
          gain.gain.exponentialRampToValueAtTime(0.0001, now + 1.45);
          osc.connect(gain);
          gain.connect(this.musicMasterGain!);
          osc.start(now);
          osc.stop(now + 1.5);
        });
      } else {
        const freq = gameplayNotes[this.musicStep % gameplayNotes.length];
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = preset === 'premium' ? 'sine' : 'triangle';
        osc.frequency.setValueAtTime(freq, now);
        gain.gain.setValueAtTime(0.0001, now);
        gain.gain.linearRampToValueAtTime(0.065, now + 0.04);
        gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.52);
        osc.connect(gain);
        gain.connect(this.musicMasterGain!);
        osc.start(now);
        osc.stop(now + 0.56);
      }
      this.musicStep += 1;
    };

    const intervalMs = track === 'MENU' ? 1500 : 600;
    this.musicInterval = window.setInterval(playBeat, intervalMs);
  }

  private stopMusicPlayback() {
    if (this.customMusicElement) {
      this.customMusicElement.pause();
      this.customMusicElement = null;
    }
    if (this.musicInterval !== null) {
      window.clearInterval(this.musicInterval);
      this.musicInterval = null;
    }
  }

  unlockFromGesture() {
    this.ensureContext();
    if (this.currentTrack && this.getEffectiveMusicVolume() > 0.001 && !this.isMusicPlaying()) {
      this.startMusicPlayback(this.currentTrack);
    }
  }

  release() {
    this.stopPreview();
    this.stopMusicPlayback();
    this.activeNodes.forEach((_, key) => this.stopSfxKey(key));
    if (this.customMusicUrl) {
      URL.revokeObjectURL(this.customMusicUrl);
      this.customMusicUrl = null;
    }
    if (this.ctx) {
      this.ctx.close().catch(() => {});
      this.ctx = null;
    }
  }
}

export const soundFx = new WebSoundManager();
