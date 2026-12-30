package com.cg.callbreak

import android.app.Application
import com.cg.callbreak.di.AppContainer

class CallbreakApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
