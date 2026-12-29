package com.satvik.mibandnavigator

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionName: String,
    val buildCode: Long,
    val downloadUrl: String,
    val releaseNotes: String = "",
    val isPrerelease: Boolean = false
)

object AppUpdater {
    private val RELEASE_URLS = listOf(
        "https://api.github.com/repos/Deeptanil/WristNavigator/releases/latest",
        "https://api.github.com/repos/Deeptanil/MiBandNavigator/releases/latest"
    )
    private val RELEASE_LIST_URLS = listOf(
        "https://api.github.com/repos/Deeptanil/WristNavigator/releases?per_page=10",
        "https://api.github.com/repos/Deeptanil/MiBandNavigator/releases?per_page=10"
    )
    private const val UPDATE_CHANNEL_ID = "app_update_channel"
    private const val UPDATE_NOTIFICATION_ID = 2001
    private const val UPDATE_READY_NOTIFICATION_ID = 2002
    private const val PREFS_NAME = "NavSettings"
    const val PREF_INCLUDE_PRERELEASES = "include_prerelease_updates"
    private const val PREF_SKIPPED_BUILD = "skipped_update_build"
    private const val PREF_LAST_NOTIFIED_BUILD = "last_update_notified_build"
    private const val PREF_LAST_NOTIFIED_AT = "last_update_notified_at_ms"
    private const val PREF_LAST_READY_BUILD = "last_update_ready_notified_build"
    private const val PREF_LAST_READY_AT = "last_update_ready_notified_at_ms"
    const val EXTRA_INSTALL_UPDATE_BUILD = "extra_install_update_build"
    const val DAILY_NOTIFY_INTERVAL_MS = 24 * 60 * 60 * 1000L

    fun isPrereleasesEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(PREF_INCLUDE_PRERELEASES, false)
    }

    suspend fun checkForUpdate(context: Context): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val currentCode = getCurrentVersionCode(context)
        val includePrereleases = isPrereleasesEnabled(context)
        val urls = if (includePrereleases) RELEASE_LIST_URLS else RELEASE_URLS
        for (url in urls) {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "WristNavigator-Android")
            }

            try {
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val release = if (includePrereleases) {
                        parseReleaseListJson(body)
                    } else {
                        parseReleaseJson(body)
                    } ?: continue
                    return@withContext if (release.buildCode > currentCode) release else null
                }
            } catch (_: Exception) {
                // Try fallback repo URL
            } finally {
                connection.disconnect()
            }
        }
        null
    }

    fun getCurrentVersionCode(context: Context): Long {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return PackageInfoCompat.getLongVersionCode(info)
    }

    fun getCurrentVersionName(context: Context): String {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return info.versionName ?: "1.0.0"
    }

    internal fun parseReleaseListJson(jsonArrayText: String): AppUpdateInfo? {
        return splitTopLevelJsonObjects(jsonArrayText)
            .mapNotNull { parseReleaseJson(it) }
            .maxByOrNull { it.buildCode }
    }

    private fun splitTopLevelJsonObjects(jsonArrayText: String): List<String> {
        val results = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var objStart = -1
        for (i in jsonArrayText.indices) {
            val c = jsonArrayText[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (inString) continue
            if (c == '{') {
                if (depth == 0) objStart = i
                depth++
            } else if (c == '}' && depth > 0) {
                depth--
                if (depth == 0 && objStart >= 0) {
                    results.add(jsonArrayText.substring(objStart, i + 1))
                    objStart = -1
                }
            }
        }
        return results
    }

    internal fun parseReleaseJson(jsonText: String): AppUpdateInfo? {
        return try {
            val isDraft = Regex("\"draft\"\\s*:\\s*(true|false)")
                .find(jsonText)?.groupValues?.get(1) == "true"
            if (isDraft) return null

            val isPrerelease = Regex("\"prerelease\"\\s*:\\s*(true|false)")
                .find(jsonText)?.groupValues?.get(1) == "true"

            val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")
                .find(jsonText)?.groupValues?.get(1)?.trim() ?: return null
            val buildMatch = Regex("-b(\\d+)$").find(tag) ?: return null
            val buildCode = buildMatch.groupValues[1].toLongOrNull() ?: return null
            val versionName = tag.removePrefix("v").replace(Regex("-b\\d+$"), "")

            val assetUrls = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"")
                .findAll(jsonText)
                .map { it.groupValues[1] }
                .toList()

            val apkUrl = assetUrls.firstOrNull { it.endsWith("/app-release.apk") }
                ?: assetUrls.firstOrNull { it.endsWith(".apk") && !it.contains("unsigned") }
                ?: return null

            val notes = Regex("\"body\"\\s*:\\s*\"([^\"]*)\"")
                .find(jsonText)?.groupValues?.get(1)?.trim().orEmpty()

            AppUpdateInfo(
                versionName = versionName,
                buildCode = buildCode,
                downloadUrl = apkUrl,
                releaseNotes = notes,
                isPrerelease = isPrerelease
            )
        } catch (_: Exception) {
            null
        }
    }

    fun isVersionSkipped(context: Context, buildCode: Long): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(PREF_SKIPPED_BUILD, -1L) == buildCode
    }

    fun skipUpdate(context: Context, buildCode: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(PREF_SKIPPED_BUILD, buildCode).apply()
        deleteCachedBuildInDir(File(context.cacheDir, "updates"), buildCode)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(UPDATE_NOTIFICATION_ID)
        manager.cancel(UPDATE_READY_NOTIFICATION_ID)
    }

    internal fun deleteCachedBuildInDir(updatesDir: File, buildCode: Long) {
        if (!updatesDir.exists()) return
        File(updatesDir, "app-release-b$buildCode.apk").delete()
        File(updatesDir, "app-release-b$buildCode.apk.tmp").delete()
    }

    fun shouldNotifyAvailable(context: Context, buildCode: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return shouldNotifyWithinInterval(
            lastBuild = prefs.getLong(PREF_LAST_NOTIFIED_BUILD, -1L),
            lastAtMs = prefs.getLong(PREF_LAST_NOTIFIED_AT, 0L),
            buildCode = buildCode,
            nowMs = nowMs
        )
    }

    fun shouldNotifyReady(context: Context, buildCode: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return shouldNotifyWithinInterval(
            lastBuild = prefs.getLong(PREF_LAST_READY_BUILD, -1L),
            lastAtMs = prefs.getLong(PREF_LAST_READY_AT, 0L),
            buildCode = buildCode,
            nowMs = nowMs
        )
    }

    internal fun shouldNotifyWithinInterval(
        lastBuild: Long,
        lastAtMs: Long,
        buildCode: Long,
        nowMs: Long,
        intervalMs: Long = DAILY_NOTIFY_INTERVAL_MS
    ): Boolean {
        if (lastBuild != buildCode) return true
        return (nowMs - lastAtMs) >= intervalMs
    }

    private fun ensureUpdateChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                UPDATE_CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when a new Wrist Navigator release is available or ready to install"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun notifyUpdateAvailable(context: Context, update: AppUpdateInfo) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureUpdateChannel(manager)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(PREF_LAST_NOTIFIED_BUILD, update.buildCode)
            .putLong(PREF_LAST_NOTIFIED_AT, System.currentTimeMillis())
            .apply()

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Wrist Navigator v${update.versionName} available")
            .setContentText("Downloading update in the background...")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(UPDATE_NOTIFICATION_ID, notification)
    }

    fun notifyUpdateReady(context: Context, update: AppUpdateInfo) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureUpdateChannel(manager)
        // Remove the older "available / downloading" notification before showing "ready to install"
        manager.cancel(UPDATE_NOTIFICATION_ID)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(PREF_LAST_READY_BUILD, update.buildCode)
            .putLong(PREF_LAST_READY_AT, System.currentTimeMillis())
            .apply()

        val installIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_INSTALL_UPDATE_BUILD, update.buildCode)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1,
            installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Wrist Navigator v${update.versionName} ready to install")
            .setContentText("Tap to open the Android installer")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(UPDATE_READY_NOTIFICATION_ID, notification)
    }

    fun cleanupAppliedUpdates(context: Context) {
        val currentCode = getCurrentVersionCode(context)
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) return
        updatesDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".tmp")) {
                file.delete()
                return@forEach
            }
            val cachedBuild = parseCachedBuildCode(file.name)
            if (cachedBuild == null || cachedBuild <= currentCode) {
                file.delete()
            }
        }
    }

    fun cleanupSupersededUpdates(context: Context, latestBuildCode: Long) {
        cleanupSupersededUpdatesInDir(File(context.cacheDir, "updates"), latestBuildCode)
    }

    internal fun cleanupSupersededUpdatesInDir(updatesDir: File, latestBuildCode: Long) {
        if (!updatesDir.exists()) return
        updatesDir.listFiles()?.forEach { file ->
            val cachedBuild = parseCachedBuildCode(file.name)
            if (cachedBuild == null || cachedBuild != latestBuildCode) {
                file.delete()
            }
        }
    }

    fun isUpdateCached(context: Context, update: AppUpdateInfo): Boolean {
        val apkFile = File(File(context.cacheDir, "updates"), "app-release-b${update.buildCode}.apk")
        return apkFile.exists() && apkFile.length() > 0L
    }

    fun installCachedUpdate(context: Context, update: AppUpdateInfo): Boolean {
        return installCachedBuild(context, update.buildCode)
    }

    fun installCachedBuild(context: Context, buildCode: Long): Boolean {
        val apkFile = File(File(context.cacheDir, "updates"), "app-release-b$buildCode.apk")
        if (!apkFile.exists() || apkFile.length() <= 0L) return false
        launchInstaller(context, apkFile)
        return true
    }

    internal fun parseCachedBuildCode(fileName: String): Long? =
        Regex("^app-release-b(\\d+)\\.apk$").find(fileName)?.groupValues?.get(1)?.toLongOrNull()

    suspend fun downloadAndInstall(
        context: Context,
        update: AppUpdateInfo,
        autoLaunchInstaller: Boolean = true,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "app-release-b${update.buildCode}.apk")

        // Reuse already-downloaded APK for this exact build instead of re-downloading
        if (apkFile.exists() && apkFile.length() > 0L) {
            onProgress(1f)
            if (autoLaunchInstaller) {
                withContext(Dispatchers.Main) {
                    launchInstaller(context, apkFile)
                }
            }
            return@withContext true
        }

        // Remove older cached APKs or incomplete temp files before downloading
        updatesDir.listFiles()?.forEach { it.delete() }
        val tempFile = File(updatesDir, "app-release-b${update.buildCode}.apk.tmp")

        val connection = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
        }

        try {
            if (connection.responseCode !in 200..299) return@withContext false
            val totalBytes = connection.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            val buffer = ByteArray(8192)

            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / totalBytes).coerceIn(0f, 1f))
                    }
                }
            }

            if (!tempFile.renameTo(apkFile)) {
                tempFile.copyTo(apkFile, overwrite = true)
                tempFile.delete()
            }

            if (autoLaunchInstaller) {
                withContext(Dispatchers.Main) {
                    launchInstaller(context, apkFile)
                }
            }
            true
        } catch (_: Exception) {
            tempFile.delete()
            apkFile.delete()
            false
        } finally {
            connection.disconnect()
        }
    }

    private fun launchInstaller(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }
}
