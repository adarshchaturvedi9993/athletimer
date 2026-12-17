package com.luckydev.deltarun

import android.app.Application
import com.luckydev.deltarun.di.AppContainer
import com.luckydev.deltarun.diagnostics.LocalCrashReporter
import com.luckydev.deltarun.health.DailyHealthSyncScheduler
import com.luckydev.deltarun.map.MapLibreInitializer

class DeltaRunApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        LocalCrashReporter.install(this)
        MapLibreInitializer.ensureInitialized(this)
        container = AppContainer(this)
        DailyHealthSyncScheduler.scheduleDailySyncAt11Pm(this)
    }

    override fun onTerminate() {
        container.release()
        super.onTerminate()
    }
}

