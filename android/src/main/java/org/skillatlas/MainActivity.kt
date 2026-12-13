package org.skillatlas

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val green = Color(0xff145a49)
private val paper = Color(0xfff7f7f0)
private val ink = Color(0xff182f2a)
private val tint = Color(0xffd9efdf)
val gap = Modifier.padding(horizontal = 18.dp)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(lightColorScheme(primary = green, background = paper, surface = paper,
                onSurface = ink, secondaryContainer = tint, surfaceContainer = Color.White)) {
                Surface(Modifier.fillMaxSize()) {
                    val app = application
                    val catalogue by produceState<Catalogue?>(null) {
                        value = withContext(Dispatchers.IO) { Catalogue(app) }
                    }
                    catalogue?.let { Atlas(app, it) } ?: Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
fun Heading(text: String) {
    Text(text, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp,
        lineHeight = 35.sp, color = ink)
}

@Composable
fun Bar(title: String, back: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (back != null) IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        else Spacer(Modifier.width(12.dp))
        Text(title, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        actions()
    }
}

@Composable
private fun Atlas(app: Application, db: Catalogue) {
    val prefs = remember { app.getSharedPreferences("library", 0) }
    var saved by remember { mutableStateOf(prefs.getStringSet("saved", emptySet()).orEmpty().toSet()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var history by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var lesson by rememberSaveable { mutableStateOf("") }
    var credits by rememberSaveable { mutableStateOf(false) }
    var trail by rememberSaveable { mutableStateOf(false) }
    val states = rememberSaveableStateHolder()
    val list = key(query, subject, age) { rememberLazyListState() }
    val activities = rememberLazyListState()
    val bookmarks = rememberLazyListState()
    val results by produceState(emptyList<Topic>(), query, subject, age, tab, saved) {
        value = withContext(Dispatchers.IO) {
            if (tab == 2) db.find("", "", "").filter { it.id in saved }
            else db.find(query, subject, age)
        }
    }
    val selected = history.lastOrNull()
    fun open(id: String) {
        if (selected != id) history = ArrayList(history + id)
    }
    fun back() {
        when {
            credits -> credits = false
            lesson.isNotEmpty() -> lesson = ""
            history.isNotEmpty() -> {
                states.removeState("detail-${history.size}")
                history = ArrayList(history.dropLast(1))
                if (history.isEmpty()) trail = false
            }
            else -> tab = 0
        }
    }
    BackHandler(credits || selected != null || lesson.isNotEmpty() || tab != 0) { back() }
    val posture = currentWindowAdaptiveInfo().windowPosture
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        val width = maxWidth
        val hinge = posture.hingeList.firstOrNull { it.isSeparating || it.isOccluding }
        val left = with(density) { hinge?.bounds?.left?.toDp() ?: (maxWidth * .42f) }
        val right = with(density) { hinge?.bounds?.right?.toDp() ?: left }
        val scale = density.fontScale.coerceAtLeast(1f)
        val wide = left >= 290.dp * scale && maxWidth - right >= 330.dp * scale && maxHeight >= 340.dp
        if (credits) {
            Credits(::back)
        } else if (lesson.isNotEmpty()) {
            Player(lessons.first { it.slug == lesson }, db, ::back, wide, hinge)
        } else {
            val active = selected ?: if (wide && tab != 1) results.firstOrNull()?.id else null
            val detail = remember(active) { active?.let(db::detail) }
            Column {
                Row(Modifier.weight(1f)) {
                    if (tab == 1) {
                        Column {
                            Bar("Activities")
                            LazyColumn(state = activities, contentPadding = PaddingValues(bottom = 18.dp),
                                modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp)) {
                                items(lessons) { item -> Feature(item) { lesson = it.slug } }
                            }
                        }
                    } else if (wide || selected == null) {
                        Column(Modifier.width(if (wide) left else width)) {
                            Bar(listOf("Skill Atlas", "Activities", "Saved")[tab]) {
                                IconButton({ credits = true }) { Icon(Icons.Default.Info, "Sources and licenses") }
                            }
                            if (wide && detail != null && selected != null) {
                                Row(gap, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(!trail, { trail = false }, { Text("Browse") })
                                    FilterChip(trail, { trail = true }, { Text("Skill trail") })
                                }
                            }
                            if (wide && trail && selected != null && detail != null) {
                                Column(gap.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                                    Trail(detail, ::open)
                                }
                            } else {
                                if (tab == 0) {
                                    Search(query, subject, age, db.subjects) { q, s, a ->
                                        query = q
                                        subject = s
                                        age = a
                                    }
                                }
                                val scroll = if (tab == 2) bookmarks else list
                                LazyColumn(state = scroll, contentPadding = PaddingValues(bottom = 18.dp)) {
                                    if (tab == 0 && query.isBlank() && age.isEmpty() && subject.isEmpty()) {
                                        item { Feature(lessons[0]) { lesson = it.slug } }
                                    }
                                    item {
                                        Text(if (results.isEmpty()) {
                                            if (tab == 2) "Tap the heart on a topic to save it." else "No matches. Try clearing a filter."
                                        } else "${results.size} topics", gap.padding(vertical = 12.dp), color = green,
                                            fontWeight = FontWeight.SemiBold)
                                    }
                                    items(results, key = { it.id }) { item ->
                                        Column(Modifier.fillMaxWidth().background(if (wide && item.id == active) tint else Color.Transparent)
                                            .clickable { open(item.id) }.padding(horizontal = 18.dp, vertical = 14.dp)) {
                                            Text(item.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                            Text("${item.subject}  ·  ${item.ages}", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        HorizontalDivider(gap, color = ink.copy(.1f))
                                    }
                                }
                            }
                        }
                    }
                    if (wide && tab != 1) Spacer(Modifier.width((right-left).coerceAtLeast(1.dp)))
                    if (detail != null) {
                        Column(Modifier.fillMaxSize().background(Color.White)) {
                            val topic = detail.topic
                            Bar(topic.subject, if (selected == null) null else ::back) {
                                val marked = topic.id in saved
                                IconButton({
                                    saved = if (marked) saved - topic.id else saved + topic.id
                                    prefs.edit().putStringSet("saved", saved).apply()
                                }) {
                                    Icon(if (marked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        if (marked) "Remove from saved" else "Save topic", tint = green)
                                }
                            }
                            states.SaveableStateProvider("detail-${history.size}") {
                                key(topic.id) {
                                    TopicPage(detail, ::open) { lesson = it.slug }
                                }
                            }
                        }
                    } else if (wide && tab != 1) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Choose a topic") }
                    }
                }
                if (wide || selected == null) {
                    NavigationBar(containerColor = Color.White, windowInsets = WindowInsets(0)) {
                        listOf("Explore", "Activities", "Saved").forEachIndexed { index, label ->
                            NavigationBarItem(tab == index, {
                                history.indices.forEach { states.removeState("detail-${it+1}") }
                                history = arrayListOf()
                                trail = false
                                tab = index
                            }, { Icon(listOf(Icons.Default.Search,Icons.Default.PlayArrow,Icons.Default.Favorite)[index],null) },
                                label = { Text(label) })
                        }
                    }
                }
            }
        }
    }
}
