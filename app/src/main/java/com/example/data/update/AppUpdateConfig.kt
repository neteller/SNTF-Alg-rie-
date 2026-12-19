package com.example.data.update

/**
 * Configuration constants for the GitHub Releases full APK self-updater.
 *
 * SECURITY:
 * - Zero GitHub tokens or secrets are embedded in the APK.
 * - Uses public GitHub Releases over HTTPS (`api.github.com`, `github.com`,
 *   `objects.githubusercontent.com`, `release-assets.githubusercontent.com`).
 */
object AppUpdateConfig {
    /**
     * Public GitHub repository formatted as `<OWNER>/<REPO>`.
     * Replace with your own GitHub repository or configure it directly inside Settings.
     */
    const val DEFAULT_GITHUB_REPO = "neteller/SNTF-Alg-rie-"

    const val CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours
    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 45L

    const val MAX_METADATA_BYTES = 512L * 1024L       // 512 KB
    const val MAX_APK_BYTES = 200L * 1024L * 1024L    // 200 MB

    const val ACTION_APK_INSTALL_RESULT =
        "com.aistudio.sntfalgerie.rzkmqv.ACTION_APK_INSTALL_RESULT"
    const val EXTRA_OPEN_UPDATE_SHEET = "open_update_sheet"
    const val NOTIFICATION_CHANNEL_ID = "sntf_app_updates"
    const val NOTIFICATION_ID = 202601

    val ALLOWED_GITHUB_HOSTS: Set<String> = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "raw.githubusercontent.com"
    )

    const val ALLOWED_HOST_SUFFIX = ".github.io"

    fun isPlaceholderRepo(repo: String): Boolean {
        val trimmed = repo.trim()
        return trimmed.isEmpty() ||
            trimmed.contains("<OWNER>", ignoreCase = true) ||
            trimmed.contains("<REPO>", ignoreCase = true)
    }
}
