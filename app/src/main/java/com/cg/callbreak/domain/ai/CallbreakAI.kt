package com.cg.callbreak.domain.ai

import com.cg.callbreak.domain.engine.CallbreakRules
import com.cg.callbreak.domain.model.AiDifficulty
import com.cg.callbreak.domain.model.AiPersonality
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.CompletedTrick
import com.cg.callbreak.domain.model.GameMode
import com.cg.callbreak.domain.model.PlayedCard
import com.cg.callbreak.domain.model.Rank
import com.cg.callbreak.domain.model.ScoringRules
import com.cg.callbreak.domain.model.Suit
import java.math.BigDecimal
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure, non-cheating Callbreak AI.
 * Only inspects publicly available information:
 * - AI's own hand
 * - Current trick plays
 * - Completed tricks in the current round
 * - Own & opponents' public bids, tricks won, and scores
 */
object CallbreakAI {

    data class PublicGameContext(
        val difficulty: AiDifficulty,
        val mode: GameMode,
        val rules: ScoringRules,
        val ownHand: List<Card>,
        val ownBid: Int?,
        val ownTricksWon: Int,
        val ownTotalScore: BigDecimal,
        val opponentScores: List<BigDecimal>,
        val currentTrick: List<PlayedCard>,
        val completedTricksThisRound: List<CompletedTrick>,
        val tricksRemaining: Int,
        val randomSeed: Long? = null,
        val personality: AiPersonality? = null
    ) {
        val playedCardsThisRound: Set<Card>
            get() = buildSet {
                completedTricksThisRound.forEach { t -> t.plays.forEach { add(it.card) } }
                currentTrick.forEach { add(it.card) }
            }
    }

    fun chooseBid(
        hand: List<Card>,
        difficulty: AiDifficulty,
        mode: GameMode,
        rules: ScoringRules,
        seed: Long? = null,
        personality: AiPersonality? = null
    ): Int {
        val minBid = rules.minBid
        val maxBid = rules.effectiveMaxBid(mode)
        val rng = seed?.let { Random(it) } ?: Random.Default

        val rawBid = if (personality != null) {
            when (personality) {
                AiPersonality.COMPETITIVE -> estimateHardBid(hand, mode, aggressivenessBias = 0.30)
                AiPersonality.BALANCED -> estimateNormalBid(hand)
                AiPersonality.ADAPTIVE -> estimateAdaptiveBid(hand, mode)
            }
        } else {
            when (difficulty) {
                AiDifficulty.EASY -> {
                    val aces = hand.count { it.rank == Rank.ACE }
                    val spades = hand.count { it.isTrump }
                    val base = (aces * 0.8 + spades * 0.35 + rng.nextDouble(-0.5, 0.9)).roundToInt()
                    base.coerceIn(minBid, if (mode.isSuper8) 6 else 5)
                }
                AiDifficulty.NORMAL -> estimateNormalBid(hand)
                AiDifficulty.HARD -> estimateHardBid(hand, mode)
            }
        }
        return rawBid.coerceIn(minBid, maxBid)
    }

    private fun estimateNormalBid(hand: List<Card>): Int {
        var expected = 0.0
        val bySuit = hand.groupBy { it.suit }

        for (suit in Suit.entries) {
            val cards = bySuit[suit].orEmpty().sortedByDescending { it.rank.power }
            if (cards.isEmpty()) continue
            val ranks = cards.map { it.rank }

            if (suit == Suit.TRUMP) {
                if (Rank.ACE in ranks) expected += 1.0
                if (Rank.KING in ranks && cards.size >= 2) expected += 0.85
                if (Rank.QUEEN in ranks && cards.size >= 3) expected += 0.65
                if (Rank.JACK in ranks && cards.size >= 4) expected += 0.45
                // Extra trump length produces ruffing tricks
                if (cards.size >= 4) expected += (cards.size - 3) * 0.55
            } else {
                if (Rank.ACE in ranks) expected += 0.92
                if (Rank.KING in ranks && cards.size >= 2) expected += 0.68
                if (Rank.QUEEN in ranks && cards.size >= 3) expected += 0.35
                // Short side suits enable trump cuts if we hold spades
                val spadeCount = bySuit[Suit.TRUMP].orEmpty().size
                if (spadeCount >= 2 && cards.size == 1 && Rank.ACE !in ranks) expected += 0.55
                if (spadeCount >= 3 && cards.isEmpty()) expected += 0.7
            }
        }
        return floor(expected + 0.25).toInt().coerceAtLeast(1)
    }

    private fun estimateHardBid(
        hand: List<Card>,
        mode: GameMode,
        aggressivenessBias: Double = 0.15
    ): Int {
        var expected = 0.0
        val bySuit = hand.groupBy { it.suit }
        val spades = bySuit[Suit.TRUMP].orEmpty().sortedByDescending { it.rank.power }
        val spadeCount = spades.size

        // Side suits evaluation including void / singleton cut opportunities
        var potentialCuts = 0.0
        for (suit in Suit.entries.filter { it != Suit.TRUMP }) {
            val cards = bySuit[suit].orEmpty().sortedByDescending { it.rank.power }
            val ranks = cards.map { it.rank }
            when (cards.size) {
                0 -> potentialCuts += 1.2
                1 -> {
                    if (Rank.ACE in ranks) expected += 0.98
                    else potentialCuts += 0.75
                }
                2 -> {
                    if (Rank.ACE in ranks) expected += 0.95
                    if (Rank.KING in ranks) expected += 0.72
                    if (Rank.ACE !in ranks && Rank.KING !in ranks) potentialCuts += 0.3
                }
                else -> {
                    if (Rank.ACE in ranks) expected += 0.90
                    if (Rank.KING in ranks) expected += 0.62
                    if (Rank.QUEEN in ranks && cards.size <= 4) expected += 0.32
                    // Very long side suit faces higher ruff risk
                    if (cards.size >= 5) expected -= 0.2
                }
            }
        }

        // Trump evaluation
        val spadeRanks = spades.map { it.rank }
        if (Rank.ACE in spadeRanks) expected += 1.0
        if (Rank.KING in spadeRanks) expected += if (spadeCount >= 2) 0.92 else 0.35
        if (Rank.QUEEN in spadeRanks) expected += if (spadeCount >= 3) 0.78 else 0.25
        if (Rank.JACK in spadeRanks) expected += if (spadeCount >= 4) 0.55 else 0.15
        if (Rank.TEN in spadeRanks && spadeCount >= 4) expected += 0.30

        val spareTrumps = (spadeCount - spadeRanks.count { it.power >= Rank.JACK.power }).coerceAtLeast(0)
        val ruffTricks = minOf(potentialCuts, spareTrumps * 0.9)
        expected += ruffTricks

        val bias = if (mode.isSuper8) aggressivenessBias + 0.05 else aggressivenessBias
        return floor(expected + bias).toInt().coerceIn(1, mode.tricksPerRound)
    }

    private fun estimateAdaptiveBid(hand: List<Card>, mode: GameMode): Int {
        // Rahul: balances sure winners with calculated trump control to minimize risky misses
        val hardEstimate = estimateHardBid(hand, mode, aggressivenessBias = 0.08)
        val normalEstimate = estimateNormalBid(hand)
        val spadeCount = hand.count { it.isTrump }
        return if (spadeCount >= 4) hardEstimate else ((hardEstimate + normalEstimate) / 2.0).roundToInt()
            .coerceIn(1, mode.tricksPerRound)
    }

    fun chooseCard(context: PublicGameContext): Card {
        val legal = CallbreakRules.getLegalCards(
            hand = context.ownHand,
            currentTrick = context.currentTrick,
            rules = context.rules
        )
        require(legal.isNotEmpty()) { "AI has no legal cards to play" }
        if (legal.size == 1) return legal.first()

        val rng = context.randomSeed?.let { Random(it) } ?: Random.Default
        return when (context.personality) {
            AiPersonality.COMPETITIVE -> chooseHardCard(legal, context, competitiveMode = true)
            AiPersonality.BALANCED -> chooseNormalCard(legal, context)
            AiPersonality.ADAPTIVE -> chooseAdaptiveCard(legal, context)
            null -> when (context.difficulty) {
                AiDifficulty.EASY -> chooseEasyCard(legal, context.currentTrick, rng)
                AiDifficulty.NORMAL -> chooseNormalCard(legal, context)
                AiDifficulty.HARD -> chooseHardCard(legal, context, competitiveMode = false)
            }
        }
    }

    private fun chooseEasyCard(
        legal: List<Card>,
        currentTrick: List<PlayedCard>,
        rng: Random
    ): Card {
        // Mostly plays simple valid cards with light randomness so beginners have fun
        if (rng.nextFloat() < 0.35f) {
            return legal[rng.nextInt(legal.size)]
        }
        return if (currentTrick.isEmpty()) {
            legal.sortedBy { it.rank.power }.first()
        } else {
            val winningPlay = CallbreakRules.determineWinningPlay(currentTrick)
            val leadSuit = currentTrick.first().card.suit
            val winners = legal.filter { CallbreakRules.beats(it, winningPlay.card, leadSuit) }
            if (winners.isNotEmpty()) winners.minBy { it.rank.power }
            else legal.minBy { it.rank.power }
        }
    }

    private fun chooseNormalCard(legal: List<Card>, ctx: PublicGameContext): Card {
        val played = ctx.playedCardsThisRound
        val needsTricks = ctx.ownTricksWon < (ctx.ownBid ?: 1)

        if (ctx.currentTrick.isEmpty()) {
            return chooseNormalLead(legal, played, needsTricks)
        }

        val leadSuit = ctx.currentTrick.first().card.suit
        val winningPlay = CallbreakRules.determineWinningPlay(ctx.currentTrick)
        val winners = legal.filter { CallbreakRules.beats(it, winningPlay.card, leadSuit) }

        if (winners.isNotEmpty()) {
            // If last to play, win with the lowest card that secures the trick
            if (ctx.currentTrick.size == 3) {
                return winners.minBy { cardCost(it, preserveTrump = !needsTricks) }
            }
            // Otherwise if we need tricks, play a solid winning card
            if (needsTricks) {
                val nonTrumpWinners = winners.filter { !it.isTrump }
                return if (nonTrumpWinners.isNotEmpty()) {
                    val master = nonTrumpWinners.firstOrNull { isMasterCard(it, played, ctx.ownHand) }
                    master ?: nonTrumpWinners.maxBy { it.rank.power }
                } else {
                    winners.minBy { it.rank.power }
                }
            }
        }

        // Cannot win or already made bid: discard lowest non-trump card
        val nonTrumps = legal.filter { !it.isTrump }
        return if (nonTrumps.isNotEmpty()) nonTrumps.minBy { it.rank.power }
        else legal.minBy { it.rank.power }
    }

    private fun chooseNormalLead(legal: List<Card>, played: Set<Card>, needsTricks: Boolean): Card {
        val nonTrumps = legal.filter { !it.isTrump }
        // Cash obvious master cards in side suits first
        val masters = nonTrumps.filter { isMasterCard(it, played, legal) }
        if (masters.isNotEmpty() && needsTricks) {
            return masters.maxBy { it.rank.power }
        }
        // Lead a low side suit card from a short suit to open ruff opportunities later
        if (nonTrumps.isNotEmpty()) {
            return nonTrumps.minWith(compareBy<Card> { it.rank.power }.thenBy { c ->
                nonTrumps.count { it.suit == c.suit }
            })
        }
        return if (needsTricks) legal.maxBy { it.rank.power } else legal.minBy { it.rank.power }
    }

    private fun chooseAdaptiveCard(legal: List<Card>, ctx: PublicGameContext): Card {
        val bid = ctx.ownBid ?: 1
        val needed = (bid - ctx.ownTricksWon).coerceAtLeast(0)
        // Rahul adapts smoothly: plays card-tracking hard line when bid is tight or trailing; balanced when safely ahead
        val maxOpp = ctx.opponentScores.maxOrNull() ?: ctx.ownTotalScore
        val trailingOrTight = needed > 0 || maxOpp > ctx.ownTotalScore || ctx.tricksRemaining <= 5
        return if (trailingOrTight) {
            chooseHardCard(legal, ctx, competitiveMode = false)
        } else {
            chooseNormalCard(legal, ctx)
        }
    }

    private fun chooseHardCard(
        legal: List<Card>,
        ctx: PublicGameContext,
        competitiveMode: Boolean = false
    ): Card {
        val played = ctx.playedCardsThisRound
        val bid = ctx.ownBid ?: 1
        val needed = (bid - ctx.ownTricksWon).coerceAtLeast(0)
        val behindLeader = ctx.opponentScores.maxOrNull()?.let { it > ctx.ownTotalScore } ?: false
        val urgencyToWin = needed > 0 || (behindLeader && ctx.tricksRemaining <= if (competitiveMode) 6 else 4)

        val opponentsVoidInSuit: Map<Suit, Int> = estimateOpponentVoids(ctx.completedTricksThisRound)

        if (ctx.currentTrick.isEmpty()) {
            return chooseHardLead(legal, played, opponentsVoidInSuit, urgencyToWin, needed, ctx.tricksRemaining)
        }

        val leadSuit = ctx.currentTrick.first().card.suit
        val winningPlay = CallbreakRules.determineWinningPlay(ctx.currentTrick)
        val isLastPlayer = ctx.currentTrick.size == 3
        val winners = legal.filter { CallbreakRules.beats(it, winningPlay.card, leadSuit) }

        if (winners.isEmpty()) {
            // Sluff wisely: keep singleton aces and protected high cards; dump risky middle/low cards
            return chooseBestDiscard(legal, played, keepHigh = urgencyToWin)
        }

        if (!urgencyToWin && !isLastPlayer) {
            // Avoid wasting high cards when bid is already satisfied
            val safeLoser = legal.filter { !CallbreakRules.beats(it, winningPlay.card, leadSuit) }
            if (safeLoser.isNotEmpty()) {
                return chooseBestDiscard(safeLoser, played, keepHigh = false)
            }
        }

        val nonTrumpWinners = winners.filter { !it.isTrump }
        val trumpWinners = winners.filter { it.isTrump }

        if (isLastPlayer) {
            // Always take cheaply when last to act
            return if (nonTrumpWinners.isNotEmpty()) nonTrumpWinners.minBy { it.rank.power }
            else trumpWinners.minBy { it.rank.power }
        }

        // Not last to act: avoid getting overtrumped cheaply or wasting King under Ace
        if (nonTrumpWinners.isNotEmpty()) {
            val masters = nonTrumpWinners.filter { isMasterCard(it, played, ctx.ownHand) }
            if (masters.isNotEmpty() && (opponentsVoidInSuit[leadSuit] ?: 0) == 0) {
                return masters.minBy { it.rank.power }
            }
            val safeWinner = nonTrumpWinners.sortedByDescending { it.rank.power }.first()
            return if (urgencyToWin || safeWinner.rank.power <= Rank.JACK.power) {
                safeWinner
            } else {
                val losers = legal.filter { !CallbreakRules.beats(it, winningPlay.card, leadSuit) }
                if (losers.isNotEmpty()) chooseBestDiscard(losers, played, keepHigh = true)
                else nonTrumpWinners.minBy { it.rank.power }
            }
        }

        // Must trump to win
        if (urgencyToWin) {
            val remainingPlayers = 3 - ctx.currentTrick.size
            // Play slightly higher trump if someone behind might overtrump and we really need this trick
            return if (remainingPlayers >= 1 && trumpWinners.size >= 2 && needed >= ctx.tricksRemaining - 1) {
                trumpWinners.sortedBy { it.rank.power }[1]
            } else {
                trumpWinners.minBy { it.rank.power }
            }
        }

        val nonTrumpDiscards = legal.filter { !it.isTrump }
        return if (nonTrumpDiscards.isNotEmpty()) chooseBestDiscard(nonTrumpDiscards, played, keepHigh = false)
        else legal.minBy { it.rank.power }
    }

    private fun chooseHardLead(
        legal: List<Card>,
        played: Set<Card>,
        voids: Map<Suit, Int>,
        urgencyToWin: Boolean,
        needed: Int,
        tricksRemaining: Int
    ): Card {
        val nonTrumps = legal.filter { !it.isTrump }
        val trumps = legal.filter { it.isTrump }

        // If we hold dominant trumps and want to bleed opponents' spades to cash side masters
        val masterTrumps = trumps.filter { isMasterCard(it, played, legal) }
        val sideMasters = nonTrumps.filter { isMasterCard(it, played, legal) }
        if (masterTrumps.isNotEmpty() && trumps.size >= 3 && sideMasters.isNotEmpty() && urgencyToWin) {
            return masterTrumps.maxBy { it.rank.power }
        }

        // Cash side suit masters where opponents are least likely to be void (won't get trumped)
        val safeMasters = sideMasters.sortedWith(
            compareBy<Card> { voids[it.suit] ?: 0 }
                .thenBy { legal.count { c -> c.suit == it.suit } }
                .thenByDescending { it.rank.power }
        )
        if (safeMasters.isNotEmpty() && (urgencyToWin || needed > 0 || tricksRemaining <= 3)) {
            return safeMasters.first()
        }

        // Duck from a short suit to create a future void when holding spades
        if (nonTrumps.isNotEmpty()) {
            val nonMasterSide = nonTrumps.filter { it !in sideMasters }
            if (nonMasterSide.isNotEmpty()) {
                return nonMasterSide.minWith(
                    compareBy<Card> {
                        if (trumps.isNotEmpty()) nonMasterSide.count { c -> c.suit == it.suit } else -nonMasterSide.count { c -> c.suit == it.suit }
                    }.thenBy { it.rank.power }
                )
            }
            return nonTrumps.minBy { it.rank.power }
        }

        return if (urgencyToWin) trumps.maxBy { it.rank.power } else trumps.minBy { it.rank.power }
    }

    private fun chooseBestDiscard(cards: List<Card>, played: Set<Card>, keepHigh: Boolean): Card {
        val nonTrumps = cards.filter { !it.isTrump }
        val pool = nonTrumps.ifEmpty { cards }

        // Preserve master cards and protected kings/queens when possible
        return pool.minBy { card ->
            val masterPenalty = if (isMasterCard(card, played, pool)) 100 else 0
            val suitCount = pool.count { it.suit == card.suit }
            // Prefer discarding useless high-risk losers (e.g., lone Jack/10) only when not keeping highs,
            // or lowest card in a suit where we want to create a void.
            val voidBonus = if (suitCount == 1 && card.rank.power <= Rank.TEN.power) -6 else 0
            val trumpPenalty = if (card.isTrump) 50 else 0
            val rankWeight = if (keepHigh) card.rank.power else card.rank.power / 2
            trumpPenalty + masterPenalty + rankWeight + voidBonus
        }
    }

    private fun isMasterCard(card: Card, played: Set<Card>, ownHand: List<Card>): Boolean {
        val known = played + ownHand
        return Rank.entries
            .filter { it.power > card.rank.power }
            .all { higherRank -> Card(card.suit, higherRank) in known }
    }

    private fun estimateOpponentVoids(tricks: List<CompletedTrick>): Map<Suit, Int> {
        val voidPlayersBySuit = mutableMapOf<Suit, MutableSet<Int>>()
        for (trick in tricks) {
            for (play in trick.plays) {
                if (play.card.suit != trick.leadSuit) {
                    voidPlayersBySuit.getOrPut(trick.leadSuit) { mutableSetOf() }.add(play.playerIndex)
                }
            }
        }
        return voidPlayersBySuit.mapValues { it.value.size }
    }

    private fun cardCost(card: Card, preserveTrump: Boolean): Int {
        val trumpBias = if (card.isTrump) (if (preserveTrump) 40 else 15) else 0
        return trumpBias + card.rank.power
    }
}
