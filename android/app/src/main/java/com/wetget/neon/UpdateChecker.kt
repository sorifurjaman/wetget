package com.wetget.neon

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersion: String,
    val apkUrl: String,
    val isNewer: Boolean,
)

object UpdateChecker {
    private const val RELEASES_API =
        "https://api.github.com/repos/sorifurjaman/wetget/releases/latest"

    fun getCurrentVersionName(context: Context): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    fun checkLatestRelease(context: Context): AppUpdateInfo? {
        return try {
            val jsonStr = httpGetString(RELEASES_API) ?: return null
            val obj = JSONObject(jsonStr)
            val tag = obj.optString("tag_name", "").trim()
            val latestClean = tag.removePrefix("v").removePrefix("V")
            if (latestClean.isEmpty()) return null

            val assets = obj.optJSONArray("assets") ?: return null
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    if (apkUrl.isNotEmpty()) break
                }
            }
            if (apkUrl.isNullOrEmpty()) return null

            val currentClean = getCurrentVersionName(context)
                .removePrefix("v").removePrefix("V")
            val isNewer = compareVersions(latestClean, currentClean) > 0
            AppUpdateInfo(latestClean, apkUrl, isNewer)
        } catch (_: Exception) {
            null
        }
    }

    fun downloadAndInstall(context: Context, apkUrl: String): Boolean {
        return try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "wetget-update.apk")

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "WetgetNeonAndroid/1.1")
            }
            if (conn.responseCode !in 200..299) return false

            conn.inputStream.use { input ->
                apkFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
                return true
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun compareVersions(a: String, b: String): Int {
        val partsA = a.split(".").map { it.toIntOrNull() ?: 0 }
        val partsB = b.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun httpGetString(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "WetgetNeonAndroid/1.1")
        }
        return conn.useInputStreamIfOk()
    }

    private fun HttpURLConnection.useInputStreamIfOk(): String? {
        return try {
            if (responseCode in 200..299) {
                inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            disconnect()
        }
    }
}
