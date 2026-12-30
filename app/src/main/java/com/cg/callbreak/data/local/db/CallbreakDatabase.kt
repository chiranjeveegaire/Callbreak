package com.cg.callbreak.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        PlayerStatsEntity::class,
        MatchHistoryEntity::class,
        RoundRecordEntity::class,
        TrickRecordEntity::class,
        PlayedCardRecordEntity::class,
        MatchScoreEntity::class,
        PlayerCustomizationEntity::class,
        GameSettingsEntity::class,
        SavedGameEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CallbreakDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun statsDao(): StatsDao
    abstract fun matchHistoryDao(): MatchHistoryDao
    abstract fun customizationDao(): CustomizationDao
    abstract fun savedGameDao(): SavedGameDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_stats ADD COLUMN totalScoreSum TEXT NOT NULL DEFAULT '0.0'")
                db.execSQL("ALTER TABLE player_stats ADD COLUMN successfulBids INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS round_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        matchId TEXT NOT NULL,
                        roundNumber INTEGER NOT NULL,
                        dealerIndex INTEGER NOT NULL,
                        FOREIGN KEY(matchId) REFERENCES match_history(matchId) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_round_records_matchId ON round_records(matchId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trick_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        matchId TEXT NOT NULL,
                        roundNumber INTEGER NOT NULL,
                        trickNumber INTEGER NOT NULL,
                        leadSuit TEXT NOT NULL,
                        leadPlayerIndex INTEGER NOT NULL,
                        winnerIndex INTEGER NOT NULL,
                        winningCardId TEXT NOT NULL,
                        FOREIGN KEY(matchId) REFERENCES match_history(matchId) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trick_records_matchId ON trick_records(matchId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS played_card_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        trickRowId INTEGER NOT NULL,
                        playerIndex INTEGER NOT NULL,
                        cardId TEXT NOT NULL,
                        playOrder INTEGER NOT NULL,
                        FOREIGN KEY(trickRowId) REFERENCES trick_records(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_played_card_records_trickRowId ON played_card_records(trickRowId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS match_scores (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        matchId TEXT NOT NULL,
                        playerIndex INTEGER NOT NULL,
                        playerName TEXT NOT NULL,
                        isHuman INTEGER NOT NULL,
                        finalRank INTEGER NOT NULL,
                        totalScore TEXT NOT NULL,
                        totalTricks INTEGER NOT NULL,
                        averageBid TEXT NOT NULL,
                        FOREIGN KEY(matchId) REFERENCES match_history(matchId) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_match_scores_matchId ON match_scores(matchId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS player_customization (
                        id TEXT PRIMARY KEY NOT NULL,
                        deckStyleId TEXT NOT NULL,
                        cardBackId TEXT NOT NULL,
                        tableThemeId TEXT NOT NULL,
                        cardSizeId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS game_settings_cache (
                        id TEXT PRIMARY KEY NOT NULL,
                        animationSpeedId TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        defaultDifficulty TEXT NOT NULL,
                        soundEnabled INTEGER NOT NULL,
                        musicEnabled INTEGER NOT NULL,
                        vibrationEnabled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN photoPath TEXT")
                db.execSQL("ALTER TABLE player_stats ADD COLUMN totalTricksPlayed INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: CallbreakDatabase? = null

        fun getInstance(context: Context): CallbreakDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CallbreakDatabase::class.java,
                    "callbreak_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
