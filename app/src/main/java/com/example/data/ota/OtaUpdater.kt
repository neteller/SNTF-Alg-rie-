package com.example.data.ota

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request

interface OtaNetworkChecker {
    fun isOnline(): Boolean
}

class AlwaysOnlineNetworkChecker : OtaNetworkChecker {
    override fun isOnline(): Boolean = true
}

/**
 * Abstraction over HTTPS transport so production enforces strict GitHub HTTPS allowlisting
 * while unit tests can inject deterministic fake responses cleanly.
 */
interface OtaTransport {
    suspend fun fetchText(url: String, maxBytes: Long): String
    suspend fun downloadFile(
        url: String,
        partialFile: File,
        expectedSizeBytes: Long,
        onBytesAdvanced: (downloadedTotal: Long) -> Unit
    )
}

class OtaHttpException(val statusCode: Int, message: String) : IOException(message)

/**
 * Production OkHttp HTTPS transport:
 * - TLS 1.2/1.3 only (`ConnectionSpec.MODERN_TLS`)
 * - Validates every request AND every HTTP redirect target against [OtaValidator.isSafeGitHubHttpsUrl]
 * - Supports HTTP `Range: bytes=<offset>-` resume when downloading interrupted files
 * - Enforces hard byte limits to prevent unbounded downloads
 */
class OkHttpOtaTransport : OtaTransport {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .connectTimeout(OtaConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(OtaConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private fun executeWithValidatedRedirects(buildRequest: (String) -> Request, initialUrl: String): okhttp3.Response {
        var currentUrl = initialUrl
        repeat(5) {
            if (!OtaValidator.isSafeGitHubHttpsUrl(currentUrl)) {
                throw SecurityException("Blocked non-allowed URL: $currentUrl")
            }
            val response = client.newCall(buildRequest(currentUrl)).execute()
            if (response.code in 301..308) {
                val location = response.header("Location")
                response.close()
                if (location.isNullOrBlank()) {
                    throw OtaHttpException(response.code, "Redirect missing Location header")
                }
                currentUrl = java.net.URI(currentUrl).resolve(location).toString()
            } else {
                return response
            }
        }
        throw IOException("Too many redirects")
    }

    override suspend fun fetchText(url: String, maxBytes: Long): String = withContext(Dispatchers.IO) {
        val response = executeWithValidatedRedirects(
            buildRequest = { target ->
                Request.Builder()
                    .url(target)
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-cache")
                    .build()
            },
            initialUrl = url
        )
        response.use { res ->
            if (!res.isSuccessful) {
                throw OtaHttpException(res.code, "HTTP ${res.code} while fetching manifest")
            }
            val body = res.body ?: throw IOException("Empty response body")
            val contentLength = body.contentLength()
            if (contentLength > maxBytes) {
                throw IOException("Manifest exceeds max allowed size ($contentLength bytes)")
            }
            body.byteStream().use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IOException("Manifest exceeded max allowed size")
                    }
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        }
    }

    override suspend fun downloadFile(
        url: String,
        partialFile: File,
        expectedSizeBytes: Long,
        onBytesAdvanced: (downloadedTotal: Long) -> Unit
    ) = withContext(Dispatchers.IO) {
        partialFile.parentFile?.mkdirs()
        var existingBytes = if (partialFile.exists()) partialFile.length() else 0L
        if (existingBytes > expectedSizeBytes) {
            partialFile.delete()
            existingBytes = 0L
        }

        val response = executeWithValidatedRedirects(
            buildRequest = { target ->
                val builder = Request.Builder()
                    .url(target)
                    .header("Accept", "application/json")
                if (existingBytes > 0L) {
                    builder.header("Range", "bytes=$existingBytes-")
                }
                builder.build()
            },
            initialUrl = url
        )

        response.use { res ->
            // Handle 416 Range Not Satisfiable by restarting from byte 0
            if (res.code == 416 && existingBytes > 0L) {
                partialFile.delete()
                return@withContext downloadFile(url, partialFile, expectedSizeBytes, onBytesAdvanced)
            }
            if (!res.isSuccessful) {
                throw OtaHttpException(res.code, "HTTP ${res.code} downloading file")
            }
            val body = res.body ?: throw IOException("Empty download body")
            val isResumed = res.code == 206 && existingBytes > 0L
            val append = isResumed
            var written = if (isResumed) existingBytes else 0L

            FileOutputStream(partialFile, append).use { output ->
                body.byteStream().use { input ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        written += read
                        if (written > OtaConfig.MAX_FILE_BYTES) {
                            throw IOException("File exceeded maximum allowed size")
                        }
                        output.write(buf, 0, read)
                        onBytesAdvanced(written)
                    }
                }
            }
        }
    }
}

sealed class OtaCheckOutcome {
    data object NotConfigured : OtaCheckOutcome()
    data class UpToDate(val currentVersion: String) : OtaCheckOutcome()
    data class UpdateAvailable(
        val manifest: OtaManifest,
        val rawManifestJson: String,
        val filesToDownload: List<OtaFileEntry>,
        val bytesToDownload: Long
    ) : OtaCheckOutcome()

    data class Failure(val code: OtaErrorCode, val detail: String) : OtaCheckOutcome()
}

sealed class OtaInstallOutcome {
    data class Installed(
        val version: String,
        val publishedAt: String,
        val bundle: OtaScheduleBundle,
        val downloadedFiles: Int,
        val skippedFiles: Int
    ) : OtaInstallOutcome()

    data class RolledBack(
        val restoredVersion: String?,
        val reason: String
    ) : OtaInstallOutcome()

    data class Failure(val code: OtaErrorCode, val detail: String) : OtaInstallOutcome()
}

/**
 * Coordinates differential SHA-256 GitHub OTA checks, resumable downloads, caching,
 * full pre-swap validation, atomic replacement, and automatic rollback.
 */
class OtaUpdater(
    private val storage: OtaStorageManager,
    private val transport: OtaTransport,
    private val networkChecker: OtaNetworkChecker,
    private val appVersionCode: Int,
    private val signingPublicKeyBase64: String = OtaConfig.PUBLIC_SIGNING_KEY_BASE64
) {
    /**
     * Checks the remote `version.json` and computes the exact differential set of files to download.
     */
    suspend fun checkForUpdate(manifestUrl: String): OtaCheckOutcome = withContext(Dispatchers.IO) {
        val trimmedUrl = manifestUrl.trim()
        if (OtaConfig.isPlaceholderUrl(trimmedUrl) || trimmedUrl.isEmpty()) {
            return@withContext OtaCheckOutcome.NotConfigured
        }
        if (!OtaValidator.isSafeGitHubHttpsUrl(trimmedUrl)) {
            return@withContext OtaCheckOutcome.Failure(
                OtaErrorCode.INVALID_URL,
                "HTTPS GitHub URL required"
            )
        }
        if (!networkChecker.isOnline()) {
            return@withContext OtaCheckOutcome.Failure(OtaErrorCode.OFFLINE, "No network connection")
        }

        val rawJson = try {
            transport.fetchText(trimmedUrl, OtaConfig.MAX_MANIFEST_BYTES)
        } catch (e: SecurityException) {
            return@withContext OtaCheckOutcome.Failure(OtaErrorCode.INVALID_URL, e.message ?: "Blocked URL")
        } catch (e: OtaHttpException) {
            return@withContext OtaCheckOutcome.Failure(OtaErrorCode.HTTP_ERROR, e.message ?: "HTTP error")
        } catch (e: Exception) {
            return@withContext OtaCheckOutcome.Failure(OtaErrorCode.NETWORK_ERROR, e.message ?: "Network error")
        }

        val manifest = try {
            OtaBundleCodec.decodeManifest(rawJson)
        } catch (e: Exception) {
            return@withContext OtaCheckOutcome.Failure(
                OtaErrorCode.INVALID_MANIFEST,
                e.message ?: "Malformed JSON manifest"
            )
        }

        val structureResult = OtaValidator.validateManifestStructure(manifest)
        if (structureResult is BundleValidationResult.Invalid) {
            return@withContext OtaCheckOutcome.Failure(OtaErrorCode.INVALID_MANIFEST, structureResult.reason)
        }

        if (manifest.minAppVersionCode > appVersionCode) {
            return@withContext OtaCheckOutcome.Failure(
                OtaErrorCode.INCOMPATIBLE_APP_VERSION,
                "Requires app versionCode >= ${manifest.minAppVersionCode}"
            )
        }

        if (!OtaValidator.verifyManifestSignature(manifest, signingPublicKeyBase64)) {
            return@withContext OtaCheckOutcome.Failure(
                OtaErrorCode.SIGNATURE_INVALID,
                "Manifest ECDSA signature invalid"
            )
        }

        storage.prefs.lastCheckEpochMs = System.currentTimeMillis()

        val activeVersion = storage.prefs.activeDataVersion
        if (compareVersions(manifest.dataVersion, activeVersion) <= 0) {
            return@withContext OtaCheckOutcome.UpToDate(activeVersion)
        }

        val toDownload = manifest.files.filter { entry ->
            storage.findLocalFileWithHash(entry.path, entry.sha256) == null
        }
        val bytesToDownload = toDownload.sumOf { it.sizeBytes }
        OtaCheckOutcome.UpdateAvailable(
            manifest = manifest,
            rawManifestJson = rawJson,
            filesToDownload = toDownload,
            bytesToDownload = bytesToDownload
        )
    }

    /**
     * Downloads only changed/missing files into `staging/`, verifies SHA-256 on every file,
     * validates the complete merged timetable bundle, swaps atomically, and invokes [applyBundle].
     * Automatically rolls back if applying throws or returns false.
     */
    suspend fun downloadAndInstall(
        manifest: OtaManifest,
        rawManifestJson: String,
        onProgress: (OtaProgress) -> Unit,
        onPhaseChanged: (OtaStatus) -> Unit,
        applyBundle: (OtaScheduleBundle) -> Boolean
    ): OtaInstallOutcome = withContext(Dispatchers.IO) {
        if (!networkChecker.isOnline()) {
            val needDownload = manifest.files.any {
                storage.findLocalFileWithHash(it.path, it.sha256) == null
            }
            if (needDownload) {
                return@withContext OtaInstallOutcome.Failure(OtaErrorCode.OFFLINE, "No network connection")
            }
        }

        try {
            storage.resetStaging()
            val filesToDownload = mutableListOf<OtaFileEntry>()
            val reusableFiles = mutableListOf<Pair<OtaFileEntry, File>>()

            for (entry in manifest.files) {
                val localMatch = storage.findLocalFileWithHash(entry.path, entry.sha256)
                if (localMatch != null) {
                    reusableFiles.add(entry to localMatch)
                } else {
                    filesToDownload.add(entry)
                }
            }

            val totalBytes = filesToDownload.sumOf { it.sizeBytes }
            var completedFiles = reusableFiles.size
            var completedBytes = 0L

            onPhaseChanged(OtaStatus.DOWNLOADING)
            onProgress(
                OtaProgress(
                    completedFiles = completedFiles,
                    totalFiles = manifest.files.size,
                    skippedFiles = reusableFiles.size,
                    downloadedBytes = 0L,
                    totalBytes = totalBytes,
                    currentFile = filesToDownload.firstOrNull()?.path ?: ""
                )
            )

            // Copy unchanged/cached files into staging first
            for ((entry, sourceFile) in reusableFiles) {
                storage.copyIntoStaging(sourceFile, entry.path)
            }

            // Download only new/modified files with resume + SHA-256 verification
            for (entry in filesToDownload) {
                val fileUrl = OtaValidator.buildSafeFileUrl(manifest.baseUrl, entry.path)
                    ?: return@withContext OtaInstallOutcome.Failure(
                        OtaErrorCode.INVALID_URL,
                        "Blocked URL for ${entry.path}"
                    )
                val partialFile = storage.partialFileFor(entry.sha256)
                    ?: return@withContext OtaInstallOutcome.Failure(
                        OtaErrorCode.INTEGRITY_FAILED,
                        "Invalid SHA-256 for ${entry.path}"
                    )

                val baseBytes = completedBytes
                try {
                    transport.downloadFile(
                        url = fileUrl,
                        partialFile = partialFile,
                        expectedSizeBytes = entry.sizeBytes
                    ) { fileDownloadedSoFar ->
                        onProgress(
                            OtaProgress(
                                completedFiles = completedFiles,
                                totalFiles = manifest.files.size,
                                skippedFiles = reusableFiles.size,
                                downloadedBytes = (baseBytes + fileDownloadedSoFar).coerceAtMost(totalBytes),
                                totalBytes = totalBytes,
                                currentFile = entry.path
                            )
                        )
                    }
                } catch (e: SecurityException) {
                    return@withContext OtaInstallOutcome.Failure(OtaErrorCode.INVALID_URL, e.message ?: "Blocked URL")
                } catch (e: OtaHttpException) {
                    return@withContext OtaInstallOutcome.Failure(OtaErrorCode.HTTP_ERROR, e.message ?: "HTTP error")
                } catch (e: Exception) {
                    return@withContext OtaInstallOutcome.Failure(
                        OtaErrorCode.NETWORK_ERROR,
                        e.message ?: "Network interrupted"
                    )
                }

                // Verify individual file integrity before moving out of partial/
                val actualSha = OtaValidator.sha256Hex(partialFile)
                if (!actualSha.equals(entry.sha256, ignoreCase = true)) {
                    partialFile.delete()
                    return@withContext OtaInstallOutcome.Failure(
                        OtaErrorCode.INTEGRITY_FAILED,
                        "SHA-256 mismatch on ${entry.path}"
                    )
                }

                storage.copyIntoStaging(partialFile, entry.path)
                storage.storeInCache(partialFile, entry.sha256)
                partialFile.delete()

                completedFiles += 1
                completedBytes += entry.sizeBytes
                onProgress(
                    OtaProgress(
                        completedFiles = completedFiles,
                        totalFiles = manifest.files.size,
                        skippedFiles = reusableFiles.size,
                        downloadedBytes = completedBytes,
                        totalBytes = totalBytes,
                        currentFile = entry.path
                    )
                )
            }

            // Full verification phase before touching current/
            onPhaseChanged(OtaStatus.VERIFYING)
            for (entry in manifest.files) {
                val stagedFile = OtaValidator.resolveSafeChild(storage.stagingDir, entry.path)
                    ?: return@withContext OtaInstallOutcome.Failure(
                        OtaErrorCode.INTEGRITY_FAILED,
                        "Missing staged file ${entry.path}"
                    )
                if (!stagedFile.exists() || !OtaValidator.sha256Hex(stagedFile).equals(entry.sha256, ignoreCase = true)) {
                    return@withContext OtaInstallOutcome.Failure(
                        OtaErrorCode.INTEGRITY_FAILED,
                        "Final verification failed for ${entry.path}"
                    )
                }
            }

            val bundle = try {
                OtaBundleCodec.decodeBundleFromDirectory(
                    dir = storage.stagingDir,
                    dataVersion = manifest.dataVersion,
                    publishedAt = manifest.publishedAt
                )
            } catch (e: Exception) {
                return@withContext OtaInstallOutcome.Failure(
                    OtaErrorCode.VALIDATION_FAILED,
                    e.message ?: "JSON parse error"
                )
            }

            val validation = OtaValidator.validateBundle(bundle)
            if (validation is BundleValidationResult.Invalid) {
                return@withContext OtaInstallOutcome.Failure(
                    OtaErrorCode.VALIDATION_FAILED,
                    validation.reason
                )
            }

            // Atomic install phase
            onPhaseChanged(OtaStatus.INSTALLING)
            storage.commitStagingAsCurrent(
                newVersion = manifest.dataVersion,
                newPublishedAt = manifest.publishedAt,
                manifestJson = rawManifestJson
            )

            // Apply live to schedule engine; auto-rollback if applying fails
            val applied = runCatching { applyBundle(bundle) }.getOrDefault(false)
            if (!applied) {
                val restored = storage.rollbackToPrevious()
                return@withContext OtaInstallOutcome.RolledBack(
                    restoredVersion = restored?.first ?: OtaConfig.BUILT_IN_DATA_VERSION,
                    reason = "Failed to apply new timetable bundle"
                )
            }

            storage.pruneCache(manifest.files.map { it.sha256 }.toSet())

            OtaInstallOutcome.Installed(
                version = manifest.dataVersion,
                publishedAt = manifest.publishedAt,
                bundle = bundle,
                downloadedFiles = filesToDownload.size,
                skippedFiles = reusableFiles.size
            )
        } catch (e: Exception) {
            storage.resetStaging()
            OtaInstallOutcome.Failure(OtaErrorCode.STORAGE_ERROR, e.message ?: "Storage error")
        }
    }

    /**
     * Loads the active installed OTA bundle at app startup.
     * Automatically rolls back to `previous/` (or returns null for built-in defaults) if corrupted.
     */
    fun loadInstalledBundleSafely(): Pair<OtaScheduleBundle?, Boolean> {
        if (!storage.hasCurrentBundle()) return null to false
        val firstTry = runCatching {
            val bundle = OtaBundleCodec.decodeBundleFromDirectory(
                dir = storage.currentDir,
                dataVersion = storage.prefs.activeDataVersion,
                publishedAt = storage.prefs.activePublishedAt
            )
            if (OtaValidator.validateBundle(bundle) !is BundleValidationResult.Valid) {
                throw IllegalStateException("Installed OTA bundle failed validation")
            }
            bundle
        }
        if (firstTry.isSuccess) return firstTry.getOrThrow() to false

        // Corrupted current/ bundle -> attempt automatic rollback to previous/
        val restored = storage.rollbackToPrevious() ?: return null to true
        val secondTry = runCatching {
            val bundle = OtaBundleCodec.decodeBundleFromDirectory(
                dir = storage.currentDir,
                dataVersion = restored.first,
                publishedAt = restored.second
            )
            if (OtaValidator.validateBundle(bundle) !is BundleValidationResult.Valid) {
                throw IllegalStateException("Backup OTA bundle failed validation")
            }
            bundle
        }
        return if (secondTry.isSuccess) {
            secondTry.getOrThrow() to true
        } else {
            storage.clearCurrentToBuiltIn()
            null to true
        }
    }
}
