package com.ludomaster.pro.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.MAX_PLAYER_NAME_LENGTH
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.domain.hasDuplicatePlayerName
import com.ludomaster.pro.domain.limitDraftPlayerName
import com.ludomaster.pro.ui.components.EditPlayerProfileDialog
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun PlayerSelectionScreen(
    mode: GameMode,
    playerCount: Int,
    players: List<PlayerConfig>,
    selectedDiceMode: DiceMode,
    onSelectPlayerCount: (Int) -> Unit,
    onUpdatePlayer: (index: Int, name: String?, isComputer: Boolean?) -> Unit,
    onSaveSeatProfile: (color: PlayerColor, name: String, avatarId: Int, customAvatarPath: String?) -> Unit,
    onRestoreDefaultSeat: (PlayerColor) -> Unit,
    onImportGalleryUri: suspend (slotKey: String, uri: Uri) -> Result<String>,
    onDeleteTempFile: (String?) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    val allowedCounts = if (mode == GameMode.LOCAL_MULTIPLAYER) listOf(3, 4) else listOf(2, 3, 4)
    var editingIndex by remember { mutableStateOf<Int?>(null) }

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
                val otherNames = players.filterIndexed { i, _ -> i != idx }.map { it.name }
                val isDup = hasDuplicatePlayerName(player.name, otherNames)

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
                    border = BorderStroke(1.dp, cornerColor.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { editingIndex = idx }
                            ) {
                                AvatarBadge(
                                    avatarId = player.avatarId,
                                    sizeDp = 38,
                                    customAvatarPath = player.customAvatarPath,
                                    borderColor = cornerColor
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(cornerColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${player.color.displayName} Corner",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = LudoPalette.TextPrimary
                                        )
                                    }
                                    Text(
                                        text = "Tap to customize avatar",
                                        fontSize = 11.sp,
                                        color = LudoPalette.GoldAccent
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { editingIndex = idx }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Profile",
                                        tint = LudoPalette.GoldAccent,
                                        modifier = Modifier.size(18.dp)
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
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (player.isComputer) "Computer" else "Human",
                                        color = LudoPalette.TextPrimary
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = player.name,
                            onValueChange = { onUpdatePlayer(idx, limitDraftPlayerName(it), null) },
                            singleLine = true,
                            trailingIcon = {
                                Text(
                                    text = "${player.name.length}/$MAX_PLAYER_NAME_LENGTH",
                                    fontSize = 11.sp,
                                    color = LudoPalette.TextMuted,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        if (isDup) {
                            Text(
                                text = "Duplicate name — corner colors keep players distinct",
                                fontSize = 11.sp,
                                color = LudoPalette.GoldAccent
                            )
                        }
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

    val activeEditIdx = editingIndex
    if (activeEditIdx != null && activeEditIdx in players.indices) {
        val target = players[activeEditIdx]
        val otherNames = players.filterIndexed { i, _ -> i != activeEditIdx }.map { it.name }
        EditPlayerProfileDialog(
            playerColor = target.color,
            slotLabel = "${target.color.displayName} Corner · Seat ${activeEditIdx + 1}",
            initialName = target.name,
            initialAvatarId = target.avatarId,
            initialCustomAvatarPath = target.customAvatarPath,
            otherPlayerNames = otherNames,
            onImportGalleryUri = onImportGalleryUri,
            onDeleteTempFile = onDeleteTempFile,
            onSave = { newName, newAvatarId, newCustomPath ->
                onSaveSeatProfile(target.color, newName, newAvatarId, newCustomPath)
            },
            onRestoreDefault = { onRestoreDefaultSeat(target.color) },
            onDismiss = { editingIndex = null }
        )
    }
}
