package com.example

import com.example.data.builder.AndroidProjectExporter
import com.example.data.builder.ProjectValidator
import com.example.data.core.FrameworkRegistry
import com.example.data.model.AppProject
import com.example.data.model.ProjectFramework
import com.example.data.model.SupportedAndroidPermissions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 02 unit tests covering core validator, pluggable framework registry,
 * Android Gradle export (splash XML, permissions, target branch), and JSON backup round-trip.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NGAppBuilderPhase02Test {

    private fun sampleProject(): AppProject = AppProject(
        name = "NayaShop Test",
        packageName = "com.nayagram.shoptest",
        versionName = "2.1.0",
        versionCode = 7L,
        framework = ProjectFramework.HTML_WEB.name,
        themeColorHex = "#1D4ED8",
        splashColorHex = "#0F287A",
        requestedPermissions = "INTERNET,VIBRATE,CAMERA",
        githubRepo = "NayaGramPlatform/NGAppBuilder",
        githubBranch = "develop",
        extraFolders = "assets,pages,icons",
        htmlCode = "<!DOCTYPE html><html><head><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"></head><body><h1>Hi</h1></body></html>",
        cssCode = "body { color: #111; }",
        jsCode = "console.log('ok');"
    )

    @Test
    fun validator_acceptsValidProject_andFlagsInvalidPackageAndBraces() {
        val valid = ProjectValidator.validate(sampleProject())
        assertEquals(0, valid.errorCount)
        assertEquals("passed", valid.status)

        val broken = sampleProject().copy(
            packageName = "INVALID_PKG",
            cssCode = "body { color: red;",
            jsCode = "function test( { console.log('oops');"
        )
        val report = ProjectValidator.validate(broken)
        assertTrue("Expected validation errors for broken project", report.errorCount >= 2)
        assertEquals("failed", report.status)
    }

    @Test
    fun exporter_generatesSplashXmlPermissionsAndTargetBranch() {
        val project = sampleProject()
        val files = AndroidProjectExporter.buildExportFiles(project)

        assertTrue(files.containsKey("gradle.properties"))
        assertTrue(files.getValue("gradle.properties").contains("android.useAndroidX=true"))
        assertTrue(files.containsKey("app/src/main/res/drawable/splash_background.xml"))
        assertTrue(files.containsKey("app/src/main/res/values/themes.xml"))
        assertTrue(files.containsKey(".github/workflows/build-android.yml"))

        val manifest = files.getValue("app/src/main/AndroidManifest.xml")
        assertTrue(manifest.contains("android.permission.INTERNET"))
        assertTrue(manifest.contains("android.permission.VIBRATE"))
        assertTrue(manifest.contains("android.permission.CAMERA"))
        assertFalse(manifest.contains("android.permission.READ_MEDIA_IMAGES"))

        val workflow = files.getValue(".github/workflows/build-android.yml")
        assertTrue("Workflow should target project branch", workflow.contains("develop"))
    }

    @Test
    fun previewHtml_handlesDollarAndBackslashInUserCodeWithoutCrashing() {
        val project = sampleProject().copy(
            cssCode = "body::after { content: '$1 \\\\ ok'; }",
            jsCode = "const msg = `Hello \${'$'}user \\n!`; document.getElementById('app');"
        )
        val html = ProjectValidator.buildPreviewHtml(project)
        assertTrue(html.contains("<style>"))
        assertTrue(html.contains("<script>"))
        assertTrue(html.contains("$1"))
    }

    @Test
    fun exporter_jsonRoundTripPreservesPhase02Config() {
        val original = sampleProject()
        val json = AndroidProjectExporter.serializeProjectJson(original)
        val parsedResult = AndroidProjectExporter.parseProjectJson(json)
        assertTrue(parsedResult.isSuccess)

        val parsed = parsedResult.getOrThrow()
        assertEquals(original.name, parsed.name)
        assertEquals(original.packageName, parsed.packageName)
        assertEquals(original.versionName, parsed.versionName)
        assertEquals(original.versionCode, parsed.versionCode)
        assertEquals(original.splashColorHex, parsed.splashColorHex)
        assertEquals(original.githubBranch, parsed.githubBranch)
        assertEquals(
            SupportedAndroidPermissions.parse(original.requestedPermissions),
            SupportedAndroidPermissions.parse(parsed.requestedPermissions)
        )
    }

    @Test
    fun frameworkRegistry_resolvesActiveAndPlannedAdapters() {
        val html = FrameworkRegistry.resolve(ProjectFramework.HTML_WEB.name)
        assertTrue(html.isAvailableNow)
        assertTrue(html.supportsLivePreview)

        val flutter = FrameworkRegistry.resolve(ProjectFramework.FLUTTER_PLANNED.name)
        assertFalse(flutter.isAvailableNow)
        assertEquals("warning", flutter.validate(sampleProject()).status)

        val rn = FrameworkRegistry.resolve(ProjectFramework.REACT_NATIVE_PLANNED.name)
        assertFalse(rn.isAvailableNow)
        assertEquals("warning", rn.validate(sampleProject()).status)
    }
}
