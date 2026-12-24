package com.example

import com.example.data.remote.RemoteBuildClient
import com.example.data.remote.RemoteBuildSnapshot
import com.example.data.builder.AndroidProjectExporter
import com.example.data.builder.BuildEngine
import com.example.data.builder.ProjectValidator
import com.example.data.builder.ProjectZipImporter
import com.example.data.model.AppProject
import com.example.data.model.BuildJobStatus
import com.example.data.model.BuildType
import com.example.data.model.DisplayMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaBuilderPhase04Test {

    private fun validProject(): AppProject = AppProject(
        name = "Nova Shop",
        packageName = "com.example.novashop",
        versionName = "1.2.0",
        versionCode = 12L,
        minSdk = 26L,
        displayMode = DisplayMode.EDGE_TO_EDGE.id,
        lightStatusBarIcons = true,
        themeColorHex = "#1D4ED8",
        secondaryColorHex = "#0891B2",
        splashColorHex = "#0F287A",
        statusBarColorHex = "#0F287A",
        navBarColorHex = "#FFFFFF",
        htmlCode = "<!DOCTYPE html><html><head><meta name=\"viewport\" content=\"width=device-width\"></head><body><h1>Hi</h1></body></html>",
        cssCode = "body { margin: 0; }",
        jsCode = "console.log('ready');"
    )

    @Test
    fun validatorRejectsReservedPlatformPackageAndInvalidConfig() {
        val reserved = validProject().copy(packageName = "org.nayagram.novabuilder")
        val reservedReport = ProjectValidator.validate(reserved)
        assertTrue(reservedReport.errorCount > 0)
        assertTrue(reservedReport.issues.any { it.message.contains("reserved", ignoreCase = true) })

        val badConfig = validProject().copy(
            minSdk = 21L,
            displayMode = "unknown_mode",
            splashColorHex = "navy",
            statusBarColorHex = "#12345",
            navBarColorHex = "white",
            secondaryColorHex = "cyan",
            versionName = "",
            versionCode = 1_500_000L
        )
        val report = ProjectValidator.validate(badConfig)
        assertTrue(report.errorCount >= 7)

        val stages = BuildEngine.evaluateBuildStages(report)
        assertTrue(stages.any { it.label.contains("Theme, Display") && it.failed })
    }

    @Test
    fun exportAndZipImportRoundTripPreservesConfigAndCode() {
        val project = validProject()
        val zipBytes = AndroidProjectExporter.writeZipToBytes(project, emptyList())
        assertTrue(zipBytes.isNotEmpty())

        val files = AndroidProjectExporter.buildExportFiles(project)
        assertTrue(files.containsKey("nova-builder.json"))
        val gradle = files["app/build.gradle.kts"].orEmpty()
        assertTrue(gradle.contains("minSdk = 26"))
        assertTrue(gradle.contains("System.getenv(\"KEYSTORE_PATH\")"))
        assertFalse(gradle.contains("storePassword = \""))

        val mainActivity = files["app/src/main/java/com/example/novashop/MainActivity.kt"].orEmpty()
        assertTrue(mainActivity.contains("setDecorFitsSystemWindows(window, false)"))

        val importedResult = ProjectZipImporter.parseZipBytes(zipBytes)
        assertTrue(importedResult.isSuccess)
        val bundle = importedResult.getOrThrow()
        assertEquals("Nova Shop", bundle.project.name)
        assertEquals("com.example.novashop", bundle.project.packageName)
        assertEquals(26L, bundle.project.minSdk)
        assertEquals(DisplayMode.EDGE_TO_EDGE.id, bundle.project.displayMode)
        assertTrue(bundle.project.lightStatusBarIcons)
        assertEquals(project.htmlCode, bundle.project.htmlCode)
        assertEquals(project.cssCode, bundle.project.cssCode)
        assertEquals(project.jsCode, bundle.project.jsCode)
    }

    @Test
    fun zipImporterRejectsZipSlipAndIgnoresKeystores() {
        val evilZip = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("../../etc/passwd"))
                zos.write("nope".toByteArray())
                zos.closeEntry()
            }
            baos.toByteArray()
        }
        assertTrue(ProjectZipImporter.parseZipBytes(evilZip).isFailure)

        val ksZip = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("index.html"))
                zos.write("<!DOCTYPE html><html><body>ok</body></html>".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("secret/upload.jks"))
                zos.write(byteArrayOf(1, 2, 3, 4))
                zos.closeEntry()
            }
            baos.toByteArray()
        }
        val parsed = ProjectZipImporter.parseZipBytes(ksZip).getOrThrow()
        assertTrue(parsed.warnings.any { it.contains("upload.jks") })
        assertTrue(parsed.assets.none { it.relativePath.endsWith(".jks") })
    }

    @Test
    fun buildEnginePreparesArchiveAndComputesSha256() {
        val (report, bytes) = BuildEngine.prepareBuildArchive(validProject(), emptyList())
        assertEquals(0, report.errorCount)
        assertNotNull(bytes)
        val sha = BuildEngine.computeSha256Hex(bytes!!)
        assertEquals(64, sha.length)

        val active = BuildEngine.toActiveBuildJob(
            buildType = BuildType.APK_BUILD,
            snapshot = RemoteBuildSnapshot(
                jobId = "job_1234",
                status = BuildJobStatus.BUILDING,
                progressPercent = 60,
                durationMs = 15_000L,
                message = "Running Gradle",
                logTail = ":app:assembleDebug",
                artifactName = "",
                artifactSha256 = "",
                artifactDownloadUrl = ""
            ),
            startedAtMs = 1_000L
        )
        assertTrue(active.canCancel)
        assertEquals("15s", BuildEngine.formatDuration(active.durationMs))
    }

    @Test
    fun remoteBuildClientEnforcesHttpsExceptLoopback() {
        val client = RemoteBuildClient()
        assertTrue(client.validateServerUrl("https://build.novabuilder.org").isSuccess)
        assertTrue(client.validateServerUrl("http://127.0.0.1:8787").isSuccess)
        assertTrue(client.validateServerUrl("http://10.0.2.2:8787").isSuccess)
        assertTrue(client.validateServerUrl("http://public.example.com").isFailure)
        assertTrue(client.validateServerUrl("ftp://build.example.com").isFailure)
    }
}
