package com.example.data.ota

import androidx.compose.runtime.Immutable
import com.example.data.model.RouteSuggestion
import com.example.data.model.Station
import com.example.data.model.TrainService
import com.example.data.model.TransitLine

@Immutable
data class OtaFileEntry(
    val path: String,
    val sha256: String,
    val sizeBytes: Long
)

@Immutable
data class OtaManifest(
    val schemaVersion: Int,
    val dataVersion: String,
    val minAppVersionCode: Int,
    val publishedAt: String,
    val baseUrl: String,
    val releaseNotesFr: String,
    val releaseNotesAr: String,
    val files: List<OtaFileEntry>,
    val signature: String? = null
)

data class OtaMetadata(
    val effectiveDateFr: String,
    val effectiveDateAr: String,
    val officialWebsite: String
)

data class OtaScheduleBundle(
    val dataVersion: String,
    val publishedAt: String,
    val metadata: OtaMetadata,
    val stations: List<Station>,
    val lines: List<TransitLine>,
    val suggestions: List<RouteSuggestion>,
    val trains: List<TrainService>
)

enum class OtaStatus {
    IDLE,
    NOT_CONFIGURED,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    VERIFYING,
    INSTALLING,
    UPDATED,
    ROLLED_BACK,
    ERROR
}

enum class OtaErrorCode {
    NONE,
    NOT_CONFIGURED,
    OFFLINE,
    INVALID_URL,
    NETWORK_ERROR,
    HTTP_ERROR,
    INVALID_MANIFEST,
    INCOMPATIBLE_APP_VERSION,
    SIGNATURE_INVALID,
    INTEGRITY_FAILED,
    VALIDATION_FAILED,
    STORAGE_ERROR
}

@Immutable
data class OtaProgress(
    val completedFiles: Int = 0,
    val totalFiles: Int = 0,
    val skippedFiles: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val currentFile: String = ""
) {
    val fraction: Float
        get() = when {
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            totalFiles > 0 -> (completedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

@Immutable
data class OtaUiState(
    val status: OtaStatus = OtaStatus.IDLE,
    val errorCode: OtaErrorCode = OtaErrorCode.NONE,
    val errorDetail: String? = null,
    val currentDataVersion: String = OtaConfig.BUILT_IN_DATA_VERSION,
    val currentPublishedAt: String = "",
    val isUsingOtaData: Boolean = false,
    val latestManifest: OtaManifest? = null,
    val filesToDownloadCount: Int = 0,
    val bytesToDownload: Long = 0L,
    val progress: OtaProgress = OtaProgress(),
    val autoCheckEnabled: Boolean = true,
    val manifestUrl: String = OtaConfig.DEFAULT_MANIFEST_URL,
    val lastCheckEpochMs: Long = 0L,
    val hasBackup: Boolean = false,
    val appVersionName: String = "1.0",
    val appVersionCode: Int = 1
) {
    val hasUpdateBadge: Boolean
        get() = status == OtaStatus.UPDATE_AVAILABLE

    val latestVersion: String?
        get() = latestManifest?.dataVersion
}

/**
 * Compares version strings like "1.2.3" or "2026.09.20" numerically segment-by-segment.
 * Returns positive if [candidate] > [current], 0 if equal, negative if older.
 */
fun compareVersions(candidate: String, current: String): Int {
    val aParts = candidate.trim().removePrefix("v").removePrefix("V").split('.', '-', '_')
        .map { it.toIntOrNull() }
    val bParts = current.trim().removePrefix("v").removePrefix("V").split('.', '-', '_')
        .map { it.toIntOrNull() }
    val maxLen = maxOf(aParts.size, bParts.size)
    for (i in 0 until maxLen) {
        val a = aParts.getOrNull(i)
        val b = bParts.getOrNull(i)
        if (a != null && b != null) {
            if (a != b) return a.compareTo(b)
        } else if (a != null && b == null) {
            if (a != 0) return 1
        } else if (a == null && b != null) {
            if (b != 0) return -1
        }
    }
    return candidate.trim().compareTo(current.trim())
}
