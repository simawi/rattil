package com.noorquran.app.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.noorquran.app.MainActivity
import com.noorquran.app.R
import java.util.Calendar

/** Local daily reminders (reading wird / adhkar). No server, no network. */
object Reminders {
    const val KIND_WIRD = "wird"
    const val KIND_ADHKAR = "adhkar"
    const val KIND_SABAH = "sabah"
    const val KIND_MASA = "masa"
    const val KIND_MULK = "mulk"
    const val KIND_KAHF = "kahf"
    const val KIND_BAQARA = "baqara"

    val ALL_KINDS = listOf(
        KIND_WIRD, KIND_ADHKAR, KIND_SABAH, KIND_MASA, KIND_MULK, KIND_KAHF, KIND_BAQARA
    )

    private fun defaultHour(kind: String): Int = when (kind) {
        KIND_WIRD -> 6
        KIND_MASA -> 17
        KIND_MULK -> 21
        else -> 7
    }
    private const val CHANNEL = "reminders"

    fun schedule(context: Context, kind: String, hour: Int, minute: Int, enabled: Boolean) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, kind)
        if (!enabled) {
            alarm.cancel(pending)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            // سورة الكهف: weekly, on Friday.
            if (kind == KIND_KAHF) {
                while (get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
        }
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
    }

    fun rescheduleAll(context: Context) {
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        for (kind in ALL_KINDS) {
            val enabled = prefs.getBoolean("${kind}_enabled", false)
            val hour = prefs.getInt("${kind}_hour", defaultHour(kind))
            val minute = prefs.getInt("${kind}_minute", 0)
            schedule(context, kind, hour, minute, enabled)
        }
    }

    fun saveAndSchedule(context: Context, kind: String, hour: Int, minute: Int, enabled: Boolean) {
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE).edit()
            .putBoolean("${kind}_enabled", enabled)
            .putInt("${kind}_hour", hour)
            .putInt("${kind}_minute", minute)
            .apply()
        schedule(context, kind, hour, minute, enabled)
    }

    private fun pendingIntent(context: Context, kind: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("kind", kind)
        return PendingIntent.getBroadcast(
            context, kind.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showNotification(context: Context, kind: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "التذكيرات", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val (title, text) = when (kind) {
            KIND_WIRD -> "وردك اليومي" to "حان وقت وردك من القرآن الكريم"
            KIND_SABAH -> "أذكار الصباح" to "حان وقت أذكار الصباح"
            KIND_MASA -> "أذكار المساء" to "حان وقت أذكار المساء"
            KIND_MULK -> "سورة الملك" to "اقرأ سورة الملك قبل النوم — تشفع لصاحبها"
            KIND_KAHF -> "سورة الكهف" to "يوم الجمعة — اقرأ سورة الكهف، نورٌ ما بين الجمعتين"
            KIND_BAQARA -> "سورة البقرة" to "اقرأ سورة البقرة — أخذها بركة"
            else -> "الأذكار" to "حان وقت أذكارك اليومية"
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.splash_logo_art)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        manager.notify(kind.hashCode(), notification)
        // Re-arm for tomorrow.
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        if (prefs.getBoolean("${kind}_enabled", false)) {
            schedule(
                context, kind,
                prefs.getInt("${kind}_hour", defaultHour(kind)), prefs.getInt("${kind}_minute", 0), true
            )
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.showNotification(context, intent.getStringExtra("kind") ?: Reminders.KIND_WIRD)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminders.rescheduleAll(context)
    }
}
