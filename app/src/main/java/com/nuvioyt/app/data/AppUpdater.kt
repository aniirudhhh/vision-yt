package com.nuvioyt.app.data

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.nuvioyt.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class UpdateRelease(
    val tagName: String,
    val version: String,
    val title: String,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val sha256: String?,
    val htmlUrl: String,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val checkedAtMs: Long) : UpdateState
    data class Available(val release: UpdateRelease) : UpdateState
    data class Downloading(
        val release: UpdateRelease,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateState
    data class Verifying(val release: UpdateRelease) : UpdateState
    data class ReadyToInstall(val release: UpdateRelease, val apkFile: File) : UpdateState
    data class Error(val message: String, val release: UpdateRelease? = null) : UpdateState
}

/**
 * Lightweight GitHub Releases in-app updater for VISION.
 *
 * - Checks `/releases?per_page=30` (falling back to `/releases/latest`) at most once every 12h
 *   automatically (or immediately when triggered manually from Settings -> About), selecting the
 *   highest semantic version among published non-draft releases that ship an APK asset.
 * - Picks the standard R8 APK (`VISION-vX.Y.Z.apk`), skipping `-unminified` builds.
 * - Verifies GitHub's SHA-256 asset digest when present before handing the APK to Android's
 *   native package installer via `FileProvider`.
 * - Never sends YouTube cookies or touches playback traffic.
 */
object AppUpdater {
    private const val TAG = "VisionUpdater"
    private const val GITHUB_RELEASES_LIST_URL = "https://api.github.com/repos/aniirudhhh/vision-yt/releases?per_page=30"
    private const val GITHUB_LATEST_URL = "https://api.github.com/repos/aniirudhhh/vision-yt/releases/latest"
    private const val GITHUB_ACCEPT = "application/vnd.github+json"
    private const val PREFS_NAME = "vision_updater"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_SKIPPED_VERSION = "skipped_version"
    private const val AUTO_CHECK_COOLDOWN_MS = 12L * 60L * 60L * 1000L
    private const val UPDATES_SUBDIR = "updates"

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    @Volatile
    private var activeCall: Call? = null
    private var downloadJob: Job? = null
    private var checkJob: Job? = null

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _sheetVisible = MutableStateFlow(false)
    val sheetVisible: StateFlow<Boolean> = _sheetVisible.asStateFlow()

    private val _availableRelease = MutableStateFlow<UpdateRelease?>(null)
    val availableRelease: StateFlow<UpdateRelease?> = _availableRelease.asStateFlow()

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        scope.launch {
            cleanOldApks(ctx)
        }
    }

    fun showSheet() {
        _sheetVisible.value = true
    }

    fun dismissSheet() {
        _sheetVisible.value = false
    }

    fun skipVersion(version: String) {
        prefs?.edit()?.putString(KEY_SKIPPED_VERSION, version)?.apply()
        _sheetVisible.value = false
    }

    fun checkForUpdates(manual: Boolean) {
        if (checkJob?.isActive == true) return
        val currentState = _state.value
        if (currentState is UpdateState.Downloading || currentState is UpdateState.Verifying) {
            if (manual) _sheetVisible.value = true
            return
        }
        if (currentState is UpdateState.ReadyToInstall) {
            if (manual) _sheetVisible.value = true
            return
        }

        if (!manual) {
            val lastCheck = prefs?.getLong(KEY_LAST_CHECK_MS, 0L) ?: 0L
            val now = System.currentTimeMillis()
            if (lastCheck in 1L..now && (now - lastCheck) < AUTO_CHECK_COOLDOWN_MS) {
                return
            }
        }

        checkJob = scope.launch {
            if (manual || currentState is UpdateState.Idle) {
                _state.value = UpdateState.Checking
            }
            if (manual) {
                _sheetVisible.value = true
            }

            try {
                val release = fetchLatestRelease()
                val now = System.currentTimeMillis()
                prefs?.edit()?.putLong(KEY_LAST_CHECK_MS, now)?.apply()

                if (release != null && isNewerVersion(release.version, BuildConfig.VERSION_NAME)) {
                    _availableRelease.value = release
                    _state.value = UpdateState.Available(release)

                    val skipped = prefs?.getString(KEY_SKIPPED_VERSION, null)
                    if (manual || skipped != release.version) {
                        _sheetVisible.value = true
                    }
                } else {
                    _availableRelease.value = null
                    _state.value = UpdateState.UpToDate(now)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update check failed: ${e.message}")
                if (manual) {
                    _state.value = UpdateState.Error(
                        message = e.message?.takeIf { it.isNotBlank() } ?: "Could not check for updates.",
                    )
                } else if (_state.value is UpdateState.Checking) {
                    _state.value = UpdateState.Idle
                }
            }
        }
    }

    fun startDownload(release: UpdateRelease) {
        val ctx = appContext ?: return
        if (downloadJob?.isActive == true) return

        downloadJob = scope.launch {
            val dir = File(ctx.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
            val safeName = release.apkName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val targetFile = File(dir, safeName)
            val tempFile = File(dir, "$safeName.part")

            try {
                cleanOldApks(ctx, keepFileName = safeName)
                if (targetFile.exists() && targetFile.length() > 0L) {
                    val expected = release.sha256
                    if (expected == null || computeSha256(targetFile).equals(expected, ignoreCase = true)) {
                        _state.value = UpdateState.ReadyToInstall(release, targetFile)
                        return@launch
                    } else {
                        targetFile.delete()
                    }
                }

                tempFile.delete()
                _state.value = UpdateState.Downloading(release, 0L, release.apkSizeBytes)

                val request = Request.Builder()
                    .url(release.apkUrl)
                    .header("User-Agent", "VISION/${BuildConfig.VERSION_NAME}")
                    .build()

                val call = client.newCall(request)
                activeCall = call

                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Download failed (HTTP ${response.code})")
                    }
                    val body = response.body
                    val total = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes
                    var downloaded = 0L
                    var lastEmitMs = 0L
                    val buffer = ByteArray(16 * 1024)

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastEmitMs >= 100L) {
                                    lastEmitMs = now
                                    _state.value = UpdateState.Downloading(release, downloaded, total)
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!isActive) {
                        tempFile.delete()
                        _state.value = UpdateState.Available(release)
                        return@launch
                    }

                    if (downloaded <= 0L) {
                        tempFile.delete()
                        throw IOException("Downloaded APK is empty.")
                    }

                    _state.value = UpdateState.Downloading(release, downloaded, total.coerceAtLeast(downloaded))
                }

                _state.value = UpdateState.Verifying(release)
                val expectedSha = release.sha256
                if (!expectedSha.isNullOrBlank()) {
                    val actualSha = computeSha256(tempFile)
                    if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                        tempFile.delete()
                        throw IOException("Integrity check failed. Please retry download.")
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                _state.value = UpdateState.ReadyToInstall(release, targetFile)
            } catch (e: CancellationException) {
                tempFile.delete()
                _state.value = UpdateState.Available(release)
                throw e
            } catch (e: Exception) {
                tempFile.delete()
                if (activeCall?.isCanceled() == true) {
                    _state.value = UpdateState.Available(release)
                } else {
                    Log.w(TAG, "Update download failed: ${e.message}")
                    _state.value = UpdateState.Error(
                        message = e.message?.takeIf { it.isNotBlank() } ?: "Download failed. Please retry.",
                        release = release,
                    )
                }
            } finally {
                activeCall = null
            }
        }
    }

    fun cancelDownload() {
        val current = _state.value
        activeCall?.cancel()
        downloadJob?.cancel()
        downloadJob = null
        if (current is UpdateState.Downloading) {
            _state.value = UpdateState.Available(current.release)
        } else if (current is UpdateState.Verifying) {
            _state.value = UpdateState.Available(current.release)
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun launchInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.onFailure { err ->
            Log.e(TAG, "Failed to launch installer", err)
            val release = (_state.value as? UpdateState.ReadyToInstall)?.release
            _state.value = UpdateState.Error(
                message = "Could not open Android installer.",
                release = release,
            )
        }.getOrDefault(false)
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun fetchLatestRelease(): UpdateRelease? {
        val listRequest = Request.Builder()
            .url(GITHUB_RELEASES_LIST_URL)
            .header("Accept", GITHUB_ACCEPT)
            .header("User-Agent", "VISION/${BuildConfig.VERSION_NAME}")
            .build()

        val bestFromList = client.newCall(listRequest).execute().use { response ->
            when (response.code) {
                404 -> return null
                403, 429 -> throw IOException("GitHub rate limit reached. Try again later.")
            }
            if (!response.isSuccessful) {
                null
            } else {
                val arr = json.parseToJsonElement(response.body.string()) as? JsonArray ?: return@use null
                arr.mapNotNull { it as? JsonObject }
                    .mapNotNull { parseRelease(it) }
                    .maxWithOrNull { a, b -> compareVersions(a.version, b.version) }
            }
        }
        if (bestFromList != null) return bestFromList

        // Fallback to /releases/latest if list endpoint returned nothing usable
        val request = Request.Builder()
            .url(GITHUB_LATEST_URL)
            .header("Accept", GITHUB_ACCEPT)
            .header("User-Agent", "VISION/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
            when (response.code) {
                404 -> return null
                403, 429 -> throw IOException("GitHub rate limit reached. Try again later.")
            }
            if (!response.isSuccessful) {
                throw IOException("Update check failed (HTTP ${response.code})")
            }
            val body = response.body.string()
            val root = json.parseToJsonElement(body).jsonObject
            return parseRelease(root)
        }
    }

    private fun parseRelease(root: JsonObject): UpdateRelease? {
        if (root["draft"]?.jsonPrimitive?.booleanOrNull == true) return null
        if (root["prerelease"]?.jsonPrimitive?.booleanOrNull == true) return null

        val tagName = root["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (tagName.isBlank()) return null

        val version = normalizeVersion(tagName)
        val title = root["name"]?.jsonPrimitive?.contentOrNull?.trim().takeIf { !it.isNullOrBlank() } ?: "VISION $tagName"
        val notes = root["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull?.trim()
            ?: "https://github.com/aniirudhhh/vision-yt/releases/tag/$tagName"

        val assets = root["assets"]?.jsonArray?.mapNotNull { it as? JsonObject }.orEmpty()
        val apkAssets = assets.filter { obj ->
            val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            name.endsWith(".apk", ignoreCase = true)
        }
        val chosenAsset = apkAssets.firstOrNull { obj ->
            val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            name.startsWith("VISION-", ignoreCase = true) && !name.contains("unminified", ignoreCase = true)
        } ?: apkAssets.firstOrNull { obj ->
            val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            !name.contains("unminified", ignoreCase = true)
        } ?: apkAssets.firstOrNull() ?: return null

        val apkName = chosenAsset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val apkUrl = chosenAsset["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (apkName.isBlank() || apkUrl.isBlank()) return null

        val apkSize = chosenAsset["size"]?.jsonPrimitive?.longOrNull ?: 0L
        val rawDigest = chosenAsset["digest"]?.jsonPrimitive?.contentOrNull?.trim()
        val sha256 = rawDigest
            ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.takeIf { it.length == 64 }

        return UpdateRelease(
            tagName = tagName,
            version = version,
            title = title,
            notes = notes,
            apkName = apkName,
            apkUrl = apkUrl,
            apkSizeBytes = apkSize,
            sha256 = sha256,
            htmlUrl = htmlUrl,
        )
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun cleanOldApks(context: Context, keepFileName: String? = null) {
        runCatching {
            val dir = File(context.cacheDir, UPDATES_SUBDIR)
            if (!dir.exists()) return
            dir.listFiles()?.forEach { file ->
                if (file.name != keepFileName) {
                    file.delete()
                }
            }
        }
    }

    internal fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-").substringBefore("+")

    internal fun compareVersions(a: String, b: String): Int {
        val aParts = normalizeVersion(a).split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val bParts = normalizeVersion(b).split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(aParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean =
        compareVersions(remote, current) > 0
}
