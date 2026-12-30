package com.cg.callbreak.domain.model

enum class CardDeckStyle(
    val id: String,
    val displayName: String,
    val description: String
) {
    CLASSIC_WHITE("classic_white", "Classic White", "Crisp ivory stock with timeless suit emblems"),
    MODERN_MINIMAL("modern_minimal", "Modern Minimal", "Clean geometric faces and sharp contrast"),
    DARK_PREMIUM("dark_premium", "Dark Premium", "Obsidian cards with champagne gold highlights"),
    TRADITIONAL("traditional", "Traditional Inspired", "Warm parchment stock with double border filigree"),
    HIGH_CONTRAST("high_contrast", "High Contrast", "Four-color suits for effortless visibility")
}

enum class CardBackStyle(
    val id: String,
    val displayName: String
) {
    EMERALD_CREST("emerald_crest", "Emerald Crest"),
    GOLD_DIAMOND("gold_diamond", "Gold Diamond"),
    ROYAL_NAVY("royal_navy", "Royal Navy"),
    CRIMSON_WEAVE("crimson_weave", "Crimson Weave")
}

enum class TableThemeStyle(
    val id: String,
    val displayName: String,
    val description: String
) {
    GREEN_FELT("green_felt", "Green Felt", "Classic championship emerald baize"),
    BLUE_FELT("blue_felt", "Blue Felt", "Deep tournament sapphire velvet"),
    BURGUNDY("burgundy", "Burgundy", "Rich parlor wine-red felt with brass trim"),
    DARK_PREMIUM("dark_premium", "Dark Premium", "Charcoal slate lounge table with gold border"),
    WOODEN_TABLE("wooden_table", "Wooden Table", "Warm walnut timber border with emerald inlay")
}

enum class DisplayMode(val id: String, val displayName: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    PITCH_BLACK("pitch_black", "Black"),
    EYE_FILTER("eye_filter", "Warm")
}

enum class AnimationSpeed(val id: String, val displayName: String) {
    FULL("full", "Full"),
    REDUCED("reduced", "Reduced"),
    OFF("off", "Off")
}

enum class CardSizeOption(val id: String, val displayName: String, val widthDp: Int, val heightDp: Int) {
    COMPACT("compact", "Compact", 56, 82),
    STANDARD("standard", "Standard", 62, 90),
    LARGE("large", "Large", 68, 98)
}

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String
) {
    ENGLISH("en", "English", "English"),
    NEPALI("ne", "Nepali", "नेपाली"),
    HINDI("hi", "Hindi", "हिन्दी")
}

enum class AvatarOption(
    val id: String,
    val label: String,
    val badgeSymbol: String,
    val unlockHint: String = "Available"
) {
    SPADE_GOLD("spade_gold", "Royal Spade", "♠", "Starter emblem"),
    CROWN("crown", "Champion", "♛", "Starter emblem"),
    DIAMOND_ACE("diamond_ace", "Diamond Ace", "♦", "Starter emblem"),
    HEART_ROYAL("heart_royal", "Heart Royal", "♥", "Starter emblem"),
    CLUB_MASTER("club_master", "Club Master", "♣", "Starter emblem"),
    LOTUS("lotus", "Lotus", "✦", "Starter emblem"),
    TRIDENT("trident", "Spade Master", "⚜", "Win 1 match"),
    SUN("sun", "Golden Sun", "☀", "Play 3 matches")
}

data class UserSettings(
    val cardDeckStyle: CardDeckStyle = CardDeckStyle.CLASSIC_WHITE,
    val cardBackStyle: CardBackStyle = CardBackStyle.EMERALD_CREST,
    val tableThemeStyle: TableThemeStyle = TableThemeStyle.GREEN_FELT,
    val cardSize: CardSizeOption = CardSizeOption.STANDARD,
    val animationSpeed: AnimationSpeed = AnimationSpeed.FULL,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val defaultDifficulty: AiDifficulty = AiDifficulty.NORMAL,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val musicEnabled: Boolean = false,
    val musicVolume: Float = 0.35f,
    val vibrationEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val hintsEnabled: Boolean = true,
    val autoPlayLastCard: Boolean = true,
    val undoEnabled: Boolean = true,
    val turnTimerSeconds: Int = 25,
    val displayMode: DisplayMode = DisplayMode.DARK,
    val eyeFilterEnabled: Boolean = false,
    val scoringRules: ScoringRules = ScoringRules()
) {
    val effectiveAnimationsEnabled: Boolean get() = animationsEnabled && animationSpeed != AnimationSpeed.OFF
    val aiDelayMillis: Long
        get() = when (animationSpeed) {
            AnimationSpeed.FULL -> 560L
            AnimationSpeed.REDUCED -> 280L
            AnimationSpeed.OFF -> 80L
        }
    val trickPauseMillis: Long
        get() = when (animationSpeed) {
            AnimationSpeed.FULL -> 1050L
            AnimationSpeed.REDUCED -> 560L
            AnimationSpeed.OFF -> 180L
        }
}

data class PlayerProfile(
    val id: String = "local_guest",
    val username: String = "You",
    val avatarId: String = AvatarOption.SPADE_GOLD.id,
    val photoPath: String? = null,
    val isGuest: Boolean = true,
    val xp: Int = 0,
    val onboardingCompleted: Boolean = false
) {
    val level: Int get() = (xp / 250) + 1
    val xpIntoCurrentLevel: Int get() = xp % 250
    val xpPerLevel: Int get() = 250
    val levelProgress: Float get() = xpIntoCurrentLevel.toFloat() / xpPerLevel.toFloat()
}

data class PlayerStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val totalTricks: Int = 0,
    val totalTricksPlayed: Int = 0,
    val totalBidsCount: Int = 0,
    val totalBidsSum: Int = 0,
    val totalScoreSum: String = "0.0",
    val bestMatchScore: String = "0.0",
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val blindBidsWon: Int = 0,
    val super8Wins: Int = 0,
    val timeRaceWins: Int = 0,
    val successfulBids: Int = 0
) {
    val gamesLost: Int get() = (gamesPlayed - gamesWon).coerceAtLeast(0)
    val failedBids: Int get() = (totalBidsCount - successfulBids).coerceAtLeast(0)
    val winPercentage: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100.0) / gamesPlayed).toInt()
    val averageBid: String
        get() = if (totalBidsCount == 0) "0.0"
        else String.format(java.util.Locale.US, "%.1f", totalBidsSum.toDouble() / totalBidsCount)
    val averageScore: String
        get() = if (gamesPlayed == 0) "0.0"
        else {
            val sum = totalScoreSum.toDoubleOrNull() ?: 0.0
            String.format(java.util.Locale.US, "%.1f", sum / gamesPlayed)
        }
    val bidSuccessRate: Int
        get() = if (totalBidsCount == 0) 0 else ((successfulBids * 100.0) / totalBidsCount).toInt()
}

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

data class LeaderboardEntry(
    val id: String,
    val rank: Int,
    val name: String,
    val avatarId: String,
    val level: Int,
    val wins: Int,
    val gamesPlayed: Int,
    val totalPoints: String,
    val bestScore: String,
    val averageScore: String = "0.0",
    val isCurrentUser: Boolean = false
)
