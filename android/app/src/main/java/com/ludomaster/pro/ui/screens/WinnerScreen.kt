package com.ludomaster.pro.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.LudoEngine
import com.ludomaster.pro.ui.theme.LudoPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val VICTORY_PARTICLE_COLORS = listOf(
    Color(0xFFF4C45E),
    Color(0xFFFEF08A),
    Color(0xFF20B981),
    Color(0xFF358CEB),
    Color(0xFFE74750),
    Color.White
)

private data class VictoryConfetti(
    val xFrac: Float,
    val startYFrac: Float,
    val speed: Float,
    val swayAmp: Float,
    val phase: Float,
    val w: Float,
    val h: Float,
    val color: Color
)

@Composable
fun WinnerScreen(
    finalState: GameState,
    rewards: Pair<Int, Int>,
    animationsEnabled: Boolean = true,
    onPlayAgain: () -> Unit,
    onViewTournament: (() -> Unit)? = null,
    onBackHome: () -> Unit
) {
    val rankings = LudoEngine.getRankings(finalState)
    val champion = rankings.first()
    val championColor = LudoPalette.colorFor(champion.player.color)
    val isTeamWin = finalState.mode == GameMode.TEAM_2V2 && finalState.winningTeam != null
    val winningTeamPlayers = if (isTeamWin) {
        rankings.filter { LudoEngine.getTeamId(it.player.color) == finalState.winningTeam }
    } else emptyList()
    val topHumanEntry = if (!isTeamWin) {
        rankings.firstOrNull { !it.player.isComputer && it.humanFinishRank != null }
            ?: rankings.firstOrNull { !it.player.isComputer }
    } else null

    val confettiList = remember {
        val rng = Random(42)
        List(44) { idx ->
            VictoryConfetti(
                xFrac = rng.nextFloat(),
                startYFrac = -rng.nextFloat(),
                speed = 0.16f + rng.nextFloat() * 0.22f,
                swayAmp = 14f + rng.nextFloat() * 18f,
                phase = rng.nextFloat() * 6.28f,
                w = 10f + (idx % 3) * 4f,
                h = 6f + (idx % 2) * 4f,
                color = VICTORY_PARTICLE_COLORS[idx % VICTORY_PARTICLE_COLORS.size]
            )
        }
    }

    val frameTimeSec = remember { mutableListOf(0f) }
    var tickCounter by remember { mutableLongStateOf(0L) }

    LaunchedEffect(animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                frameTimeSec[0] = ((now - startNanos) / 1_000_000_000f)
                tickCounter++
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "trophyFloat")
    val trophyFloatY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophyFloatY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0x33F4C45E),
                        LudoPalette.TabletopDark,
                        Color(0xFF060B18)
                    )
                )
            )
    ) {
        // Grand Match Victory Confetti & Firework Bursts Canvas
        if (animationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = frameTimeSec[0] + (tickCounter * 0f)
                val w = size.width
                val h = size.height

                confettiList.forEach { c ->
                    val yFrac = ((c.startYFrac + t * c.speed) % 1.15f + 1.15f) % 1.15f - 0.08f
                    val px = c.xFrac * w + sin(t * 2.2f + c.phase) * c.swayAmp
                    val py = yFrac * h
                    rotate(degrees = (t * 95f + c.phase * 40f), pivot = Offset(px, py)) {
                        drawRoundRect(
                            color = c.color.copy(alpha = 0.85f),
                            topLeft = Offset(px - c.w / 2f, py - c.h / 2f),
                            size = Size(c.w, c.h),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                }

                // Periodic corner firework bursts
                val burstCycle = (t % 2.4f) / 2.4f
                val burstAlpha = (1f - burstCycle).coerceIn(0f, 1f)
                val centers = listOf(
                    Offset(w * 0.22f, h * 0.18f),
                    Offset(w * 0.78f, h * 0.20f)
                )
                centers.forEachIndexed { bIdx, center ->
                    val phaseShift = ((burstCycle + bIdx * 0.45f) % 1f)
                    val alpha = (1f - phaseShift).coerceIn(0f, 1f)
                    val maxR = w * 0.18f * phaseShift
                    for (i in 0 until 14) {
                        val angle = (2.0 * PI * i / 14.0)
                        val sx = center.x + (cos(angle) * maxR).toFloat()
                        val sy = center.y + (sin(angle) * maxR).toFloat() + phaseShift * phaseShift * 34f
                        drawCircle(
                            color = VICTORY_PARTICLE_COLORS[(i + bIdx) % VICTORY_PARTICLE_COLORS.size]
                                .copy(alpha = alpha * burstAlpha.coerceAtLeast(0.45f)),
                            radius = 4.5f,
                            center = Offset(sx, sy)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface.copy(alpha = 0.96f)),
                border = BorderStroke(1.8.dp, LudoPalette.GoldAccent.copy(alpha = 0.75f))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Glowing CHAMPION! / TEAM VICTORY! Title Badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LudoPalette.GoldAccent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFEF08A),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isTeamWin) "TEAM VICTORY!" else "CHAMPION!",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp,
                                color = Color(0xFFFEF08A)
                            )
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFEF08A),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Animated 2.5D Golden Trophy Medallion
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationY = if (animationsEnabled) trophyFloatY else 0f
                            }
                            .size(76.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFFEF08A), LudoPalette.GoldAccent, Color(0xFFB88114))
                                )
                            )
                            .border(2.dp, Color(0xFFFEF08A), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = LudoPalette.TabletopDark,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Winner Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = LudoPalette.TabletopDark.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, championColor.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (isTeamWin && winningTeamPlayers.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    winningTeamPlayers.forEach { mate ->
                                        AvatarBadge(
                                            avatarId = mate.player.avatarId,
                                            sizeDp = 44,
                                            customAvatarPath = mate.player.customAvatarPath,
                                            borderColor = LudoPalette.colorFor(mate.player.color)
                                        )
                                    }
                                }
                            } else {
                                AvatarBadge(
                                    avatarId = champion.player.avatarId,
                                    sizeDp = 52,
                                    customAvatarPath = champion.player.customAvatarPath,
                                    borderColor = championColor
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isTeamWin) "Team ${finalState.winningTeam} Wins!" else "${champion.player.name} Wins!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = LudoPalette.TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val subtitlePrefix = if (isTeamWin) {
                                "${winningTeamPlayers.joinToString(" & ") { it.player.name }} · 8/8 Team Tokens"
                            } else {
                                "Completed in ${finalState.turnCount} turns"
                            }
                            Text(
                                text = "$subtitlePrefix · +${rewards.first} Coins · +${rewards.second} XP",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LudoPalette.GoldAccent,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    rankings.forEach { entry ->
                        val rowColor = LudoPalette.colorFor(entry.player.color)
                        val isTopHuman = !isTeamWin && topHumanEntry != null && entry.player.color == topHumanEntry.player.color
                        val showHumanFinishBadge = !entry.player.isComputer && entry.humanFinishRank != null
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isTopHuman) LudoPalette.GoldAccent.copy(alpha = 0.14f) else Color.Transparent,
                            border = if (isTopHuman) BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.48f)) else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("#${entry.rank}", color = LudoPalette.GoldAccent, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AvatarBadge(
                                        avatarId = entry.player.avatarId,
                                        sizeDp = 28,
                                        customAvatarPath = entry.player.customAvatarPath,
                                        borderColor = rowColor
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            val teamTag = if (finalState.mode == GameMode.TEAM_2V2) {
                                                " (T${LudoEngine.getTeamId(entry.player.color)})"
                                            } else ""
                                            Text(
                                                text = "${entry.player.name}$teamTag",
                                                color = LudoPalette.TextPrimary,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (showHumanFinishBadge && entry.humanFinishRank != null) {
                                                Text(
                                                    text = LudoEngine.formatOrdinal(entry.humanFinishRank),
                                                    color = Color(0xFFFEF08A),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (isTopHuman) {
                                            Text(
                                                text = "Top Human Player",
                                                color = LudoPalette.GoldAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${entry.stats.tokensHome}/4 Home · ${entry.stats.captures} Cap",
                                    color = LudoPalette.TextMuted,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (finalState.mode == GameMode.TOURNAMENT && onViewTournament != null) {
                        Button(
                            onClick = onViewTournament,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = Color(0xFF0F172A))
                        ) {
                            Text("View Tournament Bracket", style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        Button(
                            onClick = onPlayAgain,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.EmeraldPrimary)
                        ) {
                            Text("Play Again", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onBackHome,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Back to Home", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                    }
                }
            }
        }
    }
}

