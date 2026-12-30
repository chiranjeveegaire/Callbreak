package com.cg.callbreak.data.repository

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
import com.cg.callbreak.domain.model.PlayerStanding
import com.cg.callbreak.domain.model.RoundPlayerScore
import com.cg.callbreak.domain.model.RoundRecord
import com.cg.callbreak.domain.model.ScoringRules
import com.cg.callbreak.domain.model.Suit
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/**
 * Dependency-free, crash-safe JSON codec using org.json for persisting full GameState
 * (save & resume interrupted matches) and MatchSummary (detailed trick-by-trick card history).
 */
object SavedGameCodec {

    fun encodeGameState(state: GameState): String {
        val root = JSONObject().apply {
            put("matchId", state.matchId)
            put("mode", state.mode.name)
            put("difficulty", state.difficulty.name)
            put("totalRounds", state.totalRounds)
            put("currentRound", state.currentRound)
            put("dealerIndex", state.dealerIndex)
            put("remainingTimeSeconds", state.remainingTimeSeconds ?: JSONObject.NULL)
            put("startedAtMillis", state.startedAtMillis)
            put("lastMessage", state.lastMessage ?: JSONObject.NULL)
            put("rules", encodeRules(state.scoringRules))
            put("phase", encodePhase(state.phase))
            put("players", JSONArray().apply { state.players.forEach { put(encodePlayer(it)) } })
            put("currentTrick", JSONArray().apply { state.currentTrick.forEach { put(encodePlayedCard(it)) } })
            put("completedTricksThisRound", JSONArray().apply {
                state.completedTricksThisRound.forEach { put(encodeTrick(it)) }
            })
            put("roundHistory", JSONArray().apply { state.roundHistory.forEach { put(encodeRound(it)) } })
        }
        return root.toString()
    }

    fun decodeGameState(json: String): GameState? = runCatching {
        val root = JSONObject(json)
        val mode = GameMode.entries.firstOrNull { it.name == root.optString("mode") }
            ?: GameMode.OFFLINE_CLASSIC
        val difficulty = AiDifficulty.entries.firstOrNull { it.name == root.optString("difficulty") }
            ?: AiDifficulty.NORMAL

        GameState(
            matchId = root.getString("matchId"),
            mode = mode,
            difficulty = difficulty,
            scoringRules = decodeRules(root.getJSONObject("rules")),
            totalRounds = root.getInt("totalRounds"),
            currentRound = root.getInt("currentRound"),
            dealerIndex = root.getInt("dealerIndex"),
            players = root.getJSONArray("players").toList { decodePlayer(it) },
            phase = decodePhase(root.getJSONObject("phase")),
            currentTrick = root.getJSONArray("currentTrick").toList { decodePlayedCard(it) },
            completedTricksThisRound = root.getJSONArray("completedTricksThisRound").toList { decodeTrick(it) },
            roundHistory = root.getJSONArray("roundHistory").toList { decodeRound(it) },
            remainingTimeSeconds = if (root.isNull("remainingTimeSeconds")) null else root.getInt("remainingTimeSeconds"),
            startedAtMillis = root.optLong("startedAtMillis", System.currentTimeMillis()),
            lastMessage = if (root.isNull("lastMessage")) null else root.optString("lastMessage")
        )
    }.getOrNull()

    fun encodeMatchSummary(summary: MatchSummary): String {
        return JSONObject().apply {
            put("matchId", summary.matchId)
            put("mode", summary.mode.name)
            put("difficulty", summary.difficulty.name)
            put("completedAtMillis", summary.completedAtMillis)
            put("humanWon", summary.humanWon)
            put("humanRank", summary.humanRank)
            put("humanScore", summary.humanScore.toPlainString())
            put("humanTricks", summary.humanTricks)
            put("humanAverageBid", summary.humanAverageBid.toPlainString())
            put("winnerName", summary.winnerName)
            put("standings", JSONArray().apply { summary.standings.forEach { put(encodeStanding(it)) } })
            put("rounds", JSONArray().apply { summary.rounds.forEach { put(encodeRound(it)) } })
        }.toString()
    }

    fun decodeMatchSummary(json: String): MatchSummary? = runCatching {
        val root = JSONObject(json)
        MatchSummary(
            matchId = root.getString("matchId"),
            mode = GameMode.valueOf(root.getString("mode")),
            difficulty = AiDifficulty.valueOf(root.getString("difficulty")),
            completedAtMillis = root.getLong("completedAtMillis"),
            humanWon = root.getBoolean("humanWon"),
            humanRank = root.getInt("humanRank"),
            humanScore = BigDecimal(root.getString("humanScore")),
            humanTricks = root.getInt("humanTricks"),
            humanAverageBid = BigDecimal(root.getString("humanAverageBid")),
            winnerName = root.getString("winnerName"),
            standings = root.getJSONArray("standings").toList { decodeStanding(it) },
            rounds = root.getJSONArray("rounds").toList { decodeRound(it) }
        )
    }.getOrNull()

    private fun encodeRules(rules: ScoringRules) = JSONObject().apply {
        put("extraTrickValue", rules.extraTrickValue.toPlainString())
        put("tenXBonusEnabled", rules.tenXBonusEnabled)
        put("super8ExactBonus", rules.super8ExactBonus.toPlainString())
        put("blindBidMultiplier", rules.blindBidMultiplier.toPlainString())
        put("mustPlayHigher", rules.mustPlayHigherCardWhenFollowing)
        put("mustPlayTrump", rules.mustPlayTrumpWhenVoid)
        put("minBid", rules.minBid)
        put("maxBid", rules.maxBid)
        put("autoFailOnOverflowCap", rules.autoFailOnOverflowCap)
    }

    private fun decodeRules(obj: JSONObject) = ScoringRules(
        extraTrickValue = BigDecimal(obj.optString("extraTrickValue", "0.1")),
        tenXBonusEnabled = obj.optBoolean("tenXBonusEnabled", true),
        super8ExactBonus = BigDecimal(obj.optString("super8ExactBonus", "2.0")),
        blindBidMultiplier = BigDecimal(obj.optString("blindBidMultiplier", "2")),
        mustPlayHigherCardWhenFollowing = obj.optBoolean("mustPlayHigher", false),
        mustPlayTrumpWhenVoid = obj.optBoolean("mustPlayTrump", false),
        minBid = obj.optInt("minBid", 1),
        maxBid = obj.optInt("maxBid", 8),
        autoFailOnOverflowCap = obj.optBoolean("autoFailOnOverflowCap", false)
    )

    private fun encodePlayer(p: Player) = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("seatIndex", p.seatIndex)
        put("isHuman", p.isHuman)
        put("avatarId", p.avatarId)
        put("difficulty", p.difficulty.name)
        put("aiPersonality", p.aiPersonality?.name ?: JSONObject.NULL)
        put("hand", JSONArray().apply { p.hand.forEach { put(it.id) } })
        put("currentBid", p.currentBid ?: JSONObject.NULL)
        put("isBlindBid", p.isBlindBid)
        put("tricksWonThisRound", p.tricksWonThisRound)
        put("totalScore", p.totalScore.toPlainString())
        put("roundScores", JSONArray().apply { p.roundScores.forEach { put(encodeRoundScore(it)) } })
    }

    private fun decodePlayer(obj: JSONObject): Player {
        val handArr = obj.getJSONArray("hand")
        val hand = List(handArr.length()) { Card.fromId(handArr.getString(it)) }
        val personalityStr = if (obj.isNull("aiPersonality")) null else obj.optString("aiPersonality", "")
        val aiPersonality = AiPersonality.entries.firstOrNull { it.name == personalityStr }
        return Player(
            id = obj.getString("id"),
            name = obj.getString("name"),
            seatIndex = obj.getInt("seatIndex"),
            isHuman = obj.getBoolean("isHuman"),
            avatarId = obj.optString("avatarId", "spade_gold"),
            difficulty = AiDifficulty.entries.firstOrNull { it.name == obj.optString("difficulty") }
                ?: AiDifficulty.NORMAL,
            aiPersonality = aiPersonality,
            hand = hand,
            currentBid = if (obj.isNull("currentBid")) null else obj.getInt("currentBid"),
            isBlindBid = obj.optBoolean("isBlindBid", false),
            tricksWonThisRound = obj.optInt("tricksWonThisRound", 0),
            totalScore = BigDecimal(obj.optString("totalScore", "0")),
            roundScores = obj.getJSONArray("roundScores").toList { decodeRoundScore(it) }
        )
    }

    private fun encodeRoundScore(s: RoundPlayerScore) = JSONObject().apply {
        put("roundNumber", s.roundNumber)
        put("bid", s.bid)
        put("tricksWon", s.tricksWon)
        put("roundScore", s.roundScore.toPlainString())
        put("cumulativeScore", s.cumulativeScore.toPlainString())
        put("isBlindBid", s.isBlindBid)
        put("bonusApplied", s.bonusApplied)
    }

    private fun decodeRoundScore(obj: JSONObject) = RoundPlayerScore(
        roundNumber = obj.getInt("roundNumber"),
        bid = obj.getInt("bid"),
        tricksWon = obj.getInt("tricksWon"),
        roundScore = BigDecimal(obj.getString("roundScore")),
        cumulativeScore = BigDecimal(obj.getString("cumulativeScore")),
        isBlindBid = obj.optBoolean("isBlindBid", false),
        bonusApplied = obj.optBoolean("bonusApplied", false)
    )

    private fun encodePlayedCard(pc: PlayedCard) = JSONObject().apply {
        put("playerIndex", pc.playerIndex)
        put("cardId", pc.card.id)
    }

    private fun decodePlayedCard(obj: JSONObject) = PlayedCard(
        playerIndex = obj.getInt("playerIndex"),
        card = Card.fromId(obj.getString("cardId"))
    )

    private fun encodeTrick(t: CompletedTrick) = JSONObject().apply {
        put("roundNumber", t.roundNumber)
        put("trickNumber", t.trickNumber)
        put("leadPlayerIndex", t.leadPlayerIndex)
        put("leadSuit", t.leadSuit.name)
        put("winnerIndex", t.winnerIndex)
        put("winningCardId", t.winningCard.id)
        put("plays", JSONArray().apply { t.plays.forEach { put(encodePlayedCard(it)) } })
    }

    private fun decodeTrick(obj: JSONObject) = CompletedTrick(
        roundNumber = obj.getInt("roundNumber"),
        trickNumber = obj.getInt("trickNumber"),
        leadPlayerIndex = obj.getInt("leadPlayerIndex"),
        leadSuit = Suit.valueOf(obj.getString("leadSuit")),
        plays = obj.getJSONArray("plays").toList { decodePlayedCard(it) },
        winnerIndex = obj.getInt("winnerIndex"),
        winningCard = Card.fromId(obj.getString("winningCardId"))
    )

    private fun encodeRound(r: RoundRecord) = JSONObject().apply {
        put("roundNumber", r.roundNumber)
        put("dealerIndex", r.dealerIndex)
        put("scores", JSONObject().apply {
            r.playerScores.forEach { (idx, score) -> put(idx.toString(), encodeRoundScore(score)) }
        })
        put("tricks", JSONArray().apply { r.tricks.forEach { put(encodeTrick(it)) } })
    }

    private fun decodeRound(obj: JSONObject): RoundRecord {
        val scoresObj = obj.getJSONObject("scores")
        val scoresMap = buildMap<Int, RoundPlayerScore> {
            scoresObj.keys().forEach { key ->
                put(key.toInt(), decodeRoundScore(scoresObj.getJSONObject(key)))
            }
        }
        return RoundRecord(
            roundNumber = obj.getInt("roundNumber"),
            dealerIndex = obj.getInt("dealerIndex"),
            playerScores = scoresMap,
            tricks = obj.getJSONArray("tricks").toList { decodeTrick(it) }
        )
    }

    private fun encodeStanding(s: PlayerStanding) = JSONObject().apply {
        put("rank", s.rank)
        put("playerIndex", s.playerIndex)
        put("playerId", s.playerId)
        put("name", s.name)
        put("avatarId", s.avatarId)
        put("isHuman", s.isHuman)
        put("totalScore", s.totalScore.toPlainString())
        put("totalTricks", s.totalTricks)
        put("averageBid", s.averageBid.toPlainString())
    }

    private fun decodeStanding(obj: JSONObject) = PlayerStanding(
        rank = obj.getInt("rank"),
        playerIndex = obj.getInt("playerIndex"),
        playerId = obj.getString("playerId"),
        name = obj.getString("name"),
        avatarId = obj.getString("avatarId"),
        isHuman = obj.getBoolean("isHuman"),
        totalScore = BigDecimal(obj.getString("totalScore")),
        totalTricks = obj.getInt("totalTricks"),
        averageBid = BigDecimal(obj.getString("averageBid"))
    )

    private fun encodePhase(phase: GamePhase): JSONObject = when (phase) {
        is GamePhase.Idle -> JSONObject().put("type", "IDLE")
        is GamePhase.Dealing -> JSONObject().put("type", "DEALING")
        is GamePhase.PassPlayHandoff -> JSONObject()
            .put("type", "HANDOFF")
            .put("next", phase.nextPlayerIndex)
            .put("desc", phase.targetPhaseDescription)
            .put("forBidding", phase.forBidding)
        is GamePhase.Bidding -> JSONObject()
            .put("type", "BIDDING")
            .put("player", phase.currentPlayerIndex)
            .put("awaitingBlind", phase.awaitingBlindDecision)
        is GamePhase.Playing -> JSONObject()
            .put("type", "PLAYING")
            .put("player", phase.currentPlayerIndex)
            .put("lead", phase.leadPlayerIndex)
        is GamePhase.TrickComplete -> JSONObject()
            .put("type", "TRICK_COMPLETE")
            .put("trick", encodeTrick(phase.completedTrick))
        is GamePhase.RoundComplete -> JSONObject()
            .put("type", "ROUND_COMPLETE")
            .put("round", encodeRound(phase.roundRecord))
        is GamePhase.MatchComplete -> JSONObject()
            .put("type", "MATCH_COMPLETE")
            .put("reason", phase.reason)
            .put("standings", JSONArray().apply { phase.standings.forEach { put(encodeStanding(it)) } })
    }

    private fun decodePhase(obj: JSONObject): GamePhase = when (obj.getString("type")) {
        "HANDOFF" -> GamePhase.PassPlayHandoff(
            nextPlayerIndex = obj.getInt("next"),
            targetPhaseDescription = obj.optString("desc", "Your turn"),
            forBidding = obj.optBoolean("forBidding", false)
        )
        "BIDDING" -> GamePhase.Bidding(
            currentPlayerIndex = obj.getInt("player"),
            awaitingBlindDecision = obj.optBoolean("awaitingBlind", false)
        )
        "PLAYING" -> GamePhase.Playing(
            currentPlayerIndex = obj.getInt("player"),
            leadPlayerIndex = obj.getInt("lead")
        )
        "TRICK_COMPLETE" -> GamePhase.TrickComplete(decodeTrick(obj.getJSONObject("trick")))
        "ROUND_COMPLETE" -> GamePhase.RoundComplete(decodeRound(obj.getJSONObject("round")))
        "MATCH_COMPLETE" -> GamePhase.MatchComplete(
            standings = obj.getJSONArray("standings").toList { decodeStanding(it) },
            reason = obj.optString("reason", "Complete")
        )
        else -> GamePhase.Idle
    }

    private fun <T> JSONArray.toList(mapper: (JSONObject) -> T): List<T> =
        List(length()) { mapper(getJSONObject(it)) }
}
