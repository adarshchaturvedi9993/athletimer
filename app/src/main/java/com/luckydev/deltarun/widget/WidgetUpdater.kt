package com.luckydev.deltarun.widget

import android.content.Context

object WidgetUpdater {
    fun updateAll(context: Context) {
        DeltaRunWidgetProvider.updateAllWidgets(context)
        LongRunTelemetryWidgetProvider.updateAllWidgets(context)
        PersonalBestWidgetProvider.updateAllWidgets(context)

        DeltaRunWidgetCatalog.allWidgets
            .drop(3) // 3 legacy custom providers above
            .forEach { spec ->
                BaseDataWidgetProvider.updateForProvider(
                    context = context,
                    providerClass = spec.providerClass,
                    specId = spec.id
                )
            }
    }
}
