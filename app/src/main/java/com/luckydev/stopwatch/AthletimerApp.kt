package com.luckydev.stopwatch

import android.app.Application
import com.luckydev.stopwatch.di.AppContainer
import com.luckydev.stopwatch.diagnostics.LocalCrashReporter
import com.luckydev.stopwatch.map.MapLibreInitializer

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

