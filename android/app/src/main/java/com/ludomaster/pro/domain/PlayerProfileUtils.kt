package com.ludomaster.pro.domain

const val MAX_PLAYER_NAME_LENGTH = 12

data class SeatProfile(
    val color: PlayerColor,
    val playerId: String = "player_${color.name.lowercase()}",
    val name: String = defaultSeatName(color),
    val avatarId: Int = defaultSeatAvatarId(color),
    val customAvatarPath: String? = null,
    val isCustom: Boolean = false
)

fun defaultSeatName(color: PlayerColor): String = when (color) {
    PlayerColor.RED -> "Player 1"
    PlayerColor.GREEN -> "Player 2"
    PlayerColor.YELLOW -> "Player 3"
    PlayerColor.BLUE -> "Player 4"
}

fun defaultSeatAvatarId(color: PlayerColor): Int = when (color) {
    PlayerColor.RED -> 0
    PlayerColor.GREEN -> 2
    PlayerColor.YELLOW -> 4
    PlayerColor.BLUE -> 6
}

/**
 * Trims leading/trailing whitespace, preserves Unicode letters (English, numbers, Bangla, etc.),
 * enforces MAX_PLAYER_NAME_LENGTH (12 chars), and falls back cleanly if blank.
 */
fun sanitizePlayerName(raw: String?, fallback: String = "Player 1"): String {
    val trimmed = raw.orEmpty().trim()
    if (trimmed.isEmpty()) {
        return fallback.trim().take(MAX_PLAYER_NAME_LENGTH).ifEmpty { "Player 1" }
    }
    return trimmed.take(MAX_PLAYER_NAME_LENGTH).trimEnd().ifEmpty {
        fallback.trim().take(MAX_PLAYER_NAME_LENGTH).ifEmpty { "Player 1" }
    }
}

fun limitDraftPlayerName(raw: String): String {
    // Allow natural typing (including spaces between words and Bangla conjuncts/matras) up to 12 chars
    return raw.replace("\n", "").replace("\r", "").take(MAX_PLAYER_NAME_LENGTH)
}

fun isDraftNameBlank(raw: String): Boolean = raw.trim().isEmpty()

fun hasDuplicatePlayerName(
    candidateName: String,
    existingNames: List<String>
): Boolean {
    val normalized = candidateName.trim().lowercase()
    if (normalized.isEmpty()) return false
    return existingNames.any { it.trim().lowercase() == normalized }
}
