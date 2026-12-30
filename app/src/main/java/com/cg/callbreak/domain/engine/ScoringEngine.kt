package com.cg.callbreak.domain.engine

import com.cg.callbreak.domain.model.GameMode
import com.cg.callbreak.domain.model.Player
import com.cg.callbreak.domain.model.PlayerStanding
import com.cg.callbreak.domain.model.RoundPlayerScore
import com.cg.callbreak.domain.model.ScoringRules
import java.math.BigDecimal
import java.math.RoundingMode

object ScoringEngine {

    /**
     * Exact decimal Callbreak scoring:
     * - Standard:
     *   - If tricksWon >= bid: score = bid + (extraTricks * extraTrickValue) (default 0.1)
     *   - If tricksWon < bid: score = -bid
     * - Regional option: if [ScoringRules.autoFailOnOverflowCap] is true and extra tricks exceed
     *   the threshold, it counts as a missed call (set to -bid).
     * - Blind Bid mode: if [isBlindBid] is true, successful bid or failure is multiplied by
     *   [ScoringRules.blindBidMultiplier] (default 2x).
     * - Super 8 Challenge: winning exact bid of 8 awards [ScoringRules.super8ExactBonus] bonus.
     */
    fun calculateRoundScore(
        bid: Int,
        tricksWon: Int,
        rules: ScoringRules = ScoringRules(),
        mode: GameMode = GameMode.OFFLINE_CLASSIC,
        isBlindBid: Boolean = false
    ): Pair<BigDecimal, Boolean> {
        val bidDecimal = BigDecimal.valueOf(bid.toLong())
        var bonusApplied = false

        val baseScore: BigDecimal = if (tricksWon >= bid) {
            val extra = tricksWon - bid
            if (rules.autoFailOnOverflowCap && extra >= rules.overflowPenaltyThreshold) {
                bidDecimal.negate()
            } else {
                var positive = bidDecimal.add(
                    rules.extraTrickValue.multiply(BigDecimal.valueOf(extra.toLong()))
                )
                if (mode.isSuper8 && bid == 8 && tricksWon == 8) {
                    positive = positive.add(rules.super8ExactBonus)
                    bonusApplied = true
                } else if (rules.tenXBonusEnabled && bid >= 8 && tricksWon >= bid) {
                    // Track exact achievement flag for high calls
                    bonusApplied = true
                }
                positive
            }
        } else {
            bidDecimal.negate()
        }

        val finalScore = if (isBlindBid && mode.allowBlindBid) {
            bonusApplied = true
            baseScore.multiply(rules.blindBidMultiplier)
        } else {
            baseScore
        }

        return finalScore.setScale(1, RoundingMode.HALF_UP) to bonusApplied
    }

    fun buildRoundPlayerScore(
        roundNumber: Int,
        bid: Int,
        tricksWon: Int,
        previousTotal: BigDecimal,
        rules: ScoringRules,
        mode: GameMode,
        isBlindBid: Boolean
    ): RoundPlayerScore {
        val (roundScore, bonusApplied) = calculateRoundScore(
            bid = bid,
            tricksWon = tricksWon,
            rules = rules,
            mode = mode,
            isBlindBid = isBlindBid
        )
        val cumulative = previousTotal.add(roundScore).setScale(1, RoundingMode.HALF_UP)
        return RoundPlayerScore(
            roundNumber = roundNumber,
            bid = bid,
            tricksWon = tricksWon,
            roundScore = roundScore,
            cumulativeScore = cumulative,
            isBlindBid = isBlindBid,
            bonusApplied = bonusApplied
        )
    }

    fun computeStandings(players: List<Player>): List<PlayerStanding> {
        val sorted = players.sortedWith(
            compareByDescending<Player> { it.totalScore }
                .thenByDescending { it.totalTricksWon }
                .thenBy { it.seatIndex }
        )

        val standings = mutableListOf<PlayerStanding>()
        sorted.forEachIndexed { index, player ->
            val rank = if (index > 0 && sorted[index - 1].totalScore.compareTo(player.totalScore) == 0 &&
                sorted[index - 1].totalTricksWon == player.totalTricksWon
            ) {
                standings.last().rank
            } else {
                index + 1
            }

            val allBids = player.roundScores.map { it.bid } + listOfNotNull(player.currentBid)
            val avgBid = if (allBids.isEmpty()) {
                BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
            } else {
                BigDecimal.valueOf(allBids.sum().toLong())
                    .divide(BigDecimal.valueOf(allBids.size.toLong()), 1, RoundingMode.HALF_UP)
            }

            standings.add(
                PlayerStanding(
                    rank = rank,
                    playerIndex = player.seatIndex,
                    playerId = player.id,
                    name = player.name,
                    avatarId = player.avatarId,
                    isHuman = player.isHuman,
                    totalScore = player.totalScore.setScale(1, RoundingMode.HALF_UP),
                    totalTricks = player.totalTricksWon,
                    averageBid = avgBid
                )
            )
        }
        return standings
    }

    fun formatScore(value: BigDecimal): String =
        value.setScale(1, RoundingMode.HALF_UP).toPlainString()
}
