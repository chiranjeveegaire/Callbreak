package com.cg.callbreak.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM player_profile WHERE id = 'local_guest' LIMIT 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 'local_guest' LIMIT 1")
    suspend fun getProfile(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("DELETE FROM player_profile")
    suspend fun clear()
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM player_stats WHERE id = 'local_guest' LIMIT 1")
    fun observeStats(): Flow<PlayerStatsEntity?>

    @Query("SELECT * FROM player_stats WHERE id = 'local_guest' LIMIT 1")
    suspend fun getStats(): PlayerStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(stats: PlayerStatsEntity)

    @Query("DELETE FROM player_stats")
    suspend fun clear()
}

@Dao
interface MatchHistoryDao {
    @Query("SELECT * FROM match_history ORDER BY completedAtMillis DESC")
    fun observeMatches(): Flow<List<MatchHistoryEntity>>

    @Query("SELECT * FROM match_history WHERE matchId = :matchId LIMIT 1")
    suspend fun getMatch(matchId: String): MatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(entity: MatchHistoryEntity)

    @Insert
    suspend fun insertRound(round: RoundRecordEntity): Long

    @Insert
    suspend fun insertTrick(trick: TrickRecordEntity): Long

    @Insert
    suspend fun insertPlayedCards(cards: List<PlayedCardRecordEntity>)

    @Insert
    suspend fun insertMatchScores(scores: List<MatchScoreEntity>)

    @Query("SELECT COUNT(*) FROM trick_records WHERE matchId = :matchId")
    suspend fun countTricksForMatch(matchId: String): Int

    @Query("SELECT * FROM match_scores WHERE matchId = :matchId ORDER BY finalRank ASC")
    suspend fun getScoresForMatch(matchId: String): List<MatchScoreEntity>

    @Query("DELETE FROM match_history")
    suspend fun clear()
}

@Dao
interface CustomizationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomization(entity: PlayerCustomizationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettingsCache(entity: GameSettingsEntity)

    @Query("DELETE FROM player_customization")
    suspend fun clearCustomization()

    @Query("DELETE FROM game_settings_cache")
    suspend fun clearSettingsCache()
}

@Dao
interface SavedGameDao {
    @Query("SELECT * FROM saved_game WHERE id = 'active_offline_game' LIMIT 1")
    fun observeSavedGame(): Flow<SavedGameEntity?>

    @Query("SELECT * FROM saved_game WHERE id = 'active_offline_game' LIMIT 1")
    suspend fun getSavedGame(): SavedGameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveGame(entity: SavedGameEntity)

    @Query("DELETE FROM saved_game")
    suspend fun clearSavedGame()
}
