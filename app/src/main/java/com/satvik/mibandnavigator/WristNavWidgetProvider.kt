package com.satvik.mibandnavigator

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.service.quicksettings.TileService
import android.view.View
import android.widget.RemoteViews

class WristNavWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildRemoteViews(context))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_PAUSE) {
            val prefs = context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
            val nextPaused = !prefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false)
            prefs.edit().putBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, nextPaused).apply()
            context.sendBroadcast(Intent(NavigatorPauseTileService.ACTION_PAUSE_CHANGED).setPackage(context.packageName))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    TileService.requestListeningState(
                        context,
                        ComponentName(context, NavigatorPauseTileService::class.java)
                    )
                }
            }
            refreshAll(context)
        }
    }

    companion object {
        const val ACTION_TOGGLE_PAUSE = "com.satvik.mibandnavigator.WIDGET_TOGGLE_PAUSE"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, WristNavWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context)
            ids.forEach { id -> manager.updateAppWidget(id, views) }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
            val isPaused = prefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false)
            val showWatch = prefs.getBoolean("widget_show_watch", true)
            val compact = prefs.getBoolean("widget_compact", false)
            val activeModel = BandConnectionMonitor(context).resolveActiveDeviceModel(prefs)

            val views = RemoteViews(context.packageName, R.layout.widget_wrist_nav)
            views.setViewVisibility(R.id.widget_watch, if (showWatch && !compact) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.widget_watch, activeModel.displayName)

            views.setTextViewText(R.id.widget_status_btn, if (isPaused) "● Paused" else "● Active")
            views.setTextColor(
                R.id.widget_status_btn,
                if (isPaused) Color.parseColor("#FBBF24") else Color.parseColor("#10B981")
            )
            views.setInt(
                R.id.widget_status_btn,
                "setBackgroundResource",
                if (isPaused) R.drawable.widget_btn_paused else R.drawable.widget_btn_active
            )

            val openAppIntent = PendingIntent.getActivity(
                context,
                3001,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_info_area, openAppIntent)

            val toggleIntent = PendingIntent.getBroadcast(
                context,
                3002,
                Intent(context, WristNavWidgetProvider::class.java).setAction(ACTION_TOGGLE_PAUSE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_status_btn, toggleIntent)

            return views
        }
    }
}
