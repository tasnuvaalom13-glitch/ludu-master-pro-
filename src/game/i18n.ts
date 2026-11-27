import type { AppLanguage } from './types';

export const LANGUAGE_LABELS: Record<AppLanguage, string> = {
  EN: 'English',
  HI: 'हिन्दी (Hindi)',
  ES: 'Español',
  BN: 'বাংলা (Bengali)',
};

export interface UiStrings {
  vsComputer: string;
  duoMode: string;
  localMultiplayer: string;
  teamMode: string;
  tournament: string;
  lucky7: string;
  settings: string;
  profile: string;
  resumeMatch: string;
  howToPlay: string;
  about: string;
  coins: string;
  level: string;
  luckyDice: string;
  smartMove: string;
  tapDieToRoll: string;
  tapTokenToMove: string;
  computerThinking: string;
  rollingDice: string;
  recommended: string;
  sixChance: string;
}

const STRINGS: Record<AppLanguage, UiStrings> = {
  EN: {
    vsComputer: 'VS COMPUTER',
    duoMode: 'DUO MODE (2 PLAYERS)',
    localMultiplayer: 'LOCAL MULTIPLAYER (3–4 PLAYERS)',
    teamMode: '2 VS 2 TEAM MODE',
    tournament: 'TOURNAMENT (OFFLINE)',
    lucky7: 'LUCKY 7 (OFFLINE)',
    settings: 'SETTINGS',
    profile: 'PROFILE',
    resumeMatch: 'Resume Match',
    howToPlay: 'How to Play',
    about: 'About',
    coins: 'Coins',
    level: 'Level',
    luckyDice: 'Lucky Dice',
    smartMove: 'Smart Move',
    tapDieToRoll: 'Tap your corner die or press Space to roll',
    tapTokenToMove: 'Tap a glowing 2D token to move',
    computerThinking: 'Computer thinking...',
    rollingDice: 'Rolling die...',
    recommended: 'Recommended',
    sixChance: '6 Chance',
  },
  HI: {
    vsComputer: 'कंप्यूटर के विरुद्ध',
    duoMode: 'डुओ मोड (2 खिलाड़ी)',
    localMultiplayer: 'लोकल मल्टीप्लेयर (3–4)',
    teamMode: '2 बनाम 2 टीम मोड',
    tournament: 'टूर्नामेंट (ऑफ़लाइन)',
    lucky7: 'लकी 7 (ऑफ़लाइन)',
    settings: 'सेटिंग्स',
    profile: 'प्रोफ़ाइल',
    resumeMatch: 'मैच जारी रखें',
    howToPlay: 'कैसे खेलें',
    about: 'जानकारी',
    coins: 'सिक्के',
    level: 'स्तर',
    luckyDice: 'लकी डाइस',
    smartMove: 'स्मार्ट मूव',
    tapDieToRoll: 'पासा फेंकने के लिए अपने पासे पर टैप करें',
    tapTokenToMove: 'चलने के लिए चमकती गोटी पर टैप करें',
    computerThinking: 'कंप्यूटर सोच रहा है...',
    rollingDice: 'पासा घूम रहा है...',
    recommended: 'सुझावित',
    sixChance: '6 आने की संभावना',
  },
  ES: {
    vsComputer: 'VS COMPUTADORA',
    duoMode: 'MODO DÚO (2 JUGADORES)',
    localMultiplayer: 'MULTIJUGADOR LOCAL (3–4)',
    teamMode: 'MODO EQUIPO 2 VS 2',
    tournament: 'TORNEO (SIN CONEXIÓN)',
    lucky7: 'LUCKY 7 (SIN CONEXIÓN)',
    settings: 'AJUSTES',
    profile: 'PERFIL',
    resumeMatch: 'Reanudar Partida',
    howToPlay: 'Cómo Jugar',
    about: 'Acerca de',
    coins: 'Monedas',
    level: 'Nivel',
    luckyDice: 'Dado Suerte',
    smartMove: 'Jugada Smart',
    tapDieToRoll: 'Toca tu dado o pulsa Espacio',
    tapTokenToMove: 'Toca una ficha iluminada para mover',
    computerThinking: 'La CPU está pensando...',
    rollingDice: 'Lanzando dado...',
    recommended: 'Recomendado',
    sixChance: 'Prob. de 6',
  },
  BN: {
    vsComputer: 'কম্পিউটারের সাথে',
    duoMode: 'ডুয়ো মোড (২ জন)',
    localMultiplayer: 'লোকাল মাল্টিপ্লেয়ার (৩–৪)',
    teamMode: '২ বনাম ২ টিম মোড',
    tournament: 'টুর্নামেন্ট (অফলাইন)',
    lucky7: 'লাকি ৭ (অফলাইন)',
    settings: 'সেটিংস',
    profile: 'প্রোফাইল',
    resumeMatch: 'খেলা চালিয়ে যান',
    howToPlay: 'খেলার নিয়ম',
    about: 'সম্পর্কে',
    coins: 'কয়েন',
    level: 'লেভেল',
    luckyDice: 'লাকি ডাইস',
    smartMove: 'স্মার্ট মুভ',
    tapDieToRoll: 'চাল দিতে আপনার ছক্কায় ট্যাপ করুন',
    tapTokenToMove: 'উজ্জ্বল গুটিতে ট্যাপ করুন',
    computerThinking: 'কম্পিউটার ভাবছে...',
    rollingDice: 'ছক্কা ঘুরছে...',
    recommended: 'সেরা চাল',
    sixChance: '৬ পাওয়ার সম্ভাবনা',
  },
};

export function getUiStrings(lang: AppLanguage): UiStrings {
  return STRINGS[lang] ?? STRINGS.EN;
}
