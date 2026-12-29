package com.satvik.mibandnavigator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BandConnectionMonitorTest {
    @Test
    fun uiListsEveryDeclaredSupportedDeviceFamily() {
        assertEquals(
            listOf(
                "Mi Band 5",
                "Amazfit Band Series",
                "Mi Band 6",
                "Mi Band 4",
                "Mi Band 7",
                "Mi Band 8",
                "Mi Band 9",
                "Mi Band 10",
                "Mi Band 3"
            ),
            BandConnectionMonitor.supportedDeviceDisplayNames
        )
        BandConnectionMonitor.supportedDeviceDisplayNames.forEach { name ->
            assertTrue("Expected UI device $name to be accepted", BandConnectionMonitor.isSupportedBandName(name))
        }
    }

    @Test
    fun recognizesSupportedBandFamilies() {
        listOf(
            "Mi Band 4",
            "MI Smart Band 5",
            "Mi Smart Band 6",
            "Xiaomi Smart Band 7",
            "Xiaomi Smart Band 8",
            "Amazfit Band 5",
            "Amazfit Band 7",
            "Amazfit GTS 4",
            "Amazfit GTR 3",
            "HUAWEI WATCH FIT 2",
            "HUAWEI Band 8",
            "HONOR Band 7",
            "Redmi Watch 4",
            "Pebble Time",
            "InfiniTime PineTime",
            "Bangle.js 2",
            "Fossil Hybrid HR"
        ).forEach { name ->
            assertTrue("Expected $name to be supported", BandConnectionMonitor.isSupportedBandName(name))
        }
    }

    @Test
    fun rejectsUnrelatedBluetoothDevices() {
        listOf("Car Audio", "Wireless Earbuds", "Pixel Watch", "Mi Watch", "Unknown").forEach { name ->
            assertFalse("Expected $name to be rejected", BandConnectionMonitor.isSupportedBandName(name))
        }
    }

    @Test
    fun detectsBandDisplayProfileFromBluetoothName() {
        assertEquals(BandDisplayProfile.TINY_3, BandConnectionMonitor.detectProfileFromName("Mi Band 3"))
        assertEquals(BandDisplayProfile.COMPACT_4_5, BandConnectionMonitor.detectProfileFromName("Mi Band 4"))
        assertEquals(BandDisplayProfile.COMPACT_4_5, BandConnectionMonitor.detectProfileFromName("Mi Smart Band 5"))
        assertEquals(BandDisplayProfile.COMPACT_4_5, BandConnectionMonitor.detectProfileFromName("Amazfit Band 5"))
        assertEquals(BandDisplayProfile.MEDIUM_6, BandConnectionMonitor.detectProfileFromName("Mi Smart Band 6"))
        assertEquals(BandDisplayProfile.WIDE_7_8_9, BandConnectionMonitor.detectProfileFromName("Xiaomi Smart Band 7"))
        assertEquals(BandDisplayProfile.WIDE_7_8_9, BandConnectionMonitor.detectProfileFromName("Xiaomi Smart Band 8"))
        assertEquals(BandDisplayProfile.WIDE_7_8_9, BandConnectionMonitor.detectProfileFromName("Xiaomi Smart Band 9"))
        assertEquals(BandDisplayProfile.MEDIUM_6, BandConnectionMonitor.detectProfileFromName("Amazfit Band 7"))
        assertEquals(BandDisplayProfile.WIDE_7_8_9, BandConnectionMonitor.detectProfileFromName("Amazfit GTS 4"))
    }

    @Test
    fun detectsSpecificDeviceModelFromBluetoothName() {
        assertEquals(WatchDeviceModel.MI_BAND_3, BandConnectionMonitor.detectDeviceModelFromName("Mi Band 3"))
        assertEquals(WatchDeviceModel.MI_BAND_4, BandConnectionMonitor.detectDeviceModelFromName("Mi Smart Band 4"))
        assertEquals(WatchDeviceModel.MI_BAND_5, BandConnectionMonitor.detectDeviceModelFromName("Mi Smart Band 5"))
        assertEquals(WatchDeviceModel.MI_BAND_6, BandConnectionMonitor.detectDeviceModelFromName("Mi Smart Band 6"))
        assertEquals(WatchDeviceModel.MI_BAND_7, BandConnectionMonitor.detectDeviceModelFromName("Xiaomi Smart Band 7"))
        assertEquals(WatchDeviceModel.MI_BAND_8_9, BandConnectionMonitor.detectDeviceModelFromName("Xiaomi Smart Band 8"))
        assertEquals(WatchDeviceModel.MI_BAND_8_9, BandConnectionMonitor.detectDeviceModelFromName("Xiaomi Smart Band 10"))
        assertEquals(WatchDeviceModel.MI_BAND_8_9, BandConnectionMonitor.detectDeviceModelFromName("Xiaomi Smart Band 11"))
        assertEquals(WatchDeviceModel.BAND_PRO, BandConnectionMonitor.detectDeviceModelFromName("Xiaomi Smart Band 8 Pro"))
        assertEquals(WatchDeviceModel.AMAZFIT_BAND_7, BandConnectionMonitor.detectDeviceModelFromName("Amazfit Band 7"))
        assertEquals(WatchDeviceModel.AMAZFIT_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Amazfit GTS 4"))
        assertEquals(WatchDeviceModel.HUAWEI_WATCH_FIT_2, BandConnectionMonitor.detectDeviceModelFromName("HUAWEI WATCH FIT 2"))
        assertEquals(WatchDeviceModel.HUAWEI_BAND_WATCH, BandConnectionMonitor.detectDeviceModelFromName("HUAWEI Band 8"))
        assertEquals(WatchDeviceModel.HUAWEI_BAND_WATCH, BandConnectionMonitor.detectDeviceModelFromName("HUAWEI WATCH GT 4"))
        assertFalse(WatchDeviceModel.HUAWEI_WATCH_FIT_2.supportsHuamiIntents)
        assertTrue(WatchDeviceModel.MI_BAND_5.supportsHuamiIntents)
        assertEquals(WatchDeviceModel.HONOR_BAND_WATCH, BandConnectionMonitor.detectDeviceModelFromName("HONOR Band 7"))
        assertEquals(WatchDeviceModel.REDMI_XIAOMI_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Redmi Watch 4"))
        assertEquals(WatchDeviceModel.PEBBLE_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Pebble Time"))
        assertEquals(WatchDeviceModel.PEBBLE_ROUND, BandConnectionMonitor.detectDeviceModelFromName("Pebble Time Round"))
        assertEquals(WatchDeviceModel.PEBBLE_TIME_2, BandConnectionMonitor.detectDeviceModelFromName("Pebble Time 2"))
        assertEquals(WatchDeviceModel.PINETIME_WATCH, BandConnectionMonitor.detectDeviceModelFromName("InfiniTime"))
        assertEquals(WatchDeviceModel.BANGLE_JS, BandConnectionMonitor.detectDeviceModelFromName("Bangle.js 2"))
        assertEquals(WatchDeviceModel.FITBIT_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Fitbit Versa 3"))
        assertEquals(WatchDeviceModel.FITBIT_TRACKER, BandConnectionMonitor.detectDeviceModelFromName("Fitbit Charge 5"))
        assertTrue(BandConnectionMonitor.isSupportedBandName("Fitbit Inspire 3"))
        assertEquals(WatchDeviceModel.CMF_WATCH_PRO, BandConnectionMonitor.detectDeviceModelFromName("CMF Watch Pro 2"))
        assertEquals(WatchDeviceModel.GARMIN_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Garmin Forerunner 55"))
        assertEquals(WatchDeviceModel.XIAOMI_BAND_ACTIVE, BandConnectionMonitor.detectDeviceModelFromName("Redmi Smart Band Active"))
        assertEquals(WatchDeviceModel.AMAZFIT_BIP_MINI, BandConnectionMonitor.detectDeviceModelFromName("Amazfit Bip U Pro"))
        assertEquals(WatchDeviceModel.TIZEN_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Galaxy Watch Active2"))
        assertEquals(WatchDeviceModel.POLAR_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Polar Ignite 3"))
        assertEquals(WatchDeviceModel.WITHINGS_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Withings ScanWatch"))
        assertEquals(WatchDeviceModel.HAYLOU_MIBRO_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Haylou Solar Plus"))
        assertEquals(WatchDeviceModel.NOISE_BOAT_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Noise ColorFit Pro 4"))
        assertEquals(WatchDeviceModel.SUUNTO_COROS_WATCH, BandConnectionMonitor.detectDeviceModelFromName("Suunto Race"))
        assertEquals(WatchDeviceModel.FOSSIL_HYBRID, BandConnectionMonitor.detectDeviceModelFromName("Fossil Hybrid HR"))
    }

    @Test
    fun classifiesSupportedIncompatibleUnknownAndNonWearableDevices() {
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Mi Smart Band 5") is WatchDetectionResult.Supported)
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Mi Band 2") is WatchDetectionResult.KnownIncompatible)
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Amazfit Neo") is WatchDetectionResult.KnownIncompatible)
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Pixel Watch 2") is WatchDetectionResult.KnownIncompatible)
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Suunto Race") is WatchDetectionResult.Supported)
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Withings ScanWatch") is WatchDetectionResult.Supported)
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Nothing CMF Watch Pro") is WatchDetectionResult.Supported)
        assertTrue(BandConnectionMonitor.classifyConnectedDeviceName("Galaxy Buds2 Pro") is WatchDetectionResult.None)
    }
}
