package com.cg.callbreak.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.cg.callbreak.domain.engine.ScoringEngine
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.CardBackStyle
import com.cg.callbreak.domain.model.CardDeckStyle
import com.cg.callbreak.domain.model.CardSizeOption
import com.cg.callbreak.domain.model.GamePhase
import com.cg.callbreak.domain.model.GameState
import com.cg.callbreak.domain.model.Player
import com.cg.callbreak.domain.model.PlayerProfile
import com.cg.callbreak.domain.model.UserSettings
import com.cg.callbreak.ui.components.CardBackView
import com.cg.callbreak.ui.components.FeltTableSurface
import com.cg.callbreak.ui.components.GoldPrimaryButton
import com.cg.callbreak.ui.components.PanelCard
import com.cg.callbreak.ui.components.PlayerAvatar
import com.cg.callbreak.ui.components.PlayingCardView
import com.cg.callbreak.ui.components.REFERENCE_CARD_ASPECT_RATIO
import com.cg.callbreak.ui.components.UserPhotoAvatar
import com.cg.callbreak.ui.theme.ChampagneGold
import com.cg.callbreak.ui.theme.EmeraldBorder
import com.cg.callbreak.ui.theme.EmeraldDeep
import com.cg.callbreak.ui.theme.ErrorCoral
import com.cg.callbreak.ui.theme.LocalTablePalette
import com.cg.callbreak.ui.theme.SuccessMint
import com.cg.callbreak.ui.viewmodel.TableUiState
import kotlin.math.roundToInt

/**
 * Clean, glass-accented, ultra-responsive Callbreak table:
 * - Compact won/bid format (e.g., 0/3) across all 4 players
 * - Opponents' names, avatars & bids stay fully visible during bidding
 * - Human hand arranged in two crisp rows: top 7, bottom 6
 * - Classic double-headed court cards (K/Q/J) & ornate Ace of Spades
 */
@Composable
fun GameScreen(
    uiState: TableUiState,
    settings: UserSettings,
    userProfile: PlayerProfile,
    onCardTap: (Card) -> Unit,
    onCardDragPlay: (Card) -> Unit,
    onSubmitBid: (Int) -> Unit,
    onContinueNextRound: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    onRestartGame: () -> Unit,
    onReturnHome: () -> Unit,
    onMatchComplete: () -> Unit
) {
    val state = uiState.gameState ?: return
    var showRestartConfirm by remember { mutableStateOf(false) }

    BackHandler { onReturnHome() }

    LaunchedEffect(state.phase) {
        if (state.phase is GamePhase.MatchComplete) {
            onMatchComplete()
        }
    }

    val human = state.players[0]
    val rightAi = state.players[1]   // Rahul
    val topAi = state.players[2]     // CG
    val leftAi = state.players[3]    // Jeevan

    val isHumanTurnToPlay = state.phase is GamePhase.Playing && state.phase.currentPlayerIndex == 0
    val isHumanTurnToBid = state.phase is GamePhase.Bidding && state.phase.currentPlayerIndex == 0
    val isLargeCards = settings.cardSize == CardSizeOption.LARGE
    val animationsOn = settings.animationsEnabled
    val palette = LocalTablePalette.current

    FeltTableSurface(showOvalRim = true) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenW = maxWidth
            val screenH = maxHeight
            val sideBadgeW = (screenW * 0.195f).coerceIn(58.dp, 108.dp)
            val isShortScreen = screenH < 540.dp
            val maxHandH = (screenH * when {
                isShortScreen -> 0.28f
                screenH < 640.dp -> 0.27f
                else -> 0.30f
            }).coerceIn(104.dp, 260.dp)
            val horizontalGutter = if (screenW < 360.dp) 4.dp else 8.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                // Minimal glass top bar: Home, Restart, Round/Trump pill, Sound, Settings
                MinimalGameTopBar(
                    round = state.currentRound,
                    totalRounds = state.totalRounds,
                    soundEnabled = settings.soundEnabled,
                    onHome = onReturnHome,
                    onRestart = { showRestartConfirm = true },
                    onToggleSound = onToggleSound,
                    onSettings = onOpenSettings
                )

                // Top AI (CG) — always visible
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isShortScreen) 0.dp else 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassSeatBadge(
                        player = topAi,
                        isTurn = state.activePlayerIndex == topAi.seatIndex,
                        horizontal = true
                    )
                }

                // Middle Row guarantees Left (Jeevan) & Right (Rahul) stay fully unobstructed during bidding AND play
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalGutter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassSeatBadge(
                        player = leftAi,
                        isTurn = state.activePlayerIndex == leftAi.seatIndex,
                        horizontal = false,
                        modifier = Modifier.width(sideBadgeW)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .padding(horizontal = horizontalGutter),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isHumanTurnToBid) {
                            CompactGlassBiddingCard(
                                suggestedBid = uiState.suggestedBid,
                                onSubmitBid = onSubmitBid
                            )
                        } else {
                            CentralTrickArena(
                                state = state,
                                animationsEnabled = animationsOn
                            )
                        }
                    }

                    GlassSeatBadge(
                        player = rightAi,
                        isTurn = state.activePlayerIndex == rightAi.seatIndex,
                        horizontal = false,
                        modifier = Modifier.width(sideBadgeW)
                    )
                }

                // Bottom area: status pill, human profile bar with compact won/bid (e.g. 0/3), and 2-row hand (top 7, bottom 6)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val statusText = when {
                        uiState.toastMessage != null -> uiState.toastMessage
                        isHumanTurnToBid -> uiState.suggestedBid?.let { "Auto bid: $it • tap to change" } ?: "Select your bid (1–8)"
                        isHumanTurnToPlay -> state.leadSuit?.let { "Follow ${it.symbol} • tap or swipe up" } ?: "Tap or swipe up to play"
                        state.phase is GamePhase.TrickComplete -> "${state.players[state.phase.completedTrick.winnerIndex].name} won the trick"
                        else -> state.activePlayerIndex?.let { "${state.players[it].name}'s turn" } ?: ""
                    }

                    if (statusText.isNotBlank()) {
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isHumanTurnToPlay || isHumanTurnToBid) palette.accentBright.copy(alpha = 0.6f)
                                else palette.glassBorder.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            palette.glassHighlight,
                                            palette.panel.copy(alpha = 0.76f),
                                            palette.glassHighlight
                                        )
                                    )
                                )
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isHumanTurnToPlay || isHumanTurnToBid) palette.accentBright else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Human bar with persistent avatar, name, score, and compact won/bid pill (no "Bid"/"Won" words)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UserPhotoAvatar(
                                photoPath = userProfile.photoPath,
                                fallbackAvatarId = userProfile.avatarId,
                                size = 34.dp,
                                highlighted = state.activePlayerIndex == 0
                            )
                            Column {
                                Text(
                                    text = human.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (state.activePlayerIndex == 0) palette.accentBright else palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val humanPtsSign = human.totalScore.signum()
                                val humanPtsColor = when {
                                    humanPtsSign > 0 -> if (palette.isLight) Color(0xFF15803D) else SuccessMint
                                    humanPtsSign < 0 -> if (palette.isLight) Color(0xFFB91C1C) else ErrorCoral
                                    else -> palette.textMuted
                                }
                                Text(
                                    text = "${ScoringEngine.formatScore(human.totalScore)} pts",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = humanPtsColor,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        WonBidPill(
                            tricksWon = human.tricksWonThisRound,
                            bid = human.currentBid
                        )
                    }

                    // Two-row card hand: top 7, bottom 6 (collapses cleanly to 1 row when <= 7 cards left)
                    TwoRowHumanHand(
                        hand = human.hand,
                        isLargeCards = isLargeCards,
                        maxHandHeight = maxHandH,
                        legalCards = if (isHumanTurnToPlay) uiState.legalCards else human.hand,
                        selectedCard = if (isHumanTurnToPlay) uiState.selectedCard else null,
                        interactive = isHumanTurnToPlay,
                        onCardTap = onCardTap,
                        onCardDragPlay = onCardDragPlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    )
                }
            }

            // Compact Frosted-Glass Round Scoreboard Overlay (between rounds 1..4)
            if (state.phase is GamePhase.RoundComplete) {
                RoundScoreboardOverlay(
                    gameState = state,
                    onNextRound = onContinueNextRound
                )
            }
        }
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            containerColor = palette.panel,
            title = { Text("Restart Match?", color = palette.accentBright) },
            text = { Text("Start a new 5-round game from Round 1?", color = palette.textPrimary) },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Restart",
                    onClick = {
                        showRestartConfirm = false
                        onRestartGame()
                    },
                    testTag = "restart_confirm_button"
                )
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) {
                    Text("Cancel", color = palette.textMuted)
                }
            }
        )
    }
}

@Composable
private fun MinimalGameTopBar(
    round: Int,
    totalRounds: Int,
    soundEnabled: Boolean,
    onHome: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onSettings: () -> Unit
) {
    val palette = LocalTablePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onHome, modifier = Modifier.testTag("game_home_button")) {
            Icon(Icons.Filled.Home, contentDescription = "Return home", tint = palette.textPrimary)
        }
        IconButton(onClick = onRestart, modifier = Modifier.testTag("game_restart_button")) {
            Icon(Icons.Filled.Refresh, contentDescription = "Restart game", tint = palette.textPrimary)
        }

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.glassBorder.copy(alpha = 0.72f))
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        listOf(palette.glassHighlight, palette.panel.copy(alpha = 0.80f))
                    )
                )
            ) {
                Text(
                    text = "R$round/$totalRounds  •  ♠",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accentBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        IconButton(onClick = onToggleSound, modifier = Modifier.testTag("game_sound_button")) {
            Icon(
                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = "Toggle sound",
                tint = palette.textPrimary
            )
        }
        IconButton(onClick = onSettings, modifier = Modifier.testTag("game_settings_button")) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = palette.textPrimary)
        }
    }
}

@Composable
private fun GlassSeatBadge(
    player: Player,
    isTurn: Boolean,
    horizontal: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalTablePalette.current
    val shape = RoundedCornerShape(16.dp)
    val borderBrush = if (isTurn) {
        Brush.linearGradient(listOf(palette.accentBright, palette.accent, palette.glassBorder))
    } else {
        Brush.linearGradient(listOf(palette.glassBorder, palette.accent.copy(alpha = 0.16f)))
    }
    val ratioText = "${player.tricksWonThisRound}/${player.currentBid ?: "–"}"
    val metBid = player.currentBid != null && player.tricksWonThisRound >= player.currentBid
    val ratioColor = when {
        metBid && palette.isLight -> Color(0xFF15803D)
        metBid -> SuccessMint
        else -> palette.accentBright
    }
    val ptsText = "${ScoringEngine.formatScore(player.totalScore)} pts"
    val ptsColor = when {
        player.totalScore.signum() > 0 -> if (palette.isLight) Color(0xFF15803D) else SuccessMint
        player.totalScore.signum() < 0 -> if (palette.isLight) Color(0xFFB91C1C) else ErrorCoral
        else -> palette.textMuted
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(width = if (isTurn) 1.8.dp else 1.dp, brush = borderBrush)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        palette.glassHighlight,
                        palette.panel.copy(alpha = if (isTurn) 0.88f else 0.74f)
                    )
                )
            )
        ) {
            if (horizontal) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerAvatar(avatarId = player.avatarId, size = 30.dp, highlighted = isTurn)
                    Column(horizontalAlignment = Alignment.Start) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isTurn) palette.accentBright else palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = ptsText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = ptsColor,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = ratioText,
                            style = MaterialTheme.typography.labelMedium,
                            color = ratioColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (player.hand.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CardBackView(backStyle = CardBackStyle.EMERALD_CREST, width = 16.dp)
                            Text("${player.hand.size}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PlayerAvatar(avatarId = player.avatarId, size = 28.dp, highlighted = isTurn)
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isTurn) palette.accentBright else palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ratioText,
                        style = MaterialTheme.typography.labelMedium,
                        color = ratioColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ptsText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = ptsColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    if (player.hand.isNotEmpty()) {
                        CardBackView(backStyle = CardBackStyle.EMERALD_CREST, width = 15.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun WonBidPill(tricksWon: Int, bid: Int?) {
    val palette = LocalTablePalette.current
    val met = bid != null && tricksWon >= bid
    val goodColor = if (palette.isLight) Color(0xFF15803D) else SuccessMint
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (met) goodColor.copy(alpha = 0.85f) else palette.glassBorder
        )
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        if (met) goodColor.copy(alpha = 0.22f) else palette.glassHighlight,
                        palette.panel.copy(alpha = 0.78f)
                    )
                )
            )
        ) {
            Text(
                text = "$tricksWon/${bid ?: "–"}",
                style = MaterialTheme.typography.titleMedium,
                color = if (met) goodColor else palette.accentBright,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun CentralTrickArena(
    state: GameState,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val winnerCard = (state.phase as? GamePhase.TrickComplete)?.completedTrick?.winningCard
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val arenaSize = minDim.coerceIn(116.dp, 320.dp)
        val arenaCardW = (arenaSize * 0.31f).coerceIn(36.dp, 86.dp)
        val arenaCardH = arenaCardW * REFERENCE_CARD_ASPECT_RATIO
        val centerCircleSize = arenaSize * 0.30f
        val centerSpadeSp = (arenaSize.value * 0.14f).coerceIn(16f, 44f).sp

        Box(
            modifier = Modifier.size(arenaSize),
            contentAlignment = Alignment.Center
        ) {
            if (state.currentTrick.isEmpty()) {
                Box(
                    modifier = Modifier
                        .size(centerCircleSize)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .background(Color.White.copy(alpha = 0.04f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♠", color = ChampagneGold.copy(alpha = 0.32f), fontSize = centerSpadeSp)
                }
            }

            state.currentTrick.forEach { played ->
                val seat = played.playerIndex
                val alignment = when (seat) {
                    0 -> Alignment.BottomCenter
                    1 -> Alignment.CenterEnd
                    2 -> Alignment.TopCenter
                    else -> Alignment.CenterStart
                }
                val padOffset = when (seat) {
                    0 -> Modifier.padding(bottom = 2.dp)
                    1 -> Modifier.padding(end = 2.dp)
                    2 -> Modifier.padding(top = 2.dp)
                    else -> Modifier.padding(start = 2.dp)
                }
                val enterAnim = if (animationsEnabled) {
                    when (seat) {
                        0 -> fadeIn() + slideInVertically(initialOffsetY = { it / 2 }) + scaleIn(initialScale = 0.86f, animationSpec = spring(stiffness = 620f))
                        2 -> fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }) + scaleIn(initialScale = 0.86f, animationSpec = spring(stiffness = 620f))
                        1 -> fadeIn() + slideInHorizontally(initialOffsetX = { it / 2 }) + scaleIn(initialScale = 0.86f, animationSpec = spring(stiffness = 620f))
                        else -> fadeIn() + slideInHorizontally(initialOffsetX = { -it / 2 }) + scaleIn(initialScale = 0.86f, animationSpec = spring(stiffness = 620f))
                    }
                } else {
                    fadeIn()
                }

                AnimatedVisibility(
                    visible = true,
                    enter = enterAnim,
                    modifier = Modifier
                        .align(alignment)
                        .then(padOffset)
                ) {
                    PlayingCardView(
                        card = played.card,
                        deckStyle = CardDeckStyle.CLASSIC_WHITE,
                        width = arenaCardW,
                        height = arenaCardH,
                        isWinningHighlight = played.card == winnerCard
                    )
                }
            }
        }
    }
}

/**
 * Arranges the player's hand into two neat, generous rows:
 * - Top row: first 7 cards (indices 0..6)
 * - Bottom row: remaining cards (6 cards at start of round)
 * Collapses smoothly to one centered row once 7 or fewer cards remain.
 */
@Composable
private fun TwoRowHumanHand(
    hand: List<Card>,
    isLargeCards: Boolean,
    maxHandHeight: Dp,
    legalCards: List<Card>,
    selectedCard: Card?,
    interactive: Boolean,
    onCardTap: (Card) -> Unit,
    onCardDragPlay: (Card) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter
    ) {
        if (hand.isEmpty()) return@BoxWithConstraints

        val availableW = maxWidth
        val topRowCards = if (hand.size > 7) hand.take(7) else hand
        val bottomRowCards = if (hand.size > 7) hand.drop(7) else emptyList()
        val hasTwoRows = bottomRowCards.isNotEmpty()

        // Scale cards from BOTH available width and height so the arena never gets crushed on short/landscape windows
        val widthBasedCardW = (availableW - 8.dp) / 6.3f
        val heightBasedCardW = if (hasTwoRows) {
            (maxHandHeight + 18.dp) / (REFERENCE_CARD_ASPECT_RATIO * 1.77f)
        } else {
            (maxHandHeight - 14.dp) / REFERENCE_CARD_ASPECT_RATIO
        }
        val minCardW = if (maxHandHeight < 120.dp) 36.dp else if (isLargeCards) 44.dp else 40.dp
        val maxCardW = if (isLargeCards) 82.dp else 74.dp
        val baseCardW = minOf(widthBasedCardW, heightBasedCardW).coerceIn(minCardW, maxCardW)
        val baseCardH = baseCardW * REFERENCE_CARD_ASPECT_RATIO
        val rowOverlap = if (hasTwoRows) -(baseCardH * 0.24f) else 0.dp
        val liftHeadroom = (baseCardH * 0.14f).coerceIn(6.dp, 14.dp)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(rowOverlap)
        ) {
            HandCardRow(
                cards = topRowCards,
                maxRowWidth = availableW,
                cardWidth = baseCardW,
                cardHeight = baseCardH,
                liftHeadroom = liftHeadroom,
                legalCards = legalCards,
                selectedCard = selectedCard,
                interactive = interactive,
                onCardTap = onCardTap,
                onCardDragPlay = onCardDragPlay,
                modifier = Modifier.zIndex(if (selectedCard in topRowCards) 4f else 1f)
            )
            if (hasTwoRows) {
                HandCardRow(
                    cards = bottomRowCards,
                    maxRowWidth = availableW,
                    cardWidth = baseCardW,
                    cardHeight = baseCardH,
                    liftHeadroom = liftHeadroom,
                    legalCards = legalCards,
                    selectedCard = selectedCard,
                    interactive = interactive,
                    onCardTap = onCardTap,
                    onCardDragPlay = onCardDragPlay,
                    modifier = Modifier.zIndex(if (selectedCard in bottomRowCards) 5f else 2f)
                )
            }
        }
    }
}

@Composable
private fun HandCardRow(
    cards: List<Card>,
    maxRowWidth: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    liftHeadroom: Dp,
    legalCards: List<Card>,
    selectedCard: Card?,
    interactive: Boolean,
    onCardTap: (Card) -> Unit,
    onCardDragPlay: (Card) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) return
    val overlapSpan = (maxRowWidth - cardWidth - 6.dp).coerceAtLeast(0.dp)
    val maxComfortableStep = cardWidth * 0.90f
    val step = if (cards.size <= 1) 0.dp
    else (overlapSpan / (cards.size - 1)).coerceAtMost(maxComfortableStep)
    val rowWidth = cardWidth + step * (cards.size - 1)

    Box(
        modifier = modifier
            .width(rowWidth)
            .height(cardHeight + liftHeadroom),
        contentAlignment = Alignment.BottomStart
    ) {
        cards.forEachIndexed { index, card ->
            val isSelected = selectedCard == card
            val isLegal = !interactive || card in legalCards
            var dragY by remember(card.id) { mutableFloatStateOf(0f) }
            val currentInteractive by rememberUpdatedState(interactive)
            val currentIsLegal by rememberUpdatedState(card in legalCards)
            val currentOnTap by rememberUpdatedState(onCardTap)
            val currentOnDragPlay by rememberUpdatedState(onCardDragPlay)

            PlayingCardView(
                card = card,
                deckStyle = CardDeckStyle.CLASSIC_WHITE,
                width = cardWidth,
                height = cardHeight,
                isSelected = isSelected,
                isLegal = isLegal,
                modifier = Modifier
                    .zIndex(if (isSelected || dragY < -4f) 24f else index.toFloat())
                    .offset(x = step * index)
                    .graphicsLayer {
                        translationY = dragY
                    }
                    .padding(bottom = 2.dp)
                    .testTag("hand_card_${card.id}")
                    .pointerInput(card.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (!currentInteractive) {
                                // Still consume wait for up cleanly without stalling sibling gestures
                                do {
                                    val event = awaitPointerEvent()
                                } while (event.changes.any { it.pressed })
                                return@awaitEachGesture
                            }

                            var totalDx = 0f
                            var totalDy = 0f
                            var sent = false
                            val pointerId = down.id
                            val tapSlopPx = 18f
                            val instantSendSwipePx = -46f
                            val releaseSendSwipePx = -24f

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    // Finger lifted: send immediately on tap OR short upward flick
                                    if (!sent) {
                                        val isTap = kotlin.math.abs(totalDx) < tapSlopPx && kotlin.math.abs(totalDy) < tapSlopPx
                                        val isUpSwipe = totalDy <= releaseSendSwipePx
                                        if (isTap) {
                                            sent = true
                                            currentOnTap(card)
                                        } else if (isUpSwipe && currentIsLegal) {
                                            sent = true
                                            currentOnDragPlay(card)
                                        } else if (isUpSwipe && !currentIsLegal) {
                                            sent = true
                                            currentOnTap(card)
                                        }
                                    }
                                    dragY = 0f
                                    break
                                }

                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y

                                if (currentIsLegal && totalDy < -4f) {
                                    // Lift card fluidly on GPU render node with zero layout pass
                                    dragY = totalDy.coerceIn(-120f, 0f)
                                    change.consume()

                                    // Flawless instant send mid-swipe once pulled clearly upward
                                    if (!sent && totalDy <= instantSendSwipePx) {
                                        sent = true
                                        dragY = 0f
                                        currentOnDragPlay(card)
                                    }
                                }
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun CompactGlassBiddingCard(
    suggestedBid: Int?,
    onSubmitBid: (Int) -> Unit
) {
    val palette = LocalTablePalette.current
    val safeSuggested = suggestedBid?.coerceIn(1, 8)
    var selectedBid by remember(safeSuggested) { mutableStateOf(safeSuggested ?: 1) }

    PanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 280.dp),
        highlighted = true
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Bid",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentBright,
                    fontWeight = FontWeight.Bold
                )
                if (safeSuggested != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent.copy(alpha = if (palette.isLight) 0.16f else 0.20f),
                        border = BorderStroke(1.dp, palette.accentBright.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("bid_auto_chip")
                    ) {
                        Text(
                            text = "Auto $safeSuggested",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentBright,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1..4, 5..8).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { bid ->
                            val isSelected = bid == selectedBid
                            val isSuggested = bid == safeSuggested
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedBid = bid }
                                    .testTag("bid_option_$bid"),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = when {
                                        isSelected -> palette.accentBright
                                        isSuggested -> palette.accent.copy(alpha = 0.72f)
                                        else -> palette.glassBorder.copy(alpha = 0.75f)
                                    }
                                )
                            ) {
                                Box(
                                    modifier = Modifier.background(
                                        if (isSelected) {
                                            Brush.verticalGradient(
                                                listOf(
                                                    palette.accentBright.copy(alpha = if (palette.isLight) 0.34f else 0.40f),
                                                    palette.accent.copy(alpha = if (palette.isLight) 0.24f else 0.28f)
                                                )
                                            )
                                        } else {
                                            Brush.verticalGradient(
                                                listOf(
                                                    palette.glassHighlight,
                                                    palette.panel.copy(alpha = 0.78f)
                                                )
                                            )
                                        }
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$bid",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) palette.accentBright else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isSuggested && !isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(palette.accentBright)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            GoldPrimaryButton(
                text = "Bid $selectedBid",
                onClick = { onSubmitBid(selectedBid) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                testTag = "bid_confirm_button"
            )
        }
    }
}

@Composable
private fun RoundScoreboardOverlay(
    gameState: GameState,
    onNextRound: () -> Unit
) {
    val palette = LocalTablePalette.current
    val standings = remember(gameState) { ScoringEngine.computeStandings(gameState.players) }
    val goodColor = if (palette.isLight) Color(0xFF15803D) else SuccessMint
    val badColor = if (palette.isLight) Color(0xFFB91C1C) else ErrorCoral
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        PanelCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            highlighted = true
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Round ${gameState.currentRound} Complete",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.accentBright,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = palette.textMuted.copy(alpha = 0.22f))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Player", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.weight(1.4f))
                    Text("W/B", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                    Text("Round", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                    Text("Total", style = MaterialTheme.typography.labelSmall, color = palette.accentBright, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                }

                standings.forEach { st ->
                    val player = gameState.players[st.playerIndex]
                    val last = player.roundScores.lastOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${st.rank}. ${player.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (player.isHuman) palette.accentBright else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.4f)
                        )
                        Text(
                            text = last?.let { "${it.tricksWon}/${it.bid}" } ?: "–",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = last?.let {
                                val sign = if (it.roundScore.signum() >= 0) "+" else ""
                                "$sign${ScoringEngine.formatScore(it.roundScore)}"
                            } ?: "–",
                            style = MaterialTheme.typography.labelLarge,
                            color = if ((last?.roundScore?.signum() ?: 0) >= 0) goodColor else badColor,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = ScoringEngine.formatScore(player.totalScore),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accentBright,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                GoldPrimaryButton(
                    text = "Next Round",
                    onClick = onNextRound,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "next_round_button"
                )
            }
        }
    }
}
