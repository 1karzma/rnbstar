package com.onek.rnbstar.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L
)

data class UpdateState(
    val availableUpdate: AppUpdateInfo? = null,
    val currentVersionName: String = "",
    val currentVersionCode: Int = 0,
    val isDownloading: Boolean = false,
    val progress: Float = -1f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val errorMessage: String? = null,
    val dismissed: Boolean = false,
    val readyToInstallPath: String? = null
)

object PortalAppUpdater {
    private const val APP_ID = "rnbstar"
    private const val PACKAGE_ID = "com.onek.rnbstar"
    private const val APP_DISPLAY_NAME = "RnBStar"
    private const val CATALOG_URL = "https://download.elfumoja.com/apps.json"
    private const val TRUSTED_PREFIX = "https://download.elfumoja.com/"
    private const val USER_AGENT = "RnBStar-Android-Updater/1.0"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    @Volatile
    private var checkedThisSession = false

    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun checkForUpdateOnce(context: Context) {
        if (checkedThisSession) return
        checkedThisSession = true
        checkForUpdate(context)
    }

    fun checkForUpdate(context: Context) {
        val appContext = context.applicationContext
        val (installedCode, installedName) = getInstalledVersion(appContext)
        scope.launch {
            runCatching {
                fetchCatalogUpdate()
            }.onSuccess { info ->
                if (info != null && shouldOfferUpdate(info, installedCode, installedName)) {
                    _state.value = UpdateState(
                        availableUpdate = info,
                        currentVersionName = installedName,
                        currentVersionCode = installedCode,
                        dismissed = false
                    )
                }
            }
        }
    }

    fun dismissForSession() {
        downloadJob?.cancel()
        downloadJob = null
        _state.value = _state.value.copy(
            isDownloading = false,
            errorMessage = null,
            dismissed = true
        )
    }

    fun downloadAndInstall(context: Context) {
        val update = _state.value.availableUpdate ?: return
        val appContext = context.applicationContext

        val readyPath = _state.value.readyToInstallPath
        if (!readyPath.isNullOrBlank()) {
            val existing = File(readyPath)
            if (existing.exists() && existing.length() > 0L) {
                installApk(context, existing)
                return
            }
        }

        if (_state.value.isDownloading) return

        _state.value = _state.value.copy(
            isDownloading = true,
            progress = -1f,
            downloadedBytes = 0L,
            totalBytes = -1L,
            errorMessage = null
        )

        downloadJob?.cancel()
        downloadJob = scope.launch {
            val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val targetFile = File(updatesDir, "$APP_DISPLAY_NAME-${update.versionName}.apk")
            val partFile = File(updatesDir, "$APP_DISPLAY_NAME-${update.versionName}.apk.part")

            try {
                downloadWithRedirects(update.downloadUrl, partFile, update.sha256) { downloaded, total ->
                    val pct = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                    _state.value = _state.value.copy(
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        progress = pct
                    )
                }

                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                _state.value = _state.value.copy(
                    isDownloading = false,
                    progress = 1f,
                    readyToInstallPath = targetFile.absolutePath,
                    errorMessage = null
                )

                withContext(Dispatchers.Main) {
                    installApk(context, targetFile)
                }
            } catch (e: Exception) {
                runCatching { partFile.delete() }
                _state.value = _state.value.copy(
                    isDownloading = false,
                    errorMessage = e.message ?: "Failed to download update."
                )
            }
        }
    }

    fun installApk(context: Context, apkFile: File) {
        if (!apkFile.exists()) {
            _state.value = _state.value.copy(
                readyToInstallPath = null,
                errorMessage = "Update file missing — tap Update Now to retry."
            )
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                context,
                "Allow installing updates from $APP_DISPLAY_NAME, then tap Install Now.",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(settingsIntent) }
            return
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(installIntent)
        }.onFailure { err ->
            _state.value = _state.value.copy(
                errorMessage = err.localizedMessage ?: "Unable to launch installer."
            )
        }
    }

    private fun fetchCatalogUpdate(): AppUpdateInfo? {
        val url = "$CATALOG_URL?t=${System.currentTimeMillis()}"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseCatalogJson(body)
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseCatalogJson(rawJson: String): AppUpdateInfo? = runCatching {
        val root = JSONObject(rawJson)
        val apps = root.optJSONArray("apps") ?: return null
        var entry: JSONObject? = null
        for (i in 0 until apps.length()) {
            val candidate = apps.optJSONObject(i) ?: continue
            val id = candidate.optString("id").trim()
            val pkg = candidate.optString("packageId").trim()
            if (id.equals(APP_ID, ignoreCase = true) || pkg.equals(PACKAGE_ID, ignoreCase = true)) {
                entry = candidate
                break
            }
        }
        val obj = entry ?: return null
        val versionCode = obj.optInt("versionCode", 0).coerceAtLeast(0)
        val versionName = normalizeVersion(obj.optString("versionName"))
        val downloadUrl = obj.optString("downloadUrl").trim()
        val releaseNotes = obj.optString("releaseNotes").trim()
        val sha256 = obj.optString("sha256").trim().lowercase()
        val sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L)
        if (versionName.isBlank() || !downloadUrl.startsWith(TRUSTED_PREFIX)) return null
        AppUpdateInfo(
            versionCode = versionCode,
            versionName = versionName,
            downloadUrl = downloadUrl,
            releaseNotes = releaseNotes,
            sha256 = if (sha256.matches(Regex("^[0-9a-f]{64}$"))) sha256 else "",
            sizeBytes = sizeBytes
        )
    }.getOrNull()

    internal fun shouldOfferUpdate(
        remote: AppUpdateInfo,
        installedVersionCode: Int,
        installedVersionName: String
    ): Boolean {
        if (remote.versionCode > 0 && remote.versionCode > installedVersionCode) return true
        return isNewerVersion(remote.versionName, installedVersionName)
    }

    internal fun normalizeVersion(version: String): String =
        version.trim().removePrefix("v").removePrefix("V")

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteVersion)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> =
        normalizeVersion(version)
            .substringBefore("-")
            .split(".")
            .mapNotNull { it.trim().toIntOrNull() }

    private fun downloadWithRedirects(
        startUrl: String,
        outputFile: File,
        expectedSha256: String,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ) {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IllegalStateException("Invalid redirect")
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            try {
                if (code !in 200..299) {
                    throw IllegalStateException("Download failed (HTTP $code)")
                }
                val total = conn.contentLengthLong
                var downloaded = 0L
                var lastEmit = 0L
                val buffer = ByteArray(16 * 1024)
                val digest = if (expectedSha256.length == 64) MessageDigest.getInstance("SHA-256") else null
                conn.inputStream.use { input ->
                    FileOutputStream(outputFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest?.update(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (total > 0 && downloaded >= total)) {
                                lastEmit = now
                                onProgress(downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }
                if (digest != null) {
                    val actual = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actual.equals(expectedSha256, ignoreCase = true)) {
                        throw IllegalStateException("Downloaded update failed integrity check.")
                    }
                }
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects while downloading update.")
    }

    private fun getInstalledVersion(context: Context): Pair<Int, String> = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
        code to info.versionName.orEmpty()
    }.getOrDefault(0 to "")
}
