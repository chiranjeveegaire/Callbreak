package com.cg.callbreak.domain.engine

import com.cg.callbreak.domain.model.AiDifficulty
import com.cg.callbreak.domain.model.AiPersonality
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.CompletedTrick
import com.cg.callbreak.domain.model.GameMode
import com.cg.callbreak.domain.model.GamePhase
import com.cg.callbreak.domain.model.GameState
import com.cg.callbreak.domain.model.MatchSummary
import com.cg.callbreak.domain.model.PlayedCard
import com.cg.callbreak.domain.model.Player
import com.cg.callbreak.domain.model.RoundPlayerScore
import com.cg.callbreak.domain.model.RoundRecord
import com.cg.callbreak.domain.model.ScoringRules
import java.math.BigDecimal
import java.util.UUID

object CallbreakEngine {

    // Fixed seat mapping: 0 = Bottom (Human), 1 = Right (Rahul), 2 = Top (CG), 3 = Left (Jeevan)
    private val defaultAiNames = listOf("Rahul", "CG", "Jeevan")
    private val defaultAiAvatars = listOf("diamond_ace", "crown", "club_master")
    private val defaultAiPersonalities = listOf(
        AiPersonality.ADAPTIVE,     // Seat 1 (Right): Rahul
        AiPersonality.COMPETITIVE,  // Seat 2 (Top): CG
        AiPersonality.BALANCED      // Seat 3 (Left): Jeevan
    )

    fun createNewMatch(
        mode: GameMode,
        difficulty: AiDifficulty,
        humanName: String = "You",
        humanAvatarId: String = "spade_gold",
        localPlayerNames: List<String> = emptyList(),
        aiNames: List<String> = emptyList(),
        humanCount: Int = if (mode.isLocalPassAndPlay) 4 else 1,
        startingPlayerIndex: Int = 0,
        totalRounds: Int = mode.defaultRounds,
        scoringRules: ScoringRules = ScoringRules(),
        seed: Long? = null,
        matchId: String = UUID.randomUUID().toString()
    ): GameState {
        val clampedHumans = humanCount.coerceIn(1, 4)
        val players = if (mode.isLocalPassAndPlay || clampedHumans > 1) {
            List(4) { idx ->
                val isHumanSeat = idx < clampedHumans
                val pName = if (isHumanSeat) {
                    localPlayerNames.getOrNull(idx)?.takeIf { it.isNotBlank() }
                        ?: if (idx == 0) humanName else "Player ${idx + 1}"
                } else {
                    aiNames.getOrNull(idx - clampedHumans)?.takeIf { it.isNotBlank() }
                        ?: defaultAiNames[(idx - 1).mod(defaultAiNames.size)]
                }
                Player(
                    id = if (isHumanSeat) "local_p${idx + 1}" else "ai_$idx",
                    name = pName,
                    seatIndex = idx,
                    isHuman = isHumanSeat,
                    avatarId = if (idx == 0) humanAvatarId else defaultAiAvatars[(idx - 1).mod(defaultAiAvatars.size)],
                    difficulty = difficulty,
                    aiPersonality = if (isHumanSeat) null else defaultAiPersonalities[(idx - 1).mod(defaultAiPersonalities.size)]
                )
            }
        } else {
            listOf(
                Player(
                    id = "local_guest",
                    name = humanName.ifBlank { "You" },
                    seatIndex = 0,
                    isHuman = true,
                    avatarId = humanAvatarId,
                    difficulty = difficulty,
                    aiPersonality = null
                ),
                Player(
                    id = "ai_rahul",
                    name = aiNames.getOrNull(0)?.takeIf { it.isNotBlank() } ?: defaultAiNames[0],
                    seatIndex = 1,
                    isHuman = false,
                    avatarId = defaultAiAvatars[0],
                    difficulty = difficulty,
                    aiPersonality = AiPersonality.ADAPTIVE
                ),
                Player(
                    id = "ai_cg",
                    name = aiNames.getOrNull(1)?.takeIf { it.isNotBlank() } ?: defaultAiNames[1],
                    seatIndex = 2,
                    isHuman = false,
                    avatarId = defaultAiAvatars[1],
                    difficulty = difficulty,
                    aiPersonality = AiPersonality.COMPETITIVE
                ),
                Player(
                    id = "ai_jeevan",
                    name = aiNames.getOrNull(2)?.takeIf { it.isNotBlank() } ?: defaultAiNames[2],
                    seatIndex = 3,
                    isHuman = false,
                    avatarId = defaultAiAvatars[2],
                    difficulty = difficulty,
                    aiPersonality = AiPersonality.BALANCED
                )
            )
        }

        val effectiveDealer = (startingPlayerIndex - 1).mod(4)
        val initialState = GameState(
            matchId = matchId,
            mode = mode,
            difficulty = difficulty,
            scoringRules = scoringRules,
            totalRounds = totalRounds.coerceIn(1, 10),
            currentRound = 1,
            dealerIndex = effectiveDealer,
            players = players,
            phase = GamePhase.Idle,
            remainingTimeSeconds = mode.timeLimitSeconds,
            seedUsed = seed
        )
        return dealRound(initialState, roundNumber = 1, dealerIndex = effectiveDealer, seed = seed)
    }

    fun dealRound(
        state: GameState,
        roundNumber: Int = state.currentRound,
        dealerIndex: Int = state.dealerIndex,
        seed: Long? = state.seedUsed?.let { it + (roundNumber * 9973L) }
    ): GameState {
        val hands = DeckDealer.dealHands(state.mode, seed)
        val firstBidder = (dealerIndex + 1) % 4

        val dealtPlayers = state.players.mapIndexed { idx, player ->
            player.copy(
                hand = hands[idx],
                currentBid = null,
                isBlindBid = false,
                tricksWonThisRound = 0
            )
        }

        val nextPhase = if (state.mode.isLocalPassAndPlay) {
            GamePhase.PassPlayHandoff(
                nextPlayerIndex = firstBidder,
                targetPhaseDescription = "Place your bid",
                forBidding = true
            )
        } else {
            GamePhase.Bidding(
                currentPlayerIndex = firstBidder,
                awaitingBlindDecision = state.mode.allowBlindBid && dealtPlayers[firstBidder].isHuman
            )
        }

        return state.copy(
            currentRound = roundNumber,
            dealerIndex = dealerIndex,
            players = dealtPlayers,
            currentTrick = emptyList(),
            completedTricksThisRound = emptyList(),
            phase = nextPhase,
            lastMessage = "Round $roundNumber dealt"
        )
    }

    fun revealPassPlayTurn(state: GameState): GameState {
        val handoff = state.phase as? GamePhase.PassPlayHandoff ?: return state
        return if (handoff.forBidding) {
            state.copy(
                phase = GamePhase.Bidding(
                    currentPlayerIndex = handoff.nextPlayerIndex,
                    awaitingBlindDecision = state.mode.allowBlindBid
                )
            )
        } else {
            val leadPlayer = state.currentTrick.firstOrNull()?.playerIndex ?: handoff.nextPlayerIndex
            state.copy(
                phase = GamePhase.Playing(
                    currentPlayerIndex = handoff.nextPlayerIndex,
                    leadPlayerIndex = leadPlayer
                )
            )
        }
    }

    fun submitBid(
        state: GameState,
        playerIndex: Int,
        bid: Int,
        isBlindBid: Boolean = false
    ): GameState {
        val bidding = state.phase as? GamePhase.Bidding
            ?: throw IllegalStateException("Cannot submit bid during phase ${state.phase}")
        require(bidding.currentPlayerIndex == playerIndex) {
            "It is player ${bidding.currentPlayerIndex}'s turn to bid, not $playerIndex"
        }

        val effectiveBlind = isBlindBid && state.mode.allowBlindBid
        val maxBid = state.scoringRules.effectiveMaxBid(state.mode)
        require(CallbreakRules.validateBid(bid, maxBid = maxBid, minBid = state.scoringRules.minBid)) {
            "Bid $bid must be between ${state.scoringRules.minBid} and $maxBid"
        }

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == playerIndex) p.copy(currentBid = bid, isBlindBid = effectiveBlind) else p
        }

        val allBid = updatedPlayers.all { it.currentBid != null }
        val nextIndex = (playerIndex + 1) % 4

        val nextPhase = if (allBid) {
            val firstLeader = (state.dealerIndex + 1) % 4
            if (state.mode.isLocalPassAndPlay) {
                GamePhase.PassPlayHandoff(
                    nextPlayerIndex = firstLeader,
                    targetPhaseDescription = "Lead the first trick",
                    forBidding = false
                )
            } else {
                GamePhase.Playing(
                    currentPlayerIndex = firstLeader,
                    leadPlayerIndex = firstLeader
                )
            }
        } else {
            if (state.mode.isLocalPassAndPlay) {
                GamePhase.PassPlayHandoff(
                    nextPlayerIndex = nextIndex,
                    targetPhaseDescription = "Place your bid",
                    forBidding = true
                )
            } else {
                GamePhase.Bidding(
                    currentPlayerIndex = nextIndex,
                    awaitingBlindDecision = state.mode.allowBlindBid && updatedPlayers[nextIndex].isHuman
                )
            }
        }

        val bidderName = updatedPlayers[playerIndex].name
        val bidTag = if (effectiveBlind) "BLIND $bid" else "$bid"
        return state.copy(
            players = updatedPlayers,
            phase = nextPhase,
            lastMessage = "$bidderName bid $bidTag"
        )
    }

    fun getLegalCardsForActivePlayer(state: GameState): List<Card> {
        val playing = state.phase as? GamePhase.Playing ?: return emptyList()
        val hand = state.players[playing.currentPlayerIndex].hand
        return CallbreakRules.getLegalCards(hand, state.currentTrick, state.scoringRules)
    }

    fun playCard(
        state: GameState,
        playerIndex: Int,
        card: Card
    ): GameState {
        val playing = state.phase as? GamePhase.Playing
            ?: throw IllegalStateException("Cannot play card during phase ${state.phase}")
        require(playing.currentPlayerIndex == playerIndex) {
            "It is player ${playing.currentPlayerIndex}'s turn, not $playerIndex"
        }

        val player = state.players[playerIndex]
        require(CallbreakRules.isMoveLegal(card, player.hand, state.currentTrick, state.scoringRules)) {
            "Illegal move: ${card.shortLabel} by ${player.name}"
        }

        val updatedHand = player.hand.filterNot { it == card }
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == playerIndex) p.copy(hand = updatedHand) else p
        }
        val updatedTrick = state.currentTrick + PlayedCard(playerIndex, card)

        if (updatedTrick.size == 4) {
            val winnerPlay = CallbreakRules.determineWinningPlay(updatedTrick)
            val completedTrick = CompletedTrick(
                roundNumber = state.currentRound,
                trickNumber = state.completedTricksThisRound.size + 1,
                leadPlayerIndex = playing.leadPlayerIndex,
                leadSuit = updatedTrick.first().card.suit,
                plays = updatedTrick,
                winnerIndex = winnerPlay.playerIndex,
                winningCard = winnerPlay.card
            )
            val scoredPlayers = updatedPlayers.mapIndexed { idx, p ->
                if (idx == winnerPlay.playerIndex) p.copy(tricksWonThisRound = p.tricksWonThisRound + 1)
                else p
            }
            val winnerName = scoredPlayers[winnerPlay.playerIndex].name
            return state.copy(
                players = scoredPlayers,
                currentTrick = updatedTrick,
                phase = GamePhase.TrickComplete(completedTrick),
                lastMessage = "$winnerName wins trick with ${winnerPlay.card.shortLabel}"
            )
        } else {
            val nextPlayer = (playerIndex + 1) % 4
            val nextPhase = if (state.mode.isLocalPassAndPlay) {
                GamePhase.PassPlayHandoff(
                    nextPlayerIndex = nextPlayer,
                    targetPhaseDescription = "Play your card",
                    forBidding = false
                )
            } else {
                GamePhase.Playing(
                    currentPlayerIndex = nextPlayer,
                    leadPlayerIndex = playing.leadPlayerIndex
                )
            }
            return state.copy(
                players = updatedPlayers,
                currentTrick = updatedTrick,
                phase = nextPhase,
                lastMessage = "${player.name} played ${card.shortLabel}"
            )
        }
    }

    fun finishTrick(state: GameState): GameState {
        val trickComplete = state.phase as? GamePhase.TrickComplete ?: return state
        val completed = trickComplete.completedTrick
        val allTricksThisRound = state.completedTricksThisRound + completed

        if (allTricksThisRound.size >= state.tricksPerRound) {
            return finalizeRound(state.copy(completedTricksThisRound = allTricksThisRound, currentTrick = emptyList()))
        }

        val nextLeader = completed.winnerIndex
        val nextPhase = if (state.mode.isLocalPassAndPlay) {
            GamePhase.PassPlayHandoff(
                nextPlayerIndex = nextLeader,
                targetPhaseDescription = "You won the trick! Lead next",
                forBidding = false
            )
        } else {
            GamePhase.Playing(
                currentPlayerIndex = nextLeader,
                leadPlayerIndex = nextLeader
            )
        }

        return state.copy(
            currentTrick = emptyList(),
            completedTricksThisRound = allTricksThisRound,
            phase = nextPhase
        )
    }

    private fun finalizeRound(state: GameState): GameState {
        val roundScores = mutableMapOf<Int, RoundPlayerScore>()
        val updatedPlayers = state.players.map { player ->
            val bid = player.currentBid ?: 1
            val scoreEntry = ScoringEngine.buildRoundPlayerScore(
                roundNumber = state.currentRound,
                bid = bid,
                tricksWon = player.tricksWonThisRound,
                previousTotal = player.totalScore,
                rules = state.scoringRules,
                mode = state.mode,
                isBlindBid = player.isBlindBid
            )
            roundScores[player.seatIndex] = scoreEntry
            player.copy(
                totalScore = scoreEntry.cumulativeScore,
                roundScores = player.roundScores + scoreEntry
            )
        }

        val record = RoundRecord(
            roundNumber = state.currentRound,
            dealerIndex = state.dealerIndex,
            playerScores = roundScores,
            tricks = state.completedTricksThisRound
        )

        val updatedHistory = state.roundHistory + record
        val matchDone = state.currentRound >= state.totalRounds ||
            (state.remainingTimeSeconds != null && state.remainingTimeSeconds <= 0)

        val nextPhase = if (matchDone) {
            GamePhase.MatchComplete(
                standings = ScoringEngine.computeStandings(updatedPlayers),
                reason = if (state.remainingTimeSeconds == 0) "Time's Up!" else "Match Complete"
            )
        } else {
            GamePhase.RoundComplete(record)
        }

        return state.copy(
            players = updatedPlayers,
            currentTrick = emptyList(),
            roundHistory = updatedHistory,
            phase = nextPhase,
            lastMessage = "Round ${state.currentRound} complete"
        )
    }

    fun startNextRound(state: GameState): GameState {
        if (state.phase !is GamePhase.RoundComplete) return state
        val nextRoundNum = state.currentRound + 1
        if (nextRoundNum > state.totalRounds) {
            return state.copy(
                phase = GamePhase.MatchComplete(
                    standings = ScoringEngine.computeStandings(state.players),
                    reason = "Match Complete"
                )
            )
        }
        val nextDealer = (state.dealerIndex + 1) % 4
        return dealRound(state, roundNumber = nextRoundNum, dealerIndex = nextDealer)
    }

    fun endMatchOnTimeout(state: GameState): GameState {
        if (state.phase is GamePhase.MatchComplete) return state
        // Score any partial round progress so standings reflect tricks won so far
        val updatedPlayers = state.players.map { player ->
            val currentRoundPoints = if (player.currentBid != null && state.completedTricksThisRound.isNotEmpty()) {
                BigDecimal.valueOf(player.tricksWonThisRound.toLong()).multiply(BigDecimal("0.5"))
            } else {
                BigDecimal.ZERO
            }
            player.copy(totalScore = player.totalScore.add(currentRoundPoints))
        }
        return state.copy(
            remainingTimeSeconds = 0,
            phase = GamePhase.MatchComplete(
                standings = ScoringEngine.computeStandings(updatedPlayers),
                reason = "Time Race Finished!"
            ),
            lastMessage = "Time's up!"
        )
    }

    fun buildMatchSummary(state: GameState): MatchSummary? {
        val complete = state.phase as? GamePhase.MatchComplete ?: return null
        val human = complete.standings.firstOrNull { it.isHuman } ?: complete.standings.first()
        val winner = complete.standings.first()
        return MatchSummary(
            matchId = state.matchId,
            mode = state.mode,
            difficulty = state.difficulty,
            completedAtMillis = System.currentTimeMillis(),
            humanWon = human.rank == 1,
            humanRank = human.rank,
            humanScore = human.totalScore,
            humanTricks = human.totalTricks,
            humanAverageBid = human.averageBid,
            winnerName = winner.name,
            standings = complete.standings,
            rounds = state.roundHistory
        )
    }
}
