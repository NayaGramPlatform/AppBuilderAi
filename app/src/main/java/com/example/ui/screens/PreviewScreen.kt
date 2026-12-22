package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.builder.ProjectValidator
import com.example.data.model.AppProject
import com.example.data.model.ConsoleEntry
import com.example.ui.theme.CodeEditorBgDark
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay

private enum class PreviewViewport(val label: String) {
    MOBILE("Mobile"),
    TABLET("Tablet"),
    DESKTOP("Desktop"),
    FULL("Full")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PreviewScreen(
    project: AppProject?,
    reloadKey: Int,
    consoleEntries: List<ConsoleEntry>,
    onReload: () -> Unit,
    onConsoleEntry: (ConsoleEntry) -> Unit,
    onClearConsole: () -> Unit,
    onAskAiErrors: () -> Unit,
    onOpenEditor: () -> Unit
) {
    if (project == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(10.dp))
                Text("Select a project to preview", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onOpenEditor) { Text("Go to Studio") }
            }
        }
        return
    }

    var viewport by remember { mutableStateOf(PreviewViewport.MOBILE) }
    var fullScreenOverlay by remember { mutableStateOf(false) }
    var autoUpdate by remember { mutableStateOf(true) }
    var consoleOpen by remember { mutableStateOf(false) }

    val builtHtml = remember(project.htmlCode, project.cssCode, project.jsCode, project.jsEnabled, reloadKey) {
        ProjectValidator.buildPreviewHtml(project)
    }
    var renderedHtml by remember { mutableStateOf(builtHtml) }

    LaunchedEffect(builtHtml, autoUpdate, reloadKey) {
        if (autoUpdate) {
            delay(250L)
            renderedHtml = builtHtml
        }
    }
    LaunchedEffect(reloadKey) {
        renderedHtml = builtHtml
    }

    val errorCount = consoleEntries.count { it.level.equals("ERROR", ignoreCase = true) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Preview Controls Bar
        AnimatedVisibility(visible = !fullScreenOverlay) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    LazyRow(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        item {
                            ViewportButton(Icons.Rounded.PhoneAndroid, "Mobile", viewport == PreviewViewport.MOBILE) { viewport = PreviewViewport.MOBILE }
                        }
                        item {
                            ViewportButton(Icons.Rounded.TabletAndroid, "Tablet", viewport == PreviewViewport.TABLET) { viewport = PreviewViewport.TABLET }
                        }
                        item {
                            ViewportButton(Icons.Rounded.DesktopWindows, "Desktop", viewport == PreviewViewport.DESKTOP) { viewport = PreviewViewport.DESKTOP }
                        }
                        item {
                            ViewportButton(Icons.Rounded.Fullscreen, "Full", viewport == PreviewViewport.FULL) { viewport = PreviewViewport.FULL }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = autoUpdate,
                            onClick = { autoUpdate = !autoUpdate },
                            label = { Text(if (autoUpdate) "Auto-Update ON" else "Manual Update", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("preview_autoupdate_chip")
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { fullScreenOverlay = true }, modifier = Modifier.testTag("preview_fullscreen_button")) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Enter fullscreen preview", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { consoleOpen = !consoleOpen }, modifier = Modifier.testTag("preview_console_toggle")) {
                            Icon(Icons.Rounded.BugReport, contentDescription = "Toggle console", tint = if (errorCount > 0) StatusError else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                renderedHtml = builtHtml
                                onReload()
                            },
                            modifier = Modifier.testTag("preview_reload_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload preview", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Sandboxed WebView Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(if (viewport == PreviewViewport.FULL || fullScreenOverlay) 0.dp else 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val frameModifier = if (fullScreenOverlay) {
                Modifier.fillMaxSize()
            } else {
                when (viewport) {
                    PreviewViewport.MOBILE -> Modifier
                        .widthIn(max = 390.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                    PreviewViewport.TABLET -> Modifier
                        .widthIn(max = 768.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    PreviewViewport.DESKTOP -> Modifier
                        .widthIn(max = 1200.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    PreviewViewport.FULL -> Modifier.fillMaxSize()
                }
            }

            AndroidView(
                modifier = frameModifier,
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = project.jsEnabled
                            domStorageEnabled = true
                            setSupportZoom(project.zoomEnabled)
                            builtInZoomControls = project.zoomEnabled
                            displayZoomControls = false
                            // Hardened sandbox: zero local file/content access, zero JS bridge
                            allowFileAccess = false
                            allowContentAccess = false
                            @Suppress("DEPRECATION")
                            allowFileAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            allowUniversalAccessFromFileURLs = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            cacheMode = WebSettings.LOAD_NO_CACHE
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val url = request?.url?.toString().orEmpty()
                                return !(url.startsWith("https://ngappbuilder.local") || url.startsWith("https://"))
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                                onConsoleEntry(
                                    ConsoleEntry(
                                        level = msg.messageLevel().name,
                                        message = msg.message().orEmpty(),
                                        lineNumber = msg.lineNumber()
                                    )
                                )
                                return true
                            }
                        }
                        tag = "${reloadKey}_${renderedHtml.hashCode()}_${project.jsEnabled}"
                        loadDataWithBaseURL("https://ngappbuilder.local/", renderedHtml, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    val signature = "${reloadKey}_${renderedHtml.hashCode()}_${project.jsEnabled}"
                    if (webView.tag != signature) {
                        webView.settings.javaScriptEnabled = project.jsEnabled
                        webView.settings.setSupportZoom(project.zoomEnabled)
                        webView.tag = signature
                        webView.loadDataWithBaseURL("https://ngappbuilder.local/", renderedHtml, "text/html", "UTF-8", null)
                    }
                }
            )

            if (fullScreenOverlay) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    tonalElevation = 6.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                ) {
                    IconButton(onClick = { fullScreenOverlay = false }, modifier = Modifier.testTag("preview_exit_fullscreen_button")) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit fullscreen preview")
                    }
                }
            }
        }

        // Collapsible Live Console Strip
        AnimatedVisibility(visible = consoleOpen && !fullScreenOverlay) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(CodeEditorBgDark)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Console (${consoleEntries.size}) · $errorCount error(s)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = if (errorCount > 0) StatusError else CyanBright,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onAskAiErrors) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Ask AI to explain errors", tint = EmeraldBright)
                    }
                    IconButton(onClick = onClearConsole) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear console", tint = Color.White.copy(alpha = 0.7f))
                    }
                }
                if (consoleEntries.isEmpty()) {
                    Text(
                        text = "Sandboxed preview active (no access to app tokens or private files). Trigger actions or console.log() to inspect output.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(consoleEntries.reversed()) { entry ->
                            val color = when {
                                entry.level.equals("ERROR", true) -> StatusError
                                entry.level.equals("WARNING", true) -> StatusWarning
                                else -> EmeraldBright
                            }
                            Text(
                                text = "[${entry.level}] L${entry.lineNumber}: ${entry.message}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Normal),
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewportButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
