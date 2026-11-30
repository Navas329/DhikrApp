package com.navaf.dhikr.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.navaf.dhikr.notify.Reminders
import java.time.LocalTime

private data class City(val name: String, val lat: Double, val lng: Double)

private val CITIES = listOf(
    City("Doha, Qatar", 25.2854, 51.5310),
    City("Al Wakrah, Qatar", 25.1715, 51.6034),
    City("Al Khor, Qatar", 25.6839, 51.5058),
    City("Dukhan, Qatar", 25.4285, 50.7840),
    City("Makkah", 21.4225, 39.8262),
    City("Kozhikode, Kerala", 11.2588, 75.7804),
    City("Malappuram, Kerala", 11.0510, 76.0711),
    City("Kochi, Kerala", 9.9312, 76.2673),
)

@SuppressLint("MissingPermission")
private fun lastLocation(ctx: Context): Pair<Double, Double>? {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val best = lm.getProviders(true).mapNotNull { p ->
        try { lm.getLastKnownLocation(p) } catch (_: SecurityException) { null }
    }.maxByOrNull { it.time }
    return best?.let { it.latitude to it.longitude }
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    var locMsg by remember { mutableStateOf<String?>(null) }

    fun useGps() {
        val loc = lastLocation(ctx)
        if (loc == null) {
            locMsg = "Couldn't get your location yet. Turn on Location, open Google Maps once, then try again."
        } else {
            store.latitude = loc.first
            store.longitude = loc.second
            store.placeName = "My location (%.3f, %.3f)".format(loc.first, loc.second)
            locMsg = "Location updated ✓"
            vm.reschedule()
        }
    }

    val locPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) {
            useGps()
        } else {
            locMsg = "Location permission denied — choose a city instead."
        }
    }

    Column(Modifier.fillMaxSize().background(pal.bg).verticalScroll(rememberScrollState())) {
        Header("Settings")

        // ---------- reminders ----------
        SectionTitle("🔔 Daily reminders")
        SoftCard {
            SettingRow("Dhikr, dua & mercy pop-ups", store.remindersOn) { store.remindersOn = it; vm.reschedule() }
            Text("A different dhikr, dua or reminder of Allah's mercy each time.", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            val times = store.reminderTimes
            times.forEachIndexed { i, m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        TimePickerDialog(ctx, { _, h, min ->
                            store.reminderTimes = times.toMutableList().also { it[i] = h * 60 + min }.sorted()
                            vm.reschedule()
                        }, m / 60, m % 60, false).show()
                    }) {
                        Text("⏰ " + com.navaf.dhikr.prayer.PrayerTimes.fmt12(LocalTime.of(m / 60, m % 60)))
                    }
                    if (times.size > 1) {
                        IconButton(onClick = {
                            store.reminderTimes = times.filterIndexed { j, _ -> j != i }
                            vm.reschedule()
                        }) { Icon(Icons.Default.Close, "Remove", tint = pal.muted) }
                    }
                }
            }
            if (times.size < 5) {
                AssistChip(
                    onClick = {
                        TimePickerDialog(ctx, { _, h, min ->
                            store.reminderTimes = (times + (h * 60 + min)).sorted()
                            vm.reschedule()
                        }, 12, 0, false).show()
                    },
                    label = { Text("+ Add a reminder time") },
                )
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { Reminders.createChannels(ctx); Reminders.showReminder(ctx) }) {
                Text("Show a test reminder now")
            }
        }

        // ---------- prayer ----------
        SectionTitle("🕌 Prayer times")
        SoftCard {
            SettingRow("Notify me at each prayer time", store.prayerAlertsOn) { store.prayerAlertsOn = it; vm.reschedule() }
            Text("Method: Qatar Ministry of Awqaf (Fajr 18°, Isha 90 min after Maghrib).", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Text("Location: ${store.placeName}", color = pal.text, fontWeight = FontWeight.SemiBold)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CITIES.forEach { c ->
                    FilterChip(
                        selected = store.placeName == c.name,
                        onClick = {
                            store.latitude = c.lat; store.longitude = c.lng; store.placeName = c.name
                            vm.reschedule()
                        },
                        label = { Text(c.name, fontSize = 12.sp) },
                    )
                }
            }
            Button(onClick = {
                if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) useGps()
                else locPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }) { Text("📍 Use my location") }
            locMsg?.let { Text(it, color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
        }

        // ---------- reading ----------
        SectionTitle("📖 Reading")
        SoftCard {
            SettingRow("Malayalam meaning (Quran)", store.showMalayalam) { store.showMalayalam = it }
            SettingRow("English meaning (Quran)", store.showEnglishQuran) { store.showEnglishQuran = it }
            Text("Arabic size: ${store.arabicSize}", color = pal.text, fontSize = 13.sp)
            Slider(value = store.arabicSize.toFloat(), onValueChange = { store.arabicSize = it.toInt() }, valueRange = 18f..40f)
        }

        // ---------- theme ----------
        SectionTitle("🌙 Appearance")
        SoftCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Phone setting", "Light", "Dark").forEachIndexed { i, label ->
                    FilterChip(selected = store.themeMode == i, onClick = { store.themeMode = i }, label = { Text(label) })
                }
            }
        }

        SoftCard {
            Text("If reminders don't arrive", color = pal.text, fontWeight = FontWeight.SemiBold)
            Text(
                "Samsung phones may stop apps in the background. Go to Settings → Apps → Dhikr & Salah → Battery → choose “Unrestricted”.",
                color = pal.muted, fontSize = 12.sp,
            )
        }
        Text(
            "Sources: Hisn al-Muslim (sunnah.com English) · Quran text, Malayalam & English via alquran.cloud · " +
                "Hadith references as given · Font: Amiri Quran (OFL).",
            color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val pal = LocalPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = pal.text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
