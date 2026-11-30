package com.navaf.dhikr.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.navaf.dhikr.data.Hisn
import com.navaf.dhikr.data.MercyHadith
import com.navaf.dhikr.prayer.PrayerTimes
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

@Composable
fun HomeScreen(vm: AppViewModel, nav: NavController) {
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version
    val pal = LocalPalette.current
    val ctx = LocalContext.current

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000); now = LocalDateTime.now() }
    }
    val today = remember(now.toLocalDate(), store.latitude, store.longitude) {
        PrayerTimes.calculate(now.toLocalDate(), store.latitude, store.longitude)
    }
    val (nextIdx, nextAt) = remember(now, store.latitude, store.longitude) {
        PrayerTimes.next(now, store.latitude, store.longitude)
    }
    val left = Duration.between(now, nextAt)
    val current = PrayerTimes.currentIndex(now, today)
    val status = store.salah()

    // "of the day" picks — same all day, changes every day
    val seed = LocalDate.now().toEpochDay()
    val pool = remember { Hisn.reminderPool(ctx) }
    val (dayChapter, dayDua) = remember(seed) { pool[Random(seed).nextInt(pool.size)] }
    val mercy = remember(seed) { MercyHadith.LIST[Random(seed + 7).nextInt(MercyHadith.LIST.size)] }

    Column(Modifier.fillMaxSize().background(pal.bg).verticalScroll(rememberScrollState())) {
        // ---------- hero ----------
        Column(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(pal.header, EmeraldBright)))
                .statusBarsPadding()
                .padding(20.dp),
        ) {
            Text("السَّلَامُ عَلَيْكُمْ", fontFamily = ArabicFont, color = Gold, fontSize = 22.sp)
            Text("Dhikr & Salah", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Text(store.placeName, color = Color(0xFFD8E8E0), fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Text("Next: ${PrayerTimes.NAMES[nextIdx]}  ${PrayerTimes.NAMES_AR[nextIdx]}", color = Color.White, fontSize = 16.sp)
            Text(
                PrayerTimes.fmt12(nextAt.toLocalTime()),
                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 34.sp,
            )
            Text(
                "in ${left.toHours()}h ${left.toMinutes() % 60}m",
                color = Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            )
        }

        // ---------- streaks ----------
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox(Modifier.weight(1f), "🔥 ${store.salahStreak()}", "days all 5 prayers")
            StatBox(Modifier.weight(1f), "⭐ ${store.salahStreak(onTimeOnly = true)}", "days all on time")
            StatBox(Modifier.weight(1f), "📿 ${store.dhikrToday()}", "dhikr today")
        }

        // ---------- today's prayers + tracker ----------
        SectionTitle("Today's Salah — tap to mark")
        SoftCard {
            PrayerTimes.NAMES.forEachIndexed { i, name ->
                val t = today.five[i]
                val st = status[i]
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(if (i == current) pal.soft else Color.Transparent)
                        .clickable { store.cycleSalah(i) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, color = pal.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))
                    Text(PrayerTimes.NAMES_AR[i], fontFamily = ArabicFont, color = pal.muted, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text(PrayerTimes.fmt12(t.toLocalTime()), color = pal.text, modifier = Modifier.padding(end = 10.dp))
                    when (st) {
                        1 -> Pill("✓ On time", EmeraldBright)
                        2 -> Pill("✓ Jama'ah", Gold)
                        3 -> Pill("Late", Color(0xFFB85C38))
                        else -> Pill("—", pal.soft, pal.muted)
                    }
                }
            }
            Text(
                "Sunrise ${PrayerTimes.fmt12(today.sunrise.toLocalTime())}  ·  Tap again: on time → jama'ah → late → clear",
                color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp),
            )
        }

        // ---------- dhikr of the day ----------
        SectionTitle("📿 Dhikr of the day")
        SoftCard(onClick = { nav.navigate("chapter/${dayChapter.id}") }) {
            Text(dayChapter.title, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            ArabicText(dayDua.arabic.take(400), store.arabicSize - 2)
            Spacer(Modifier.height(6.dp))
            Text(dayDua.meaning.take(500), color = pal.text, fontSize = 13.sp, lineHeight = 19.sp)
            if (dayDua.count > 1) Text("Recite ×${dayDua.count}", color = Gold, fontSize = 12.sp)
            Text("📚 " + dayDua.ref.take(160), color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
        }

        // ---------- mercy ----------
        SectionTitle("💚 Allah's Mercy")
        SoftCard(onClick = { nav.navigate("section/mercy") }) {
            Text("“${mercy.text}”", color = pal.text, fontSize = 14.sp, lineHeight = 21.sp)
            Text("— ${mercy.ref}", color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }

        // ---------- shortcuts ----------
        SectionTitle("Quick open")
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Shortcut(Modifier.weight(1f), "📿", "After Salah") { nav.navigate("section/after") }
            Shortcut(Modifier.weight(1f), "🌅", "Morning & Evening") { nav.navigate("section/morning") }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Shortcut(Modifier.weight(1f), "⚖️", "Virtues of Dhikr") { nav.navigate("section/virtues") }
            Shortcut(Modifier.weight(1f), "📖", "Quran Duas") { nav.navigate("section/quran") }
        }

        // ---------- week ----------
        SectionTitle("Your dhikr this week")
        SoftCard {
            val week = store.lastWeekDhikr()
            val max = (week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(110.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceEvenly) {
                week.forEach { (d, n) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (n > 0) "$n" else "", color = pal.muted, fontSize = 10.sp)
                        Box(
                            Modifier.width(22.dp).height((8 + 70f * n / max).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (d == LocalDate.now()) Gold else pal.accent.copy(alpha = 0.7f)),
                        )
                        Text(d.dayOfWeek.name.take(2), color = pal.muted, fontSize = 10.sp)
                    }
                }
            }
            Text(
                "🔥 ${store.dhikrStreak()} day dhikr streak  ·  ${store.lifetimeTotal()} in total",
                color = pal.text, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StatBox(modifier: Modifier, big: String, small: String) {
    val pal = LocalPalette.current
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(pal.card).padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(big, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(small, color = pal.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Shortcut(modifier: Modifier, emoji: String, label: String, onClick: () -> Unit) {
    val pal = LocalPalette.current
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(pal.card).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(pal.soft), contentAlignment = Alignment.Center) { Text(emoji) }
        Spacer(Modifier.width(8.dp))
        Text(label, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}
