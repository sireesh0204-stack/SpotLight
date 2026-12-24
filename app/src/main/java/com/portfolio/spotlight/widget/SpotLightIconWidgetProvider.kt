package com.portfolio.spotlight.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.portfolio.spotlight.R
import com.portfolio.spotlight.service.SpotLightOverlayService

/**
 * 1x1 home-screen widget trigger opening the true WindowManager overlay directly
 * with zero Activity launch or HyperOS icon-zoom animation.
 */
class SpotLightIconWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingIntent = PendingIntent.getService(
            context,
            REQUEST_CODE_LAUNCH,
            SpotLightOverlayService.createToggleIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_spotlight_icon).apply {
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        private const val REQUEST_CODE_LAUNCH = 1001
    }
}
