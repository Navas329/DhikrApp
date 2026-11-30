package com.navaf.dhikr.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate

/**
 * Everything the app remembers on the phone: salah tracker, tasbih counts and settings.
 * Salah status per prayer: 0 = not marked, 1 = prayed on time, 2 = in jama'ah, 3 = prayed late (qada).
 */
class Store(context: Context) {
    private val p = context.getSharedPreferences("dhikr_store", Context.MODE_PRIVATE)

    /** Bumped on every change so Compose screens refresh. */
    var version by mutableIntStateOf(0)
        private set

    private fun bump() { version++ }

    // ---------------- salah tracker ----------------

    fun salah(date: LocalDate = LocalDate.now()): IntArray {
        val s = p.getString("s_$date", "00000")!!.padEnd(5, '0')
        return IntArray(5) { s[it].digitToInt() }
    }

    fun setSalah(index: Int, status: Int, date: LocalDate = LocalDate.now()) {
        val arr = salah(date)
        arr[index] = status
        p.edit().putString("s_$date", arr.joinToString("")).apply()
        bump()
    }

    /** Cycles not marked → on time → jama'ah → late → not marked. */
    fun cycleSalah(index: Int, date: LocalDate = LocalDate.now()) {
        setSalah(index, (salah(date)[index] + 1) % 4, date)
    }

    private fun allPrayed(date: LocalDate) = salah(date).all { it != 0 }
    private fun allOnTime(date: LocalDate) = salah(date).all { it == 1 || it == 2 }

    /** Days in a row with all 5 prayers marked (today counts if complete, otherwise counts up to yesterday). */
    fun salahStreak(onTimeOnly: Boolean = false): Int {
        val ok: (LocalDate) -> Boolean = if (onTimeOnly) { d -> allOnTime(d) } else { d -> allPrayed(d) }
        var day = LocalDate.now()
        if (!ok(day)) day = day.minusDays(1)
        var n = 0
        while (ok(day) && n < 3650) { n++; day = day.minusDays(1) }
        return n
    }

    fun prayedCount(date: LocalDate = LocalDate.now()) = salah(date).count { it != 0 }

    // ---------------- tasbih / dhikr counts ----------------

    fun dhikrToday(date: LocalDate = LocalDate.now()) = p.getInt("t_$date", 0)
    fun lifetime(id: String) = p.getInt("tp_$id", 0)
    fun lifetimeTotal() = p.getInt("t_all", 0)

    fun addDhikr(id: String, n: Int = 1) {
        val today = LocalDate.now()
        p.edit()
            .putInt("t_$today", dhikrToday(today) + n)
            .putInt("tp_$id", lifetime(id) + n)
            .putInt("t_all", lifetimeTotal() + n)
            .apply()
        bump()
    }

    /** Days in a row with at least one dhikr counted. */
    fun dhikrStreak(): Int {
        var day = LocalDate.now()
        if (dhikrToday(day) == 0) day = day.minusDays(1)
        var n = 0
        while (dhikrToday(day) > 0 && n < 3650) { n++; day = day.minusDays(1) }
        return n
    }

    /** Last 7 days of dhikr counts, oldest first. */
    fun lastWeekDhikr(): List<Pair<LocalDate, Int>> =
        (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }.map { it to dhikrToday(it) }

    // ---------------- settings ----------------

    var remindersOn: Boolean
        get() = p.getBoolean("rem_on", true)
        set(v) { p.edit().putBoolean("rem_on", v).apply(); bump() }

    /** Daily reminder times as minutes after midnight. Default: 7:30, 16:30, 21:30. */
    var reminderTimes: List<Int>
        get() = p.getString("rem_times", "450,990,1290")!!.split(",").mapNotNull { it.trim().toIntOrNull() }
        set(v) { p.edit().putString("rem_times", v.joinToString(",")).apply(); bump() }

    var prayerAlertsOn: Boolean
        get() = p.getBoolean("prayer_on", true)
        set(v) { p.edit().putBoolean("prayer_on", v).apply(); bump() }

    var latitude: Double
        get() = p.getFloat("lat", 25.2854f).toDouble()
        set(v) { p.edit().putFloat("lat", v.toFloat()).apply(); bump() }

    var longitude: Double
        get() = p.getFloat("lng", 51.5310f).toDouble()
        set(v) { p.edit().putFloat("lng", v.toFloat()).apply(); bump() }

    var placeName: String
        get() = p.getString("place", "Doha, Qatar")!!
        set(v) { p.edit().putString("place", v).apply(); bump() }

    /** 0 = follow phone, 1 = light, 2 = dark */
    var themeMode: Int
        get() = p.getInt("theme", 0)
        set(v) { p.edit().putInt("theme", v).apply(); bump() }

    var arabicSize: Int
        get() = p.getInt("arabic", 26)
        set(v) { p.edit().putInt("arabic", v).apply(); bump() }

    var showMalayalam: Boolean
        get() = p.getBoolean("ml", true)
        set(v) { p.edit().putBoolean("ml", v).apply(); bump() }

    var showEnglishQuran: Boolean
        get() = p.getBoolean("enq", true)
        set(v) { p.edit().putBoolean("enq", v).apply(); bump() }

    var tasbihPreset: String
        get() = p.getString("tasbih_preset", Tasbih.PRESETS.first().id)!!
        set(v) { p.edit().putString("tasbih_preset", v).apply(); bump() }

    var tasbihCount: Int
        get() = p.getInt("tasbih_count", 0)
        set(v) { p.edit().putInt("tasbih_count", v).apply(); bump() }
}
