package com.wetget.neon

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.concurrent.Executors

class NeonWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) {
            renderWidget(context, appWidgetManager, id)
        }
        refreshWeatherAsync(context, appWidgetManager, appWidgetIds, null)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NeonWidgetProvider::class.java)
            )
            val pending = goAsync()
            refreshWeatherAsync(context, manager, ids) {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.wetget.neon.ACTION_REFRESH"
        private val executor = Executors.newSingleThreadExecutor()

        fun getPlacedWidgetIds(context: Context): IntArray {
            val manager = AppWidgetManager.getInstance(context)
            return manager.getAppWidgetIds(
                ComponentName(context, NeonWidgetProvider::class.java)
            )
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = getPlacedWidgetIds(context)
            for (id in ids) {
                renderWidget(context, manager, id)
            }
            refreshWeatherAsync(context, manager, ids, null)
        }

        private fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val style = WidgetPrefs.getStyle(context)
            val theme = WidgetPrefs.getTheme(context)
            val views = RemoteViews(context.packageName, style.layoutRes)

            if (style == WidgetStyle.NEON_SPLIT) {
                views.setInt(R.id.widget_root, "setBackgroundResource", theme.drawableRes)
                views.setTextColor(R.id.widget_date, theme.accentColor)
                views.setTextColor(R.id.widget_city, theme.accentColor)
            }

            views.setTextViewText(R.id.widget_temp, WidgetPrefs.getLastTemp(context))
            views.setTextViewText(R.id.widget_condition, WidgetPrefs.getLastCondition(context))
            val cityPrefix = if (style == WidgetStyle.RETRO_MATRIX) "● " else ""
            views.setTextViewText(R.id.widget_city, "$cityPrefix${WidgetPrefs.getCity(context)} ↻")

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPending = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_clock, openAppPending)

            val refreshIntent = Intent(context, NeonWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.weather_container, refreshPending)

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun refreshWeatherAsync(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray,
            onDone: (() -> Unit)?,
        ) {
            executor.execute {
                try {
                    val result = WeatherService.fetchCurrentWeather(
                        WidgetPrefs.getLat(context),
                        WidgetPrefs.getLon(context),
                    )
                    if (result != null) {
                        WidgetPrefs.saveWeather(context, result.tempText, result.condition)
                    }
                    for (id in ids) {
                        renderWidget(context, manager, id)
                    }
                } finally {
                    onDone?.invoke()
                }
            }
        }
    }
}
