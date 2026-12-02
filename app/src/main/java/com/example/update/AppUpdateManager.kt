package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val publishedDate: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long?,
    val releasePageUrl: String
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckState
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object AppUpdateManager {
    private const val TAG = "AppUpdateManager"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/achmadriandi/NusaTaksi/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/achmadriandi/NusaTaksi/releases"
    const val EXPECTED_FIREBASE_SHA1 =
        "33:62:14:A4:A9:B2:06:8A:F3:05:01:C4:C3:02:44:9C:45:B2:E9:3E"

    suspend fun checkForUpdates(): UpdateCheckState = withContext(Dispatchers.IO) {
        val currentVersion = BuildConfig.VERSION_NAME
        var connection: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "NusaTaksi-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = connection.responseCode
            if (code == 404) {
                return@withContext UpdateCheckState.UpToDate(
                    currentVersion = currentVersion,
                    latestVersion = currentVersion
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckState.Error(
                    "Gagal memeriksa pembaruan (HTTP $code)."
                )
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)

            val tagName = json.optString("tag_name").trim()
            val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
            val releaseTitle = json.optString("name").ifBlank { "NusaTaksi $tagName" }
            val releaseNotes = json.optString("body").ifBlank {
                "Pembaruan performa, perbaikan bug, dan peningkatan stabilitas aplikasi."
            }
            val publishedRaw = json.optString("published_at").take(10)
            val htmlUrl = json.optString("html_url").ifBlank { RELEASES_PAGE_URL }

            var apkUrl: String? = null
            var apkSize: Long? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name")
                    if (assetName.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        apkSize = asset.optLong("size", 0L).takeIf { it > 0L }
                        break
                    }
                }
            }

            val releaseInfo = AppReleaseInfo(
                tagName = tagName.ifBlank { "v$remoteVersion" },
                versionName = remoteVersion.ifBlank { currentVersion },
                title = releaseTitle,
                notes = releaseNotes,
                publishedDate = publishedRaw,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                releasePageUrl = htmlUrl
            )

            if (remoteVersion.isNotBlank() && isRemoteNewer(remoteVersion, currentVersion)) {
                UpdateCheckState.UpdateAvailable(releaseInfo)
            } else {
                UpdateCheckState.UpToDate(
                    currentVersion = currentVersion,
                    latestVersion = remoteVersion.ifBlank { currentVersion }
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Update check failed: ${e.message}")
            UpdateCheckState.Error("Tidak dapat terhubung ke server pembaruan. Cek koneksi internet Anda.")
        } finally {
            connection?.disconnect()
        }
    }

    fun isRemoteNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionSegments(remoteVersion)
        val currentParts = parseVersionSegments(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return remoteVersion != currentVersion && remoteVersion.isNotBlank()
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionSegments(version: String): List<Int> {
        return Regex("\\d+")
            .findAll(version)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
    }

    fun openDownloadPage(context: Context, release: AppReleaseInfo?): Boolean {
        val targetUrl = release?.apkDownloadUrl ?: release?.releasePageUrl ?: RELEASES_PAGE_URL
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open update URL: $targetUrl", e)
            false
        }
    }

    @Suppress("DEPRECATION")
    fun getApkSigningSha1(context: Context): String {
        return try {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo
                val signatures = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                signatures?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                info.signatures?.firstOrNull()?.toByteArray()
            }

            if (certBytes == null) return "Tidak terdeteksi"
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { byte -> "%02X".format(byte) }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read APK SHA-1", e)
            "Tidak terdeteksi"
        }
    }

    fun formatSizeMb(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format("%.1f MB", mb)
    }
}
