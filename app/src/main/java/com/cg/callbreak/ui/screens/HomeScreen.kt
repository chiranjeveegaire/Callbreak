package com.cg.callbreak.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.CardDeckStyle
import com.cg.callbreak.domain.model.PlayerProfile
import com.cg.callbreak.domain.model.Rank
import com.cg.callbreak.domain.model.Suit
import com.cg.callbreak.ui.components.BrandEmblem
import com.cg.callbreak.ui.components.FeltTableSurface
import com.cg.callbreak.ui.components.GoldPrimaryButton
import com.cg.callbreak.ui.components.PlayingCardView
import com.cg.callbreak.ui.components.REFERENCE_CARD_ASPECT_RATIO
import com.cg.callbreak.ui.components.UserPhotoAvatar
import com.cg.callbreak.ui.theme.LocalTablePalette
import com.cg.callbreak.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.abs

/**
 * Pure, fully mobile-responsive Home screen adapting seamlessly to small phones,
 * large phones, foldables, tablets, landscape, and split-screen windows.
 */
@Composable
fun HomeScreen(
    profile: PlayerProfile,
    onPlay: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalTablePalette.current
    val showcaseCards = remember {
        listOf(
            Card(Suit.DIAMONDS, Rank.QUEEN),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.HEARTS, Rank.KING)
        )
    }

    FeltTableSurface(showOvalRim = true) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val screenW = maxWidth
            val screenH = maxHeight
            val isShort = screenH < 560.dp
            val isLandscape = screenW > screenH && screenH < 520.dp

            val horizPad = (screenW * 0.05f).coerceIn(12.dp, 28.dp)
            val logoSize = (minOf(screenW, screenH) * 0.19f).coerceIn(54.dp, 104.dp)
            val titleSize = (minOf(screenW.value, screenH.value * 0.65f) * 0.105f).coerceIn(30f, 50f).sp
            val centerCardW = (minOf(screenW * 0.24f, screenH * 0.17f)).coerceIn(62.dp, 114.dp)
            val centerCardH = centerCardW * REFERENCE_CARD_ASPECT_RATIO
            val sideCardW = centerCardW * 0.91f
            val sideCardH = sideCardW * REFERENCE_CARD_ASPECT_RATIO
            val cardSpread = centerCardW * 0.54f
            val sectionGap = if (isShort) 14.dp else (screenH * 0.042f).coerceIn(20.dp, 44.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizPad, vertical = 10.dp)
            ) {
                // Static top bar: display badge (left) + Stats & Settings icons (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(listOf(palette.glassBorder, palette.accent.copy(alpha = 0.45f)))
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .testTag("home_profile_badge")
                    ) {
                        Row(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(palette.glassHighlight, palette.panel.copy(alpha = 0.80f))
                                    )
                                )
                                .padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UserPhotoAvatar(
                                photoPath = profile.photoPath,
                                fallbackAvatarId = profile.avatarId,
                                size = if (isShort) 32.dp else 36.dp,
                                highlighted = false
                            )
                            Text(
                                text = profile.username.ifBlank { "You" },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = (screenW * 0.40f).coerceIn(90.dp, 180.dp))
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_stats_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = "Player statistics",
                                tint = palette.textMuted
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = palette.textMuted
                            )
                        }
                    }
                }

                // Adaptive centered body with scroll safety on short/split-screen displays
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 16.dp)
                            ) {
                                BrandEmblem(size = logoSize)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Callbreak",
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = titleSize,
                                    letterSpacing = 1.sp,
                                    color = palette.accentBright
                                )
                                Text(
                                    text = "Classic 4-Player Card Game",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                GoldPrimaryButton(
                                    text = "PLAY",
                                    onClick = onPlay,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 260.dp)
                                        .height(52.dp),
                                    testTag = "home_play_button"
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(centerCardH + 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                showcaseCards.forEachIndexed { idx, card ->
                                    val offset = idx - 1
                                    PlayingCardView(
                                        card = card,
                                        deckStyle = CardDeckStyle.CLASSIC_WHITE,
                                        width = if (offset == 0) centerCardW else sideCardW,
                                        height = if (offset == 0) centerCardH else sideCardH,
                                        modifier = Modifier
                                            .offset(
                                                x = cardSpread * offset,
                                                y = (abs(offset) * 9).dp
                                            )
                                            .rotate(offset * 14f)
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            BrandEmblem(size = logoSize)
                            Spacer(modifier = Modifier.height(if (isShort) 8.dp else 12.dp))
                            Text(
                                text = "Callbreak",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = titleSize,
                                letterSpacing = 1.sp,
                                color = palette.accentBright
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Classic 4-Player Card Game",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(sectionGap))

                            // Static 3D Glass card trio scaled cleanly to display size
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(centerCardH + 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                showcaseCards.forEachIndexed { idx, card ->
                                    val offset = idx - 1
                                    PlayingCardView(
                                        card = card,
                                        deckStyle = CardDeckStyle.CLASSIC_WHITE,
                                        width = if (offset == 0) centerCardW else sideCardW,
                                        height = if (offset == 0) centerCardH else sideCardH,
                                        modifier = Modifier
                                            .offset(
                                                x = cardSpread * offset,
                                                y = (abs(offset) * 9).dp
                                            )
                                            .rotate(offset * 14f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(sectionGap))

                            GoldPrimaryButton(
                                text = "PLAY",
                                onClick = onPlay,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isShort) 50.dp else 58.dp),
                                testTag = "home_play_button"
                            )
                        }
                    }
                }
            }
        }
    }
}
