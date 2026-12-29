package com.satvik.mibandnavigator

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.util.UUID

/**
 * Optional Direct BLE GATT writer for open-source watches (Bangle.js Nordic UART Service
 * and PineTime InfiniTime Navigation Service) so users can receive turns without Gadgetbridge.
 * Disabled by default; adds zero overhead when off.
 */
object DirectBleClient {
    private val BANGLE_NUS_SERVICE = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")
    private val BANGLE_NUS_RX = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e")
    private val INFINITIME_NAV_SERVICE = UUID.fromString("00010000-78fc-48fe-8e23-433b3a1942d0")
    private val INFINITIME_NAV_NARRATIVE = UUID.fromString("00010002-78fc-48fe-8e23-433b3a1942d0")

    @Volatile
    private var activeGatt: BluetoothGatt? = null

    fun buildBangleUartPayload(navData: NavData, showRoadName: Boolean, showEta: Boolean): String {
        val json = JSONObject().apply {
            put("t", "nav")
            put("instr", navData.direction.name)
            put("dist", navData.distance)
            put("action", ArrowArt.formatTitle(navData).replace('\n', ' '))
            if (showRoadName && navData.roadName.isNotBlank()) put("road", navData.roadName)
            if (showEta && navData.eta.isNotBlank()) put("eta", navData.eta)
            navData.exitNumber?.let { put("exit", it) }
        }
        return "\u0010GB($json)\n"
    }

    @SuppressLint("MissingPermission")
    fun pushIfEnabled(
        context: Context,
        deviceModel: WatchDeviceModel,
        navData: NavData,
        showRoadName: Boolean,
        showEta: Boolean
    ) {
        if (deviceModel != WatchDeviceModel.BANGLE_JS && deviceModel != WatchDeviceModel.PINETIME_WATCH) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val btManager = context.getSystemService(BluetoothManager::class.java) ?: return
        val device = btManager.getConnectedDevices(BluetoothProfile.GATT).firstOrNull { d ->
            val n = d.name.orEmpty().lowercase()
            (deviceModel == WatchDeviceModel.BANGLE_JS && n.contains("bangle")) ||
                (deviceModel == WatchDeviceModel.PINETIME_WATCH && (n.contains("pinetime") || n.contains("infinitime")))
        } ?: return

        val payloadBytes = if (deviceModel == WatchDeviceModel.BANGLE_JS) {
            buildBangleUartPayload(navData, showRoadName, showEta).toByteArray(Charsets.UTF_8)
        } else {
            "${ArrowArt.formatTitle(navData)} ${navData.roadName}".trim().take(48).toByteArray(Charsets.UTF_8)
        }

        val existing = activeGatt
        if (existing != null && existing.device.address == device.address) {
            writeToGatt(existing, deviceModel, payloadBytes)
            return
        }

        existing?.close()
        activeGatt = device.connectGatt(context.applicationContext, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    gatt.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    gatt.close()
                    if (activeGatt == gatt) activeGatt = null
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    writeToGatt(gatt, deviceModel, payloadBytes)
                }
            }
        })
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun writeToGatt(gatt: BluetoothGatt, model: WatchDeviceModel, data: ByteArray) {
        val char = if (model == WatchDeviceModel.BANGLE_JS) {
            gatt.getService(BANGLE_NUS_SERVICE)?.getCharacteristic(BANGLE_NUS_RX)
        } else {
            gatt.getService(INFINITIME_NAV_SERVICE)?.getCharacteristic(INFINITIME_NAV_NARRATIVE)
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(char, data, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)
        } else {
            char.value = data
            char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            gatt.writeCharacteristic(char)
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        activeGatt?.close()
        activeGatt = null
    }
}
