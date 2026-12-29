package com.satvik.mibandnavigator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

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

    @Test
    fun cleanupSupersededUpdatesDeletesOlderCachedApksAndKeepsLatest() {
        val dir = createTempDirectory("updates-test").toFile()
        try {
            val oldApk = File(dir, "app-release-b46.apk").apply { writeText("old") }
            val tempApk = File(dir, "app-release-b47.apk.tmp").apply { writeText("tmp") }
            val latestApk = File(dir, "app-release-b47.apk").apply { writeText("new") }

            AppUpdater.cleanupSupersededUpdatesInDir(dir, latestBuildCode = 47L)

            assertFalse(oldApk.exists())
            assertFalse(tempApk.exists())
            assertTrue(latestApk.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun deleteCachedBuildDeletesSkippedApkAndTempFile() {
        val dir = createTempDirectory("skip-test").toFile()
        try {
            val apk = File(dir, "app-release-b96.apk").apply { writeText("apk") }
            val tmp = File(dir, "app-release-b96.apk.tmp").apply { writeText("tmp") }

            AppUpdater.deleteCachedBuildInDir(dir, 96L)

            assertFalse(apk.exists())
            assertFalse(tmp.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun dailyNotificationThrottleAllowsOncePerDayPerBuild() {
        val now = 1_700_000_000_000L
        assertFalse(
            AppUpdater.shouldNotifyWithinInterval(
                lastBuild = 96L,
                lastAtMs = now - 60_000L,
                buildCode = 96L,
                nowMs = now
            )
        )
        assertTrue(
            AppUpdater.shouldNotifyWithinInterval(
                lastBuild = 96L,
                lastAtMs = now - AppUpdater.DAILY_NOTIFY_INTERVAL_MS - 1L,
                buildCode = 96L,
                nowMs = now
            )
        )
        assertTrue(
            AppUpdater.shouldNotifyWithinInterval(
                lastBuild = 95L,
                lastAtMs = now - 1_000L,
                buildCode = 96L,
                nowMs = now
            )
        )
    }

    @Test
    fun parsesPrereleaseListAndSkipsDrafts() {
        val jsonArray = """
            [
              {
                "tag_name": "v1.25.0-beta2-b108",
                "draft": true,
                "prerelease": true,
                "assets": [
                  {
                    "name": "app-release.apk",
                    "browser_download_url": "https://example.com/draft.apk"
                  }
                ]
              },
              {
                "tag_name": "v1.24.4-beta1-b107",
                "draft": false,
                "prerelease": true,
                "assets": [
                  {
                    "name": "app-release.apk",
                    "browser_download_url": "https://example.com/beta1.apk"
                  }
                ]
              },
              {
                "tag_name": "v1.24.3-b105",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "app-release.apk",
                    "browser_download_url": "https://example.com/stable.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val latestIncludingPre = AppUpdater.parseReleaseListJson(jsonArray)
        assertEquals("1.24.4-beta1", latestIncludingPre?.versionName)
        assertEquals(107L, latestIncludingPre?.buildCode)
        assertTrue(latestIncludingPre?.isPrerelease == true)
    }
}
