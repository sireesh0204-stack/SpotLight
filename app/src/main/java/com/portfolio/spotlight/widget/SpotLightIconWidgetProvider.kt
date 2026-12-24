package com.portfolio.spotlight.widget

import android.app.ActivityOptions
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.portfolio.spotlight.R
import com.portfolio.spotlight.SpotlightOverlayActivity

/**
 * 1x1 home-screen widget trigger launching SpotlightOverlayActivity directly with
 * zero custom animation options so OEM launchers never play a FloatingIconView morph.
 */
class SpotLightIconWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val options = ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
        val launchIntent = SpotlightOverlayActivity.createLaunchIntent(context)
        val pendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_LAUNCH,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            options,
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
