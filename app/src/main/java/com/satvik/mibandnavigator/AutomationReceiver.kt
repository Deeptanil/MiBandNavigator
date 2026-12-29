package com.satvik.mibandnavigator

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService

/**
 * Tasker / MacroDroid / Automation broadcast receiver.
 * Actions:
 * - com.satvik.mibandnavigator.ACTION_ENABLE
 * - com.satvik.mibandnavigator.ACTION_DISABLE
 * - com.satvik.mibandnavigator.ACTION_TOGGLE
 * - com.satvik.mibandnavigator.ACTION_TEST_ALERT
 */
class AutomationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val prefs = context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
        when (action) {
            ACTION_ENABLE -> setPaused(context, prefs, false)
            ACTION_DISABLE -> setPaused(context, prefs, true)
            ACTION_TOGGLE -> setPaused(context, prefs, !prefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false))
            ACTION_TEST_ALERT -> {
                val dirName = intent.getStringExtra("test_dir") ?: NavDirection.TURN_LEFT.name
                val dist = intent.getStringExtra("test_distance") ?: "150 m"
                val road = intent.getStringExtra("test_road") ?: "MG Rd"
                val dir = runCatching { NavDirection.valueOf(dirName) }.getOrDefault(NavDirection.TURN_LEFT)
                NotificationHelper(context).apply {
                    clear()
                    sendToBand(NavData(dist, road, dir, "12 mins", "3.4 km", 150), alert = true)
                }
                DebugLogStore.log("Automation", "ACTION_TEST_ALERT dir=$dir dist=$dist")
            }
        }
    }

    private fun setPaused(context: Context, prefs: android.content.SharedPreferences, paused: Boolean) {
        prefs.edit().putBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, paused).apply()
        context.sendBroadcast(Intent(NavigatorPauseTileService.ACTION_PAUSE_CHANGED).setPackage(context.packageName))
        WristNavWidgetProvider.refreshAll(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, NavigatorPauseTileService::class.java)
                )
            }
        }
        DebugLogStore.log("Automation", "Service paused=$paused")
    }

    companion object {
        const val ACTION_ENABLE = "com.satvik.mibandnavigator.ACTION_ENABLE"
        const val ACTION_DISABLE = "com.satvik.mibandnavigator.ACTION_DISABLE"
        const val ACTION_TOGGLE = "com.satvik.mibandnavigator.ACTION_TOGGLE"
        const val ACTION_TEST_ALERT = "com.satvik.mibandnavigator.ACTION_TEST_ALERT"
    }
}
