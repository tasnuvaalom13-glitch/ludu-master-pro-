package com.ludomaster.pro.domain

enum class PlayerColor(val displayName: String, val startOffset: Int) {
    RED("Crimson", 0),
    GREEN("Emerald", 13),
    YELLOW("Royal Gold", 26),
    BLUE("Sapphire", 39)
}

enum class GameMode {
    VS_COMPUTER,
    DUO_AI,
    DUO_LOCAL,
    LOCAL_MULTIPLAYER,
    TEAM_2V2,
    TOURNAMENT,
    LUCKY_7,
    PASS_AND_PLAY
}

enum class TeamControlMode {
    UNLOCK_PARTNER,
    FULL_CONTROL
}

enum class DiceMode {
    STANDARD_RANDOM,
    LUCKY_DICE
}

enum class AiDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

enum class GraphicsQuality(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High")
}

enum class AppLanguage(val label: String) {
    EN("English"),
    HI("हिन्दी (Hindi)"),
    ES("Español"),
    BN("বাংলা (Bengali)")
}

enum class TurnPhase {
    WAITING_ROLL,
    WAITING_MOVE,
    GAME_OVER
}

enum class SoundCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val isMusic: Boolean = false
) {
    DICE_ROLL("dice_roll", "Dice Roll Sound", "Tumbling dice sound before result"),
    DICE_RESULT("dice_result", "Dice Result Sound", "Chime when the die lands"),
    BUTTON_CLICK("button_click", "Button Click Sound", "Menu and control feedback"),
    TOKEN_MOVE("token_move", "Token Movement Sound", "Step hops along the track"),
    TOKEN_CAPTURE("token_capture", "Token Capture Sound", "Knockout impact on capture"),
    SAFE_ZONE("safe_zone", "Safe Zone Sound", "Arrival on Star or Start safe square"),
    STATION_ENTRY("station_entry", "Station Entry Sound", "Alert when entering an opponent's station zone"),
    TURN_NOTIFY("turn_notify", "Player Turn Sound", "Chime when a new turn starts"),
    HUMAN_COMPLETE("human_complete", "Player Finish Sound", "Celebration when a human player finishes all 4 tokens"),
    VICTORY("victory", "Victory Sound", "Match winner celebration"),
    BACKGROUND_MUSIC("background_music", "Background Music", "Menu & gameplay soundtrack", isMusic = true)
}

enum class BuiltInSoundPreset(val label: String, val suffix: String) {
    CLASSIC("Classic", ""),
    MODERN("Modern", "_modern"),
    PREMIUM("Premium", "_premium"),
    CUSTOM("Custom", "_custom")
}

data class CategorySoundConfig(
    val preset: BuiltInSoundPreset = BuiltInSoundPreset.CLASSIC,
    val customFilePath: String? = null,
    val customFileName: String? = null,
    val volume: Float = 1.0f,
    val muted: Boolean = false
)

data class TokenState(
    val id: String,
    val color: PlayerColor,
    val slotIndex: Int,
    /**
     * -1 = Home Yard
     * 0..50 = Outer 52-cell track (relative to player's Start Square)
     * 51..55 = Colored Home Column
     * 56 = Center Crown Home
     */
    val progress: Int = -1
)

data class PlayerConfig(
    val color: PlayerColor,
    val name: String,
    val isComputer: Boolean,
    val avatarId: Int = 0,
    val customAvatarPath: String? = null,
    val playerId: String = "player_${color.name.lowercase()}"
)

data class PlayerStats(
    val captures: Int = 0,
    val sixesRolled: Int = 0,
    val tokensHome: Int = 0,
    val finishOrder: Int? = null
)

data class UserProfile(
    val name: String = "Player 1",
    val avatarId: Int = 0,
    val coins: Int = 500,
    val xp: Int = 120,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val tournamentsWon: Int = 0,
    val totalCaptures: Int = 0,
    val customAvatarPath: String? = null
) {
    val level: Int get() = 1 + (xp.coerceAtLeast(0) / 250)
    val levelProgress: Float get() = ((xp.coerceAtLeast(0) % 250) / 250f)
}

data class TournamentParticipant(
    val name: String,
    val isComputer: Boolean,
    val avatarId: Int,
    val customAvatarPath: String? = null,
    val playerId: String = "participant"
)

data class TournamentMatchInfo(
    val matchId: String,
    val stage: String, // SEMI_1, SEMI_2, FINAL
    val playerA: TournamentParticipant,
    val playerB: TournamentParticipant,
    val winnerName: String? = null,
    val winnerSide: String? = null // "A" or "B" to stay immune to duplicate names
)

data class TournamentBracket(
    val id: String,
    val difficulty: AiDifficulty,
    val semi1: TournamentMatchInfo,
    val semi2: TournamentMatchInfo,
    val finalMatch: TournamentMatchInfo? = null,
    val championName: String? = null,
    val championSide: String? = null,
    val rewardClaimed: Boolean = false
)

data class GameSettings(
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val masterVolume: Float = 1.0f,
    val masterMuted: Boolean = false,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.55f,
    val soundStudio: Map<SoundCategory, CategorySoundConfig> =
        SoundCategory.entries.associateWith { CategorySoundConfig() },
    val studioLightSurface: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val threeSixesForfeit: Boolean = true,
    val autoMoveSingleOption: Boolean = false,
    val fastAi: Boolean = false,
    val progressiveLuckyDice: Boolean = true,
    val showDiceProbability: Boolean = true,
    val smartMoveAssistant: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val animationsEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.EN
)

data class GameState(
    val matchId: String,
    val mode: GameMode,
    val difficulty: AiDifficulty,
    val players: List<PlayerConfig>,
    val tokens: Map<PlayerColor, List<TokenState>>,
    val stats: Map<PlayerColor, PlayerStats>,
    val missCounters: Map<PlayerColor, Int> = PlayerColor.entries.associateWith { 0 },
    val recommendedTokenId: String? = null,
    val lucky7Meter: Map<PlayerColor, Int> = PlayerColor.entries.associateWith { 0 },
    val lucky7BonusCoinsEarned: Int = 0,
    val tournamentStage: String? = null,
    val teamControlMode: TeamControlMode? = null,
    val diceMode: DiceMode? = null,
    val winningTeam: Int? = null,
    val currentTurnIndex: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.WAITING_ROLL,
    val diceValue: Int? = null,
    val consecutiveSixes: Int = 0,
    val validTokenIds: List<String> = emptyList(),
    val turnCount: Int = 1,
    val lastEventMessage: String = "",
    val winnerColor: PlayerColor? = null,
    val finishedOrder: List<PlayerColor> = emptyList(),
    val humanFinishedOrder: List<PlayerColor> = emptyList(),
    val tokenStationZones: Map<String, PlayerColor?> = emptyMap(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class HumanCompletionEvent(
    val color: PlayerColor,
    val rank: Int,
    val name: String,
    val avatarId: Int = 0,
    val customAvatarPath: String? = null
)

data class MoveOutcome(
    val nextState: GameState,
    val deployed: Boolean,
    val capturedTokenId: String?,
    val landedOnSafeSquare: Boolean,
    val reachedHome: Boolean,
    val extraTurn: Boolean,
    val matchFinished: Boolean,
    val lucky7Triggered: Boolean,
    val enteredOpponentStationZone: PlayerColor? = null,
    val humanPlayerJustFinished: HumanCompletionEvent? = null
)

data class PlayerRanking(
    val player: PlayerConfig,
    val stats: PlayerStats,
    val rank: Int,
    val progressScore: Int,
    val humanFinishRank: Int? = null
)
