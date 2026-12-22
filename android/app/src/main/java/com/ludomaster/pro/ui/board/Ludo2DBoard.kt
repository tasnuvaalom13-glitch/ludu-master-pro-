package com.ludomaster.pro.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.LudoBoardGeometry
import com.ludomaster.pro.domain.LudoEngine
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.TurnPhase
import com.ludomaster.pro.ui.theme.LudoPalette
import com.ludomaster.pro.viewmodel.TokenFinishCelebration
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class StudioColorSpec(
    val highlight: Color,
    val mid: Color,
    val deep: Color,
    val rimBounce: Color,
    val outline: Color
)

private fun studioColorFor(color: PlayerColor): StudioColorSpec = when (color) {
    PlayerColor.RED -> StudioColorSpec(
        highlight = Color(0xFFFF8590),
        mid = Color(0xFFE52D3C),
        deep = Color(0xFF96111D),
        rimBounce = Color(0xFFFCA5A5),
        outline = Color(0xFF590810)
    )
    PlayerColor.GREEN -> StudioColorSpec(
        highlight = Color(0xFF7BF2B7),
        mid = Color(0xFF14B877),
        deep = Color(0xFF096844),
        rimBounce = Color(0xFF6EE7B7),
        outline = Color(0xFF043D28)
    )
    PlayerColor.YELLOW -> StudioColorSpec(
        highlight = Color(0xFFFFF199),
        mid = Color(0xFFF2C230),
        deep = Color(0xFFAD7806),
        rimBounce = Color(0xFFFDE68A),
        outline = Color(0xFF634204)
    )
    PlayerColor.BLUE -> StudioColorSpec(
        highlight = Color(0xFF85CAFF),
        mid = Color(0xFF2178E6),
        deep = Color(0xFF104596),
        rimBounce = Color(0xFF93C5FD),
        outline = Color(0xFF092758)
    )
}

private data class RenderedToken(
    val id: String,
    val color: PlayerColor,
    val centerPx: Offset,
    val radiusPx: Float,
    val isValid: Boolean,
    val isRecommended: Boolean
)

private data class AnimatedPawnTarget(
    val id: String,
    val color: PlayerColor,
    val animCol: Float,
    val animRow: Float,
    val animScale: Float,
    val hopLiftFactor: Float,
    val isValid: Boolean,
    val isSelectedOrMoving: Boolean,
    val isFinishCelebrating: Boolean,
    val isCapturedBurst: Boolean,
    val isArrival: Boolean,
    val isRecommended: Boolean
)

@Composable
fun Ludo2DBoard(
    gameState: GameState,
    hopProgressOverride: Map<String, Int> = emptyMap(),
    animatingTokenId: String? = null,
    isRolling: Boolean = false,
    capturingTokenId: String? = null,
    arrivalTokenId: String? = null,
    landingTokenId: String? = null,
    finishCelebration: TokenFinishCelebration? = null,
    animationsEnabled: Boolean,
    smartMoveEnabled: Boolean,
    onSelectToken: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.players[gameState.currentTurnIndex]
    val activeColors = remember(gameState.players) { gameState.players.map { it.color }.toSet() }
    val validSet = remember(gameState.validTokenIds) { gameState.validTokenIds.toSet() }
    val controllableColors = remember(gameState) {
        LudoEngine.getControllableColors(gameState, activePlayer.color).toSet()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "tokenHighlight")
    val bouncePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pawnBounce"
    )
    val crownRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "crownSpin"
    )
    val effectiveBounce = if (animationsEnabled) bouncePhase else 0.55f
    val effectiveCrownRotation = if (animationsEnabled) crownRotation else 0f

    val finishAnim = remember { Animatable(0f) }
    LaunchedEffect(finishCelebration?.tokenId, animationsEnabled) {
        if (finishCelebration != null) {
            finishAnim.snapTo(0f)
            if (animationsEnabled) {
                finishAnim.animateTo(1f, tween(durationMillis = 1150, easing = FastOutSlowInEasing))
            } else {
                finishAnim.snapTo(0.45f)
            }
        } else {
            finishAnim.snapTo(0f)
        }
    }
    val finishProgress = finishAnim.value

    val allTokens = remember(gameState, hopProgressOverride, activeColors) {
        PlayerColor.entries
            .filter { it in activeColors }
            .flatMap { gameState.tokens.getValue(it) }
    }

    val clusterMap = remember(allTokens, hopProgressOverride) {
        val map = mutableMapOf<String, MutableList<String>>()
        allTokens.forEach { tok ->
            val effProg = hopProgressOverride[tok.id] ?: tok.progress
            val coord = LudoBoardGeometry.getTokenCoord(tok.color, tok.slotIndex, effProg)
            val key = "${"%.2f".format(coord.row)}_${"%.2f".format(coord.col)}"
            map.getOrPut(key) { mutableListOf() }.add(tok.id)
        }
        map
    }

    val tokenMap = remember(allTokens) { allTokens.associateBy { it.id } }

    val animatedTargets = mutableListOf<AnimatedPawnTarget>()
    val glideDuration = if (animationsEnabled) 115 else 0
    val scaleDuration = if (animationsEnabled) 140 else 0

    for (color in PlayerColor.entries) {
        for (slot in 0..3) {
            val tid = "${color.name}_$slot"
            val tok = tokenMap[tid]
            val effProg = if (tok != null) (hopProgressOverride[tid] ?: tok.progress) else -1
            val baseCoord = LudoBoardGeometry.getTokenCoord(color, slot, effProg)
            val key = "${"%.2f".format(baseCoord.row)}_${"%.2f".format(baseCoord.col)}"
            val cluster = clusterMap[key]

            var colOffset = 0f
            var rowOffset = 0f
            var clusterScale = if (effProg < 0) 1.10f else 1.02f
            if (tok != null && cluster != null && cluster.size > 1 && effProg >= 0) {
                val idxInCluster = cluster.indexOf(tid).coerceAtLeast(0)
                val angle = (2.0 * PI * idxInCluster) / cluster.size - PI / 4.0
                val spread = when {
                    effProg == 56 -> 0.145f
                    cluster.size == 2 -> 0.185f
                    else -> 0.215f
                }
                colOffset = (cos(angle) * spread).toFloat()
                rowOffset = (sin(angle) * spread).toFloat()
                clusterScale = when {
                    effProg == 56 -> 0.62f
                    cluster.size == 2 -> 0.78f
                    else -> 0.69f
                }
            }

            val isValid = tok != null &&
                gameState.turnPhase == TurnPhase.WAITING_MOVE &&
                gameState.diceValue != null &&
                tok.color in controllableColors &&
                tid in validSet &&
                !isRolling &&
                animatingTokenId == null

            val isSelectedOrMoving = animatingTokenId == tid
            val isFinishCelebrating = finishCelebration?.tokenId == tid
            val isLanding = landingTokenId == tid && !isSelectedOrMoving && !isValid && !isFinishCelebrating
            val isCapturedBurst = capturingTokenId == tid
            val isArrival = arrivalTokenId == tid && !isFinishCelebrating
            val isRec = isValid && smartMoveEnabled && gameState.recommendedTokenId == tid

            val targetScale = clusterScale * when {
                isCapturedBurst -> 0.50f
                isFinishCelebrating -> 1.24f
                isSelectedOrMoving -> 1.14f
                isLanding -> 1.05f
                isArrival -> 1.09f
                else -> 1f
            }
            val targetLift = when {
                isFinishCelebrating && animationsEnabled -> -0.18f
                isSelectedOrMoving && animationsEnabled -> -0.11f
                isLanding && animationsEnabled -> -0.04f
                else -> 0f
            }

            val animCol by animateFloatAsState(
                targetValue = baseCoord.col + colOffset,
                animationSpec = tween(durationMillis = glideDuration, easing = FastOutSlowInEasing),
                label = "col_$tid"
            )
            val animRow by animateFloatAsState(
                targetValue = baseCoord.row + rowOffset,
                animationSpec = tween(durationMillis = glideDuration, easing = FastOutSlowInEasing),
                label = "row_$tid"
            )
            val animScale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = tween(durationMillis = scaleDuration, easing = FastOutSlowInEasing),
                label = "scale_$tid"
            )
            val animHopLift by animateFloatAsState(
                targetValue = targetLift,
                animationSpec = tween(durationMillis = if (animationsEnabled) 130 else 0, easing = FastOutSlowInEasing),
                label = "lift_$tid"
            )

            if (tok != null) {
                animatedTargets.add(
                    AnimatedPawnTarget(
                        id = tid,
                        color = color,
                        animCol = animCol,
                        animRow = animRow,
                        animScale = animScale,
                        hopLiftFactor = animHopLift,
                        isValid = isValid,
                        isSelectedOrMoving = isSelectedOrMoving,
                        isFinishCelebrating = isFinishCelebrating,
                        isCapturedBurst = isCapturedBurst,
                        isArrival = isArrival,
                        isRecommended = isRec
                    )
                )
            }
        }
    }

    var hitTargets by remember { mutableStateOf<List<RenderedToken>>(emptyList()) }

    Box(modifier = modifier.aspectRatio(1f)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(
                    gameState.matchId,
                    gameState.currentTurnIndex,
                    activePlayer.isComputer,
                    gameState.turnPhase,
                    gameState.validTokenIds,
                    isRolling,
                    animatingTokenId
                ) {
                    detectTapGestures { tapOffset ->
                        if (
                            activePlayer.isComputer ||
                            gameState.turnPhase != TurnPhase.WAITING_MOVE ||
                            gameState.diceValue == null ||
                            isRolling ||
                            animatingTokenId != null
                        ) {
                            return@detectTapGestures
                        }
                        val matched = hitTargets
                            .filter { it.isValid }
                            .minByOrNull { hypot(tapOffset.x - it.centerPx.x, tapOffset.y - it.centerPx.y) }
                        if (matched != null) {
                            val dist = hypot(tapOffset.x - matched.centerPx.x, tapOffset.y - matched.centerPx.y)
                            if (dist <= matched.radiusPx * 2.25f) {
                                onSelectToken(matched.id)
                            }
                        }
                    }
                }
        ) {
            val boardSide = size.minDimension
            val pad = boardSide * 0.042f
            val gridSide = boardSide - pad * 2f
            val cell = gridSide / 15f
            val originX = (size.width - gridSide) / 2f
            val originY = (size.height - gridSide) / 2f

            val goldBezelBrush = Brush.linearGradient(
                colors = listOf(Color(0xFFFCE79C), Color(0xFFE6B84C), Color(0xFFC48F22), Color(0xFF8F6312)),
                start = Offset(originX - pad, originY - pad),
                end = Offset(originX + gridSide + pad, originY + gridSide + pad)
            )

            // 1. Physical Board Housing: Drop Extrusion + Beveled Chassis + Gold Inlay + Recessed Groove Bed
            drawRoundRect(
                color = Color(0xFF050A17),
                topLeft = Offset(originX - pad, originY - pad * 0.8f),
                size = Size(gridSide + pad * 2f, gridSide + pad * 1.95f),
                cornerRadius = CornerRadius(cell * 0.78f, cell * 0.78f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF355B9E), Color(0xFF1B3261), Color(0xFF091329)),
                    start = Offset(originX - pad, originY - pad),
                    end = Offset(originX + gridSide + pad, originY + gridSide + pad)
                ),
                topLeft = Offset(originX - pad, originY - pad),
                size = Size(gridSide + pad * 2f, gridSide + pad * 2f),
                cornerRadius = CornerRadius(cell * 0.76f, cell * 0.76f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    start = Offset(originX - pad, originY - pad),
                    end = Offset(originX + gridSide * 0.65f, originY + gridSide * 0.65f)
                ),
                topLeft = Offset(originX - pad, originY - pad),
                size = Size(gridSide + pad * 2f, gridSide + pad * 2f),
                cornerRadius = CornerRadius(cell * 0.76f, cell * 0.76f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(originX - pad, originY - pad),
                size = Size(gridSide + pad * 2f, gridSide + pad * 2f),
                cornerRadius = CornerRadius(cell * 0.76f, cell * 0.76f),
                style = Stroke(width = cell * 0.042f)
            )
            drawRoundRect(
                brush = goldBezelBrush,
                topLeft = Offset(originX - pad * 0.56f, originY - pad * 0.56f),
                size = Size(gridSide + pad * 1.12f, gridSide + pad * 1.12f),
                cornerRadius = CornerRadius(cell * 0.54f, cell * 0.54f),
                style = Stroke(width = cell * 0.095f)
            )
            drawRoundRect(
                color = Color(0xFF0C1730),
                topLeft = Offset(originX - pad * 0.28f, originY - pad * 0.28f),
                size = Size(gridSide + pad * 0.56f, gridSide + pad * 0.56f),
                cornerRadius = CornerRadius(cell * 0.38f, cell * 0.38f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFCBD5E1), Color(0xFFDCE4EE)),
                    start = Offset(originX, originY),
                    end = Offset(originX + gridSide, originY + gridSide)
                ),
                topLeft = Offset(originX - cell * 0.06f, originY - cell * 0.06f),
                size = Size(gridSide + cell * 0.12f, gridSide + cell * 0.12f),
                cornerRadius = CornerRadius(cell * 0.28f, cell * 0.28f)
            )

            // 2. 52 Outer Track Cells (Raised Beveled 2.5D Tiles)
            val startMap = mapOf(
                0 to (PlayerColor.RED to 0f),
                13 to (PlayerColor.GREEN to 90f),
                26 to (PlayerColor.YELLOW to 180f),
                39 to (PlayerColor.BLUE to 270f)
            )
            val entryMap = mapOf(
                50 to (PlayerColor.RED to 0f),
                11 to (PlayerColor.GREEN to 90f),
                24 to (PlayerColor.YELLOW to 180f),
                37 to (PlayerColor.BLUE to 270f)
            )

            LudoBoardGeometry.OUTER_TRACK.forEachIndexed { idx, coord ->
                val tx = originX + (coord.col + 0.04f) * cell
                val ty = originY + (coord.row + 0.04f) * cell
                val tw = cell * 0.92f
                val cr = CornerRadius(cell * 0.13f, cell * 0.13f)

                val startSpec = startMap[idx]
                val isStar = idx in LudoBoardGeometry.STAR_TRACK_INDICES

                val tileBrush = when {
                    startSpec != null -> {
                        val sColor = studioColorFor(startSpec.first)
                        Brush.linearGradient(
                            colors = listOf(sColor.highlight, sColor.mid, sColor.deep),
                            start = Offset(tx, ty),
                            end = Offset(tx + tw, ty + tw)
                        )
                    }
                    isStar -> Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFDF2), Color(0xFFFAF0CC), Color(0xFFEBDBA5)),
                        start = Offset(tx, ty),
                        end = Offset(tx + tw, ty + tw)
                    )
                    else -> Brush.linearGradient(
                        colors = listOf(Color.White, Color(0xFFF6F8FC), Color(0xFFE4EBF4)),
                        start = Offset(tx, ty),
                        end = Offset(tx + tw, ty + tw)
                    )
                }
                val borderColor = when {
                    startSpec != null -> studioColorFor(startSpec.first).outline
                    isStar -> Color(0xFFCFA03D)
                    else -> Color(0xFFB8C4D4)
                }
                val topHighlight = if (startSpec != null) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.85f)

                // Soft cast shadow beneath raised tile
                drawRoundRect(
                    color = Color(0xFF0F172A).copy(alpha = 0.18f),
                    topLeft = Offset(tx + cell * 0.02f, ty + cell * 0.035f),
                    size = Size(tw, tw),
                    cornerRadius = cr
                )
                drawRoundRect(
                    brush = tileBrush,
                    topLeft = Offset(tx, ty),
                    size = Size(tw, tw),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(tx, ty),
                    size = Size(tw, tw),
                    cornerRadius = cr,
                    style = Stroke(width = cell * 0.036f)
                )
                // Top-left bevel highlight line
                drawLine(
                    color = topHighlight,
                    start = Offset(tx + cell * 0.1f, ty + cell * 0.08f),
                    end = Offset(tx + tw - cell * 0.1f, ty + cell * 0.08f),
                    strokeWidth = cell * 0.028f,
                    cap = StrokeCap.Round
                )

                val cx = originX + (coord.col + 0.5f) * cell
                val cy = originY + (coord.row + 0.5f) * cell

                if (startSpec != null) {
                    drawBeveledArrowMarker(cx, cy, cell * 0.28f, startSpec.second, Color.White, Color.Black.copy(alpha = 0.28f))
                } else if (isStar) {
                    drawMetallicFivePointStar(
                        center = Offset(cx, cy),
                        outerRadius = cell * 0.31f,
                        innerRadius = cell * 0.135f
                    )
                }

                val entrySpec = entryMap[idx]
                if (entrySpec != null) {
                    drawBeveledArrowMarker(
                        cx = cx,
                        cy = cy,
                        size = cell * 0.22f,
                        rotationDeg = entrySpec.second,
                        color = studioColorFor(entrySpec.first).mid,
                        shadowColor = Color(0xFF0F172A).copy(alpha = 0.2f)
                    )
                }
            }

            // 3. 4 Colored Home Columns (Raised Beveled Player Tiles + Subtle Homeward Chevrons)
            LudoBoardGeometry.HOME_COLUMNS.forEach { (color, coords) ->
                val spec = studioColorFor(color)
                val homeRot = when (color) {
                    PlayerColor.RED -> 0f
                    PlayerColor.GREEN -> 90f
                    PlayerColor.YELLOW -> 180f
                    PlayerColor.BLUE -> 270f
                }
                coords.forEach { coord ->
                    val tx = originX + (coord.col + 0.04f) * cell
                    val ty = originY + (coord.row + 0.04f) * cell
                    val tw = cell * 0.92f
                    val cx = originX + (coord.col + 0.5f) * cell
                    val cy = originY + (coord.row + 0.5f) * cell
                    val cr = CornerRadius(cell * 0.13f, cell * 0.13f)

                    drawRoundRect(
                        color = Color(0xFF0F172A).copy(alpha = 0.22f),
                        topLeft = Offset(tx + cell * 0.02f, ty + cell * 0.035f),
                        size = Size(tw, tw),
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(spec.highlight, spec.mid, spec.deep),
                            start = Offset(tx, ty),
                            end = Offset(tx + tw, ty + tw)
                        ),
                        topLeft = Offset(tx, ty),
                        size = Size(tw, tw),
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        color = spec.outline,
                        topLeft = Offset(tx, ty),
                        size = Size(tw, tw),
                        cornerRadius = cr,
                        style = Stroke(width = cell * 0.036f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.36f),
                        start = Offset(tx + cell * 0.1f, ty + cell * 0.08f),
                        end = Offset(tx + tw - cell * 0.1f, ty + cell * 0.08f),
                        strokeWidth = cell * 0.028f,
                        cap = StrokeCap.Round
                    )
                    rotate(degrees = homeRot, pivot = Offset(cx, cy)) {
                        val chevron = Path().apply {
                            moveTo(cx - cell * 0.09f, cy - cell * 0.14f)
                            lineTo(cx + cell * 0.10f, cy)
                            lineTo(cx - cell * 0.09f, cy + cell * 0.14f)
                        }
                        drawPath(
                            path = chevron,
                            color = Color.White.copy(alpha = 0.28f),
                            style = Stroke(
                                width = cell * 0.062f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }

            // 4. 4 Layered 6x6 Home Yards
            val yardOrigins = mapOf(
                PlayerColor.RED to Pair(0f, 0f),
                PlayerColor.GREEN to Pair(9f, 0f),
                PlayerColor.YELLOW to Pair(9f, 9f),
                PlayerColor.BLUE to Pair(0f, 9f)
            )
            yardOrigins.forEach { (color, gridXY) ->
                val x = originX + (gridXY.first + 0.045f) * cell
                val y = originY + (gridXY.second + 0.045f) * cell
                val yardSize = cell * 5.91f
                val spec = studioColorFor(color)
                val isCurrentTurn = activePlayer.color == color
                val isControllingPartnerYard =
                    gameState.mode == GameMode.TEAM_2V2 &&
                        !isCurrentTurn &&
                        color in controllableColors &&
                        (gameState.tokens[activePlayer.color]?.all { it.progress == 56 } == true)

                // Slab drop shadow
                drawRoundRect(
                    color = Color(0xFF091022).copy(alpha = 0.28f),
                    topLeft = Offset(x + cell * 0.025f, y + cell * 0.065f),
                    size = Size(yardSize, yardSize),
                    cornerRadius = CornerRadius(cell * 0.34f, cell * 0.34f)
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(spec.highlight.copy(alpha = 0.92f), spec.mid, spec.deep),
                        start = Offset(x, y),
                        end = Offset(x + yardSize, y + yardSize)
                    ),
                    topLeft = Offset(x, y),
                    size = Size(yardSize, yardSize),
                    cornerRadius = CornerRadius(cell * 0.34f, cell * 0.34f)
                )
                // Glossy top-left corner sheen
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                        start = Offset(x, y),
                        end = Offset(x + yardSize * 0.55f, y + yardSize * 0.55f)
                    ),
                    topLeft = Offset(x, y),
                    size = Size(yardSize, yardSize),
                    cornerRadius = CornerRadius(cell * 0.34f, cell * 0.34f)
                )
                drawRoundRect(
                    color = when {
                        isCurrentTurn -> LudoPalette.GoldAccent
                        isControllingPartnerYard -> Color(0xFF5EEAD4)
                        else -> spec.outline
                    },
                    topLeft = Offset(x, y),
                    size = Size(yardSize, yardSize),
                    cornerRadius = CornerRadius(cell * 0.34f, cell * 0.34f),
                    style = Stroke(width = if (isCurrentTurn || isControllingPartnerYard) cell * 0.115f else cell * 0.055f)
                )
                // Inner bevel rim
                drawRoundRect(
                    color = when {
                        isCurrentTurn -> Color(0xFFFEF08A).copy(alpha = 0.58f)
                        isControllingPartnerYard -> Color(0xFF5EEAD4).copy(alpha = 0.58f)
                        else -> Color.White.copy(alpha = 0.32f)
                    },
                    topLeft = Offset(x + cell * 0.1f, y + cell * 0.1f),
                    size = Size(yardSize - cell * 0.2f, yardSize - cell * 0.2f),
                    cornerRadius = CornerRadius(cell * 0.26f, cell * 0.26f),
                    style = Stroke(width = cell * 0.038f)
                )

                // Raised Ivory Token Platform
                val innerPad = cell * 0.80f
                val innerSide = yardSize - innerPad * 2f
                drawRoundRect(
                    color = Color(0xFF071022).copy(alpha = 0.32f),
                    topLeft = Offset(x + innerPad + cell * 0.03f, y + innerPad + cell * 0.06f),
                    size = Size(innerSide, innerSide),
                    cornerRadius = CornerRadius(cell * 0.52f, cell * 0.52f)
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, Color(0xFFF8FAFC), Color(0xFFEAEFF6)),
                        start = Offset(x + innerPad, y + innerPad),
                        end = Offset(x + innerPad + innerSide, y + innerPad + innerSide)
                    ),
                    topLeft = Offset(x + innerPad, y + innerPad),
                    size = Size(innerSide, innerSide),
                    cornerRadius = CornerRadius(cell * 0.52f, cell * 0.52f)
                )
                drawRoundRect(
                    color = spec.deep,
                    topLeft = Offset(x + innerPad, y + innerPad),
                    size = Size(innerSide, innerSide),
                    cornerRadius = CornerRadius(cell * 0.52f, cell * 0.52f),
                    style = Stroke(width = cell * 0.048f)
                )

                // Sculpted Concave Token Sockets
                LudoBoardGeometry.YARD_SLOTS.getValue(color).forEach { slot ->
                    val sx = originX + (slot.col + 0.5f) * cell
                    val sy = originY + (slot.row + 0.5f) * cell
                    drawCircle(
                        color = spec.mid.copy(alpha = 0.16f),
                        radius = cell * 0.54f,
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = spec.mid,
                        radius = cell * 0.54f,
                        center = Offset(sx, sy),
                        style = Stroke(width = cell * 0.062f)
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFCFD8E5), Color(0xFFEEF2F7), Color.White),
                            start = Offset(sx - cell * 0.35f, sy - cell * 0.35f),
                            end = Offset(sx + cell * 0.35f, sy + cell * 0.35f)
                        ),
                        radius = cell * 0.41f,
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = LudoPalette.SoftGold.copy(alpha = 0.45f),
                        radius = cell * 0.32f,
                        center = Offset(sx, sy),
                        style = Stroke(width = cell * 0.025f)
                    )
                }
            }

            // 5. Center 3x3 Finishing Triangles + Layered Gold Medallion
            val centerLeft = originX + 6f * cell
            val centerTop = originY + 6f * cell
            val centerRight = originX + 9f * cell
            val centerBottom = originY + 9f * cell
            val centerMidX = originX + 7.5f * cell
            val centerMidY = originY + 7.5f * cell

            val triangles = listOf(
                PlayerColor.RED to listOf(Offset(centerLeft, centerTop), Offset(centerMidX, centerMidY), Offset(centerLeft, centerBottom)),
                PlayerColor.GREEN to listOf(Offset(centerLeft, centerTop), Offset(centerRight, centerTop), Offset(centerMidX, centerMidY)),
                PlayerColor.YELLOW to listOf(Offset(centerRight, centerTop), Offset(centerRight, centerBottom), Offset(centerMidX, centerMidY)),
                PlayerColor.BLUE to listOf(Offset(centerLeft, centerBottom), Offset(centerRight, centerBottom), Offset(centerMidX, centerMidY))
            )
            triangles.forEach { (pColor, pts) ->
                val spec = studioColorFor(pColor)
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    lineTo(pts[1].x, pts[1].y)
                    lineTo(pts[2].x, pts[2].y)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(spec.highlight, spec.mid, spec.deep),
                        start = Offset(centerLeft, centerTop),
                        end = Offset(centerRight, centerBottom)
                    )
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = cell * 0.055f, join = StrokeJoin.Round)
                )
            }
            drawRect(
                brush = goldBezelBrush,
                topLeft = Offset(centerLeft + cell * 0.03f, centerTop + cell * 0.03f),
                size = Size(cell * 2.94f, cell * 2.94f),
                style = Stroke(width = cell * 0.065f)
            )

            // Raised Centerpiece Crown Medallion
            drawCircle(
                color = Color(0xFF050B18).copy(alpha = 0.54f),
                radius = cell * 0.69f,
                center = Offset(centerMidX + cell * 0.02f, centerMidY + cell * 0.065f)
            )
            drawCircle(
                brush = goldBezelBrush,
                radius = cell * 0.67f,
                center = Offset(centerMidX, centerMidY)
            )
            drawCircle(
                color = Color(0xFF5E4008),
                radius = cell * 0.67f,
                center = Offset(centerMidX, centerMidY),
                style = Stroke(width = cell * 0.032f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF345BA3), Color(0xFF172D59), Color(0xFF091329)),
                    center = Offset(centerMidX - cell * 0.14f, centerMidY - cell * 0.18f),
                    radius = cell * 0.68f
                ),
                radius = cell * 0.54f,
                center = Offset(centerMidX, centerMidY)
            )
            drawCircle(
                color = Color(0xFFF4C45E).copy(alpha = 0.42f),
                radius = cell * 0.46f,
                center = Offset(centerMidX, centerMidY),
                style = Stroke(width = cell * 0.02f)
            )
            listOf(0.0, 45.0, 90.0, 135.0).forEach { deg ->
                val rad = deg * PI / 180.0
                val dx = (cos(rad) * cell * 0.42f).toFloat()
                val dy = (sin(rad) * cell * 0.42f).toFloat()
                drawLine(
                    color = Color(0xFFF4C45E).copy(alpha = 0.18f),
                    start = Offset(centerMidX - dx, centerMidY - dy),
                    end = Offset(centerMidX + dx, centerMidY + dy),
                    strokeWidth = cell * 0.018f
                )
            }
            drawCrownEmblem(
                center = Offset(centerMidX, centerMidY + cell * 0.02f),
                scale = cell * 2.22f,
                jewelColor = Color(0xFFE52D3C)
            )

            // 6. Premium 2.5D Glossy Ludo Pawns
            val sortedTargets = animatedTargets.sortedWith(
                compareBy<AnimatedPawnTarget> {
                    when {
                        it.isFinishCelebrating -> 4
                        it.isSelectedOrMoving -> 3
                        it.isValid -> 2
                        it.isCapturedBurst -> 1
                        else -> 0
                    }
                }.thenBy { it.animRow }
            )

            val nextHits = mutableListOf<RenderedToken>()

            sortedTargets.forEach { target ->
                val cx = originX + (target.animCol + 0.5f) * cell
                val cy = originY + (target.animRow + 0.5f) * cell
                val s = cell * target.animScale
                val spec = studioColorFor(target.color)
                val bounceY = when {
                    target.isFinishCelebrating && animationsEnabled -> -s * 0.22f * sin(finishProgress * PI).toFloat()
                    target.isValid -> -s * 0.16f * effectiveBounce
                    else -> s * target.hopLiftFactor
                }
                val shadowScale = when {
                    target.isValid -> 1f - 0.24f * effectiveBounce
                    target.hopLiftFactor < 0f -> 0.85f
                    else -> 1f
                }
                val shadowOpacity = if (target.isValid) 0.42f - 0.16f * effectiveBounce else 0.42f

                // Golden ground halo beneath every legally movable pawn
                if (target.isValid) {
                    drawOval(
                        color = Color(0xFFF4C45E).copy(alpha = 0.28f),
                        topLeft = Offset(cx - s * 0.42f, cy + s * 0.15f),
                        size = Size(s * 0.84f, s * 0.28f)
                    )
                    drawOval(
                        color = Color(0xFFFEF08A).copy(alpha = 0.72f),
                        topLeft = Offset(cx - s * 0.42f, cy + s * 0.15f),
                        size = Size(s * 0.84f, s * 0.28f),
                        style = Stroke(width = s * 0.026f)
                    )
                }

                // Selection aura when selected / gliding
                if (target.isSelectedOrMoving) {
                    drawOval(
                        color = spec.mid.copy(alpha = 0.28f),
                        topLeft = Offset(cx - s * 0.42f, cy + s * 0.12f),
                        size = Size(s * 0.84f, s * 0.32f)
                    )
                }

                // Subtle home-path entry shimmer (distinct from full Token Finish Celebration)
                if (target.isArrival) {
                    drawCircle(
                        color = spec.highlight.copy(alpha = 0.78f),
                        radius = s * 0.45f,
                        center = Offset(cx, cy),
                        style = Stroke(width = s * 0.068f)
                    )
                }

                // Special Token Finish Celebration Sunburst + Confetti + Star Particles
                if (target.isFinishCelebrating && finishProgress > 0f) {
                    val burstAlpha = (1f - finishProgress).coerceIn(0f, 1f)
                    val burstRadius = cell * (0.65f + finishProgress * 1.15f)
                    drawCircle(
                        color = Color(0xFFF4C45E).copy(alpha = 0.28f * burstAlpha),
                        radius = burstRadius,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xFFFEF08A).copy(alpha = 0.92f * burstAlpha),
                        radius = burstRadius * 0.78f,
                        center = Offset(cx, cy),
                        style = Stroke(width = cell * 0.085f)
                    )
                    val particleColors = listOf(
                        Color(0xFFF4C45E),
                        Color(0xFF20B981),
                        Color(0xFF358CEB),
                        Color(0xFFE74750),
                        Color(0xFFFEF08A)
                    )
                    for (pIdx in 0 until 10) {
                        val angle = (2.0 * PI * pIdx / 10.0) - PI / 2.0
                        val dist = cell * (0.45f + finishProgress * 1.45f)
                        val px = cx + (cos(angle) * dist).toFloat()
                        val py = cy + (sin(angle) * dist).toFloat()
                        val pColor = particleColors[pIdx % particleColors.size].copy(alpha = burstAlpha)
                        if (pIdx % 2 == 0) {
                            val starPath = buildStarPath(Offset(px, py), cell * 0.17f, cell * 0.075f)
                            drawPath(path = starPath, color = pColor)
                        } else {
                            rotate(degrees = finishProgress * 180f + pIdx * 24f, pivot = Offset(px, py)) {
                                drawRoundRect(
                                    color = pColor,
                                    topLeft = Offset(px - cell * 0.09f, py - cell * 0.055f),
                                    size = Size(cell * 0.18f, cell * 0.11f),
                                    cornerRadius = CornerRadius(cell * 0.02f, cell * 0.02f)
                                )
                            }
                        }
                    }
                }

                // Capture burst ring
                if (target.isCapturedBurst) {
                    drawCircle(
                        color = Color(0xFFF87171).copy(alpha = 0.9f),
                        radius = s * 0.50f,
                        center = Offset(cx, cy),
                        style = Stroke(width = s * 0.085f)
                    )
                }

                drawPremium25DPawn(
                    shadowAnchor = Offset(cx, cy),
                    pawnCenter = Offset(cx, cy + bounceY),
                    s = s,
                    playerColor = target.color,
                    alpha = if (target.isCapturedBurst) 0.34f else 1f,
                    shadowScale = shadowScale,
                    shadowBaseAlpha = shadowOpacity
                )

                // Rotating Golden Crown directly above every legally movable pawn's head
                if (target.isValid) {
                    drawRotatingGoldenCrown(
                        center = Offset(cx, cy + bounceY - s * 0.575f),
                        s = s,
                        rotationDeg = effectiveCrownRotation,
                        isRecommended = target.isRecommended
                    )
                }

                nextHits.add(
                    RenderedToken(
                        id = target.id,
                        color = target.color,
                        centerPx = Offset(cx, cy + bounceY * 0.5f),
                        radiusPx = s * 0.44f,
                        isValid = target.isValid,
                        isRecommended = target.isRecommended
                    )
                )
            }

            hitTargets = nextHits
        }
    }
}

private fun DrawScope.drawPremium25DPawn(
    shadowAnchor: Offset,
    pawnCenter: Offset,
    s: Float,
    playerColor: PlayerColor,
    alpha: Float,
    shadowScale: Float = 1f,
    shadowBaseAlpha: Float = 0.42f
) {
    val cx = pawnCenter.x
    val cy = pawnCenter.y
    val spec = studioColorFor(playerColor)
    val highlight = spec.highlight.copy(alpha = alpha)
    val mid = spec.mid.copy(alpha = alpha)
    val deep = spec.deep.copy(alpha = alpha)
    val rimBounce = spec.rimBounce.copy(alpha = alpha)
    val outline = spec.outline.copy(alpha = alpha)

    // 1. Soft Directional Contact Shadow (anchored on the tile while pawn bounces)
    val sw = s * 0.68f * shadowScale
    val sh = s * 0.24f * shadowScale
    drawOval(
        color = Color(0xFF060C1C).copy(alpha = shadowBaseAlpha * alpha),
        topLeft = Offset(shadowAnchor.x + s * 0.025f - sw / 2f, shadowAnchor.y + s * 0.305f - sh / 2f),
        size = Size(sw, sh)
    )

    // 2. 2.5D Pedestal Thickness Lip
    val footLipPath = Path().apply {
        moveTo(cx - s * 0.295f, cy + s * 0.22f)
        cubicTo(cx - s * 0.295f, cy + s * 0.295f, cx - s * 0.165f, cy + s * 0.355f, cx, cy + s * 0.355f)
        cubicTo(cx + s * 0.165f, cy + s * 0.355f, cx + s * 0.295f, cy + s * 0.295f, cx + s * 0.295f, cy + s * 0.22f)
        lineTo(cx + s * 0.295f, cy + s * 0.175f)
        cubicTo(cx + s * 0.295f, cy + s * 0.245f, cx + s * 0.165f, cy + s * 0.30f, cx, cy + s * 0.30f)
        cubicTo(cx - s * 0.165f, cy + s * 0.30f, cx - s * 0.295f, cy + s * 0.245f, cx - s * 0.295f, cy + s * 0.175f)
        close()
    }
    drawPath(
        path = footLipPath,
        color = Color.White.copy(alpha = 0.88f * alpha),
        style = Stroke(width = s * 0.042f, join = StrokeJoin.Round)
    )
    drawPath(path = footLipPath, color = outline)

    // 3. Sculpted Tapered Pawn Body + Pedestal Skirt
    val bodyPath = Path().apply {
        moveTo(cx - s * 0.295f, cy + s * 0.205f)
        cubicTo(cx - s * 0.295f, cy + s * 0.125f, cx - s * 0.195f, cy + s * 0.068f, cx - s * 0.145f, cy - s * 0.032f)
        cubicTo(cx - s * 0.12f, cy - s * 0.082f, cx - s * 0.105f, cy - s * 0.105f, cx - s * 0.105f, cy - s * 0.132f)
        lineTo(cx + s * 0.105f, cy - s * 0.132f)
        cubicTo(cx + s * 0.105f, cy - s * 0.105f, cx + s * 0.12f, cy - s * 0.082f, cx + s * 0.145f, cy - s * 0.032f)
        cubicTo(cx + s * 0.195f, cy + s * 0.068f, cx + s * 0.295f, cy + s * 0.125f, cx + s * 0.295f, cy + s * 0.205f)
        cubicTo(cx + s * 0.295f, cy + s * 0.268f, cx + s * 0.165f, cy + s * 0.312f, cx, cy + s * 0.312f)
        cubicTo(cx - s * 0.165f, cy + s * 0.312f, cx - s * 0.295f, cy + s * 0.268f, cx - s * 0.295f, cy + s * 0.205f)
        close()
    }

    val bodyBrush = Brush.linearGradient(
        colors = listOf(deep, highlight, mid, deep, rimBounce),
        start = Offset(cx - s * 0.295f, cy - s * 0.06f),
        end = Offset(cx + s * 0.295f, cy + s * 0.24f)
    )

    drawPath(
        path = bodyPath,
        color = Color.White.copy(alpha = 0.88f * alpha),
        style = Stroke(width = s * 0.044f, join = StrokeJoin.Round)
    )
    drawPath(path = bodyPath, brush = bodyBrush)
    drawPath(
        path = bodyPath,
        color = outline,
        style = Stroke(width = s * 0.03f, join = StrokeJoin.Round)
    )

    // Pedestal Bevel Arc & Left Flank Specular Ribbon
    val baseRim = Path().apply {
        moveTo(cx - s * 0.22f, cy + s * 0.215f)
        cubicTo(cx - s * 0.12f, cy + s * 0.258f, cx + s * 0.12f, cy + s * 0.258f, cx + s * 0.22f, cy + s * 0.215f)
    }
    drawPath(
        path = baseRim,
        color = Color.White.copy(alpha = 0.52f * alpha),
        style = Stroke(width = s * 0.025f, cap = StrokeCap.Round)
    )

    val flankHighlight = Path().apply {
        moveTo(cx - s * 0.168f, cy + s * 0.17f)
        cubicTo(cx - s * 0.14f, cy + s * 0.085f, cx - s * 0.085f, cy + s * 0.005f, cx - s * 0.062f, cy - s * 0.085f)
    }
    drawPath(
        path = flankHighlight,
        color = Color.White.copy(alpha = 0.44f * alpha),
        style = Stroke(width = s * 0.038f, cap = StrokeCap.Round)
    )

    // 4. Stepped Torus Neck Collar
    drawOval(
        brush = bodyBrush,
        topLeft = Offset(cx - s * 0.155f, cy - s * 0.158f),
        size = Size(s * 0.31f, s * 0.096f)
    )
    drawOval(
        color = outline,
        topLeft = Offset(cx - s * 0.155f, cy - s * 0.158f),
        size = Size(s * 0.31f, s * 0.096f),
        style = Stroke(width = s * 0.026f)
    )

    // 5. Smooth 3D-Look Spherical Head
    val headCenter = Offset(cx, cy - s * 0.24f)
    val headRadius = s * 0.182f
    val headBrush = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.94f * alpha), highlight, mid, deep, rimBounce),
        center = Offset(cx - s * 0.065f, cy - s * 0.32f),
        radius = headRadius * 1.85f
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.90f * alpha),
        radius = headRadius,
        center = headCenter,
        style = Stroke(width = s * 0.044f)
    )
    drawCircle(
        brush = headBrush,
        radius = headRadius,
        center = headCenter
    )
    drawCircle(
        color = outline,
        radius = headRadius,
        center = headCenter,
        style = Stroke(width = s * 0.028f)
    )

    // 6. Specular Crescent & Pinpoint Glint Dot on Head
    rotate(degrees = -26f, pivot = Offset(cx - s * 0.062f, cy - s * 0.305f)) {
        drawOval(
            color = Color.White.copy(alpha = 0.72f * alpha),
            topLeft = Offset(cx - s * 0.130f, cy - s * 0.343f),
            size = Size(s * 0.136f, s * 0.076f)
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.92f * alpha),
        radius = s * 0.021f,
        center = Offset(cx - s * 0.085f, cy - s * 0.322f)
    )
}

private fun DrawScope.drawCrownEmblem(
    center: Offset,
    scale: Float,
    jewelColor: Color
) {
    val cx = center.x
    val cy = center.y
    val goldOutline = Color(0xFF5E4008)
    val goldBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFEF08A), Color(0xFFF4C45E), Color(0xFFB88114)),
        start = Offset(cx - scale * 0.12f, cy - scale * 0.12f),
        end = Offset(cx + scale * 0.12f, cy + scale * 0.12f)
    )
    val body = Path().apply {
        moveTo(cx - scale * 0.11f, cy + scale * 0.06f)
        lineTo(cx - scale * 0.135f, cy - scale * 0.055f)
        lineTo(cx - scale * 0.058f, cy - scale * 0.004f)
        lineTo(cx, cy - scale * 0.11f)
        lineTo(cx + scale * 0.058f, cy - scale * 0.004f)
        lineTo(cx + scale * 0.135f, cy - scale * 0.055f)
        lineTo(cx + scale * 0.11f, cy + scale * 0.06f)
        close()
    }
    drawPath(path = body, brush = goldBrush)
    drawPath(path = body, color = goldOutline, style = Stroke(width = scale * 0.013f, join = StrokeJoin.Round))
    drawRoundRect(
        brush = goldBrush,
        topLeft = Offset(cx - scale * 0.11f, cy + scale * 0.058f),
        size = Size(scale * 0.22f, scale * 0.036f),
        cornerRadius = CornerRadius(scale * 0.012f, scale * 0.012f)
    )
    drawRoundRect(
        color = goldOutline,
        topLeft = Offset(cx - scale * 0.11f, cy + scale * 0.058f),
        size = Size(scale * 0.22f, scale * 0.036f),
        cornerRadius = CornerRadius(scale * 0.012f, scale * 0.012f),
        style = Stroke(width = scale * 0.012f)
    )
    drawCircle(color = Color(0xFFFEF08A), radius = scale * 0.019f, center = Offset(cx - scale * 0.135f, cy - scale * 0.058f))
    drawCircle(color = Color(0xFFFEF08A), radius = scale * 0.022f, center = Offset(cx, cy - scale * 0.112f))
    drawCircle(color = Color(0xFFFEF08A), radius = scale * 0.019f, center = Offset(cx + scale * 0.135f, cy - scale * 0.058f))
    drawCircle(color = jewelColor, radius = scale * 0.02f, center = Offset(cx, cy + scale * 0.022f))
    drawCircle(color = Color(0xFF2178E6), radius = scale * 0.014f, center = Offset(cx - scale * 0.055f, cy + scale * 0.032f))
    drawCircle(color = Color(0xFF14B877), radius = scale * 0.014f, center = Offset(cx + scale * 0.055f, cy + scale * 0.032f))
}

private fun DrawScope.drawRotatingGoldenCrown(
    center: Offset,
    s: Float,
    rotationDeg: Float,
    isRecommended: Boolean
) {
    val cx = center.x
    val cy = center.y
    val goldOutline = Color(0xFF713F12)
    val goldBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFEF08A), Color(0xFFF4C45E), Color(0xFFB88114)),
        start = Offset(cx - s * 0.11f, cy - s * 0.11f),
        end = Offset(cx + s * 0.11f, cy + s * 0.10f)
    )

    val crownBody = Path().apply {
        moveTo(cx - s * 0.105f, cy + s * 0.06f)
        lineTo(cx - s * 0.13f, cy - s * 0.06f)
        lineTo(cx - s * 0.055f, cy - s * 0.002f)
        lineTo(cx, cy - s * 0.114f)
        lineTo(cx + s * 0.055f, cy - s * 0.002f)
        lineTo(cx + s * 0.13f, cy - s * 0.06f)
        lineTo(cx + s * 0.105f, cy + s * 0.06f)
        close()
    }

    rotate(degrees = rotationDeg, pivot = center) {
        drawPath(
            path = crownBody,
            color = Color.White,
            style = Stroke(width = s * 0.04f, join = StrokeJoin.Round)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - s * 0.105f, cy + s * 0.056f),
            size = Size(s * 0.21f, s * 0.038f),
            cornerRadius = CornerRadius(s * 0.014f, s * 0.014f),
            style = Stroke(width = s * 0.034f)
        )

        drawPath(path = crownBody, brush = goldBrush)
        drawPath(
            path = crownBody,
            color = goldOutline,
            style = Stroke(width = s * 0.022f, join = StrokeJoin.Round)
        )

        drawRoundRect(
            brush = goldBrush,
            topLeft = Offset(cx - s * 0.105f, cy + s * 0.056f),
            size = Size(s * 0.21f, s * 0.038f),
            cornerRadius = CornerRadius(s * 0.014f, s * 0.014f)
        )
        drawRoundRect(
            color = goldOutline,
            topLeft = Offset(cx - s * 0.105f, cy + s * 0.056f),
            size = Size(s * 0.21f, s * 0.038f),
            cornerRadius = CornerRadius(s * 0.014f, s * 0.014f),
            style = Stroke(width = s * 0.02f)
        )

        listOf(
            Offset(cx - s * 0.13f, cy - s * 0.062f) to s * 0.023f,
            Offset(cx, cy - s * 0.116f) to s * 0.026f,
            Offset(cx + s * 0.13f, cy - s * 0.062f) to s * 0.023f
        ).forEach { (pt, r) ->
            drawCircle(color = Color(0xFFFEF08A), radius = r, center = pt)
            drawCircle(color = goldOutline, radius = r, center = pt, style = Stroke(width = s * 0.015f))
        }

        drawCircle(
            color = if (isRecommended) Color.White else Color(0xFFD92B3A),
            radius = s * 0.024f,
            center = Offset(cx, cy + s * 0.018f)
        )
        drawCircle(
            color = goldOutline,
            radius = s * 0.024f,
            center = Offset(cx, cy + s * 0.018f),
            style = Stroke(width = s * 0.011f)
        )
        drawCircle(color = Color(0xFF2574D9), radius = s * 0.016f, center = Offset(cx - s * 0.058f, cy + s * 0.03f))
        drawCircle(color = Color(0xFF16A36E), radius = s * 0.016f, center = Offset(cx + s * 0.058f, cy + s * 0.03f))
    }
}

private fun DrawScope.drawBeveledArrowMarker(
    cx: Float,
    cy: Float,
    size: Float,
    rotationDeg: Float,
    color: Color,
    shadowColor: Color
) {
    rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
        val shadowPath = Path().apply {
            moveTo(cx - size * 0.65f, cy + size * 0.09f)
            lineTo(cx + size * 0.45f, cy + size * 0.09f)
            moveTo(cx + size * 0.06f, cy - size * 0.41f)
            lineTo(cx + size * 0.60f, cy + size * 0.09f)
            lineTo(cx + size * 0.06f, cy + size * 0.59f)
        }
        drawPath(
            path = shadowPath,
            color = shadowColor,
            style = Stroke(width = size * 0.30f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val path = Path().apply {
            moveTo(cx - size * 0.65f, cy)
            lineTo(cx + size * 0.45f, cy)
            moveTo(cx + size * 0.06f, cy - size * 0.50f)
            lineTo(cx + size * 0.60f, cy)
            lineTo(cx + size * 0.06f, cy + size * 0.50f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = size * 0.27f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawMetallicFivePointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float
) {
    val shadowCenter = Offset(center.x + outerRadius * 0.05f, center.y + outerRadius * 0.1f)
    val shadowPath = buildStarPath(shadowCenter, outerRadius, innerRadius)
    drawPath(path = shadowPath, color = Color(0xFF713F12).copy(alpha = 0.3f))

    val starPath = buildStarPath(center, outerRadius, innerRadius)
    drawPath(
        path = starPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFF4C45E), Color(0xFFB88114)),
            start = Offset(center.x - outerRadius, center.y - outerRadius),
            end = Offset(center.x + outerRadius, center.y + outerRadius)
        )
    )
    drawPath(
        path = starPath,
        color = Color(0xFF8C5E08),
        style = Stroke(width = outerRadius * 0.09f, join = StrokeJoin.Round)
    )
    val gleamPath = buildStarPath(Offset(center.x, center.y - outerRadius * 0.03f), outerRadius * 0.6f, innerRadius * 0.58f)
    drawPath(path = gleamPath, color = Color.White.copy(alpha = 0.38f))
}

private fun buildStarPath(center: Offset, outerRadius: Float, innerRadius: Float): Path {
    val path = Path()
    for (i in 0 until 10) {
        val angle = i * PI / 5.0 - PI / 2.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
