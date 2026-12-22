package com.ludomaster.pro.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ludomaster.pro.domain.AppLanguage
import com.ludomaster.pro.domain.BuiltInSoundPreset
import com.ludomaster.pro.domain.CategorySoundConfig
import com.ludomaster.pro.domain.GameSettings
import com.ludomaster.pro.domain.GraphicsQuality
import com.ludomaster.pro.domain.SoundCategory
import com.ludomaster.pro.ui.theme.LudoPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    settings: GameSettings,
    onUpdate: (GameSettings) -> Unit,
    onSelectPreset: (SoundCategory, BuiltInSoundPreset) -> Unit,
    onUpdateCategoryAudio: (SoundCategory, Float?, Boolean?) -> Unit,
    onImportCustomSound: (SoundCategory, Uri) -> String?,
    onResetCategorySound: (SoundCategory) -> Unit,
    onResetAllStudio: () -> Unit,
    onResetAllSettings: () -> Unit,
    onPreviewCategory: (SoundCategory) -> Unit,
    isCustomFileValid: (CategorySoundConfig?) -> Boolean,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingCategory by remember { mutableStateOf<SoundCategory?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetCat = pendingCategory
        pendingCategory = null
        if (uri != null && targetCat != null) {
            importError = onImportCustomSound(targetCat, uri)
        }
    }

    val isLight = settings.studioLightSurface
    val dialogContainer by animateColorAsState(
        targetValue = if (isLight) Color(0xFFF8FAFC) else LudoPalette.CardSurface,
        label = "dialogBg"
    )
    val cardContainer by animateColorAsState(
        targetValue = if (isLight) Color.White else LudoPalette.CardElevated,
        label = "cardBg"
    )
    val textMain = if (isLight) Color(0xFF0F172A) else LudoPalette.TextPrimary
    val textSub = if (isLight) Color(0xFF475569) else LudoPalette.TextMuted
    val cardBorder = if (isLight) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogContainer,
        titleContentColor = textMain,
        textContentColor = textMain,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Settings", style = MaterialTheme.typography.titleLarge, color = textMain)
                IconButton(
                    onClick = { onUpdate(settings.copy(studioLightSurface = !isLight)) }
                ) {
                    Icon(
                        imageVector = if (isLight) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = "Toggle light or dark settings surface",
                        tint = LudoPalette.GoldAccent
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = LudoPalette.SkyAccent
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Visual & Gameplay", color = textMain) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Sound Studio", color = textMain) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == 0) {
                        // Lucky Dice & Smart Move Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardContainer),
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Dice System Mode", style = MaterialTheme.typography.titleMedium, color = textMain)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !settings.progressiveLuckyDice,
                                        onClick = { onUpdate(settings.copy(progressiveLuckyDice = false)) },
                                        label = { Text("Standard Random (1/6)") }
                                    )
                                    FilterChip(
                                        selected = settings.progressiveLuckyDice,
                                        onClick = { onUpdate(settings.copy(progressiveLuckyDice = true)) },
                                        label = { Text("Progressive Lucky Dice") }
                                    )
                                }
                                SettingSwitchRow(
                                    title = "Show Dice Probability",
                                    checked = settings.showDiceProbability,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(showDiceProbability = it)) }
                                )
                                SettingSwitchRow(
                                    title = "Smart Move Assistant",
                                    checked = settings.smartMoveAssistant,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(smartMoveAssistant = it)) }
                                )
                            }
                        }

                        // Visual Quality, Animations, Vibration, Language Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardContainer),
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Visuals & System", style = MaterialTheme.typography.titleMedium, color = textMain)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GraphicsQuality.entries.forEach { q ->
                                        FilterChip(
                                            selected = settings.graphicsQuality == q,
                                            onClick = { onUpdate(settings.copy(graphicsQuality = q)) },
                                            label = { Text(q.label) }
                                        )
                                    }
                                }
                                SettingSwitchRow(
                                    title = "Smooth Animations",
                                    checked = settings.animationsEnabled,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(animationsEnabled = it)) }
                                )
                                SettingSwitchRow(
                                    title = "Vibration Feedback",
                                    checked = settings.vibrationEnabled,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(vibrationEnabled = it)) }
                                )
                                Text("Language", style = MaterialTheme.typography.bodyMedium, color = textSub)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AppLanguage.entries.forEach { lang ->
                                        FilterChip(
                                            selected = settings.language == lang,
                                            onClick = { onUpdate(settings.copy(language = lang)) },
                                            label = { Text(lang.label) }
                                        )
                                    }
                                }
                                SettingSwitchRow(
                                    title = "Three-6s Forfeit Rule",
                                    checked = settings.threeSixesForfeit,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(threeSixesForfeit = it)) }
                                )
                                SettingSwitchRow(
                                    title = "Auto-Move Single Choice",
                                    checked = settings.autoMoveSingleOption,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(autoMoveSingleOption = it)) }
                                )
                                SettingSwitchRow(
                                    title = "Fast Computer Turns",
                                    checked = settings.fastAi,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(fastAi = it)) }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onResetAllSettings,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = LudoPalette.GoldAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset All Settings", color = textMain)
                        }
                    } else {
                        if (importError != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = LudoPalette.Red.copy(alpha = 0.14f)),
                                border = BorderStroke(1.dp, LudoPalette.Red)
                            ) {
                                Text(
                                    text = importError!!,
                                    color = LudoPalette.Red,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Master Audio Control Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardContainer),
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Master Volume", style = MaterialTheme.typography.titleMedium, color = textMain)
                                        Text("Controls all game SFX & music", style = MaterialTheme.typography.bodyMedium, color = textSub)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onUpdate(settings.copy(masterMuted = !settings.masterMuted)) }) {
                                            Icon(
                                                imageVector = if (settings.masterMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Mute master audio",
                                                tint = if (settings.masterMuted) LudoPalette.Red else LudoPalette.EmeraldPrimary
                                            )
                                        }
                                        TextButton(onClick = onResetAllStudio) {
                                            Text("Reset Audio", color = LudoPalette.GoldAccent)
                                        }
                                    }
                                }

                                VolumeSliderRow(
                                    label = "Master Level",
                                    value = settings.masterVolume,
                                    textColor = textSub,
                                    onValueChange = { onUpdate(settings.copy(masterVolume = it)) }
                                )

                                SettingSwitchRow(
                                    title = "Sound Effects Enabled",
                                    checked = settings.sfxEnabled,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(sfxEnabled = it)) }
                                )
                                if (settings.sfxEnabled) {
                                    VolumeSliderRow(
                                        label = "Global SFX Bus",
                                        value = settings.sfxVolume,
                                        textColor = textSub,
                                        onValueChange = { onUpdate(settings.copy(sfxVolume = it)) }
                                    )
                                }

                                SettingSwitchRow(
                                    title = "Background Music Enabled",
                                    checked = settings.musicEnabled,
                                    textColor = textMain,
                                    onCheckedChange = { onUpdate(settings.copy(musicEnabled = it)) }
                                )
                                if (settings.musicEnabled) {
                                    VolumeSliderRow(
                                        label = "Global Music Bus",
                                        value = settings.musicVolume,
                                        textColor = textSub,
                                        onValueChange = { onUpdate(settings.copy(musicVolume = it)) }
                                    )
                                }
                            }
                        }

                        // Individual Category Cards
                        SoundCategory.entries.forEach { category ->
                            val cfg = settings.soundStudio[category] ?: CategorySoundConfig()
                            val customValid = isCustomFileValid(cfg)
                            val sourceLabel = when {
                                cfg.preset == BuiltInSoundPreset.CUSTOM && customValid ->
                                    "Custom: ${cfg.customFileName ?: "Imported Audio"}"
                                cfg.preset == BuiltInSoundPreset.CUSTOM && !customValid ->
                                    "Missing file (${cfg.customFileName ?: "custom"}) · Fallback: Classic"
                                else -> "Built-in Library: ${cfg.preset.label}"
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = cardContainer),
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = iconForCategory(category),
                                                contentDescription = null,
                                                tint = if (category.isMusic) LudoPalette.GoldAccent else LudoPalette.SkyAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(category.title, style = MaterialTheme.typography.titleMedium, color = textMain)
                                                Text(sourceLabel, style = MaterialTheme.typography.bodyMedium, color = textSub)
                                            }
                                        }
                                        IconButton(onClick = { onUpdateCategoryAudio(category, null, !cfg.muted) }) {
                                            Icon(
                                                imageVector = if (cfg.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Mute ${category.title}",
                                                tint = if (cfg.muted) LudoPalette.Red else LudoPalette.EmeraldPrimary
                                            )
                                        }
                                    }

                                    SettingSwitchRow(
                                        title = if (category == SoundCategory.STATION_ENTRY) "Enable Station Entry Sound" else "Sound Enabled",
                                        checked = !cfg.muted,
                                        textColor = textMain,
                                        onCheckedChange = { enabled -> onUpdateCategoryAudio(category, null, !enabled) }
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf(
                                            BuiltInSoundPreset.CLASSIC,
                                            BuiltInSoundPreset.MODERN,
                                            BuiltInSoundPreset.PREMIUM
                                        ).forEach { preset ->
                                            FilterChip(
                                                selected = cfg.preset == preset,
                                                onClick = { onSelectPreset(category, preset) },
                                                label = { Text(preset.label) }
                                            )
                                        }
                                    }

                                    VolumeSliderRow(
                                        label = "Category Volume",
                                        value = cfg.volume,
                                        textColor = textSub,
                                        onValueChange = { onUpdateCategoryAudio(category, it, null) }
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onPreviewCategory(category) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = LudoPalette.EmeraldPrimary),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Preview")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                pendingCategory = category
                                                audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/ogg", "audio/*"))
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1.25f)
                                        ) {
                                            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = textMain)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Change Sound", color = textMain)
                                        }
                                        IconButton(onClick = { onResetCategorySound(category) }) {
                                            Icon(
                                                imageVector = Icons.Default.RestartAlt,
                                                contentDescription = "Reset Default",
                                                tint = LudoPalette.GoldAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = LudoPalette.GoldAccent)
            }
        }
    )
}

private fun iconForCategory(category: SoundCategory): ImageVector = when (category) {
    SoundCategory.DICE_ROLL, SoundCategory.DICE_RESULT -> Icons.Default.Casino
    SoundCategory.BUTTON_CLICK -> Icons.Default.TouchApp
    SoundCategory.TOKEN_MOVE, SoundCategory.TOKEN_CAPTURE -> Icons.Default.AudioFile
    SoundCategory.SAFE_ZONE -> Icons.Default.Shield
    SoundCategory.STATION_ENTRY -> Icons.Default.Flag
    SoundCategory.TURN_NOTIFY -> Icons.Default.NotificationsActive
    SoundCategory.HUMAN_COMPLETE -> Icons.Default.Star
    SoundCategory.VICTORY -> Icons.Default.EmojiEvents
    SoundCategory.BACKGROUND_MUSIC -> Icons.Default.MusicNote
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    textColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = textColor)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = textColor)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    textColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun HowToPlayDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How to Play Ludo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Roll a 6 to deploy a token from your Home Yard onto your Start Square.", style = MaterialTheme.typography.bodyMedium)
                Text("2. Rolling a 6, capturing an opponent, or reaching Home grants a bonus roll.", style = MaterialTheme.typography.bodyMedium)
                Text("3. Colored Start Squares and Star Squares are safe zones.", style = MaterialTheme.typography.bodyMedium)
                Text("4. Progressive Lucky Dice boosts 6 probability after consecutive misses equally for everyone.", style = MaterialTheme.typography.bodyMedium)
                Text("5. Move all 4 tokens into the Center Crown first to win Coins & XP!", style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got It", color = LudoPalette.GoldAccent)
            }
        }
    )
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("About LUDO MASTER PRO") },
        text = {
            Column {
                Text(
                    "LUDO MASTER PRO – Premium 2D Edition is a native offline Android Ludo game featuring a luxury 2D board, 4-corner dice HUD, Duo Mode, Offline Tournament, Lucky 7, Progressive Lucky Dice, Smart Move Assistant, and Custom Sound Studio.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "100% offline — no internet connection, login, or external API required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LudoPalette.TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LudoPalette.GoldAccent)
            }
        }
    )
}
