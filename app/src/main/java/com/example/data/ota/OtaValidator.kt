package com.example.data.ota

import android.util.Base64
import java.io.File
import java.net.URI
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Calendar
import java.util.Locale

sealed class BundleValidationResult {
    data object Valid : BundleValidationResult()
    data class Invalid(val reason: String) : BundleValidationResult()
}

/**
 * Security & integrity validation helpers for the OTA updater.
 */
object OtaValidator {
    private val SAFE_DATA_PATH_REGEX = Regex("^data/[a-zA-Z0-9_-]+\\.json$")
    private val SHA256_REGEX = Regex("^[a-fA-F0-9]{64}$")
    private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes).toHex()
    }

    fun isValidSha256(hash: String): Boolean = SHA256_REGEX.matches(hash)

    fun isSafeRelativePath(path: String): Boolean {
        if (path.contains("..") || path.contains("\\") || path.startsWith("/")) return false
        return SAFE_DATA_PATH_REGEX.matches(path)
    }

    /**
     * Resolves [relativePath] inside [baseDir] and verifies canonical path confinement
     * so malicious manifest entries can never escape the OTA directory.
     */
    fun resolveSafeChild(baseDir: File, relativePath: String): File? {
        if (!isSafeRelativePath(relativePath)) return null
        val baseCanonical = baseDir.canonicalPath + File.separator
        val candidate = File(baseDir, relativePath)
        return if (candidate.canonicalPath.startsWith(baseCanonical)) candidate else null
    }

    /**
     * Validates that [rawUrl] is strictly HTTPS, points to an allowed GitHub host,
     * has no embedded credentials, no non-standard port, and no private/loopback IP.
     */
    fun isSafeGitHubHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || OtaConfig.isPlaceholderUrl(trimmed)) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host == "localhost" || IPV4_REGEX.matches(host) || host.contains(":")) return false
        if (uri.path.isNullOrBlank() || uri.path.contains("..")) return false
        return host in OtaConfig.ALLOWED_EXACT_HOSTS || host.endsWith(OtaConfig.ALLOWED_HOST_SUFFIX)
    }

    /**
     * Resolves a file URL from [baseUrl] + [relativePath] and verifies HTTPS + allowlist.
     */
    fun buildSafeFileUrl(baseUrl: String, relativePath: String): String? {
        if (!isSafeRelativePath(relativePath)) return null
        val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val fullUrl = normalizedBase + relativePath
        return if (isSafeGitHubHttpsUrl(fullUrl)) fullUrl else null
    }

    /**
     * Canonical payload covered by optional ECDSA P-256 manifest signature.
     */
    fun canonicalManifestPayload(manifest: OtaManifest): ByteArray {
        val filesPart = manifest.files
            .sortedBy { it.path }
            .joinToString(",") { "${it.path}:${it.sha256.lowercase(Locale.ROOT)}:${it.sizeBytes}" }
        val payload = listOf(
            manifest.schemaVersion.toString(),
            manifest.dataVersion,
            manifest.minAppVersionCode.toString(),
            manifest.publishedAt,
            filesPart
        ).joinToString("|")
        return payload.toByteArray(Charsets.UTF_8)
    }

    /**
     * Verifies optional `SHA256withECDSA` manifest signature.
     * If [publicKeyBase64] is blank, signature verification is skipped (unsigned GitHub Pages/Raw mode).
     */
    fun verifyManifestSignature(
        manifest: OtaManifest,
        publicKeyBase64: String = OtaConfig.PUBLIC_SIGNING_KEY_BASE64
    ): Boolean {
        if (publicKeyBase64.isBlank()) return true
        val signatureB64 = manifest.signature?.trim().orEmpty()
        if (signatureB64.isEmpty()) return false
        return runCatching {
            val keyBytes = Base64.decode(publicKeyBase64.trim(), Base64.DEFAULT)
            val sigBytes = Base64.decode(signatureB64, Base64.DEFAULT)
            val publicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(keyBytes))
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(canonicalManifestPayload(manifest))
            verifier.verify(sigBytes)
        }.getOrDefault(false)
    }

    fun validateManifestStructure(manifest: OtaManifest): BundleValidationResult {
        if (manifest.schemaVersion != OtaConfig.SCHEMA_VERSION) {
            return BundleValidationResult.Invalid("Unsupported schemaVersion: ${manifest.schemaVersion}")
        }
        if (manifest.dataVersion.isBlank()) {
            return BundleValidationResult.Invalid("Empty dataVersion")
        }
        if (!isSafeGitHubHttpsUrl(manifest.baseUrl)) {
            return BundleValidationResult.Invalid("Unsafe manifest baseUrl")
        }
        if (manifest.files.isEmpty()) {
            return BundleValidationResult.Invalid("Manifest contains no files")
        }
        val seenPaths = mutableSetOf<String>()
        for (entry in manifest.files) {
            if (!isSafeRelativePath(entry.path)) {
                return BundleValidationResult.Invalid("Disallowed path: ${entry.path}")
            }
            if (!seenPaths.add(entry.path)) {
                return BundleValidationResult.Invalid("Duplicate path: ${entry.path}")
            }
            if (!isValidSha256(entry.sha256)) {
                return BundleValidationResult.Invalid("Invalid SHA-256 for ${entry.path}")
            }
            if (entry.sizeBytes <= 0L || entry.sizeBytes > OtaConfig.MAX_FILE_BYTES) {
                return BundleValidationResult.Invalid("Invalid file size for ${entry.path}: ${entry.sizeBytes}")
            }
        }
        val missingRequired = OtaConfig.REQUIRED_FILES.filterNot { it in seenPaths }
        if (missingRequired.isNotEmpty()) {
            return BundleValidationResult.Invalid("Missing required files: ${missingRequired.joinToString()}")
        }
        return BundleValidationResult.Valid
    }

    /**
     * Performs full semantic validation on a parsed timetable bundle before allowing it to
     * replace the active schedule. Prevents corrupted or inconsistent updates from breaking the app.
     */
    fun validateBundle(bundle: OtaScheduleBundle): BundleValidationResult {
        if (bundle.stations.isEmpty()) return BundleValidationResult.Invalid("No stations")
        if (bundle.lines.isEmpty()) return BundleValidationResult.Invalid("No lines")
        if (bundle.trains.isEmpty()) return BundleValidationResult.Invalid("No trains")
        if (bundle.metadata.effectiveDateFr.isBlank()) {
            return BundleValidationResult.Invalid("Missing effectiveDateFr")
        }

        val stationIds = mutableSetOf<String>()
        for (st in bundle.stations) {
            if (st.id.isBlank() || st.nameFr.isBlank() || st.nameAr.isBlank()) {
                return BundleValidationResult.Invalid("Station missing id or names")
            }
            if (!stationIds.add(st.id)) {
                return BundleValidationResult.Invalid("Duplicate station id: ${st.id}")
            }
        }

        val lineIds = mutableSetOf<String>()
        for (line in bundle.lines) {
            if (line.id.isBlank() || !lineIds.add(line.id)) {
                return BundleValidationResult.Invalid("Invalid or duplicate line id: ${line.id}")
            }
            if (line.originStationId !in stationIds || line.destinationStationId !in stationIds) {
                return BundleValidationResult.Invalid("Line ${line.id} references unknown station")
            }
        }

        val trainIds = mutableSetOf<String>()
        for (train in bundle.trains) {
            if (train.id.isBlank() || !trainIds.add(train.id)) {
                return BundleValidationResult.Invalid("Invalid or duplicate train id: ${train.id}")
            }
            if (train.lineId !in lineIds) {
                return BundleValidationResult.Invalid("Train ${train.id} references unknown line ${train.lineId}")
            }
            if (train.stops.size < 2) {
                return BundleValidationResult.Invalid("Train ${train.id} has fewer than 2 stops")
            }
            val opDays = train.operatingDays
            if (opDays != null && (opDays.isEmpty() || opDays.any { it !in Calendar.SUNDAY..Calendar.SATURDAY })) {
                return BundleValidationResult.Invalid("Train ${train.id} has invalid operatingDays")
            }
            var prevMinutes = -1
            for (stop in train.stops) {
                if (stop.stationId !in stationIds) {
                    return BundleValidationResult.Invalid(
                        "Train ${train.id} references unknown station ${stop.stationId}"
                    )
                }
                if (stop.minutes < 0 || stop.arrivalMinutes < 0 || stop.arrivalMinutes > stop.minutes) {
                    return BundleValidationResult.Invalid(
                        "Train ${train.id} has invalid stop times at ${stop.stationId}"
                    )
                }
                if (stop.minutes < prevMinutes) {
                    return BundleValidationResult.Invalid(
                        "Train ${train.id} has non-monotonic stop time at ${stop.stationId}"
                    )
                }
                prevMinutes = stop.minutes
            }
        }

        for (suggestion in bundle.suggestions) {
            if (suggestion.fromId !in stationIds || suggestion.toId !in stationIds) {
                return BundleValidationResult.Invalid(
                    "Suggestion references unknown station: ${suggestion.fromId}->${suggestion.toId}"
                )
            }
        }
        return BundleValidationResult.Valid
    }

    private fun ByteArray.toHex(): String = buildString(size * 2) {
        for (b in this@toHex) {
            val v = b.toInt() and 0xFF
            append("0123456789abcdef"[v ushr 4])
            append("0123456789abcdef"[v and 0x0F])
        }
    }
}
