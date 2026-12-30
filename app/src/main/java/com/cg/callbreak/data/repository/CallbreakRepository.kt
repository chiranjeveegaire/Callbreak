package com.cg.callbreak.data.repository

import androidx.room.withTransaction
import com.cg.callbreak.data.local.db.CallbreakDatabase
import com.cg.callbreak.data.local.db.GameSettingsEntity
import com.cg.callbreak.data.local.db.MatchHistoryEntity
import com.cg.callbreak.data.local.db.MatchScoreEntity
import com.cg.callbreak.data.local.db.PlayedCardRecordEntity
import com.cg.callbreak.data.local.db.PlayerCustomizationEntity
import com.cg.callbreak.data.local.db.PlayerProfileEntity
import com.cg.callbreak.data.local.db.PlayerStatsEntity
import com.cg.callbreak.data.local.db.RoundRecordEntity
import com.cg.callbreak.data.local.db.SavedGameEntity
import com.cg.callbreak.data.local.db.TrickRecordEntity
import com.cg.callbreak.data.local.preferences.SettingsDataStore
import com.cg.callbreak.domain.engine.ScoringEngine
import com.cg.callbreak.domain.model.AchievementItem
import com.cg.callbreak.domain.model.GameMode
import com.cg.callbreak.domain.model.GameState
import com.cg.callbreak.domain.model.LeaderboardEntry
import com.cg.callbreak.domain.model.MatchSummary
import com.cg.callbreak.domain.model.PlayerProfile
import com.cg.callbreak.domain.model.PlayerStats
import com.cg.callbreak.domain.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode

data class SavedGameMeta(
    val mode: GameMode,
    val currentRound: Int,
    val totalRounds: Int,
    val updatedAtMillis: Long
)

class CallbreakRepository(
    private val database: CallbreakDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    val settingsFlow: Flow<UserSettings> = settingsDataStore.settingsFlow

    val profileFlow: Flow<PlayerProfile> = database.profileDao().observeProfile().map { entity ->
        entity?.let {
            PlayerProfile(
                id = it.id,
                username = it.username,
                avatarId = it.avatarId,
                photoPath = it.photoPath,
                isGuest = it.isGuest,
                xp = it.xp,
                onboardingCompleted = it.onboardingCompleted
            )
        } ?: PlayerProfile()
    }

    val statsFlow: Flow<PlayerStats> = database.statsDao().observeStats().map { entity ->
        entity?.let {
            PlayerStats(
                gamesPlayed = it.gamesPlayed,
                gamesWon = it.gamesWon,
                totalTricks = it.totalTricks,
                totalTricksPlayed = it.totalTricksPlayed,
                totalBidsCount = it.totalBidsCount,
                totalBidsSum = it.totalBidsSum,
                totalScoreSum = it.totalScoreSum,
                bestMatchScore = it.bestMatchScore,
                currentWinStreak = it.currentWinStreak,
                bestWinStreak = it.bestWinStreak,
                blindBidsWon = it.blindBidsWon,
                super8Wins = it.super8Wins,
                timeRaceWins = it.timeRaceWins,
                successfulBids = it.successfulBids
            )
        } ?: PlayerStats()
    }

    val achievementsFlow: Flow<List<AchievementItem>> = statsFlow.map { s ->
        listOf(
            AchievementItem("first_match", "First Deal", "Complete your first offline Callbreak match", s.gamesPlayed >= 1),
            AchievementItem("first_win", "Table Champion", "Win your first Callbreak match", s.gamesWon >= 1),
            AchievementItem("veteran", "Club Regular", "Complete 5 offline matches", s.gamesPlayed >= 5),
            AchievementItem("streak_3", "Hot Streak", "Win 3 matches in a row", s.bestWinStreak >= 3),
            AchievementItem("super8", "Super 8 Ace", "Win a Super 8 Challenge match", s.super8Wins >= 1),
            AchievementItem("blind", "Fearless Caller", "Successfully complete a Blind Bid", s.blindBidsWon >= 1),
            AchievementItem("timerace", "Speed Strategist", "Win a 3-minute Time Race match", s.timeRaceWins >= 1),
            AchievementItem("trick_50", "Trick Collector", "Win 50 total tricks across matches", s.totalTricks >= 50)
        )
    }

    val matchHistoryFlow: Flow<List<MatchSummary>> = database.matchHistoryDao().observeMatches().map { list ->
        list.mapNotNull { SavedGameCodec.decodeMatchSummary(it.summaryJson) }
    }

    val savedGameMetaFlow: Flow<SavedGameMeta?> = database.savedGameDao().observeSavedGame().map { entity ->
        entity?.let {
            val mode = GameMode.entries.firstOrNull { m -> m.name == it.modeName } ?: GameMode.OFFLINE_CLASSIC
            SavedGameMeta(
                mode = mode,
                currentRound = it.currentRound,
                totalRounds = it.totalRounds,
                updatedAtMillis = it.updatedAtMillis
            )
        }
    }

    val localLeaderboardFlow: Flow<List<LeaderboardEntry>> =
        matchHistoryFlow.map { matches -> buildLocalLeaderboard(matches) }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val next = settingsDataStore.update(transform)
        // Mirror customization & settings locally in Room tables for relational completeness
        database.customizationDao().upsertCustomization(
            PlayerCustomizationEntity(
                deckStyleId = next.cardDeckStyle.id,
                cardBackId = next.cardBackStyle.id,
                tableThemeId = next.tableThemeStyle.id,
                cardSizeId = next.cardSize.id
            )
        )
        database.customizationDao().upsertSettingsCache(
            GameSettingsEntity(
                animationSpeedId = next.animationSpeed.id,
                languageCode = next.language.code,
                defaultDifficulty = next.defaultDifficulty.name,
                soundEnabled = next.soundEnabled,
                musicEnabled = next.musicEnabled,
                vibrationEnabled = next.vibrationEnabled
            )
        )
    }

    suspend fun saveProfile(profile: PlayerProfile) {
        database.profileDao().upsertProfile(
            PlayerProfileEntity(
                id = "local_guest",
                username = profile.username.trim().ifBlank { "You" }.take(20),
                avatarId = profile.avatarId,
                isGuest = profile.isGuest,
                xp = profile.xp,
                onboardingCompleted = profile.onboardingCompleted,
                photoPath = profile.photoPath
            )
        )
    }

    suspend fun saveUserName(name: String) {
        database.withTransaction {
            val current = database.profileDao().getProfile()
            val cleaned = name.trim().ifBlank { "You" }.take(20)
            database.profileDao().upsertProfile(
                PlayerProfileEntity(
                    id = "local_guest",
                    username = cleaned,
                    avatarId = current?.avatarId ?: PlayerProfile().avatarId,
                    isGuest = true,
                    xp = current?.xp ?: 0,
                    onboardingCompleted = current?.onboardingCompleted ?: false,
                    photoPath = current?.photoPath
                )
            )
        }
    }

    suspend fun saveUserPhoto(photoPath: String?) {
        database.withTransaction {
            val current = database.profileDao().getProfile()
            database.profileDao().upsertProfile(
                PlayerProfileEntity(
                    id = "local_guest",
                    username = current?.username ?: "You",
                    avatarId = current?.avatarId ?: PlayerProfile().avatarId,
                    isGuest = true,
                    xp = current?.xp ?: 0,
                    onboardingCompleted = current?.onboardingCompleted ?: false,
                    photoPath = photoPath
                )
            )
        }
    }

    suspend fun clearUserPhoto() {
        saveUserPhoto(null)
    }

    suspend fun saveActiveGame(state: GameState) = withContext(Dispatchers.IO) {
        val json = SavedGameCodec.encodeGameState(state)
        database.withTransaction {
            database.savedGameDao().saveGame(
                SavedGameEntity(
                    modeName = state.mode.name,
                    difficultyName = state.difficulty.name,
                    currentRound = state.currentRound,
                    totalRounds = state.totalRounds,
                    updatedAtMillis = System.currentTimeMillis(),
                    stateJson = json
                )
            )
        }
    }

    suspend fun loadActiveGame(): GameState? = withContext(Dispatchers.IO) {
        val saved = database.savedGameDao().getSavedGame() ?: return@withContext null
        SavedGameCodec.decodeGameState(saved.stateJson)
    }

    suspend fun clearActiveGame() = withContext(Dispatchers.IO) {
        database.savedGameDao().clearSavedGame()
    }

    suspend fun recordCompletedMatch(summary: MatchSummary) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val currentStats = database.statsDao().getStats()
            val currentProfile = database.profileDao().getProfile()
            val historyDao = database.matchHistoryDao()
            historyDao.insertMatch(
                MatchHistoryEntity(
                    matchId = summary.matchId,
                    modeName = summary.mode.name,
                    difficultyName = summary.difficulty.name,
                    completedAtMillis = summary.completedAtMillis,
                    humanWon = summary.humanWon,
                    humanRank = summary.humanRank,
                    humanScore = ScoringEngine.formatScore(summary.humanScore),
                    humanTricks = summary.humanTricks,
                    humanAverageBid = ScoringEngine.formatScore(summary.humanAverageBid),
                    winnerName = summary.winnerName,
                    summaryJson = SavedGameCodec.encodeMatchSummary(summary)
                )
            )

            // Normalized child rows for MatchScore, Round, Trick, and PlayedCard
            historyDao.insertMatchScores(
                summary.standings.map { st ->
                    MatchScoreEntity(
                        matchId = summary.matchId,
                        playerIndex = st.playerIndex,
                        playerName = st.name,
                        isHuman = st.isHuman,
                        finalRank = st.rank,
                        totalScore = ScoringEngine.formatScore(st.totalScore),
                        totalTricks = st.totalTricks,
                        averageBid = ScoringEngine.formatScore(st.averageBid)
                    )
                }
            )
            for (round in summary.rounds) {
                historyDao.insertRound(
                    RoundRecordEntity(
                        matchId = summary.matchId,
                        roundNumber = round.roundNumber,
                        dealerIndex = round.dealerIndex
                    )
                )
                for (trick in round.tricks) {
                    val trickRowId = historyDao.insertTrick(
                        TrickRecordEntity(
                            matchId = summary.matchId,
                            roundNumber = trick.roundNumber,
                            trickNumber = trick.trickNumber,
                            leadSuit = trick.leadSuit.name,
                            leadPlayerIndex = trick.leadPlayerIndex,
                            winnerIndex = trick.winnerIndex,
                            winningCardId = trick.winningCard.id
                        )
                    )
                    historyDao.insertPlayedCards(
                        trick.plays.mapIndexed { order, play ->
                            PlayedCardRecordEntity(
                                trickRowId = trickRowId,
                                playerIndex = play.playerIndex,
                                cardId = play.card.id,
                                playOrder = order
                            )
                        }
                    )
                }
            }

            if (!summary.mode.isTutorialPractice) {
                val humanRounds = summary.rounds.mapNotNull { it.playerScores[0] }
                val newBidsCount = humanRounds.size
                val newBidsSum = humanRounds.sumOf { it.bid }
                val newSuccessfulBids = humanRounds.count { it.tricksWon >= it.bid }
                val tricksPlayedThisMatch = summary.rounds.sumOf { it.tricks.size }
                val blindWinsThisMatch = humanRounds.count { it.isBlindBid && it.tricksWon >= it.bid }

                val prevBest = runCatching { BigDecimal(currentStats?.bestMatchScore ?: "0.0") }.getOrDefault(BigDecimal.ZERO)
                val newBest = if (summary.humanScore > prevBest) summary.humanScore else prevBest
                val prevScoreSum = runCatching { BigDecimal(currentStats?.totalScoreSum ?: "0.0") }.getOrDefault(BigDecimal.ZERO)
                val newScoreSum = prevScoreSum.add(summary.humanScore)

                val prevStreak = currentStats?.currentWinStreak ?: 0
                val nextStreak = if (summary.humanWon) prevStreak + 1 else 0
                val nextBestStreak = maxOf(currentStats?.bestWinStreak ?: 0, nextStreak)

                database.statsDao().upsertStats(
                    PlayerStatsEntity(
                        id = "local_guest",
                        gamesPlayed = (currentStats?.gamesPlayed ?: 0) + 1,
                        gamesWon = (currentStats?.gamesWon ?: 0) + if (summary.humanWon) 1 else 0,
                        totalTricks = (currentStats?.totalTricks ?: 0) + summary.humanTricks,
                        totalBidsCount = (currentStats?.totalBidsCount ?: 0) + newBidsCount,
                        totalBidsSum = (currentStats?.totalBidsSum ?: 0) + newBidsSum,
                        totalScoreSum = ScoringEngine.formatScore(newScoreSum),
                        bestMatchScore = ScoringEngine.formatScore(newBest),
                        currentWinStreak = nextStreak,
                        bestWinStreak = nextBestStreak,
                        blindBidsWon = (currentStats?.blindBidsWon ?: 0) + blindWinsThisMatch,
                        super8Wins = (currentStats?.super8Wins ?: 0) + if (summary.mode.isSuper8 && summary.humanWon) 1 else 0,
                        timeRaceWins = (currentStats?.timeRaceWins ?: 0) + if (summary.mode == GameMode.TIME_RACE && summary.humanWon) 1 else 0,
                        successfulBids = (currentStats?.successfulBids ?: 0) + newSuccessfulBids,
                        totalTricksPlayed = (currentStats?.totalTricksPlayed ?: 0) + tricksPlayedThisMatch
                    )
                )

                val xpGain = (if (summary.humanWon) 120 else 45) + (summary.humanTricks * 2)
                database.profileDao().upsertProfile(
                    PlayerProfileEntity(
                        id = "local_guest",
                        username = currentProfile?.username ?: "You",
                        avatarId = currentProfile?.avatarId ?: PlayerProfile().avatarId,
                        isGuest = true,
                        xp = (currentProfile?.xp ?: 0) + xpGain,
                        onboardingCompleted = currentProfile?.onboardingCompleted ?: false,
                        photoPath = currentProfile?.photoPath
                    )
                )
            }

            database.savedGameDao().clearSavedGame()
        }
    }

    suspend fun getMatchSummary(matchId: String): MatchSummary? {
        val entity = database.matchHistoryDao().getMatch(matchId) ?: return null
        return SavedGameCodec.decodeMatchSummary(entity.summaryJson)
    }

    suspend fun resetAllData() {
        database.withTransaction {
            database.savedGameDao().clearSavedGame()
            database.matchHistoryDao().clear()
            database.statsDao().clear()
            database.profileDao().clear()
            database.customizationDao().clearCustomization()
            database.customizationDao().clearSettingsCache()
        }
        settingsDataStore.resetAll()
    }

    private fun buildLocalLeaderboard(matches: List<MatchSummary>): List<LeaderboardEntry> {
        val accumulator = mutableMapOf<String, MutableLeaderboardRow>()
        for (match in matches.filterNot { it.mode.isTutorialPractice }) {
            for (standing in match.standings) {
                val key = if (standing.isHuman) "human_${standing.name}" else "ai_${standing.name}"
                val row = accumulator.getOrPut(key) {
                    MutableLeaderboardRow(
                        id = key,
                        name = standing.name,
                        avatarId = standing.avatarId,
                        isCurrentUser = standing.isHuman && standing.playerIndex == 0
                    )
                }
                row.gamesPlayed += 1
                if (standing.rank == 1) row.wins += 1
                row.totalPoints = row.totalPoints.add(standing.totalScore)
                if (standing.totalScore > row.bestScore) row.bestScore = standing.totalScore
            }
        }

        val sorted = accumulator.values.sortedWith(
            compareByDescending<MutableLeaderboardRow> { it.wins }
                .thenByDescending { it.totalPoints }
        )

        return sorted.mapIndexed { idx, row ->
            val avg = if (row.gamesPlayed == 0) BigDecimal.ZERO
            else row.totalPoints.divide(BigDecimal.valueOf(row.gamesPlayed.toLong()), 1, RoundingMode.HALF_UP)

            LeaderboardEntry(
                id = row.id,
                rank = idx + 1,
                name = row.name,
                avatarId = row.avatarId,
                level = ((row.wins * 120 + row.gamesPlayed * 45) / 250) + 1,
                wins = row.wins,
                gamesPlayed = row.gamesPlayed,
                totalPoints = ScoringEngine.formatScore(row.totalPoints),
                bestScore = ScoringEngine.formatScore(row.bestScore),
                averageScore = ScoringEngine.formatScore(avg),
                isCurrentUser = row.isCurrentUser
            )
        }
    }

    private data class MutableLeaderboardRow(
        val id: String,
        val name: String,
        val avatarId: String,
        val isCurrentUser: Boolean,
        var gamesPlayed: Int = 0,
        var wins: Int = 0,
        var totalPoints: BigDecimal = BigDecimal.ZERO,
        var bestScore: BigDecimal = BigDecimal("-999.0")
    )
}
