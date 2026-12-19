package com.example.data.update

import androidx.compose.runtime.Immutable

@Immutable
data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val versionCode: Long?,
    val releaseTitle: String,
    val publishedAt: String,
    val releaseNotes: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val expectedSha256: String,
    val minAndroidSdk: Int? = null
)

enum class AppUpdateStatus {
    IDLE,
    NOT_CONFIGURED,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    VERIFYING,
    PERMISSION_REQUIRED,
    READY_TO_INSTALL,
    INSTALLING,
    UPDATED,
    ERROR
}

enum class AppUpdateError {
    NONE,
    NOT_CONFIGURED,
    OFFLINE,
    INVALID_REPO,
    HTTP_ERROR,
    RATE_LIMITED,
    REPO_NOT_FOUND,
    NO_RELEASES_PUBLISHED,
    NO_APK_IN_RELEASE,
    NO_RELEASE_OR_APK,
    MISSING_SHA256,
    NETWORK_ERROR,
    INTEGRITY_FAILED,
    INCOMPATIBLE_PACKAGE,
    INCOMPATIBLE_VERSION,
    INCOMPATIBLE_SDK,
    SIGNATURE_MISMATCH,
    PERMISSION_DENIED,
    INSTALL_CANCELLED,
    INSTALL_FAILED,
    STORAGE_ERROR
}

@Immutable
data class DownloadProgress(
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L
) {
    val fraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)
}

@Immutable
data class AppUpdateUiState(
    val status: AppUpdateStatus = AppUpdateStatus.IDLE,
    val error: AppUpdateError = AppUpdateError.NONE,
    val errorDetail: String? = null,
    val currentVersionName: String = "1.0",
    val currentVersionCode: Long = 1L,
    val latestRelease: GitHubReleaseInfo? = null,
    val progress: DownloadProgress = DownloadProgress(),
    val autoCheckEnabled: Boolean = true,
    val repoInput: String = AppUpdateConfig.DEFAULT_GITHUB_REPO,
    val lastCheckEpochMs: Long = 0L,
    val hasDownloadedApk: Boolean = false,
    val justUpdatedVersionName: String? = null
) {
    val hasUpdateBadge: Boolean
        get() = status == AppUpdateStatus.UPDATE_AVAILABLE ||
            status == AppUpdateStatus.READY_TO_INSTALL ||
            status == AppUpdateStatus.PERMISSION_REQUIRED
}

/**
 * Compares two version strings (e.g. "v1.2.0" vs "1.1.9") segment by segment.
 */
fun compareSemanticVersions(candidate: String, current: String): Int {
    val aClean = candidate.trim().removePrefix("v").removePrefix("V")
    val bClean = current.trim().removePrefix("v").removePrefix("V")
    val (aCore, aSuffix) = aClean.split('-', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    val (bCore, bSuffix) = bClean.split('-', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    val aParts = aCore.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val bParts = bCore.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val maxLen = maxOf(aParts.size, bParts.size)
    for (i in 0 until maxLen) {
        val diff = aParts.getOrElse(i) { 0 }.compareTo(bParts.getOrElse(i) { 0 })
        if (diff != 0) return diff
    }
    if (aSuffix == bSuffix) return 0
    if (aSuffix.isEmpty()) return 1
    if (bSuffix.isEmpty()) return -1
    return aSuffix.compareTo(bSuffix, ignoreCase = true)
}

fun isRemoteReleaseNewer(
    remoteVersionName: String,
    remoteVersionCode: Long?,
    currentVersionName: String,
    currentVersionCode: Long
): Boolean {
    if (remoteVersionCode != null && remoteVersionCode > 0L) {
        return remoteVersionCode > currentVersionCode
    }
    return compareSemanticVersions(remoteVersionName, currentVersionName) > 0
}
