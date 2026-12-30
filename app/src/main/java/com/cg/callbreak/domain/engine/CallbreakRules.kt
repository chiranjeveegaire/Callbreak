package com.cg.callbreak.domain.engine

import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.PlayedCard
import com.cg.callbreak.domain.model.ScoringRules
import com.cg.callbreak.domain.model.Suit

object CallbreakRules {

    /**
     * Returns all legal cards a player may play from [hand] given [currentTrick].
     *
     * Standard Callbreak rules:
     * 1. If leading (empty trick), any card in hand is legal.
     * 2. If holding at least one card of the leading suit, player MUST follow suit.
     *    Optional regional rule: if [ScoringRules.mustPlayHigherCardWhenFollowing] is enabled
     *    and no trump has beaten the lead suit (or trump was led), player must beat current
     *    winning card if able.
     * 3. If void in the leading suit:
     *    - Optional regional rule: if [ScoringRules.mustPlayTrumpWhenVoid] is enabled and player
     *      holds spades, player must play a spade (preferring an overtrump if possible).
     *    - Standard rule: any card in hand may be played.
     */
    fun getLegalCards(
        hand: List<Card>,
        currentTrick: List<PlayedCard>,
        rules: ScoringRules = ScoringRules()
    ): List<Card> {
        if (hand.isEmpty()) return emptyList()
        if (currentTrick.isEmpty()) return hand

        val leadSuit = currentTrick.first().card.suit
        val matchingSuit = hand.filter { it.suit == leadSuit }

        if (matchingSuit.isNotEmpty()) {
            if (!rules.mustPlayHigherCardWhenFollowing) {
                return matchingSuit
            }
            val currentWinner = determineWinningPlay(currentTrick)
            // Only force higher card if the winning card is of the lead suit (or lead suit is trump)
            if (currentWinner.card.suit == leadSuit) {
                val higher = matchingSuit.filter { it.rank.power > currentWinner.card.rank.power }
                if (higher.isNotEmpty()) return higher
            }
            return matchingSuit
        }

        if (rules.mustPlayTrumpWhenVoid) {
            val trumps = hand.filter { it.suit == Suit.TRUMP }
            if (trumps.isNotEmpty()) {
                val currentWinner = determineWinningPlay(currentTrick)
                val winningTrumps = trumps.filter { beats(it, currentWinner.card, leadSuit) }
                if (winningTrumps.isNotEmpty()) return winningTrumps
            }
        }

        return hand
    }

    fun isMoveLegal(
        card: Card,
        hand: List<Card>,
        currentTrick: List<PlayedCard>,
        rules: ScoringRules = ScoringRules()
    ): Boolean {
        if (card !in hand) return false
        if (currentTrick.any { it.card == card }) return false
        return card in getLegalCards(hand, currentTrick, rules)
    }

    /**
     * Determines which played card wins the trick.
     * - Any Spade (trump) beats non-trump suits.
     * - Among multiple Spades, highest rank wins.
     * - When no Spade is played, highest rank of the leading suit wins.
     */
    fun determineWinningPlay(trick: List<PlayedCard>): PlayedCard {
        require(trick.isNotEmpty()) { "Cannot determine winner of an empty trick" }
        val leadSuit = trick.first().card.suit

        return trick.reduce { best, candidate ->
            if (beats(candidate.card, best.card, leadSuit)) candidate else best
        }
    }

    fun beats(candidate: Card, currentBest: Card, leadSuit: Suit): Boolean {
        val candidateIsTrump = candidate.suit == Suit.TRUMP
        val bestIsTrump = currentBest.suit == Suit.TRUMP

        return when {
            candidateIsTrump && !bestIsTrump -> true
            !candidateIsTrump && bestIsTrump -> false
            candidateIsTrump && bestIsTrump -> candidate.rank.power > currentBest.rank.power
            candidate.suit == leadSuit && currentBest.suit != leadSuit -> true
            candidate.suit == leadSuit && currentBest.suit == leadSuit ->
                candidate.rank.power > currentBest.rank.power
            else -> false
        }
    }

    fun validateBid(bid: Int, maxBid: Int, minBid: Int = 1): Boolean {
        return bid in minBid..maxBid
    }
}
