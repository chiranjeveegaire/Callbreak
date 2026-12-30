package com.cg.callbreak.domain.model

import java.math.BigDecimal

enum class GameMode(
    val displayName: String,
    val shortLabel: String,
    val defaultRounds: Int,
    val tricksPerRound: Int,
    val isLocalPassAndPlay: Boolean = false,
    val allowBlindBid: Boolean = false,
    val isSuper8: Boolean = false,
    val timeLimitSeconds: Int? = null,
    val isTutorialPractice: Boolean = false
) {
    OFFLINE_CLASSIC(
        displayName = "Offline Classic",
        shortLabel = "Classic",
        defaultRounds = 5,
        tricksPerRound = 13
    ),
    LOCAL_MULTIPLAYER(
        displayName = "Local Pass & Play",
        shortLabel = "Pass & Play",
        defaultRounds = 5,
        tricksPerRound = 13,
        isLocalPassAndPlay = true
    ),
    SUPER_8(
        displayName = "Super 8 Challenge",
        shortLabel = "Super 8",
        defaultRounds = 3,
        tricksPerRound = 8,
        isSuper8 = true
    ),
    BLIND_BID(
        displayName = "Blind Bid Mode",
        shortLabel = "Blind Bid",
        defaultRounds = 5,
        tricksPerRound = 13,
        allowBlindBid = true
    ),
    TIME_RACE(
        displayName = "Time Race",
        shortLabel = "Time Race",
        defaultRounds = 5,
        tricksPerRound = 13,
        timeLimitSeconds = 180
    ),
    CUSTOM_OFFLINE(
        displayName = "Custom Offline Table",
        shortLabel = "Custom",
        defaultRounds = 5,
        tricksPerRound = 13
    ),
    TUTORIAL_PRACTICE(
        displayName = "Tutorial Practice",
        shortLabel = "Practice",
        defaultRounds = 1,
        tricksPerRound = 13,
        isTutorialPractice = true
    )
}

enum class AiPersonality(val displayName: String) {
    COMPETITIVE("Competitive"),
    BALANCED("Balanced"),
    ADAPTIVE("Adaptive")
}

enum class AiDifficulty(
    val displayName: String,
    val subtitle: String
) {
    EASY("Easy", "Relaxed, beginner-friendly opponents"),
    NORMAL("Normal", "Smart trick counting & trump timing"),
    HARD("Hard", "Card tracking, strategic bids & defense")
}

data class ScoringRules(
    val extraTrickValue: BigDecimal = BigDecimal("0.1"),
    val tenXBonusEnabled: Boolean = true,
    val super8ExactBonus: BigDecimal = BigDecimal("2.0"),
    val blindBidMultiplier: BigDecimal = BigDecimal("2"),
    val mustPlayHigherCardWhenFollowing: Boolean = true,
    val mustPlayTrumpWhenVoid: Boolean = true,
    val minBid: Int = 1,
    val maxBid: Int = 8,
    val autoFailOnOverflowCap: Boolean = false,
    val overflowPenaltyThreshold: Int = 10
) {
    fun effectiveMaxBid(mode: GameMode): Int = if (mode.isSuper8) 8 else maxBid.coerceIn(1, 13)
}

enum class SeatPosition(val label: String) {
    BOTTOM("You"),
    RIGHT("East"),
    TOP("North"),
    LEFT("West");

    fun next(): SeatPosition = entries[(ordinal + 1) % 4]

    companion object {
        fun fromIndex(index: Int): SeatPosition = entries[index.mod(4)]
    }
}

data class Player(
    val id: String,
    val name: String,
    val seatIndex: Int,
    val isHuman: Boolean,
    val avatarId: String = "spade_gold",
    val difficulty: AiDifficulty = AiDifficulty.NORMAL,
    val aiPersonality: AiPersonality? = null,
    val hand: List<Card> = emptyList(),
    val currentBid: Int? = null,
    val isBlindBid: Boolean = false,
    val tricksWonThisRound: Int = 0,
    val totalScore: BigDecimal = BigDecimal.ZERO,
    val roundScores: List<RoundPlayerScore> = emptyList()
) {
    val seat: SeatPosition get() = SeatPosition.fromIndex(seatIndex)
    val totalTricksWon: Int get() = roundScores.sumOf { it.tricksWon } + tricksWonThisRound
}

data class RoundPlayerScore(
    val roundNumber: Int,
    val bid: Int,
    val tricksWon: Int,
    val roundScore: BigDecimal,
    val cumulativeScore: BigDecimal,
    val isBlindBid: Boolean = false,
    val bonusApplied: Boolean = false
)

data class PlayedCard(
    val playerIndex: Int,
    val card: Card
)

data class CompletedTrick(
    val roundNumber: Int,
    val trickNumber: Int,
    val leadPlayerIndex: Int,
    val leadSuit: Suit,
    val plays: List<PlayedCard>,
    val winnerIndex: Int,
    val winningCard: Card
)

data class RoundRecord(
    val roundNumber: Int,
    val dealerIndex: Int,
    val playerScores: Map<Int, RoundPlayerScore>,
    val tricks: List<CompletedTrick>
)

sealed class GamePhase {
    data object Idle : GamePhase()
    data object Dealing : GamePhase()
    data class PassPlayHandoff(
        val nextPlayerIndex: Int,
        val targetPhaseDescription: String,
        val forBidding: Boolean
    ) : GamePhase()
    data class Bidding(
        val currentPlayerIndex: Int,
        val awaitingBlindDecision: Boolean = false
    ) : GamePhase()
    data class Playing(
        val currentPlayerIndex: Int,
        val leadPlayerIndex: Int
    ) : GamePhase()
    data class TrickComplete(
        val completedTrick: CompletedTrick
    ) : GamePhase()
    data class RoundComplete(
        val roundRecord: RoundRecord
    ) : GamePhase()
    data class MatchComplete(
        val standings: List<PlayerStanding>,
        val reason: String = "Completed"
    ) : GamePhase()
}

data class PlayerStanding(
    val rank: Int,
    val playerIndex: Int,
    val playerId: String,
    val name: String,
    val avatarId: String,
    val isHuman: Boolean,
    val totalScore: BigDecimal,
    val totalTricks: Int,
    val averageBid: BigDecimal
)

data class GameState(
    val matchId: String,
    val mode: GameMode,
    val difficulty: AiDifficulty,
    val scoringRules: ScoringRules = ScoringRules(),
    val totalRounds: Int = mode.defaultRounds,
    val currentRound: Int = 1,
    val dealerIndex: Int = 0,
    val players: List<Player> = emptyList(),
    val phase: GamePhase = GamePhase.Idle,
    val currentTrick: List<PlayedCard> = emptyList(),
    val completedTricksThisRound: List<CompletedTrick> = emptyList(),
    val roundHistory: List<RoundRecord> = emptyList(),
    val remainingTimeSeconds: Int? = mode.timeLimitSeconds,
    val isPaused: Boolean = false,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val lastMessage: String? = null,
    val seedUsed: Long? = null
) {
    val activePlayerIndex: Int?
        get() = when (val p = phase) {
            is GamePhase.Bidding -> p.currentPlayerIndex
            is GamePhase.Playing -> p.currentPlayerIndex
            is GamePhase.PassPlayHandoff -> p.nextPlayerIndex
            else -> null
        }

    val leadSuit: Suit? get() = currentTrick.firstOrNull()?.card?.suit
    val tricksPerRound: Int get() = mode.tricksPerRound
    val tricksRemaining: Int get() = (tricksPerRound - completedTricksThisRound.size).coerceAtLeast(0)
    val allTricksHistory: List<CompletedTrick>
        get() = roundHistory.flatMap { it.tricks } + completedTricksThisRound
    val canUndo: Boolean
        get() = !mode.isLocalPassAndPlay &&
            mode.timeLimitSeconds == null &&
            (phase is GamePhase.Playing || phase is GamePhase.Bidding)
}

data class MatchSummary(
    val matchId: String,
    val mode: GameMode,
    val difficulty: AiDifficulty,
    val completedAtMillis: Long,
    val humanWon: Boolean,
    val humanRank: Int,
    val humanScore: BigDecimal,
    val humanTricks: Int,
    val humanAverageBid: BigDecimal,
    val winnerName: String,
    val standings: List<PlayerStanding>,
    val rounds: List<RoundRecord>
)
