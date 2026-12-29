package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SandipTheme

/**
 * Extracts a self-contained runnable HTML demo document from an AI coding reply.
 * Supports either a single ```html block or separate ```html + ```css + ```js blocks.
 */
fun extractRunnableHtmlPreview(messageText: String): String? {
    val parts = messageText.split("```")
    if (parts.size < 3) return null

    var htmlBlock: String? = null
    val cssBlocks = mutableListOf<String>()
    val jsBlocks = mutableListOf<String>()

    for (i in 1 until parts.size step 2) {
        val raw = parts[i]
        val hasNewline = raw.contains('\n')
        val lang = if (hasNewline) raw.substringBefore('\n').trim().lowercase() else ""
        val body = if (hasNewline && lang.isNotEmpty() && lang.length <= 16 && !lang.contains(' ')) {
            raw.substringAfter('\n').trim()
        } else {
            raw.trim()
        }
        if (body.isEmpty()) continue

        when {
            lang == "html" || lang == "htm" || lang == "svg" ||
                body.startsWith("<!doctype", ignoreCase = true) ||
                body.startsWith("<html", ignoreCase = true) -> {
                htmlBlock = body
            }
            lang == "css" -> cssBlocks.add(body)
            lang == "js" || lang == "javascript" -> jsBlocks.add(body)
        }
    }

    val primaryHtml = htmlBlock ?: return null
    return assemblePreviewHtml(primaryHtml, cssBlocks, jsBlocks)
}

fun buildSingleBlockPreviewHtml(rawLang: String?, code: String): String? {
    val lang = rawLang?.trim()?.lowercase().orEmpty()
    val trimmed = code.trim()
    val isPreviewable = lang == "html" || lang == "htm" || lang == "svg" ||
        trimmed.startsWith("<!doctype", ignoreCase = true) ||
        trimmed.startsWith("<html", ignoreCase = true)
    if (!isPreviewable || trimmed.isEmpty()) return null
    return assemblePreviewHtml(trimmed, emptyList(), emptyList())
}

private fun assemblePreviewHtml(
    html: String,
    extraCss: List<String>,
    extraJs: List<String>
): String {
    val hasFullDoc = html.contains("<html", ignoreCase = true) ||
        html.contains("<!doctype", ignoreCase = true)

    val cssTag = if (extraCss.isNotEmpty()) {
        "<style>\n${extraCss.joinToString("\n")}\n</style>"
    } else ""

    val jsTag = if (extraJs.isNotEmpty()) {
        "<script>\n${extraJs.joinToString("\n")}\n</script>"
    } else ""

    if (hasFullDoc) {
        var result = html
        if (cssTag.isNotEmpty()) {
            result = if (result.contains("</head>", ignoreCase = true)) {
                result.replaceFirst(Regex("</head>", RegexOption.IGNORE_CASE), "$cssTag\n</head>")
            } else {
                "$cssTag\n$result"
            }
        }
        if (jsTag.isNotEmpty()) {
            result = if (result.contains("</body>", ignoreCase = true)) {
                result.replaceFirst(Regex("</body>", RegexOption.IGNORE_CASE), "$jsTag\n</body>")
            } else {
                "$result\n$jsTag"
            }
        }
        return result
    }

    return """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <style>
            * { box-sizing: border-box; }
            body {
              margin: 0;
              min-height: 100vh;
              background: #080d1b;
              color: #eef4ff;
              font-family: system-ui, -apple-system, sans-serif;
            }
          </style>
          $cssTag
        </head>
        <body>
          $html
          $jsTag
        </body>
        </html>
    """.trimIndent()
}

@Composable
fun LiveAppPreviewDialog(
    htmlCode: String,
    title: String = "Live App Demo",
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val tokens = SandipTheme.tokens
    val clipboard = LocalClipboardManager.current
    var showCodeTab by remember { mutableStateOf(false) }
    var phoneFrameMode by remember { mutableStateOf(true) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var previewInstanceKey by remember { mutableIntStateOf(0) }
    var useSoftwareLayer by remember { mutableStateOf(false) }
    var didAutoRetrySoftware by remember { mutableStateOf(false) }
    var rendererError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler { onDismiss() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.bgDeep)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.panel)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tokens.emerald)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!showCodeTab) {
                        IconButton(
                            onClick = { phoneFrameMode = !phoneFrameMode },
                            modifier = Modifier.testTag("preview_frame_toggle")
                        ) {
                            Icon(
                                imageVector = if (phoneFrameMode) Icons.Filled.Fullscreen else Icons.Filled.PhoneAndroid,
                                contentDescription = if (phoneFrameMode) "Full screen preview" else "Phone frame preview",
                                tint = tokens.textMuted
                            )
                        }
                        IconButton(
                            onClick = {
                                rendererError = null
                                previewInstanceKey += 1
                                reloadKey += 1
                            },
                            modifier = Modifier.testTag("preview_reload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reload demo",
                                tint = tokens.cyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("preview_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview",
                            tint = tokens.textPrimary
                        )
                    }
                }
            }

            // Segmented Preview / Code tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.panel)
                    .border(1.dp, tokens.border, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PreviewTabPill(
                    label = "Demo Preview",
                    icon = Icons.Filled.PlayArrow,
                    selected = !showCodeTab,
                    onClick = { showCodeTab = false },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_tab_demo")
                )
                PreviewTabPill(
                    label = "Source Code",
                    icon = Icons.Filled.Code,
                    selected = showCodeTab,
                    onClick = { showCodeTab = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_tab_code")
                )
            }

            // Main content area: keep WebView alive across tab switches to avoid Chromium teardown crashes.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (phoneFrameMode && !showCodeTab) 18.dp else 0.dp)
                    .padding(bottom = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                val containerModifier = if (phoneFrameMode && !showCodeTab) {
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(tokens.cyan.copy(alpha = 0.7f), tokens.violet.copy(alpha = 0.6f))
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                } else {
                    Modifier.fillMaxSize()
                }

                Box(modifier = containerModifier) {
                    if (rendererError == null) {
                        key(previewInstanceKey) {
                            SandboxedHtmlPreview(
                                html = htmlCode,
                                reloadKey = reloadKey,
                                isVisible = !showCodeTab,
                                useSoftwareLayer = useSoftwareLayer,
                                onRendererGone = { message ->
                                    if (!didAutoRetrySoftware) {
                                        didAutoRetrySoftware = true
                                        useSoftwareLayer = true
                                        previewInstanceKey += 1
                                    } else {
                                        rendererError = message
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else if (!showCodeTab) {
                        PreviewFallbackCard(
                            message = rendererError.orEmpty(),
                            onRetry = {
                                rendererError = null
                                useSoftwareLayer = true
                                previewInstanceKey += 1
                                reloadKey += 1
                            },
                            onViewCode = { showCodeTab = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (showCodeTab) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.panel,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "HTML / CSS / JS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.cyan
                                )
                                Surface(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(htmlCode))
                                        onCopied()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.blue.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, tokens.blue.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("preview_copy_code_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy HTML code",
                                            tint = tokens.cyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Copy",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tokens.textPrimary
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(tokens.bgDeep)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = htmlCode,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(tokens.blue, tokens.cyan))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else tokens.textMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else tokens.textMuted
        )
    }
}

@Composable
private fun PreviewFallbackCard(
    message: String,
    onRetry: () -> Unit,
    onViewCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    Column(
        modifier = modifier
            .background(tokens.panel)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = tokens.amber,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Preview paused",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textMuted
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.blue),
                modifier = Modifier.testTag("preview_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reload Demo")
            }
            Surface(
                onClick = onViewCode,
                shape = RoundedCornerShape(50),
                color = tokens.bgDeep,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.testTag("preview_fallback_code_button")
            ) {
                Text(
                    text = "View Code",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

private data class PreviewTag(
    val html: String,
    val reloadKey: Int,
    val destroyed: Boolean = false
)

private fun safeDestroyWebView(webView: WebView, loadBlank: Boolean = true) {
    val existingTag = webView.tag as? PreviewTag
    if (existingTag?.destroyed == true) return
    webView.tag = (existingTag ?: PreviewTag("", 0)).copy(destroyed = true)
    runCatching {
        webView.stopLoading()
        if (loadBlank) {
            webView.loadUrl("about:blank")
        }
        webView.onPause()
        webView.clearHistory()
        webView.removeAllViews()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }.onFailure { e ->
        Log.w("LivePreviewSheet", "WebView teardown warning", e)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedHtmlPreview(
    html: String,
    reloadKey: Int,
    isVisible: Boolean,
    useSoftwareLayer: Boolean,
    onRendererGone: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            try {
                WebView(context).apply {
                    setBackgroundColor(AndroidColor.parseColor("#080D1B"))
                    setLayerType(
                        if (useSoftwareLayer) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_HARDWARE,
                        null
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        domStorageEnabled = false
                        allowFileAccess = false
                        allowContentAccess = false
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        setGeolocationEnabled(false)
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        loadWithOverviewMode = true
                        useWideViewPort = true
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            // Block external navigation inside offline sandboxed preview.
                            return true
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                detail?.didCrash() == true
                            } else {
                                true
                            }
                            Log.w(
                                "LivePreviewSheet",
                                "WebView renderer gone (didCrash=$didCrash); recovering safely."
                            )
                            view?.let { safeDestroyWebView(it, loadBlank = false) }
                            Handler(Looper.getMainLooper()).post {
                                onRendererGone(
                                    if (didCrash) {
                                        "The preview browser engine reset while rendering this demo. Tap Reload Demo to run it in safe mode."
                                    } else {
                                        "The preview was paused to free memory. Tap Reload Demo to start it again."
                                    }
                                )
                            }
                            return true
                        }
                    }
                    tag = PreviewTag(html, reloadKey)
                    visibility = if (isVisible) View.VISIBLE else View.INVISIBLE
                    loadDataWithBaseURL("about:blank", html, "text/html", "UTF-8", null)
                }
            } catch (e: Throwable) {
                Log.e("LivePreviewSheet", "Failed to initialize WebView", e)
                Handler(Looper.getMainLooper()).post {
                    onRendererGone("Unable to start the preview engine on this device. You can still inspect or copy the Source Code.")
                }
                View(context).apply { setBackgroundColor(AndroidColor.parseColor("#080D1B")) }
            }
        },
        update = { view ->
            val webView = view as? WebView ?: return@AndroidView
            val currentTag = webView.tag as? PreviewTag
            if (currentTag?.destroyed == true) return@AndroidView

            val targetVisibility = if (isVisible) View.VISIBLE else View.INVISIBLE
            if (webView.visibility != targetVisibility) {
                webView.visibility = targetVisibility
                if (isVisible) webView.onResume() else webView.onPause()
            }

            val desiredTag = PreviewTag(html, reloadKey)
            if (currentTag?.html != desiredTag.html || currentTag.reloadKey != desiredTag.reloadKey) {
                webView.tag = desiredTag
                webView.loadDataWithBaseURL("about:blank", html, "text/html", "UTF-8", null)
            }
        },
        onRelease = { view ->
            (view as? WebView)?.let { safeDestroyWebView(it) }
        },
        modifier = modifier
    )
}
