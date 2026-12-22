package com.ludomaster.pro.ui.screens

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.GameSettings
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.HumanCompletionEvent
import com.ludomaster.pro.domain.LudoEngine
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.domain.PlayerStats
import com.ludomaster.pro.domain.TeamControlMode
import com.ludomaster.pro.domain.TurnPhase
import com.ludomaster.pro.ui.board.Ludo2DBoard
import com.ludomaster.pro.ui.theme.LudoPalette
import com.ludomaster.pro.viewmodel.TokenFinishCelebration

@Composable
fun GameBoardScreen(
    gameState: GameState,
    settings: GameSettings,
    isRolling: Boolean,
    animatingTokenId: String? = null,
    hopProgressOverride: Map<String, Int> = emptyMap(),
    capturingTokenId: String? = null,
    arrivalTokenId: String? = null,
    landingTokenId: String? = null,
    finishCelebration: TokenFinishCelebration? = null,
    humanCompletionBanner: HumanCompletionEvent? = null,
    onRollDice: () -> Unit,
    onMoveToken: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRules: () -> Unit,
    onExitToHome: () -> Unit
) {
    var showExitConfirm by remember { mutableStateOf(false) }

    val activePlayer = gameState.players[gameState.currentTurnIndex]
    val misses = gameState.missCounters[activePlayer.color] ?: 0
    val luckyDiceActive = LudoEngine.isLuckyDiceActive(gameState, settings)
    val sixProb = if (luckyDiceActive) LudoEngine.getSixProbability(misses) else (1.0 / 6.0)
    val sixPctText = "${(sixProb * 100).toInt()}%"

    val playerByColor = remember(gameState.players) {
        gameState.players.associateBy { it.color }
    }

    val bgBrush = Brush.verticalGradient(
        listOf(Color(0xFF173163), Color(0xFF0D1D3E), LudoPalette.TabletopDark)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Premium Compact Logo & Utility Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showExitConfirm = true }) {
                Icon(Icons.Default.Home, contentDescription = "Home", tint = LudoPalette.GoldAccent)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val w = size.width
                        val h = size.height
                        val crown = Path().apply {
                            moveTo(w * 0.14f, h * 0.72f)
                            lineTo(w * 0.08f, h * 0.30f)
                            lineTo(w * 0.33f, h * 0.48f)
                            lineTo(w * 0.50f, h * 0.16f)
                            lineTo(w * 0.67f, h * 0.48f)
                            lineTo(w * 0.92f, h * 0.30f)
                            lineTo(w * 0.86f, h * 0.72f)
                            close()
                        }
                        drawPath(path = crown, color = LudoPalette.GoldAccent)
                        drawRoundRect(
                            color = LudoPalette.GoldAccent,
                            topLeft = Offset(w * 0.14f, h * 0.76f),
                            size = Size(w * 0.72f, h * 0.12f),
                            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                        )
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                append("LUDO MASTER ")
                            }
                            withStyle(SpanStyle(color = LudoPalette.GoldAccent, fontWeight = FontWeight.ExtraBold)) {
                                append("PRO")
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val diceLabel = if (luckyDiceActive) "Lucky Dice" else "Standard"
                val modeLabel = when {
                    gameState.mode == GameMode.TEAM_2V2 && gameState.teamControlMode == TeamControlMode.FULL_CONTROL -> "2v2 Full · $diceLabel"
                    gameState.mode == GameMode.TEAM_2V2 -> "2v2 Partner · $diceLabel"
                    else -> diceLabel
                }
                val probPart = if (settings.showDiceProbability) " · 6: $sixPctText" else ""
                val missPart = if (luckyDiceActive && settings.showDiceProbability && misses > 0) " ($misses miss)" else ""
                Text(
                    text = "Turn ${gameState.turnCount} · $modeLabel$probPart$missPart",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.sp,
                    color = LudoPalette.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row {
                IconButton(onClick = onOpenRules) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Rules", tint = LudoPalette.GoldAccent)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = LudoPalette.TextPrimary)
                }
            }
        }

        // TOP CORNERS: TOP LEFT (RED) & TOP RIGHT (GREEN)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val redPlayer = playerByColor[PlayerColor.RED]
            if (redPlayer != null) {
                CornerPlayerPanel(
                    player = redPlayer,
                    stats = gameState.stats.getValue(PlayerColor.RED),
                    teamSummary = if (gameState.mode == GameMode.TEAM_2V2) {
                        "T1 (${LudoEngine.getTeamTokensHomeCount(gameState, 1)}/8)"
                    } else null,
                    lucky7MeterValue = if (gameState.mode == GameMode.LUCKY_7) (gameState.lucky7Meter[PlayerColor.RED] ?: 0) else null,
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.RED),
                    humanFinishRank = LudoEngine.getHumanFinishRank(gameState, PlayerColor.RED),
                    isActiveTurn = activePlayer.color == PlayerColor.RED,
                    turnPhase = gameState.turnPhase,
                    diceValue = gameState.diceValue,
                    isRolling = isRolling,
                    isAnimatingToken = animatingTokenId != null,
                    animationsEnabled = settings.animationsEnabled,
                    alignDiceRight = true,
                    onRollDice = onRollDice,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            val greenPlayer = playerByColor[PlayerColor.GREEN]
            if (greenPlayer != null) {
                CornerPlayerPanel(
                    player = greenPlayer,
                    stats = gameState.stats.getValue(PlayerColor.GREEN),
                    teamSummary = if (gameState.mode == GameMode.TEAM_2V2) {
                        "T2 (${LudoEngine.getTeamTokensHomeCount(gameState, 2)}/8)"
                    } else null,
                    lucky7MeterValue = if (gameState.mode == GameMode.LUCKY_7) (gameState.lucky7Meter[PlayerColor.GREEN] ?: 0) else null,
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.GREEN),
                    humanFinishRank = LudoEngine.getHumanFinishRank(gameState, PlayerColor.GREEN),
                    isActiveTurn = activePlayer.color == PlayerColor.GREEN,
                    turnPhase = gameState.turnPhase,
                    diceValue = gameState.diceValue,
                    isRolling = isRolling,
                    isAnimatingToken = animatingTokenId != null,
                    animationsEnabled = settings.animationsEnabled,
                    alignDiceRight = false,
                    onRollDice = onRollDice,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // CENTER: Centered Square Classic 2D Ludo Board
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Ludo2DBoard(
                gameState = gameState,
                hopProgressOverride = hopProgressOverride,
                animatingTokenId = animatingTokenId,
                isRolling = isRolling,
                capturingTokenId = capturingTokenId,
                arrivalTokenId = arrivalTokenId,
                landingTokenId = landingTokenId,
                finishCelebration = finishCelebration,
                animationsEnabled = settings.animationsEnabled,
                smartMoveEnabled = settings.smartMoveAssistant,
                onSelectToken = onMoveToken,
                modifier = Modifier.fillMaxSize()
            )

            // Non-blocking Floating Special Token Finish Celebration Banner
            TokenFinishBanner(
                finishCelebration = finishCelebration,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp, start = 14.dp, end = 14.dp)
            )

            // Non-blocking Floating Human Player Completion Rank Celebration Banner
            HumanCompletionBanner(
                event = humanCompletionBanner,
                isTeamMode = gameState.mode == GameMode.TEAM_2V2 && gameState.turnPhase != TurnPhase.GAME_OVER,
                isFullControl = gameState.teamControlMode == TeamControlMode.FULL_CONTROL,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = if (finishCelebration != null) 72.dp else 8.dp,
                        start = 14.dp,
                        end = 14.dp
                    )
            )
        }

        // BOTTOM CORNERS: BOTTOM LEFT (BLUE) & BOTTOM RIGHT (YELLOW)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val bluePlayer = playerByColor[PlayerColor.BLUE]
            if (bluePlayer != null) {
                CornerPlayerPanel(
                    player = bluePlayer,
                    stats = gameState.stats.getValue(PlayerColor.BLUE),
                    teamSummary = if (gameState.mode == GameMode.TEAM_2V2) {
                        "T2 (${LudoEngine.getTeamTokensHomeCount(gameState, 2)}/8)"
                    } else null,
                    lucky7MeterValue = if (gameState.mode == GameMode.LUCKY_7) (gameState.lucky7Meter[PlayerColor.BLUE] ?: 0) else null,
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.BLUE),
                    humanFinishRank = LudoEngine.getHumanFinishRank(gameState, PlayerColor.BLUE),
                    isActiveTurn = activePlayer.color == PlayerColor.BLUE,
                    turnPhase = gameState.turnPhase,
                    diceValue = gameState.diceValue,
                    isRolling = isRolling,
                    isAnimatingToken = animatingTokenId != null,
                    animationsEnabled = settings.animationsEnabled,
                    alignDiceRight = true,
                    onRollDice = onRollDice,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            val yellowPlayer = playerByColor[PlayerColor.YELLOW]
            if (yellowPlayer != null) {
                CornerPlayerPanel(
                    player = yellowPlayer,
                    stats = gameState.stats.getValue(PlayerColor.YELLOW),
                    teamSummary = if (gameState.mode == GameMode.TEAM_2V2) {
                        "T1 (${LudoEngine.getTeamTokensHomeCount(gameState, 1)}/8)"
                    } else null,
                    lucky7MeterValue = if (gameState.mode == GameMode.LUCKY_7) (gameState.lucky7Meter[PlayerColor.YELLOW] ?: 0) else null,
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.YELLOW),
                    humanFinishRank = LudoEngine.getHumanFinishRank(gameState, PlayerColor.YELLOW),
                    isActiveTurn = activePlayer.color == PlayerColor.YELLOW,
                    turnPhase = gameState.turnPhase,
                    diceValue = gameState.diceValue,
                    isRolling = isRolling,
                    isAnimatingToken = animatingTokenId != null,
                    animationsEnabled = settings.animationsEnabled,
                    alignDiceRight = false,
                    onRollDice = onRollDice,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = LudoPalette.CardSurface,
            title = { Text("Leave Match?", color = LudoPalette.TextPrimary) },
            text = { Text("Your unfinished 2D match is saved locally so you can resume later from Home.", color = LudoPalette.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    onExitToHome()
                }) {
                    Text("Back to Home", color = LudoPalette.GoldAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Keep Playing", color = LudoPalette.TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun TokenFinishBanner(
    finishCelebration: TokenFinishCelebration?,
    modifier: Modifier = Modifier
) {
    var lastCelebration by remember { mutableStateOf(finishCelebration) }
    if (finishCelebration != null) {
        lastCelebration = finishCelebration
    }
    val displayCelebration = finishCelebration ?: lastCelebration

    androidx.compose.animation.AnimatedVisibility(
        visible = finishCelebration != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { -it / 2 } + scaleIn(initialScale = 0.9f),
        exit = fadeOut(tween(240)),
        label = "tokenFinishBanner",
        modifier = modifier
    ) {
        displayCelebration?.let { fc ->
            val tokenCol = LudoPalette.colorFor(fc.color)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LudoPalette.CardElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.8.dp, LudoPalette.GoldAccent),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AvatarBadge(
                            avatarId = fc.ownerAvatarId,
                            sizeDp = 36,
                            customAvatarPath = fc.ownerCustomAvatarPath,
                            borderColor = tokenCol
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(LudoPalette.GoldAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = LudoPalette.TabletopDark,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "TOKEN FINISHED!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LudoPalette.GoldAccent
                        )
                        val subtitle = if (fc.mode == GameMode.TEAM_2V2) {
                            val byTag = if (fc.isPartnerToken) " · by ${fc.moverName}" else ""
                            "${fc.ownerName} (${fc.ownerHomeCount}/4) · Team ${fc.teamId}: ${fc.teamHomeCount}/8 Home$byTag"
                        } else {
                            "${fc.ownerName} · ${fc.ownerHomeCount}/4 Tokens Home"
                        }
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LudoPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HumanCompletionBanner(
    event: HumanCompletionEvent?,
    isTeamMode: Boolean,
    isFullControl: Boolean = false,
    modifier: Modifier = Modifier
) {
    var lastEvent by remember { mutableStateOf(event) }
    if (event != null) {
        lastEvent = event
    }
    val displayEvent = event ?: lastEvent

    androidx.compose.animation.AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { -it / 2 } + scaleIn(initialScale = 0.9f),
        exit = fadeOut(tween(240)),
        label = "humanCompletionBanner",
        modifier = modifier
    ) {
        displayEvent?.let { hc ->
            val tokenCol = LudoPalette.colorFor(hc.color)
            val ordinal = LudoEngine.formatOrdinal(hc.rank).uppercase()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xF51A2F5A),
                border = BorderStroke(2.dp, Color(0xFFFEF08A)),
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AvatarBadge(
                            avatarId = hc.avatarId,
                            sizeDp = 36,
                            customAvatarPath = hc.customAvatarPath,
                            borderColor = tokenCol
                        )
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(tokenCol),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "$ordinal PLACE!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFEF08A)
                        )
                        val teamTag = when {
                            isTeamMode && isFullControl -> " · Partner tokens active"
                            isTeamMode -> " · Partner unlocked"
                            else -> ""
                        }
                        Text(
                            text = "${hc.name} finished all 4 tokens$teamTag",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LudoPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerPlayerPanel(
    player: PlayerConfig,
    stats: PlayerStats,
    teamSummary: String? = null,
    lucky7MeterValue: Int? = null,
    partnerUnlocked: Boolean = false,
    humanFinishRank: Int? = null,
    isActiveTurn: Boolean,
    turnPhase: TurnPhase,
    diceValue: Int?,
    isRolling: Boolean,
    isAnimatingToken: Boolean,
    animationsEnabled: Boolean,
    alignDiceRight: Boolean,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerColor = LudoPalette.colorFor(player.color)
    val canRoll =
        isActiveTurn &&
        !player.isComputer &&
        turnPhase == TurnPhase.WAITING_ROLL &&
        !isRolling &&
        !isAnimatingToken
    val showDieValue = if (isActiveTurn && diceValue != null) diceValue else 6
    val tintSurface = Brush.linearGradient(
        colors = if (isActiveTurn) {
            listOf(
                playerColor.copy(alpha = 0.26f),
                LudoPalette.CardElevated,
                Color(0xFF0E1C3A)
            )
        } else {
            listOf(
                playerColor.copy(alpha = 0.11f),
                LudoPalette.CardSurface,
                Color(0xFF0B152D)
            )
        }
    )

    Card(
        modifier = modifier.alpha(if (isActiveTurn) 1f else 0.85f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(
            width = if (isActiveTurn) 1.75.dp else 1.dp,
            color = if (isActiveTurn) LudoPalette.GoldAccent else playerColor.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tintSurface)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (!alignDiceRight) {
                Ludo2DDice(
                    value = showDieValue,
                    playerColor = playerColor,
                    isActiveTurn = isActiveTurn,
                    canRoll = canRoll,
                    isRolling = isActiveTurn && isRolling,
                    animationsEnabled = animationsEnabled,
                    onClick = onRollDice
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(
                        avatarId = player.avatarId,
                        sizeDp = 28,
                        customAvatarPath = player.customAvatarPath,
                        borderColor = playerColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 13.sp,
                        color = LudoPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(playerColor)
                    )
                    Text(
                        text = when {
                            teamSummary != null -> "$teamSummary · ${stats.tokensHome}/4"
                            lucky7MeterValue != null -> "Home ${stats.tokensHome}/4 · 7/7: $lucky7MeterValue/7"
                            else -> "Home ${stats.tokensHome}/4 · Cap ${stats.captures}"
                        },
                        fontSize = 11.sp,
                        color = LudoPalette.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(4) { slot ->
                        val filled = slot < stats.tokensHome
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) LudoPalette.GoldAccent else Color.White.copy(alpha = 0.2f)
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    if (isActiveTurn) {
                        val turnLabel = when {
                            isRolling -> "ROLLING"
                            player.isComputer -> "THINKING"
                            partnerUnlocked && turnPhase == TurnPhase.WAITING_MOVE -> "PICK PARTNER"
                            partnerUnlocked -> "PARTNER ROLL"
                            turnPhase == TurnPhase.WAITING_MOVE -> "PICK PAWN"
                            else -> "YOUR ROLL"
                        }
                        Text(
                            text = turnLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFEF08A),
                            maxLines = 1
                        )
                    } else if (humanFinishRank != null && partnerUnlocked) {
                        Text(
                            text = "${LudoEngine.formatOrdinal(humanFinishRank).uppercase()} · Partner",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LudoPalette.GoldAccent,
                            maxLines = 1
                        )
                    } else if (humanFinishRank != null) {
                        Text(
                            text = "${LudoEngine.formatOrdinal(humanFinishRank).uppercase()} DONE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LudoPalette.GoldAccent,
                            maxLines = 1
                        )
                    } else if (partnerUnlocked) {
                        Text(
                            text = "Partner",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LudoPalette.EmeraldPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (alignDiceRight) {
                Ludo2DDice(
                    value = showDieValue,
                    playerColor = playerColor,
                    isActiveTurn = isActiveTurn,
                    canRoll = canRoll,
                    isRolling = isActiveTurn && isRolling,
                    animationsEnabled = animationsEnabled,
                    onClick = onRollDice
                )
            }
        }
    }
}

@Composable
private fun Ludo2DDice(
    value: Int,
    playerColor: Color,
    isActiveTurn: Boolean,
    canRoll: Boolean,
    isRolling: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "diceAnim")
    val spin by infiniteTransition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120),
            repeatMode = RepeatMode.Reverse
        ),
        label = "diceSpin"
    )
    val rotDeg = if (isRolling && animationsEnabled) spin else 0f

    val pips: List<Pair<Float, Float>> = when (value.coerceIn(1, 6)) {
        1 -> listOf(0.5f to 0.5f)
        2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
        3 -> listOf(0.28f to 0.28f, 0.5f to 0.5f, 0.72f to 0.72f)
        4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
        5 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.5f to 0.5f, 0.28f to 0.72f, 0.72f to 0.72f)
        else -> listOf(
            0.28f to 0.24f, 0.72f to 0.24f,
            0.28f to 0.50f, 0.72f to 0.50f,
            0.28f to 0.76f, 0.72f to 0.76f
        )
    }

    Box(
        modifier = Modifier
            .size(46.dp)
            .graphicsLayer { rotationZ = rotDeg }
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = canRoll, onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension
            val cr = CornerRadius(s * 0.24f, s * 0.24f)

            // 2.5D Bottom Chassis Depth Lip
            drawRoundRect(
                color = Color(0xFF7B8FA8),
                topLeft = Offset(0f, s * 0.06f),
                size = Size(s, s * 0.94f),
                cornerRadius = cr
            )
            // Main Pearl Die Body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (isActiveTurn) {
                        listOf(Color.White, Color(0xFFF3F7FC), Color(0xFFD5DFED))
                    } else {
                        listOf(Color(0xFFEBF0F7), Color(0xFFD4DEEC), Color(0xFFBCC9DC))
                    }
                ),
                topLeft = Offset.Zero,
                size = Size(s, s * 0.94f),
                cornerRadius = cr
            )
            // Concave Circular Dish Highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFE6EEF8)),
                    center = Offset(s * 0.42f, s * 0.36f),
                    radius = s * 0.44f
                ),
                radius = s * 0.38f,
                center = Offset(s * 0.5f, s * 0.47f)
            )
            // Top Specular Gloss Sheen Bar
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(s * 0.16f, s * 0.075f),
                size = Size(s * 0.68f, s * 0.09f),
                cornerRadius = CornerRadius(s * 0.05f, s * 0.05f)
            )
            // Outer Bevel Border
            drawRoundRect(
                color = if (canRoll) LudoPalette.GoldAccent else if (isActiveTurn) playerColor else Color(0xFF94A3B8),
                topLeft = Offset.Zero,
                size = Size(s, s * 0.94f),
                cornerRadius = cr,
                style = Stroke(width = if (canRoll) s * 0.075f else s * 0.045f)
            )

            val pipColor = if (value == 1) playerColor else Color(0xFF0F1B33)
            val pipR = if (value == 1) s * 0.125f else s * 0.088f
            pips.forEach { (nx, ny) ->
                val py = s * (ny * 0.92f + 0.02f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f),
                    radius = pipR * 1.04f,
                    center = Offset(s * nx, py + s * 0.018f)
                )
                drawCircle(
                    color = pipColor,
                    radius = pipR,
                    center = Offset(s * nx, py)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.42f),
                    radius = pipR * 0.30f,
                    center = Offset(s * nx - pipR * 0.28f, py - pipR * 0.28f)
                )
            }
        }
    }
}
