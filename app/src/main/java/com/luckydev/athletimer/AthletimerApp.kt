package com.luckydev.athletimer

import android.app.Application
import com.luckydev.athletimer.di.AppContainer

class AthletimerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        container.release()
        super.onTerminate()
    }
}

