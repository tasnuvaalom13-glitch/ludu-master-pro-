package com.ludomaster.pro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.ui.theme.LudoPalette

@Composable
fun DiceModeSelector(
    selectedDiceMode: DiceMode,
    onSelectDiceMode: (DiceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DICE MODE SELECTION",
                style = MaterialTheme.typography.labelLarge,
                color = LudoPalette.GoldAccent
            )
            Text(
                text = "For this match",
                fontSize = 11.sp,
                color = LudoPalette.TextMuted
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DiceModeOptionCard(
                title = "STANDARD RANDOM",
                description = "Equal 1/6 chance for 1–6.",
                icon = Icons.Default.Casino,
                selected = selectedDiceMode == DiceMode.STANDARD_RANDOM,
                onClick = { onSelectDiceMode(DiceMode.STANDARD_RANDOM) },
                modifier = Modifier.weight(1f)
            )
            DiceModeOptionCard(
                title = "LUCKY DICE",
                description = "Progressive 6 probability.",
                icon = Icons.Default.AutoAwesome,
                selected = selectedDiceMode == DiceMode.LUCKY_DICE,
                onClick = { onSelectDiceMode(DiceMode.LUCKY_DICE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DiceModeOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) LudoPalette.CardElevated else LudoPalette.CardSurface
        ),
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) LudoPalette.GoldAccent else Color.White.copy(alpha = 0.14f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selected) LudoPalette.GoldAccent.copy(alpha = 0.2f)
                            else Color.White.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) LudoPalette.GoldAccent else LudoPalette.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = LudoPalette.GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LudoPalette.TextPrimary
            )
            Text(
                text = description,
                fontSize = 11.sp,
                color = LudoPalette.TextMuted,
                lineHeight = 14.sp
            )
        }
    }
}
