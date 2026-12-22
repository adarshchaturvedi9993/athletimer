package com.virgees.deltarun

import android.app.Application
import com.virgees.deltarun.di.AppContainer
import com.virgees.deltarun.diagnostics.LocalCrashReporter
import com.virgees.deltarun.health.DailyHealthSyncScheduler
import com.virgees.deltarun.map.MapLibreInitializer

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

