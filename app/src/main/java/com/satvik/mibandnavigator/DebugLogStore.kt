package com.satvik.mibandnavigator

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebugLogStore {
    private const val MAX_ENTRIES = 250
    private val entries = ArrayDeque<String>(MAX_ENTRIES)
    private val lock = Any()

    fun log(tag: String, message: String) {
        val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "[$ts] $tag: $message"
        synchronized(lock) {
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            entries.addLast(line)
        }
    }

    fun getLines(): List<String> = synchronized(lock) { entries.toList() }

    fun clear() {
        synchronized(lock) { entries.clear() }
    }

    fun buildDiagnosticReport(context: Context, prefs: SharedPreferences): String {
        val monitor = BandConnectionMonitor(context)
        val activeModel = monitor.resolveActiveDeviceModel(prefs)
        val selectedModel = BandConnectionMonitor.deviceModelPreferenceFromPrefs(prefs)
        val zeppEnabled = prefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false)
        val style = ArrowArt.resolveCompatibleStyle(
            ArrowArt.styleFromPrefs(prefs),
            activeModel,
            activeModel.supportsZeppOs && zeppEnabled
        )
        val lines = getLines()
        return buildString {
            appendLine("=== Wrist Navigator Diagnostics ===")
            appendLine("App Version: ${AppUpdater.getCurrentVersionName(context)} (build ${AppUpdater.getCurrentVersionCode(context)})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) • ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Selected Watch: ${selectedModel.displayName} | Active: ${activeModel.displayName} (${activeModel.resolution}, ${activeModel.profile.shortLabel})")
            appendLine("Arrow Style: $style | Show Road: ${prefs.getBoolean("show_road_name", false)} | Show ETA: ${prefs.getBoolean("show_eta", false)} | Show Total Dist: ${prefs.getBoolean("show_total_distance", false)}")
            appendLine("Hazard Alerts: ${prefs.getBoolean("hazard_alerts_enabled", false)} | Direct BLE: ${prefs.getBoolean("direct_ble_enabled", false)} | Auto BT Trigger: ${prefs.getBoolean("auto_bt_trigger_enabled", false)}")
            appendLine("Service Paused: ${prefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false)} | Debug Mode: ${prefs.getBoolean("debug_mode", false)}")
            appendLine("Line Limits: width=${activeModel.profile.lineWidthChars}, roadMax=${activeModel.profile.maxRoadLength}, maxLines=${activeModel.profile.maxTotalLines}, maxBytes=${activeModel.maxPayloadBytes ?: "none"}")
            appendLine()
            appendLine("=== Recent Debug Logs (${lines.size}) ===")
            if (lines.isEmpty()) {
                appendLine("(No logs captured yet — enable Debug Mode and trigger a turn or Test Alert)")
            } else {
                lines.forEach { appendLine(it) }
            }
        }
    }

    fun buildGitHubIssueUrl(context: Context, prefs: SharedPreferences): String {
        val monitor = BandConnectionMonitor(context)
        val activeModel = monitor.resolveActiveDeviceModel(prefs)
        val style = ArrowArt.styleFromPrefs(prefs)
        val title = "[Layout/Bug] ${activeModel.displayName} (${activeModel.resolution}) - $style"
        val recentLogs = getLines().takeLast(25).joinToString("\n").ifBlank { "(none)" }
        val body = buildString {
            appendLine("**Watch Model:** ${activeModel.displayName} (${activeModel.resolution})")
            appendLine("**Arrow Style:** $style")
            appendLine("**App Version:** v${AppUpdater.getCurrentVersionName(context)} (build ${AppUpdater.getCurrentVersionCode(context)})")
            appendLine("**Android:** ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) / ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine()
            appendLine("**Describe the issue / screen alignment:**")
            appendLine("(Add a photo or note if text wrapped or clipped)")
            appendLine()
            appendLine("<details><summary>Recent Debug Logs</summary>")
            appendLine()
            appendLine("```")
            appendLine(recentLogs)
            appendLine("```")
            appendLine("</details>")
        }
        return "https://github.com/Deeptanil/WristNavigator/issues/new?labels=bug&title=${Uri.encode(title)}&body=${Uri.encode(body)}"
    }
}
