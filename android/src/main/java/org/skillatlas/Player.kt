package org.skillatlas

import android.webkit.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.HingeInfo
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun Player(lesson: Lesson, db: Catalogue, back: () -> Unit, wide: Boolean, hinge: HingeInfo?) {
    val detail = remember(lesson) { db.detail(lesson.topics.first()) }
    var full by rememberSaveable { mutableStateOf(false) }
    var browser by remember { mutableStateOf<WebView?>(null) }
    val density = LocalDensity.current
    val topInset = WindowInsets.safeDrawing.getTop(density)
    Column {
        Bar(lesson.name, back) {
            if (wide && hinge == null) TextButton({ full = !full }) { Text(if (full) "Show guide" else "Expand") }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val horizontal = hinge != null && !hinge.isVertical
            val split = with(density) { ((hinge?.bounds?.top ?: 0f) - topInset).toDp() } - 56.dp
            val tabletop = horizontal && split >= 205.dp && maxHeight - split >= 140.dp
            val side = wide && (!full || hinge != null)
            val sceneWidth = with(density) { hinge?.bounds?.left?.toDp() ?: (maxWidth * .61f) }
            val guideX = with(density) { hinge?.bounds?.right?.toDp() ?: sceneWidth }
            val guideY = with(density) { ((hinge?.bounds?.bottom ?: 0f) - topInset).toDp() } - 56.dp
            val size = when {
                tabletop -> Modifier.fillMaxWidth().height(split)
                side -> Modifier.width(sceneWidth).fillMaxHeight()
                else -> Modifier.fillMaxSize()
            }
            AndroidView(modifier = size, factory = { context ->
                val loader = WebViewAssetLoader.Builder()
                    .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context)).build()
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                            loader.shouldInterceptRequest(request.url)
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                    }
                    loadUrl("https://appassets.androidplatform.net/assets/${lesson.slug}.html")
                    browser = this
                }
            }, onRelease = { it.destroy() })
            if (side || tabletop) {
                val padding = if (tabletop) Modifier.padding(top = guideY) else Modifier.padding(start = guideX)
                Column(padding.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (tabletop) browser?.let { TabletopControls(it) }
                    Heading(detail.topic.name)
                    Text(detail.description)
                    if (detail.evidence.isNotBlank()) {
                        Text("Look for", style = MaterialTheme.typography.titleMedium)
                        Text(detail.evidence)
                    }
                    if (detail.prompt.isNotBlank()) Text(detail.prompt)
                    OutlinedButton({ browser?.evaluateJavascript("window.restarting=true;localStorage.removeItem('lesson-v1:'+location.pathname); location.reload()", null) }) {
                        Text("Restart activity")
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletopControls(browser: WebView) {
    var actions by remember { mutableStateOf(emptyList<Pair<String,String>>()) }
    LaunchedEffect(browser) {
        while (true) {
            browser.evaluateJavascript("window.tabletopActions?.() || []") { json ->
                if (json.startsWith("[")) {
                    val buttons = JSONArray(json)
                    actions = List(buttons.length()) { index ->
                        val button = buttons.getJSONArray(index)
                        button.getString(0) to button.getString(1)
                    }
                }
            }
            delay(350)
        }
    }
    if (actions.isNotEmpty()) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            actions.forEach { (id, title) ->
                Button({ browser.evaluateJavascript("document.getElementById(${JSONObject.quote(id)})?.click()", null) }) {
                    Text(title)
                }
            }
        }
    }
}
