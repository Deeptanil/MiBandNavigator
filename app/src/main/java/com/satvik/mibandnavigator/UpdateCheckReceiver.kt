package com.satvik.mibandnavigator

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UpdateCheckReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            scheduleDaily(context)
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runDailyCheck(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun runDailyCheck(context: Context) {
        AppUpdater.cleanupAppliedUpdates(context)
        val update = AppUpdater.checkForUpdate(context) ?: return
        if (AppUpdater.isVersionSkipped(context, update.buildCode)) return

        AppUpdater.cleanupSupersededUpdates(context, update.buildCode)

        if (AppUpdater.isUpdateCached(context, update)) {
            if (AppUpdater.shouldNotifyReady(context, update.buildCode)) {
                AppUpdater.notifyUpdateReady(context, update)
            }
            return
        }

        if (AppUpdater.shouldNotifyAvailable(context, update.buildCode)) {
            AppUpdater.notifyUpdateAvailable(context, update)
        }

        val downloaded = AppUpdater.downloadAndInstall(
            context = context,
            update = update,
            autoLaunchInstaller = false,
            onProgress = {}
        )
        if (downloaded && AppUpdater.isUpdateCached(context, update)) {
            AppUpdater.notifyUpdateReady(context, update)
        }
    }

    companion object {
        const val ACTION_DAILY_UPDATE_CHECK = "com.satvik.mibandnavigator.ACTION_DAILY_UPDATE_CHECK"
        private const val REQUEST_CODE = 2003

        fun scheduleDaily(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, UpdateCheckReceiver::class.java).apply {
                action = ACTION_DAILY_UPDATE_CHECK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + AlarmManager.INTERVAL_DAY,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }
}
