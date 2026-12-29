package com.satvik.mibandnavigator

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

enum class BandDisplayProfile(
    val displayLabel: String,
    val shortLabel: String,
    val lineWidthChars: Int,
    val maxRoadLength: Int,
    val maxArrowLineLength: Int,
    val maxBoldLineLength: Int,
    val maxTotalLines: Int,
    val extraVerticalSpaces: Int,
    val supportsPixelTiles: Boolean,
    val previewWidthDp: Int,
    val previewHeightDp: Int
) {
    TINY_3(
        displayLabel = "Mi Band 3 (128×80)",
        shortLabel = "Band 3",
        lineWidthChars = 10,
        maxRoadLength = 8,
        maxArrowLineLength = 10,
        maxBoldLineLength = 10,
        maxTotalLines = 5,
        extraVerticalSpaces = 0,
        supportsPixelTiles = false,
        previewWidthDp = 116,
        previewHeightDp = 220
    ),
    COMPACT_4_5(
        displayLabel = "Mi Band 4 / 5 (126×294)",
        shortLabel = "Band 4/5",
        lineWidthChars = 11,
        maxRoadLength = 10,
        maxArrowLineLength = 10,
        maxBoldLineLength = 12,
        maxTotalLines = 11,
        extraVerticalSpaces = 0,
        supportsPixelTiles = true,
        previewWidthDp = 126,
        previewHeightDp = 294
    ),
    MEDIUM_6(
        displayLabel = "Mi Band 6 / Amazfit 7 (152×486)",
        shortLabel = "Band 6",
        lineWidthChars = 14,
        maxRoadLength = 13,
        maxArrowLineLength = 14,
        maxBoldLineLength = 14,
        maxTotalLines = 13,
        extraVerticalSpaces = 1,
        supportsPixelTiles = true,
        previewWidthDp = 142,
        previewHeightDp = 340
    ),
    WIDE_7_8_9(
        displayLabel = "Mi Band 7 / 8 / 9 (192×490)",
        shortLabel = "Band 7/8/9",
        lineWidthChars = 17,
        maxRoadLength = 16,
        maxArrowLineLength = 17,
        maxBoldLineLength = 17,
        maxTotalLines = 14,
        extraVerticalSpaces = 1,
        supportsPixelTiles = false,
        previewWidthDp = 164,
        previewHeightDp = 360
    )
}

enum class WatchDeviceModel(
    val prefValue: String,
    val displayName: String,
    val resolution: String,
    val profile: BandDisplayProfile,
    val previewWidthDp: Int,
    val previewHeightDp: Int,
    val cornerRadiusDp: Int,
    val hasTouchButton: Boolean,
    val supportsZeppOs: Boolean,
    val supportsHuamiIntents: Boolean,
    val supportsIdeographicSpace: Boolean,
    val supportsBoldBlocks: Boolean,
    val maxPayloadBytes: Int?,
    val supportsImageNotifications: Boolean = false,
    val supportsGbNavigationIntent: Boolean = false,
    val brand: String = "Universal",
    val supportTier: String = "GOOD",
    val supportRank: Int = 3,
    val supportsHazardSymbol: Boolean = false
) {
    AUTO("AUTO", "Auto-Detect", "Bluetooth", BandDisplayProfile.COMPACT_4_5, 126, 294, 42, true, false, true, true, true, null, brand = "Auto", supportTier = "AUTO", supportRank = 0),
    MI_BAND_5("MI_BAND_5", "Mi Band 5", "126×294", BandDisplayProfile.COMPACT_4_5, 126, 294, 42, true, false, true, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "FULL", supportRank = 1),
    AMAZFIT_BAND_5("AMAZFIT_BAND_5", "Amazfit Band 5", "126×294", BandDisplayProfile.COMPACT_4_5, 126, 294, 42, true, false, true, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "FULL", supportRank = 1),
    MI_BAND_4("MI_BAND_4", "Mi Band 4", "120×240", BandDisplayProfile.COMPACT_4_5, 120, 250, 26, true, false, true, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "HIGH", supportRank = 2),
    MI_BAND_6("MI_BAND_6", "Mi Band 6", "152×486", BandDisplayProfile.MEDIUM_6, 142, 340, 52, false, false, true, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "HIGH", supportRank = 2),
    MI_BAND_7("MI_BAND_7", "Mi Band 7", "192×490", BandDisplayProfile.WIDE_7_8_9, 164, 360, 56, false, true, true, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "HIGH", supportRank = 2, supportsHazardSymbol = true),
    AMAZFIT_BAND_7("AMAZFIT_BAND_7", "Amazfit Band 7", "198×368", BandDisplayProfile.MEDIUM_6, 166, 308, 32, false, true, false, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "HIGH", supportRank = 2, supportsHazardSymbol = true),
    MI_BAND_8_9("MI_BAND_8_9", "Mi Band 8 / 9 / 10+", "192×490", BandDisplayProfile.WIDE_7_8_9, 164, 360, 56, false, false, false, false, true, null, brand = "Xiaomi / Amazfit", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    BAND_PRO("BAND_PRO", "Band 7/8/9 Pro", "280×456", BandDisplayProfile.WIDE_7_8_9, 196, 320, 32, false, false, false, false, true, null, brand = "Xiaomi / Amazfit", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    AMAZFIT_WATCH("AMAZFIT_WATCH", "Amazfit GTS / GTR", "390×450", BandDisplayProfile.WIDE_7_8_9, 212, 260, 36, false, true, false, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "HIGH", supportRank = 2, supportsHazardSymbol = true),
    AMAZFIT_BIP_MINI("AMAZFIT_BIP_MINI", "Amazfit Bip / GTS Mini", "320×302", BandDisplayProfile.MEDIUM_6, 168, 220, 32, false, false, false, true, true, null, brand = "Xiaomi / Amazfit", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    XIAOMI_BAND_ACTIVE("XIAOMI_BAND_ACTIVE", "Xiaomi Band Active", "172×320", BandDisplayProfile.MEDIUM_6, 148, 276, 30, false, false, false, false, true, null, brand = "Xiaomi / Amazfit", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    CMF_WATCH_PRO("CMF_WATCH_PRO", "CMF Watch Pro (Nothing)", "410×502", BandDisplayProfile.WIDE_7_8_9, 198, 250, 34, false, false, false, false, true, null, brand = "CMF / Nothing", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    WEAR_OS_WATCH("WEAR_OS_WATCH", "Wear OS (Waze / OsmAnd / Mappls)", "450×450", BandDisplayProfile.WIDE_7_8_9, 186, 186, 93, false, false, false, false, true, null, supportsImageNotifications = true, brand = "Wear OS", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    TIZEN_WATCH("TIZEN_WATCH", "Samsung Galaxy Watch 3 / Active 2 (Tizen)", "360×360", BandDisplayProfile.WIDE_7_8_9, 182, 182, 91, false, false, false, false, true, null, supportsImageNotifications = true, brand = "Samsung (Tizen)", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    HAYLOU_MIBRO_WATCH("HAYLOU_MIBRO_WATCH", "Haylou / Mibro / Zeblaze", "240×280", BandDisplayProfile.MEDIUM_6, 162, 210, 32, false, false, false, false, true, null, brand = "Haylou / Mibro", supportTier = "GOOD", supportRank = 3),
    NOISE_BOAT_WATCH("NOISE_BOAT_WATCH", "Noise / boAt / Fire-Boltt", "240×280", BandDisplayProfile.COMPACT_4_5, 162, 210, 30, false, false, false, false, false, null, brand = "Noise / boAt", supportTier = "BASIC", supportRank = 4),
    POLAR_WATCH("POLAR_WATCH", "Polar (Ignite / Vantage / Pacer)", "240×240", BandDisplayProfile.COMPACT_4_5, 174, 174, 87, false, false, false, false, false, null, brand = "Polar", supportTier = "BASIC", supportRank = 4),
    WITHINGS_WATCH("WITHINGS_WATCH", "Withings ScanWatch", "OLED Subdial", BandDisplayProfile.TINY_3, 164, 164, 82, false, false, false, false, false, 64, brand = "Withings", supportTier = "BASIC", supportRank = 4),
    SUUNTO_COROS_WATCH("SUUNTO_COROS_WATCH", "Suunto / Coros", "240×240", BandDisplayProfile.TINY_3, 174, 174, 87, false, false, false, false, false, null, brand = "Suunto / Coros", supportTier = "BASIC", supportRank = 4),
    GARMIN_WATCH("GARMIN_WATCH", "Garmin (Forerunner / Instinct / Venu)", "240×240", BandDisplayProfile.COMPACT_4_5, 176, 176, 88, false, false, false, false, false, null, brand = "Garmin", supportTier = "BASIC", supportRank = 4),
    HUAWEI_WATCH_FIT_2("HUAWEI_WATCH_FIT_2", "Huawei Watch Fit 2", "336×480", BandDisplayProfile.WIDE_7_8_9, 186, 266, 34, false, false, false, false, true, null, supportsImageNotifications = true, supportsGbNavigationIntent = true, brand = "Huawei & Honor", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    HUAWEI_BAND_WATCH("HUAWEI_BAND_WATCH", "Huawei Band / Watch GT", "194×368", BandDisplayProfile.MEDIUM_6, 160, 304, 36, false, false, false, false, true, null, supportsImageNotifications = true, supportsGbNavigationIntent = true, brand = "Huawei & Honor", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    HONOR_BAND_WATCH("HONOR_BAND_WATCH", "Honor Band / Watch", "194×368", BandDisplayProfile.MEDIUM_6, 160, 304, 36, false, false, false, false, true, null, supportsImageNotifications = true, brand = "Huawei & Honor", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    REDMI_XIAOMI_WATCH("REDMI_XIAOMI_WATCH", "Redmi / Xiaomi Watch", "320×380", BandDisplayProfile.WIDE_7_8_9, 188, 240, 36, false, false, false, false, false, null, supportsImageNotifications = true, brand = "Xiaomi / Amazfit", supportTier = "GOOD", supportRank = 3, supportsHazardSymbol = true),
    PEBBLE_WATCH("PEBBLE_WATCH", "Pebble (Time / 2)", "144×168", BandDisplayProfile.COMPACT_4_5, 152, 196, 24, false, true, false, false, false, null, brand = "Pebble", supportTier = "HIGH", supportRank = 2),
    PEBBLE_ROUND("PEBBLE_ROUND", "Pebble Time Round", "180×180", BandDisplayProfile.COMPACT_4_5, 176, 176, 88, false, true, false, false, false, null, brand = "Pebble", supportTier = "HIGH", supportRank = 2),
    PEBBLE_TIME_2("PEBBLE_TIME_2", "Pebble Time 2", "200×228", BandDisplayProfile.MEDIUM_6, 168, 196, 26, false, true, false, false, false, null, brand = "Pebble", supportTier = "HIGH", supportRank = 2),
    PINETIME_WATCH("PINETIME_WATCH", "PineTime (InfiniTime)", "240×240", BandDisplayProfile.COMPACT_4_5, 168, 190, 28, false, false, false, false, false, 96, supportsGbNavigationIntent = true, brand = "Open-Source", supportTier = "GOOD", supportRank = 3),
    BANGLE_JS("BANGLE_JS", "Bangle.js", "176×176", BandDisplayProfile.COMPACT_4_5, 160, 190, 28, false, false, false, false, false, null, supportsGbNavigationIntent = true, brand = "Open-Source", supportTier = "HIGH", supportRank = 2, supportsHazardSymbol = true),
    FITBIT_WATCH("FITBIT_WATCH", "Fitbit Versa / Sense", "336×336", BandDisplayProfile.COMPACT_4_5, 176, 176, 34, false, false, false, false, false, null, brand = "Fitbit", supportTier = "BASIC", supportRank = 4),
    FITBIT_TRACKER("FITBIT_TRACKER", "Fitbit Charge / Inspire / Luxe", "126×256", BandDisplayProfile.TINY_3, 126, 240, 28, false, false, false, false, false, null, brand = "Fitbit", supportTier = "BASIC", supportRank = 4),
    FOSSIL_HYBRID("FOSSIL_HYBRID", "Fossil Hybrid HR", "240×240", BandDisplayProfile.COMPACT_4_5, 176, 196, 88, false, false, false, false, false, null, supportsGbNavigationIntent = true, brand = "Fossil", supportTier = "GOOD", supportRank = 3),
    MI_BAND_3("MI_BAND_3", "Mi Band 3", "128×80", BandDisplayProfile.TINY_3, 128, 168, 28, true, false, true, false, false, 80, brand = "Xiaomi / Amazfit", supportTier = "BASIC", supportRank = 4),
    GENERIC_WATCH("GENERIC_WATCH", "Other Watch (Skip BT Check)", "Universal", BandDisplayProfile.COMPACT_4_5, 148, 260, 32, false, false, false, false, true, null, brand = "Universal", supportTier = "UNIVERSAL", supportRank = 5)
}

enum class BandProfilePreference(val prefValue: String, val label: String) {
    AUTO("AUTO", "Auto"),
    COMPACT_4_5("COMPACT_4_5", "Band 4/5"),
    MEDIUM_6("MEDIUM_6", "Band 6"),
    WIDE_7_8_9("WIDE_7_8_9", "Band 7/8/9")
}

data class ConnectedBandInfo(
    val address: String,
    val name: String,
    val profile: BandDisplayProfile
)

sealed class WatchDetectionResult {
    data class Supported(val info: ConnectedBandInfo, val model: WatchDeviceModel) : WatchDetectionResult()
    data class KnownIncompatible(val name: String, val reason: String) : WatchDetectionResult()
    data class Unknown(val name: String) : WatchDetectionResult()
    data object None : WatchDetectionResult()
}

class BandConnectionMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val bluetoothManager = appContext.getSystemService(BluetoothManager::class.java)

    @SuppressLint("MissingPermission")
    fun isSupportedBandConnected(): Boolean = getConnectedBandAddress() != null

    fun isBandReadyForNavigation(prefs: SharedPreferences): Boolean {
        if (deviceModelPreferenceFromPrefs(prefs) != WatchDeviceModel.AUTO) return true
        return isSupportedBandConnected()
    }

    @SuppressLint("MissingPermission")
    fun getConnectedBandAddress(): String? = getConnectedBandInfo()?.address

    @SuppressLint("MissingPermission")
    fun getConnectedBandInfo(): ConnectedBandInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }

        val adapter = bluetoothManager?.adapter ?: return null
        if (!adapter.isEnabled) return null

        return try {
            val bondedNamesByAddress = adapter.bondedDevices.associate { device ->
                device.address to device.name.orEmpty()
            }

            bluetoothManager.getConnectedDevices(BluetoothProfile.GATT)
                .firstNotNullOfOrNull { device ->
                    val currentName = device.name.orEmpty()
                    val bondedName = bondedNamesByAddress[device.address].orEmpty()
                    val resolvedName = when {
                        isSupportedBandName(currentName) -> currentName
                        isSupportedBandName(bondedName) -> bondedName
                        else -> null
                    } ?: return@firstNotNullOfOrNull null

                    ConnectedBandInfo(
                        address = device.address,
                        name = resolvedName,
                        profile = detectProfileFromName(resolvedName)
                    )
                }
        } catch (_: SecurityException) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun detectConnectedWearable(): WatchDetectionResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return WatchDetectionResult.None
        }

        val adapter = bluetoothManager?.adapter ?: return WatchDetectionResult.None
        if (!adapter.isEnabled) return WatchDetectionResult.None

        return try {
            val bondedNamesByAddress = adapter.bondedDevices.associate { device ->
                device.address to device.name.orEmpty()
            }

            val connected = bluetoothManager.getConnectedDevices(BluetoothProfile.GATT)
            val candidates = connected.mapNotNull { device ->
                val name = device.name?.takeIf { it.isNotBlank() }
                    ?: bondedNamesByAddress[device.address]?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                device.address to name
            }

            candidates.firstNotNullOfOrNull { (addr, name) ->
                if (isSupportedBandName(name)) {
                    WatchDetectionResult.Supported(
                        info = ConnectedBandInfo(addr, name, detectProfileFromName(name)),
                        model = detectDeviceModelFromName(name)
                    )
                } else {
                    null
                }
            }?.let { return it }

            candidates.firstNotNullOfOrNull { (_, name) ->
                classifyKnownIncompatible(name)?.let { reason ->
                    WatchDetectionResult.KnownIncompatible(name, reason)
                }
            }?.let { return it }

            candidates.firstOrNull { (_, name) ->
                !isLikelyNonWearable(name)
            }?.let { (_, name) ->
                return WatchDetectionResult.Unknown(name)
            }

            WatchDetectionResult.None
        } catch (_: SecurityException) {
            WatchDetectionResult.None
        }
    }

    fun resolveActiveDeviceModel(prefs: SharedPreferences): WatchDeviceModel {
        val selected = deviceModelPreferenceFromPrefs(prefs)
        if (selected != WatchDeviceModel.AUTO) return selected
        val connectedName = getConnectedBandInfo()?.name
        return if (connectedName != null) {
            detectDeviceModelFromName(connectedName)
        } else {
            WatchDeviceModel.MI_BAND_5
        }
    }

    fun resolveActiveProfile(prefs: SharedPreferences): BandDisplayProfile {
        val selected = deviceModelPreferenceFromPrefs(prefs)
        if (selected != WatchDeviceModel.AUTO) return selected.profile
        return when (profilePreferenceFromPrefs(prefs)) {
            BandProfilePreference.AUTO -> getConnectedBandInfo()?.profile ?: BandDisplayProfile.COMPACT_4_5
            BandProfilePreference.COMPACT_4_5 -> BandDisplayProfile.COMPACT_4_5
            BandProfilePreference.MEDIUM_6 -> BandDisplayProfile.MEDIUM_6
            BandProfilePreference.WIDE_7_8_9 -> BandDisplayProfile.WIDE_7_8_9
        }
    }

    fun isZeppOsCapable(prefs: SharedPreferences): Boolean {
        val model = resolveActiveDeviceModel(prefs)
        if (model.supportsZeppOs) return true
        return resolveActiveProfile(prefs) == BandDisplayProfile.WIDE_7_8_9 &&
            model != WatchDeviceModel.MI_BAND_8_9 &&
            model != WatchDeviceModel.BAND_PRO
    }

    @SuppressLint("MissingPermission")
    fun getBondedBluetoothDeviceNames(): List<String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }
        val adapter = bluetoothManager?.adapter ?: return emptyList()
        return try {
            adapter.bondedDevices
                .mapNotNull { it.name?.trim()?.takeIf { n -> n.isNotEmpty() } }
                .distinct()
                .sorted()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    companion object {
        private const val PREF_BAND_PROFILE = "band_profile_mode"
        const val PREF_DEVICE_MODEL = "selected_device_model"

        internal val supportedDeviceDisplayNames = listOf(
            "Mi Band 5",
            "Amazfit Band Series",
            "Mi Band 6",
            "Mi Band 4",
            "Mi Band 7",
            "Mi Band 8",
            "Mi Band 9",
            "Mi Band 10",
            "Mi Band 3"
        )

        fun deviceModelPreferenceFromPrefs(prefs: SharedPreferences): WatchDeviceModel {
            val raw = prefs.getString(PREF_DEVICE_MODEL, WatchDeviceModel.AUTO.prefValue)
            return WatchDeviceModel.entries.firstOrNull { it.prefValue == raw } ?: WatchDeviceModel.AUTO
        }

        fun saveDeviceModelPreferenceToPrefs(prefs: SharedPreferences, model: WatchDeviceModel) {
            prefs.edit()
                .putString(PREF_DEVICE_MODEL, model.prefValue)
                .putString(
                    PREF_BAND_PROFILE,
                    when (model) {
                        WatchDeviceModel.AUTO -> BandProfilePreference.AUTO.prefValue
                        else -> when (model.profile) {
                            BandDisplayProfile.MEDIUM_6 -> BandProfilePreference.MEDIUM_6.prefValue
                            BandDisplayProfile.WIDE_7_8_9 -> BandProfilePreference.WIDE_7_8_9.prefValue
                            BandDisplayProfile.COMPACT_4_5, BandDisplayProfile.TINY_3 -> BandProfilePreference.COMPACT_4_5.prefValue
                        }
                    }
                )
                .apply()
        }

        internal fun detectDeviceModelFromName(name: String): WatchDeviceModel {
            val normalized = name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            return when {
                normalized.contains("watch fit") -> WatchDeviceModel.HUAWEI_WATCH_FIT_2
                normalized.contains("huawei") || normalized.contains("watch gt") -> WatchDeviceModel.HUAWEI_BAND_WATCH
                normalized.contains("honor") || normalized.contains("magicwatch") -> WatchDeviceModel.HONOR_BAND_WATCH
                normalized.contains("band active") -> WatchDeviceModel.XIAOMI_BAND_ACTIVE
                normalized.contains("redmi") || normalized.contains("poco watch") || normalized.contains("xiaomi watch") -> WatchDeviceModel.REDMI_XIAOMI_WATCH
                normalized.contains("pebble") && normalized.contains("round") -> WatchDeviceModel.PEBBLE_ROUND
                normalized.contains("pebble") && normalized.contains("time 2") -> WatchDeviceModel.PEBBLE_TIME_2
                normalized.contains("pebble") -> WatchDeviceModel.PEBBLE_WATCH
                normalized.contains("pinetime") || normalized.contains("infinitime") -> WatchDeviceModel.PINETIME_WATCH
                normalized.contains("bangle") -> WatchDeviceModel.BANGLE_JS
                normalized.contains("versa") || normalized.contains("sense") -> WatchDeviceModel.FITBIT_WATCH
                normalized.contains("fitbit") || normalized.contains("charge") || normalized.contains("inspire") || normalized.contains("luxe") -> WatchDeviceModel.FITBIT_TRACKER
                normalized.contains("fossil") -> WatchDeviceModel.FOSSIL_HYBRID
                normalized.contains("cmf watch") || normalized.contains("nothing watch") -> WatchDeviceModel.CMF_WATCH_PRO
                normalized.contains("galaxy watch 3") || normalized.contains("galaxy watch active") || normalized.contains("gear s3") -> WatchDeviceModel.TIZEN_WATCH
                normalized.contains("haylou") || normalized.contains("mibro") || normalized.contains("zeblaze") || normalized.contains("imilab") -> WatchDeviceModel.HAYLOU_MIBRO_WATCH
                normalized.contains("noise") || normalized.contains("colorfit") || normalized.contains("boat") || normalized.contains("fire boltt") -> WatchDeviceModel.NOISE_BOAT_WATCH
                normalized.contains("polar") -> WatchDeviceModel.POLAR_WATCH
                normalized.contains("withings") || normalized.contains("scanwatch") -> WatchDeviceModel.WITHINGS_WATCH
                normalized.contains("suunto") || normalized.contains("coros") -> WatchDeviceModel.SUUNTO_COROS_WATCH
                normalized.contains("garmin") || normalized.contains("forerunner") || normalized.contains("instinct") ||
                    normalized.contains("venu") || normalized.contains("vivoactive") -> WatchDeviceModel.GARMIN_WATCH
                normalized.contains("band") && normalized.contains("pro") -> WatchDeviceModel.BAND_PRO
                normalized.contains("amazfit") && (normalized.contains("bip u") || normalized.contains("bip 3") || normalized.contains("gts mini") || normalized.contains("gts 2 mini") || normalized.contains("gts 4 mini")) -> WatchDeviceModel.AMAZFIT_BIP_MINI
                normalized.contains("amazfit") && normalized.contains("band 7") -> WatchDeviceModel.AMAZFIT_BAND_7
                normalized.contains("amazfit") && normalized.contains("band 5") -> WatchDeviceModel.AMAZFIT_BAND_5
                normalized.contains("amazfit") && (
                    normalized.contains("gts") ||
                        normalized.contains("gtr") ||
                        normalized.contains("bip") ||
                        normalized.contains("t rex") ||
                        normalized.contains("balance") ||
                        normalized.contains("active") ||
                        normalized.contains("cheetah")
                    ) -> WatchDeviceModel.AMAZFIT_WATCH
                Regex("\\bband\\s*(\\d{2,}|[89])\\b").containsMatchIn(normalized) -> WatchDeviceModel.MI_BAND_8_9
                Regex("\\bband\\s*7\\b").containsMatchIn(normalized) -> WatchDeviceModel.MI_BAND_7
                Regex("\\bband\\s*6\\b").containsMatchIn(normalized) -> WatchDeviceModel.MI_BAND_6
                Regex("\\bband\\s*4\\b").containsMatchIn(normalized) -> WatchDeviceModel.MI_BAND_4
                Regex("\\bband\\s*3\\b").containsMatchIn(normalized) -> WatchDeviceModel.MI_BAND_3
                else -> WatchDeviceModel.MI_BAND_5
            }
        }

        fun profilePreferenceFromPrefs(prefs: SharedPreferences): BandProfilePreference {
            val raw = prefs.getString(PREF_BAND_PROFILE, BandProfilePreference.AUTO.prefValue)
            return BandProfilePreference.entries.firstOrNull { it.prefValue == raw } ?: BandProfilePreference.AUTO
        }

        fun saveProfilePreferenceToPrefs(prefs: SharedPreferences, pref: BandProfilePreference) {
            prefs.edit().putString(PREF_BAND_PROFILE, pref.prefValue).apply()
        }

        internal fun detectProfileFromName(name: String): BandDisplayProfile =
            detectDeviceModelFromName(name).profile

        internal fun classifyConnectedDeviceName(name: String, address: String = "00:00:00:00:00:00"): WatchDetectionResult {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return WatchDetectionResult.None
            if (isSupportedBandName(trimmed)) {
                return WatchDetectionResult.Supported(
                    info = ConnectedBandInfo(address, trimmed, detectProfileFromName(trimmed)),
                    model = detectDeviceModelFromName(trimmed)
                )
            }
            classifyKnownIncompatible(trimmed)?.let { reason ->
                return WatchDetectionResult.KnownIncompatible(trimmed, reason)
            }
            if (!isLikelyNonWearable(trimmed)) {
                return WatchDetectionResult.Unknown(trimmed)
            }
            return WatchDetectionResult.None
        }

        internal fun classifyKnownIncompatible(name: String): String? {
            val normalized = name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            return when {
                Regex("\\bmi\\s*(smart\\s*)?band\\s*(1|1s|2)\\b").containsMatchIn(normalized) ->
                    "No text notification display on Mi Band 1 / 1S / 2."
                normalized.contains("amazfit") && normalized.contains("neo") ->
                    "Amazfit Neo uses a segmented LCD that only shows icons/beeps and cannot display text."
                Regex("\\bredmi\\s*(smart\\s*)?band\\s*(1|pro)?\\b").containsMatchIn(normalized) &&
                    !normalized.contains("band 2") ->
                    "Redmi Band 1 uses a closed protocol without notification formatting support."
                normalized.contains("pixel watch") ||
                    normalized.contains("galaxy watch") ||
                    normalized.contains("wear os") ||
                    normalized.contains("ticwatch") ||
                    normalized.contains("oneplus watch") ||
                    normalized.contains("oppo watch") ->
                    "Runs Wear OS / native Google Maps — no companion bridge needed."
                normalized.contains("apple watch") ->
                    "Closed watchOS ecosystem (not compatible with Android)."
                else -> null
            }
        }

        internal fun isLikelyNonWearable(name: String): Boolean {
            val normalized = name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            return listOf(
                "airpods", "buds", "earbud", "headphone", "headset", "speaker",
                "soundbar", "car ", "car audio", "keyboard", "mouse", "controller",
                "jbl", "bose", "sony wh", "sony wf", "tv"
            ).any { normalized.contains(it) }
        }

        internal fun isSupportedBandName(name: String): Boolean {
            if (classifyKnownIncompatible(name) != null) return false
            val normalized = name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            return normalized.contains("mi band") ||
                normalized.contains("mi smart band") ||
                normalized.contains("xiaomi smart band") ||
                normalized.contains("huawei") ||
                normalized.contains("watch fit") ||
                normalized.contains("watch gt") ||
                normalized.contains("honor") ||
                normalized.contains("magicwatch") ||
                normalized.contains("redmi") ||
                normalized.contains("poco watch") ||
                normalized.contains("xiaomi watch") ||
                normalized.contains("pebble") ||
                normalized.contains("pinetime") ||
                normalized.contains("infinitime") ||
                normalized.contains("bangle") ||
                normalized.contains("fitbit") ||
                normalized.contains("versa") ||
                normalized.contains("sense") ||
                normalized.contains("inspire") ||
                normalized.contains("charge ") ||
                normalized.contains("luxe") ||
                normalized.contains("cmf watch") ||
                normalized.contains("nothing watch") ||
                normalized.contains("galaxy watch 3") ||
                normalized.contains("galaxy watch active") ||
                normalized.contains("gear s3") ||
                normalized.contains("haylou") ||
                normalized.contains("mibro") ||
                normalized.contains("zeblaze") ||
                normalized.contains("imilab") ||
                normalized.contains("noise") ||
                normalized.contains("colorfit") ||
                normalized.contains("boat") ||
                normalized.contains("fire boltt") ||
                normalized.contains("polar") ||
                normalized.contains("withings") ||
                normalized.contains("scanwatch") ||
                normalized.contains("suunto") ||
                normalized.contains("coros") ||
                normalized.contains("garmin") ||
                normalized.contains("forerunner") ||
                normalized.contains("instinct") ||
                normalized.contains("venu") ||
                normalized.contains("vivoactive") ||
                normalized.contains("band active") ||
                normalized.contains("fossil") ||
                (normalized.contains("amazfit") && (
                    normalized.contains("band") ||
                        normalized.contains("gts") ||
                        normalized.contains("gtr") ||
                        normalized.contains("bip") ||
                        normalized.contains("t rex") ||
                        normalized.contains("balance") ||
                        normalized.contains("active") ||
                        normalized.contains("cheetah")
                    ))
        }
    }
}
