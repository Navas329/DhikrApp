package com.navaf.dhikr.ui

import android.app.Application
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.navaf.dhikr.data.Chapter
import com.navaf.dhikr.data.Hisn
import com.navaf.dhikr.data.Passage
import com.navaf.dhikr.data.QuranRef
import com.navaf.dhikr.data.QuranRepo
import com.navaf.dhikr.data.Store
import com.navaf.dhikr.notify.Reminders

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val store = Store(app)
    val quran = QuranRepo(app)
    val chapters: List<Chapter> by lazy { Hisn.chapters(app) }

    private val passageCache = HashMap<String, List<Passage>>()

    suspend fun passages(key: String, refs: List<QuranRef>): List<Passage> {
        passageCache[key]?.let { return it }
        return quran.load(refs).also { passageCache[key] = it }
    }

    fun reschedule() = Reminders.scheduleAll(getApplication())

    // ---------------- simple audio player for Quran verses ----------------
    var playingUrl by mutableStateOf<String?>(null)
        private set
    private var player: MediaPlayer? = null
    private var queue: List<String> = emptyList()

    /** Plays one or more verse recordings in a row; calling again with the same first URL stops. */
    fun play(urls: List<String>) {
        if (urls.isEmpty()) return
        if (playingUrl != null && urls.contains(playingUrl)) { stop(); return }
        stop()
        queue = urls
        playAt(0)
    }

    private fun playAt(i: Int) {
        val url = queue.getOrNull(i) ?: run { stop(); return }
        player?.release()
        playingUrl = url
        player = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            setOnPreparedListener { it.start() }
            setOnCompletionListener { playAt(i + 1) }
            setOnErrorListener { _, _, _ -> this@AppViewModel.stop(); true }
            try {
                setDataSource(url)
                prepareAsync()
            } catch (e: Exception) {
                this@AppViewModel.stop()
            }
        }
    }

    fun stop() {
        try { player?.stop() } catch (_: Exception) {}
        player?.release()
        player = null
        playingUrl = null
        queue = emptyList()
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}
