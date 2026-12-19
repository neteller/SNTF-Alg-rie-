package com.example

import com.example.data.model.DayFilter
import com.example.data.ota.BundleValidationResult
import com.example.data.ota.OtaBundleCodec
import com.example.data.ota.OtaCheckOutcome
import com.example.data.ota.OtaConfig
import com.example.data.ota.OtaErrorCode
import com.example.data.ota.OtaFileEntry
import com.example.data.ota.OtaInstallOutcome
import com.example.data.ota.OtaManifest
import com.example.data.ota.OtaMetadata
import com.example.data.ota.OtaNetworkChecker
import com.example.data.ota.OtaPrefsStore
import com.example.data.ota.OtaStorageManager
import com.example.data.ota.OtaTransport
import com.example.data.ota.OtaUpdater
import com.example.data.ota.OtaValidator
import com.example.data.ota.compareVersions
import com.example.data.schedule.SntfLongDistanceData
import com.example.data.schedule.SntfScheduleData
import com.example.data.schedule.SntfWestScheduleData
import java.io.File
import java.nio.file.Files
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OtaUpdaterTest {

    private lateinit var tempRoot: File
    private lateinit var prefs: InMemoryOtaPrefs
    private lateinit var storage: OtaStorageManager
    private lateinit var baseUrl: String
    private lateinit var manifestUrl: String

    @Before
    fun setUp() {
        tempRoot = Files.createTempDirectory("sntf_ota_test").toFile()
        prefs = InMemoryOtaPrefs()
        storage = OtaStorageManager(tempRoot, prefs)
        baseUrl = "https://raw.githubusercontent.com/sntf-demo/sntf-algerie/main/ota"
        manifestUrl = "$baseUrl/version.json"
        SntfScheduleData.resetToBuiltIn()
    }

    @After
    fun tearDown() {
        SntfScheduleData.resetToBuiltIn()
        tempRoot.deleteRecursively()
    }

    private fun buildCurrentJsonFiles(
        effectiveDateFr: String = "20 septembre 2026"
    ): Map<String, String> {
        val westIds = SntfWestScheduleData.allWestAndAirportTrains.map { it.id }.toSet()
        val ldIds = SntfLongDistanceData.longDistanceTrains.map { it.id }.toSet()
        val eastTrains = SntfScheduleData.builtInTrains.filter { it.id !in westIds && it.id !in ldIds }
        return linkedMapOf(
            OtaConfig.FILE_METADATA to OtaBundleCodec.encodeMetadata(
                OtaMetadata(
                    effectiveDateFr = effectiveDateFr,
                    effectiveDateAr = "20 سبتمبر 2026",
                    officialWebsite = SntfScheduleData.OFFICIAL_WEBSITE
                )
            ),
            OtaConfig.FILE_STATIONS to OtaBundleCodec.encodeStations(SntfScheduleData.builtInStations),
            OtaConfig.FILE_LINES to OtaBundleCodec.encodeLines(SntfScheduleData.builtInLines),
            OtaConfig.FILE_SUGGESTIONS to OtaBundleCodec.encodeSuggestions(SntfScheduleData.builtInSuggestions),
            OtaConfig.FILE_TRAINS_EAST to OtaBundleCodec.encodeTrains(eastTrains),
            OtaConfig.FILE_TRAINS_WEST to OtaBundleCodec.encodeTrains(SntfWestScheduleData.allWestAndAirportTrains),
            OtaConfig.FILE_TRAINS_LONG_DISTANCE to OtaBundleCodec.encodeTrains(SntfLongDistanceData.longDistanceTrains)
        )
    }

    private fun buildManifest(
        version: String,
        filesMap: Map<String, String>,
        minAppVersionCode: Int = 1,
        signature: String? = null
    ): OtaManifest {
        val entries = filesMap.map { (path, content) ->
            val bytes = content.toByteArray(Charsets.UTF_8)
            OtaFileEntry(
                path = path,
                sha256 = OtaValidator.sha256Hex(bytes),
                sizeBytes = bytes.size.toLong()
            )
        }
        return OtaManifest(
            schemaVersion = OtaConfig.SCHEMA_VERSION,
            dataVersion = version,
            minAppVersionCode = minAppVersionCode,
            publishedAt = "2026-09-20T08:00:00Z",
            baseUrl = baseUrl,
            releaseNotesFr = "Test update $version",
            releaseNotesAr = "تحديث $version",
            files = entries,
            signature = signature
        )
    }

    @Test
    fun urlAndPathSecurityBlocksUnsafeTargets() {
        // Allowed HTTPS GitHub hosts
        assertTrue(OtaValidator.isSafeGitHubHttpsUrl("https://raw.githubusercontent.com/user/repo/main/ota/version.json"))
        assertTrue(OtaValidator.isSafeGitHubHttpsUrl("https://user.github.io/repo/ota/version.json"))
        assertTrue(OtaValidator.isSafeGitHubHttpsUrl("https://objects.githubusercontent.com/abc/data.json"))

        // Rejected unsafe URLs
        assertFalse(OtaValidator.isSafeGitHubHttpsUrl("http://raw.githubusercontent.com/user/repo/main/ota/version.json"))
        assertFalse(OtaValidator.isSafeGitHubHttpsUrl("https://evil.example.com/ota/version.json"))
        assertFalse(OtaValidator.isSafeGitHubHttpsUrl("https://localhost/ota/version.json"))
        assertFalse(OtaValidator.isSafeGitHubHttpsUrl("https://192.168.1.1/ota/version.json"))
        assertFalse(OtaValidator.isSafeGitHubHttpsUrl("https://user:pass@raw.githubusercontent.com/u/r/main/ota/version.json"))
        assertFalse(OtaValidator.isSafeGitHubHttpsUrl("https://raw.githubusercontent.com/user/repo/main/../secret.json"))
        assertFalse(OtaValidator.isSafeGitHubHttpsUrl(OtaConfig.DEFAULT_MANIFEST_URL))

        // Path confinement & executable extension blocking
        assertTrue(OtaValidator.isSafeRelativePath("data/stations.json"))
        assertFalse(OtaValidator.isSafeRelativePath("data/payload.dex"))
        assertFalse(OtaValidator.isSafeRelativePath("data/lib.so"))
        assertFalse(OtaValidator.isSafeRelativePath("data/patch.jar"))
        assertFalse(OtaValidator.isSafeRelativePath("../stations.json"))
        assertFalse(OtaValidator.isSafeRelativePath("/etc/passwd"))
        assertNull(OtaValidator.resolveSafeChild(tempRoot, "../escape.json"))
    }

    @Test
    fun differentialUpdateDownloadsOnlyModifiedFilesAndUpdatesLiveSchedule() = runTest {
        val v1Files = buildCurrentJsonFiles(effectiveDateFr = "20 septembre 2026")
        val v1Manifest = buildManifest("1.0.1", v1Files)
        val v1ManifestJson = OtaBundleCodec.encodeManifest(v1Manifest)

        val transport = FakeOtaTransport(
            manifestJson = v1ManifestJson,
            filesByUrl = v1Files.mapKeys { "$baseUrl/${it.key}" }
        )
        val updater = OtaUpdater(
            storage = storage,
            transport = transport,
            networkChecker = OnlineChecker(true),
            appVersionCode = 1
        )

        val check1 = updater.checkForUpdate(manifestUrl)
        assertTrue(check1 is OtaCheckOutcome.UpdateAvailable)
        check1 as OtaCheckOutcome.UpdateAvailable
        assertEquals(7, check1.filesToDownload.size)

        val install1 = updater.downloadAndInstall(
            manifest = check1.manifest,
            rawManifestJson = check1.rawManifestJson,
            onProgress = {},
            onPhaseChanged = {},
            applyBundle = { SntfScheduleData.applyOtaBundle(it) }
        )
        assertTrue(install1 is OtaInstallOutcome.Installed)
        install1 as OtaInstallOutcome.Installed
        assertEquals(7, install1.downloadedFiles)
        assertEquals(0, install1.skippedFiles)
        assertEquals("20 septembre 2026", SntfScheduleData.effectiveDateFr)
        assertEquals("1.0.1", prefs.activeDataVersion)
        assertTrue(SntfScheduleData.findJourneys("alger", "thenia", DayFilter.ALL, true).isNotEmpty())

        // Now modify ONLY metadata.json for v1.0.2
        transport.downloadedUrls.clear()
        val v2Files = buildCurrentJsonFiles(effectiveDateFr = "1 octobre 2026")
        val v2Manifest = buildManifest("1.0.2", v2Files)
        transport.manifestJson = OtaBundleCodec.encodeManifest(v2Manifest)
        transport.filesByUrl = v2Files.mapKeys { "$baseUrl/${it.key}" }

        val check2 = updater.checkForUpdate(manifestUrl)
        assertTrue(check2 is OtaCheckOutcome.UpdateAvailable)
        check2 as OtaCheckOutcome.UpdateAvailable
        assertEquals(1, check2.filesToDownload.size)
        assertEquals(OtaConfig.FILE_METADATA, check2.filesToDownload.first().path)

        val install2 = updater.downloadAndInstall(
            manifest = check2.manifest,
            rawManifestJson = check2.rawManifestJson,
            onProgress = {},
            onPhaseChanged = {},
            applyBundle = { SntfScheduleData.applyOtaBundle(it) }
        )
        assertTrue(install2 is OtaInstallOutcome.Installed)
        install2 as OtaInstallOutcome.Installed
        assertEquals(1, install2.downloadedFiles)
        assertEquals(6, install2.skippedFiles)
        assertEquals(listOf("$baseUrl/${OtaConfig.FILE_METADATA}"), transport.downloadedUrls)
        assertEquals("1 octobre 2026", SntfScheduleData.effectiveDateFr)
        assertTrue(storage.hasBackup())
        assertEquals("1.0.1", prefs.previousDataVersion)
    }

    @Test
    fun corruptedFileFailsSha256AndPreservesActiveVersion() = runTest {
        val v1Files = buildCurrentJsonFiles(effectiveDateFr = "20 septembre 2026")
        val v1Manifest = buildManifest("1.0.1", v1Files)
        val transport = FakeOtaTransport(
            manifestJson = OtaBundleCodec.encodeManifest(v1Manifest),
            filesByUrl = v1Files.mapKeys { "$baseUrl/${it.key}" }
        )
        val updater = OtaUpdater(storage, transport, OnlineChecker(true), appVersionCode = 1)
        val check1 = updater.checkForUpdate(manifestUrl) as OtaCheckOutcome.UpdateAvailable
        updater.downloadAndInstall(check1.manifest, check1.rawManifestJson, {}, {}, SntfScheduleData::applyOtaBundle)

        // Corrupt remote metadata.json body (SHA-256 mismatch)
        val v2Files = buildCurrentJsonFiles(effectiveDateFr = "5 octobre 2026")
        val v2Manifest = buildManifest("1.0.2", v2Files)
        val tamperedFiles = v2Files.mapKeys { "$baseUrl/${it.key}" }.toMutableMap()
        tamperedFiles["$baseUrl/${OtaConfig.FILE_METADATA}"] = """{"effectiveDateFr":"TAMPERED"}"""
        transport.manifestJson = OtaBundleCodec.encodeManifest(v2Manifest)
        transport.filesByUrl = tamperedFiles

        val check2 = updater.checkForUpdate(manifestUrl) as OtaCheckOutcome.UpdateAvailable
        val install2 = updater.downloadAndInstall(
            check2.manifest,
            check2.rawManifestJson,
            {},
            {},
            SntfScheduleData::applyOtaBundle
        )
        assertTrue(install2 is OtaInstallOutcome.Failure)
        assertEquals(OtaErrorCode.INTEGRITY_FAILED, (install2 as OtaInstallOutcome.Failure).code)
        // Active version stays intact
        assertEquals("1.0.1", prefs.activeDataVersion)
        assertEquals("20 septembre 2026", SntfScheduleData.effectiveDateFr)
    }

    @Test
    fun automaticRollbackTriggersWhenActiveBundleCorruptedOnStartup() = runTest {
        // Install v1.0.1 then v1.0.2 so previous/ holds v1.0.1
        val v1Files = buildCurrentJsonFiles(effectiveDateFr = "20 septembre 2026")
        val v1Manifest = buildManifest("1.0.1", v1Files)
        val transport = FakeOtaTransport(
            manifestJson = OtaBundleCodec.encodeManifest(v1Manifest),
            filesByUrl = v1Files.mapKeys { "$baseUrl/${it.key}" }
        )
        val updater = OtaUpdater(storage, transport, OnlineChecker(true), appVersionCode = 1)
        val c1 = updater.checkForUpdate(manifestUrl) as OtaCheckOutcome.UpdateAvailable
        updater.downloadAndInstall(c1.manifest, c1.rawManifestJson, {}, {}, SntfScheduleData::applyOtaBundle)

        val v2Files = buildCurrentJsonFiles(effectiveDateFr = "10 octobre 2026")
        val v2Manifest = buildManifest("1.0.2", v2Files)
        transport.manifestJson = OtaBundleCodec.encodeManifest(v2Manifest)
        transport.filesByUrl = v2Files.mapKeys { "$baseUrl/${it.key}" }
        val c2 = updater.checkForUpdate(manifestUrl) as OtaCheckOutcome.UpdateAvailable
        updater.downloadAndInstall(c2.manifest, c2.rawManifestJson, {}, {}, SntfScheduleData::applyOtaBundle)
        assertEquals("1.0.2", prefs.activeDataVersion)

        // Corrupt current/metadata.json on disk to simulate post-install corruption
        File(storage.currentDir, OtaConfig.FILE_METADATA).writeText("{INVALID_JSON", Charsets.UTF_8)

        val (restoredBundle, rolledBack) = updater.loadInstalledBundleSafely()
        assertTrue(rolledBack)
        assertNotNull(restoredBundle)
        assertEquals("1.0.1", restoredBundle?.dataVersion)
        assertEquals("20 septembre 2026", restoredBundle?.metadata?.effectiveDateFr)
        assertEquals("1.0.1", prefs.activeDataVersion)
    }

    @Test
    fun ecdsaManifestSignatureVerificationWorks() = runTest {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"))
        val pair = kpg.generateKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(pair.public.encoded)

        val files = buildCurrentJsonFiles()
        val unsignedManifest = buildManifest("1.0.1", files)
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(pair.private)
        signer.update(OtaValidator.canonicalManifestPayload(unsignedManifest))
        val sigB64 = Base64.getEncoder().encodeToString(signer.sign())

        val signedManifest = unsignedManifest.copy(signature = sigB64)
        assertTrue(OtaValidator.verifyManifestSignature(signedManifest, pubB64))

        val tamperedManifest = signedManifest.copy(dataVersion = "9.9.9")
        assertFalse(OtaValidator.verifyManifestSignature(tamperedManifest, pubB64))
    }

    @Test
    fun semanticValidationRejectsBadBundle() {
        val files = buildCurrentJsonFiles()
        val tmpDir = File(tempRoot, "sem_val").apply { mkdirs() }
        files.forEach { (rel, content) ->
            val f = File(tmpDir, rel)
            f.parentFile?.mkdirs()
            f.writeText(content, Charsets.UTF_8)
        }
        val validBundle = OtaBundleCodec.decodeBundleFromDirectory(tmpDir, "1.0.1", "2026-09-20T00:00:00Z")
        assertTrue(OtaValidator.validateBundle(validBundle) is BundleValidationResult.Valid)

        val badTrain = validBundle.trains.first().copy(
            stops = validBundle.trains.first().stops.reversed()
        )
        val badBundle = validBundle.copy(trains = listOf(badTrain) + validBundle.trains.drop(1))
        assertTrue(OtaValidator.validateBundle(badBundle) is BundleValidationResult.Invalid)
    }

    @Test
    fun versionComparisonWorks() {
        assertTrue(compareVersions("1.0.1", "1.0.0") > 0)
        assertTrue(compareVersions("1.10.0", "1.2.9") > 0)
        assertTrue(compareVersions("v2.0.0", "1.9.9") > 0)
        assertEquals(0, compareVersions("1.0.0", "1.0.0"))
        assertTrue(compareVersions("1.0.0", "1.0.1") < 0)
    }

    private class OnlineChecker(private val online: Boolean) : OtaNetworkChecker {
        override fun isOnline(): Boolean = online
    }

    private class FakeOtaTransport(
        var manifestJson: String,
        var filesByUrl: Map<String, String>
    ) : OtaTransport {
        val downloadedUrls = mutableListOf<String>()

        override suspend fun fetchText(url: String, maxBytes: Long): String = manifestJson

        override suspend fun downloadFile(
            url: String,
            partialFile: File,
            expectedSizeBytes: Long,
            onBytesAdvanced: (downloadedTotal: Long) -> Unit
        ) {
            downloadedUrls.add(url)
            val content = filesByUrl[url] ?: throw IllegalStateException("Missing fake URL: $url")
            val bytes = content.toByteArray(Charsets.UTF_8)
            partialFile.parentFile?.mkdirs()
            partialFile.writeBytes(bytes)
            onBytesAdvanced(bytes.size.toLong())
        }
    }

    private class InMemoryOtaPrefs : OtaPrefsStore {
        override var activeDataVersion: String = OtaConfig.BUILT_IN_DATA_VERSION
        override var activePublishedAt: String = ""
        override var isUsingOtaData: Boolean = false
        override var autoCheckEnabled: Boolean = true
        override var manifestUrl: String = OtaConfig.DEFAULT_MANIFEST_URL
        override var lastCheckEpochMs: Long = 0L
        override var previousDataVersion: String = ""
        override var previousPublishedAt: String = ""
    }
}
