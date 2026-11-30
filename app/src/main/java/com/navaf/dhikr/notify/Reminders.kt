package com.navaf.dhikr.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.navaf.dhikr.MainActivity
import com.navaf.dhikr.R
import com.navaf.dhikr.data.Hisn
import com.navaf.dhikr.data.MercyHadith
import com.navaf.dhikr.data.QuranLists
import com.navaf.dhikr.data.Store
import com.navaf.dhikr.prayer.PrayerTimes
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

object Reminders {
    const val CH_REMIND = "dhikr_reminders"
    const val CH_PRAYER = "prayer_times"
    const val EXTRA_OPEN = "open"
    private const val PRAYER_REQ = 9000

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_REMIND, "Daily dhikr reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Dhikr, duas and Allah's mercy — 2–3 times a day"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_PRAYER, "Prayer times", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "A notification when each prayer time begins"
            }
        )
    }

    private fun alarmManager(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

    private fun setAlarm(ctx: Context, at: LocalDateTime, pi: PendingIntent) {
        val am = alarmManager(ctx)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exactAllowed) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    private fun reminderPi(ctx: Context, slot: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 1000 + slot,
            Intent(ctx, ReminderReceiver::class.java).putExtra("slot", slot),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun prayerPi(ctx: Context, index: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, PRAYER_REQ,
            Intent(ctx, PrayerReceiver::class.java).putExtra("prayer", index),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** (Re)schedules all reminders and the next prayer alert according to the current settings. */
    fun scheduleAll(ctx: Context) {
        val store = Store(ctx)
        val am = alarmManager(ctx)
        // daily reminders — up to 5 slots
        for (slot in 0 until 5) am.cancel(reminderPi(ctx, slot))
        if (store.remindersOn) {
            store.reminderTimes.take(5).forEachIndexed { slot, minutes -> scheduleReminder(ctx, slot, minutes) }
        }
        // prayer alerts
        am.cancel(prayerPi(ctx, 0))
        if (store.prayerAlertsOn) scheduleNextPrayer(ctx)
    }

    fun scheduleReminder(ctx: Context, slot: Int, minutes: Int) {
        val now = LocalDateTime.now()
        var at = LocalDate.now().atStartOfDay().plusMinutes(minutes.toLong())
        if (!at.isAfter(now.plusSeconds(30))) at = at.plusDays(1)
        setAlarm(ctx, at, reminderPi(ctx, slot))
    }

    fun scheduleNextPrayer(ctx: Context) {
        val store = Store(ctx)
        val (idx, at) = PrayerTimes.next(LocalDateTime.now().plusSeconds(30), store.latitude, store.longitude)
        setAlarm(ctx, at, prayerPi(ctx, idx))
    }

    private fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun openAppPi(ctx: Context, open: String, req: Int): PendingIntent =
        PendingIntent.getActivity(
            ctx, req,
            Intent(ctx, MainActivity::class.java)
                .putExtra(EXTRA_OPEN, open)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Shows one rotating reminder: a dhikr with its virtue, or Allah's mercy. */
    fun showReminder(ctx: Context, random: Random = Random.Default) {
        if (!canNotify(ctx)) return
        val pick = random.nextInt(10)
        val (title, text, open) = when {
            pick < 6 -> {
                val (ch, d) = Hisn.reminderPool(ctx).random(random)
                val times = if (d.count > 1) " (×${d.count})" else ""
                Triple("📿 ${ch.title}$times", d.arabic + "\n\n" + d.meaning.take(600), "chapter/${ch.id}")
            }
            pick < 8 -> {
                val h = MercyHadith.LIST.random(random)
                Triple("💚 Allah's Mercy", h.text + "\n— " + h.ref, "section/mercy")
            }
            else -> {
                val r = QuranLists.MERCY.random(random)
                Triple("💚 Allah's Mercy — Quran ${r.label}", r.title + "\nTap to read the verse with Malayalam meaning.", "section/mercy")
            }
        }
        val n = NotificationCompat.Builder(ctx, CH_REMIND)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text.lineSequence().firstOrNull { it.isNotBlank() } ?: text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppPi(ctx, open, 2000 + random.nextInt(1000)))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(3000 + random.nextInt(1000), n)
        } catch (_: SecurityException) { }
    }

    fun showPrayer(ctx: Context, index: Int) {
        if (!canNotify(ctx)) return
        val name = PrayerTimes.NAMES.getOrElse(index) { "Salah" }
        val ar = PrayerTimes.NAMES_AR.getOrElse(index) { "" }
        val n = NotificationCompat.Builder(ctx, CH_PRAYER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("🕌 It's time for $name  $ar")
            .setContentText("Hayya 'alas-salah — come to prayer. Tap to mark it in your tracker.")
            .setContentIntent(openAppPi(ctx, "home", 4000 + index))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(5000 + index, n)
        } catch (_: SecurityException) { }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.createChannels(context)
        Reminders.showReminder(context)
        val slot = intent.getIntExtra("slot", 0)
        val store = Store(context)
        val minutes = store.reminderTimes.getOrNull(slot)
        if (store.remindersOn && minutes != null) Reminders.scheduleReminder(context, slot, minutes)
    }
}

class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.createChannels(context)
        Reminders.showPrayer(context, intent.getIntExtra("prayer", 0))
        if (Store(context).prayerAlertsOn) Reminders.scheduleNextPrayer(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.createChannels(context)
        Reminders.scheduleAll(context)
    }
}
