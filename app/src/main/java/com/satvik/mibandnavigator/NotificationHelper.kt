package com.satvik.mibandnavigator

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

class NotificationHelper(private val context: Context) {

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val channelId = "nav_channel_silent"
    private val notificationId = 1001

    private val sharedPrefs = context.getSystemService(Context.NOTIFICATION_SERVICE).let {
        context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
    }

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.deleteNotificationChannel("nav_channel")
            val channel = NotificationChannel(
                channelId,
                "Watch Alerts (Silent)",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Silent minimized turn-by-turn alerts forwarded to your watch"
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun sendToBand(navData: NavData, alert: Boolean = true) {
        val showRoadName = sharedPrefs.getBoolean("show_road_name", false)
        val showEta = sharedPrefs.getBoolean("show_eta", false)
        val monitor = BandConnectionMonitor(context)
        val deviceModel = monitor.resolveActiveDeviceModel(sharedPrefs)
        val zeppBridgeEnabled = sharedPrefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false) &&
            monitor.isZeppOsCapable(sharedPrefs)
        val style = ArrowArt.resolveCompatibleStyle(
            requested = ArrowArt.styleFromPrefs(sharedPrefs),
            deviceModel = deviceModel,
            zeppBridgeEnabled = zeppBridgeEnabled
        )
        val profile = deviceModel.profile
        val message = ArrowArt.formatNotification(
            navData = navData,
            style = style,
            showRoadName = showRoadName,
            showEta = showEta,
            profile = profile,
            useIdeographicSpace = deviceModel.supportsIdeographicSpace,
            leadingNewline = deviceModel.supportsHuamiIntents,
            padHiddenLines = deviceModel.supportsHuamiIntents,
            maxPayloadBytes = deviceModel.maxPayloadBytes
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setOnlyAlertOnce(!alert)
            .setSilent(true)

        if (style == ArrowStyle.IMAGE_NOTIFICATION && deviceModel.supportsImageNotifications) {
            val bitmap = ArrowBitmapRenderer.renderNavBitmap(navData)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .setBigContentTitle(message.title)
                    .setSummaryText(navData.distance.ifBlank { message.title })
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
        }

        notificationManager.notify(notificationId, builder.build())
    }

    fun clear() {
        notificationManager.cancel(notificationId)
    }
}
