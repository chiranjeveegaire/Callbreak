package com.cg.callbreak.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cg.callbreak.R
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.CardBackStyle
import com.cg.callbreak.domain.model.CardDeckStyle
import com.cg.callbreak.domain.model.Rank
import com.cg.callbreak.domain.model.Suit
import com.cg.callbreak.ui.theme.ChampagneGold
import com.cg.callbreak.ui.theme.SuccessMint

/** Exact aspect ratio of the reference playing cards (198px / 141px ≈ 1.404). */
const val REFERENCE_CARD_ASPECT_RATIO: Float = 198f / 141f

/** Exact corner-radius fraction of the reference card styling (10px / 141px ≈ 0.071). */
private const val REFERENCE_CORNER_RATIO: Float = 10f / 141f

private val CardFrameBorderColor = Color(0xFF333333)
private val IllegalCardBorderColor = Color(0xFF8B939C)
private val IllegalCardScrim = Color(0xFF4B5563)

/**
 * Exhaustive compile-time lookup mapping all 52 cards to their bundled lossless
 * native-resolution reference PNG drawables (sourced from Singh-17/Rummy, Unlicense).
 */
@DrawableRes
fun cardFaceDrawableRes(card: Card): Int = when (card.suit) {
    Suit.CLUBS -> when (card.rank) {
        Rank.ACE -> R.drawable.card_clubs_ace
        Rank.TWO -> R.drawable.card_clubs_two
        Rank.THREE -> R.drawable.card_clubs_three
        Rank.FOUR -> R.drawable.card_clubs_four
        Rank.FIVE -> R.drawable.card_clubs_five
        Rank.SIX -> R.drawable.card_clubs_six
        Rank.SEVEN -> R.drawable.card_clubs_seven
        Rank.EIGHT -> R.drawable.card_clubs_eight
        Rank.NINE -> R.drawable.card_clubs_nine
        Rank.TEN -> R.drawable.card_clubs_ten
        Rank.JACK -> R.drawable.card_clubs_jack
        Rank.QUEEN -> R.drawable.card_clubs_queen
        Rank.KING -> R.drawable.card_clubs_king
    }
    Suit.HEARTS -> when (card.rank) {
        Rank.ACE -> R.drawable.card_hearts_ace
        Rank.TWO -> R.drawable.card_hearts_two
        Rank.THREE -> R.drawable.card_hearts_three
        Rank.FOUR -> R.drawable.card_hearts_four
        Rank.FIVE -> R.drawable.card_hearts_five
        Rank.SIX -> R.drawable.card_hearts_six
        Rank.SEVEN -> R.drawable.card_hearts_seven
        Rank.EIGHT -> R.drawable.card_hearts_eight
        Rank.NINE -> R.drawable.card_hearts_nine
        Rank.TEN -> R.drawable.card_hearts_ten
        Rank.JACK -> R.drawable.card_hearts_jack
        Rank.QUEEN -> R.drawable.card_hearts_queen
        Rank.KING -> R.drawable.card_hearts_king
    }
    Suit.SPADES -> when (card.rank) {
        Rank.ACE -> R.drawable.card_spades_ace
        Rank.TWO -> R.drawable.card_spades_two
        Rank.THREE -> R.drawable.card_spades_three
        Rank.FOUR -> R.drawable.card_spades_four
        Rank.FIVE -> R.drawable.card_spades_five
        Rank.SIX -> R.drawable.card_spades_six
        Rank.SEVEN -> R.drawable.card_spades_seven
        Rank.EIGHT -> R.drawable.card_spades_eight
        Rank.NINE -> R.drawable.card_spades_nine
        Rank.TEN -> R.drawable.card_spades_ten
        Rank.JACK -> R.drawable.card_spades_jack
        Rank.QUEEN -> R.drawable.card_spades_queen
        Rank.KING -> R.drawable.card_spades_king
    }
    Suit.DIAMONDS -> when (card.rank) {
        Rank.ACE -> R.drawable.card_diamonds_ace
        Rank.TWO -> R.drawable.card_diamonds_two
        Rank.THREE -> R.drawable.card_diamonds_three
        Rank.FOUR -> R.drawable.card_diamonds_four
        Rank.FIVE -> R.drawable.card_diamonds_five
        Rank.SIX -> R.drawable.card_diamonds_six
        Rank.SEVEN -> R.drawable.card_diamonds_seven
        Rank.EIGHT -> R.drawable.card_diamonds_eight
        Rank.NINE -> R.drawable.card_diamonds_nine
        Rank.TEN -> R.drawable.card_diamonds_ten
        Rank.JACK -> R.drawable.card_diamonds_jack
        Rank.QUEEN -> R.drawable.card_diamonds_queen
        Rank.KING -> R.drawable.card_diamonds_king
    }
}

private fun cardAccessibilityLabel(card: Card, isLegal: Boolean): String {
    val rankName = when (card.rank) {
        Rank.ACE -> "Ace"
        Rank.TWO -> "Two"
        Rank.THREE -> "Three"
        Rank.FOUR -> "Four"
        Rank.FIVE -> "Five"
        Rank.SIX -> "Six"
        Rank.SEVEN -> "Seven"
        Rank.EIGHT -> "Eight"
        Rank.NINE -> "Nine"
        Rank.TEN -> "Ten"
        Rank.JACK -> "Jack"
        Rank.QUEEN -> "Queen"
        Rank.KING -> "King"
    }
    val suitName = when (card.suit) {
        Suit.SPADES -> "Spades"
        Suit.HEARTS -> "Hearts"
        Suit.DIAMONDS -> "Diamonds"
        Suit.CLUBS -> "Clubs"
    }
    return if (isLegal) "$rankName of $suitName" else "$rankName of $suitName, cannot play"
}

/**
 * Renders the exact bundled reference playing-card face artwork with crisp `#333` border,
 * rounded corners, lightweight elevation shadow, and clear gameplay state overlays
 * (selected gold lift, winning trick green border, and greyed-out scrim for illegal cards).
 */
@Composable
fun PlayingCardView(
    card: Card,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") deckStyle: CardDeckStyle = CardDeckStyle.CLASSIC_WHITE,
    width: Dp = 68.dp,
    height: Dp = width * REFERENCE_CARD_ASPECT_RATIO,
    isSelected: Boolean = false,
    isLegal: Boolean = true,
    isHinted: Boolean = false,
    isWinningHighlight: Boolean = false
) {
    val resId = remember(card.suit, card.rank) { cardFaceDrawableRes(card) }
    val cornerRadius = (width * REFERENCE_CORNER_RATIO).coerceIn(3.dp, 12.dp)
    val shape = RoundedCornerShape(cornerRadius)
    val label = remember(card.suit, card.rank, isLegal) { cardAccessibilityLabel(card, isLegal) }

    val borderStroke = when {
        isWinningHighlight -> BorderStroke(2.2.dp, SuccessMint)
        isSelected || isHinted -> BorderStroke(2.2.dp, ChampagneGold)
        !isLegal -> BorderStroke(1.dp, IllegalCardBorderColor)
        else -> BorderStroke(1.dp, CardFrameBorderColor)
    }

    val shadowElevation = when {
        isSelected || isHinted -> 10.dp
        !isLegal -> 1.dp
        else -> 4.dp
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                translationY = if (isSelected || isHinted) -12f else 0f
                scaleX = if (isSelected || isHinted) 1.045f else 1f
                scaleY = if (isSelected || isHinted) 1.045f else 1f
                alpha = if (isLegal) 1f else 0.70f
            }
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = if (isWinningHighlight) SuccessMint else Color.Black.copy(alpha = 0.55f),
                spotColor = when {
                    isWinningHighlight -> SuccessMint
                    isSelected || isHinted -> ChampagneGold
                    else -> Color.Black.copy(alpha = 0.55f)
                }
            )
            .clip(shape)
            .background(Color.White)
            .semantics { contentDescription = label }
    ) {
        Image(
            bitmap = ImageBitmap.imageResource(id = resId),
            contentDescription = label,
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.High,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isLegal) 1f else 0.86f)
        )

        // Greyed-out veil on unplayable cards so illegal cards stay immediately legible
        if (!isLegal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(IllegalCardScrim.copy(alpha = 0.42f))
            )
        }

        // Crisp outer frame border drawn on top so artwork corners never overlap the border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(borderStroke, shape)
        )
    }
}

/**
 * Renders the exact bundled reference playing-card back artwork (`card_back_ref.png`).
 */
@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") backStyle: CardBackStyle = CardBackStyle.EMERALD_CREST,
    width: Dp = 44.dp,
    height: Dp = width * REFERENCE_CARD_ASPECT_RATIO
) {
    val cornerRadius = (width * REFERENCE_CORNER_RATIO).coerceIn(2.dp, 10.dp)
    val shape = RoundedCornerShape(cornerRadius)
    val borderWidth = if (width < 22.dp) 0.75.dp else 1.dp

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(elevation = if (width < 22.dp) 1.5.dp else 4.dp, shape = shape)
            .clip(shape)
            .background(Color.White)
    ) {
        Image(
            bitmap = ImageBitmap.imageResource(id = R.drawable.card_back_ref),
            contentDescription = "Face-down playing card",
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.High,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(BorderStroke(borderWidth, CardFrameBorderColor), shape)
        )
    }
}

/** Retained for compatibility with suit color consumers across the app. */
fun resolveSuitColor(suit: Suit, deckStyle: CardDeckStyle): Color = when (deckStyle) {
    CardDeckStyle.HIGH_CONTRAST -> when (suit) {
        Suit.SPADES -> Color(0xFF101317)
        Suit.HEARTS -> Color(0xFFD92338)
        Suit.DIAMONDS -> Color(0xFF0A66C2)
        Suit.CLUBS -> Color(0xFF127A43)
    }
    CardDeckStyle.DARK_PREMIUM -> when (suit) {
        Suit.SPADES, Suit.CLUBS -> Color(0xFFE7EEF6)
        Suit.HEARTS, Suit.DIAMONDS -> Color(0xFFF05E6C)
    }
    else -> when (suit) {
        Suit.SPADES, Suit.CLUBS -> Color(0xFF111111)
        Suit.HEARTS, Suit.DIAMONDS -> Color(0xFFD40000)
    }
}
