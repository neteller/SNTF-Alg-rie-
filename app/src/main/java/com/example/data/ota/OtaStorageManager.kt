package com.example.data.ota

import android.content.Context
import android.content.SharedPreferences
import java.io.File

/**
 * Lightweight preference store abstraction for OTA state (separate from user theme/language/Room DB).
 */
interface OtaPrefsStore {
    var activeDataVersion: String
    var activePublishedAt: String
    var isUsingOtaData: Boolean
    var autoCheckEnabled: Boolean
    var manifestUrl: String
    var lastCheckEpochMs: Long
    var previousDataVersion: String
    var previousPublishedAt: String
}

class AndroidOtaPrefsStore(context: Context) : OtaPrefsStore {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sntf_ota_prefs", Context.MODE_PRIVATE)

    override var activeDataVersion: String
        get() = prefs.getString(KEY_ACTIVE_VERSION, OtaConfig.BUILT_IN_DATA_VERSION)
            ?: OtaConfig.BUILT_IN_DATA_VERSION
        set(value) = prefs.edit().putString(KEY_ACTIVE_VERSION, value).apply()

    override var activePublishedAt: String
        get() = prefs.getString(KEY_ACTIVE_PUBLISHED_AT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ACTIVE_PUBLISHED_AT, value).apply()

    override var isUsingOtaData: Boolean
        get() = prefs.getBoolean(KEY_USING_OTA, false)
        set(value) = prefs.edit().putBoolean(KEY_USING_OTA, value).apply()

    override var autoCheckEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CHECK, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CHECK, value).apply()

    override var manifestUrl: String
        get() = prefs.getString(KEY_MANIFEST_URL, OtaConfig.DEFAULT_MANIFEST_URL)
            ?: OtaConfig.DEFAULT_MANIFEST_URL
        set(value) = prefs.edit().putString(KEY_MANIFEST_URL, value).apply()

    override var lastCheckEpochMs: Long
        get() = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_CHECK_MS, value).apply()

    override var previousDataVersion: String
        get() = prefs.getString(KEY_PREVIOUS_VERSION, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PREVIOUS_VERSION, value).apply()

    override var previousPublishedAt: String
        get() = prefs.getString(KEY_PREVIOUS_PUBLISHED_AT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PREVIOUS_PUBLISHED_AT, value).apply()

    private companion object {
        const val KEY_ACTIVE_VERSION = "active_data_version"
        const val KEY_ACTIVE_PUBLISHED_AT = "active_published_at"
        const val KEY_USING_OTA = "is_using_ota_data"
        const val KEY_AUTO_CHECK = "auto_check_enabled"
        const val KEY_MANIFEST_URL = "manifest_url"
        const val KEY_LAST_CHECK_MS = "last_check_epoch_ms"
        const val KEY_PREVIOUS_VERSION = "previous_data_version"
        const val KEY_PREVIOUS_PUBLISHED_AT = "previous_published_at"
    }
}

/**
 * Manages internal app storage for OTA bundles:
 * - `current/`   active validated JSON files
 * - `previous/`  backup of the previously active version for instant rollback
 * - `staging/`   isolated workspace where downloads are staged & verified before swapping
 * - `cache/`     content-addressed SHA-256 cache (`<sha256>.json`)
 * - `partial/`   resumable download fragments (`<sha256>.part`)
 *
 * User favorites (`sntf_db`) and app settings (`sntf_prefs`) are stored separately and never touched.
 */
class OtaStorageManager(
    val rootDir: File,
    val prefs: OtaPrefsStore
) {
    val currentDir: File = File(rootDir, "current")
    val previousDir: File = File(rootDir, "previous")
    val stagingDir: File = File(rootDir, "staging")
    val cacheDir: File = File(rootDir, "cache")
    val partialDir: File = File(rootDir, "partial")

    init {
        listOf(currentDir, previousDir, stagingDir, cacheDir, partialDir).forEach { it.mkdirs() }
    }

    fun hasBackup(): Boolean =
        prefs.previousDataVersion.isNotBlank() &&
            File(previousDir, OtaConfig.FILE_METADATA).exists()

    fun hasCurrentBundle(): Boolean =
        prefs.isUsingOtaData &&
            OtaConfig.REQUIRED_FILES.all { rel ->
                OtaValidator.resolveSafeChild(currentDir, rel)?.exists() == true
            }

    fun resetStaging() {
        if (stagingDir.exists()) stagingDir.deleteRecursively()
        stagingDir.mkdirs()
    }

    fun findLocalFileWithHash(relativePath: String, expectedSha256: String): File? {
        val currentFile = OtaValidator.resolveSafeChild(currentDir, relativePath)
        if (currentFile != null && currentFile.exists() &&
            OtaValidator.sha256Hex(currentFile).equals(expectedSha256, ignoreCase = true)
        ) {
            return currentFile
        }
        val cached = cacheFileFor(expectedSha256)
        if (cached != null && cached.exists() &&
            OtaValidator.sha256Hex(cached).equals(expectedSha256, ignoreCase = true)
        ) {
            return cached
        }
        return null
    }

    fun cacheFileFor(sha256: String): File? {
        if (!OtaValidator.isValidSha256(sha256)) return null
        return File(cacheDir, "${sha256.lowercase()}.json")
    }

    fun partialFileFor(sha256: String): File? {
        if (!OtaValidator.isValidSha256(sha256)) return null
        return File(partialDir, "${sha256.lowercase()}.part")
    }

    fun copyIntoStaging(source: File, relativePath: String): File {
        val dest = OtaValidator.resolveSafeChild(stagingDir, relativePath)
            ?: throw SecurityException("Unsafe staging path: $relativePath")
        dest.parentFile?.mkdirs()
        source.copyTo(dest, overwrite = true)
        return dest
    }

    fun storeInCache(source: File, sha256: String) {
        val cached = cacheFileFor(sha256) ?: return
        cached.parentFile?.mkdirs()
        if (!cached.exists()) {
            source.copyTo(cached, overwrite = true)
        }
    }

    /**
     * Atomically promotes `staging/` to `current/` while preserving the old `current/` in `previous/`.
     * Never writes partial updates directly into `current/`.
     */
    fun commitStagingAsCurrent(newVersion: String, newPublishedAt: String, manifestJson: String) {
        // Persist manifest inside staging before swapping
        File(stagingDir, "manifest.json").writeText(manifestJson, Charsets.UTF_8)

        val hadCurrent = hasCurrentBundle()
        val oldVersion = prefs.activeDataVersion
        val oldPublishedAt = prefs.activePublishedAt
        val tempBackup = File(rootDir, "previous_tmp_${System.currentTimeMillis()}")
        val hadPrevious = previousDir.exists()

        try {
            if (hadCurrent) {
                if (tempBackup.exists()) tempBackup.deleteRecursively()
                if (!currentDir.renameTo(tempBackup)) {
                    currentDir.copyRecursively(tempBackup, overwrite = true)
                    currentDir.deleteRecursively()
                }
            } else if (currentDir.exists()) {
                currentDir.deleteRecursively()
            }

            if (!stagingDir.renameTo(currentDir)) {
                stagingDir.copyRecursively(currentDir, overwrite = true)
                stagingDir.deleteRecursively()
            }
            stagingDir.mkdirs()

            if (hadCurrent && tempBackup.exists()) {
                if (previousDir.exists()) previousDir.deleteRecursively()
                if (!tempBackup.renameTo(previousDir)) {
                    tempBackup.copyRecursively(previousDir, overwrite = true)
                    tempBackup.deleteRecursively()
                }
                prefs.previousDataVersion = oldVersion
                prefs.previousPublishedAt = oldPublishedAt
            } else if (!hadPrevious) {
                previousDir.mkdirs()
            }

            prefs.activeDataVersion = newVersion
            prefs.activePublishedAt = newPublishedAt
            prefs.isUsingOtaData = true
        } catch (t: Throwable) {
            // Best-effort recovery if swap threw mid-flight
            if (!currentDir.exists() && tempBackup.exists()) {
                tempBackup.renameTo(currentDir)
            }
            if (!currentDir.exists()) currentDir.mkdirs()
            if (!stagingDir.exists()) stagingDir.mkdirs()
            if (!previousDir.exists()) previousDir.mkdirs()
            throw t
        }
    }

    /**
     * Rolls `current/` back to `previous/`. Returns the restored version string, or null if no
     * valid backup exists (caller should then fall back to built-in compiled timetables).
     */
    fun rollbackToPrevious(): Pair<String, String>? {
        if (!hasBackup()) {
            clearCurrentToBuiltIn()
            return null
        }
        val prevVersion = prefs.previousDataVersion
        val prevPublishedAt = prefs.previousPublishedAt

        val failedDir = File(rootDir, "failed_${System.currentTimeMillis()}")
        if (currentDir.exists()) {
            currentDir.renameTo(failedDir)
        }
        if (!previousDir.renameTo(currentDir)) {
            previousDir.copyRecursively(currentDir, overwrite = true)
            previousDir.deleteRecursively()
        }
        previousDir.mkdirs()
        if (failedDir.exists()) failedDir.deleteRecursively()

        prefs.activeDataVersion = prevVersion
        prefs.activePublishedAt = prevPublishedAt
        prefs.isUsingOtaData = true
        prefs.previousDataVersion = ""
        prefs.previousPublishedAt = ""
        return prevVersion to prevPublishedAt
    }

    fun clearCurrentToBuiltIn() {
        if (currentDir.exists()) currentDir.deleteRecursively()
        currentDir.mkdirs()
        prefs.activeDataVersion = OtaConfig.BUILT_IN_DATA_VERSION
        prefs.activePublishedAt = ""
        prefs.isUsingOtaData = false
    }

    /**
     * Keeps the SHA-256 cache bounded by removing entries not referenced by active/backup bundles.
     */
    fun pruneCache(activeSha256s: Set<String>) {
        val keep = activeSha256s.map { "${it.lowercase()}.json" }.toSet()
        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in keep) {
                file.delete()
            }
        }
        partialDir.listFiles()?.forEach { file ->
            if (file.isFile && System.currentTimeMillis() - file.lastModified() > 24L * 60L * 60L * 1000L) {
                file.delete()
            }
        }
    }
}
