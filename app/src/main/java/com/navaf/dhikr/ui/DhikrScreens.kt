package com.navaf.dhikr.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.navaf.dhikr.data.MercyHadith
import com.navaf.dhikr.data.Passage
import com.navaf.dhikr.data.QuranLists
import com.navaf.dhikr.data.Sections

/** The Dhikr tab: list of sections. */
@Composable
fun DhikrHomeScreen(vm: AppViewModel, nav: NavController) {
    val pal = LocalPalette.current
    LazyColumn(Modifier.fillMaxSize().background(pal.bg)) {
        item { Header("Dhikr & Duas", "Authentic — from the Quran and Hisnul Muslim") }
        items(Sections.LIST) { s ->
            SoftCard(onClick = { nav.navigate("section/${s.key}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(pal.soft), contentAlignment = Alignment.Center) {
                        Text(s.emoji, fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(s.subtitle, color = pal.muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun SectionScreen(vm: AppViewModel, nav: NavController, key: String) {
    val section = Sections.byKey(key) ?: Sections.SALAH
    when (key) {
        "quran" -> QuranSection(vm, nav, key, section.title, section.subtitle)
        "mercy" -> QuranSection(vm, nav, key, section.title, section.subtitle)
        "all" -> AllChapters(vm, nav)
        else -> {
            if (section.chapterIds.size == 1) ChapterScreen(vm, nav, section.chapterIds.first())
            else ChapterList(vm, nav, section.title, section.subtitle, section.chapterIds)
        }
    }
}

@Composable
private fun ChapterList(vm: AppViewModel, nav: NavController, title: String, subtitle: String, ids: List<Int>) {
    val pal = LocalPalette.current
    val chapters = vm.chapters.filter { it.id in ids }.sortedBy { ids.indexOf(it.id) }
    LazyColumn(Modifier.fillMaxSize().background(pal.bg)) {
        item { Header(title, subtitle, onBack = { nav.popBackStack() }) }
        items(chapters) { ch ->
            SoftCard(onClick = { nav.navigate("chapter/${ch.id}") }) {
                Text(ch.title, color = pal.text, fontWeight = FontWeight.SemiBold)
                Text("${ch.items.size} dua${if (ch.items.size > 1) "s" else ""}", color = pal.muted, fontSize = 12.sp)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AllChapters(vm: AppViewModel, nav: NavController) {
    val pal = LocalPalette.current
    var q by remember { mutableStateOf("") }
    val list = vm.chapters.filter { q.isBlank() || it.title.contains(q.trim(), ignoreCase = true) }
    LazyColumn(Modifier.fillMaxSize().background(pal.bg)) {
        item { Header("Hisnul Muslim", "Fortress of the Muslim — 132 chapters", onBack = { nav.popBackStack() }) }
        item {
            OutlinedTextField(
                value = q, onValueChange = { q = it }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search: travel, rain, anxiety, eating…") },
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
        }
        items(list) { ch ->
            SoftCard(onClick = { nav.navigate("chapter/${ch.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${ch.id}", color = pal.accent, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ch.title, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("${ch.items.size} dua${if (ch.items.size > 1) "s" else ""}", color = pal.muted, fontSize = 11.sp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun ChapterScreen(vm: AppViewModel, nav: NavController, id: Int) {
    val pal = LocalPalette.current
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version
    val ch = vm.chapters.firstOrNull { it.id == id }
    LazyColumn(Modifier.fillMaxSize().background(pal.bg)) {
        item { Header(ch?.title ?: "Dua", "Hisnul Muslim · chapter $id", onBack = { nav.popBackStack() }) }
        if (ch == null) item { Text("Not found", color = pal.muted, modifier = Modifier.padding(20.dp)) }
        else items(ch.items, key = { "${it.n}-${it.arabic.hashCode()}" }) { d ->
            DuaCard(d, store.arabicSize) { store.addDhikr("hisn_${d.n}") }
        }
        item {
            Text(
                "Source: Hisn al-Muslim by Sa'id al-Qahtani (English text as published on sunnah.com).",
                color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(16.dp),
            )
        }
    }
}

/** Duas from the Quran / Allah's Mercy: verses with Malayalam & English meaning and recitation. */
@Composable
private fun QuranSection(vm: AppViewModel, nav: NavController, key: String, title: String, subtitle: String) {
    val pal = LocalPalette.current
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version
    val refs = if (key == "mercy") QuranLists.MERCY else QuranLists.DUAS
    var data by remember { mutableStateOf<List<Passage>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(key, retry) {
        error = null
        try {
            data = vm.passages(key, refs)
        } catch (e: Exception) {
            error = "Couldn't load the verses. Connect to the internet once — after that they work offline."
        }
    }

    LazyColumn(Modifier.fillMaxSize().background(pal.bg)) {
        item { Header(title, subtitle, onBack = { vm.stop(); nav.popBackStack() }) }

        if (key == "mercy") {
            item { SectionTitle("From the Prophet ﷺ") }
            items(MercyHadith.LIST) { h ->
                SoftCard {
                    Text("“${h.text}”", color = pal.text, fontSize = 15.sp, lineHeight = 24.sp)
                    if (h.en.isNotBlank()) {
                        Text(h.en, color = pal.muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                    Text("— ${h.ref}", color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            item { SectionTitle("From the Quran") }
        }

        val d = data
        when {
            error != null -> item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = pal.muted)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { retry++ }) { Text("Retry") }
                }
            }
            d == null -> item {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = pal.accent)
                    Text("Loading verses…", color = pal.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
            else -> items(d, key = { it.ref.label }) { p ->
                val urls = p.verses.mapNotNull { it.audioUrl }
                val playing = vm.playingUrl != null && urls.contains(vm.playingUrl)
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.ref.title, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Quran ${p.ref.label}", color = Gold, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { vm.play(urls) }) {
                            Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, null, Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    p.verses.forEach { verse ->
                        ArabicText(verse.arabic + "  ﴿${verse.key.substringAfter(":")}﴾", store.arabicSize)
                    }
                    if (store.showMalayalam) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = pal.soft)
                        p.verses.forEach { Text(it.malayalam, color = pal.text, fontSize = 15.sp, lineHeight = 23.sp) }
                    }
                    if (store.showEnglishQuran) {
                        Spacer(Modifier.height(6.dp))
                        p.verses.forEach { Text(it.english, color = pal.muted, fontSize = 13.sp, lineHeight = 19.sp) }
                    }
                    Spacer(Modifier.height(8.dp))
                    var said by remember(p.ref.label) { mutableIntStateOf(0) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { said++; store.addDhikr("quran_${p.ref.label}") }) {
                            Text(if (said == 0) "Tap when recited" else "Recited ✓ ($said)", color = pal.accent)
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Arabic: Uthmani script · Malayalam: Cheriyamundam Abdul Hameed & Kunhi Mohammed Parappoor · " +
                    "English: Saheeh International · Audio: Mishary Alafasy (via alquran.cloud)",
                color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(16.dp),
            )
        }
    }
}
