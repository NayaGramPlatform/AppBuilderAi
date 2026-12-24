package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text("Select a project to preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Open any project in Studio to see a live mobile preview.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = onOpenEditor, modifier = Modifier.height(48.dp)) { Text("Go to Studio") }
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
            delay(200L)
            renderedHtml = builtHtml
        }
    }
    LaunchedEffect(reloadKey) {
        renderedHtml = builtHtml
    }

    val errorCount = consoleEntries.count { it.level.equals("ERROR", ignoreCase = true) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Clean Preview Controls Bar
        AnimatedVisibility(visible = !fullScreenOverlay) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                ViewportButton(Icons.Rounded.PhoneAndroid, "Mobile", viewport == PreviewViewport.MOBILE) {
                                    viewport = PreviewViewport.MOBILE
                                }
                            }
                            item {
                                ViewportButton(Icons.Rounded.TabletAndroid, "Tablet", viewport == PreviewViewport.TABLET) {
                                    viewport = PreviewViewport.TABLET
                                }
                            }
                            item {
                                ViewportButton(Icons.Rounded.DesktopWindows, "Desktop", viewport == PreviewViewport.DESKTOP) {
                                    viewport = PreviewViewport.DESKTOP
                                }
                            }
                            item {
                                ViewportButton(Icons.Rounded.Fullscreen, "Full", viewport == PreviewViewport.FULL) {
                                    viewport = PreviewViewport.FULL
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (autoUpdate) EmeraldBright.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (autoUpdate) EmeraldBright.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { autoUpdate = !autoUpdate }
                                    .testTag("preview_autoupdate_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (autoUpdate) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (autoUpdate) "Live Sync ON" else "Manual Sync",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (autoUpdate) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            IconButton(
                                onClick = { fullScreenOverlay = true },
                                modifier = Modifier.testTag("preview_fullscreen_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Fullscreen,
                                    contentDescription = "Enter fullscreen preview",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { consoleOpen = !consoleOpen },
                                modifier = Modifier.testTag("preview_console_toggle")
                            ) {
                                Icon(
                                    Icons.Rounded.BugReport,
                                    contentDescription = "Toggle console",
                                    tint = if (errorCount > 0) StatusError else if (consoleOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    renderedHtml = builtHtml
                                    onReload()
                                },
                                modifier = Modifier.testTag("preview_reload_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Reload preview",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // Realistic Device Frame Preview Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    if (viewport == PreviewViewport.FULL || fullScreenOverlay) {
                        MaterialTheme.colorScheme.background
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                )
                .padding(
                    horizontal = if (viewport == PreviewViewport.FULL || fullScreenOverlay) 0.dp else 10.dp,
                    vertical = if (viewport == PreviewViewport.FULL || fullScreenOverlay) 0.dp else 8.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            val isPhoneChrome = viewport == PreviewViewport.MOBILE && !fullScreenOverlay

            val outerFrameModifier = if (fullScreenOverlay || viewport == PreviewViewport.FULL) {
                Modifier.fillMaxSize()
            } else {
                when (viewport) {
                    PreviewViewport.MOBILE -> Modifier
                        .widthIn(max = 390.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1A2234), Color(0xFF0B101D))
                            )
                        )
                        .border(2.5.dp, Color(0xFF334155), RoundedCornerShape(32.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                    PreviewViewport.TABLET -> Modifier
                        .widthIn(max = 768.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF141B2D))
                        .border(2.dp, Color(0xFF334155), RoundedCornerShape(22.dp))
                        .padding(6.dp)
                    PreviewViewport.DESKTOP -> Modifier
                        .widthIn(max = 1200.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF141B2D))
                        .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
                        .padding(4.dp)
                    PreviewViewport.FULL -> Modifier.fillMaxSize()
                }
            }

            Column(
                modifier = outerFrameModifier
                    .clip(
                        when {
                            fullScreenOverlay || viewport == PreviewViewport.FULL -> RoundedCornerShape(0.dp)
                            isPhoneChrome -> RoundedCornerShape(26.dp)
                            viewport == PreviewViewport.TABLET -> RoundedCornerShape(16.dp)
                            else -> RoundedCornerShape(10.dp)
                        }
                    )
                    .background(Color.White)
            ) {
                // Realistic Android Phone Status Bar + Punch-Hole Camera
                if (isPhoneChrome) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(Color(0xFF06132E))
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "9:41",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                        // Punch-hole camera dot
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF020610))
                                .border(1.dp, Color(0xFF1E293B), CircleShape)
                                .align(Alignment.Center)
                        )
                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                // Sandboxed Live WebView filling full available screen height
                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.WHITE)
                            settings.apply {
                                javaScriptEnabled = project.jsEnabled
                                domStorageEnabled = true
                                useWideViewPort = true
                                loadWithOverviewMode = true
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
                                    return !(url.startsWith("https://novabuilder.local") || url.startsWith("https://"))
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
                            loadDataWithBaseURL("https://novabuilder.local/", renderedHtml, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        val signature = "${reloadKey}_${renderedHtml.hashCode()}_${project.jsEnabled}"
                        if (webView.tag != signature) {
                            webView.settings.javaScriptEnabled = project.jsEnabled
                            webView.settings.setSupportZoom(project.zoomEnabled)
                            webView.tag = signature
                            webView.loadDataWithBaseURL("https://novabuilder.local/", renderedHtml, "text/html", "UTF-8", null)
                        }
                    }
                )

                // Realistic Bottom Gesture Indicator Bar
                if (isPhoneChrome) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .background(Color(0xFF06132E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(88.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.55f))
                        )
                    }
                }
            }

            if (fullScreenOverlay) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 6.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                ) {
                    IconButton(
                        onClick = { fullScreenOverlay = false },
                        modifier = Modifier.testTag("preview_exit_fullscreen_button")
                    ) {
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
                    .height(185.dp)
                    .background(CodeEditorBgDark)
                    .border(1.dp, Color(0xFF1F2D4A))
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
                        text = "Sandboxed preview active. Trigger buttons or console.log() to inspect live logs.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = Color.White.copy(alpha = 0.58f),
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
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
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
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) else null,
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
