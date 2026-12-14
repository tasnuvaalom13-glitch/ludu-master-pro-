package com.ludomaster.pro.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.AiDifficulty
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.MAX_PLAYER_NAME_LENGTH
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.domain.SeatProfile
import com.ludomaster.pro.domain.TournamentBracket
import com.ludomaster.pro.domain.UserProfile
import com.ludomaster.pro.domain.defaultSeatAvatarId
import com.ludomaster.pro.domain.defaultSeatName
import com.ludomaster.pro.domain.hasDuplicatePlayerName
import com.ludomaster.pro.domain.isDraftNameBlank
import com.ludomaster.pro.domain.limitDraftPlayerName
import com.ludomaster.pro.domain.sanitizePlayerName
import com.ludomaster.pro.ui.components.AvatarCharacterGrid
import com.ludomaster.pro.ui.components.EditPlayerProfileDialog
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun DuoModeScreen(
    userProfile: UserProfile,
    seatProfiles: Map<PlayerColor, SeatProfile>,
    difficulty: AiDifficulty,
    selectedDiceMode: DiceMode,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onSaveSeatProfile: (color: PlayerColor, name: String, avatarId: Int, customAvatarPath: String?) -> Unit,
    onRestoreDefaultSeat: (color: PlayerColor) -> Unit,
    onImportGalleryUri: suspend (slotKey: String, uri: Uri) -> Result<String>,
    onDeleteTempFile: (String?) -> Unit,
    onStartDuo: (subMode: GameMode, p1: PlayerConfig, p2: PlayerConfig, difficulty: AiDifficulty) -> Unit,
    onBack: () -> Unit
) {
    var isAi by remember { mutableStateOf(true) }
    val redSeat = seatProfiles[PlayerColor.RED]
    val yellowSeat = seatProfiles[PlayerColor.YELLOW]

    var p1Draft by remember(redSeat, userProfile) {
        val seedName = redSeat?.name ?: userProfile.name
        mutableStateOf(
            PlayerConfig(
                color = PlayerColor.RED,
                name = sanitizePlayerName(seedName, defaultSeatName(PlayerColor.RED)),
                isComputer = false,
                avatarId = redSeat?.avatarId ?: userProfile.avatarId,
                customAvatarPath = redSeat?.customAvatarPath ?: userProfile.customAvatarPath
            )
        )
    }
    var p2Draft by remember(yellowSeat) {
        mutableStateOf(
            PlayerConfig(
                color = PlayerColor.YELLOW,
                name = sanitizePlayerName(yellowSeat?.name, defaultSeatName(PlayerColor.YELLOW)),
                isComputer = true,
                avatarId = yellowSeat?.avatarId ?: defaultSeatAvatarId(PlayerColor.YELLOW),
                customAvatarPath = yellowSeat?.customAvatarPath
            )
        )
    }
    var editingSeat by remember { mutableStateOf<PlayerColor?>(null) }

    val p1Resolved = sanitizePlayerName(p1Draft.name, defaultSeatName(PlayerColor.RED))
    val p2Resolved = sanitizePlayerName(p2Draft.name, defaultSeatName(PlayerColor.YELLOW))
    val hasDuplicate = p1Resolved.equals(p2Resolved, ignoreCase = true)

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
            Text("Duo Mode (2 Players)", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
        }

        Text(
            "Opposite corners (Crimson vs Royal Gold). Starting player is randomly selected 50/50 every match.",
            style = MaterialTheme.typography.bodyMedium,
            color = LudoPalette.TextMuted
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = isAi,
                onClick = { isAi = true },
                label = { Text("Player vs Computer") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = !isAi,
                onClick = { isAi = false },
                label = { Text("Two Player Local") },
                modifier = Modifier.weight(1f)
            )
        }

        if (isAi) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI Difficulty (Tactics Only · Fair Dice)", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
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

        DuoPlayerCard(
            player = p1Draft,
            subtitle = "Player 1 · Crimson Corner",
            onNameChange = { p1Draft = p1Draft.copy(name = limitDraftPlayerName(it)) },
            onEditProfile = { editingSeat = PlayerColor.RED }
        )

        DuoPlayerCard(
            player = p2Draft,
            subtitle = if (isAi) "Player 2 · CPU · Royal Gold" else "Player 2 · Royal Gold Corner",
            onNameChange = { p2Draft = p2Draft.copy(name = limitDraftPlayerName(it)) },
            onEditProfile = { editingSeat = PlayerColor.YELLOW }
        )

        if (hasDuplicate) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LudoPalette.GoldAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Both players have the same name. Turns and board colors will still track each seat safely.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LudoPalette.GoldAccent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        DiceModeSelector(
            selectedDiceMode = selectedDiceMode,
            onSelectDiceMode = onSelectDiceMode
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                val p1Final = p1Draft.copy(name = p1Resolved, isComputer = false)
                val p2Final = p2Draft.copy(name = p2Resolved, isComputer = isAi)
                onSaveSeatProfile(PlayerColor.RED, p1Final.name, p1Final.avatarId, p1Final.customAvatarPath)
                onSaveSeatProfile(PlayerColor.YELLOW, p2Final.name, p2Final.avatarId, p2Final.customAvatarPath)
                onStartDuo(if (isAi) GameMode.DUO_AI else GameMode.DUO_LOCAL, p1Final, p2Final, difficulty)
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = Color(0xFF0F172A))
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start Duo Match", style = MaterialTheme.typography.titleMedium)
        }
    }

    val targetSeat = editingSeat
    if (targetSeat != null) {
        val targetConfig = if (targetSeat == PlayerColor.RED) p1Draft else p2Draft
        val otherNames = if (targetSeat == PlayerColor.RED) listOf(p2Resolved) else listOf(p1Resolved)
        val slotTitle = if (targetSeat == PlayerColor.RED) {
            "Player 1 · Crimson Corner"
        } else {
            "Player 2 · Royal Gold Corner"
        }
        EditPlayerProfileDialog(
            playerColor = targetSeat,
            slotLabel = slotTitle,
            initialName = targetConfig.name,
            initialAvatarId = targetConfig.avatarId,
            initialCustomAvatarPath = targetConfig.customAvatarPath,
            otherPlayerNames = otherNames,
            onImportGalleryUri = onImportGalleryUri,
            onDeleteTempFile = onDeleteTempFile,
            onSave = { newName, newAvatarId, newCustomPath ->
                onSaveSeatProfile(targetSeat, newName, newAvatarId, newCustomPath)
                if (targetSeat == PlayerColor.RED) {
                    p1Draft = p1Draft.copy(name = newName, avatarId = newAvatarId, customAvatarPath = newCustomPath)
                } else {
                    p2Draft = p2Draft.copy(name = newName, avatarId = newAvatarId, customAvatarPath = newCustomPath)
                }
            },
            onRestoreDefault = {
                onRestoreDefaultSeat(targetSeat)
                if (targetSeat == PlayerColor.RED) {
                    p1Draft = p1Draft.copy(
                        name = defaultSeatName(PlayerColor.RED),
                        avatarId = defaultSeatAvatarId(PlayerColor.RED),
                        customAvatarPath = null
                    )
                } else {
                    p2Draft = p2Draft.copy(
                        name = defaultSeatName(PlayerColor.YELLOW),
                        avatarId = defaultSeatAvatarId(PlayerColor.YELLOW),
                        customAvatarPath = null
                    )
                }
            },
            onDismiss = { editingSeat = null }
        )
    }
}

@Composable
private fun DuoPlayerCard(
    player: PlayerConfig,
    subtitle: String,
    onNameChange: (String) -> Unit,
    onEditProfile: () -> Unit
) {
    val seatColor = LudoPalette.colorFor(player.color)
    val isBlank = isDraftNameBlank(player.name)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
        border = BorderStroke(1.dp, seatColor.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AvatarBadge(
                        avatarId = player.avatarId,
                        sizeDp = 40,
                        customAvatarPath = player.customAvatarPath,
                        borderColor = seatColor
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sanitizePlayerName(player.name, defaultSeatName(player.color)),
                            style = MaterialTheme.typography.titleMedium,
                            color = LudoPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(subtitle, fontSize = 11.sp, color = LudoPalette.TextMuted, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onEditProfile,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = LudoPalette.GoldAccent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", color = LudoPalette.GoldAccent, fontSize = 12.sp)
                }
            }

            OutlinedTextField(
                value = player.name,
                onValueChange = onNameChange,
                label = { Text("Display Name (English / বাংলা)") },
                singleLine = true,
                isError = isBlank,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isBlank) "Defaults to ${defaultSeatName(player.color)}" else "Max $MAX_PLAYER_NAME_LENGTH chars",
                            fontSize = 11.sp,
                            color = if (isBlank) LudoPalette.RoseAccent else LudoPalette.TextMuted
                        )
                        Text(
                            text = "${player.name.length}/$MAX_PLAYER_NAME_LENGTH",
                            fontSize = 11.sp,
                            color = LudoPalette.GoldAccent
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun TournamentScreen(
    bracket: TournamentBracket,
    selectedDiceMode: DiceMode,
    onChangeDifficulty: (AiDifficulty) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onPlayMatch: (String) -> Unit,
    onSimulateSemi2: () -> Unit,
    onResetBracket: () -> Unit,
    onBack: () -> Unit
) {
    val semi1Done = bracket.semi1.winnerName != null
    val semi2Done = bracket.semi2.winnerName != null
    val semi1WonByHuman = bracket.semi1.winnerSide == "A" ||
        (bracket.semi1.winnerSide == null && bracket.semi1.winnerName == bracket.semi1.playerA.name)
    val canPlayFinal = semi1Done && semi2Done && semi1WonByHuman && bracket.championName == null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LudoPalette.TabletopDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LudoPalette.TextPrimary)
                }
                Text("Offline Cup", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
            }
            TextButton(onClick = onResetBracket) {
                Text("New Cup", color = LudoPalette.GoldAccent)
            }
        }

        if (!semi1Done) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiDifficulty.entries.forEach { d ->
                    FilterChip(
                        selected = bracket.difficulty == d,
                        onClick = { onChangeDifficulty(d) },
                        label = { Text(d.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        DiceModeSelector(
            selectedDiceMode = selectedDiceMode,
            onSelectDiceMode = onSelectDiceMode
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
            border = BorderStroke(1.dp, LudoPalette.SkyAccent.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Semifinal 1", style = MaterialTheme.typography.titleMedium, color = LudoPalette.SkyAccent)
                TournamentMatchupRow(
                    playerAName = bracket.semi1.playerA.name,
                    playerAAvatarId = bracket.semi1.playerA.avatarId,
                    playerACustomPath = bracket.semi1.playerA.customAvatarPath,
                    playerBName = bracket.semi1.playerB.name,
                    playerBAvatarId = bracket.semi1.playerB.avatarId,
                    playerBCustomPath = bracket.semi1.playerB.customAvatarPath
                )
                if (semi1Done) {
                    Text("Winner: ${bracket.semi1.winnerName}", color = LudoPalette.EmeraldPrimary)
                } else {
                    Button(
                        onClick = { onPlayMatch("SEMI_1") },
                        colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.EmeraldPrimary)
                    ) { Text("Play Semifinal 1") }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
            border = BorderStroke(1.dp, LudoPalette.SkyAccent.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Semifinal 2", style = MaterialTheme.typography.titleMedium, color = LudoPalette.SkyAccent)
                TournamentMatchupRow(
                    playerAName = bracket.semi2.playerA.name,
                    playerAAvatarId = bracket.semi2.playerA.avatarId,
                    playerACustomPath = bracket.semi2.playerA.customAvatarPath,
                    playerBName = bracket.semi2.playerB.name,
                    playerBAvatarId = bracket.semi2.playerB.avatarId,
                    playerBCustomPath = bracket.semi2.playerB.customAvatarPath
                )
                if (semi2Done) {
                    Text("Winner: ${bracket.semi2.winnerName}", color = LudoPalette.GoldAccent)
                } else {
                    Button(onClick = onSimulateSemi2) { Text("Draw Semifinal 2 Winner") }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardElevated),
            border = BorderStroke(1.dp, LudoPalette.GoldAccent.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = LudoPalette.GoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Championship Final (+250 Coins)", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                }
                val finalInfo = bracket.finalMatch
                if (finalInfo != null) {
                    TournamentMatchupRow(
                        playerAName = finalInfo.playerA.name,
                        playerAAvatarId = finalInfo.playerA.avatarId,
                        playerACustomPath = finalInfo.playerA.customAvatarPath,
                        playerBName = finalInfo.playerB.name,
                        playerBAvatarId = finalInfo.playerB.avatarId,
                        playerBCustomPath = finalInfo.playerB.customAvatarPath
                    )
                } else {
                    Text("Complete both semifinals to unlock the Final.", color = LudoPalette.TextMuted)
                }
                if (bracket.championName != null) {
                    Text("Champion: ${bracket.championName}", color = LudoPalette.GoldAccent, style = MaterialTheme.typography.titleMedium)
                } else if (canPlayFinal) {
                    Button(
                        onClick = { onPlayMatch("FINAL") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = Color(0xFF0F172A))
                    ) { Text("Play Championship Final") }
                }
            }
        }
    }
}

@Composable
private fun TournamentMatchupRow(
    playerAName: String,
    playerAAvatarId: Int,
    playerACustomPath: String?,
    playerBName: String,
    playerBAvatarId: Int,
    playerBCustomPath: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AvatarBadge(avatarId = playerAAvatarId, sizeDp = 28, customAvatarPath = playerACustomPath)
        Text(
            text = playerAName,
            color = LudoPalette.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Text("vs", color = LudoPalette.GoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        AvatarBadge(avatarId = playerBAvatarId, sizeDp = 28, customAvatarPath = playerBCustomPath)
        Text(
            text = playerBName,
            color = LudoPalette.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
fun Lucky7Screen(
    difficulty: AiDifficulty,
    selectedDiceMode: DiceMode,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onStartLucky7: (playerCount: Int, difficulty: AiDifficulty) -> Unit,
    onBack: () -> Unit
) {
    var count by remember { mutableIntStateOf(4) }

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
            Text("Lucky 7 (Offline)", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
        }

        Text(
            "Every move fills your Lucky 7 Meter (+1 standard, +2 on 6s, captures, or safe squares). Reaching 7/7 grants a bonus roll and +25 Gold Coins!",
            style = MaterialTheme.typography.bodyMedium,
            color = LudoPalette.TextMuted
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Players", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { c ->
                        FilterChip(
                            selected = count == c,
                            onClick = { count = c },
                            label = { Text("$c Players") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("AI Difficulty", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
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

        DiceModeSelector(
            selectedDiceMode = selectedDiceMode,
            onSelectDiceMode = onSelectDiceMode
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = { onStartLucky7(count, difficulty) },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.RoseAccent)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start Lucky 7 Match", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}

@Composable
fun ProfileScreen(
    profile: UserProfile,
    seatProfiles: Map<PlayerColor, SeatProfile>,
    onSaveSeatProfile: (color: PlayerColor, name: String, avatarId: Int, customAvatarPath: String?) -> Unit,
    onRestoreDefaultSeat: (color: PlayerColor) -> Unit,
    onImportGalleryUri: suspend (slotKey: String, uri: Uri) -> Result<String>,
    onDeleteTempFile: (String?) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedSeat by remember { mutableStateOf(PlayerColor.RED) }
    val activeSavedSeat = seatProfiles[selectedSeat] ?: SeatProfile(
        color = selectedSeat,
        name = if (selectedSeat == PlayerColor.RED) profile.name else defaultSeatName(selectedSeat),
        avatarId = if (selectedSeat == PlayerColor.RED) profile.avatarId else defaultSeatAvatarId(selectedSeat),
        customAvatarPath = if (selectedSeat == PlayerColor.RED) profile.customAvatarPath else null
    )

    var nameDraft by remember(selectedSeat) { mutableStateOf(activeSavedSeat.name) }
    var avatarIdDraft by remember(selectedSeat) { mutableIntStateOf(activeSavedSeat.avatarId) }
    var customPathDraft by remember(selectedSeat) { mutableStateOf(activeSavedSeat.customAvatarPath) }
    var pendingTempPath by remember(selectedSeat) { mutableStateOf<String?>(null) }
    var importingImage by remember { mutableStateOf(false) }
    var savedMsg by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeSavedSeat) {
        nameDraft = activeSavedSeat.name
        avatarIdDraft = activeSavedSeat.avatarId
        customPathDraft = activeSavedSeat.customAvatarPath
    }

    val handleSelectedUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                importingImage = true
                errorMsg = null
                val res = onImportGalleryUri(selectedSeat.name.lowercase(), uri)
                res.fold(
                    onSuccess = { imported ->
                        pendingTempPath?.let { if (it != activeSavedSeat.customAvatarPath) onDeleteTempFile(it) }
                        pendingTempPath = imported
                        customPathDraft = imported
                        savedMsg = false
                        errorMsg = null
                    },
                    onFailure = { err ->
                        errorMsg = err.message ?: "Could not load the selected image. Try another photo."
                    }
                )
                importingImage = false
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleSelectedUri(uri) }

    val legacyGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handleSelectedUri(uri) }

    val openGallery = {
        try {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            legacyGalleryLauncher.launch("image/*")
        }
    }

    val otherSeatNames = remember(seatProfiles, selectedSeat) {
        PlayerColor.entries
            .filter { it != selectedSeat }
            .map { c -> seatProfiles[c]?.name ?: defaultSeatName(c) }
    }
    val blankError = isDraftNameBlank(nameDraft)
    val duplicateNotice = !blankError && hasDuplicatePlayerName(nameDraft, otherSeatNames)
    val seatAccent = LudoPalette.colorFor(selectedSeat)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LudoPalette.TabletopDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                pendingTempPath?.let { if (it != activeSavedSeat.customAvatarPath) onDeleteTempFile(it) }
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LudoPalette.TextPrimary)
            }
            Text("Player Profiles & Avatars", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
        }

        // Player 1 Summary + Stats
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
            border = BorderStroke(1.dp, LudoPalette.SkyAccent.copy(alpha = 0.45f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(
                    avatarId = avatarIdDraft,
                    sizeDp = 64,
                    customAvatarPath = customPathDraft,
                    borderColor = seatAccent
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sanitizePlayerName(nameDraft, defaultSeatName(selectedSeat)),
                        style = MaterialTheme.typography.titleLarge,
                        color = LudoPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedSeat == PlayerColor.RED) "Primary Profile (P1) · Level ${profile.level}" else "${defaultSeatName(selectedSeat)} Seat · Level ${profile.level}",
                        fontSize = 12.sp,
                        color = LudoPalette.GoldAccent
                    )
                    Text("${profile.coins} Gold Coins", fontSize = 12.sp, color = LudoPalette.TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { profile.levelProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = LudoPalette.SkyAccent,
                        trackColor = LudoPalette.TabletopDark
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text("Matches", color = LudoPalette.TextMuted, fontSize = 12.sp); Text("${profile.matchesPlayed}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary) }
                Column { Text("Wins", color = LudoPalette.TextMuted, fontSize = 12.sp); Text("${profile.matchesWon}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.EmeraldPrimary) }
                Column { Text("Cups", color = LudoPalette.TextMuted, fontSize = 12.sp); Text("${profile.tournamentsWon}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.GoldAccent) }
                Column { Text("Captures", color = LudoPalette.TextMuted, fontSize = 12.sp); Text("${profile.totalCaptures}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.SkyAccent) }
            }
        }

        // Seat Switcher (P1..P4)
        Text("Customize Any Player Seat", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerColor.entries.forEach { seat ->
                val seatCol = LudoPalette.colorFor(seat)
                val shortTag = when (seat) {
                    PlayerColor.RED -> "P1"
                    PlayerColor.GREEN -> "P2"
                    PlayerColor.YELLOW -> "P3"
                    PlayerColor.BLUE -> "P4"
                }
                FilterChip(
                    selected = selectedSeat == seat,
                    onClick = {
                        if (selectedSeat != seat) {
                            pendingTempPath?.let { if (it != activeSavedSeat.customAvatarPath) onDeleteTempFile(it) }
                            pendingTempPath = null
                            selectedSeat = seat
                            savedMsg = false
                            errorMsg = null
                        }
                    },
                    leadingIcon = {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(seatCol))
                    },
                    label = { Text(shortTag, fontSize = 12.sp) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        OutlinedTextField(
            value = nameDraft,
            onValueChange = {
                nameDraft = limitDraftPlayerName(it)
                savedMsg = false
                errorMsg = null
            },
            label = { Text("Display Name (English / বাংলা / 123)") },
            singleLine = true,
            isError = blankError,
            supportingText = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (blankError) "Name cannot be empty" else "Spaces at start/end are trimmed",
                        color = if (blankError) LudoPalette.RoseAccent else LudoPalette.TextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${nameDraft.length}/$MAX_PLAYER_NAME_LENGTH",
                        color = if (nameDraft.length >= MAX_PLAYER_NAME_LENGTH) LudoPalette.GoldAccent else LudoPalette.TextMuted,
                        fontSize = 11.sp
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (duplicateNotice) {
            Text(
                text = "Another player seat uses this name. Matches still stay safe using seat colors.",
                fontSize = 11.sp,
                color = LudoPalette.GoldAccent
            )
        }
        if (errorMsg != null) {
            Text(text = errorMsg ?: "", fontSize = 11.sp, color = LudoPalette.RoseAccent)
        }

        // Gallery Photo Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = openGallery,
                enabled = !importingImage,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LudoPalette.SkyAccent.copy(alpha = 0.65f))
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = LudoPalette.SkyAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (importingImage) "Loading..." else if (!customPathDraft.isNullOrBlank()) "Change Photo" else "Choose from Gallery",
                    fontSize = 12.sp,
                    color = LudoPalette.SkyAccent,
                    maxLines = 1
                )
            }
            if (!customPathDraft.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        pendingTempPath?.let { if (it != activeSavedSeat.customAvatarPath) onDeleteTempFile(it) }
                        pendingTempPath = null
                        customPathDraft = null
                        savedMsg = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, LudoPalette.RoseAccent.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Remove", tint = LudoPalette.RoseAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", fontSize = 12.sp, color = LudoPalette.RoseAccent)
                }
            }
        }

        Text("Or Pick a Built-in Character Avatar", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
        AvatarCharacterGrid(
            selectedAvatarId = avatarIdDraft,
            hasCustomImage = !customPathDraft.isNullOrBlank(),
            onSelectAvatar = { id ->
                avatarIdDraft = id
                customPathDraft = null
                savedMsg = false
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onRestoreDefaultSeat(selectedSeat)
                    pendingTempPath?.let { if (it != activeSavedSeat.customAvatarPath) onDeleteTempFile(it) }
                    pendingTempPath = null
                    nameDraft = defaultSeatName(selectedSeat)
                    avatarIdDraft = defaultSeatAvatarId(selectedSeat)
                    customPathDraft = null
                    savedMsg = false
                    errorMsg = null
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LudoPalette.TextMuted.copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = LudoPalette.TextMuted)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore Default", fontSize = 12.sp, color = LudoPalette.TextPrimary)
            }
            OutlinedButton(
                onClick = {
                    pendingTempPath?.let { if (it != activeSavedSeat.customAvatarPath) onDeleteTempFile(it) }
                    pendingTempPath = null
                    nameDraft = activeSavedSeat.name
                    avatarIdDraft = activeSavedSeat.avatarId
                    customPathDraft = activeSavedSeat.customAvatarPath
                    savedMsg = false
                    errorMsg = null
                },
                modifier = Modifier.weight(0.75f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LudoPalette.TextMuted.copy(alpha = 0.4f))
            ) {
                Text("Cancel", fontSize = 12.sp, color = LudoPalette.TextPrimary)
            }
        }

        Button(
            onClick = {
                if (blankError) {
                    errorMsg = "Please enter a name before saving."
                } else {
                    val clean = sanitizePlayerName(nameDraft, defaultSeatName(selectedSeat))
                    onSaveSeatProfile(selectedSeat, clean, avatarIdDraft, customPathDraft)
                    pendingTempPath = null
                    nameDraft = clean
                    savedMsg = true
                    errorMsg = null
                }
            },
            enabled = !blankError,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = Color(0xFF0F172A))
        ) {
            Text(if (savedMsg) "Profile Saved!" else "Save Profile", style = MaterialTheme.typography.titleMedium)
        }
    }
}

