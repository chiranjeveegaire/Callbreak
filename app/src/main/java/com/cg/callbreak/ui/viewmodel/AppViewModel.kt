package com.cg.callbreak.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cg.callbreak.data.audio.SoundAndHapticEngine
import com.cg.callbreak.data.repository.CallbreakRepository
import com.cg.callbreak.data.repository.SavedGameMeta
import com.cg.callbreak.domain.model.CardSizeOption
import com.cg.callbreak.domain.model.DisplayMode
import com.cg.callbreak.domain.model.PlayerProfile
import com.cg.callbreak.domain.model.PlayerStats
import com.cg.callbreak.domain.model.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    val repository: CallbreakRepository,
    val soundEngine: SoundAndHapticEngine
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .onEach { s ->
            soundEngine.soundEnabled = s.soundEnabled
            soundEngine.soundVolume = s.soundVolume
            soundEngine.vibrationEnabled = s.vibrationEnabled
            soundEngine.setMusicActive(false)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val profile: StateFlow<PlayerProfile> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfile())

    val stats: StateFlow<PlayerStats> = repository.statsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerStats())

    val savedGameMeta: StateFlow<SavedGameMeta?> = repository.savedGameMetaFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setSoundEnabled(enabled: Boolean) = updateSettings { it.copy(soundEnabled = enabled) }
    fun setVibrationEnabled(enabled: Boolean) = updateSettings { it.copy(vibrationEnabled = enabled) }
    fun setAnimationsEnabled(enabled: Boolean) = updateSettings { it.copy(animationsEnabled = enabled) }
    fun setCardSize(size: CardSizeOption) = updateSettings { it.copy(cardSize = size) }
    fun setDisplayMode(mode: DisplayMode) = updateSettings { it.copy(displayMode = mode) }
    fun setEyeFilterEnabled(enabled: Boolean) = updateSettings { it.copy(eyeFilterEnabled = enabled) }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            repository.saveUserName(name)
        }
    }

    fun updateUserPhoto(photoPath: String?) {
        viewModelScope.launch {
            repository.saveUserPhoto(photoPath)
        }
    }

    fun restoreDefaultAvatar() {
        viewModelScope.launch {
            repository.clearUserPhoto()
        }
    }

    private fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.setMusicActive(false)
    }

    class Factory(
        private val repository: CallbreakRepository,
        private val soundEngine: SoundAndHapticEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(repository, soundEngine) as T
        }
    }
}
