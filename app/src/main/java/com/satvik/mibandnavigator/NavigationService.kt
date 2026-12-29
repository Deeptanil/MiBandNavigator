package com.satvik.mibandnavigator

import android.app.Notification
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.content.ContextCompat

class NavigationService : NotificationListenerService() {

    private val tag = "NavService"

    private val parser = NavigationParser()
    private val updatePolicy = NavigationUpdatePolicy()
    private lateinit var notifier: NotificationHelper
    private lateinit var bandConnectionMonitor: BandConnectionMonitor
    private lateinit var sharedPrefs: SharedPreferences
    private val mainHandler = Handler(Looper.getMainLooper())

    private var cachedBandConnected: Boolean? = null
    private var cachedBandCheckAtMs: Long = 0L

    private var activeNavigationKey: String? = null
    private var activeNavigationPackage: String? = null
    private var lastActiveNavData: NavData? = null
    private var mutedBandAddress: String? = null
    private var nightModeBandAddress: String? = null
    private var tripStartTimeMs: Long = 0L
    private var tripStartTotalMeters: Int = 0
    private var lastVoicePrompter: VoicePrompter? = null
    @Volatile
    private var zeppLocalNavServer: ZeppLocalNavServer? = null

    private val keepAwakeRunnable = object : Runnable {
        override fun run() {
            val keepAwake = sharedPrefs.getBoolean("keep_display_awake_5s", false)
            val nearTurnOnly = sharedPrefs.getBoolean("keep_awake_near_turn_only", false)
            val data = lastActiveNavData
            if (keepAwake && data != null && isBandConnectedCached()) {
                val withinRange = !nearTurnOnly || data.distanceMeters == null || data.distanceMeters <= 300
                if (withinRange) {
                    mutedBandAddress?.let { mac ->
                        GadgetbridgeBridge.setAppAlertVibrationCount(this@NavigationService, mac, 0)
                    }
                    notifier.clear()
                    notifier.sendToBand(data, alert = true)
                }
                mainHandler.postDelayed(this, KEEP_AWAKE_INTERVAL_MS)
            }
        }
    }

    private val remuteRunnable = Runnable {
        val mac = mutedBandAddress ?: return@Runnable
        if (activeNavigationPackage != null &&
            getSharedPreferences("NavSettings", Context.MODE_PRIVATE).getBoolean("auto_mute_gadgetbridge", true)
        ) {
            GadgetbridgeBridge.setAppAlertVibrationCount(this, mac, 0)
        }
    }

    private val uiReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == NavigatorPauseTileService.ACTION_PAUSE_CHANGED) {
                if (sharedPrefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false)) {
                    clearNavigation()
                } else {
                    syncCurrentNavigation()
                }
                WristNavWidgetProvider.refreshAll(this@NavigationService)
                return
            }
            val dirName = intent?.getStringExtra("test_dir") ?: return
            val roadName = intent.getStringExtra("test_road") ?: "MG Rd"
            val distance = intent.getStringExtra("test_distance") ?: "150 m"
            val eta = intent.getStringExtra("test_eta") ?: "22:18"
            val totalDist = intent.getStringExtra("test_total_dist") ?: "3.4 km"
            val exitNum = intent.getIntExtra("test_exit", -1).takeIf { it > 0 }
            try {
                val testDirection = NavDirection.valueOf(dirName)
                val testData = NavData(
                    distance = distance,
                    roadName = roadName,
                    direction = testDirection,
                    eta = eta,
                    totalDistance = totalDist,
                    distanceMeters = parser.parseDistanceMeters(distance),
                    exitNumber = exitNum
                )
                notifier.clear()
                notifier.sendToBand(testData, alert = true)
                pushToZeppBridgeIfEnabled(sharedPrefs, testData, alert = true, alertCount = 1)
                pushToGadgetbridgeNavIfSupported(testData)
            } catch (e: IllegalArgumentException) {
                Log.e(tag, "Error parsing test direction", e)
            }
        }
    }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        @android.annotation.SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            if (sharedPrefs.getBoolean("auto_bt_trigger_enabled", false)) {
                val targetName = sharedPrefs.getString("auto_bt_trigger_device", "").orEmpty().trim()
                val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent?.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent?.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
                val deviceName = try { device?.name.orEmpty().trim() } catch (_: SecurityException) { "" }
                if (targetName.isNotEmpty() && deviceName.equals(targetName, ignoreCase = true)) {
                    when (intent?.action) {
                        BluetoothDevice.ACTION_ACL_CONNECTED -> {
                            sharedPrefs.edit().putBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false).apply()
                            WristNavWidgetProvider.refreshAll(this@NavigationService)
                            DebugLogStore.log("AutoBT", "Enabled service on $deviceName connect")
                        }
                        BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                            sharedPrefs.edit().putBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, true).apply()
                            clearNavigation()
                            WristNavWidgetProvider.refreshAll(this@NavigationService)
                            DebugLogStore.log("AutoBT", "Disabled service on $deviceName disconnect")
                            return
                        }
                    }
                }
            }
            if (isServicePaused()) return
            invalidateBandCache()
            if (isBandConnectedCached()) {
                syncCurrentNavigation()
            } else {
                clearNavigation()
            }

            if (intent?.action == BluetoothDevice.ACTION_ACL_CONNECTED) {
                mainHandler.removeCallbacksAndMessages(null)
                mainHandler.postDelayed(::syncCurrentNavigation, BAND_CONNECTION_SETTLE_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        sharedPrefs = getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
        notifier = NotificationHelper(this)
        bandConnectionMonitor = BandConnectionMonitor(this)

        val uiFilter = IntentFilter().apply {
            addAction("TRIGGER_TEST_NAV")
            addAction(NavigatorPauseTileService.ACTION_PAUSE_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            uiReceiver,
            uiFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val bluetoothFilter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        ContextCompat.registerReceiver(
            this,
            bluetoothStateReceiver,
            bluetoothFilter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        lastVoicePrompter?.shutdown()
        lastVoicePrompter = null
        stopZeppBridge()
        unregisterReceiver(uiReceiver)
        unregisterReceiver(bluetoothStateReceiver)
        super.onDestroy()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        if (isServicePaused()) return
        invalidateBandCache()
        syncCurrentNavigation()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                requestRebind(ComponentName(this, NavigationService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    private fun isServicePaused(): Boolean =
        sharedPrefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false)

    private fun invalidateBandCache() {
        cachedBandConnected = null
        cachedBandCheckAtMs = 0L
    }

    private fun isBandConnectedCached(): Boolean {
        val now = System.currentTimeMillis()
        val cached = cachedBandConnected
        if (cached != null && now - cachedBandCheckAtMs < BAND_CACHE_TTL_MS) {
            return cached
        }
        return bandConnectionMonitor.isBandReadyForNavigation(sharedPrefs).also {
            cachedBandConnected = it
            cachedBandCheckAtMs = now
        }
    }

    private fun syncCurrentNavigation() {
        if (sharedPrefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false) || !isBandConnectedCached()) {
            clearNavigation()
            return
        }

        val candidates = activeNotifications
            ?.asSequence()
            ?.filter(::isSupportedSource)
            ?.filter(::isActiveNavigationNotification)
            ?.sortedByDescending { it.postTime }
            ?.toList()
            .orEmpty()

        val lockedPkg = activeNavigationPackage
        val currentNavigation = if (lockedPkg != null) {
            candidates.firstOrNull { it.packageName == lockedPkg } ?: candidates.firstOrNull()
        } else {
            candidates.firstOrNull()
        }

        if (currentNavigation == null) {
            clearNavigation()
        } else {
            handleMapsNotification(currentNavigation)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null || isServicePaused()) return

        if (!isSupportedSource(sbn)) {
            maybeBrieflyUnmuteForOtherApp(sbn)
            return
        }

        handleMapsNotification(sbn)
    }

    private fun maybeBrieflyUnmuteForOtherApp(sbn: StatusBarNotification) {
        val mac = mutedBandAddress ?: return
        if (sbn.packageName == packageName || sbn.isOngoing) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        mainHandler.removeCallbacks(remuteRunnable)
        GadgetbridgeBridge.setAppAlertVibrationCount(this, mac, OTHER_APP_VIBRATION_COUNT)
        mainHandler.postDelayed(remuteRunnable, OTHER_APP_UNMUTE_MS)
    }

    private fun handleMapsNotification(sbn: StatusBarNotification) {
        if (isServicePaused() || !isBandConnectedCached()) {
            clearNavigation()
            return
        }

        val notification = sbn.notification
        val hasNavigationCategory = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            notification.category == Notification.CATEGORY_NAVIGATION
        if (!hasNavigationCategory && !sbn.isOngoing) return

        // Watch only the first active navigation app until it finishes/dismisses
        val lockedPkg = activeNavigationPackage
        if (lockedPkg != null && sbn.packageName != lockedPkg) {
            return
        }

        val extras = notification.extras
        val isVibrationEnabled = sharedPrefs.getBoolean("vibrate_turn", true)
        val isLiveDistanceEnabled = sharedPrefs.getBoolean("live_distance_updates", true)
        val rightHandTraffic = sharedPrefs.getBoolean("right_hand_traffic", false)

        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val rawText = extras.getCharSequence("android.text")?.toString() ?: ""
        val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""
        val text = if (bigText.length > rawText.length) bigText else rawText
        val subText = extras.getCharSequence("android.subText")?.toString() ?: ""
        val textLines = extras.getCharSequenceArray("android.textLines")?.map { it.toString() }?.toTypedArray()

        if (sharedPrefs.getBoolean("debug_mode", false)) {
            val payloadMsg = "Payload [${sbn.packageName}]: title=$title, text=$text, subText=$subText"
            Log.d(tag, payloadMsg)
            DebugLogStore.log("NavService", payloadMsg)
        }

        val cleanData = parser.parseMapsData(
            title = title,
            text = text,
            subText = subText,
            textLines = textLines,
            rightHandTraffic = rightHandTraffic,
            includeRerouting = sharedPrefs.getBoolean("reroute_alert_enabled", false)
        )
        if (cleanData.direction == NavDirection.UNKNOWN && !cleanData.isRerouting) return

        val wasInactive = activeNavigationPackage == null
        activeNavigationKey = sbn.key
        activeNavigationPackage = sbn.packageName
        lastActiveNavData = cleanData
        if (wasInactive) {
            tripStartTimeMs = System.currentTimeMillis()
            tripStartTotalMeters = parser.parseDistanceMeters(cleanData.totalDistance) ?: cleanData.distanceMeters ?: 0
        }

        val supportsHuamiIntents = bandConnectionMonitor.resolveActiveDeviceModel(sharedPrefs).supportsHuamiIntents
        if (wasInactive && supportsHuamiIntents && sharedPrefs.getBoolean("auto_mute_gadgetbridge", true)) {
            bandConnectionMonitor.getConnectedBandAddress()?.let { mac ->
                GadgetbridgeBridge.setAppAlertVibrationCount(this, mac, 0)
                mutedBandAddress = mac
            }
        }

        if (wasInactive && supportsHuamiIntents && sharedPrefs.getBoolean("disable_night_mode_nav", true)) {
            bandConnectionMonitor.getConnectedBandAddress()?.let { mac ->
                GadgetbridgeBridge.setNightMode(this, mac, GadgetbridgeBridge.NIGHT_MODE_OFF)
                nightModeBandAddress = mac
            }
        }

        val keepAwake = sharedPrefs.getBoolean("keep_display_awake_5s", false) &&
            !shouldRunZeppBridge(sharedPrefs)
        mainHandler.removeCallbacks(keepAwakeRunnable)
        if (keepAwake) {
            mainHandler.postDelayed(keepAwakeRunnable, KEEP_AWAKE_INTERVAL_MS)
        }

        val decision = updatePolicy.evaluate(
            current = cleanData,
            nowMs = System.currentTimeMillis(),
            vibrationEnabled = isVibrationEnabled,
            liveDistanceUpdates = isLiveDistanceEnabled,
            turnPulses = sharedPrefs.getInt("vibe_turn_pulses", 1),
            closePulses = sharedPrefs.getInt("vibe_close_pulses", 3),
            roundaboutPulses = sharedPrefs.getInt("vibe_roundabout_pulses", 2),
            arrivePulses = sharedPrefs.getInt("vibe_arrive_pulses", 3),
            hazardAlertsEnabled = sharedPrefs.getBoolean("hazard_alerts_enabled", false),
            hazardPulses = sharedPrefs.getInt("vibe_hazard_pulses", 2),
            rerouteAlertsEnabled = sharedPrefs.getBoolean("reroute_alert_enabled", false),
            reroutePulses = sharedPrefs.getInt("vibe_reroute_pulses", 2)
        )
        if (sharedPrefs.getBoolean("debug_mode", false)) {
            DebugLogStore.log("NavService", "Parsed=${cleanData.direction} dist=${cleanData.distance} lane=${cleanData.laneGuidance} hazard=${cleanData.hazardAlert} -> notify=${decision.shouldNotify} alert=${decision.shouldAlert} (${decision.reason})")
        }
        if (!decision.shouldNotify) {
            pushToZeppBridgeIfEnabled(sharedPrefs, cleanData, alert = false, alertCount = 0)
            return
        }

        val activeModel = bandConnectionMonitor.resolveActiveDeviceModel(sharedPrefs)
        RideStatsStore.recordTurn(sharedPrefs, activeModel.displayName)
        if (sharedPrefs.getBoolean("tts_voice_enabled", false)) {
            val vp = lastVoicePrompter ?: VoicePrompter(this).also { lastVoicePrompter = it }
            vp.speakTurn(cleanData)
        }

        pushToZeppBridgeIfEnabled(sharedPrefs, cleanData, alert = decision.shouldAlert, alertCount = decision.alertCount)
        pushToGadgetbridgeNavIfSupported(cleanData)
        if (sharedPrefs.getBoolean("direct_ble_enabled", false)) {
            DirectBleClient.pushIfEnabled(
                context = this,
                deviceModel = bandConnectionMonitor.resolveActiveDeviceModel(sharedPrefs),
                navData = cleanData,
                showRoadName = sharedPrefs.getBoolean("show_road_name", false),
                showEta = sharedPrefs.getBoolean("show_eta", false)
            )
        }

        val mac = mutedBandAddress
        if (decision.shouldAlert && mac != null) {
            // Sudden escalation: 1 pulse when far/200m, 3 pulses when very close (<=50m/NOW)
            val pulseCount = decision.alertCount.coerceAtLeast(1)
            mainHandler.removeCallbacks(remuteRunnable)
            GadgetbridgeBridge.setAppAlertVibrationCount(this, mac, pulseCount)
            mainHandler.postDelayed({
                notifier.clear()
                notifier.sendToBand(cleanData, alert = true)
                mainHandler.postDelayed(remuteRunnable, IMPORTANT_ALERT_REMUTE_MS)
            }, IMPORTANT_ALERT_PRE_DELAY_MS)
        } else {
            if (decision.shouldAlert) {
                notifier.clear()
            }
            notifier.sendToBand(cleanData, alert = decision.shouldAlert)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null || isServicePaused()) return
        if (isSupportedSource(sbn) && sbn.key == activeNavigationKey) {
            syncCurrentNavigation()
        }
    }

    private fun isSupportedSource(sbn: StatusBarNotification): Boolean {
        return MapsPackageMatcher.isSupportedNavigationSource(
            packageName = sbn.packageName,
            ownPackageName = packageName,
            notificationCategory = sbn.notification.category
        )
    }

    private fun isActiveNavigationNotification(sbn: StatusBarNotification): Boolean {
        val notification = sbn.notification
        val hasNavigationCategory = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            notification.category == Notification.CATEGORY_NAVIGATION
        val navigationLike = hasNavigationCategory || sbn.isOngoing
        return navigationLike && parseNavigation(sbn).direction != NavDirection.UNKNOWN
    }

    private fun parseNavigation(sbn: StatusBarNotification): NavData {
        val extras = sbn.notification.extras
        val rawText = extras.getCharSequence("android.text")?.toString().orEmpty()
        val bigText = extras.getCharSequence("android.bigText")?.toString().orEmpty()
        val rightHandTraffic = getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
            .getBoolean("right_hand_traffic", false)
        return parser.parseMapsData(
            title = extras.getCharSequence("android.title")?.toString().orEmpty(),
            text = if (bigText.length > rawText.length) bigText else rawText,
            subText = extras.getCharSequence("android.subText")?.toString().orEmpty(),
            textLines = extras.getCharSequenceArray("android.textLines")
                ?.map { it.toString() }
                ?.toTypedArray(),
            rightHandTraffic = rightHandTraffic
        )
    }

    private fun clearNavigation() {
        mainHandler.removeCallbacks(keepAwakeRunnable)
        mainHandler.removeCallbacks(remuteRunnable)
        mutedBandAddress?.let { mac ->
            GadgetbridgeBridge.setAppAlertVibrationCount(this, mac, 2)
            mutedBandAddress = null
        }
        nightModeBandAddress?.let { mac ->
            val restoreMode = getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
                .getString("night_mode_restore", GadgetbridgeBridge.NIGHT_MODE_SUNSET)
                ?: GadgetbridgeBridge.NIGHT_MODE_SUNSET
            GadgetbridgeBridge.setNightMode(this, mac, restoreMode)
            nightModeBandAddress = null
        }
        if (tripStartTimeMs > 0L) {
            val elapsed = System.currentTimeMillis() - tripStartTimeMs
            val activeModel = bandConnectionMonitor.resolveActiveDeviceModel(sharedPrefs)
            RideStatsStore.recordRideCompleted(sharedPrefs, elapsed, tripStartTotalMeters.toLong(), activeModel.displayName)
            tripStartTimeMs = 0L
            tripStartTotalMeters = 0
        }
        notifier.clear()
        stopZeppBridge()
        DirectBleClient.disconnect()
        lastVoicePrompter?.shutdown()
        lastVoicePrompter = null
        updatePolicy.reset()
        activeNavigationKey = null
        activeNavigationPackage = null
        lastActiveNavData = null
    }

    private fun shouldRunZeppBridge(sharedPrefs: android.content.SharedPreferences): Boolean {
        return sharedPrefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false) &&
            bandConnectionMonitor.isZeppOsCapable(sharedPrefs)
    }

    private fun pushToZeppBridgeIfEnabled(
        sharedPrefs: android.content.SharedPreferences,
        navData: NavData,
        alert: Boolean,
        alertCount: Int
    ) {
        if (!shouldRunZeppBridge(sharedPrefs)) {
            stopZeppBridge()
            return
        }
        val server = zeppLocalNavServer ?: ZeppLocalNavServer().also { zeppLocalNavServer = it }
        if (!server.isRunning) {
            server.start()
        }
        server.updateNavigation(
            navData = navData,
            showRoadName = sharedPrefs.getBoolean("show_road_name", false),
            showEta = sharedPrefs.getBoolean("show_eta", false),
            alert = alert,
            alertCount = alertCount
        )
    }

    private fun stopZeppBridge() {
        zeppLocalNavServer?.stop()
        zeppLocalNavServer = null
    }

    private fun pushToGadgetbridgeNavIfSupported(navData: NavData) {
        val deviceModel = bandConnectionMonitor.resolveActiveDeviceModel(sharedPrefs)
        if (!deviceModel.supportsGbNavigationIntent) return
        GadgetbridgeBridge.sendNavigationInfo(
            context = this,
            navData = navData,
            showRoadName = sharedPrefs.getBoolean("show_road_name", false),
            showEta = sharedPrefs.getBoolean("show_eta", false)
        )
    }

    companion object {
        private const val BAND_CONNECTION_SETTLE_MS = 750L
        private const val BAND_CACHE_TTL_MS = 15_000L
        private const val KEEP_AWAKE_INTERVAL_MS = 5_500L
        private const val IMPORTANT_ALERT_PRE_DELAY_MS = 150L
        private const val IMPORTANT_ALERT_REMUTE_MS = 1_500L
        private const val OTHER_APP_UNMUTE_MS = 2_500L
        private const val OTHER_APP_VIBRATION_COUNT = 4
    }
}
