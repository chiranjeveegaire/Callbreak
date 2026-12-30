package com.cg.callbreak.di

import android.content.Context
import com.cg.callbreak.data.audio.SoundAndHapticEngine
import com.cg.callbreak.data.local.db.CallbreakDatabase
import com.cg.callbreak.data.local.preferences.SettingsDataStore
import com.cg.callbreak.data.repository.CallbreakRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: CallbreakDatabase by lazy {
        CallbreakDatabase.getInstance(appContext)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val repository: CallbreakRepository by lazy {
        CallbreakRepository(database, settingsDataStore)
    }

    val soundEngine: SoundAndHapticEngine by lazy {
        SoundAndHapticEngine(appContext)
    }
}
