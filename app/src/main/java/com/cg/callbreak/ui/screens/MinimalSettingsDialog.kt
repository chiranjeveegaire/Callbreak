package com.cg.callbreak.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cg.callbreak.domain.model.CardSizeOption
import com.cg.callbreak.domain.model.DisplayMode
import com.cg.callbreak.domain.model.UserSettings
import com.cg.callbreak.ui.theme.LocalTablePalette
import com.cg.callbreak.ui.theme.OnGold

/**
 * Clean, glass-styled Settings dialog:
 * Theme (Light / Dark / Black / Warm), Eye Filter, Sound, Vibration,
 * Card animation, Card size (Normal / Large), and Developer credit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MinimalSettingsDialog(
    settings: UserSettings,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleAnimation: (Boolean) -> Unit,
    onSelectCardSize: (CardSizeOption) -> Unit,
    onSelectDisplayMode: (DisplayMode) -> Unit,
    onToggleEyeFilter: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalTablePalette.current
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = palette.accent,
        selectedLabelColor = if (palette.isLight) Color.White else OnGold,
        labelColor = palette.textMuted
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.accentBright
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Display Theme selector (Light / Dark / Black AMOLED / Warm)
                Text(
                    text = "Display Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DisplayMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.displayMode == mode,
                            onClick = { onSelectDisplayMode(mode) },
                            label = { Text(mode.displayName) },
                            colors = chipColors,
                            modifier = Modifier.testTag("settings_theme_${mode.id}")
                        )
                    }
                }

                MinimalToggleRow(
                    title = "Eye filter (warm tint)",
                    checked = settings.eyeFilterEnabled,
                    onCheckedChange = onToggleEyeFilter,
                    testTag = "settings_eye_filter_toggle"
                )

                HorizontalDivider(color = palette.textMuted.copy(alpha = 0.2f))

                MinimalToggleRow(
                    title = "Sound",
                    checked = settings.soundEnabled,
                    onCheckedChange = onToggleSound,
                    testTag = "settings_sound_toggle"
                )
                MinimalToggleRow(
                    title = "Vibration",
                    checked = settings.vibrationEnabled,
                    onCheckedChange = onToggleVibration,
                    testTag = "settings_vibration_toggle"
                )
                MinimalToggleRow(
                    title = "Card animation",
                    checked = settings.animationsEnabled,
                    onCheckedChange = onToggleAnimation,
                    testTag = "settings_animation_toggle"
                )

                Column(modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = "Card size",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        val isLarge = settings.cardSize == CardSizeOption.LARGE
                        FilterChip(
                            selected = !isLarge,
                            onClick = { onSelectCardSize(CardSizeOption.STANDARD) },
                            label = { Text("Normal") },
                            colors = chipColors,
                            modifier = Modifier.testTag("settings_card_size_normal")
                        )
                        FilterChip(
                            selected = isLarge,
                            onClick = { onSelectCardSize(CardSizeOption.LARGE) },
                            label = { Text("Large") },
                            colors = chipColors,
                            modifier = Modifier.testTag("settings_card_size_large")
                        )
                    }
                }

                HorizontalDivider(color = palette.textMuted.copy(alpha = 0.16f))
                Text(
                    text = "Developer: CG",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("settings_done_button")
            ) {
                Text("Done", color = palette.accentBright)
            }
        }
    )
}

@Composable
private fun MinimalToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalTablePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (palette.isLight) Color.White else OnGold,
                checkedTrackColor = palette.accent
            )
        )
    }
}
