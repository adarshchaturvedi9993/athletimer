package com.example.widget

import android.content.Context

object WidgetUpdater {
    fun updateAll(context: Context) {
        AthletimerWidgetProvider.updateAllWidgets(context)
        LongRunTelemetryWidgetProvider.updateAllWidgets(context)
        PersonalBestWidgetProvider.updateAllWidgets(context)
    }
}
