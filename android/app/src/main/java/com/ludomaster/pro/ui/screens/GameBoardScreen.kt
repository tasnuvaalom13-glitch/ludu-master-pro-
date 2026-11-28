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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.GameSettings
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.LudoEngine
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.domain.PlayerStats
import com.ludomaster.pro.domain.TeamControlMode
import com.ludomaster.pro.domain.TokenState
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
        listOf(LudoPalette.RoyalBlueTop.copy(alpha = 0.45f), LudoPalette.TabletopDark, LudoPalette.TabletopDark)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Slim Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showExitConfirm = true }) {
                Icon(Icons.Default.Home, contentDescription = "Home", tint = LudoPalette.TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "LUDO MASTER PRO",
                    style = MaterialTheme.typography.titleMedium,
                    color = LudoPalette.GoldAccent
                )
                val diceLabel = if (luckyDiceActive) "Lucky Dice" else "Standard Random"
                val modeLabel = when {
                    gameState.mode == GameMode.TEAM_2V2 && gameState.teamControlMode == TeamControlMode.FULL_CONTROL -> "2v2 Full Control · $diceLabel"
                    gameState.mode == GameMode.TEAM_2V2 -> "2v2 Unlock Partner · $diceLabel"
                    else -> diceLabel
                }
                val probPart = if (settings.showDiceProbability) " · 6: $sixPctText" else ""
                val missPart = if (luckyDiceActive && settings.showDiceProbability && misses > 0) " ($misses miss)" else ""
                val lucky7Part = if (gameState.mode == GameMode.LUCKY_7) {
                    " · Lucky 7: ${gameState.lucky7Meter[activePlayer.color] ?: 0}/7"
                } else ""
                Text(
                    text = "Turn ${gameState.turnCount} · $modeLabel$probPart$missPart$lucky7Part",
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
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        (gameState.teamControlMode ?: TeamControlMode.UNLOCK_PARTNER) == TeamControlMode.UNLOCK_PARTNER &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.RED),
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
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        (gameState.teamControlMode ?: TeamControlMode.UNLOCK_PARTNER) == TeamControlMode.UNLOCK_PARTNER &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.GREEN),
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
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        (gameState.teamControlMode ?: TeamControlMode.UNLOCK_PARTNER) == TeamControlMode.UNLOCK_PARTNER &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.BLUE),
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
                    partnerUnlocked = gameState.mode == GameMode.TEAM_2V2 &&
                        (gameState.teamControlMode ?: TeamControlMode.UNLOCK_PARTNER) == TeamControlMode.UNLOCK_PARTNER &&
                        LudoEngine.hasFinishedAllOwnTokens(gameState, PlayerColor.YELLOW),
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

        Spacer(modifier = Modifier.height(4.dp))

        // Slim Event / Quick-Tap Token Bar
        if (
            !activePlayer.isComputer &&
            gameState.turnPhase == TurnPhase.WAITING_MOVE &&
            gameState.validTokenIds.isNotEmpty() &&
            !isRolling &&
            animatingTokenId == null
        ) {
            val manyChoices = gameState.validTokenIds.size > 4
            Row(
                modifier = if (manyChoices) {
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxWidth()
                },
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                gameState.validTokenIds.forEach { tid ->
                    var tok: TokenState? = null
                    for (c in PlayerColor.entries) {
                        val found = gameState.tokens[c]?.firstOrNull { it.id == tid }
                        if (found != null) {
                            tok = found
                            break
                        }
                    }
                    val tokColor = tok?.color ?: activePlayer.color
                    val dotColor = LudoPalette.colorFor(tokColor)
                    val isRec = settings.smartMoveAssistant && gameState.recommendedTokenId == tid
                    val btnModifier = if (manyChoices) {
                        Modifier.widthIn(min = 66.dp).height(40.dp)
                    } else {
                        Modifier.weight(1f).height(40.dp)
                    }
                    if (isRec) {
                        Button(
                            onClick = { onMoveToken(tid) },
                            modifier = btnModifier,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = LudoPalette.TabletopDark)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("★ #${(tok?.slotIndex ?: 0) + 1}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onMoveToken(tid) },
                            modifier = btnModifier,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LudoPalette.SoftGold.copy(alpha = 0.5f))
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("#${(tok?.slotIndex ?: 0) + 1}", color = LudoPalette.TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = LudoPalette.CardSurface,
                border = BorderStroke(1.dp, LudoPalette.SoftGold.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = gameState.lastEventMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = LudoPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activePlayer.isComputer) "CPU" else if (gameState.turnPhase == TurnPhase.WAITING_ROLL) "ROLL" else "MOVE",
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp,
                        color = LudoPalette.GoldAccent
                    )
                }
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokenCol),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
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
private fun CornerPlayerPanel(
    player: PlayerConfig,
    stats: PlayerStats,
    teamSummary: String? = null,
    partnerUnlocked: Boolean = false,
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

    Card(
        modifier = modifier.alpha(if (isActiveTurn) 1f else 0.74f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActiveTurn) LudoPalette.CardElevated else LudoPalette.CardSurface
        ),
        border = BorderStroke(
            width = if (isActiveTurn) 1.75.dp else 1.dp,
            color = if (isActiveTurn) LudoPalette.GoldAccent else playerColor.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
                    AvatarBadge(avatarId = player.avatarId, sizeDp = 24)
                    Spacer(modifier = Modifier.width(5.dp))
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
                        text = if (teamSummary != null) {
                            "$teamSummary · ${stats.tokensHome}/4"
                        } else {
                            "${stats.tokensHome}/4 · ${if (player.isComputer) "CPU" else "P"}"
                        },
                        fontSize = 11.sp,
                        color = LudoPalette.TextMuted,
                        maxLines = 1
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
                        Text(
                            text = if (turnPhase == TurnPhase.WAITING_ROLL && !player.isComputer) "TURN·ROLL" else "TURN",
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
            .size(44.dp)
            .graphicsLayer { rotationZ = rotDeg }
            .clip(RoundedCornerShape(11.dp))
            .clickable(enabled = canRoll, onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension
            val cr = CornerRadius(s * 0.24f, s * 0.24f)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (isActiveTurn) {
                        listOf(Color.White, Color(0xFFF4F7FB), Color(0xFFDDE5F0))
                    } else {
                        listOf(Color(0xFFE8EEF5), Color(0xFFCBD5E1))
                    }
                ),
                cornerRadius = cr
            )
            // 2.5D inner bevel rim
            drawRoundRect(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = Offset(s * 0.08f, s * 0.08f),
                size = androidx.compose.ui.geometry.Size(s * 0.84f, s * 0.84f),
                cornerRadius = CornerRadius(s * 0.18f, s * 0.18f),
                style = Stroke(width = s * 0.03f)
            )
            drawRoundRect(
                color = if (canRoll) LudoPalette.GoldAccent else if (isActiveTurn) playerColor else Color(0xFF94A3B8),
                cornerRadius = cr,
                style = Stroke(width = if (canRoll) s * 0.08f else s * 0.05f)
            )

            val pipColor = if (value == 1) playerColor else LudoPalette.TabletopDark
            val pipR = if (value == 1) s * 0.125f else s * 0.088f
            pips.forEach { (nx, ny) ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = pipR * 1.04f,
                    center = Offset(s * nx, s * ny + s * 0.018f)
                )
                drawCircle(
                    color = pipColor,
                    radius = pipR,
                    center = Offset(s * nx, s * ny)
                )
            }
        }
    }
}
