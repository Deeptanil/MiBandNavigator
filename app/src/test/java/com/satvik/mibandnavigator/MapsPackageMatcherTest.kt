package com.satvik.mibandnavigator

import android.app.Notification
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsPackageMatcherTest {

    @Test
    fun matchesStockAndPatchedGoogleMapsPackages() {
        assertTrue(MapsPackageMatcher.isSupportedNavigationSource("com.google.android.apps.maps", "com.deeptanil.mibandnavigator", null))
        assertTrue(MapsPackageMatcher.isSupportedNavigationSource("app.revanced.android.apps.maps", "com.deeptanil.mibandnavigator", null))
        assertTrue(MapsPackageMatcher.isSupportedNavigationSource("com.google.android.apps.maps.mod", "com.deeptanil.mibandnavigator", null))
    }

    @Test
    fun matchesOtherNavigationAppsAndCustomFilter() {
        assertTrue(MapsPackageMatcher.isSupportedNavigationSource("com.waze", "com.deeptanil.mibandnavigator", null))
        assertTrue(MapsPackageMatcher.isSupportedNavigationSource("net.osmand.plus", "com.deeptanil.mibandnavigator", null))
        assertTrue(MapsPackageMatcher.isSupportedNavigationSource("com.mmi.maps", "com.deeptanil.mibandnavigator", null))
        assertTrue(MapsPackageMatcher.isSupportedNavigationSource("app.organicmaps", "com.deeptanil.mibandnavigator", null))
        assertTrue(
            MapsPackageMatcher.isSupportedNavigationSource(
                "com.custom.nav",
                "com.deeptanil.mibandnavigator",
                null,
                customPackageFilter = "custom.nav"
            )
        )
    }

    @Test
    fun ignoresOwnPackageAndUnrelatedPackages() {
        assertFalse(
            MapsPackageMatcher.isSupportedNavigationSource(
                "com.deeptanil.mibandnavigator",
                "com.deeptanil.mibandnavigator",
                Notification.CATEGORY_NAVIGATION
            )
        )
        assertFalse(MapsPackageMatcher.isSupportedNavigationSource("com.whatsapp", "com.deeptanil.mibandnavigator", null))
    }
}
