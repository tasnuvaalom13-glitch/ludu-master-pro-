package com.ludomaster.pro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun PlayerSelectionScreen(
    mode: GameMode,
    playerCount: Int,
    players: List<PlayerConfig>,
    selectedDiceMode: DiceMode,
    onSelectPlayerCount: (Int) -> Unit,
    onUpdatePlayer: (index: Int, name: String?, isComputer: Boolean?) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    val allowedCounts = if (mode == GameMode.LOCAL_MULTIPLAYER) listOf(3, 4) else listOf(2, 3, 4)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LudoPalette.TabletopDark)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LudoPalette.TextPrimary)
                }
                Text("Step 2 of 2", color = LudoPalette.TextMuted, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Players & Corners", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                allowedCounts.forEach { count ->
                    FilterChip(
                        selected = playerCount == count,
                        onClick = { onSelectPlayerCount(count) },
                        label = { Text("$count Players") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            players.forEachIndexed { idx, player ->
                val cornerColor = LudoPalette.colorFor(player.color)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(cornerColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${player.color.displayName} Corner",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LudoPalette.TextPrimary
                                )
                            }

                            TextButton(
                                onClick = {
                                    val nextBot = !player.isComputer
                                    val nextName = if (player.name.startsWith("Bot ") || player.name.isBlank()) "Player ${idx + 1}" else null
                                    onUpdatePlayer(idx, nextName, nextBot)
                                }
                            ) {
                                Icon(
                                    imageVector = if (player.isComputer) Icons.Default.SmartToy else Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (player.isComputer) LudoPalette.EmeraldPrimary else LudoPalette.GoldAccent
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (player.isComputer) "Computer" else "Human",
                                    color = LudoPalette.TextPrimary
                                )
                            }
                        }

                        OutlinedTextField(
                            value = player.name,
                            onValueChange = { onUpdatePlayer(idx, it.take(16), null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            DiceModeSelector(
                selectedDiceMode = selectedDiceMode,
                onSelectDiceMode = onSelectDiceMode
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onStartMatch,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LudoPalette.GoldAccent,
                contentColor = Color(0xFF0F172A)
            )
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start Match", style = MaterialTheme.typography.titleMedium)
        }
    }
}
