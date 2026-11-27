package com.ludomaster.pro.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.UserProfile
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun HomeScreen(
    profile: UserProfile,
    savedMatch: GameState?,
    onVsComputerClick: () -> Unit,
    onDuoModeClick: () -> Unit,
    onLocalMultiplayerClick: () -> Unit,
    onTeamModeClick: () -> Unit,
    onTournamentClick: () -> Unit,
    onLucky7Click: () -> Unit,
    onSettingsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onResumeClick: () -> Unit,
    onDiscardSaved: () -> Unit,
    onHowToPlayClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        listOf(LudoPalette.RoyalBlueTop, LudoPalette.CardSurface, LudoPalette.TabletopDark)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header: Luxury Profile Card + Gold Coins + Utility Icons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onProfileClick() },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LudoPalette.CardElevated),
                border = BorderStroke(1.dp, LudoPalette.SkyAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarBadge(avatarId = profile.avatarId, sizeDp = 40)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = LudoPalette.TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "Level ${profile.level}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LudoPalette.GoldAccent
                        )
                        LinearProgressIndicator(
                            progress = { profile.levelProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = LudoPalette.SkyAccent,
                            trackColor = LudoPalette.TabletopDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LudoPalette.CardElevated),
                border = BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = "Coins",
                        tint = LudoPalette.GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${profile.coins}",
                        style = MaterialTheme.typography.titleMedium,
                        color = LudoPalette.GoldAccent
                    )
                }
            }

            IconButton(onClick = onHowToPlayClick) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "How to Play", tint = LudoPalette.GoldAccent)
            }
            IconButton(onClick = onAboutClick) {
                Icon(Icons.Default.Info, contentDescription = "About", tint = LudoPalette.SkyAccent)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        LudoCrestEmblem(modifier = Modifier.size(84.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "LUDO MASTER PRO",
            style = MaterialTheme.typography.headlineLarge,
            color = LudoPalette.TextPrimary
        )
        Text(
            text = "PREMIUM 2D EDITION · OFFLINE ARENA",
            style = MaterialTheme.typography.bodyMedium,
            color = LudoPalette.GoldAccent
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (savedMatch != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
                border = BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Unfinished Match", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                        TextButton(onClick = onDiscardSaved) {
                            Text("Discard", color = LudoPalette.TextMuted)
                        }
                    }
                    Text(
                        text = "${savedMatch.players.size} Players · Turn ${savedMatch.turnCount} · ${savedMatch.mode.name.replace('_', ' ')}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LudoPalette.TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onResumeClick,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = Color(0xFF0F172A))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Resume Match", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 7 Official Home Menu Buttons
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MenuLuxuryButton(
                title = "VS COMPUTER",
                subtitle = "Play offline vs Easy, Medium or Hard AI",
                icon = Icons.Default.SmartToy,
                accentColor = LudoPalette.EmeraldPrimary,
                onClick = onVsComputerClick
            )
            MenuLuxuryButton(
                title = "DUO MODE (2 PLAYERS)",
                subtitle = "1v1 vs Computer or Two-Player Local Mode",
                icon = Icons.Default.SportsEsports,
                accentColor = LudoPalette.SkyAccent,
                onClick = onDuoModeClick
            )
            MenuLuxuryButton(
                title = "LOCAL MULTIPLAYER (3–4 PLAYERS)",
                subtitle = "Pass-and-play tabletop match on one device",
                icon = Icons.Default.Groups,
                accentColor = LudoPalette.GoldAccent,
                onClick = onLocalMultiplayerClick
            )
            MenuLuxuryButton(
                title = "2 VS 2 TEAM MODE",
                subtitle = "Partner up opposite corners · Unlock Partner or Full Control",
                icon = Icons.Default.Shield,
                accentColor = LudoPalette.GoldAccent,
                onClick = onTeamModeClick
            )
            MenuLuxuryButton(
                title = "TOURNAMENT (OFFLINE)",
                subtitle = "4-player knockout bracket · Win +250 Coins",
                icon = Icons.Default.EmojiEvents,
                accentColor = LudoPalette.VioletAccent,
                onClick = onTournamentClick
            )
            MenuLuxuryButton(
                title = "LUCKY 7 (OFFLINE)",
                subtitle = "Charge the Lucky 7 meter for bonus rolls & coins",
                icon = Icons.Default.AutoAwesome,
                accentColor = LudoPalette.RoseAccent,
                onClick = onLucky7Click
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuHalfCard(
                    title = "SETTINGS",
                    subtitle = "Sound Studio & Rules",
                    icon = Icons.Default.Settings,
                    tint = LudoPalette.SkyAccent,
                    onClick = onSettingsClick,
                    modifier = Modifier.weight(1f)
                )
                MenuHalfCard(
                    title = "PROFILE",
                    subtitle = "Avatar & Stats",
                    icon = Icons.Default.Person,
                    tint = LudoPalette.GoldAccent,
                    onClick = onProfileClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AvatarBadge(avatarId: Int, sizeDp: Int) {
    val palette = listOf(
        LudoPalette.GoldAccent,
        LudoPalette.SkyAccent,
        LudoPalette.EmeraldPrimary,
        LudoPalette.RoseAccent,
        Color(0xFFF97316),
        LudoPalette.VioletAccent,
        Color(0xFF06B6D4),
        LudoPalette.Blue
    )
    val bg = palette[kotlin.math.abs(avatarId) % palette.size]
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size((sizeDp * 0.58f).dp)
        )
    }
}

@Composable
private fun MenuLuxuryButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LudoPalette.TextMuted)
            }
        }
    }
}

@Composable
private fun MenuHalfCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = LudoPalette.CardElevated),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = tint)
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LudoPalette.TextMuted)
        }
    }
}
