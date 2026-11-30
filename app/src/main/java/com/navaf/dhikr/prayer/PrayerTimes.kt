package com.navaf.dhikr.prayer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Prayer times calculated on the phone (works offline).
 * Method: Qatar Ministry of Awqaf — Fajr at 18°, Isha 90 minutes after Maghrib, Asr standard (shadow = 1).
 * Checked against the official Doha timetable (9 Nov 2026: 04:28 / 05:47 / 11:18 / 14:26 / 16:48 / 18:18).
 */
object PrayerTimes {

    val NAMES = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    val NAMES_AR = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    data class Day(
        val date: LocalDate,
        val fajr: LocalDateTime,
        val sunrise: LocalDateTime,
        val dhuhr: LocalDateTime,
        val asr: LocalDateTime,
        val maghrib: LocalDateTime,
        val isha: LocalDateTime,
    ) {
        /** The five prayers in order (without sunrise). */
        val five get() = listOf(fajr, dhuhr, asr, maghrib, isha)
    }

    private fun rad(d: Double) = d * Math.PI / 180.0
    private fun deg(r: Double) = r * 180.0 / Math.PI
    private fun fix(a: Double, b: Double): Double { val r = a - b * floor(a / b); return if (r < 0) r + b else r }

    private fun julian(y0: Int, m0: Int, d: Int): Double {
        var y = y0; var m = m0
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    /** returns (declination, equation of time in hours) */
    private fun sun(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = fix(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0, 24.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        val eqt = fix(q / 15.0 - ra + 12.0, 24.0) - 12.0
        return decl to eqt
    }

    fun calculate(date: LocalDate, lat: Double, lng: Double, zone: ZoneId = ZoneId.systemDefault()): Day {
        val tz = zone.rules.getOffset(date.atTime(12, 0).atZone(zone).toInstant()).totalSeconds / 3600.0
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - lng / (15.0 * 24.0)

        fun mid(t: Double): Pair<Double, Double> {
            val (decl, eqt) = sun(jd + t)
            return fix(12.0 - eqt, 24.0) to decl
        }

        fun angleTime(angle: Double, t: Double, before: Boolean): Double {
            val (noon, decl) = mid(t)
            val v = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) / (cos(rad(decl)) * cos(rad(lat)))
            val h = deg(acos(v.coerceIn(-1.0, 1.0))) / 15.0
            return if (before) noon - h else noon + h
        }

        fun asr(factor: Double, t: Double): Double {
            val (_, decl) = mid(t)
            val a = -deg(atan(1.0 / (factor + tan(rad(abs(lat - decl))))))
            return angleTime(a, t, false)
        }

        val adj = { x: Double -> x + tz - lng / 15.0 }
        val fajr = adj(angleTime(18.0, 5.0 / 24, true))
        val sunrise = adj(angleTime(0.833, 6.0 / 24, true))
        val dhuhr = adj(mid(12.0 / 24).first)
        val asrT = adj(asr(1.0, 13.0 / 24))
        val maghrib = adj(angleTime(0.833, 18.0 / 24, false))
        val isha = maghrib + 1.5

        fun at(hours: Double): LocalDateTime {
            val totalMin = Math.round(hours * 60).toInt()
            return date.atStartOfDay().plusMinutes(totalMin.toLong())
        }
        return Day(date, at(fajr), at(sunrise), at(dhuhr), at(asrT), at(maghrib), at(isha))
    }

    /** Index (0–4) and time of the next prayer from [now]. */
    fun next(now: LocalDateTime, lat: Double, lng: Double): Pair<Int, LocalDateTime> {
        val today = calculate(now.toLocalDate(), lat, lng)
        today.five.forEachIndexed { i, t -> if (t.isAfter(now)) return i to t }
        val tomorrow = calculate(now.toLocalDate().plusDays(1), lat, lng)
        return 0 to tomorrow.fajr
    }

    /** Index of the prayer whose time has started and is current (or -1 before Fajr). */
    fun currentIndex(now: LocalDateTime, day: Day): Int {
        var idx = -1
        day.five.forEachIndexed { i, t -> if (!t.isAfter(now)) idx = i }
        return idx
    }

    /** Qibla direction in degrees from true north. */
    fun qibla(lat: Double, lng: Double): Double {
        val kLat = rad(21.4225); val kLng = rad(39.8262)
        val phi = rad(lat); val dl = kLng - rad(lng)
        val b = deg(atan2(sin(dl), cos(phi) * tan(kLat) - sin(phi) * cos(dl)))
        return fix(b, 360.0)
    }

    fun fmt(t: LocalDateTime): String = t.toLocalTime().let { "%02d:%02d".format(it.hour, it.minute) }
    fun fmt12(t: LocalTime): String {
        val h = if (t.hour % 12 == 0) 12 else t.hour % 12
        return "%d:%02d %s".format(h, t.minute, if (t.hour < 12) "AM" else "PM")
    }
}
