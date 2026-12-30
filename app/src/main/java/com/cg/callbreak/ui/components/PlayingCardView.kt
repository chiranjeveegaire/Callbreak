package com.cg.callbreak.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.CardBackStyle
import com.cg.callbreak.domain.model.CardDeckStyle
import com.cg.callbreak.domain.model.Rank
import com.cg.callbreak.domain.model.Suit
import com.cg.callbreak.ui.theme.ChampagneGold
import com.cg.callbreak.ui.theme.GoldBright
import com.cg.callbreak.ui.theme.PlayfairDisplayFontFamily
import com.cg.callbreak.ui.theme.SuitBlueHighContrast
import com.cg.callbreak.ui.theme.SuitCrimson
import com.cg.callbreak.ui.theme.SuitGreenHighContrast
import com.cg.callbreak.ui.theme.SuitObsidian

/**
 * Buttery-smooth 3D Frosted Crystal Glass Playing Card:
 * - Zero heavy animation fanout on idle cards (locked 60/120fps)
 * - Sculpted 3D thickness edge + specular glass rim + diagonal gleam cached via drawWithCache
 * - Unmistakably greyed-out desaturated overlay on illegal cards that cannot be sent
 * - For A–10: clean oversized rank + single bold suit emblem ("group logo")
 * - For K / Q / J: classic double-headed mirrored court face illustrations
 */
@Composable
fun PlayingCardView(
    card: Card,
    modifier: Modifier = Modifier,
    deckStyle: CardDeckStyle = CardDeckStyle.CLASSIC_WHITE,
    width: Dp = 64.dp,
    height: Dp = 94.dp,
    isSelected: Boolean = false,
    isLegal: Boolean = true,
    isHinted: Boolean = false,
    isWinningHighlight: Boolean = false,
    compact: Boolean = false
) {
    val isDarkDeck = deckStyle == CardDeckStyle.DARK_PREMIUM
    val isRoyal = card.rank.power in 11..13
    val isAceOfSpades = card.suit == Suit.SPADES && card.rank == Rank.ACE
    val suitColor = resolveSuitColor(card.suit, deckStyle)
    val displaySuitColor = when {
        !isLegal -> Color(0xFF475569)
        isAceOfSpades && isDarkDeck -> GoldBright
        else -> suitColor
    }
    val goldAccent = if (isDarkDeck) GoldBright else ChampagneGold

    val faceBrush = remember(deckStyle, isLegal) {
        val colors = when {
            !isLegal -> listOf(Color(0xFFD5DCE3), Color(0xFFBCC6D0), Color(0xFFA7B2BD))
            isDarkDeck -> listOf(Color(0xEE2A313D), Color(0xE8181D26), Color(0xEE10141B))
            else -> listOf(Color(0xFAFFFFFF), Color(0xF2F2F6FA), Color(0xEEE1E7EE))
        }
        Brush.linearGradient(colors = colors, start = Offset.Zero, end = Offset(180f, 320f))
    }

    val edgeSlabColor = when {
        !isLegal -> Color(0xFF7B8794)
        isSelected -> ChampagneGold.copy(alpha = 0.85f)
        isWinningHighlight -> Color(0xFF22C55E).copy(alpha = 0.90f)
        isDarkDeck -> Color(0xFF0A0D12)
        else -> Color(0xFFAAB6C2)
    }

    val borderBrush = remember(isSelected, isWinningHighlight, isHinted, isLegal, isDarkDeck, isRoyal, isAceOfSpades) {
        val start = when {
            !isLegal -> Color(0xFF94A3B8)
            isSelected || isHinted -> GoldBright
            isWinningHighlight -> Color(0xFF4ADE80)
            isDarkDeck -> Color.White.copy(alpha = 0.36f)
            else -> Color.White.copy(alpha = 0.96f)
        }
        val end = when {
            !isLegal -> Color(0xFF64748B)
            isSelected || isHinted -> ChampagneGold
            isWinningHighlight -> Color(0xFF16A34A)
            isRoyal || isAceOfSpades -> ChampagneGold.copy(alpha = 0.72f)
            isDarkDeck -> ChampagneGold.copy(alpha = 0.35f)
            else -> Color(0xFFBAC6D1)
        }
        Brush.linearGradient(listOf(start, end))
    }

    val borderWidth = if (isSelected || isWinningHighlight || isHinted) 2.dp else 1.15.dp
    val cornerRadius = (width.value * 0.14f).dp.coerceIn(7.dp, 13.dp)
    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val thicknessDp = if (isSelected) 3.dp else 2.dp
    val scale = if (isSelected) 1.06f else if (isWinningHighlight) 1.05f else 1f
    val translateLift = if (isSelected) -10f else 0f

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer {
                translationY = translateLift * density
                scaleX = scale
                scaleY = scale
                alpha = if (isLegal) 1f else 0.72f
            }
    ) {
        // 3D glass slab extrusion edge underneath the card face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = thicknessDp)
                .clip(cardShape)
                .background(edgeSlabColor)
        )

        // Main sculpted crystal glass face (static lightweight elevation, no animation thrashing)
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(borderWidth, borderBrush),
            shadowElevation = if (isWinningHighlight) 8.dp else if (isSelected) 6.dp else if (isLegal) 3.dp else 1.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(faceBrush)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val cr = cornerRadius.toPx()
                        val sheen = Path().apply {
                            moveTo(0f, h * 0.40f)
                            lineTo(w * 0.72f, 0f)
                            lineTo(w, 0f)
                            lineTo(0f, h * 0.62f)
                            close()
                        }
                        val lipBrush = Brush.horizontalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isLegal) 0.90f else 0.30f),
                                Color.White.copy(alpha = if (isLegal) 0.42f else 0.14f),
                                Color.White.copy(alpha = if (isLegal) 0.85f else 0.30f)
                            )
                        )
                        val pad = w * 0.055f
                        val innerRectTopLeft = Offset(pad, pad)
                        val innerRectSize = Size(w - pad * 2f, h - pad * 2f)
                        val innerCr = CornerRadius((cr - pad * 0.45f).coerceAtLeast(3f))
                        val bevelColor = when {
                            !isLegal -> Color(0xFF64748B).copy(alpha = 0.25f)
                            isRoyal || isAceOfSpades -> goldAccent.copy(alpha = 0.42f)
                            else -> Color.White.copy(alpha = if (isDarkDeck) 0.14f else 0.58f)
                        }
                        val bevelStroke = Stroke(width = if (isRoyal || isAceOfSpades) 1.2f else 0.9f)
                        val sheenColor = Color.White.copy(alpha = if (!isLegal) 0.10f else if (isDarkDeck) 0.11f else 0.50f)

                        onDrawBehind {
                            drawPath(path = sheen, color = sheenColor)
                            drawLine(
                                brush = lipBrush,
                                start = Offset(cr * 0.6f, 1.5f),
                                end = Offset(w - cr * 0.6f, 1.5f),
                                strokeWidth = 2.0f
                            )
                            drawRoundRect(
                                color = bevelColor,
                                topLeft = innerRectTopLeft,
                                size = innerRectSize,
                                cornerRadius = innerCr,
                                style = bevelStroke
                            )
                            when {
                                isAceOfSpades -> drawAceOfSpadesArtwork(
                                    suitColor = displaySuitColor,
                                    gold = if (isLegal) goldAccent else Color(0xFF64748B)
                                )
                                isRoyal -> drawClassicCourtCard(
                                    rank = card.rank,
                                    suit = card.suit,
                                    suitColor = displaySuitColor,
                                    gold = if (isLegal) goldAccent else Color(0xFF64748B),
                                    isDarkDeck = isDarkDeck
                                )
                                else -> drawSingleGroupLogo(
                                    suit = card.suit,
                                    suitColor = displaySuitColor,
                                    isDarkDeck = isDarkDeck
                                )
                            }
                        }
                    }
            ) {
                // Top-left corner rank + suit
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = if (compact) 3.5.dp else 4.5.dp,
                            top = if (compact) 1.5.dp else 2.5.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((-3.5).dp)
                ) {
                    Text(
                        text = card.rank.label,
                        color = displaySuitColor,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (width.value * if (compact) 0.27f else 0.26f).sp,
                        maxLines = 1
                    )
                    Text(
                        text = card.suit.symbol,
                        color = displaySuitColor,
                        fontSize = (width.value * if (compact) 0.21f else 0.19f).sp,
                        maxLines = 1
                    )
                }

                // Inverted bottom-right corner index
                if (!compact) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.5.dp, bottom = 2.5.dp)
                            .rotate(180f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((-3.5).dp)
                    ) {
                        Text(
                            text = card.rank.label,
                            color = displaySuitColor.copy(alpha = 0.88f),
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (width.value * 0.21f).sp,
                            maxLines = 1
                        )
                        Text(
                            text = card.suit.symbol,
                            color = displaySuitColor.copy(alpha = 0.88f),
                            fontSize = (width.value * 0.16f).sp,
                            maxLines = 1
                        )
                    }
                }

                // Distinct greyed-out scrim overlay for illegal / unplayable cards
                if (!isLegal) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF334155).copy(alpha = 0.34f))
                    )
                }
            }
        }
    }
}

@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    backStyle: CardBackStyle = CardBackStyle.EMERALD_CREST,
    width: Dp = 44.dp,
    height: Dp = 64.dp
) {
    val (primary, secondary, trim) = when (backStyle) {
        CardBackStyle.EMERALD_CREST -> Triple(Color(0xFF0E634A), Color(0xFF05271D), ChampagneGold)
        CardBackStyle.GOLD_DIAMOND -> Triple(Color(0xFF8C6715), Color(0xFF3E2C06), Color(0xFFF6D97A))
        CardBackStyle.ROYAL_NAVY -> Triple(Color(0xFF173D6E), Color(0xFF091A33), Color(0xFFE6C873))
        CardBackStyle.CRIMSON_WEAVE -> Triple(Color(0xFF821E2D), Color(0xFF3F0C14), Color(0xFFEBCC78))
    }
    val cornerRadius = (width.value * 0.14f).dp.coerceIn(5.dp, 12.dp)
    val outerShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val innerShape = remember(cornerRadius) { RoundedCornerShape((cornerRadius.value * 0.62f).dp) }

    Box(modifier = modifier.size(width = width, height = height)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 1.5.dp)
                .clip(outerShape)
                .background(secondary)
        )
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = outerShape,
            color = Color(0xEEF5F8FA),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f)),
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding((width.value * 0.055f).dp.coerceIn(2.dp, 4.dp))
                    .clip(innerShape)
                    .background(Brush.radialGradient(listOf(primary, secondary)))
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        val cy = h / 2f
                        val diamond = Path().apply {
                            moveTo(cx, cy - h * 0.25f)
                            lineTo(cx + w * 0.26f, cy)
                            lineTo(cx, cy + h * 0.25f)
                            lineTo(cx - w * 0.26f, cy)
                            close()
                        }
                        val shine = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(0f, h * 0.55f)
                            close()
                        }
                        val step = (w * 0.24f).coerceAtLeast(6f)
                        val pipSize = w * 0.21f
                        onDrawBehind {
                            var d = -h
                            while (d < w + h) {
                                drawLine(trim.copy(alpha = 0.16f), Offset(d, 0f), Offset(d + h, h), strokeWidth = 0.9f)
                                drawLine(trim.copy(alpha = 0.16f), Offset(d, h), Offset(d + h, 0f), strokeWidth = 0.9f)
                                d += step
                            }
                            drawPath(diamond, color = secondary.copy(alpha = 0.90f))
                            drawPath(diamond, color = trim.copy(alpha = 0.92f), style = Stroke(width = 1.4f))
                            translate(left = cx - pipSize / 2f, top = cy - pipSize / 2f) {
                                drawSuitShape(Suit.SPADES, pipSize, pipSize, trim.copy(alpha = 0.92f))
                            }
                            drawPath(shine, Color.White.copy(alpha = 0.12f))
                        }
                    }
            )
        }
    }
}

fun resolveSuitColor(suit: Suit, deckStyle: CardDeckStyle): Color = when (deckStyle) {
    CardDeckStyle.HIGH_CONTRAST -> when (suit) {
        Suit.SPADES -> SuitObsidian
        Suit.HEARTS -> SuitCrimson
        Suit.DIAMONDS -> SuitBlueHighContrast
        Suit.CLUBS -> SuitGreenHighContrast
    }
    CardDeckStyle.DARK_PREMIUM -> when (suit) {
        Suit.SPADES -> GoldBright
        Suit.HEARTS -> Color(0xFFFF6E6E)
        Suit.DIAMONDS -> Color(0xFFFFA15C)
        Suit.CLUBS -> Color(0xFF9BE8DB)
    }
    else -> if (suit.isRed) Color(0xFFC21E2C) else Color(0xFF0F172A)
}

/**
 * Clean, single oversized suit logo ("group logo") for Ace and 2–10 cards,
 * nested inside a soft frosted crystal halo.
 */
private fun DrawScope.drawSingleGroupLogo(
    suit: Suit,
    suitColor: Color,
    isDarkDeck: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height / 2f + size.height * 0.04f
    val haloR = size.width * 0.27f

    drawCircle(
        color = suitColor.copy(alpha = if (isDarkDeck) 0.14f else 0.08f),
        radius = haloR * 1.15f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = suitColor.copy(alpha = if (isDarkDeck) 0.26f else 0.14f),
        radius = haloR,
        center = Offset(cx, cy),
        style = Stroke(width = 1.1f)
    )

    val glyphSize = size.width * 0.44f
    translate(left = cx - glyphSize / 2f, top = cy - glyphSize / 2f + 1.5f) {
        drawSuitShape(suit, glyphSize, glyphSize, Color.Black.copy(alpha = 0.14f))
    }
    translate(left = cx - glyphSize / 2f, top = cy - glyphSize / 2f) {
        drawSuitShape(suit, glyphSize, glyphSize, suitColor)
    }
}

internal fun DrawScope.drawSuitShape(
    suit: Suit,
    w: Float,
    h: Float,
    color: Color
) {
    val cx = w / 2f
    val cy = h / 2f

    when (suit) {
        Suit.SPADES -> {
            val path = Path().apply {
                moveTo(cx, h * 0.04f)
                cubicTo(w * 0.98f, h * 0.42f, w * 0.98f, h * 0.78f, cx + w * 0.08f, h * 0.68f)
                lineTo(cx + w * 0.23f, h * 0.95f)
                lineTo(cx - w * 0.23f, h * 0.95f)
                lineTo(cx - w * 0.08f, h * 0.68f)
                cubicTo(w * 0.02f, h * 0.78f, w * 0.02f, h * 0.42f, cx, h * 0.04f)
                close()
            }
            drawPath(path, color = color)
        }
        Suit.HEARTS -> {
            val path = Path().apply {
                moveTo(cx, h * 0.92f)
                cubicTo(w * 0.01f, h * 0.55f, w * 0.01f, h * 0.07f, cx, h * 0.30f)
                cubicTo(w * 0.99f, h * 0.07f, w * 0.99f, h * 0.55f, cx, h * 0.92f)
                close()
            }
            drawPath(path, color = color)
        }
        Suit.DIAMONDS -> {
            val path = Path().apply {
                moveTo(cx, h * 0.04f)
                lineTo(w * 0.88f, cy)
                lineTo(cx, h * 0.96f)
                lineTo(w * 0.12f, cy)
                close()
            }
            drawPath(path, color = color)
        }
        Suit.CLUBS -> {
            val r = w * 0.24f
            drawCircle(color = color, radius = r, center = Offset(cx, h * 0.28f))
            drawCircle(color = color, radius = r, center = Offset(w * 0.26f, h * 0.56f))
            drawCircle(color = color, radius = r, center = Offset(w * 0.74f, h * 0.56f))
            val stem = Path().apply {
                moveTo(cx, h * 0.49f)
                lineTo(cx + w * 0.21f, h * 0.95f)
                lineTo(cx - w * 0.21f, h * 0.95f)
                close()
            }
            drawPath(stem, color = color)
        }
    }
}
