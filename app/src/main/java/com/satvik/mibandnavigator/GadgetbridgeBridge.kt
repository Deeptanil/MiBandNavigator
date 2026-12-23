package com.satvik.mibandnavigator

import android.content.Context
import android.content.Intent

object GadgetbridgeBridge {
    private const val ACTION_SET_DEVICE_SETTING =
        "nodomain.freeyourgadget.gadgetbridge.action.SET_DEVICE_SETTING"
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
}
