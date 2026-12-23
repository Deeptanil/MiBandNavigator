package com.satvik.mibandnavigator

import android.app.Notification
import android.os.Build

internal object MapsPackageMatcher {
    private val knownNavigationPackages = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "net.osmand",
        "net.osmand.plus",
        "app.organicmaps",
        "com.mapswithme.maps.pro",
        "com.here.app.maps",
        "com.sygic.aura",
        "com.mmi.maps",
        "com.mappls.sdk.maps",
        "com.tomtom.gplay.navapp",
        "com.magiclane.magicEarth"
    )

    fun isSupportedNavigationSource(
        packageName: String?,
        ownPackageName: String,
        notificationCategory: String?,
        customPackageFilter: String = ""
    ): Boolean {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isEmpty() || pkg == ownPackageName) return false

        val lower = pkg.lowercase()
        if (lower in knownNavigationPackages) return true
        if (lower.endsWith(".apps.maps") || lower.contains(".apps.maps.")) return true

        val custom = customPackageFilter.trim().lowercase()
        if (custom.isNotEmpty() && lower.contains(custom)) return true

        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            notificationCategory == Notification.CATEGORY_NAVIGATION
    }
}
