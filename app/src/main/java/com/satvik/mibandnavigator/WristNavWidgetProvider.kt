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
        when (intent.action) {
            ACTION_TOGGLE_PAUSE -> {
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
            ACTION_SEND_TEST -> {
                val prefs = context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
                if (!prefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false)) {
                    NotificationHelper(context).apply {
                        clear()
                        sendToBand(NavData("150 m", "MG Rd", NavDirection.TURN_LEFT, "12 mins", "3.4 km", 150), alert = true)
                    }
                }
                refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_PAUSE = "com.satvik.mibandnavigator.WIDGET_TOGGLE_PAUSE"
        const val ACTION_SEND_TEST = "com.satvik.mibandnavigator.WIDGET_SEND_TEST"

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
            val showTestBtn = prefs.getBoolean("widget_show_test_btn", true)
            val compact = prefs.getBoolean("widget_compact", false)
            val activeModel = BandConnectionMonitor(context).resolveActiveDeviceModel(prefs)

            val views = RemoteViews(context.packageName, R.layout.widget_wrist_nav)
            views.setTextViewText(R.id.widget_status, if (isPaused) "Paused" else "Active")
            views.setTextColor(R.id.widget_status, if (isPaused) Color.parseColor("#FBBF24") else Color.parseColor("#10B981"))

            views.setViewVisibility(R.id.widget_watch, if (showWatch && !compact) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.widget_watch, "${activeModel.displayName} • ${activeModel.resolution}")

            views.setTextViewText(R.id.widget_toggle_btn, if (isPaused) "Enable" else "Disable")
            views.setViewVisibility(R.id.widget_test_btn, if (showTestBtn && !compact && !isPaused) View.VISIBLE else View.GONE)

            val openAppIntent = PendingIntent.getActivity(
                context,
                3001,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, openAppIntent)

            val toggleIntent = PendingIntent.getBroadcast(
                context,
                3002,
                Intent(context, WristNavWidgetProvider::class.java).setAction(ACTION_TOGGLE_PAUSE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_toggle_btn, toggleIntent)

            val testIntent = PendingIntent.getBroadcast(
                context,
                3003,
                Intent(context, WristNavWidgetProvider::class.java).setAction(ACTION_SEND_TEST),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_test_btn, testIntent)

            return views
        }
    }
}
