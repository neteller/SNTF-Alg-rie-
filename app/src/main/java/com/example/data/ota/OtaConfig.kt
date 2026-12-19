package com.example.data.ota

/**
 * Configuration constants for the GitHub-backed Over-The-Air (OTA) data updater.
 *
 * SECURITY NOTE:
 * - No GitHub Personal Access Token or secret key is stored in the app.
 *   Updates are served from a public GitHub repository (Raw or GitHub Pages) over HTTPS.
 * - Only pure JSON timetable data files matching `data/<name>.json` are accepted.
 *   Executable code (.dex, .jar, .so, .apk, scripts) is strictly rejected.
 */
object OtaConfig {
    const val SCHEMA_VERSION = 1
    const val BUILT_IN_DATA_VERSION = "1.0.0"

    /**
     * Placeholder URL — replace `<OWNER>` and `<REPO>` with your public GitHub repository,
     * or edit it directly inside the app's Settings sheet.
     *
     * Examples:
     * - GitHub Raw:   https://raw.githubusercontent.com/mon-compte/sntf-algerie/main/ota/version.json
     * - GitHub Pages: https://mon-compte.github.io/sntf-algerie/ota/version.json
     */
    const val DEFAULT_MANIFEST_URL =
        "https://raw.githubusercontent.com/<OWNER>/<REPO>/main/ota/version.json"

    /**
     * Optional Base64-encoded X.509 ECDSA P-256 public key (SPKI format) used to verify the
     * `signature` field of `version.json` with `SHA256withECDSA`.
     * Leave empty if you only rely on HTTPS + SHA-256 file integrity checks.
     */
    const val PUBLIC_SIGNING_KEY_BASE64 = ""

    /**
     * Strict allowlist of HTTPS hostnames allowed to serve manifests and JSON data files.
     */
    val ALLOWED_EXACT_HOSTS: Set<String> = setOf(
        "raw.githubusercontent.com",
        "github.com",
        "objects.githubusercontent.com"
    )

    const val ALLOWED_HOST_SUFFIX = ".github.io"

    const val CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours
    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 25L

    const val MAX_MANIFEST_BYTES = 512L * 1024L      // 512 KB
    const val MAX_FILE_BYTES = 5L * 1024L * 1024L    // 5 MB per JSON file

    const val FILE_METADATA = "data/metadata.json"
    const val FILE_STATIONS = "data/stations.json"
    const val FILE_LINES = "data/lines.json"
    const val FILE_SUGGESTIONS = "data/suggestions.json"
    const val FILE_TRAINS_EAST = "data/trains_east.json"
    const val FILE_TRAINS_WEST = "data/trains_west.json"
    const val FILE_TRAINS_LONG_DISTANCE = "data/trains_long_distance.json"

    val REQUIRED_FILES: List<String> = listOf(
        FILE_METADATA,
        FILE_STATIONS,
        FILE_LINES,
        FILE_SUGGESTIONS,
        FILE_TRAINS_EAST,
        FILE_TRAINS_WEST,
        FILE_TRAINS_LONG_DISTANCE
    )

    fun isPlaceholderUrl(url: String): Boolean =
        url.contains("<OWNER>", ignoreCase = true) || url.contains("<REPO>", ignoreCase = true)
}
