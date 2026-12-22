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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

private enum class PreviewViewport { MOBILE, TABLET, FULL }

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text("Select a project to preview", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onOpenEditor) {
                    Text("Go to Studio")
                }
            }
        }
        return
    }

    var viewport by remember { mutableStateOf(PreviewViewport.FULL) }
    var consoleOpen by remember { mutableStateOf(false) }

    val htmlPayload = remember(project.htmlCode, project.cssCode, project.jsCode, project.jsEnabled, reloadKey) {
        ProjectValidator.buildPreviewHtml(project)
    }
    val errorCount = consoleEntries.count { it.level.equals("ERROR", ignoreCase = true) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Preview Controls Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewportButton(
                    icon = Icons.Rounded.PhoneAndroid,
                    label = "Mobile",
                    selected = viewport == PreviewViewport.MOBILE,
                    onClick = { viewport = PreviewViewport.MOBILE }
                )
                ViewportButton(
                    icon = Icons.Rounded.TabletAndroid,
                    label = "Tablet",
                    selected = viewport == PreviewViewport.TABLET,
                    onClick = { viewport = PreviewViewport.TABLET }
                )
                ViewportButton(
                    icon = Icons.Rounded.Fullscreen,
                    label = "Full",
                    selected = viewport == PreviewViewport.FULL,
                    onClick = { viewport = PreviewViewport.FULL }
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { consoleOpen = !consoleOpen },
                    modifier = Modifier.testTag("preview_console_toggle")
                ) {
                    Icon(
                        Icons.Rounded.BugReport,
                        contentDescription = "Toggle console",
                        tint = if (errorCount > 0) StatusError else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onReload,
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

        // Sandboxed WebView Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(if (viewport == PreviewViewport.FULL) 0.dp else 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val frameModifier = when (viewport) {
                PreviewViewport.MOBILE -> Modifier
                    .widthIn(max = 390.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                PreviewViewport.TABLET -> Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                PreviewViewport.FULL -> Modifier.fillMaxSize()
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
                            // Hardened sandbox: disable local file & content access
                            allowFileAccess = false
                            allowContentAccess = false
                            cacheMode = WebSettings.LOAD_NO_CACHE
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString().orEmpty()
                                // Allow only safe sandbox origin or https links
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
                        tag = "${reloadKey}_${htmlPayload.hashCode()}_${project.jsEnabled}"
                        loadDataWithBaseURL(
                            "https://ngappbuilder.local/",
                            htmlPayload,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                },
                update = { webView ->
                    val signature = "${reloadKey}_${htmlPayload.hashCode()}_${project.jsEnabled}"
                    if (webView.tag != signature) {
                        webView.settings.javaScriptEnabled = project.jsEnabled
                        webView.settings.setSupportZoom(project.zoomEnabled)
                        webView.tag = signature
                        webView.loadDataWithBaseURL(
                            "https://ngappbuilder.local/",
                            htmlPayload,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                }
            )
        }

        // Collapsible Live Console Strip
        AnimatedVisibility(visible = consoleOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(CodeEditorBgDark)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Console (${consoleEntries.size}) · $errorCount error(s)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = if (errorCount > 0) StatusError else CyanBright,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onAskAiErrors) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Ask AI to explain errors",
                            tint = EmeraldBright
                        )
                    }
                    IconButton(onClick = onClearConsole) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear console",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
                if (consoleEntries.isEmpty()) {
                    Text(
                        text = "No console messages yet. Use console.log() or trigger UI actions in your preview.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = Color.White.copy(alpha = 0.5f),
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
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Normal
                                ),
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
