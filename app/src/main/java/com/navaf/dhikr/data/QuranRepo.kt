package com.navaf.dhikr.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Verse(
    val key: String,          // e.g. "2:201"
    val arabic: String,
    val malayalam: String,
    val english: String,
    val audioUrl: String?,
)

data class Passage(val ref: QuranRef, val verses: List<Verse>)

/**
 * Loads Quran verses (Arabic Uthmani + Malayalam (Abdul Hameed & Kunhi Mohammed) + English (Saheeh International)
 * + Alafasy audio) from api.alquran.cloud and keeps them on the phone after the first load.
 */
class QuranRepo(context: Context) {
    private val dir = File(context.filesDir, "quran_cache").apply { mkdirs() }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "DhikrApp/1.0 (Android)")
        try {
            if (c.responseCode !in 200..299) throw RuntimeException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun verse(surah: Int, ayah: Int): Verse {
        val f = File(dir, "v_${surah}_$ayah.json")
        val body = if (f.exists() && f.length() > 0) f.readText() else get(
            "https://api.alquran.cloud/v1/ayah/$surah:$ayah/editions/quran-uthmani,ml.abdulhameed,en.sahih,ar.alafasy"
        ).also { f.writeText(it) }
        val data = JSONObject(body).getJSONArray("data")
        var arabic = data.getJSONObject(0).getString("text")
        // alquran.cloud includes the Bismillah inside ayah 1 of most surahs — never relevant for these duas
        if (ayah == 1 && surah != 1 && arabic.startsWith("بِسْمِ")) {
            arabic = arabic.split(" ").drop(4).joinToString(" ")
        }
        return Verse(
            key = "$surah:$ayah",
            arabic = arabic,
            malayalam = data.getJSONObject(1).getString("text"),
            english = data.getJSONObject(2).getString("text"),
            audioUrl = data.getJSONObject(3).optString("audio").takeIf { it.isNotBlank() },
        )
    }

    suspend fun load(refs: List<QuranRef>): List<Passage> = withContext(Dispatchers.IO) {
        val gate = Semaphore(4)
        coroutineScope {
            refs.map { r ->
                async {
                    gate.withPermit {
                        Passage(r, (r.from..r.to).map { verse(r.surah, it) })
                    }
                }
            }.awaitAll()
        }
    }
}
