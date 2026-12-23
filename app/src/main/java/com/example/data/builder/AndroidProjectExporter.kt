package com.example.data.builder

import com.example.data.model.AppProject
import com.example.data.model.LocalAsset
import com.example.data.model.SupportedAndroidPermissions
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a real, complete Android Gradle Kotlin DSL project ZIP
 * with a hardened WebView host, splash screen, configured permissions,
 * and a GitHub Actions workflow that builds genuine APK and AAB artifacts.
 */
object AndroidProjectExporter {

    fun serializeProjectJson(project: AppProject): String = JSONObject().apply {
        put("format", "nova-builder-project-v4")
        put("name", project.name)
        put("packageName", project.packageName)
        put("versionName", project.versionName)
        put("versionCode", project.versionCode)
        put("framework", project.framework)
        put("themeColorHex", project.themeColorHex)
        put("secondaryColorHex", project.secondaryColorHex)
        put("splashColorHex", project.splashColorHex)
        put("statusBarColorHex", project.statusBarColorHex)
        put("navBarColorHex", project.navBarColorHex)
        put("minSdk", project.minSdk.coerceIn(24L, 35L))
        put("displayMode", project.displayMode)
        put("lightStatusBarIcons", project.lightStatusBarIcons)
        put("visualBlocksJson", project.visualBlocksJson)
        put("orientation", project.orientation)
        put("jsEnabled", project.jsEnabled)
        put("zoomEnabled", project.zoomEnabled)
        put("fullscreenEnabled", project.fullscreenEnabled)
        put("requestedPermissions", project.requestedPermissions)
        put("githubRepo", project.githubRepo)
        put("githubBranch", project.githubBranch)
        put("extraFolders", project.extraFolders)
        put("htmlCode", project.htmlCode)
        put("cssCode", project.cssCode)
        put("jsCode", project.jsCode)
    }.toString(2)

    fun parseProjectJson(rawJson: String): Result<AppProject> = try {
        val obj = JSONObject(rawJson)
        val name = obj.optString("name", "Imported App").trim().take(60).ifBlank { "Imported App" }
        val permissions = SupportedAndroidPermissions.serialize(
            SupportedAndroidPermissions.parse(obj.optString("requestedPermissions", "INTERNET"))
        )
        val rawDisplayMode = obj.optString("displayMode", "").trim()
        val resolvedDisplayMode = if (rawDisplayMode in com.example.data.model.DisplayMode.allowedIds) {
            rawDisplayMode
        } else if (obj.optBoolean("fullscreenEnabled", false)) {
            com.example.data.model.DisplayMode.FULLSCREEN.id
        } else {
            com.example.data.model.DisplayMode.STANDARD.id
        }
        val rawPkg = obj.optString("packageName", "com.novabuilder.imported").trim().take(100)
        val safePkg = if (ProjectValidator.isReservedPackage(rawPkg)) "com.novabuilder.imported" else rawPkg
        Result.success(
            AppProject(
                name = name,
                packageName = safePkg,
                versionName = obj.optString("versionName", "1.0.0").take(30),
                versionCode = obj.optLong("versionCode", 1L).coerceIn(1L, 999999L),
                framework = obj.optString("framework", "HTML_WEB"),
                themeColorHex = obj.optString("themeColorHex", "#1D4ED8"),
                secondaryColorHex = obj.optString("secondaryColorHex", "#0891B2"),
                splashColorHex = obj.optString("splashColorHex", "#0F287A"),
                statusBarColorHex = obj.optString("statusBarColorHex", "#0F287A"),
                navBarColorHex = obj.optString("navBarColorHex", "#FFFFFF"),
                minSdk = obj.optLong("minSdk", 24L).coerceIn(24L, 35L),
                displayMode = resolvedDisplayMode,
                lightStatusBarIcons = obj.optBoolean("lightStatusBarIcons", false),
                visualBlocksJson = obj.optString("visualBlocksJson", "[]").take(60000),
                orientation = obj.optString("orientation", "portrait"),
                jsEnabled = obj.optBoolean("jsEnabled", true),
                zoomEnabled = obj.optBoolean("zoomEnabled", false),
                fullscreenEnabled = obj.optBoolean("fullscreenEnabled", resolvedDisplayMode == "fullscreen" || resolvedDisplayMode == "immersive"),
                requestedPermissions = permissions,
                githubRepo = obj.optString("githubRepo", "").take(120),
                githubBranch = obj.optString("githubBranch", "main").take(80).ifBlank { "main" },
                extraFolders = obj.optString("extraFolders", "assets,pages,components").take(300),
                htmlCode = obj.optString("htmlCode", "").take(200000),
                cssCode = obj.optString("cssCode", "").take(100000),
                jsCode = obj.optString("jsCode", "").take(100000),
                status = "draft",
                iconLabel = name.filter { it.isLetterOrDigit() }.uppercase().take(2).ifBlank { "NB" }
            )
        )
    } catch (e: Exception) {
        Result.failure(Exception("Invalid Nova Builder project JSON: ${e.message}"))
    }

    fun buildExportFiles(project: AppProject): Map<String, String> {
        val candidatePackage = project.packageName.trim().lowercase()
        val safePackage = candidatePackage
            .takeIf {
                it.matches(Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$")) &&
                    !ProjectValidator.isReservedPackage(it)
            }
            ?: "com.novabuilder.app"
        val packagePath = safePackage.replace('.', '/')
        val safeName = xmlEscape(project.name.ifBlank { "Nova App" })
        val safeMinSdk = project.minSdk.coerceIn(24L, 35L)
        val safeDisplayMode = project.displayMode
            .takeIf { it in com.example.data.model.DisplayMode.allowedIds }
            ?: com.example.data.model.DisplayMode.STANDARD.id
        val safeThemeHex = project.themeColorHex.takeIf { ProjectValidator.isHexColorValid(it) } ?: "#1D4ED8"
        val safeSecondaryHex = project.secondaryColorHex.takeIf { ProjectValidator.isHexColorValid(it) } ?: "#0891B2"
        val safeSplashHex = project.splashColorHex.takeIf { ProjectValidator.isHexColorValid(it) } ?: "#0F287A"
        val safeStatusBarHex = project.statusBarColorHex.takeIf { ProjectValidator.isHexColorValid(it) } ?: safeSplashHex
        val safeNavBarHex = project.navBarColorHex.takeIf { ProjectValidator.isHexColorValid(it) } ?: "#FFFFFF"
        val safeBranch = project.githubBranch.trim().replace(Regex("[^a-zA-Z0-9._/-]"), "").ifBlank { "main" }
        val permissions = SupportedAndroidPermissions.parse(project.requestedPermissions).sorted()
        val permissionsXml = permissions.joinToString("\n") {
            "    <uses-permission android:name=\"android.permission.$it\" />"
        }

        val orientationAttr = when (project.orientation) {
            "landscape" -> "landscape"
            "sensor" -> "fullSensor"
            else -> "portrait"
        }

        val configJson = JSONObject().apply {
            put("builder", "Nova Builder")
            put("phase", "04")
            put("format", "nova-builder-project-v4")
            put("name", project.name)
            put("packageName", safePackage)
            put("versionName", project.versionName)
            put("versionCode", project.versionCode)
            put("framework", project.framework)
            put("orientation", project.orientation)
            put("minSdk", safeMinSdk)
            put("displayMode", safeDisplayMode)
            put("lightStatusBarIcons", project.lightStatusBarIcons)
            put("themeColorHex", safeThemeHex)
            put("secondaryColorHex", safeSecondaryHex)
            put("splashColorHex", safeSplashHex)
            put("statusBarColorHex", safeStatusBarHex)
            put("navBarColorHex", safeNavBarHex)
            put("permissions", permissions.joinToString(","))
            put("githubBranch", safeBranch)
            put("jsEnabled", project.jsEnabled)
            put("zoomEnabled", project.zoomEnabled)
            put("fullscreenEnabled", project.fullscreenEnabled || safeDisplayMode == "fullscreen" || safeDisplayMode == "immersive")
            put("htmlCode", project.htmlCode)
            put("cssCode", project.cssCode)
            put("jsCode", project.jsCode)
        }.toString(2)

        val displaySetupSnippet = when (safeDisplayMode) {
            "edge_to_edge" -> """
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
                androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = ${!project.lightStatusBarIcons}
            """.trimIndent()
            "immersive" -> """
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
                val controller = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            """.trimIndent()
            "fullscreen" -> """
                val controller = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            """.trimIndent()
            else -> """
                androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = ${!project.lightStatusBarIcons}
            """.trimIndent()
        }

        val mainActivity = """
package $safePackage

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

class MainActivity : ComponentActivity() {
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        $displaySetupSnippet
        webView = WebView(this)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = ${project.jsEnabled}
            domStorageEnabled = true
            setSupportZoom(${project.zoomEnabled})
            builtInZoomControls = ${project.zoomEnabled}
            displayZoomControls = false
            allowFileAccess = false
            allowContentAccess = false
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString().orEmpty()
                return !(url.startsWith("https://") || url.startsWith("file:///android_asset/"))
            }
        }
        webView.loadUrl("file:///android_asset/www/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
    }
}
        """.trimIndent()

        val manifest = """
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
$permissionsXml

    <application
        android:allowBackup="false"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.NovaGeneratedApp">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:screenOrientation="$orientationAttr">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
        """.trimIndent()

        val themesXml = """
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.NovaGeneratedApp" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@drawable/splash_background</item>
        <item name="android:statusBarColor">@color/status_bar_bg</item>
        <item name="android:navigationBarColor">@color/nav_bar_bg</item>
        <item name="android:windowLightStatusBar">${!project.lightStatusBarIcons}</item>
    </style>
</resources>
        """.trimIndent()

        val splashBgXml = """
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="@color/splash_bg" />
</shape>
        """.trimIndent()

        val settingsGradle = """
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "${project.name.replace("\"", "").ifBlank { "NGApp" }}"
include(":app")
        """.trimIndent()

        val rootBuildGradle = """
plugins {
    id("com.android.application") version "8.9.1" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
}
        """.trimIndent()

        val appBuildGradle = """
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "$safePackage"
    compileSdk = 35

    defaultConfig {
        applicationId = "$safePackage"
        minSdk = $safeMinSdk
        targetSdk = 35
        versionCode = ${project.versionCode}
        versionName = "${project.versionName.replace("\"", "")}"
    }

    val ksPath = System.getenv("KEYSTORE_PATH")
    val ksStorePassword = System.getenv("STORE_PASSWORD")
    val ksKeyAlias = System.getenv("KEY_ALIAS")
    val ksKeyPassword = System.getenv("KEY_PASSWORD")
    val hasReleaseSigning = !ksPath.isNullOrBlank() &&
        !ksStorePassword.isNullOrBlank() &&
        !ksKeyAlias.isNullOrBlank() &&
        !ksKeyPassword.isNullOrBlank() &&
        file(ksPath).exists()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(ksPath!!)
                storePassword = ksStorePassword
                keyAlias = ksKeyAlias
                keyPassword = ksKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.10.1")
    implementation("androidx.core:core-ktx:1.15.0")
}
        """.trimIndent()

        val stringsXml = """
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">$safeName</string>
</resources>
        """.trimIndent()

        val colorsXml = """
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="brand_primary">$safeThemeHex</color>
    <color name="brand_secondary">$safeSecondaryHex</color>
    <color name="splash_bg">$safeSplashHex</color>
    <color name="status_bar_bg">$safeStatusBarHex</color>
    <color name="nav_bar_bg">$safeNavBarHex</color>
</resources>
        """.trimIndent()

        val bundledHtml = ProjectValidator.buildPreviewHtml(project)

        val githubWorkflow = """
name: Build Android APK & AAB

on:
  workflow_dispatch:
  push:
    branches: [ $safeBranch ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout source
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'

      - name: Accept Android SDK Licenses & Install API 35
        run: |
          set +o pipefail
          yes | sdkmanager --licenses > /dev/null || true
          sdkmanager "platforms;android-35" "build-tools;35.0.0"

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.11.1'

      - name: Decode Optional Release Keystore
        env:
          KEYSTORE_BASE64: ${'$'}{{ secrets.KEYSTORE_BASE64 }}
        run: |
          if [ -n "${'$'}KEYSTORE_BASE64" ]; then
            echo "${'$'}KEYSTORE_BASE64" | base64 --decode > "${'$'}RUNNER_TEMP/release.jks"
            echo "KEYSTORE_PATH=${'$'}RUNNER_TEMP/release.jks" >> "${'$'}GITHUB_ENV"
          fi

      - name: Build Debug APK
        run: gradle assembleDebug --no-daemon

      - name: Build Release AAB
        env:
          STORE_PASSWORD: ${'$'}{{ secrets.STORE_PASSWORD }}
          KEY_ALIAS: ${'$'}{{ secrets.KEY_ALIAS }}
          KEY_PASSWORD: ${'$'}{{ secrets.KEY_PASSWORD }}
        run: gradle bundleRelease --no-daemon

      - name: Cleanup Keystore
        if: always()
        run: rm -f "${'$'}RUNNER_TEMP/release.jks"

      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: app-debug-apk
          path: app/build/outputs/apk/debug/*.apk

      - name: Upload AAB Artifact
        uses: actions/upload-artifact@v4
        with:
          name: app-release-aab
          path: app/build/outputs/bundle/release/*.aab
        """.trimIndent()

        val readme = """
# ${project.name}

Generated by **Nova Builder** (`$safePackage` v${project.versionName}).

## Configured Features
- Splash Color: `$safeSplashHex`
- Theme Color: `$safeThemeHex`
- Permissions: `${permissions.joinToString(", ")}`
- Target GitHub Branch: `$safeBranch`

## Build Real APK & AAB
1. Push this project to GitHub (or use Nova Builder's GitHub Sync).
2. Open the **Actions** tab on GitHub and run **Build Android APK & AAB**.
3. Download the compiled `app-debug.apk` and `app-release.aab` artifacts.

Note: Play Store release signing requires adding your private upload keystore via GitHub Secrets.
        """.trimIndent()

        val gradleProperties = """
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
android.useAndroidX=true
android.enableJetifier=false
android.nonTransitiveRClass=true
kotlin.code.style=official
        """.trimIndent()

        return linkedMapOf(
            "nova-builder.json" to configJson,
            "README.md" to readme,
            "gradle.properties" to gradleProperties,
            "settings.gradle.kts" to settingsGradle,
            "build.gradle.kts" to rootBuildGradle,
            "app/build.gradle.kts" to appBuildGradle,
            "app/src/main/AndroidManifest.xml" to manifest,
            "app/src/main/java/$packagePath/MainActivity.kt" to mainActivity,
            "app/src/main/res/values/strings.xml" to stringsXml,
            "app/src/main/res/values/colors.xml" to colorsXml,
            "app/src/main/res/values/themes.xml" to themesXml,
            "app/src/main/res/drawable/splash_background.xml" to splashBgXml,
            "app/src/main/assets/www/index.html" to bundledHtml,
            "app/src/main/assets/www/styles.css" to project.cssCode,
            "app/src/main/assets/www/app.js" to project.jsCode,
            ".github/workflows/build-android.yml" to githubWorkflow
        )
    }

    fun writeZipToBytes(project: AppProject, localAssets: List<LocalAsset>): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        writeZip(project, localAssets, baos)
        return baos.toByteArray()
    }

    fun writeZip(
        project: AppProject,
        localAssets: List<LocalAsset>,
        outputStream: OutputStream
    ): Int {
        val textFiles = buildExportFiles(project)
        var fileCount = 0
        ZipOutputStream(outputStream).use { zos ->
            textFiles.forEach { (path, content) ->
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
                fileCount++
            }
            localAssets.forEach { asset ->
                val f = File(asset.absolutePath)
                if (f.exists() && f.isFile) {
                    val safeRel = asset.relativePath
                        .split('/', '\\')
                        .filter { it.isNotBlank() && it != "." && it != ".." }
                        .joinToString("/") { it.replace(Regex("[^a-zA-Z0-9._-]"), "_") }
                    if (safeRel.isNotBlank()) {
                        zos.putNextEntry(ZipEntry("app/src/main/assets/www/$safeRel"))
                        f.inputStream().use { input -> input.copyTo(zos) }
                        zos.closeEntry()
                        fileCount++
                    }
                }
            }
        }
        return fileCount
    }

    private fun xmlEscape(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
