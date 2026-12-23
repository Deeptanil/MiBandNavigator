package com.satvik.mibandnavigator

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

class NotificationHelper(private val context: Context) {

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val channelId = "nav_channel"
    private val notificationId = 1001

    private val sharedPrefs = context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Mi Band Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Sends turn-by-turn alerts to Gadgetbridge / Zepp" }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun sendToBand(navData: NavData, alert: Boolean = true) {
        val isCompact = sharedPrefs.getBoolean("compact_mode", false)
        val isBoldBlock = sharedPrefs.getBoolean("bold_block_arrows", false)
        val showRoadName = sharedPrefs.getBoolean("show_road_name", true)
        val style = when {
            isCompact -> ArrowStyle.COMPACT_1_LINE
            isBoldBlock -> ArrowStyle.BOLD_BLOCK
            else -> ArrowStyle.ASCII_4_LINE
        }
        val message = ArrowArt.formatNotification(navData, style = style, showRoadName = showRoadName)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setOnlyAlertOnce(!alert)
            .setSilent(!alert)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    fun clear() {
        notificationManager.cancel(notificationId)
    }
}
