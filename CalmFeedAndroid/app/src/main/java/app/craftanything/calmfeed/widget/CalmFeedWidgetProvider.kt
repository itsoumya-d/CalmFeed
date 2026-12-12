package app.craftanything.calmfeed.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.craftanything.calmfeed.MainActivity
import app.craftanything.calmfeed.R
import app.craftanything.calmfeed.model.Store
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.state.SharedPrefsPersistence

class CalmFeedWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, CalmFeedWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                updateWidgets(appContext, manager, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val store = SharedPrefsPersistence(context).loadStore() ?: Store()
            val facts = CalmFeedEngine.widgetFacts(store, System.currentTimeMillis())

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_calmfeed).apply {
                    setTextViewText(R.id.widget_score, "${facts.percent}%")
                    setTextViewText(
                        R.id.widget_filters,
                        "${facts.filters} filters on · ads & short videos off"
                    )
                    setTextViewText(R.id.widget_schedule, facts.downtimeLine)
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
