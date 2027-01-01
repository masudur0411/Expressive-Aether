package com.expressiveaether.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Expressive Aether — in-app updates from GitHub Releases.
 *
 * Source of truth: https://github.com/masudur0411/Expressive-Aether/releases
 * The app checks the latest release, compares its tag with the installed
 * versionName, downloads the release APK into the cache and hands it to the
 * Android package installer — the user never has to open GitHub.
 *
 * Auto-checks are throttled to once per 12 hours; a version the user chose
 * to "Skip" is never auto-prompted again (manual checks still find it).
 */
object AppUpdateRepository {
    private const val TAG = "AppUpdateRepository"
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/masudur0411/Expressive-Aether/releases/latest"
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val KEY_LAST_CHECK_MS = "app_update_last_check_ms"
    private const val KEY_SKIPPED_VERSION = "app_update_skipped_version"
    private const val KEY_DEFERRED_VERSION = "app_update_deferred_version"
    private const val KEY_DEFERRED_UNTIL_MS = "app_update_deferred_until_ms"
    private const val AUTO_CHECK_THROTTLE_MS = 24L * 60L * 60L * 1000L
    private const val DEFER_COOLDOWN_MS = 3L * 24L * 60L * 60L * 1000L

    @Volatile
    private var hasAutoCheckedThisSession: Boolean = false

    data class ReleaseInfo(
        val version: String,        // tag without the leading "v", e.g. "1.1.0"
        val title: String,
        val notes: String,
        val pageUrl: String,
        val apkName: String,
        val apkUrl: String,
        val apkSizeBytes: Long
    )

    sealed interface CheckResult {
        data class UpdateAvailable(val info: ReleaseInfo) : CheckResult
        data object UpToDate : CheckResult
        data object Failed : CheckResult
    }

    // ------------------------------------------------------------------
    // Pure helpers (unit-tested)
    // ------------------------------------------------------------------

    /** Splits "1.10.2" into [1, 10, 2]; non-numeric segment prefixes count as their leading number, junk as 0. */
    fun parseVersionParts(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.', '-', '_').map { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    /** Returns <0 if a < b, 0 if equal, >0 if a > b. Missing segments count as 0 ("1.0" == "1.0.0"). */
    fun compareVersions(a: String, b: String): Int {
        val pa = parseVersionParts(a)
        val pb = parseVersionParts(b)
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    fun isNewerVersion(candidate: String, installed: String): Boolean =
        compareVersions(candidate, installed) > 0

    /** Parses a GitHub "latest release" response; null when draft, prerelease, or no usable .apk asset. */
    fun parseRelease(json: JSONObject): ReleaseInfo? {
        if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) return null
        val tag = json.optNonNullString("tag_name").trim()
        if (tag.isBlank()) return null
        val version = tag.removePrefix("v").removePrefix("V")
        if (version.isBlank()) return null

        val assets = json.optJSONArray("assets") ?: return null
        var apkName = ""
        var apkUrl = ""
        var apkSize = 0L
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optNonNullString("name")
            if (!name.lowercase().endsWith(".apk")) continue
            val url = asset.optNonNullString("browser_download_url")
            if (url.isBlank()) continue
            apkName = name
            apkUrl = url
            apkSize = asset.optLong("size", 0L)
            break
        }
        if (apkUrl.isBlank()) return null

        return ReleaseInfo(
            version = version,
            title = json.optNonNullString("name").ifBlank { "Expressive Aether v$version" },
            notes = json.optNonNullString("body"),
            pageUrl = json.optNonNullString("html_url"),
            apkName = apkName,
            apkUrl = apkUrl,
            apkSizeBytes = apkSize
        )
    }

    /** Auto-prompts are suppressed for a version the user explicitly skipped. */
    fun shouldAutoPrompt(skippedVersion: String?, info: ReleaseInfo): Boolean =
        skippedVersion == null || compareVersions(skippedVersion, info.version) != 0

    // ------------------------------------------------------------------
    // Android-facing API
    // ------------------------------------------------------------------

    fun installedVersionName(context: Context): String {
        return try {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(context.packageName, 0)
            info.versionName ?: "0.0.0"
        } catch (_: Exception) {
            "0.0.0"
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun skippedVersion(context: Context): String? =
        prefs(context).getString(KEY_SKIPPED_VERSION, null)?.takeIf { it.isNotBlank() }

    fun markVersionSkipped(context: Context, version: String) {
        prefs(context).edit().putString(KEY_SKIPPED_VERSION, version).apply()
    }

    fun markVersionDeferred(context: Context, version: String) {
        prefs(context).edit()
            .putString(KEY_DEFERRED_VERSION, version)
            .putLong(KEY_DEFERRED_UNTIL_MS, System.currentTimeMillis() + DEFER_COOLDOWN_MS)
            .apply()
    }

    fun shouldAutoPromptForContext(context: Context, info: ReleaseInfo): Boolean {
        if (!shouldAutoPrompt(skippedVersion(context), info)) return false
        val p = prefs(context)
        val deferredVer = p.getString(KEY_DEFERRED_VERSION, null)
        val deferredUntil = p.getLong(KEY_DEFERRED_UNTIL_MS, 0L)
        if (!deferredVer.isNullOrBlank() &&
            compareVersions(deferredVer, info.version) == 0 &&
            System.currentTimeMillis() < deferredUntil
        ) {
            return false
        }
        return true
    }

    /**
     * Checks GitHub for the latest release. Never throws.
     * Manual checks always hit the network; auto checks run at most once per
     * app session and are throttled to once per 24 hours.
     */
    suspend fun checkForUpdate(context: Context, manual: Boolean): CheckResult =
        withContext(Dispatchers.IO) {
            try {
                val p = prefs(context)
                if (!manual) {
                    if (hasAutoCheckedThisSession) {
                        return@withContext CheckResult.UpToDate
                    }
                    val last = p.getLong(KEY_LAST_CHECK_MS, 0L)
                    if (System.currentTimeMillis() - last < AUTO_CHECK_THROTTLE_MS) {
                        hasAutoCheckedThisSession = true
                        return@withContext CheckResult.UpToDate
                    }
                    hasAutoCheckedThisSession = true
                }
                val json = AppHttpClient.getJsonOrNull(
                    url = LATEST_RELEASE_URL,
                    headers = mapOf("Accept" to "application/vnd.github+json"),
                    timeoutMs = 15_000L
                ) ?: return@withContext CheckResult.Failed

                // The network check succeeded — start the throttle window now.
                p.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

                val info = parseRelease(json) ?: return@withContext CheckResult.UpToDate
                val installed = installedVersionName(context)
                if (isNewerVersion(info.version, installed)) {
                    CheckResult.UpdateAvailable(info)
                } else {
                    CheckResult.UpToDate
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update check failed", e)
                CheckResult.Failed
            }
        }

    private fun sanitizedVersionSlug(version: String): String =
        version.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }

    fun updateFile(context: Context, info: ReleaseInfo): File {
        val dir = File(context.applicationContext.cacheDir, "updates")
        return File(dir, "update-${sanitizedVersionSlug(info.version)}.apk")
    }

    /** True when a complete copy of this release's APK is already downloaded. */
    fun isDownloadComplete(context: Context, info: ReleaseInfo): Boolean {
        val file = updateFile(context, info)
        return file.isFile && info.apkSizeBytes > 0L && file.length() == info.apkSizeBytes
    }

    /**
     * Downloads the release APK to cacheDir/updates/, reporting progress
     * (0f..1f) on the caller's context. Returns the file, or null on failure.
     * A complete cached copy is reused without touching the network.
     */
    suspend fun downloadApk(
        context: Context,
        info: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        if (!info.apkUrl.startsWith("https://", ignoreCase = true)) {
            Log.w(TAG, "Rejected non-HTTPS APK URL")
            return@withContext null
        }
        val target = updateFile(context, info)
        val tempFile = File(target.parentFile, "${target.name}.tmp")
        try {
            if (isDownloadComplete(context, info)) {
                onProgress(1f)
                return@withContext target
            }
            target.parentFile?.mkdirs()
            if (tempFile.exists()) tempFile.delete()

            val downloadClient = AppHttpClient.client.newBuilder()
                .callTimeout(0, TimeUnit.MILLISECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .build()
            val request = okhttp3.Request.Builder()
                .url(info.apkUrl)
                .header("Accept", "application/octet-stream")
                .build()
            val call = downloadClient.newCall(request)

            val result = suspendCancellableCoroutine<File?> { cont ->
                cont.invokeOnCancellation {
                    call.cancel()
                    tempFile.delete()
                }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        tempFile.delete()
                        if (cont.isActive) cont.resume(null)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        try {
                            response.use { res ->
                                if (!res.isSuccessful || res.body == null) {
                                    tempFile.delete()
                                    if (cont.isActive) cont.resume(null)
                                    return
                                }
                                val body = res.body!!
                                val total = body.contentLength()
                                var downloaded = 0L
                                val buffer = ByteArray(64 * 1024)
                                FileOutputStream(tempFile).use { out ->
                                    body.byteStream().use { input ->
                                        while (true) {
                                            val read = input.read(buffer)
                                            if (read == -1) break
                                            out.write(buffer, 0, read)
                                            downloaded += read
                                            if (total > 0L) {
                                                onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                                            }
                                        }
                                    }
                                }
                                val ok = info.apkSizeBytes <= 0L || tempFile.length() == info.apkSizeBytes
                                if (ok && (!target.exists() || target.delete()) && tempFile.renameTo(target)) {
                                    if (cont.isActive) cont.resume(target)
                                } else {
                                    tempFile.delete()
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        } catch (e: Exception) {
                            tempFile.delete()
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                })
            }
            if (result == null) tempFile.delete()
            result
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            Log.w(TAG, "APK download failed", e)
            null
        }
    }

    /** Whether Android will let this app start the package installer directly. */
    fun canInstallPackages(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return context.packageManager.canRequestPackageInstalls()
    }

    /** Opens the system settings page where the user allows installs from this app (one-time). */
    fun openUnknownSourcesSettings(context: Context): Boolean {
        return try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not open unknown-sources settings", e)
            false
        }
    }

    /** Hands the downloaded APK to the Android installer. Returns false if the intent could not be started. */
    fun installApk(context: Context, file: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not start installer", e)
            false
        }
    }
}
