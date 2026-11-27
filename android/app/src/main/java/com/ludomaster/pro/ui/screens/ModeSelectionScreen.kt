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
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ludomaster.pro.domain.AiDifficulty
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun ModeSelectionScreen(
    selectedMode: GameMode,
    selectedDifficulty: AiDifficulty,
    selectedDiceMode: DiceMode,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectDiceMode: (DiceMode) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LudoPalette.TabletopDark)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LudoPalette.TextPrimary)
                }
                Text("Step 1 of 2", color = LudoPalette.TextMuted, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Choose Game Mode", style = MaterialTheme.typography.headlineMedium, color = LudoPalette.TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Play against smart offline AI opponents or pass the device locally.",
                style = MaterialTheme.typography.bodyMedium,
                color = LudoPalette.TextMuted
            )

            Spacer(modifier = Modifier.height(24.dp))

            ModeOptionCard(
                title = "Vs Computer",
                description = "Tactical AI opponents across Easy, Medium, or Hard difficulty.",
                icon = Icons.Default.SmartToy,
                selected = selectedMode == GameMode.VS_COMPUTER,
                accent = LudoPalette.EmeraldPrimary,
                onClick = { onSelectMode(GameMode.VS_COMPUTER) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            ModeOptionCard(
                title = "Local Multiplayer",
                description = "Local multiplayer for 3 to 4 players on the same Android device.",
                icon = Icons.Default.Groups,
                selected = selectedMode == GameMode.LOCAL_MULTIPLAYER,
                accent = LudoPalette.GoldAccent,
                onClick = { onSelectMode(GameMode.LOCAL_MULTIPLAYER) }
            )

            if (selectedMode == GameMode.VS_COMPUTER) {
                Spacer(modifier = Modifier.height(18.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LudoPalette.CardSurface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI Difficulty", style = MaterialTheme.typography.titleMedium, color = LudoPalette.TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AiDifficulty.entries.forEach { d ->
                                FilterChip(
                                    selected = selectedDifficulty == d,
                                    onClick = { onSelectDifficulty(d) },
                                    label = { Text(d.label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            DiceModeSelector(
                selectedDiceMode = selectedDiceMode,
                onSelectDiceMode = onSelectDiceMode
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.GoldAccent, contentColor = Color(0xFF0F172A))
        ) {
            Text("Select Players", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) LudoPalette.CardElevated else LudoPalette.CardSurface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = LudoPalette.TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium, color = LudoPalette.TextMuted)
            }
        }
    }
}
