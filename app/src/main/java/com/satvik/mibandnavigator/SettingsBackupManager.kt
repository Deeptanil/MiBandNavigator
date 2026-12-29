package com.satvik.mibandnavigator

import android.content.SharedPreferences
import org.json.JSONObject

object SettingsBackupManager {
    private const val SCHEMA_VERSION = 1

    private val booleanKeys = listOf(
        "compact_mode",
        "bold_block_arrows",
        "pixel_tile_arrows",
        "zepp_mini_app_arrows",
        "image_notif_arrows",
        "show_road_name",
        "show_eta",
        "show_total_distance",
        "hazard_alerts_enabled",
        "direct_ble_enabled",
        "auto_bt_trigger_enabled",
        "widget_show_watch",
        "widget_show_test_btn",
        "widget_compact",
        "reroute_alert_enabled",
        "tts_voice_enabled",
        "developer_options_enabled",
        "custom_tuner_enabled",
        "right_hand_traffic",
        "vibrate_turn",
        "auto_mute_gadgetbridge",
        "disable_night_mode_nav",
        "live_distance_updates",
        "keep_display_awake_5s",
        "keep_awake_near_turn_only",
        "nav_paused",
        "debug_mode",
        ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED
    )

    private val stringKeys = listOf(
        BandConnectionMonitor.PREF_DEVICE_MODEL,
        "night_mode_restore",
        "auto_bt_trigger_device",
        "hazard_symbol_mode"
    )

    private val intKeys = listOf(
        "vibe_turn_pulses",
        "vibe_roundabout_pulses",
        "vibe_close_pulses",
        "vibe_arrive_pulses",
        "vibe_hazard_pulses",
        "vibe_reroute_pulses",
        "custom_line_width",
        "custom_max_road_len",
        "custom_max_lines"
    )

    fun exportToJson(prefs: SharedPreferences): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        val settings = JSONObject()
        booleanKeys.forEach { key ->
            if (prefs.contains(key)) {
                settings.put(key, prefs.getBoolean(key, false))
            }
        }
        stringKeys.forEach { key ->
            prefs.getString(key, null)?.let { settings.put(key, it) }
        }
        intKeys.forEach { key ->
            if (prefs.contains(key)) {
                settings.put(key, prefs.getInt(key, 1))
            }
        }
        root.put("settings", settings)
        return root.toString(2)
    }

    fun importFromJson(prefs: SharedPreferences, json: String): Result<Int> = runCatching {
        val root = JSONObject(json)
        val settings = root.optJSONObject("settings") ?: root
        val editor = prefs.edit()
        var restoredCount = 0

        booleanKeys.forEach { key ->
            if (settings.has(key) && settings.opt(key) is Boolean) {
                editor.putBoolean(key, settings.getBoolean(key))
                restoredCount++
            }
        }
        stringKeys.forEach { key ->
            if (settings.has(key) && settings.opt(key) is String) {
                editor.putString(key, settings.getString(key))
                restoredCount++
            }
        }
        intKeys.forEach { key ->
            if (settings.has(key) && settings.opt(key) is Number) {
                editor.putInt(key, settings.getInt(key).coerceIn(0, 5))
                restoredCount++
            }
        }

        editor.apply()
        restoredCount
    }
}
