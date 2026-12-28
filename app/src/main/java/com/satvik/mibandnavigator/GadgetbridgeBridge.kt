package com.satvik.mibandnavigator

import android.content.Context
import android.content.Intent

object GadgetbridgeBridge {
    private const val ACTION_SET_DEVICE_SETTING =
        "nodomain.freeyourgadget.gadgetbridge.action.SET_DEVICE_SETTING"
    private const val ACTION_NAVIGATION_INFO =
        "nodomain.freeyourgadget.gadgetbridge.NAVIGATION_INFO"
    private const val KEY_APP_ALERTS_VIBRATION_COUNT = "huami_vibration_count_app_alerts"
    private const val KEY_NIGHT_MODE = "night_mode"

    const val NIGHT_MODE_OFF = "off"
    const val NIGHT_MODE_SCHEDULED = "scheduled"
    const val NIGHT_MODE_SUNSET = "sunset"

    fun setAppAlertVibrationCount(context: Context, deviceAddress: String, count: Int) {
        val intent = Intent(ACTION_SET_DEVICE_SETTING).apply {
            putExtra("device", deviceAddress)
            putExtra("key", KEY_APP_ALERTS_VIBRATION_COUNT)
            putExtra("value", count)
        }
        context.sendBroadcast(intent)
    }

    fun setNightMode(context: Context, deviceAddress: String, mode: String) {
        val intent = Intent(ACTION_SET_DEVICE_SETTING).apply {
            putExtra("device", deviceAddress)
            putExtra("key", KEY_NIGHT_MODE)
            putExtra("value", mode)
        }
        context.sendBroadcast(intent)
    }

    fun sendNavigationInfo(
        context: Context,
        navData: NavData,
        showRoadName: Boolean,
        showEta: Boolean
    ) {
        val intent = Intent(ACTION_NAVIGATION_INFO).apply {
            putExtra("action", ArrowArt.formatTitle(navData))
            putExtra("direction", navData.direction.name)
            putExtra("roundabout_dir", navData.roundaboutDirection?.name ?: "")
            putExtra("exit_number", navData.exitNumber ?: 0)
            putExtra("distance", navData.distance)
            putExtra("eta", if (showEta) navData.eta else "")
            putExtra("road", if (showRoadName) navData.roadName else "")
        }
        context.sendBroadcast(intent)
    }
}
