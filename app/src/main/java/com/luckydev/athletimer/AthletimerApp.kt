package com.luckydev.athletimer

import android.app.Application
import com.luckydev.athletimer.di.AppContainer
import com.luckydev.athletimer.diagnostics.LocalCrashReporter
import com.luckydev.athletimer.map.MapLibreInitializer

class AthletimerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        LocalCrashReporter.install(this)
        MapLibreInitializer.ensureInitialized(this)
        container = AppContainer(this)
    }

    override fun onTerminate() {
        container.release()
        super.onTerminate()
    }
}

