package com.cg.callbreak.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: String = "local_guest",
    val username: String,
    val avatarId: String,
    val isGuest: Boolean,
    val xp: Int,
    val onboardingCompleted: Boolean,
    val photoPath: String? = null
)

@Entity(tableName = "player_stats")
data class PlayerStatsEntity(
    @PrimaryKey val id: String = "local_guest",
    val gamesPlayed: Int,
    val gamesWon: Int,
    val totalTricks: Int,
    val totalBidsCount: Int,
    val totalBidsSum: Int,
    val totalScoreSum: String = "0.0",
    val bestMatchScore: String,
    val currentWinStreak: Int,
    val bestWinStreak: Int,
    val blindBidsWon: Int,
    val super8Wins: Int,
    val timeRaceWins: Int,
    val successfulBids: Int = 0,
    val totalTricksPlayed: Int = 0
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey val matchId: String,
    val modeName: String,
    val difficultyName: String,
    val completedAtMillis: Long,
    val humanWon: Boolean,
    val humanRank: Int,
    val humanScore: String,
    val humanTricks: Int,
    val humanAverageBid: String,
    val winnerName: String,
    val summaryJson: String
)

@Entity(
    tableName = "round_records",
    foreignKeys = [
        ForeignKey(
            entity = MatchHistoryEntity::class,
            parentColumns = ["matchId"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchId")]
)
data class RoundRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: String,
    val roundNumber: Int,
    val dealerIndex: Int
)

@Entity(
    tableName = "trick_records",
    foreignKeys = [
        ForeignKey(
            entity = MatchHistoryEntity::class,
            parentColumns = ["matchId"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchId")]
)
data class TrickRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: String,
    val roundNumber: Int,
    val trickNumber: Int,
    val leadSuit: String,
    val leadPlayerIndex: Int,
    val winnerIndex: Int,
    val winningCardId: String
)

@Entity(
    tableName = "played_card_records",
    foreignKeys = [
        ForeignKey(
            entity = TrickRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["trickRowId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trickRowId")]
)
data class PlayedCardRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trickRowId: Long,
    val playerIndex: Int,
    val cardId: String,
    val playOrder: Int
)

@Entity(
    tableName = "match_scores",
    foreignKeys = [
        ForeignKey(
            entity = MatchHistoryEntity::class,
            parentColumns = ["matchId"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchId")]
)
data class MatchScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: String,
    val playerIndex: Int,
    val playerName: String,
    val isHuman: Boolean,
    val finalRank: Int,
    val totalScore: String,
    val totalTricks: Int,
    val averageBid: String
)

@Entity(tableName = "player_customization")
data class PlayerCustomizationEntity(
    @PrimaryKey val id: String = "local_guest",
    val deckStyleId: String,
    val cardBackId: String,
    val tableThemeId: String,
    val cardSizeId: String
)

@Entity(tableName = "game_settings_cache")
data class GameSettingsEntity(
    @PrimaryKey val id: String = "local_guest",
    val animationSpeedId: String,
    val languageCode: String,
    val defaultDifficulty: String,
    val soundEnabled: Boolean,
    val musicEnabled: Boolean,
    val vibrationEnabled: Boolean
)

@Entity(tableName = "saved_game")
data class SavedGameEntity(
    @PrimaryKey val id: String = "active_offline_game",
    val modeName: String,
    val difficultyName: String,
    val currentRound: Int,
    val totalRounds: Int,
    val updatedAtMillis: Long,
    val stateJson: String
)
