package com.cg.callbreak.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cg.callbreak.domain.engine.ScoringEngine
import com.cg.callbreak.domain.model.MatchSummary
import com.cg.callbreak.ui.components.EmeraldSecondaryButton
import com.cg.callbreak.ui.components.FeltTableSurface
import com.cg.callbreak.ui.components.GoldPrimaryButton
import com.cg.callbreak.ui.components.PanelCard
import com.cg.callbreak.ui.theme.LocalTablePalette

/**
 * Clean, mobile-responsive final Results screen adapting across compact phones,
 * large phones, landscape, split-screen, foldables, and tablets.
 */
@Composable
fun ResultsScreen(
    summary: MatchSummary,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler { onHome() }
    val palette = LocalTablePalette.current
    val winner = summary.standings.first()

    FeltTableSurface(showOvalRim = true) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val isShort = maxHeight < 580.dp
            val horizPad = (maxWidth * 0.06f).coerceIn(14.dp, 28.dp)
            val trophySize = if (isShort) 46.dp else 64.dp
            val gap = if (isShort) 14.dp else 24.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizPad, vertical = if (isShort) 12.dp else 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Winner",
                        tint = palette.accentBright,
                        modifier = Modifier.size(trophySize)
                    )
                    Spacer(modifier = Modifier.height(if (isShort) 6.dp else 10.dp))
                    Text(
                        text = if (summary.humanWon) "You Win!" else "${winner.name} Wins",
                        style = if (isShort) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                        color = palette.accentBright,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Final Standings • ${summary.rounds.size.coerceAtLeast(1)} Rounds",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted
                    )

                    Spacer(modifier = Modifier.height(gap))

                    PanelCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                        Column(
                            modifier = Modifier.padding(if (isShort) 12.dp else 16.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isShort) 8.dp else 10.dp)
                        ) {
                            summary.standings.forEach { st ->
                                val isWinner = st.rank == 1
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isWinner) palette.accent.copy(alpha = 0.20f)
                                            else palette.glassHighlight.copy(alpha = if (palette.isLight) 0.50f else 0.35f)
                                        )
                                        .padding(horizontal = 14.dp, vertical = if (isShort) 9.dp else 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${st.rank}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isWinner) palette.accentBright else palette.textMuted,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(34.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = st.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isWinner || st.isHuman) palette.accentBright else palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${st.totalTricks} tricks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                    }
                                    Text(
                                        text = ScoringEngine.formatScore(st.totalScore),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (isWinner) palette.accentBright else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(gap))

                    GoldPrimaryButton(
                        text = "PLAY AGAIN",
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isShort) 50.dp else 56.dp),
                        testTag = "results_play_again_button"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    EmeraldSecondaryButton(
                        text = "Home",
                        onClick = onHome,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "results_home_button"
                    )
                }
            }
        }
    }
}
