package com.example.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.security.MessageDigest

sealed class ApkVerificationResult {
    data class Valid(
        val packageName: String,
        val versionName: String,
        val versionCode: Long,
        val signerSha256s: Set<String>
    ) : ApkVerificationResult()

    data class Invalid(
        val error: AppUpdateError,
        val reason: String
    ) : ApkVerificationResult()
}

/**
 * Verifies a downloaded APK before passing it to Android PackageInstaller:
 * 1. Exact `packageName` (`applicationId`) match so Android updates in-place without uninstall.
 * 2. Strictly newer `versionCode` (prevents downgrade rejection).
 * 3. `minSdkVersion <= Build.VERSION.SDK_INT` compatibility.
 * 4. Matching signing certificate SHA-256 against the currently installed APK.
 */
object ApkPackageVerifier {

    fun verifyDownloadedApk(context: Context, apkFile: File): ApkVerificationResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return ApkVerificationResult.Invalid(
                AppUpdateError.INTEGRITY_FAILED,
                "APK file missing or empty"
            )
        }

        val pm = context.packageManager
        val installedPackageName = context.packageName

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

        val installedInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    installedPackageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(installedPackageName, flags)
            }
        }.getOrNull() ?: return ApkVerificationResult.Invalid(
            AppUpdateError.STORAGE_ERROR,
            "Unable to inspect installed package"
        )

        val archiveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            }
        }.getOrNull() ?: return ApkVerificationResult.Invalid(
            AppUpdateError.INTEGRITY_FAILED,
            "Corrupted or unreadable APK archive"
        )

        val installedVersionCode = PackageInfoCompat.getLongVersionCode(installedInfo)
        val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
        val archiveMinSdk = archiveInfo.applicationInfo?.minSdkVersion ?: Build.VERSION_CODES.N

        val installedCerts = extractSignerSha256s(installedInfo)
        val archiveCerts = extractSignerSha256s(archiveInfo)

        return validateMetadataCompatibility(
            installedPackageName = installedPackageName,
            installedVersionCode = installedVersionCode,
            installedSignerSha256s = installedCerts,
            archivePackageName = archiveInfo.packageName.orEmpty(),
            archiveVersionName = archiveInfo.versionName.orEmpty(),
            archiveVersionCode = archiveVersionCode,
            archiveMinSdk = archiveMinSdk,
            archiveSignerSha256s = archiveCerts,
            deviceSdkInt = Build.VERSION.SDK_INT
        )
    }

    /**
     * Pure validation helper (unit-testable without framework APK parsing).
     */
    fun validateMetadataCompatibility(
        installedPackageName: String,
        installedVersionCode: Long,
        installedSignerSha256s: Set<String>,
        archivePackageName: String,
        archiveVersionName: String,
        archiveVersionCode: Long,
        archiveMinSdk: Int,
        archiveSignerSha256s: Set<String>,
        deviceSdkInt: Int
    ): ApkVerificationResult {
        if (archivePackageName != installedPackageName) {
            return ApkVerificationResult.Invalid(
                AppUpdateError.INCOMPATIBLE_PACKAGE,
                "Expected package $installedPackageName, got $archivePackageName"
            )
        }
        if (archiveVersionCode <= installedVersionCode) {
            return ApkVerificationResult.Invalid(
                AppUpdateError.INCOMPATIBLE_VERSION,
                "APK versionCode ($archiveVersionCode) is not newer than installed ($installedVersionCode)"
            )
        }
        if (archiveMinSdk > deviceSdkInt) {
            return ApkVerificationResult.Invalid(
                AppUpdateError.INCOMPATIBLE_SDK,
                "APK requires Android SDK $archiveMinSdk (device is $deviceSdkInt)"
            )
        }
        if (installedSignerSha256s.isEmpty() || archiveSignerSha256s.isEmpty()) {
            return ApkVerificationResult.Invalid(
                AppUpdateError.SIGNATURE_MISMATCH,
                "Unable to verify APK signing certificate"
            )
        }
        if (installedSignerSha256s.intersect(archiveSignerSha256s).isEmpty()) {
            return ApkVerificationResult.Invalid(
                AppUpdateError.SIGNATURE_MISMATCH,
                "APK signing certificate does not match installed app"
            )
        }
        return ApkVerificationResult.Valid(
            packageName = archivePackageName,
            versionName = archiveVersionName,
            versionCode = archiveVersionCode,
            signerSha256s = archiveSignerSha256s
        )
    }

    private fun extractSignerSha256s(info: PackageInfo): Set<String> {
        val rawCerts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        } ?: return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return rawCerts.mapNotNull { sig ->
            val bytes = sig.toByteArray()
            if (bytes.isEmpty()) null else md.digest(bytes).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}
