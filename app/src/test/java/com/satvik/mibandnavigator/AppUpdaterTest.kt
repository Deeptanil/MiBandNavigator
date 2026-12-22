package com.satvik.mibandnavigator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun parsesSignedReleaseAssetAndBuildNumber() {
        val json = """
            {
              "tag_name": "v1.4.0-b12",
              "body": "In-app auto updater",
              "assets": [
                {
                  "name": "app-release.apk",
                  "browser_download_url": "https://github.com/Deeptanil/MiBandNavigator/releases/download/v1.4.0-b12/app-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdater.parseReleaseJson(json)
        assertEquals("1.4.0", parsed?.versionName)
        assertEquals(12L, parsed?.buildCode)
        assertEquals(
            "https://github.com/Deeptanil/MiBandNavigator/releases/download/v1.4.0-b12/app-release.apk",
            parsed?.downloadUrl
        )
    }

    @Test
    fun ignoresUnsignedOnlyRelease() {
        val json = """
            {
              "tag_name": "v1.3.1-b6",
              "assets": [
                {
                  "name": "app-release-unsigned.apk",
                  "browser_download_url": "https://example.com/app-release-unsigned.apk"
                }
              ]
            }
        """.trimIndent()

        assertNull(AppUpdater.parseReleaseJson(json))
    }

    @Test
    fun parsesCachedApkBuildCode() {
        assertEquals(16L, AppUpdater.parseCachedBuildCode("app-release-b16.apk"))
        assertNull(AppUpdater.parseCachedBuildCode("app-release-b16.apk.tmp"))
        assertNull(AppUpdater.parseCachedBuildCode("other.apk"))
    }
}
