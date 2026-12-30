package com.cg.callbreak.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cg.callbreak.domain.model.AiDifficulty
import com.cg.callbreak.domain.model.AnimationSpeed
import com.cg.callbreak.domain.model.AppLanguage
import com.cg.callbreak.domain.model.CardBackStyle
import com.cg.callbreak.domain.model.CardDeckStyle
import com.cg.callbreak.domain.model.CardSizeOption
import com.cg.callbreak.domain.model.DisplayMode
import com.cg.callbreak.domain.model.ScoringRules
import com.cg.callbreak.domain.model.TableThemeStyle
import com.cg.callbreak.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

private val Context.callbreakDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "callbreak_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val CARD_DECK = stringPreferencesKey("card_deck")
        val CARD_BACK = stringPreferencesKey("card_back")
        val TABLE_THEME = stringPreferencesKey("table_theme")
        val CARD_SIZE = stringPreferencesKey("card_size")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val LANGUAGE = stringPreferencesKey("language")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val HINTS_ENABLED = booleanPreferencesKey("hints_enabled")
        val AUTO_PLAY_LAST = booleanPreferencesKey("auto_play_last")
        val UNDO_ENABLED = booleanPreferencesKey("undo_enabled")
        val TURN_TIMER = intPreferencesKey("turn_timer")
        val EXTRA_TRICK_VALUE = stringPreferencesKey("extra_trick_value")
        val MUST_PLAY_HIGHER = booleanPreferencesKey("must_play_higher")
        val MUST_PLAY_TRUMP = booleanPreferencesKey("must_play_trump")
        val OVERFLOW_PENALTY = booleanPreferencesKey("overflow_penalty")
        val MIN_BID = intPreferencesKey("min_bid")
        val MAX_BID = intPreferencesKey("max_bid")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val EYE_FILTER = booleanPreferencesKey("eye_filter_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.callbreakDataStore.data.map { decode(it) }

    private fun decode(prefs: Preferences): UserSettings {
        val extraValue = prefs[Keys.EXTRA_TRICK_VALUE]?.let {
            runCatching { BigDecimal(it) }.getOrNull()
        } ?: BigDecimal("0.1")

        return UserSettings(
            cardDeckStyle = CardDeckStyle.entries.firstOrNull { it.id == prefs[Keys.CARD_DECK] }
                ?: CardDeckStyle.CLASSIC_WHITE,
            cardBackStyle = CardBackStyle.entries.firstOrNull { it.id == prefs[Keys.CARD_BACK] }
                ?: CardBackStyle.EMERALD_CREST,
            tableThemeStyle = TableThemeStyle.entries.firstOrNull { it.id == prefs[Keys.TABLE_THEME] }
                ?: TableThemeStyle.GREEN_FELT,
            cardSize = CardSizeOption.entries.firstOrNull { it.id == prefs[Keys.CARD_SIZE] }
                ?: CardSizeOption.STANDARD,
            animationSpeed = AnimationSpeed.entries.firstOrNull { it.id == prefs[Keys.ANIMATION_SPEED] }
                ?: AnimationSpeed.FULL,
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] }
                ?: AppLanguage.ENGLISH,
            defaultDifficulty = AiDifficulty.entries.firstOrNull { it.name == prefs[Keys.DIFFICULTY] }
                ?: AiDifficulty.NORMAL,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.85f,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.35f,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            hintsEnabled = prefs[Keys.HINTS_ENABLED] ?: true,
            autoPlayLastCard = prefs[Keys.AUTO_PLAY_LAST] ?: true,
            undoEnabled = prefs[Keys.UNDO_ENABLED] ?: true,
            turnTimerSeconds = prefs[Keys.TURN_TIMER] ?: 25,
            displayMode = DisplayMode.entries.firstOrNull { it.id == prefs[Keys.DISPLAY_MODE] }
                ?: DisplayMode.DARK,
            eyeFilterEnabled = prefs[Keys.EYE_FILTER] ?: false,
            scoringRules = ScoringRules(
                extraTrickValue = extraValue,
                mustPlayHigherCardWhenFollowing = prefs[Keys.MUST_PLAY_HIGHER] ?: false,
                mustPlayTrumpWhenVoid = prefs[Keys.MUST_PLAY_TRUMP] ?: false,
                autoFailOnOverflowCap = prefs[Keys.OVERFLOW_PENALTY] ?: false,
                minBid = prefs[Keys.MIN_BID] ?: 1,
                maxBid = prefs[Keys.MAX_BID] ?: 8
            )
        )
    }

    suspend fun update(transform: (UserSettings) -> UserSettings): UserSettings {
        var result = UserSettings()
        context.callbreakDataStore.edit { prefs ->
            val current = decode(prefs)
            val next = transform(current)
            result = next
            prefs[Keys.CARD_DECK] = next.cardDeckStyle.id
            prefs[Keys.CARD_BACK] = next.cardBackStyle.id
            prefs[Keys.TABLE_THEME] = next.tableThemeStyle.id
            prefs[Keys.CARD_SIZE] = next.cardSize.id
            prefs[Keys.ANIMATION_SPEED] = next.animationSpeed.id
            prefs[Keys.LANGUAGE] = next.language.code
            prefs[Keys.DIFFICULTY] = next.defaultDifficulty.name
            prefs[Keys.SOUND_ENABLED] = next.soundEnabled
            prefs[Keys.SOUND_VOLUME] = next.soundVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_ENABLED] = next.musicEnabled
            prefs[Keys.MUSIC_VOLUME] = next.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.VIBRATION_ENABLED] = next.vibrationEnabled
            prefs[Keys.ANIMATIONS_ENABLED] = next.animationsEnabled
            prefs[Keys.HINTS_ENABLED] = next.hintsEnabled
            prefs[Keys.AUTO_PLAY_LAST] = next.autoPlayLastCard
            prefs[Keys.UNDO_ENABLED] = next.undoEnabled
            prefs[Keys.TURN_TIMER] = next.turnTimerSeconds
            prefs[Keys.EXTRA_TRICK_VALUE] = next.scoringRules.extraTrickValue.toPlainString()
            prefs[Keys.MUST_PLAY_HIGHER] = next.scoringRules.mustPlayHigherCardWhenFollowing
            prefs[Keys.MUST_PLAY_TRUMP] = next.scoringRules.mustPlayTrumpWhenVoid
            prefs[Keys.OVERFLOW_PENALTY] = next.scoringRules.autoFailOnOverflowCap
            prefs[Keys.MIN_BID] = next.scoringRules.minBid
            prefs[Keys.MAX_BID] = next.scoringRules.maxBid
            prefs[Keys.DISPLAY_MODE] = next.displayMode.id
            prefs[Keys.EYE_FILTER] = next.eyeFilterEnabled
        }
        return result
    }

    suspend fun resetAll() {
        context.callbreakDataStore.edit { it.clear() }
    }
}
