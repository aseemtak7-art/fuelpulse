package com.fuelpulse.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val currentVersion: String, val checkedAtMillis: Long) : UpdateUiState()
    data class Available(val info: AppUpdateInfo) : UpdateUiState()
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float?,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState()
    data class Verifying(val info: AppUpdateInfo) : UpdateUiState()
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState()
    data class Error(
        val message: String,
        val recoverableInfo: AppUpdateInfo? = null
    ) : UpdateUiState()
}

class AppUpdateManager(
    context: Context,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _showDialog = MutableStateFlow(false)
    val showDialog: StateFlow<Boolean> = _showDialog.asStateFlow()

    private var downloadJob: Job? = null
    private var checkJob: Job? = null

    val currentVersionName: String
    val currentVersionCode: Int

    init {
        val pkgInfo = getPackageInfoCompat(appContext)
        currentVersionName = pkgInfo?.versionName?.takeIf { it.isNotBlank() } ?: "0.0.0"
        currentVersionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode
            }
        } else {
            0
        }
    }

    val lastCheckedMillis: Long
        get() = prefs.getLong(KEY_LAST_CHECKED_MS, 0L)

    fun maybeAutoCheck() {
        val elapsed = System.currentTimeMillis() - lastCheckedMillis
        if (lastCheckedMillis > 0L && elapsed in 0 until AUTO_CHECK_INTERVAL_MS) return
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean, hinglish: Boolean = true) {
        if (downloadJob?.isActive == true) {
            if (manual) _showDialog.value = true
            return
        }
        if (checkJob?.isActive == true) return

        checkJob = scope.launch {
            if (manual || _state.value !is UpdateUiState.Available) {
                _state.value = UpdateUiState.Checking
            }
            val result = withContext(Dispatchers.IO) { fetchLatestUpdateInfo() }
            val now = System.currentTimeMillis()
            if (result != null) {
                prefs.edit().putLong(KEY_LAST_CHECKED_MS, now).apply()
                val newer = UpdateHelper.isNewerVersion(
                    remoteVersion = result.versionName,
                    localVersion = currentVersionName,
                    remoteVersionCode = result.versionCode,
                    localVersionCode = currentVersionCode
                )
                if (newer) {
                    val cached = findValidCachedApk(result)
                    _state.value = if (cached != null) {
                        UpdateUiState.ReadyToInstall(result, cached)
                    } else {
                        UpdateUiState.Available(result)
                    }
                    _showDialog.value = true
                } else {
                    _state.value = UpdateUiState.UpToDate(currentVersionName, now)
                }
            } else {
                if (manual) {
                    _state.value = UpdateUiState.Error(
                        message = if (hinglish) {
                            "Update check nahi ho paya. Internet connection check karke dobara try karein."
                        } else {
                            "Couldn't check for updates. Please check your internet connection and try again."
                        }
                    )
                } else {
                    // Stay completely silent offline on automatic startup checks
                    if (_state.value is UpdateUiState.Checking) {
                        _state.value = UpdateUiState.Idle
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        _showDialog.value = true
    }

    fun dismissDialog() {
        _showDialog.value = false
    }

    fun startDownload(info: AppUpdateInfo, hinglish: Boolean = true) {
        if (downloadJob?.isActive == true) return
        _showDialog.value = true

        downloadJob = scope.launch {
            val cached = withContext(Dispatchers.IO) { findValidCachedApk(info) }
            if (cached != null) {
                _state.value = UpdateUiState.ReadyToInstall(info, cached)
                return@launch
            }

            _state.value = UpdateUiState.Downloading(
                info = info,
                progress = null,
                downloadedBytes = 0L,
                totalBytes = info.fileSizeBytes ?: -1L
            )

            try {
                val apkFile = withContext(Dispatchers.IO) {
                    downloadAndVerifyApk(info, hinglish)
                }
                _state.value = UpdateUiState.ReadyToInstall(info, apkFile)
            } catch (_: CancellationException) {
                _state.value = UpdateUiState.Available(info)
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() }
                    ?: if (hinglish) "Download fail ho gaya. Dobara try karein." else "Download failed. Please try again."
                _state.value = UpdateUiState.Error(
                    message = msg,
                    recoverableInfo = info
                )
            }
        }
    }

    fun cancelDownload() {
        val current = _state.value
        downloadJob?.cancel()
        downloadJob = null
        if (current is UpdateUiState.Downloading) {
            _state.value = UpdateUiState.Available(current.info)
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(hostContext: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${appContext.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            hostContext.startActivity(intent)
        }
    }

    fun launchInstaller(hostContext: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            hostContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun fetchLatestUpdateInfo(): AppUpdateInfo? {
        // Primary: GitHub Releases API (prefers attached .apk asset so downloads are counted)
        val releaseJson = fetchText(UpdateHelper.GITHUB_LATEST_RELEASE_API, acceptHeader = "application/vnd.github+json")
        if (releaseJson != null) {
            val parsed = UpdateHelper.parseGitHubRelease(releaseJson)
            if (parsed != null) return parsed
        }
        // Fallback: static manifest on raw GitHub (bypasses API rate limits on shared carrier IPs)
        val manifestJson = fetchText(UpdateHelper.FALLBACK_UPDATE_MANIFEST_URL, acceptHeader = "application/json")
        if (manifestJson != null) {
            return UpdateHelper.parseUpdateManifest(manifestJson)
        }
        return null
    }

    private fun fetchText(urlString: String, acceptHeader: String): String? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = openHttpsWithRedirects(urlString, acceptHeader)
            val code = conn!!.responseCode
            if (code !in 200..299) return@runCatching null
            conn!!.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull().also {
            conn?.disconnect()
        }
    }

    private fun downloadAndVerifyApk(info: AppUpdateInfo, hinglish: Boolean): File {
        val safeName = "FuelPulse-v${UpdateHelper.normalizeVersion(info.versionName)}.apk"
        val finalFile = File(updatesDir, safeName)
        val partFile = File(updatesDir, "$safeName.part")
        if (partFile.exists()) partFile.delete()

        // Clean out older cached APKs to keep storage tidy
        updatesDir.listFiles()?.forEach { f ->
            if (f.name != safeName && f.name != "$safeName.part") {
                runCatching { f.delete() }
            }
        }

        val conn = openHttpsWithRedirects(info.apkUrl, "application/vnd.android.package-archive, application/octet-stream, */*")
        try {
            val status = conn.responseCode
            if (status !in 200..299) {
                throw IllegalStateException(
                    if (hinglish) "Server se APK nahi mila (HTTP $status)." else "Could not download APK (HTTP $status)."
                )
            }
            val headerLen = conn.contentLengthLong
            val expectedTotal = if (headerLen > 0L) headerLen else (info.fileSizeBytes ?: -1L)

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastEmitBytes = 0L
            val buf = ByteArray(16 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        if (downloadJob?.isActive == false) throw CancellationException()
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        digest.update(buf, 0, read)
                        downloaded += read

                        if (downloaded - lastEmitBytes >= 96 * 1024L || (expectedTotal > 0L && downloaded >= expectedTotal)) {
                            lastEmitBytes = downloaded
                            val progress = if (expectedTotal > 0L) {
                                (downloaded.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            _state.value = UpdateUiState.Downloading(
                                info = info,
                                progress = progress,
                                downloadedBytes = downloaded,
                                totalBytes = expectedTotal
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded < MIN_VALID_APK_BYTES) {
                partFile.delete()
                throw IllegalStateException(
                    if (hinglish) "Download adhoora reh gaya. Dobara try karein." else "Downloaded APK looks incomplete. Please retry."
                )
            }

            _state.value = UpdateUiState.Verifying(info)
            val expectedSha = info.sha256
            if (!expectedSha.isNullOrBlank()) {
                val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                    partFile.delete()
                    throw IllegalStateException(
                        if (hinglish) "APK verify nahi ho paya (checksum mismatch). Dobara try karein." else "APK integrity verification failed. Please retry."
                    )
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            return finalFile
        } finally {
            conn.disconnect()
        }
    }

    private fun findValidCachedApk(info: AppUpdateInfo): File? {
        val safeName = "FuelPulse-v${UpdateHelper.normalizeVersion(info.versionName)}.apk"
        val file = File(updatesDir, safeName)
        if (!file.exists() || file.length() < MIN_VALID_APK_BYTES) return null
        val expectedSha = info.sha256
        if (!expectedSha.isNullOrBlank()) {
            val actualSha = runCatching { sha256OfFile(file) }.getOrNull() ?: return null
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                runCatching { file.delete() }
                return null
            }
        }
        return file
    }

    private fun sha256OfFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun openHttpsWithRedirects(initialUrl: String, acceptHeader: String): HttpURLConnection {
        var currentUrl = initialUrl.trim()
        repeat(MAX_REDIRECTS + 1) {
            require(UpdateHelper.isSafeHttpsUrl(currentUrl)) { "Only HTTPS update URLs are allowed." }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", "FuelPulse-Android/$currentVersionName")
                setRequestProperty("Accept", acceptHeader)
            }
            val code = conn.responseCode
            if (code in REDIRECT_CODES) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect missing Location header (HTTP $code).")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while contacting update server.")
    }

    private fun getPackageInfoCompat(context: Context) = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "fuelpulse_updater_prefs"
        private const val KEY_LAST_CHECKED_MS = "last_checked_ms"
        private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 5
        private const val MIN_VALID_APK_BYTES = 1_000_000L
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    }
}
