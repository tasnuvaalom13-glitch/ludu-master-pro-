package com.ludomaster.pro.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.ui.theme.LudoPalette
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(600),
        label = "splashAlpha"
    )

    LaunchedEffect(Unit) {
        started = true
        delay(1700L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LudoPalette.TabletopDark)
            .clickable { onFinished() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LudoCrestEmblem(modifier = Modifier.size(116.dp))
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "LUDO MASTER PRO",
                style = MaterialTheme.typography.headlineLarge,
                color = LudoPalette.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Premium 2D Edition · Offline Arena",
                style = MaterialTheme.typography.bodyMedium,
                color = LudoPalette.GoldAccent
            )
            Spacer(modifier = Modifier.height(28.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(180.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = LudoPalette.GoldAccent,
                trackColor = LudoPalette.CardElevated
            )
        }
    }
}

@Composable
fun LudoCrestEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        drawRoundRect(
            color = LudoPalette.CardSurface,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.22f, h * 0.22f)
        )

        val triangles = listOf(
            LudoPalette.Green to listOf(Offset(cx, h * 0.14f), Offset(w * 0.66f, h * 0.36f), Offset(w * 0.34f, h * 0.36f)),
            LudoPalette.Yellow to listOf(Offset(w * 0.86f, cy), Offset(w * 0.64f, h * 0.66f), Offset(w * 0.64f, h * 0.34f)),
            LudoPalette.Blue to listOf(Offset(cx, h * 0.86f), Offset(w * 0.34f, h * 0.64f), Offset(w * 0.66f, h * 0.64f)),
            LudoPalette.Red to listOf(Offset(w * 0.14f, cy), Offset(w * 0.36f, h * 0.34f), Offset(w * 0.36f, h * 0.66f))
        )

        triangles.forEach { (color, pts) ->
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                lineTo(pts[2].x, pts[2].y)
                close()
            }
            drawPath(path, color = color)
        }

        drawCircle(color = LudoPalette.BoardIvory, radius = w * 0.17f, center = Offset(cx, cy))
        drawCircle(color = LudoPalette.GoldAccent, radius = w * 0.09f, center = Offset(cx, cy))
    }
}
