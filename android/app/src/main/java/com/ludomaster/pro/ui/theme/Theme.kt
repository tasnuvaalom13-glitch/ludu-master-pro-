package com.ludomaster.pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.PlayerColor

object LudoPalette {
    val TabletopDark = Color(0xFF101C36)
    val RoyalBlueTop = Color(0xFF243F70)
    val CardSurface = Color(0xFF172849)
    val CardElevated = Color(0xFF243F70)
    val BoardIvory = Color(0xFFFFFFFF)
    val BoardBorder = Color(0xFFD9A94A)
    val EmeraldPrimary = Color(0xFF20B981)
    val SkyAccent = Color(0xFF358CEB)
    val GoldAccent = Color(0xFFF4C45E)
    val SoftGold = Color(0xFFD9A94A)
    val VioletAccent = Color(0xFF8B5CF6)
    val RoseAccent = Color(0xFFE74750)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFFCBD5E1)

    val Red = Color(0xFFE74750)
    val RedLight = Color(0xFFF89096)
    val RedDark = Color(0xFFA61D28)
    val RedOutline = Color(0xFF640D14)

    val Green = Color(0xFF20B981)
    val GreenLight = Color(0xFF6EE7B7)
    val GreenDark = Color(0xFF0E7450)
    val GreenOutline = Color(0xFF064E3B)

    val Yellow = Color(0xFFF5C842)
    val YellowLight = Color(0xFFFCE78A)
    val YellowDark = Color(0xFFB8860B)
    val YellowOutline = Color(0xFF713F12)

    val Blue = Color(0xFF358CEB)
    val BlueLight = Color(0xFF93C5FD)
    val BlueDark = Color(0xFF1A56A6)
    val BlueOutline = Color(0xFF172554)

    fun colorFor(playerColor: PlayerColor): Color = when (playerColor) {
        PlayerColor.RED -> Red
        PlayerColor.GREEN -> Green
        PlayerColor.YELLOW -> Yellow
        PlayerColor.BLUE -> Blue
    }

    fun lightColorFor(playerColor: PlayerColor): Color = when (playerColor) {
        PlayerColor.RED -> RedLight
        PlayerColor.GREEN -> GreenLight
        PlayerColor.YELLOW -> YellowLight
        PlayerColor.BLUE -> BlueLight
    }

    fun darkColorFor(playerColor: PlayerColor): Color = when (playerColor) {
        PlayerColor.RED -> RedDark
        PlayerColor.GREEN -> GreenDark
        PlayerColor.YELLOW -> YellowDark
        PlayerColor.BLUE -> BlueDark
    }

    fun outlineColorFor(playerColor: PlayerColor): Color = when (playerColor) {
        PlayerColor.RED -> RedOutline
        PlayerColor.GREEN -> GreenOutline
        PlayerColor.YELLOW -> YellowOutline
        PlayerColor.BLUE -> BlueOutline
    }
}

private val DarkScheme = darkColorScheme(
    primary = LudoPalette.GoldAccent,
    secondary = LudoPalette.SoftGold,
    background = LudoPalette.TabletopDark,
    surface = LudoPalette.CardSurface,
    onPrimary = Color(0xFF101C36),
    onSecondary = Color(0xFF101C36),
    onBackground = LudoPalette.TextPrimary,
    onSurface = LudoPalette.TextPrimary
)

private val LudoTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun LudoMasterProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = LudoTypography,
        content = content
    )
}
