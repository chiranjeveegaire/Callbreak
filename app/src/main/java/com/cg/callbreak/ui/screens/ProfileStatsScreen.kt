package com.cg.callbreak.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cg.callbreak.domain.model.PlayerProfile
import com.cg.callbreak.domain.model.PlayerStats
import com.cg.callbreak.ui.components.CallbreakTopBar
import com.cg.callbreak.ui.components.FeltTableSurface
import com.cg.callbreak.ui.components.GoldPrimaryButton
import com.cg.callbreak.ui.components.PanelCard
import com.cg.callbreak.ui.components.PlayerAvatar
import com.cg.callbreak.ui.theme.ErrorCoral
import com.cg.callbreak.ui.theme.LocalTablePalette
import com.cg.callbreak.ui.theme.SuccessMint

/**
 * Clean, lightweight Player Stats screen with photo upload disabled (static emblem avatar),
 * inline name editor, KPI strip, all 13 permanent lifetime stats, and Developer: CG footer.
 */
@Composable
fun ProfileStatsScreen(
    profile: PlayerProfile,
    stats: PlayerStats,
    onSaveName: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalTablePalette.current
    var nameInput by remember { mutableStateOf(profile.username) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.username) {
        if (nameInput != profile.username) {
            nameInput = profile.username
        }
    }

    FeltTableSurface(showOvalRim = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            CallbreakTopBar(
                title = "Stats",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Static avatar + clean inline name editor (photo upload disabled)
                    PanelCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayerAvatar(
                                avatarId = profile.avatarId,
                                size = 72.dp,
                                highlighted = true
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { if (it.length <= 20) nameInput = it },
                                    label = { Text("Name", color = palette.textMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_name_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accentBright,
                                        unfocusedBorderColor = palette.textMuted.copy(alpha = 0.4f),
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary,
                                        cursorColor = palette.accentBright
                                    )
                                )
                                GoldPrimaryButton(
                                    text = "Save",
                                    onClick = {
                                        val cleaned = nameInput.trim().ifBlank { "You" }
                                        nameInput = cleaned
                                        onSaveName(cleaned)
                                        feedback = "Saved"
                                    },
                                    testTag = "profile_save_name_button"
                                )
                            }

                            if (feedback != null) {
                                Text(
                                    text = feedback!!,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (palette.isLight) Color(0xFF15803D) else SuccessMint
                                )
                            }
                        }
                    }

                    // 3-Column KPI Highlight Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMiniCard("Games", "${stats.gamesPlayed}", palette.textPrimary, Modifier.weight(1f))
                        KpiMiniCard("Win Rate", "${stats.winPercentage}%", palette.accentBright, Modifier.weight(1f))
                        KpiMiniCard("Points", stats.totalScoreSum, palette.accentBright, Modifier.weight(1f))
                    }

                    // Clean Lifetime Records Card
                    PanelCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Career Stats",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentBright,
                                fontWeight = FontWeight.Bold
                            )
                            HorizontalDivider(color = palette.textMuted.copy(alpha = 0.18f))

                            val winColor = if (palette.isLight) Color(0xFF15803D) else SuccessMint
                            val lossColor = if (palette.isLight) Color(0xFFB91C1C) else ErrorCoral

                            StatLine("Wins / Losses", "${stats.gamesWon} / ${stats.gamesLost}", palette.textPrimary)
                            StatLine("Games Won", "${stats.gamesWon}", winColor)
                            StatLine("Games Lost", "${stats.gamesLost}", lossColor)
                            StatLine("Tricks Won / Played", "${stats.totalTricks} / ${stats.totalTricksPlayed}", palette.textPrimary)
                            StatLine("Total Bids", "${stats.totalBidsCount}", palette.textPrimary)
                            StatLine("Successful / Failed Bids", "${stats.successfulBids} / ${stats.failedBids}", palette.accentBright)
                            StatLine("Highest Score", stats.bestMatchScore, palette.accentBright)
                            StatLine("Longest Streak", "${stats.bestWinStreak}", palette.textPrimary)
                            StatLine("Current Streak", "${stats.currentWinStreak}", winColor)
                        }
                    }

                    Text(
                        text = "Developer: CG",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalTablePalette.current
    PanelCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    valueColor: Color
) {
    val palette = LocalTablePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.glassHighlight.copy(alpha = if (palette.isLight) 0.45f else 0.35f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}
