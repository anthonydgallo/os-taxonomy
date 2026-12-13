package org.skillatlas

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

@Composable
fun Search(query: String, subject: String, age: String, subjects: List<String>,
           change: (String, String, String) -> Unit) {
    OutlinedTextField(query, { change(it, subject, age) }, gap.fillMaxWidth(), singleLine = true,
        shape = RoundedCornerShape(18.dp), placeholder = { Text("Topic or standard code") },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton({ change("", subject, age) }) {
                Icon(Icons.Default.Clear, "Clear search")
            }
        })
    Row(gap.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Filter(subject, "All subjects", subjects) { change(query, it, age) }
        Filter(age, "All ages", (3..15).map { it.toString() }) { change(query, subject, it) }
    }
}

@Composable
private fun Filter(value: String, label: String, options: List<String>, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(value.isNotEmpty(), { expanded = true },
            { Text(if (value.isEmpty()) label else if (value.toIntOrNull() != null) "Age $value" else value) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) })
        DropdownMenu(expanded, { expanded = false }) {
            (listOf("") + options).forEach { option ->
                DropdownMenuItem({ Text(option.ifEmpty { label }) }, {
                    expanded = false
                    select(option)
                })
            }
        }
    }
}

@Composable
fun Feature(item: Lesson, start: (Lesson) -> Unit) {
    val assets = LocalContext.current.assets
    val art = remember(item) {
        val image = assets.open(item.slug + ".png").use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })!!
        }
        Bitmap.createBitmap(image, image.width / 2, 0, image.width / 2, image.height).asImageBitmap()
    }
    Surface({ start(item) }, gap.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(22.dp), color = Color(0xff163f38)) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(16.dp)) {
                Text(item.name, color = Color(0xffb9ebc5), fontWeight = FontWeight.Bold)
                Text(item.question, Modifier.padding(vertical = 6.dp), fontSize = 19.sp, lineHeight = 23.sp,
                    fontWeight = FontWeight.Medium, color = Color.White)
                Text("Play activity  →", color = Color.White, fontSize = 14.sp)
            }
            Image(art, null, Modifier.fillMaxWidth(.36f).fillMaxHeight(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun Subhead(text: String) {
    Text(text, Modifier.padding(top = 18.dp, bottom = 8.dp), fontSize = 20.sp,
        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun Trail(detail: Detail, open: (String) -> Unit) {
    listOf("Learn first" to detail.before, "What this unlocks" to detail.after).forEach { (title, links) ->
        Subhead(title)
        if (links.isEmpty()) Text("No linked topics")
        links.forEach { link ->
            Column(Modifier.fillMaxWidth().clickable { open(link.id) }.padding(vertical = 12.dp)) {
                Text(link.title + "  →", fontWeight = FontWeight.SemiBold)
                Text(if (link.strength.equals("hard",true)) "Required" else "Helpful",
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                if (link.reason.isNotBlank()) Text(link.reason, style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider()
        }
    }
}

@Composable
fun TopicPage(detail: Detail, open: (String) -> Unit, start: (Lesson) -> Unit) {
    val topic = detail.topic
    var section by rememberSaveable { mutableIntStateOf(0) }
    val uri = LocalUriHandler.current
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
        Column(gap) {
            Text("${topic.domain}  ·  ${topic.ages}", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Heading(topic.name)
            Text(detail.description, Modifier.padding(vertical = 12.dp))
        }
        lessons.filter { topic.id in it.topics }.forEach { Feature(it, start) }
        Row(gap.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Overview","Skill trail","Teaching","Standards").forEachIndexed { i,name ->
                FilterChip(section == i, { section = i }, { Text(name) })
            }
        }
        Column(gap) {
            when (section) {
                0 -> {
                    if (detail.evidence.isNotBlank()) {
                        Subhead("What to look for")
                        Text(detail.evidence)
                    }
                    if (detail.prompt.isNotBlank()) {
                        Subhead("Try asking")
                        Text(detail.prompt)
                    }
                    if (detail.summary.isNotBlank()) {
                        Subhead("The bigger picture")
                        Text(detail.summary)
                    }
                }
                1 -> Trail(detail, open)
                2 -> {
                    Subhead("Teaching ideas")
                    Text(detail.guidance.replace("**", "").ifBlank { "This topic has no teaching guide yet." })
                }
                3 -> {
                    Subhead("Curriculum links")
                    if (detail.standards.isEmpty()) Text("No standards linked to this topic.")
                    detail.standards.forEach { item ->
                        Column(Modifier.fillMaxWidth().clickable {
                            runCatching { uri.openUri(item.url) }.onFailure {
                                android.widget.Toast.makeText(context, item.url, android.widget.Toast.LENGTH_LONG).show()
                            }
                        }.padding(vertical = 12.dp)) {
                            Text(item.code + " ↗", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(item.source)
                            Text(item.scope, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun Credits(back: () -> Unit) {
    val assets = LocalContext.current.assets
    val paragraphs = remember { assets.open("credits.txt").bufferedReader().use { it.readText() }.split("\n\n") }
    Column {
        Bar("Sources and licenses", back)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp)) {
            items(paragraphs) { Text(it, Modifier.padding(bottom = 12.dp)) }
        }
    }
}
