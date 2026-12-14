package com.ludomaster.pro.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ludomaster.pro.data.AvatarImageStorage
import com.ludomaster.pro.domain.MAX_PLAYER_NAME_LENGTH
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.defaultSeatAvatarId
import com.ludomaster.pro.domain.defaultSeatName
import com.ludomaster.pro.domain.hasDuplicatePlayerName
import com.ludomaster.pro.domain.isDraftNameBlank
import com.ludomaster.pro.domain.limitDraftPlayerName
import com.ludomaster.pro.domain.sanitizePlayerName
import com.ludomaster.pro.ui.theme.LudoPalette
import kotlinx.coroutines.launch

data class AvatarCharacterPreset(
    val id: Int,
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val accent: Color
)

val AVATAR_CHARACTER_PRESETS: List<AvatarCharacterPreset> = listOf(
    AvatarCharacterPreset(0, "Royal King", Color(0xFF4C1D95), Color(0xFF1E1B4B), Color(0xFFF4C45E)),
    AvatarCharacterPreset(1, "Queen Aria", Color(0xFF9D174D), Color(0xFF4C0519), Color(0xFFFBBF24)),
    AvatarCharacterPreset(2, "Cyber Ninja", Color(0xFF065F46), Color(0xFF06281E), Color(0xFF34D399)),
    AvatarCharacterPreset(3, "Capt. Blaze", Color(0xFFB91C1C), Color(0xFF450A0A), Color(0xFFFB923C)),
    AvatarCharacterPreset(4, "Nova Star", Color(0xFF5B21B6), Color(0xFF1E1B4B), Color(0xFF38BDF8)),
    AvatarCharacterPreset(5, "Mystic Sage", Color(0xFF1E3A8A), Color(0xFF0F172A), Color(0xFFFACC15)),
    AvatarCharacterPreset(6, "Ace Pilot", Color(0xFF0369A1), Color(0xFF0C2D48), Color(0xFFF59E0B)),
    AvatarCharacterPreset(7, "Jade Striker", Color(0xFF047857), Color(0xFF052E16), Color(0xFF6EE7B7)),
    AvatarCharacterPreset(8, "Sunny Champ", Color(0xFFD97706), Color(0xFF78350F), Color(0xFFFEF08A)),
    AvatarCharacterPreset(9, "Mecha Bot", Color(0xFF334155), Color(0xFF0F172A), Color(0xFF22D3EE)),
    AvatarCharacterPreset(10, "Bengal Tiger", Color(0xFFEA580C), Color(0xFF7C2D12), Color(0xFFFDE047)),
    AvatarCharacterPreset(11, "Shadow Knight", Color(0xFF1D4ED8), Color(0xFF172554), Color(0xFFF4C45E))
)

@Composable
fun PlayerAvatarBadge(
    avatarId: Int,
    sizeDp: Int,
    customAvatarPath: String? = null,
    borderColor: Color = LudoPalette.GoldAccent.copy(alpha = 0.78f),
    modifier: Modifier = Modifier
) {
    val customBitmap by produceState<Bitmap?>(initialValue = null, key1 = customAvatarPath) {
        value = AvatarImageStorage.loadBitmapSafely(customAvatarPath)
    }

    val safeId = ((avatarId % AVATAR_CHARACTER_PRESETS.size) + AVATAR_CHARACTER_PRESETS.size) % AVATAR_CHARACTER_PRESETS.size
    val preset = AVATAR_CHARACTER_PRESETS[safeId]
    val ringWidth = if (sizeDp >= 52) 2.2.dp else if (sizeDp >= 32) 1.6.dp else 1.2.dp

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(preset.bgTop, preset.bgBottom)
                )
            )
            .border(ringWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val loadedBmp = customBitmap
        if (loadedBmp != null) {
            Image(
                bitmap = loadedBmp.asImageBitmap(),
                contentDescription = "Custom player avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            CharacterAvatarCanvas(preset = preset, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CharacterAvatarCanvas(
    preset: AvatarCharacterPreset,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        // Subtle overhead spotlight glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(preset.accent.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx, h * 0.28f),
                radius = w * 0.52f
            ),
            center = Offset(cx, h * 0.28f),
            radius = w * 0.52f
        )

        val skinWarm = Color(0xFFF6C6A5)
        val skinFair = Color(0xFFFFD8C2)
        val skinTan = Color(0xFFD99A73)

        when (preset.id) {
            0 -> {
                // Royal King: crimson cloak, warm face, beard, golden crown
                drawOval(
                    color = Color(0xFF991B1B),
                    topLeft = Offset(w * 0.14f, h * 0.68f),
                    size = Size(w * 0.72f, h * 0.45f)
                )
                drawCircle(color = skinWarm, radius = w * 0.24f, center = Offset(cx, h * 0.50f))
                // Beard
                val beard = Path().apply {
                    moveTo(w * 0.29f, h * 0.53f)
                    quadraticBezierTo(cx, h * 0.80f, w * 0.71f, h * 0.53f)
                    quadraticBezierTo(cx, h * 0.70f, w * 0.29f, h * 0.53f)
                    close()
                }
                drawPath(beard, Color(0xFF451A03))
                // Eyes
                drawCircle(Color(0xFF1E293B), radius = w * 0.032f, center = Offset(w * 0.42f, h * 0.48f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.032f, center = Offset(w * 0.58f, h * 0.48f))
                // Gold Crown
                val crown = Path().apply {
                    moveTo(w * 0.27f, h * 0.34f)
                    lineTo(w * 0.30f, h * 0.16f)
                    lineTo(w * 0.41f, h * 0.26f)
                    lineTo(cx, h * 0.12f)
                    lineTo(w * 0.59f, h * 0.26f)
                    lineTo(w * 0.70f, h * 0.16f)
                    lineTo(w * 0.73f, h * 0.34f)
                    close()
                }
                drawPath(crown, Color(0xFFF4C45E))
                drawCircle(Color(0xFFEF4444), radius = w * 0.036f, center = Offset(cx, h * 0.26f))
            }
            1 -> {
                // Queen Aria: flowing auburn hair, tiara, smile
                drawCircle(color = Color(0xFF581C87), radius = w * 0.34f, center = Offset(cx, h * 0.56f))
                drawOval(color = Color(0xFFBE185D), topLeft = Offset(w * 0.16f, h * 0.70f), size = Size(w * 0.68f, h * 0.40f))
                drawCircle(color = Color(0xFF7C2D12), radius = w * 0.28f, center = Offset(cx, h * 0.47f))
                drawCircle(color = skinFair, radius = w * 0.22f, center = Offset(cx, h * 0.52f))
                // Hair bangs
                drawArc(
                    color = Color(0xFF7C2D12),
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(w * 0.27f, h * 0.28f),
                    size = Size(w * 0.46f, h * 0.26f)
                )
                drawCircle(Color(0xFF1E293B), radius = w * 0.03f, center = Offset(w * 0.42f, h * 0.52f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.03f, center = Offset(w * 0.58f, h * 0.52f))
                drawArc(
                    color = Color(0xFFBE185D),
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.42f, h * 0.55f),
                    size = Size(w * 0.16f, h * 0.10f),
                    style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
                )
                // Tiara
                val tiara = Path().apply {
                    moveTo(w * 0.32f, h * 0.31f)
                    lineTo(w * 0.42f, h * 0.23f)
                    lineTo(cx, h * 0.15f)
                    lineTo(w * 0.58f, h * 0.23f)
                    lineTo(w * 0.68f, h * 0.31f)
                    close()
                }
                drawPath(tiara, Color(0xFFFDE047))
                drawCircle(Color(0xFF38BDF8), radius = w * 0.03f, center = Offset(cx, h * 0.25f))
            }
            2 -> {
                // Cyber Ninja: obsidian hood + glowing mint visor
                drawOval(color = Color(0xFF0F172A), topLeft = Offset(w * 0.15f, h * 0.70f), size = Size(w * 0.70f, h * 0.40f))
                drawCircle(color = Color(0xFF1E293B), radius = w * 0.27f, center = Offset(cx, h * 0.48f))
                drawRoundRect(
                    color = Color(0xFF020617),
                    topLeft = Offset(w * 0.28f, h * 0.39f),
                    size = Size(w * 0.44f, h * 0.14f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawCircle(Color(0xFF34D399), radius = w * 0.042f, center = Offset(w * 0.41f, h * 0.46f))
                drawCircle(Color(0xFF34D399), radius = w * 0.042f, center = Offset(w * 0.59f, h * 0.46f))
                drawRoundRect(
                    color = Color(0xFF94A3B8),
                    topLeft = Offset(w * 0.35f, h * 0.26f),
                    size = Size(w * 0.30f, h * 0.07f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
            }
            3 -> {
                // Captain Blaze: spiky hair, flame crest, heroic armor
                drawOval(color = Color(0xFF7F1D1D), topLeft = Offset(w * 0.14f, h * 0.70f), size = Size(w * 0.72f, h * 0.40f))
                drawCircle(color = skinTan, radius = w * 0.23f, center = Offset(cx, h * 0.52f))
                val hair = Path().apply {
                    moveTo(w * 0.26f, h * 0.45f)
                    lineTo(w * 0.28f, h * 0.24f)
                    lineTo(w * 0.42f, h * 0.29f)
                    lineTo(cx, h * 0.15f)
                    lineTo(w * 0.60f, h * 0.27f)
                    lineTo(w * 0.74f, h * 0.22f)
                    lineTo(w * 0.73f, h * 0.45f)
                    close()
                }
                drawPath(hair, Color(0xFF1F2937))
                drawRoundRect(
                    color = Color(0xFFF97316),
                    topLeft = Offset(w * 0.27f, h * 0.36f),
                    size = Size(w * 0.46f, h * 0.07f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                drawCircle(Color(0xFF0F172A), radius = w * 0.032f, center = Offset(w * 0.42f, h * 0.52f))
                drawCircle(Color(0xFF0F172A), radius = w * 0.032f, center = Offset(w * 0.58f, h * 0.52f))
                drawArc(
                    color = Color.White,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.41f, h * 0.56f),
                    size = Size(w * 0.18f, h * 0.09f),
                    style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
                )
            }
            4 -> {
                // Nova Star: gamer girl headphones & twin buns
                drawOval(color = Color(0xFF312E81), topLeft = Offset(w * 0.16f, h * 0.70f), size = Size(w * 0.68f, h * 0.40f))
                drawCircle(color = Color(0xFF1E1B4B), radius = w * 0.11f, center = Offset(w * 0.27f, h * 0.30f))
                drawCircle(color = Color(0xFF1E1B4B), radius = w * 0.11f, center = Offset(w * 0.73f, h * 0.30f))
                drawCircle(color = skinFair, radius = w * 0.22f, center = Offset(cx, h * 0.51f))
                drawArc(
                    color = Color(0xFF38BDF8),
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(w * 0.21f, h * 0.24f),
                    size = Size(w * 0.58f, h * 0.52f),
                    style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
                )
                drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.19f, h * 0.44f), Size(w * 0.09f, h * 0.17f), CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.72f, h * 0.44f), Size(w * 0.09f, h * 0.17f), CornerRadius(w * 0.04f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.032f, center = Offset(w * 0.43f, h * 0.50f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.032f, center = Offset(w * 0.57f, h * 0.50f))
                drawArc(
                    color = Color(0xFFF43F5E),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.43f, h * 0.54f),
                    size = Size(w * 0.14f, h * 0.09f),
                    style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
                )
            }
            5 -> {
                // Mystic Sage: wizard hat, glasses, white beard
                drawOval(color = Color(0xFF1D4ED8), topLeft = Offset(w * 0.15f, h * 0.70f), size = Size(w * 0.70f, h * 0.40f))
                drawCircle(color = skinWarm, radius = w * 0.22f, center = Offset(cx, h * 0.52f))
                val beard = Path().apply {
                    moveTo(w * 0.30f, h * 0.54f)
                    lineTo(cx, h * 0.84f)
                    lineTo(w * 0.70f, h * 0.54f)
                    close()
                }
                drawPath(beard, Color(0xFFE2E8F0))
                val hat = Path().apply {
                    moveTo(w * 0.24f, h * 0.37f)
                    lineTo(cx, h * 0.11f)
                    lineTo(w * 0.76f, h * 0.37f)
                    close()
                }
                drawPath(hat, Color(0xFF312E81))
                drawRoundRect(Color(0xFFFACC15), Offset(w * 0.20f, h * 0.34f), Size(w * 0.60f, h * 0.06f), CornerRadius(w * 0.03f))
                drawCircle(Color(0xFFFACC15), radius = w * 0.055f, center = Offset(w * 0.41f, h * 0.50f), style = Stroke(width = w * 0.022f))
                drawCircle(Color(0xFFFACC15), radius = w * 0.055f, center = Offset(w * 0.59f, h * 0.50f), style = Stroke(width = w * 0.022f))
            }
            6 -> {
                // Ace Pilot: helmet, amber goggles, flying scarf
                drawOval(color = Color(0xFF0F172A), topLeft = Offset(w * 0.15f, h * 0.70f), size = Size(w * 0.70f, h * 0.40f))
                drawRoundRect(Color(0xFFF59E0B), Offset(w * 0.32f, h * 0.68f), Size(w * 0.36f, h * 0.14f), CornerRadius(w * 0.06f))
                drawCircle(color = Color(0xFF78350F), radius = w * 0.25f, center = Offset(cx, h * 0.47f))
                drawCircle(color = skinWarm, radius = w * 0.20f, center = Offset(cx, h * 0.53f))
                drawRoundRect(Color(0xFF94A3B8), Offset(w * 0.28f, h * 0.35f), Size(w * 0.20f, h * 0.12f), CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFF94A3B8), Offset(w * 0.52f, h * 0.35f), Size(w * 0.20f, h * 0.12f), CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFFFBBF24), Offset(w * 0.30f, h * 0.37f), Size(w * 0.16f, h * 0.08f), CornerRadius(w * 0.03f))
                drawRoundRect(Color(0xFFFBBF24), Offset(w * 0.54f, h * 0.37f), Size(w * 0.16f, h * 0.08f), CornerRadius(w * 0.03f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.028f, center = Offset(w * 0.42f, h * 0.53f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.028f, center = Offset(w * 0.58f, h * 0.53f))
            }
            7 -> {
                // Jade Striker: emerald headband & sharp eyes
                drawOval(color = Color(0xFF065F46), topLeft = Offset(w * 0.15f, h * 0.70f), size = Size(w * 0.70f, h * 0.40f))
                drawCircle(color = skinTan, radius = w * 0.23f, center = Offset(cx, h * 0.51f))
                drawArc(
                    color = Color(0xFF111827),
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = true,
                    topLeft = Offset(w * 0.25f, h * 0.24f),
                    size = Size(w * 0.50f, h * 0.32f)
                )
                drawRoundRect(Color(0xFF10B981), Offset(w * 0.26f, h * 0.37f), Size(w * 0.48f, h * 0.075f), CornerRadius(w * 0.03f))
                drawCircle(Color(0xFF0F172A), radius = w * 0.032f, center = Offset(w * 0.42f, h * 0.52f))
                drawCircle(Color(0xFF0F172A), radius = w * 0.032f, center = Offset(w * 0.58f, h * 0.52f))
                drawLine(Color(0xFF7F1D1D), Offset(w * 0.43f, h * 0.61f), Offset(w * 0.58f, h * 0.59f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
            }
            8 -> {
                // Sunny Champ: sporty visor cap & ponytail
                drawOval(color = Color(0xFFB45309), topLeft = Offset(w * 0.15f, h * 0.70f), size = Size(w * 0.70f, h * 0.40f))
                drawCircle(color = Color(0xFF92400E), radius = w * 0.12f, center = Offset(w * 0.75f, h * 0.45f))
                drawCircle(color = skinFair, radius = w * 0.22f, center = Offset(cx, h * 0.52f))
                drawArc(
                    color = Color(0xFFF59E0B),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.26f, h * 0.24f),
                    size = Size(w * 0.48f, h * 0.34f)
                )
                drawRoundRect(Color(0xFFFEF08A), Offset(w * 0.24f, h * 0.38f), Size(w * 0.56f, h * 0.06f), CornerRadius(w * 0.03f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.03f, center = Offset(w * 0.42f, h * 0.51f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.03f, center = Offset(w * 0.58f, h * 0.51f))
                drawArc(
                    color = Color(0xFFDC2626),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.42f, h * 0.55f),
                    size = Size(w * 0.16f, h * 0.10f),
                    style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
                )
            }
            9 -> {
                // Mecha Bot: antenna, metallic dome, LED cyan visor
                drawLine(Color(0xFFF4C45E), Offset(cx, h * 0.14f), Offset(cx, h * 0.28f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
                drawCircle(Color(0xFF22D3EE), radius = w * 0.055f, center = Offset(cx, h * 0.14f))
                drawOval(color = Color(0xFF475569), topLeft = Offset(w * 0.16f, h * 0.70f), size = Size(w * 0.68f, h * 0.38f))
                drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    topLeft = Offset(w * 0.25f, h * 0.28f),
                    size = Size(w * 0.50f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.14f)
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.30f, h * 0.38f),
                    size = Size(w * 0.40f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.06f)
                )
                drawCircle(Color(0xFF22D3EE), radius = w * 0.045f, center = Offset(w * 0.41f, h * 0.46f))
                drawCircle(Color(0xFF22D3EE), radius = w * 0.045f, center = Offset(w * 0.59f, h * 0.46f))
                drawLine(Color(0xFF475569), Offset(w * 0.38f, h * 0.61f), Offset(w * 0.62f, h * 0.61f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
            }
            10 -> {
                // Bengal Tiger Hero: rounded ears, orange-gold face, white muzzle & stripes
                drawCircle(color = Color(0xFFEA580C), radius = w * 0.09f, center = Offset(w * 0.29f, h * 0.29f))
                drawCircle(color = Color(0xFFEA580C), radius = w * 0.09f, center = Offset(w * 0.71f, h * 0.29f))
                drawOval(color = Color(0xFF9A3412), topLeft = Offset(w * 0.16f, h * 0.71f), size = Size(w * 0.68f, h * 0.38f))
                drawCircle(color = Color(0xFFF97316), radius = w * 0.25f, center = Offset(cx, h * 0.50f))
                drawOval(color = Color(0xFFFFF7ED), topLeft = Offset(w * 0.35f, h * 0.51f), size = Size(w * 0.30f, h * 0.20f))
                // Tiger stripes
                drawLine(Color(0xFF431407), Offset(w * 0.43f, h * 0.29f), Offset(w * 0.46f, h * 0.37f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
                drawLine(Color(0xFF431407), Offset(w * 0.57f, h * 0.29f), Offset(w * 0.54f, h * 0.37f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
                drawCircle(Color(0xFF1E293B), radius = w * 0.034f, center = Offset(w * 0.41f, h * 0.46f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.034f, center = Offset(w * 0.59f, h * 0.46f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.035f, center = Offset(cx, h * 0.56f))
            }
            else -> {
                // Shadow Knight: steel helmet + golden crest + glowing visor
                drawOval(color = Color(0xFF1E3A8A), topLeft = Offset(w * 0.15f, h * 0.70f), size = Size(w * 0.70f, h * 0.40f))
                drawRoundRect(
                    color = Color(0xFF64748B),
                    topLeft = Offset(w * 0.26f, h * 0.24f),
                    size = Size(w * 0.48f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.18f)
                )
                drawRoundRect(
                    color = Color(0xFFF4C45E),
                    topLeft = Offset(w * 0.46f, h * 0.15f),
                    size = Size(w * 0.08f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.03f)
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.31f, h * 0.42f),
                    size = Size(w * 0.38f, h * 0.11f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
                drawCircle(Color(0xFFFDE047), radius = w * 0.034f, center = Offset(w * 0.41f, h * 0.475f))
                drawCircle(Color(0xFFFDE047), radius = w * 0.034f, center = Offset(w * 0.59f, h * 0.475f))
            }
        }
    }
}

@Composable
fun AvatarCharacterGrid(
    selectedAvatarId: Int,
    hasCustomImage: Boolean,
    onSelectAvatar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AVATAR_CHARACTER_PRESETS.chunked(4).forEach { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowPresets.forEach { preset ->
                    val isSelected = !hasCustomImage && selectedAvatarId == preset.id
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectAvatar(preset.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) LudoPalette.GoldAccent.copy(alpha = 0.22f) else LudoPalette.TabletopDark.copy(alpha = 0.72f),
                        border = BorderStroke(
                            width = if (isSelected) 1.8.dp else 1.dp,
                            color = if (isSelected) LudoPalette.GoldAccent else Color.White.copy(alpha = 0.12f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PlayerAvatarBadge(
                                avatarId = preset.id,
                                sizeDp = 42,
                                borderColor = if (isSelected) LudoPalette.GoldAccent else preset.accent.copy(alpha = 0.65f)
                            )
                            Text(
                                text = preset.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) LudoPalette.GoldAccent else LudoPalette.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditPlayerProfileDialog(
    playerColor: PlayerColor,
    slotLabel: String,
    initialName: String,
    initialAvatarId: Int,
    initialCustomAvatarPath: String?,
    otherPlayerNames: List<String>,
    onImportGalleryUri: suspend (slotKey: String, uri: Uri) -> Result<String>,
    onDeleteTempFile: (String?) -> Unit,
    onSave: (name: String, avatarId: Int, customAvatarPath: String?) -> Unit,
    onRestoreDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cornerColor = LudoPalette.colorFor(playerColor)

    var draftName by remember { mutableStateOf(limitDraftPlayerName(initialName)) }
    var draftAvatarId by remember { mutableIntStateOf(initialAvatarId) }
    var draftCustomPath by remember { mutableStateOf(initialCustomAvatarPath) }
    var importedTempFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    var importingImage by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }

    val trimmedBlank = isDraftNameBlank(draftName)
    val isDuplicate = !trimmedBlank && hasDuplicatePlayerName(draftName, otherPlayerNames)

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            importingImage = true
            imageError = null
            val res = onImportGalleryUri(playerColor.name.lowercase(), uri)
            res.fold(
                onSuccess = { path ->
                    // Track newly created file so Cancel can clean it up cleanly
                    importedTempFiles = importedTempFiles + path
                    draftCustomPath = path
                },
                onFailure = { err ->
                    imageError = err.message ?: "Unable to load selected image."
                }
            )
            importingImage = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedUri(uri) }

    fun openGalleryPicker() {
        imageError = null
        val available = runCatching {
            ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)
        }.getOrDefault(false)
        if (available) {
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } catch (_: Exception) {
                fallbackGalleryLauncher.launch("image/*")
            }
        } else {
            fallbackGalleryLauncher.launch("image/*")
        }
    }

    fun cleanupUnusedTempsAndClose(committedPath: String?) {
        importedTempFiles.filter { it != committedPath }.forEach { onDeleteTempFile(it) }
    }

    Dialog(
        onDismissRequest = {
            cleanupUnusedTempsAndClose(initialCustomAvatarPath)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = LudoPalette.CardSurface,
            border = BorderStroke(1.5.dp, LudoPalette.GoldAccent.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(cornerColor)
                        )
                        Column {
                            Text(
                                text = "Edit Player Profile",
                                style = MaterialTheme.typography.titleLarge,
                                color = LudoPalette.TextPrimary
                            )
                            Text(
                                text = slotLabel,
                                fontSize = 12.sp,
                                color = LudoPalette.GoldAccent
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            cleanupUnusedTempsAndClose(initialCustomAvatarPath)
                            onDismiss()
                        }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = LudoPalette.TextMuted)
                    }
                }

                // Live Preview Card + Gallery Actions
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LudoPalette.TabletopDark.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, cornerColor.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            PlayerAvatarBadge(
                                avatarId = draftAvatarId,
                                sizeDp = 72,
                                customAvatarPath = draftCustomPath,
                                borderColor = cornerColor
                            )
                            if (importingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    color = LudoPalette.GoldAccent,
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = draftName.trim().ifEmpty { defaultSeatName(playerColor) },
                                style = MaterialTheme.typography.titleMedium,
                                color = LudoPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (draftCustomPath != null) "Custom Gallery Photo" else {
                                    AVATAR_CHARACTER_PRESETS[((draftAvatarId % 12) + 12) % 12].label
                                },
                                fontSize = 11.sp,
                                color = LudoPalette.TextMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { openGalleryPicker() },
                                    enabled = !importingImage,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.7f)),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = LudoPalette.GoldAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (draftCustomPath != null) "Change" else "Choose from Gallery",
                                        fontSize = 11.sp,
                                        color = LudoPalette.GoldAccent
                                    )
                                }
                                if (draftCustomPath != null) {
                                    OutlinedButton(
                                        onClick = {
                                            draftCustomPath = null
                                            imageError = null
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, LudoPalette.RoseAccent.copy(alpha = 0.65f)),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove Photo",
                                            tint = LudoPalette.RoseAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (imageError != null) {
                    Text(
                        text = imageError!!,
                        fontSize = 12.sp,
                        color = LudoPalette.RoseAccent
                    )
                }

                // Name Input + Live Character Counter + Bangla/English support
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Player Name (English, 123, বাংলা)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LudoPalette.TextPrimary)
                        Text(
                            text = "${draftName.length}/$MAX_PLAYER_NAME_LENGTH",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (draftName.length >= MAX_PLAYER_NAME_LENGTH) LudoPalette.GoldAccent else LudoPalette.TextMuted
                        )
                    }
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = limitDraftPlayerName(it) },
                        singleLine = true,
                        isError = trimmedBlank,
                        placeholder = { Text(defaultSeatName(playerColor), color = LudoPalette.TextMuted.copy(alpha = 0.6f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LudoPalette.GoldAccent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                            focusedTextColor = LudoPalette.TextPrimary,
                            unfocusedTextColor = LudoPalette.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (trimmedBlank) {
                        Text(
                            text = "Player name cannot be empty. Enter up to $MAX_PLAYER_NAME_LENGTH characters.",
                            fontSize = 11.sp,
                            color = LudoPalette.RoseAccent
                        )
                    } else if (isDuplicate) {
                        Text(
                            text = "Note: Another player already uses this name — color & badge keep turns distinct.",
                            fontSize = 11.sp,
                            color = LudoPalette.GoldAccent
                        )
                    }
                }

                // Built-in Offline Character Avatars
                Text(
                    text = "Built-in Character Avatars",
                    style = MaterialTheme.typography.titleMedium,
                    color = LudoPalette.TextPrimary
                )
                AvatarCharacterGrid(
                    selectedAvatarId = draftAvatarId,
                    hasCustomImage = draftCustomPath != null,
                    onSelectAvatar = { id ->
                        draftAvatarId = id
                        draftCustomPath = null
                        imageError = null
                    }
                )

                // Footer Actions: Restore Default, Cancel, Save
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            cleanupUnusedTempsAndClose(null)
                            onRestoreDefault()
                            onDismiss()
                        }
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = LudoPalette.TextMuted, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restore Default", fontSize = 12.sp, color = LudoPalette.TextMuted)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                cleanupUnusedTempsAndClose(initialCustomAvatarPath)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", color = LudoPalette.TextPrimary)
                        }

                        Button(
                            onClick = {
                                val finalName = sanitizePlayerName(draftName, defaultSeatName(playerColor))
                                cleanupUnusedTempsAndClose(draftCustomPath)
                                onSave(finalName, draftAvatarId, draftCustomPath)
                                onDismiss()
                            },
                            enabled = !trimmedBlank && !importingImage,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LudoPalette.GoldAccent,
                                contentColor = Color(0xFF0F172A)
                            )
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
