package com.example.data.update

import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class NoApkAssetException(val tagName: String, message: String) : IllegalStateException(message)

data class ParsedReleaseAssets(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val publishedAt: String,
    val body: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val apkDigestField: String?,
    val companionMetadataUrl: String?,
    val companionSha256Url: String?
)

object AppUpdateValidator {
    private val REPO_SLUG_REGEX = Regex("^[a-zA-Z0-9_.-]+/[a-zA-Z0-9_.-]+$")
    private val SHA256_REGEX = Regex("^[a-fA-F0-9]{64}$")
    private val SHA256_FIND_REGEX = Regex("(?i)(?:sha-?256\\s*[:=]?\\s*)?([a-f0-9]{64})")
    private val VERSION_CODE_FIND_REGEX = Regex("(?i)versionCode\\s*[:=]\\s*(\\d+)")
    private val MIN_SDK_FIND_REGEX = Regex("(?i)minSdk\\s*[:=]\\s*(\\d+)")
    private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

    /**
     * Normalizes either `owner/repo` or `https://github.com/owner/repo` (or API URL)
     * into a validated `owner/repo` slug. Returns null if invalid or placeholder.
     */
    fun normalizeRepoSlug(rawInput: String): String? {
        val trimmed = rawInput.trim().removeSuffix("/")
        if (AppUpdateConfig.isPlaceholderRepo(trimmed)) return null

        val slug = when {
            trimmed.startsWith("https://github.com/", ignoreCase = true) -> {
                val path = runCatching { URI(trimmed).path }.getOrNull()?.trim('/') ?: return null
                val parts = path.split('/').filter { it.isNotBlank() }
                if (parts.size < 2) return null
                val repoName = parts[1].removeSuffix(".git")
                "${parts[0]}/$repoName"
            }
            trimmed.startsWith("https://api.github.com/repos/", ignoreCase = true) -> {
                val path = runCatching { URI(trimmed).path }.getOrNull()?.trim('/') ?: return null
                val parts = path.split('/').filter { it.isNotBlank() }
                if (parts.size < 3 || !parts[0].equals("repos", ignoreCase = true)) return null
                val repoName = parts[2].removeSuffix(".git")
                "${parts[1]}/$repoName"
            }
            trimmed.contains("://") -> return null
            else -> {
                val parts = trimmed.split('/')
                if (parts.size == 2) "${parts[0]}/${parts[1].removeSuffix(".git")}" else trimmed
            }
        }

        if (slug.contains("..") || !REPO_SLUG_REGEX.matches(slug)) return null
        val (owner, repo) = slug.split('/', limit = 2)
        if (owner == "." || owner == ".." || repo == "." || repo == "..") return null
        return "$owner/$repo"
    }

    fun buildLatestReleaseApiUrl(repoSlug: String): String =
        "https://api.github.com/repos/$repoSlug/releases/latest"

    fun buildReleasesListApiUrl(repoSlug: String): String =
        "https://api.github.com/repos/$repoSlug/releases?per_page=10"

    fun buildRepoApiUrl(repoSlug: String): String =
        "https://api.github.com/repos/$repoSlug"

    fun buildReleasesPageUrl(repoSlug: String): String =
        "https://github.com/$repoSlug/releases"

    /**
     * Validates that a URL is HTTPS-only, on an allowlisted GitHub Releases host,
     * with no embedded credentials, no non-standard port, and no private/loopback IP.
     */
    fun isSafeGitHubUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host == "localhost" || IPV4_REGEX.matches(host) || host.contains(":")) return false
        if (uri.path.isNullOrBlank() || uri.path.contains("..")) return false
        return host in AppUpdateConfig.ALLOWED_GITHUB_HOSTS ||
            host.endsWith(AppUpdateConfig.ALLOWED_HOST_SUFFIX)
    }

    fun isValidSha256(hash: String): Boolean = SHA256_REGEX.matches(hash.trim())

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).toHex()

    fun extractSha256FromDigestField(digestField: String?): String? {
        val raw = digestField?.trim().orEmpty()
        if (!raw.startsWith("sha256:", ignoreCase = true)) return null
        val hex = raw.substringAfter(':').trim().lowercase(Locale.ROOT)
        return hex.takeIf { isValidSha256(it) }
    }

    fun extractSha256FromText(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val match = SHA256_FIND_REGEX.find(text) ?: return null
        val hex = match.groupValues[1].lowercase(Locale.ROOT)
        return hex.takeIf { isValidSha256(it) }
    }

    fun extractVersionCodeFromBody(body: String?): Long? {
        if (body.isNullOrBlank()) return null
        return VERSION_CODE_FIND_REGEX.find(body)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    fun extractMinSdkFromBody(body: String?): Int? {
        if (body.isNullOrBlank()) return null
        return MIN_SDK_FIND_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    /**
     * Parses a GitHub Releases API `/releases/latest` JSON payload into release info + assets.
     */
    fun parseReleaseAssets(releaseJson: String): ParsedReleaseAssets =
        parseReleaseAssets(JSONObject(releaseJson))

    /**
     * Selects the latest published (non-draft) release from `/releases?per_page=10`,
     * preferring full releases over pre-releases, or returns null when no published release exists.
     */
    fun selectLatestPublishedReleaseJson(releasesArrayJson: String): JSONObject? {
        val array = JSONArray(releasesArrayJson)
        val published = buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                if (!item.optBoolean("draft", false)) {
                    add(item)
                }
            }
        }
        if (published.isEmpty()) return null
        return published.firstOrNull { !it.optBoolean("prerelease", false) } ?: published.first()
    }

    fun isApkAsset(name: String, contentType: String = ""): Boolean {
        val lowerName = name.trim().lowercase(Locale.ROOT)
        val lowerType = contentType.trim().lowercase(Locale.ROOT)
        if (lowerName.endsWith(".zip") ||
            lowerName.endsWith(".tar.gz") ||
            lowerName.endsWith(".tgz") ||
            lowerType.contains("zip") ||
            lowerType.contains("tar") ||
            lowerType.contains("gzip")
        ) {
            return false
        }
        return lowerName.endsWith(".apk")
    }

    fun parseReleaseAssets(obj: JSONObject): ParsedReleaseAssets {
        val tagName = obj.getString("tag_name").trim()
        val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank { tagName }
        val releaseTitle = obj.optString("name", "").ifBlank { tagName }
        val publishedAt = obj.optString("published_at", "")
        val body = obj.optString("body", "")
        val assetsArr = obj.optJSONArray("assets")

        var apkName: String? = null
        var apkUrl: String? = null
        var apkSize = 0L
        var apkDigest: String? = null
        var apkScore = -1
        var metaUrl: String? = null
        var shaUrl: String? = null

        if (assetsArr != null) {
            for (i in 0 until assetsArr.length()) {
                val asset = assetsArr.getJSONObject(i)
                val name = asset.getString("name").trim()
                val url = asset.getString("browser_download_url").trim()
                val size = asset.optLong("size", 0L)
                val contentType = asset.optString("content_type", "")
                val digest = asset.optString("digest", "").takeIf { it.isNotBlank() && it != "null" }

                when {
                    isApkAsset(name, contentType) -> {
                        val lower = name.lowercase(Locale.ROOT)
                        val score = when {
                            !lower.contains("unsigned") && lower.contains("release") -> 4
                            !lower.contains("unsigned") -> 3
                            lower.contains("release") -> 2
                            else -> 1
                        }
                        if (score > apkScore) {
                            apkScore = score
                            apkName = name
                            apkUrl = url
                            apkSize = size
                            apkDigest = digest
                        }
                    }
                    name.equals("update-metadata.json", ignoreCase = true) -> {
                        metaUrl = url
                    }
                    name.endsWith(".apk.sha256", ignoreCase = true) ||
                        name.equals("sha256.txt", ignoreCase = true) -> {
                        shaUrl = url
                    }
                }
            }
        }

        val resolvedName = apkName
            ?: throw NoApkAssetException(tagName, "Release $tagName contains no APK asset")
        val resolvedUrl = apkUrl
            ?: throw NoApkAssetException(tagName, "Release $tagName APK asset missing download URL")
        if (!isSafeGitHubUrl(resolvedUrl)) {
            throw SecurityException("Unsafe APK download URL")
        }
        if (apkSize <= 0L || apkSize > AppUpdateConfig.MAX_APK_BYTES) {
            throw NoApkAssetException(tagName, "Invalid APK asset size in $tagName: $apkSize")
        }

        return ParsedReleaseAssets(
            tagName = tagName,
            versionName = versionName,
            releaseTitle = releaseTitle,
            publishedAt = publishedAt,
            body = body,
            apkAssetName = resolvedName,
            apkDownloadUrl = resolvedUrl,
            apkSizeBytes = apkSize,
            apkDigestField = apkDigest,
            companionMetadataUrl = metaUrl?.takeIf { isSafeGitHubUrl(it) },
            companionSha256Url = shaUrl?.takeIf { isSafeGitHubUrl(it) }
        )
    }

    /**
     * Merges GitHub release JSON + optional `update-metadata.json` + optional `.apk.sha256`.
     */
    fun buildReleaseInfo(
        assets: ParsedReleaseAssets,
        companionMetadataJson: String?,
        companionSha256Text: String?
    ): GitHubReleaseInfo {
        var metaVersionCode: Long? = null
        var metaVersionName: String? = null
        var metaMinSdk: Int? = null
        var metaSha256: String? = null

        if (!companionMetadataJson.isNullOrBlank()) {
            val metaObj = JSONObject(companionMetadataJson)
            metaVersionCode = metaObj.optLong("versionCode", -1L).takeIf { it > 0L }
            metaVersionName = metaObj.optString("versionName", "").takeIf { it.isNotBlank() }
            metaMinSdk = metaObj.optInt("minSdk", -1).takeIf { it > 0 }
            metaSha256 = metaObj.optString("sha256", "").trim().lowercase(Locale.ROOT)
                .takeIf { isValidSha256(it) }
        }

        val resolvedSha256 = metaSha256
            ?: extractSha256FromText(companionSha256Text)
            ?: extractSha256FromDigestField(assets.apkDigestField)
            ?: extractSha256FromText(assets.body)
            ?: ""

        val resolvedVersionCode = metaVersionCode ?: extractVersionCodeFromBody(assets.body)
        val resolvedMinSdk = metaMinSdk ?: extractMinSdkFromBody(assets.body)

        return GitHubReleaseInfo(
            tagName = assets.tagName,
            versionName = metaVersionName ?: assets.versionName,
            versionCode = resolvedVersionCode,
            releaseTitle = assets.releaseTitle,
            publishedAt = assets.publishedAt,
            releaseNotes = assets.body.trim(),
            apkAssetName = assets.apkAssetName,
            apkDownloadUrl = assets.apkDownloadUrl,
            apkSizeBytes = assets.apkSizeBytes,
            expectedSha256 = resolvedSha256,
            minAndroidSdk = resolvedMinSdk
        )
    }

    private fun ByteArray.toHex(): String = buildString(size * 2) {
        for (b in this@toHex) {
            val v = b.toInt() and 0xFF
            append("0123456789abcdef"[v ushr 4])
            append("0123456789abcdef"[v and 0x0F])
        }
    }
}
