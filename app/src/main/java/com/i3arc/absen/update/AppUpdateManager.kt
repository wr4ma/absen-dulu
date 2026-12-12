package com.i3arc.absen.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.i3arc.absen.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String
)

data class AppRemoteAccessStatus(
    val isClosed: Boolean,
    val title: String,
    val message: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

class AppUpdateManager(private val context: Context) {

    companion object {
        const val VERSION_JSON_URL =
            "https://raw.githubusercontent.com/wr4ma/absen-dulu/main/released/version.json"
        const val APP_STATUS_JSON_URL =
            "https://raw.githubusercontent.com/wr4ma/absen-dulu/main/released/app-status.json"
        const val DEFAULT_APK_URL =
            "https://raw.githubusercontent.com/wr4ma/absen-dulu/main/released/app-debug.apk"
        const val DEFAULT_CLOSED_TITLE = "Aplikasi Ditutup Sementara"
        const val DEFAULT_CLOSED_MESSAGE =
            "Aplikasi sedang ditutup sementara untuk pemeliharaan atau penyesuaian operasional. Silakan coba beberapa saat lagi."
    }

    private fun parseClosedStatusFromJson(json: JSONObject): AppRemoteAccessStatus? {
        val explicitlyClosed = when {
            json.has("appClosed") -> json.optBoolean("appClosed", false)
            json.has("isClosed") -> json.optBoolean("isClosed", false)
            json.has("maintenance") -> json.optBoolean("maintenance", false)
            json.has("appOpen") -> !json.optBoolean("appOpen", true)
            json.has("enabled") -> !json.optBoolean("enabled", true)
            json.has("status") -> {
                val raw = json.optString("status", "").trim().lowercase()
                raw == "closed" || raw == "off" || raw == "maintenance" || raw == "disabled"
            }
            else -> return null
        }
        val title = json.optString("closedTitle", json.optString("title", DEFAULT_CLOSED_TITLE))
            .ifBlank { DEFAULT_CLOSED_TITLE }
        val message = json.optString("closedMessage", json.optString("message", DEFAULT_CLOSED_MESSAGE))
            .ifBlank { DEFAULT_CLOSED_MESSAGE }
        return AppRemoteAccessStatus(
            isClosed = explicitlyClosed,
            title = title,
            message = message
        )
    }

    private fun parseReleaseInfo(body: String): AppReleaseInfo {
        return try {
            val json = JSONObject(body)
            val remoteCode = json.optInt("versionCode", 0)
            val remoteName = json.optString("versionName", "1.0.$remoteCode")
                .ifBlank { "1.0.$remoteCode" }
            val apkUrl = json.optString("apkUrl", DEFAULT_APK_URL)
                .ifBlank { DEFAULT_APK_URL }
            val changelog = json.optString("changelog", "Pembaruan aplikasi tersedia.")
                .ifBlank { "Pembaruan aplikasi tersedia." }
            AppReleaseInfo(
                versionCode = remoteCode,
                versionName = remoteName,
                apkUrl = apkUrl,
                changelog = changelog
            )
        } catch (e: JSONException) {
            if (!body.contains("versionCode") && !body.contains("versionName")) {
                throw e
            }
            val codeMatch = Regex(""""versionCode"\s*:\s*(\d+)""").find(body)
            val nameMatch = Regex(""""versionName"\s*:\s*"([^"]*)"""").find(body)
            val urlMatch = Regex(""""apkUrl"\s*:\s*"([^"]*)"""").find(body)
            val logMatch = Regex(""""changelog"\s*:\s*"([^"]*)"""").find(body)

            val remoteCode = codeMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val rawName = nameMatch?.groupValues?.getOrNull(1).orEmpty().trim()
            val remoteName = if (rawName.isBlank() || rawName.endsWith(".")) {
                "1.0.$remoteCode"
            } else {
                rawName
            }
            val apkUrl = urlMatch?.groupValues?.getOrNull(1).orEmpty().ifBlank { DEFAULT_APK_URL }
            val changelog = logMatch?.groupValues?.getOrNull(1).orEmpty()
                .ifBlank { "Pembaruan aplikasi tersedia." }

            AppReleaseInfo(
                versionCode = remoteCode,
                versionName = remoteName,
                apkUrl = apkUrl,
                changelog = changelog
            )
        }
    }

    suspend fun checkAppRemoteAccessStatus(): Result<AppRemoteAccessStatus> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Cek file dedicated released/app-status.json terlebih dahulu
            val statusUrl = "$APP_STATUS_JSON_URL?t=${System.currentTimeMillis()}"
            val statusConn = (URL(statusUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (statusConn.responseCode in 200..299) {
                    val body = statusConn.inputStream.bufferedReader().use { it.readText() }
                    val json = runCatching { JSONObject(body) }.getOrNull()
                    if (json != null) {
                        parseClosedStatusFromJson(json)?.let { return@runCatching it }
                    }
                }
            } finally {
                statusConn.disconnect()
            }

            // 2. Fallback: cek flag opsional di dalam released/version.json jika app-status.json belum ada
            val versionUrl = "$VERSION_JSON_URL?t=${System.currentTimeMillis()}"
            val versionConn = (URL(versionUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (versionConn.responseCode in 200..299) {
                    val body = versionConn.inputStream.bufferedReader().use { it.readText() }
                    val json = runCatching { JSONObject(body) }.getOrNull()
                    if (json != null) {
                        parseClosedStatusFromJson(json)?.let { return@runCatching it }
                    }
                }
            } finally {
                versionConn.disconnect()
            }

            // Default terbuka bila file status belum dibuat / gagal dijangkau
            AppRemoteAccessStatus(
                isClosed = false,
                title = DEFAULT_CLOSED_TITLE,
                message = DEFAULT_CLOSED_MESSAGE
            )
        }
    }

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val cacheBustUrl = "$VERSION_JSON_URL?t=${System.currentTimeMillis()}"
            val conn = (URL(cacheBustUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }

            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("Gagal mengecek versi (HTTP $code)")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val release = parseReleaseInfo(body)

                if (release.versionCode > BuildConfig.VERSION_CODE) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.UpToDate
                }
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.localizedMessage ?: "Tidak dapat terhubung ke GitHub.")
        }
    }

    suspend fun downloadApk(
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "absen-dulu-update.apk")
            if (targetFile.exists()) {
                targetFile.delete()
            }

            val cacheBustUrl = if ("?" in apkUrl) {
                "$apkUrl&t=${System.currentTimeMillis()}"
            } else {
                "$apkUrl?t=${System.currentTimeMillis()}"
            }

            val conn = (URL(cacheBustUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                useCaches = false
            }

            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Gagal mengunduh APK (HTTP $code)")
                }
                val totalBytes = conn.contentLengthLong
                var downloadedBytes = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(1f)
                targetFile
            } finally {
                conn.disconnect()
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun promptInstallApk(apkFile: File) {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}
