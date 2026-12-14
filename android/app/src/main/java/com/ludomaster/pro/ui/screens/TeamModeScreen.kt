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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.AiDifficulty
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.LudoEngine
import com.ludomaster.pro.domain.MAX_PLAYER_NAME_LENGTH
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.domain.SeatProfile
import com.ludomaster.pro.domain.TeamControlMode
import com.ludomaster.pro.domain.UserProfile
import com.ludomaster.pro.domain.defaultSeatAvatarId
import com.ludomaster.pro.domain.defaultSeatName
import com.ludomaster.pro.domain.hasDuplicatePlayerName
import com.ludomaster.pro.domain.limitDraftPlayerName
import com.ludomaster.pro.ui.components.EditPlayerProfileDialog
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun TeamModeScreen(
    userProfile: UserProfile,
    seatProfiles: Map<PlayerColor, SeatProfile>,
    difficulty: AiDifficulty,
    selectedDiceMode: DiceMode,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onSaveSeatProfile: (color: PlayerColor, name: String, avatarId: Int, customAvatarPath: String?) -> Unit,
    onRestoreDefaultSeat: (PlayerColor) -> Unit,
    onImportGalleryUri: suspend (slotKey: String, uri: Uri) -> Result<String>,
    onDeleteTempFile: (String?) -> Unit,
    onStartTeamMatch: (
        teamControlMode: TeamControlMode,
        players: List<PlayerConfig>,
        difficulty: AiDifficulty
    ) -> Unit,
    onBack: () -> Unit
) {
    var teamControlMode by remember { mutableStateOf(TeamControlMode.UNLOCK_PARTNER) }
    var players by remember { mutableStateOf(LudoEngine.buildDefaultTeamPlayers(userProfile, seatProfiles)) }
    var editingSeatIdx by remember { mutableStateOf<Int?>(null) }
    val hasCpu = players.any { it.isComputer }

    fun applyPreset(preset: String) {
        players = players.map { p ->
            when (preset) {
                "LOCAL_4" -> p.copy(isComputer = false)
                "HUMANS_VS_CPU" -> p.copy(isComputer = p.color == PlayerColor.GREEN || p.color == PlayerColor.BLUE)
                else -> p.copy(isComputer = p.color != PlayerColor.RED)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LudoPalette.TabletopDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LudoPalette.TextPrimary)
            }
            Column {
                Text("2 VS 2 Team Mode", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
                Text(
                    "Team 1 (Red & Yellow) vs Team 2 (Green & Blue) · 8 Tokens to Win",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LudoPalette.GoldAccent
                )
            }
        }

        // TEAM CONTROL SETTINGS
        Text(
            text = "TEAM CONTROL SETTINGS",
            style = MaterialTheme.typography.labelLarge,
            color = LudoPalette.GoldAccent
        )

        TeamControlOptionCard(
            title = "UNLOCK PARTNER CONTROL",
            description = "Control your partner's tokens after finishing all 4 of your own tokens.",
            badgeText = if (teamControlMode == TeamControlMode.UNLOCK_PARTNER) "SELECTED" else "OPTION 1",
            selected = teamControlMode == TeamControlMode.UNLOCK_PARTNER,
            icon = Icons.Default.LockOpen,
            onClick = { teamControlMode = TeamControlMode.UNLOCK_PARTNER }
        )

        TeamControlOptionCard(
            title = "FULL TEAM CONTROL",
            description = "Both teammates can control all 8 team tokens from the beginning.",
            badgeText = if (teamControlMode == TeamControlMode.FULL_CONTROL) "SELECTED" else "OPTION 2",
            selected = teamControlMode == TeamControlMode.FULL_CONTROL,
            icon = Icons.Default.WorkspacePremium,
            onClick = { teamControlMode = TeamControlMode.FULL_CONTROL }
        )

        // Quick Lineup Presets
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
            border = BorderStroke(1.dp, LudoPalette.SoftGold.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick Lineup", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = players.none { it.isComputer },
                        onClick = { applyPreset("LOCAL_4") },
                        label = { Text("4 Local", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !players[0].isComputer && !players[2].isComputer && players[1].isComputer && players[3].isComputer,
                        onClick = { applyPreset("HUMANS_VS_CPU") },
                        label = { Text("2 vs 2 CPU", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !players[0].isComputer && players[1].isComputer && players[2].isComputer && players[3].isComputer,
                        onClick = { applyPreset("SOLO_TEAM") },
                        label = { Text("You + CPU", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Team 1 & Team 2 Cards
        listOf(
            Triple("TEAM 1 · Opposite Corners", "Ruby Red + Royal Gold", listOf(0, 2)),
            Triple("TEAM 2 · Opposite Corners", "Emerald Green + Sapphire Blue", listOf(1, 3))
        ).forEachIndexed { tIdx, (teamTitle, teamSubtitle, seatIndices) ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
                border = BorderStroke(
                    1.2.dp,
                    if (tIdx == 0) LudoPalette.GoldAccent.copy(alpha = 0.5f) else LudoPalette.SkyAccent.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(teamTitle, style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                            Text(teamSubtitle, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = LudoPalette.TextMuted)
                        }
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (tIdx == 0) LudoPalette.GoldAccent else LudoPalette.SkyAccent
                        )
                    }

                    seatIndices.forEach { seatIdx ->
                        val seat = players[seatIdx]
                        val dotColor = LudoPalette.colorFor(seat.color)
                        val otherNames = players.filterIndexed { i, _ -> i != seatIdx }.map { it.name }
                        val isDup = hasDuplicatePlayerName(seat.name, otherNames)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { editingSeatIdx = seatIdx }
                                ) {
                                    AvatarBadge(
                                        avatarId = seat.avatarId,
                                        sizeDp = 34,
                                        customAvatarPath = seat.customAvatarPath,
                                        borderColor = dotColor
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        seat.color.name.lowercase().replaceFirstChar { it.uppercase() },
                                        color = LudoPalette.TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { editingSeatIdx = seatIdx }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Player Avatar",
                                            tint = LudoPalette.GoldAccent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    FilterChip(
                                        selected = seat.isComputer,
                                        onClick = {
                                            players = players.mapIndexed { i, p ->
                                                if (i == seatIdx) p.copy(isComputer = !p.isComputer) else p
                                            }
                                        },
                                        label = { Text(if (seat.isComputer) "CPU" else "Human") }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = seat.name,
                                onValueChange = { nextName ->
                                    players = players.mapIndexed { i, p ->
                                        if (i == seatIdx) p.copy(name = limitDraftPlayerName(nextName)) else p
                                    }
                                },
                                label = { Text("Player ${seatIdx + 1}") },
                                trailingIcon = {
                                    Text(
                                        text = "${seat.name.length}/$MAX_PLAYER_NAME_LENGTH",
                                        fontSize = 11.sp,
                                        color = LudoPalette.TextMuted,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (isDup) {
                                Text(
                                    text = "Duplicate name — team & corner badges stay distinct",
                                    fontSize = 11.sp,
                                    color = LudoPalette.GoldAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        if (hasCpu) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "AI Teammate & Opponent Difficulty",
                        style = MaterialTheme.typography.titleMedium,
                        color = LudoPalette.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiDifficulty.entries.forEach { d ->
                            FilterChip(
                                selected = difficulty == d,
                                onClick = { onSelectDifficulty(d) },
                                label = { Text(d.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        DiceModeSelector(
            selectedDiceMode = selectedDiceMode,
            onSelectDiceMode = onSelectDiceMode
        )

        Button(
            onClick = { onStartTeamMatch(teamControlMode, players, difficulty) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LudoPalette.GoldAccent,
                contentColor = Color(0xFF0F172A)
            )
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start 2v2 Team Match", style = MaterialTheme.typography.titleMedium)
        }
    }

    val editIdx = editingSeatIdx
    if (editIdx != null && editIdx in players.indices) {
        val target = players[editIdx]
        val otherNames = players.filterIndexed { i, _ -> i != editIdx }.map { it.name }
        EditPlayerProfileDialog(
            playerColor = target.color,
            slotLabel = "Team ${LudoEngine.getTeamId(target.color)} · ${target.color.displayName}",
            initialName = target.name,
            initialAvatarId = target.avatarId,
            initialCustomAvatarPath = target.customAvatarPath,
            otherPlayerNames = otherNames,
            onImportGalleryUri = onImportGalleryUri,
            onDeleteTempFile = onDeleteTempFile,
            onSave = { newName, newAvatarId, newCustomPath ->
                players = players.mapIndexed { i, p ->
                    if (i == editIdx) p.copy(
                        name = newName,
                        avatarId = newAvatarId,
                        customAvatarPath = newCustomPath
                    ) else p
                }
                onSaveSeatProfile(target.color, newName, newAvatarId, newCustomPath)
            },
            onRestoreDefault = {
                onRestoreDefaultSeat(target.color)
                players = players.mapIndexed { i, p ->
                    if (i == editIdx) p.copy(
                        name = defaultSeatName(target.color),
                        avatarId = defaultSeatAvatarId(target.color),
                        customAvatarPath = null
                    ) else p
                }
            },
            onDismiss = { editingSeatIdx = null }
        )
    }
}

@Composable
private fun TeamControlOptionCard(
    title: String,
    description: String,
    badgeText: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) LudoPalette.CardElevated else LudoPalette.CardSurface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) LudoPalette.GoldAccent else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) LudoPalette.GoldAccent.copy(alpha = 0.2f)
                            else Color.White.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) LudoPalette.GoldAccent else LudoPalette.TextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) LudoPalette.GoldAccent else LudoPalette.TabletopDark,
                    border = BorderStroke(
                        1.dp,
                        if (selected) LudoPalette.GoldAccent else Color.White.copy(alpha = 0.16f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = LudoPalette.TabletopDark,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) LudoPalette.TabletopDark else LudoPalette.TextMuted
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = LudoPalette.TextPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = LudoPalette.TextMuted
            )
        }
    }
}
