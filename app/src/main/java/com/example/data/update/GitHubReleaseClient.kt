package com.example.data.update

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request

interface AppUpdateNetworkChecker {
    fun isOnline(): Boolean
}

class AppUpdateHttpException(val statusCode: Int, message: String) : IOException(message)

interface AppUpdateTransport {
    suspend fun fetchText(url: String, acceptHeader: String, maxBytes: Long): String
    suspend fun downloadFileWithResume(
        url: String,
        partialFile: File,
        expectedSizeBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    )
}

/**
 * OkHttp HTTPS client for GitHub Releases API and asset downloads:
 * - Enforces TLS 1.2/1.3 (`ConnectionSpec.MODERN_TLS`)
 * - Validates initial URL and EVERY redirect hop against [AppUpdateValidator.isSafeGitHubUrl]
 * - Supports HTTP `Range: bytes=<offset>-` resume so interrupted APK downloads continue cleanly
 */
class OkHttpAppUpdateTransport : AppUpdateTransport {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .connectTimeout(AppUpdateConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(AppUpdateConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private fun executeValidated(buildRequest: (String) -> Request, initialUrl: String): okhttp3.Response {
        var currentUrl = initialUrl
        repeat(6) {
            if (!AppUpdateValidator.isSafeGitHubUrl(currentUrl)) {
                throw SecurityException("Blocked non-GitHub URL: $currentUrl")
            }
            val response = client.newCall(buildRequest(currentUrl)).execute()
            if (response.code in 301..308) {
                val location = response.header("Location")
                response.close()
                if (location.isNullOrBlank()) {
                    throw AppUpdateHttpException(response.code, "Redirect missing Location header")
                }
                currentUrl = URI(currentUrl).resolve(location).toString()
            } else {
                return response
            }
        }
        throw IOException("Too many redirects")
    }

    override suspend fun fetchText(url: String, acceptHeader: String, maxBytes: Long): String =
        withContext(Dispatchers.IO) {
            val response = executeValidated(
                buildRequest = { target ->
                    Request.Builder()
                        .url(target)
                        .header("Accept", acceptHeader)
                        .header("X-GitHub-Api-Version", "2022-11-28")
                        .header("User-Agent", "SNTF-Algerie-Android-Updater")
                        .header("Cache-Control", "no-cache")
                        .build()
                },
                initialUrl = url
            )
            response.use { res ->
                if (!res.isSuccessful) {
                    throw AppUpdateHttpException(res.code, "HTTP ${res.code} from GitHub")
                }
                val body = res.body ?: throw IOException("Empty GitHub response")
                val declared = body.contentLength()
                if (declared > maxBytes) {
                    throw IOException("Response exceeds limit ($declared bytes)")
                }
                body.byteStream().use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) throw IOException("Response exceeded limit")
                        out.write(buf, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                }
            }
        }

    override suspend fun downloadFileWithResume(
        url: String,
        partialFile: File,
        expectedSizeBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Unit = withContext(Dispatchers.IO) {
        partialFile.parentFile?.mkdirs()

        for (attempt in 0..1) {
            var existingBytes = if (partialFile.exists()) partialFile.length() else 0L
            if (existingBytes > expectedSizeBytes) {
                partialFile.delete()
                existingBytes = 0L
            }

            val response = executeValidated(
                buildRequest = { target ->
                    val builder = Request.Builder()
                        .url(target)
                        .header("Accept", "application/octet-stream")
                        .header("User-Agent", "SNTF-Algerie-Android-Updater")
                    if (existingBytes > 0L) {
                        builder.header("Range", "bytes=$existingBytes-")
                    }
                    builder.build()
                },
                initialUrl = url
            )

            val retryFromZero = response.use { res ->
                if (res.code == 416 && existingBytes > 0L && attempt == 0) {
                    partialFile.delete()
                    return@use true
                }
                if (!res.isSuccessful) {
                    throw AppUpdateHttpException(res.code, "HTTP ${res.code} downloading APK")
                }
                val body = res.body ?: throw IOException("Empty APK response")
                val resumed = res.code == 206 && existingBytes > 0L
                var written = if (resumed) existingBytes else 0L
                val total = if (expectedSizeBytes > 0L) {
                    expectedSizeBytes
                } else {
                    val contentLen = body.contentLength()
                    if (contentLen > 0L) written + contentLen else 0L
                }

                onProgress(written, total)

                FileOutputStream(partialFile, resumed).use { output ->
                    body.byteStream().use { input ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            written += read
                            if (written > AppUpdateConfig.MAX_APK_BYTES) {
                                throw IOException("APK exceeds maximum allowed size")
                            }
                            output.write(buf, 0, read)
                            onProgress(written, total)
                        }
                    }
                }
                false
            }
            if (!retryFromZero) return@withContext
        }
    }
}

interface AppUpdatePrefsStore {
    var autoCheckEnabled: Boolean
    var repoInput: String
    var lastCheckEpochMs: Long
    var pendingInstallVersionCode: Long
    var pendingInstallVersionName: String
    var lastSeenVersionCode: Long
    var notifiedTagName: String
}

class AndroidAppUpdatePrefsStore(context: Context) : AppUpdatePrefsStore {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sntf_app_update_prefs", Context.MODE_PRIVATE)

    override var autoCheckEnabled: Boolean
        get() = prefs.getBoolean("auto_check_enabled", true)
        set(value) = prefs.edit().putBoolean("auto_check_enabled", value).apply()

    override var repoInput: String
        get() {
            val saved = prefs.getString("github_repo", AppUpdateConfig.DEFAULT_GITHUB_REPO)
            return if (saved.isNullOrBlank() || AppUpdateConfig.isPlaceholderRepo(saved)) {
                AppUpdateConfig.DEFAULT_GITHUB_REPO
            } else {
                saved
            }
        }
        set(value) = prefs.edit().putString("github_repo", value).apply()

    override var lastCheckEpochMs: Long
        get() = prefs.getLong("last_check_epoch_ms", 0L)
        set(value) = prefs.edit().putLong("last_check_epoch_ms", value).apply()

    override var pendingInstallVersionCode: Long
        get() = prefs.getLong("pending_install_version_code", -1L)
        set(value) = prefs.edit().putLong("pending_install_version_code", value).apply()

    override var pendingInstallVersionName: String
        get() = prefs.getString("pending_install_version_name", "") ?: ""
        set(value) = prefs.edit().putString("pending_install_version_name", value).apply()

    override var lastSeenVersionCode: Long
        get() = prefs.getLong("last_seen_version_code", -1L)
        set(value) = prefs.edit().putLong("last_seen_version_code", value).apply()

    override var notifiedTagName: String
        get() = prefs.getString("notified_tag_name", "") ?: ""
        set(value) = prefs.edit().putString("notified_tag_name", value).apply()
}

sealed class ReleaseCheckOutcome {
    data object NotConfigured : ReleaseCheckOutcome()
    data class UpToDate(val release: GitHubReleaseInfo?) : ReleaseCheckOutcome()
    data class UpdateAvailable(val release: GitHubReleaseInfo) : ReleaseCheckOutcome()
    data class Failure(val error: AppUpdateError, val detail: String) : ReleaseCheckOutcome()
}

sealed class ApkDownloadOutcome {
    data class Ready(val apkFile: File, val release: GitHubReleaseInfo) : ApkDownloadOutcome()
    data class Failure(val error: AppUpdateError, val detail: String) : ApkDownloadOutcome()
}

class GitHubReleaseRepository(
    private val updatesDir: File,
    val prefs: AppUpdatePrefsStore,
    private val transport: AppUpdateTransport,
    private val networkChecker: AppUpdateNetworkChecker,
    private val currentVersionName: String,
    private val currentVersionCode: Long,
    private val currentSdkInt: Int
) {
    init {
        updatesDir.mkdirs()
    }

    fun apkFileFor(release: GitHubReleaseInfo): File {
        val safeSha = release.expectedSha256.take(12).ifBlank { "unverified" }
        val safeVer = release.versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(updatesDir, "sntf-$safeVer-$safeSha.apk")
    }

    fun partialFileFor(release: GitHubReleaseInfo): File =
        File(updatesDir, apkFileFor(release).name + ".part")

    fun hasCachedVerifiedApk(release: GitHubReleaseInfo): Boolean {
        val apk = apkFileFor(release)
        if (!apk.exists() || release.expectedSha256.isBlank()) return false
        return AppUpdateValidator.sha256Hex(apk)
            .equals(release.expectedSha256, ignoreCase = true)
    }

    suspend fun checkLatestRelease(repoInput: String): ReleaseCheckOutcome =
        withContext(Dispatchers.IO) {
            if (AppUpdateConfig.isPlaceholderRepo(repoInput)) {
                return@withContext ReleaseCheckOutcome.NotConfigured
            }
            val slug = AppUpdateValidator.normalizeRepoSlug(repoInput)
                ?: return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.INVALID_REPO,
                    "Expected owner/repo or https://github.com/owner/repo"
                )
            if (!networkChecker.isOnline()) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.OFFLINE,
                    "No internet connection"
                )
            }

            val releaseObj: org.json.JSONObject = try {
                val latestJson = transport.fetchText(
                    url = AppUpdateValidator.buildLatestReleaseApiUrl(slug),
                    acceptHeader = "application/vnd.github+json",
                    maxBytes = AppUpdateConfig.MAX_METADATA_BYTES
                )
                org.json.JSONObject(latestJson)
            } catch (e: SecurityException) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.INVALID_REPO,
                    e.message ?: "Blocked URL"
                )
            } catch (e: AppUpdateHttpException) {
                if (e.statusCode != 404) {
                    val err = when (e.statusCode) {
                        403, 429 -> AppUpdateError.RATE_LIMITED
                        else -> AppUpdateError.HTTP_ERROR
                    }
                    return@withContext ReleaseCheckOutcome.Failure(err, e.message ?: "HTTP ${e.statusCode}")
                }
                // `/releases/latest` returns HTTP 404 when:
                // 1. No releases are published yet
                // 2. Only pre-releases exist
                // 3. The repository does not exist or is private
                when (val fallback = resolveFallbackFromReleasesOrRepo(slug)) {
                    is FallbackReleaseResult.Found -> fallback.releaseJson
                    is FallbackReleaseResult.Error ->
                        return@withContext ReleaseCheckOutcome.Failure(fallback.error, fallback.detail)
                }
            } catch (e: Exception) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.NETWORK_ERROR,
                    e.message ?: "Network failure"
                )
            }

            val assets = try {
                AppUpdateValidator.parseReleaseAssets(releaseObj)
            } catch (e: SecurityException) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.INVALID_REPO,
                    e.message ?: "Unsafe asset URL"
                )
            } catch (e: NoApkAssetException) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.NO_APK_IN_RELEASE,
                    e.tagName
                )
            } catch (e: Exception) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.NO_RELEASE_OR_APK,
                    e.message ?: "Invalid release payload"
                )
            }

            val companionMeta = assets.companionMetadataUrl?.let { url ->
                runCatching {
                    transport.fetchText(url, "application/json", AppUpdateConfig.MAX_METADATA_BYTES)
                }.getOrNull()
            }
            val companionSha = assets.companionSha256Url?.let { url ->
                runCatching {
                    transport.fetchText(url, "text/plain", 4096L)
                }.getOrNull()
            }

            val release = try {
                AppUpdateValidator.buildReleaseInfo(assets, companionMeta, companionSha)
            } catch (e: Exception) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.NO_RELEASE_OR_APK,
                    e.message ?: "Invalid release metadata"
                )
            }

            prefs.lastCheckEpochMs = System.currentTimeMillis()

            val newer = isRemoteReleaseNewer(
                remoteVersionName = release.versionName,
                remoteVersionCode = release.versionCode,
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode
            )
            if (!newer) {
                return@withContext ReleaseCheckOutcome.UpToDate(release)
            }

            if (release.minAndroidSdk != null && release.minAndroidSdk > currentSdkInt) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.INCOMPATIBLE_SDK,
                    "Requires Android SDK ${release.minAndroidSdk}"
                )
            }

            if (!AppUpdateValidator.isValidSha256(release.expectedSha256)) {
                return@withContext ReleaseCheckOutcome.Failure(
                    AppUpdateError.MISSING_SHA256,
                    "Release does not provide a valid SHA-256 checksum"
                )
            }

            ReleaseCheckOutcome.UpdateAvailable(release)
        }

    suspend fun downloadAndVerifyApk(
        release: GitHubReleaseInfo,
        onProgress: (DownloadProgress) -> Unit,
        verifyPackageArchive: (File) -> ApkVerificationResult
    ): ApkDownloadOutcome = withContext(Dispatchers.IO) {
        if (!AppUpdateValidator.isValidSha256(release.expectedSha256)) {
            return@withContext ApkDownloadOutcome.Failure(
                AppUpdateError.MISSING_SHA256,
                "Missing expected SHA-256 checksum"
            )
        }
        if (!AppUpdateValidator.isSafeGitHubUrl(release.apkDownloadUrl)) {
            return@withContext ApkDownloadOutcome.Failure(
                AppUpdateError.INVALID_REPO,
                "Blocked non-GitHub APK URL"
            )
        }

        val finalApk = apkFileFor(release)
        val partial = partialFileFor(release)

        // Reuse cached verified APK if already downloaded previously
        if (!hasCachedVerifiedApk(release)) {
            if (!networkChecker.isOnline()) {
                return@withContext ApkDownloadOutcome.Failure(
                    AppUpdateError.OFFLINE,
                    "No internet connection"
                )
            }

            try {
                transport.downloadFileWithResume(
                    url = release.apkDownloadUrl,
                    partialFile = partial,
                    expectedSizeBytes = release.apkSizeBytes
                ) { downloaded, total ->
                    onProgress(DownloadProgress(downloadedBytes = downloaded, totalBytes = total))
                }
            } catch (e: SecurityException) {
                return@withContext ApkDownloadOutcome.Failure(
                    AppUpdateError.INVALID_REPO,
                    e.message ?: "Blocked URL"
                )
            } catch (e: AppUpdateHttpException) {
                val err = if (e.statusCode == 403 || e.statusCode == 429) {
                    AppUpdateError.RATE_LIMITED
                } else {
                    AppUpdateError.HTTP_ERROR
                }
                return@withContext ApkDownloadOutcome.Failure(err, e.message ?: "HTTP ${e.statusCode}")
            } catch (e: Exception) {
                return@withContext ApkDownloadOutcome.Failure(
                    AppUpdateError.NETWORK_ERROR,
                    e.message ?: "Download interrupted"
                )
            }

            // Mandatory SHA-256 check before promoting .part to final APK
            val actualSha = AppUpdateValidator.sha256Hex(partial)
            if (!actualSha.equals(release.expectedSha256, ignoreCase = true)) {
                partial.delete()
                return@withContext ApkDownloadOutcome.Failure(
                    AppUpdateError.INTEGRITY_FAILED,
                    "SHA-256 mismatch (expected ${release.expectedSha256.take(12)}, got ${actualSha.take(12)})"
                )
            }

            if (finalApk.exists()) finalApk.delete()
            if (!partial.renameTo(finalApk)) {
                partial.copyTo(finalApk, overwrite = true)
                partial.delete()
            }
        } else {
            onProgress(
                DownloadProgress(
                    downloadedBytes = release.apkSizeBytes,
                    totalBytes = release.apkSizeBytes
                )
            )
        }

        // Verify packageName, versionCode, minSdk, and signing certificate match
        when (val pkgCheck = verifyPackageArchive(finalApk)) {
            is ApkVerificationResult.Valid -> {
                pruneOldApks(keepFile = finalApk)
                ApkDownloadOutcome.Ready(finalApk, release)
            }
            is ApkVerificationResult.Invalid -> {
                finalApk.delete()
                ApkDownloadOutcome.Failure(pkgCheck.error, pkgCheck.reason)
            }
        }
    }

    private fun pruneOldApks(keepFile: File) {
        updatesDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name != keepFile.name && file.name.endsWith(".apk")) {
                file.delete()
            }
        }
    }

    private sealed class FallbackReleaseResult {
        data class Found(val releaseJson: org.json.JSONObject) : FallbackReleaseResult()
        data class Error(val error: AppUpdateError, val detail: String) : FallbackReleaseResult()
    }

    private suspend fun resolveFallbackFromReleasesOrRepo(slug: String): FallbackReleaseResult {
        return try {
            val releasesJson = transport.fetchText(
                url = AppUpdateValidator.buildReleasesListApiUrl(slug),
                acceptHeader = "application/vnd.github+json",
                maxBytes = AppUpdateConfig.MAX_METADATA_BYTES
            )
            val latestPublished = AppUpdateValidator.selectLatestPublishedReleaseJson(releasesJson)
            if (latestPublished == null) {
                FallbackReleaseResult.Error(AppUpdateError.NO_RELEASES_PUBLISHED, slug)
            } else {
                FallbackReleaseResult.Found(latestPublished)
            }
        } catch (e: AppUpdateHttpException) {
            when (e.statusCode) {
                403, 429 -> FallbackReleaseResult.Error(
                    AppUpdateError.RATE_LIMITED,
                    e.message ?: "HTTP ${e.statusCode}"
                )
                404 -> verifyRepoExistsOrNotFound(slug)
                else -> FallbackReleaseResult.Error(
                    AppUpdateError.HTTP_ERROR,
                    e.message ?: "HTTP ${e.statusCode}"
                )
            }
        } catch (e: Exception) {
            FallbackReleaseResult.Error(
                AppUpdateError.NETWORK_ERROR,
                e.message ?: "Network failure"
            )
        }
    }

    private suspend fun verifyRepoExistsOrNotFound(slug: String): FallbackReleaseResult {
        return try {
            transport.fetchText(
                url = AppUpdateValidator.buildRepoApiUrl(slug),
                acceptHeader = "application/vnd.github+json",
                maxBytes = AppUpdateConfig.MAX_METADATA_BYTES
            )
            FallbackReleaseResult.Error(AppUpdateError.NO_RELEASES_PUBLISHED, slug)
        } catch (e: AppUpdateHttpException) {
            when (e.statusCode) {
                404 -> FallbackReleaseResult.Error(AppUpdateError.REPO_NOT_FOUND, slug)
                403, 429 -> FallbackReleaseResult.Error(
                    AppUpdateError.RATE_LIMITED,
                    e.message ?: "HTTP ${e.statusCode}"
                )
                else -> FallbackReleaseResult.Error(
                    AppUpdateError.HTTP_ERROR,
                    e.message ?: "HTTP ${e.statusCode}"
                )
            }
        } catch (e: Exception) {
            FallbackReleaseResult.Error(
                AppUpdateError.NETWORK_ERROR,
                e.message ?: "Network failure"
            )
        }
    }
}
