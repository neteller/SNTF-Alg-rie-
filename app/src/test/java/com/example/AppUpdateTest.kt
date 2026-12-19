package com.example

import com.example.data.update.ApkDownloadOutcome
import com.example.data.update.ApkPackageVerifier
import com.example.data.update.ApkVerificationResult
import com.example.data.update.AppUpdateConfig
import com.example.data.update.AppUpdateError
import com.example.data.update.AppUpdateHttpException
import com.example.data.update.AppUpdateNetworkChecker
import com.example.data.update.AppUpdatePrefsStore
import com.example.data.update.AppUpdateTransport
import com.example.data.update.AppUpdateValidator
import com.example.data.update.GitHubReleaseRepository
import com.example.data.update.NoApkAssetException
import com.example.data.update.ReleaseCheckOutcome
import com.example.data.update.compareSemanticVersions
import com.example.data.update.isRemoteReleaseNewer
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateTest {

    @Test
    fun repoSlugNormalizationAcceptsValidAndRejectsUnsafeInputs() {
        assertEquals("sntf-dev/sntf-algerie", AppUpdateValidator.normalizeRepoSlug("sntf-dev/sntf-algerie"))
        assertEquals(
            "sntf-dev/sntf-algerie",
            AppUpdateValidator.normalizeRepoSlug("https://github.com/sntf-dev/sntf-algerie/")
        )
        assertEquals(
            "sntf-dev/sntf-algerie",
            AppUpdateValidator.normalizeRepoSlug("https://api.github.com/repos/sntf-dev/sntf-algerie")
        )
        assertEquals(
            "neteller/SNTF-Alg-rie-",
            AppUpdateValidator.normalizeRepoSlug("neteller/SNTF-Alg-rie-")
        )
        assertEquals(
            "neteller/SNTF-Alg-rie-",
            AppUpdateValidator.normalizeRepoSlug("https://github.com/neteller/SNTF-Alg-rie-.git")
        )
        assertEquals("neteller/SNTF-Alg-rie-", AppUpdateConfig.DEFAULT_GITHUB_REPO)
        assertFalse(AppUpdateConfig.isPlaceholderRepo(AppUpdateConfig.DEFAULT_GITHUB_REPO))
        assertEquals(
            "https://api.github.com/repos/neteller/SNTF-Alg-rie-/releases/latest",
            AppUpdateValidator.buildLatestReleaseApiUrl("neteller/SNTF-Alg-rie-")
        )
        assertEquals(
            "https://github.com/neteller/SNTF-Alg-rie-/releases",
            AppUpdateValidator.buildReleasesPageUrl("neteller/SNTF-Alg-rie-")
        )

        assertNull(AppUpdateValidator.normalizeRepoSlug("<OWNER>/<REPO>"))
        assertNull(AppUpdateValidator.normalizeRepoSlug("http://github.com/sntf-dev/sntf-algerie"))
        assertNull(AppUpdateValidator.normalizeRepoSlug("https://evil.com/sntf-dev/sntf-algerie"))
        assertNull(AppUpdateValidator.normalizeRepoSlug("sntf-dev/../other"))
        assertNull(AppUpdateValidator.normalizeRepoSlug("onlyowner"))
    }

    @Test
    fun githubUrlAllowlistBlocksHttpPrivateHostsAndPathTraversal() {
        assertTrue(AppUpdateValidator.isSafeGitHubUrl("https://api.github.com/repos/a/b/releases/latest"))
        assertTrue(AppUpdateValidator.isSafeGitHubUrl("https://github.com/a/b/releases/download/v1.1/SNTF.apk"))
        assertTrue(AppUpdateValidator.isSafeGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset/123.apk"))
        assertTrue(AppUpdateValidator.isSafeGitHubUrl("https://release-assets.githubusercontent.com/123.apk"))

        assertFalse(AppUpdateValidator.isSafeGitHubUrl("http://github.com/a/b/releases/download/v1.1/SNTF.apk"))
        assertFalse(AppUpdateValidator.isSafeGitHubUrl("https://user:pass@github.com/a/b.apk"))
        assertFalse(AppUpdateValidator.isSafeGitHubUrl("https://127.0.0.1/app.apk"))
        assertFalse(AppUpdateValidator.isSafeGitHubUrl("https://localhost/app.apk"))
        assertFalse(AppUpdateValidator.isSafeGitHubUrl("https://evil.example/app.apk"))
        assertFalse(AppUpdateValidator.isSafeGitHubUrl("https://github.com/a/../b/app.apk"))
        assertFalse(AppUpdateValidator.isSafeGitHubUrl("https://github.com:8443/a/b/app.apk"))
    }

    @Test
    fun releaseParsingExtractsVersionNotesSizeAndSha256FromAllSupportedSources() {
        val sampleApkBytes = "fake-apk-payload-v1.1".toByteArray()
        val expectedSha = AppUpdateValidator.sha256Hex(sampleApkBytes)

        // 1. Metadata JSON asset source
        val releaseJson = """
            {
              "tag_name": "v1.1.0",
              "name": "SNTF Algérie 1.1.0",
              "published_at": "2026-10-01T12:00:00Z",
              "body": "Corrections horaires Thénia et Béjaïa",
              "assets": [
                {
                  "name": "SNTF-Algerie.apk",
                  "browser_download_url": "https://github.com/sntf/app/releases/download/v1.1.0/SNTF-Algerie.apk",
                  "size": ${sampleApkBytes.size}
                },
                {
                  "name": "update-metadata.json",
                  "browser_download_url": "https://github.com/sntf/app/releases/download/v1.1.0/update-metadata.json",
                  "size": 180
                }
              ]
            }
        """.trimIndent()
        val metaJson = """{"versionName":"1.1.0","versionCode":2,"minSdk":24,"sha256":"$expectedSha"}"""

        val assets = AppUpdateValidator.parseReleaseAssets(releaseJson)
        val info = AppUpdateValidator.buildReleaseInfo(assets, metaJson, null)
        assertEquals("1.1.0", info.versionName)
        assertEquals(2L, info.versionCode)
        assertEquals(24, info.minAndroidSdk)
        assertEquals(expectedSha, info.expectedSha256)
        assertEquals("2026-10-01T12:00:00Z", info.publishedAt)
        assertEquals("Corrections horaires Thénia et Béjaïa", info.releaseNotes)

        // 2. Fallback to GitHub asset digest + body versionCode
        val digestReleaseJson = """
            {
              "tag_name": "v1.2.0",
              "name": "Release 1.2",
              "published_at": "2026-11-01T08:00:00Z",
              "body": "Nouvelles correspondances\nversionCode: 3\nminSdk: 26",
              "assets": [
                {
                  "name": "SNTF-Algerie.apk",
                  "browser_download_url": "https://github.com/sntf/app/releases/download/v1.2.0/SNTF-Algerie.apk",
                  "size": 1024,
                  "digest": "sha256:$expectedSha"
                }
              ]
            }
        """.trimIndent()
        val digestInfo = AppUpdateValidator.buildReleaseInfo(
            AppUpdateValidator.parseReleaseAssets(digestReleaseJson),
            companionMetadataJson = null,
            companionSha256Text = null
        )
        assertEquals(expectedSha, digestInfo.expectedSha256)
        assertEquals(3L, digestInfo.versionCode)
        assertEquals(26, digestInfo.minAndroidSdk)

        // 3. Fallback to *.apk.sha256 companion text file
        val shaFileInfo = AppUpdateValidator.buildReleaseInfo(
            assets,
            companionMetadataJson = null,
            companionSha256Text = "$expectedSha  SNTF-Algerie.apk\n"
        )
        assertEquals(expectedSha, shaFileInfo.expectedSha256)
    }

    @Test
    fun versionComparisonUsesVersionCodeOrSemanticVersion() {
        assertTrue(compareSemanticVersions("v1.2.0", "1.1.9") > 0)
        assertTrue(compareSemanticVersions("1.0.10", "1.0.2") > 0)
        assertEquals(0, compareSemanticVersions("v1.0.0", "1.0"))

        assertTrue(isRemoteReleaseNewer("1.0", 2L, "1.0", 1L))
        assertFalse(isRemoteReleaseNewer("2.0", 1L, "1.0", 1L))
        assertTrue(isRemoteReleaseNewer("1.1", null, "1.0", 1L))
    }

    @Test
    fun apkPackageVerifierEnforcesPackageIdVersionSdkAndSignatureMatch() {
        val signerA = setOf("a".repeat(64))
        val signerB = setOf("b".repeat(64))

        val valid = ApkPackageVerifier.validateMetadataCompatibility(
            installedPackageName = "com.aistudio.sntfalgerie.rzkmqv",
            installedVersionCode = 1L,
            installedSignerSha256s = signerA,
            archivePackageName = "com.aistudio.sntfalgerie.rzkmqv",
            archiveVersionName = "1.1.0",
            archiveVersionCode = 2L,
            archiveMinSdk = 24,
            archiveSignerSha256s = signerA,
            deviceSdkInt = 34
        )
        assertTrue(valid is ApkVerificationResult.Valid)

        val wrongPkg = ApkPackageVerifier.validateMetadataCompatibility(
            installedPackageName = "com.aistudio.sntfalgerie.rzkmqv",
            installedVersionCode = 1L,
            installedSignerSha256s = signerA,
            archivePackageName = "com.other.app",
            archiveVersionName = "1.1.0",
            archiveVersionCode = 2L,
            archiveMinSdk = 24,
            archiveSignerSha256s = signerA,
            deviceSdkInt = 34
        ) as ApkVerificationResult.Invalid
        assertEquals(AppUpdateError.INCOMPATIBLE_PACKAGE, wrongPkg.error)

        val downgrade = ApkPackageVerifier.validateMetadataCompatibility(
            installedPackageName = "com.aistudio.sntfalgerie.rzkmqv",
            installedVersionCode = 2L,
            installedSignerSha256s = signerA,
            archivePackageName = "com.aistudio.sntfalgerie.rzkmqv",
            archiveVersionName = "1.0",
            archiveVersionCode = 2L,
            archiveMinSdk = 24,
            archiveSignerSha256s = signerA,
            deviceSdkInt = 34
        ) as ApkVerificationResult.Invalid
        assertEquals(AppUpdateError.INCOMPATIBLE_VERSION, downgrade.error)

        val unsupportedSdk = ApkPackageVerifier.validateMetadataCompatibility(
            installedPackageName = "com.aistudio.sntfalgerie.rzkmqv",
            installedVersionCode = 1L,
            installedSignerSha256s = signerA,
            archivePackageName = "com.aistudio.sntfalgerie.rzkmqv",
            archiveVersionName = "1.1.0",
            archiveVersionCode = 2L,
            archiveMinSdk = 35,
            archiveSignerSha256s = signerA,
            deviceSdkInt = 34
        ) as ApkVerificationResult.Invalid
        assertEquals(AppUpdateError.INCOMPATIBLE_SDK, unsupportedSdk.error)

        val wrongSig = ApkPackageVerifier.validateMetadataCompatibility(
            installedPackageName = "com.aistudio.sntfalgerie.rzkmqv",
            installedVersionCode = 1L,
            installedSignerSha256s = signerA,
            archivePackageName = "com.aistudio.sntfalgerie.rzkmqv",
            archiveVersionName = "1.1.0",
            archiveVersionCode = 2L,
            archiveMinSdk = 24,
            archiveSignerSha256s = signerB,
            deviceSdkInt = 34
        ) as ApkVerificationResult.Invalid
        assertEquals(AppUpdateError.SIGNATURE_MISMATCH, wrongSig.error)
    }

    @Test
    fun repositoryVerifiesSha256CleansCorruptFilesAndReusesVerifiedCache() = runTest {
        val tempDir = createTempDirectory("sntf-apk-update-test").toFile()
        try {
            val validApkBytes = "SNTF-SIGNED-APK-V2-BINARY".toByteArray()
            val validSha = AppUpdateValidator.sha256Hex(validApkBytes)
            val prefs = InMemoryUpdatePrefs()
            var downloadCalls = 0
            var serveCorruptApk = true

            val releasePayload = """
                {
                  "tag_name": "v1.1.0",
                  "name": "v1.1.0",
                  "published_at": "2026-10-01T10:00:00Z",
                  "body": "Améliorations horaire",
                  "assets": [
                    {
                      "name": "SNTF-Algerie.apk",
                      "browser_download_url": "https://github.com/sntf/app/releases/download/v1.1.0/SNTF-Algerie.apk",
                      "size": ${validApkBytes.size},
                      "digest": "sha256:$validSha"
                    },
                    {
                      "name": "update-metadata.json",
                      "browser_download_url": "https://github.com/sntf/app/releases/download/v1.1.0/update-metadata.json",
                      "size": 100
                    }
                  ]
                }
            """.trimIndent()
            val metaPayload = """{"versionName":"1.1.0","versionCode":2,"minSdk":24,"sha256":"$validSha"}"""

            val transport = object : AppUpdateTransport {
                override suspend fun fetchText(url: String, acceptHeader: String, maxBytes: Long): String {
                    return if (url.endsWith("update-metadata.json")) metaPayload else releasePayload
                }

                override suspend fun downloadFileWithResume(
                    url: String,
                    partialFile: File,
                    expectedSizeBytes: Long,
                    onProgress: (Long, Long) -> Unit
                ) {
                    downloadCalls++
                    val payload = if (serveCorruptApk) "TAMPERED-BYTES".toByteArray() else validApkBytes
                    partialFile.writeBytes(payload)
                    onProgress(payload.size.toLong(), expectedSizeBytes)
                }
            }

            val repo = GitHubReleaseRepository(
                updatesDir = tempDir,
                prefs = prefs,
                transport = transport,
                networkChecker = object : AppUpdateNetworkChecker {
                    override fun isOnline(): Boolean = true
                },
                currentVersionName = "1.0",
                currentVersionCode = 1L,
                currentSdkInt = 34
            )

            // 1. Check detects update
            val check = repo.checkLatestRelease("sntf/app") as ReleaseCheckOutcome.UpdateAvailable
            assertEquals("1.1.0", check.release.versionName)
            assertEquals(2L, check.release.versionCode)

            // 2. Corrupt download fails SHA-256 and deletes partial file
            val corruptOutcome = repo.downloadAndVerifyApk(
                release = check.release,
                onProgress = {},
                verifyPackageArchive = { error("Should not verify package if SHA-256 fails") }
            ) as ApkDownloadOutcome.Failure
            assertEquals(AppUpdateError.INTEGRITY_FAILED, corruptOutcome.error)
            assertFalse(repo.partialFileFor(check.release).exists())
            assertFalse(repo.apkFileFor(check.release).exists())

            // 3. Valid download succeeds and verifies package archive
            serveCorruptApk = false
            val validOutcome = repo.downloadAndVerifyApk(
                release = check.release,
                onProgress = {},
                verifyPackageArchive = {
                    ApkVerificationResult.Valid(
                        packageName = "com.aistudio.sntfalgerie.rzkmqv",
                        versionName = "1.1.0",
                        versionCode = 2L,
                        signerSha256s = setOf("a".repeat(64))
                    )
                }
            ) as ApkDownloadOutcome.Ready
            assertTrue(validOutcome.apkFile.exists())
            assertEquals(2, downloadCalls)

            // 4. Subsequent call reuses cached verified APK without downloading again
            val cachedOutcome = repo.downloadAndVerifyApk(
                release = check.release,
                onProgress = {},
                verifyPackageArchive = {
                    ApkVerificationResult.Valid(
                        packageName = "com.aistudio.sntfalgerie.rzkmqv",
                        versionName = "1.1.0",
                        versionCode = 2L,
                        signerSha256s = setOf("a".repeat(64))
                    )
                }
            ) as ApkDownloadOutcome.Ready
            assertEquals(validOutcome.apkFile.absolutePath, cachedOutcome.apkFile.absolutePath)
            assertEquals("Cached verified APK should not trigger a new network download", 2, downloadCalls)

            // 5. Signature mismatch removes APK and reports SIGNATURE_MISMATCH
            val badSig = repo.downloadAndVerifyApk(
                release = check.release,
                onProgress = {},
                verifyPackageArchive = {
                    ApkVerificationResult.Invalid(
                        AppUpdateError.SIGNATURE_MISMATCH,
                        "Different keystore"
                    )
                }
            ) as ApkDownloadOutcome.Failure
            assertEquals(AppUpdateError.SIGNATURE_MISMATCH, badSig.error)
            assertFalse(repo.apkFileFor(check.release).exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun repositoryDistinguishesNoReleasesFromMissingApkZipOnlyAndMissingRepo() = runTest {
        val tempDir = createTempDirectory("sntf-github-states-test").toFile()
        try {
            val prefs = InMemoryUpdatePrefs()
            val onlineChecker = object : AppUpdateNetworkChecker {
                override fun isOnline(): Boolean = true
            }

            // 1. Repository exists, 0 releases published -> /releases/latest = 404, /releases = []
            val noReleasesRepo = GitHubReleaseRepository(
                updatesDir = tempDir,
                prefs = prefs,
                transport = object : AppUpdateTransport {
                    override suspend fun fetchText(url: String, acceptHeader: String, maxBytes: Long): String {
                        return when {
                            url.endsWith("/releases/latest") -> throw AppUpdateHttpException(404, "Not Found")
                            url.contains("/releases?") -> "[]"
                            else -> "{}"
                        }
                    }

                    override suspend fun downloadFileWithResume(
                        url: String,
                        partialFile: File,
                        expectedSizeBytes: Long,
                        onProgress: (Long, Long) -> Unit
                    ) = error("Unused")
                },
                networkChecker = onlineChecker,
                currentVersionName = "1.0",
                currentVersionCode = 1L,
                currentSdkInt = 34
            )
            val noRelResult = noReleasesRepo.checkLatestRelease("neteller/SNTF-Alg-rie-") as ReleaseCheckOutcome.Failure
            assertEquals(AppUpdateError.NO_RELEASES_PUBLISHED, noRelResult.error)

            // 2. Release exists but only has ZIP archive (never confuse ZIP with APK)
            val zipOnlyJson = """
                {
                  "tag_name": "v1.0.1",
                  "name": "v1.0.1",
                  "published_at": "2026-12-19T08:00:00Z",
                  "zipball_url": "https://api.github.com/repos/neteller/SNTF-Alg-rie-/zipball/v1.0.1",
                  "assets": [
                    {
                      "name": "source-archive.zip",
                      "content_type": "application/zip",
                      "browser_download_url": "https://github.com/neteller/SNTF-Alg-rie-/releases/download/v1.0.1/source-archive.zip",
                      "size": 123456
                    }
                  ]
                }
            """.trimIndent()
            assertFalse(AppUpdateValidator.isApkAsset("source-archive.zip", "application/zip"))
            assertFalse(AppUpdateValidator.isApkAsset("app.apk.zip", "application/zip"))
            assertTrue(AppUpdateValidator.isApkAsset("SNTF-Algerie.apk", "application/vnd.android.package-archive"))

            var caughtNoApk = false
            try {
                AppUpdateValidator.parseReleaseAssets(zipOnlyJson)
            } catch (_: NoApkAssetException) {
                caughtNoApk = true
            }
            assertTrue(caughtNoApk)

            val zipOnlyRepo = GitHubReleaseRepository(
                updatesDir = tempDir,
                prefs = prefs,
                transport = object : AppUpdateTransport {
                    override suspend fun fetchText(url: String, acceptHeader: String, maxBytes: Long): String = zipOnlyJson
                    override suspend fun downloadFileWithResume(
                        url: String,
                        partialFile: File,
                        expectedSizeBytes: Long,
                        onProgress: (Long, Long) -> Unit
                    ) = error("Unused")
                },
                networkChecker = onlineChecker,
                currentVersionName = "1.0",
                currentVersionCode = 1L,
                currentSdkInt = 34
            )
            val zipOnlyResult = zipOnlyRepo.checkLatestRelease("neteller/SNTF-Alg-rie-") as ReleaseCheckOutcome.Failure
            assertEquals(AppUpdateError.NO_APK_IN_RELEASE, zipOnlyResult.error)

            // 3. Repository not found -> /releases/latest 404, /releases 404, /repos 404
            val notFoundRepo = GitHubReleaseRepository(
                updatesDir = tempDir,
                prefs = prefs,
                transport = object : AppUpdateTransport {
                    override suspend fun fetchText(url: String, acceptHeader: String, maxBytes: Long): String {
                        throw AppUpdateHttpException(404, "Not Found")
                    }

                    override suspend fun downloadFileWithResume(
                        url: String,
                        partialFile: File,
                        expectedSizeBytes: Long,
                        onProgress: (Long, Long) -> Unit
                    ) = error("Unused")
                },
                networkChecker = onlineChecker,
                currentVersionName = "1.0",
                currentVersionCode = 1L,
                currentSdkInt = 34
            )
            val notFoundResult = notFoundRepo.checkLatestRelease("neteller/SNTF-Alg-rie-") as ReleaseCheckOutcome.Failure
            assertEquals(AppUpdateError.REPO_NOT_FOUND, notFoundResult.error)

            // 4. Prerelease fallback when /releases/latest returns 404
            val apkBytes = "apk-binary-payload".toByteArray()
            val sha = AppUpdateValidator.sha256Hex(apkBytes)
            val prereleaseArray = """
                [
                  {
                    "tag_name": "v1.1.0-beta1",
                    "draft": false,
                    "prerelease": true,
                    "published_at": "2026-12-19T08:30:00Z",
                    "body": "versionCode: 2",
                    "assets": [
                      {
                        "name": "SNTF-Algerie.apk",
                        "content_type": "application/vnd.android.package-archive",
                        "browser_download_url": "https://github.com/neteller/SNTF-Alg-rie-/releases/download/v1.1.0-beta1/SNTF-Algerie.apk",
                        "size": ${apkBytes.size},
                        "digest": "sha256:$sha"
                      }
                    ]
                  }
                ]
            """.trimIndent()
            val prereleaseRepo = GitHubReleaseRepository(
                updatesDir = tempDir,
                prefs = prefs,
                transport = object : AppUpdateTransport {
                    override suspend fun fetchText(url: String, acceptHeader: String, maxBytes: Long): String {
                        return if (url.endsWith("/releases/latest")) {
                            throw AppUpdateHttpException(404, "Not Found")
                        } else {
                            prereleaseArray
                        }
                    }

                    override suspend fun downloadFileWithResume(
                        url: String,
                        partialFile: File,
                        expectedSizeBytes: Long,
                        onProgress: (Long, Long) -> Unit
                    ) = error("Unused")
                },
                networkChecker = onlineChecker,
                currentVersionName = "1.0",
                currentVersionCode = 1L,
                currentSdkInt = 34
            )
            val foundPre = prereleaseRepo.checkLatestRelease("neteller/SNTF-Alg-rie-") as ReleaseCheckOutcome.UpdateAvailable
            assertEquals("SNTF-Algerie.apk", foundPre.release.apkAssetName)
            assertEquals(2L, foundPre.release.versionCode)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private class InMemoryUpdatePrefs : AppUpdatePrefsStore {
        override var autoCheckEnabled: Boolean = true
        override var repoInput: String = "sntf/app"
        override var lastCheckEpochMs: Long = 0L
        override var pendingInstallVersionCode: Long = -1L
        override var pendingInstallVersionName: String = ""
        override var lastSeenVersionCode: Long = -1L
        override var notifiedTagName: String = ""
    }
}
