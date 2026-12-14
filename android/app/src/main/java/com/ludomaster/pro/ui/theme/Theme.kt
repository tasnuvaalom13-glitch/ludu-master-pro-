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
    val TabletopDark = Color(0xFF081226)
    val RoyalBlueTop = Color(0xFF2B5299)
    val CardSurface = Color(0xFF122347)
    val CardElevated = Color(0xFF1C3566)
    val BoardIvory = Color(0xFFFFFFFF)
    val BoardBorder = Color(0xFFD9A94A)
    val EmeraldPrimary = Color(0xFF14B877)
    val SkyAccent = Color(0xFF2178E6)
    val GoldAccent = Color(0xFFF4C45E)
    val SoftGold = Color(0xFFD9A94A)
    val VioletAccent = Color(0xFF8B5CF6)
    val RoseAccent = Color(0xFFE52D3C)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFFCBD5E1)

    val Red = Color(0xFFE52D3C)
    val RedLight = Color(0xFFFF8590)
    val RedDark = Color(0xFF96111D)
    val RedOutline = Color(0xFF590810)

    val Green = Color(0xFF14B877)
    val GreenLight = Color(0xFF7BF2B7)
    val GreenDark = Color(0xFF096844)
    val GreenOutline = Color(0xFF043D28)

    val Yellow = Color(0xFFF2C230)
    val YellowLight = Color(0xFFFFF199)
    val YellowDark = Color(0xFFAD7806)
    val YellowOutline = Color(0xFF634204)

    val Blue = Color(0xFF2178E6)
    val BlueLight = Color(0xFF85CAFF)
    val BlueDark = Color(0xFF104596)
    val BlueOutline = Color(0xFF092758)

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
