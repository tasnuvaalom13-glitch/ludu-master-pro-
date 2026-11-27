package com.ludomaster.pro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ludomaster.pro.domain.AiDifficulty
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.TournamentBracket
import com.ludomaster.pro.domain.UserProfile
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun DuoModeScreen(
    userProfile: UserProfile,
    difficulty: AiDifficulty,
    selectedDiceMode: DiceMode,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onStartDuo: (subMode: GameMode, p1Name: String, p2Name: String, difficulty: AiDifficulty) -> Unit,
    onBack: () -> Unit
) {
    var isAi by remember { mutableStateOf(true) }
    var p1Name by remember {
        mutableStateOf(
            if (userProfile.name.isNotBlank() && userProfile.name != "Champion") userProfile.name else "Player 1"
        )
    }
    var p2Name by remember { mutableStateOf("Player 2") }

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

        OutlinedTextField(
            value = p1Name,
            onValueChange = { p1Name = it.take(16) },
            label = { Text("Player 1 (Crimson)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = p2Name,
            onValueChange = { p2Name = it.take(16) },
            label = { Text(if (isAi) "Player 2 (CPU · Royal Gold)" else "Player 2 (Royal Gold)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        DiceModeSelector(
            selectedDiceMode = selectedDiceMode,
            onSelectDiceMode = onSelectDiceMode
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                onStartDuo(if (isAi) GameMode.DUO_AI else GameMode.DUO_LOCAL, p1Name, p2Name, difficulty)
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
    val canPlayFinal = semi1Done && semi2Done &&
        bracket.semi1.winnerName == bracket.semi1.playerA.name &&
        bracket.championName == null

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
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Semifinal 1", style = MaterialTheme.typography.titleMedium, color = LudoPalette.SkyAccent)
                Text("${bracket.semi1.playerA.name} vs ${bracket.semi1.playerB.name}", color = LudoPalette.TextPrimary)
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
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Semifinal 2", style = MaterialTheme.typography.titleMedium, color = LudoPalette.SkyAccent)
                Text("${bracket.semi2.playerA.name} vs ${bracket.semi2.playerB.name}", color = LudoPalette.TextPrimary)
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
                    Text("${finalInfo.playerA.name} vs ${finalInfo.playerB.name}", color = LudoPalette.TextPrimary)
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
    onSaveProfile: (name: String, avatarId: Int) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var avatarId by remember { mutableIntStateOf(profile.avatarId) }
    var savedMsg by remember { mutableStateOf(false) }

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
            Text("Player Profile", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface),
            border = BorderStroke(1.dp, LudoPalette.SkyAccent.copy(alpha = 0.45f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(avatarId = avatarId, sizeDp = 56)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(name.ifBlank { profile.name }, style = MaterialTheme.typography.titleLarge, color = LudoPalette.TextPrimary)
                    Text("Level ${profile.level} · ${profile.coins} Gold Coins", color = LudoPalette.GoldAccent)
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
                Column { Text("Matches", color = LudoPalette.TextMuted); Text("${profile.matchesPlayed}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary) }
                Column { Text("Wins", color = LudoPalette.TextMuted); Text("${profile.matchesWon}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.EmeraldPrimary) }
                Column { Text("Cups", color = LudoPalette.TextMuted); Text("${profile.tournamentsWon}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.GoldAccent) }
                Column { Text("Captures", color = LudoPalette.TextMuted); Text("${profile.totalCaptures}", style = MaterialTheme.typography.titleMedium, color = LudoPalette.SkyAccent) }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(18); savedMsg = false },
            label = { Text("Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Select Avatar", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (0..7).forEach { id ->
                Card(
                    modifier = Modifier.clickable { avatarId = id; savedMsg = false },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (avatarId == id) 2.dp else 1.dp,
                        color = if (avatarId == id) LudoPalette.GoldAccent else Color.Transparent
                    ),
                    colors = CardDefaults.cardColors(containerColor = LudoPalette.CardElevated)
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        AvatarBadge(avatarId = id, sizeDp = 30)
                    }
                }
            }
        }

        Button(
            onClick = {
                onSaveProfile(name, avatarId)
                savedMsg = true
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = Color(0xFF0F172A))
        ) {
            Text(if (savedMsg) "Profile Saved!" else "Save Profile", style = MaterialTheme.typography.titleMedium)
        }
    }
}
