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
    val releaseNotes: String = ""
)

object AppUpdater {
    private val RELEASE_URLS = listOf(
        "https://api.github.com/repos/Deeptanil/WristNavigator/releases/latest",
        "https://api.github.com/repos/Deeptanil/MiBandNavigator/releases/latest"
    )
    private const val UPDATE_CHANNEL_ID = "app_update_channel"
    private const val UPDATE_NOTIFICATION_ID = 2001

    suspend fun checkForUpdate(context: Context): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val currentCode = getCurrentVersionCode(context)
        for (url in RELEASE_URLS) {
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
                    val release = parseReleaseJson(body) ?: continue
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

    internal fun parseReleaseJson(jsonText: String): AppUpdateInfo? {
        return try {
            val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")
                .find(jsonText)?.groupValues?.get(1)?.trim() ?: return null
            val buildMatch = Regex("-b(\\d+)$").find(tag) ?: return null
            val buildCode = buildMatch.groupValues[1].toLongOrNull() ?: return null
            val versionName = tag.removePrefix("v").substringBefore("-b")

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
                releaseNotes = notes
            )
        } catch (_: Exception) {
            null
        }
    }

    fun notifyUpdateAvailable(context: Context, update: AppUpdateInfo) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                UPDATE_CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when a new MiBand Navigator release is available"
            }
            manager.createNotificationChannel(channel)
        }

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
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("MiBand Navigator v${update.versionName} available")
            .setContentText("Tap to download and install")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(UPDATE_NOTIFICATION_ID, notification)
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
        val apkFile = File(File(context.cacheDir, "updates"), "app-release-b${update.buildCode}.apk")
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
