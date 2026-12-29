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
            notificationManager.deleteNotificationChannel("nav_channel_silent")
            val channel = NotificationChannel(
                channelId,
                "Watch Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Sends turn-by-turn alerts to your connected watch" }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun sendToBand(navData: NavData, alert: Boolean = true, forceHazards: Boolean = false) {
        val showRoadName = sharedPrefs.getBoolean("show_road_name", false)
        val showEta = sharedPrefs.getBoolean("show_eta", false)
        val showTotalDistance = sharedPrefs.getBoolean("show_total_distance", false)
        val showHazards = forceHazards || sharedPrefs.getBoolean("hazard_alerts_enabled", false)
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
        val tunerEnabled = sharedPrefs.getBoolean("custom_tuner_enabled", false)
        val hazardSymMode = sharedPrefs.getString("hazard_symbol_mode", "AUTO") ?: "AUTO"
        val useHazardSymbol = when (hazardSymMode) {
            "ICON" -> true
            "TEXT" -> false
            else -> deviceModel.supportsHazardSymbol
        }
        val message = ArrowArt.formatNotification(
            navData = navData,
            style = style,
            showRoadName = showRoadName,
            showEta = showEta,
            profile = profile,
            useIdeographicSpace = deviceModel.supportsIdeographicSpace,
            leadingNewline = deviceModel.supportsHuamiIntents,
            padHiddenLines = deviceModel.supportsHuamiIntents,
            maxPayloadBytes = deviceModel.maxPayloadBytes,
            showTotalDistance = showTotalDistance,
            showHazards = showHazards,
            customLineWidth = if (tunerEnabled) sharedPrefs.getInt("custom_line_width", profile.lineWidthChars) else null,
            customMaxRoadLength = if (tunerEnabled) sharedPrefs.getInt("custom_max_road_len", profile.maxRoadLength) else null,
            customMaxTotalLines = if (tunerEnabled) sharedPrefs.getInt("custom_max_lines", profile.maxTotalLines) else null,
            useHazardSymbol = useHazardSymbol
        )
        if (sharedPrefs.getBoolean("debug_mode", false)) {
            val lineCount = message.body.trimStart('\n').lines().size
            DebugLogStore.log("Notify", "${deviceModel.displayName} [$style] lines=$lineCount title=${message.title}")
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setOnlyAlertOnce(!alert)
            .setSilent(!alert)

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
