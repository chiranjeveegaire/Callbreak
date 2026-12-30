package com.cg.callbreak

import com.cg.callbreak.domain.ai.CallbreakAI
import com.cg.callbreak.domain.engine.CallbreakEngine
import com.cg.callbreak.domain.engine.CallbreakRules
import com.cg.callbreak.domain.engine.DeckDealer
import com.cg.callbreak.domain.engine.ScoringEngine
import com.cg.callbreak.domain.model.AiDifficulty
import com.cg.callbreak.domain.model.AiPersonality
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.GameMode
import com.cg.callbreak.domain.model.GamePhase
import com.cg.callbreak.domain.model.PlayedCard
import com.cg.callbreak.domain.model.Rank
import com.cg.callbreak.domain.model.ScoringRules
import com.cg.callbreak.domain.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CallbreakEngineAndRulesTest {

    @Test
    fun deckContainsExactly52UniqueCards() {
        val deck = DeckDealer.createShuffledDeck(seed = 12345L)
        assertEquals(52, deck.size)
        assertEquals(52, deck.toSet().size)
    }

    @Test
    fun classicDealDistributes13UniqueCardsPerPlayer() {
        val hands = DeckDealer.dealHands(GameMode.OFFLINE_CLASSIC, seed = 42L)
        assertEquals(4, hands.size)
        hands.forEach { assertEquals(13, it.size) }
        val all = hands.flatten()
        assertEquals(52, all.size)
        assertEquals(52, all.toSet().size)
    }

    @Test
    fun super8DealDistributes8UniqueCardsPerPlayer() {
        val hands = DeckDealer.dealHands(GameMode.SUPER_8, seed = 99L)
        assertEquals(4, hands.size)
        hands.forEach { assertEquals(8, it.size) }
        assertEquals(32, hands.flatten().toSet().size)
    }

    @Test
    fun mustFollowLeadSuitAndBeatWinnerWhenPossible() {
        val hand = listOf(
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.HEARTS, Rank.FOUR),
            Card(Suit.HEARTS, Rank.KING),
            Card(Suit.CLUBS, Rank.TWO)
        )
        val trick = listOf(PlayedCard(0, Card(Suit.HEARTS, Rank.TEN)))
        val legal = CallbreakRules.getLegalCards(hand, trick)
        assertEquals(listOf(Card(Suit.HEARTS, Rank.KING)), legal)
        assertFalse(CallbreakRules.isMoveLegal(Card(Suit.HEARTS, Rank.FOUR), hand, trick))
        assertFalse(CallbreakRules.isMoveLegal(Card(Suit.SPADES, Rank.ACE), hand, trick))

        // If player cannot beat the winning lead card, any card of the lead suit is legal
        val lowTrick = listOf(PlayedCard(0, Card(Suit.HEARTS, Rank.ACE)))
        val legalLow = CallbreakRules.getLegalCards(hand, lowTrick)
        assertEquals(2, legalLow.size)
        assertTrue(legalLow.all { it.suit == Suit.HEARTS })
    }

    @Test
    fun voidPlayerMustPlayWinningSpadeWhenAble() {
        val hand = listOf(
            Card(Suit.SPADES, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.KING)
        )
        val trick = listOf(PlayedCard(0, Card(Suit.HEARTS, Rank.ACE)))
        val legal = CallbreakRules.getLegalCards(hand, trick)
        assertEquals(listOf(Card(Suit.SPADES, Rank.TWO)), legal)
    }

    @Test
    fun voidPlayerMustOvertrumpWhenHigherSpadeAvailableAndMayDiscardIfCannotWin() {
        val hand = listOf(
            Card(Suit.SPADES, Rank.FOUR),
            Card(Suit.SPADES, Rank.KING),
            Card(Suit.DIAMONDS, Rank.THREE)
        )
        val trickWithTenSpade = listOf(
            PlayedCard(0, Card(Suit.HEARTS, Rank.ACE)),
            PlayedCard(1, Card(Suit.SPADES, Rank.TEN))
        )
        assertEquals(
            listOf(Card(Suit.SPADES, Rank.KING)),
            CallbreakRules.getLegalCards(hand, trickWithTenSpade)
        )

        val trickWithAceSpade = listOf(
            PlayedCard(0, Card(Suit.HEARTS, Rank.FIVE)),
            PlayedCard(1, Card(Suit.SPADES, Rank.ACE))
        )
        // None of player's spades can beat Ace of Spades, so any card may be discarded
        assertEquals(3, CallbreakRules.getLegalCards(hand, trickWithAceSpade).size)
    }

    @Test
    fun regionalRuleForcesTrumpWhenVoid() {
        val hand = listOf(
            Card(Suit.SPADES, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.KING)
        )
        val trick = listOf(PlayedCard(0, Card(Suit.HEARTS, Rank.ACE)))
        val legal = CallbreakRules.getLegalCards(hand, trick, ScoringRules(mustPlayTrumpWhenVoid = true))
        assertEquals(listOf(Card(Suit.SPADES, Rank.TWO)), legal)
    }

    @Test
    fun spadeTrumpBeatsNonTrumpAceAndHigherSpadeWins() {
        val trick1 = listOf(
            PlayedCard(0, Card(Suit.HEARTS, Rank.ACE)),
            PlayedCard(1, Card(Suit.SPADES, Rank.TWO)),
            PlayedCard(2, Card(Suit.CLUBS, Rank.KING)),
            PlayedCard(3, Card(Suit.HEARTS, Rank.QUEEN))
        )
        assertEquals(1, CallbreakRules.determineWinningPlay(trick1).playerIndex)

        val trick2 = listOf(
            PlayedCard(0, Card(Suit.HEARTS, Rank.ACE)),
            PlayedCard(1, Card(Suit.SPADES, Rank.TWO)),
            PlayedCard(2, Card(Suit.SPADES, Rank.NINE)),
            PlayedCard(3, Card(Suit.SPADES, Rank.FIVE))
        )
        assertEquals(2, CallbreakRules.determineWinningPlay(trick2).playerIndex)
    }

    @Test
    fun highestLeadSuitWinsWhenNoTrumpPlayed() {
        val trick = listOf(
            PlayedCard(0, Card(Suit.DIAMONDS, Rank.TEN)),
            PlayedCard(1, Card(Suit.CLUBS, Rank.ACE)),
            PlayedCard(2, Card(Suit.DIAMONDS, Rank.KING)),
            PlayedCard(3, Card(Suit.DIAMONDS, Rank.JACK))
        )
        assertEquals(2, CallbreakRules.determineWinningPlay(trick).playerIndex)
    }

    @Test
    fun scoringUsesExactBigDecimalArithmetic() {
        val (madeExact, _) = ScoringEngine.calculateRoundScore(bid = 4, tricksWon = 4)
        assertEquals(BigDecimal("4.0"), madeExact)

        val (madeExtra, _) = ScoringEngine.calculateRoundScore(bid = 4, tricksWon = 7)
        assertEquals(BigDecimal("4.3"), madeExtra)

        val (missed, _) = ScoringEngine.calculateRoundScore(bid = 5, tricksWon = 3)
        assertEquals(BigDecimal("-5.0"), missed)

        // Ensure zero floating-point drift on 0.1 + 0.2
        val (threeExtra, _) = ScoringEngine.calculateRoundScore(bid = 1, tricksWon = 4)
        assertEquals(BigDecimal("1.3"), threeExtra)

        // Blind Bid 2x stakes
        val (blindWin, blindFlag) = ScoringEngine.calculateRoundScore(
            bid = 4, tricksWon = 5, mode = GameMode.BLIND_BID, isBlindBid = true
        )
        assertEquals(BigDecimal("8.2"), blindWin)
        assertTrue(blindFlag)

        val (blindFail, _) = ScoringEngine.calculateRoundScore(
            bid = 3, tricksWon = 2, mode = GameMode.BLIND_BID, isBlindBid = true
        )
        assertEquals(BigDecimal("-6.0"), blindFail)

        // Super 8 exact 8 bonus (+2.0)
        val (super8Exact, superFlag) = ScoringEngine.calculateRoundScore(
            bid = 8, tricksWon = 8, mode = GameMode.SUPER_8
        )
        assertEquals(BigDecimal("10.0"), super8Exact)
        assertTrue(superFlag)
    }

    @Test
    fun fullFiveRoundClassicMatchCompletesWithConsistentScoresAndAiDeterminism() {
        var state = CallbreakEngine.createNewMatch(
            mode = GameMode.OFFLINE_CLASSIC,
            difficulty = AiDifficulty.HARD,
            seed = 777L
        )
        var guard = 0
        while (state.phase !is GamePhase.MatchComplete && guard < 1000) {
            guard++
            state = when (val phase = state.phase) {
                is GamePhase.Bidding -> {
                    val p = state.players[phase.currentPlayerIndex]
                    val bid = CallbreakAI.chooseBid(
                        hand = p.hand,
                        difficulty = p.difficulty,
                        mode = state.mode,
                        rules = state.scoringRules,
                        seed = 100L + guard,
                        personality = p.aiPersonality
                    )
                    CallbreakEngine.submitBid(state, phase.currentPlayerIndex, bid)
                }
                is GamePhase.Playing -> {
                    val p = state.players[phase.currentPlayerIndex]
                    val card = CallbreakAI.chooseCard(
                        CallbreakAI.PublicGameContext(
                            difficulty = if (p.seatIndex == 0) AiDifficulty.HARD else AiDifficulty.EASY,
                            mode = state.mode,
                            rules = state.scoringRules,
                            ownHand = p.hand,
                            ownBid = p.currentBid,
                            ownTricksWon = p.tricksWonThisRound,
                            ownTotalScore = p.totalScore,
                            opponentScores = state.players.filterIndexed { i, _ -> i != p.seatIndex }.map { it.totalScore },
                            currentTrick = state.currentTrick,
                            completedTricksThisRound = state.completedTricksThisRound,
                            tricksRemaining = state.tricksRemaining,
                            randomSeed = 500L + guard,
                            personality = p.aiPersonality
                        )
                    )
                    CallbreakEngine.playCard(state, phase.currentPlayerIndex, card)
                }
                is GamePhase.TrickComplete -> CallbreakEngine.finishTrick(state)
                is GamePhase.RoundComplete -> CallbreakEngine.startNextRound(state)
                else -> state
            }
        }

        assertTrue("Match must finish cleanly", state.phase is GamePhase.MatchComplete)
        val summary = CallbreakEngine.buildMatchSummary(state)!!
        assertEquals(5, summary.rounds.size)
        assertEquals(65, summary.rounds.sumOf { it.tricks.size })
        assertEquals(4, summary.standings.size)
        assertEquals(1, summary.standings.first().rank)
    }

    @Test
    fun deterministicSeedProducesIdenticalShuffleAndAiBid() {
        val handsA = DeckDealer.dealHands(GameMode.OFFLINE_CLASSIC, seed = 2026L)
        val handsB = DeckDealer.dealHands(GameMode.OFFLINE_CLASSIC, seed = 2026L)
        assertEquals(handsA, handsB)

        val bidA = CallbreakAI.chooseBid(handsA[0], AiDifficulty.HARD, GameMode.OFFLINE_CLASSIC, ScoringRules(), seed = 9L)
        val bidB = CallbreakAI.chooseBid(handsB[0], AiDifficulty.HARD, GameMode.OFFLINE_CLASSIC, ScoringRules(), seed = 9L)
        assertEquals(bidA, bidB)

        val handsC = DeckDealer.dealHands(GameMode.OFFLINE_CLASSIC, seed = 2027L)
        assertNotEquals(handsA, handsC)
    }

    @Test
    fun customOfflineTableSupportsCustomStartingSeatNamesAndMixedHumans() {
        val state = CallbreakEngine.createNewMatch(
            mode = GameMode.CUSTOM_OFFLINE,
            difficulty = AiDifficulty.NORMAL,
            humanName = "Sita",
            localPlayerNames = listOf("Sita", "Ram", "Gita", "Hari"),
            aiNames = listOf("BotOne", "BotTwo", "BotThree"),
            humanCount = 2,
            startingPlayerIndex = 2,
            totalRounds = 3,
            seed = 314L
        )
        assertEquals(3, state.totalRounds)
        assertEquals(2, state.players.count { it.isHuman })
        assertEquals(2, state.players.count { !it.isHuman })
        assertEquals("Sita", state.players[0].name)
        assertEquals("Ram", state.players[1].name)
        assertEquals("BotOne", state.players[2].name)
        assertEquals("BotTwo", state.players[3].name)
        assertEquals(2, state.activePlayerIndex)
    }

    @Test
    fun fixedPlayersAndPersonalitiesMatchSpec() {
        val state = CallbreakEngine.createNewMatch(
            mode = GameMode.OFFLINE_CLASSIC,
            difficulty = AiDifficulty.HARD,
            seed = 2026L
        )
        assertEquals("You", state.players[0].name)
        assertTrue(state.players[0].isHuman)
        assertEquals("local_guest", state.players[0].id)

        // Seat 1 = Right (Rahul), Seat 2 = Top (CG), Seat 3 = Left (Jeevan)
        assertEquals("Rahul", state.players[1].name)
        assertEquals(AiPersonality.ADAPTIVE, state.players[1].aiPersonality)
        assertEquals("CG", state.players[2].name)
        assertEquals(AiPersonality.COMPETITIVE, state.players[2].aiPersonality)
        assertEquals("Jeevan", state.players[3].name)
        assertEquals(AiPersonality.BALANCED, state.players[3].aiPersonality)
    }

    @Test
    fun adaptiveBidSuggestionStaysInRangeAndFavorsStrongHand() {
        val strongHand = listOf(
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.SPADES, Rank.KING),
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.SPADES, Rank.JACK),
            Card(Suit.SPADES, Rank.TEN),
            Card(Suit.HEARTS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.ACE),
            Card(Suit.CLUBS, Rank.ACE),
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.THREE),
            Card(Suit.CLUBS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.FIVE),
            Card(Suit.DIAMONDS, Rank.SIX)
        )
        val weakHand = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.HEARTS, Rank.THREE),
            Card(Suit.HEARTS, Rank.FOUR),
            Card(Suit.DIAMONDS, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.DIAMONDS, Rank.SIX),
            Card(Suit.CLUBS, Rank.TWO),
            Card(Suit.CLUBS, Rank.THREE),
            Card(Suit.CLUBS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.FIVE),
            Card(Suit.CLUBS, Rank.SIX),
            Card(Suit.SPADES, Rank.TWO)
        )
        val rules = ScoringRules()
        val strongBid = CallbreakAI.chooseBid(
            strongHand, AiDifficulty.HARD, GameMode.OFFLINE_CLASSIC, rules, personality = AiPersonality.ADAPTIVE
        ).coerceIn(1, 8)
        val weakBid = CallbreakAI.chooseBid(
            weakHand, AiDifficulty.HARD, GameMode.OFFLINE_CLASSIC, rules, personality = AiPersonality.ADAPTIVE
        ).coerceIn(1, 8)

        assertTrue("Strong bid should be in 5..8, got $strongBid", strongBid in 5..8)
        assertTrue("Weak bid should be in 1..2, got $weakBid", weakBid in 1..2)
        assertTrue("Strong hand bid ($strongBid) must exceed weak hand bid ($weakBid)", strongBid > weakBid)
    }
}
