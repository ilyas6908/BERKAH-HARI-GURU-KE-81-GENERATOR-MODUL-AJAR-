package com.example.notifications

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
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object SchoolReminderHelper {
    const val CHANNEL_ID = "sim_sekolah_reminders"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_BODY = "reminder_body"
    const val EXTRA_NOTIF_ID = "reminder_notif_id"
    private const val REQ_DAILY = 3001
    private const val REQ_FRIDAY = 3002
    private const val REQ_BACKUP = 3003

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat SIM Sekolah",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat tutup absen harian dan rekap mingguan sekolah"
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun showNotificationNow(context: Context, title: String, body: String, notifId: Int = 4001) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.notify(notifId, notif)
    }

    fun scheduleDailyCloseReminder(context: Context, enabled: Boolean, hm: String, schoolName: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, SchoolReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "Pengingat Tutup Absen — $schoolName")
            putExtra(EXTRA_BODY, "Pastikan presensi harian siswa & konfirmasi izin/sakit sudah dilengkapi hari ini.")
            putExtra(EXTRA_NOTIF_ID, REQ_DAILY)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_DAILY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            am.cancel(pi)
            return
        }
        val parts = hm.trim().replace(".", ":").split(":")
        val h = (parts.getOrNull(0)?.toIntOrNull() ?: 14).coerceIn(0, 23)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    fun scheduleFridayRecapReminder(context: Context, enabled: Boolean, schoolName: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, SchoolReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "Rekap Mingguan — $schoolName")
            putExtra(EXTRA_BODY, "Waktunya cek Matriks Absensi 1–31, Backup Terenkripsi & Pengumuman untuk minggu depan.")
            putExtra(EXTRA_NOTIF_ID, REQ_FRIDAY)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_FRIDAY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            am.cancel(pi)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY)
            set(Calendar.HOUR_OF_DAY, 15)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.WEEK_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY * 7, pi)
    }

    fun scheduleEncryptedBackupReminder(context: Context, intervalDays: Int, schoolName: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val label = if (intervalDays >= 30) "bulanan" else "mingguan"
        val intent = Intent(context, SchoolReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "Waktunya Backup Terenkripsi ($label) — $schoolName")
            putExtra(EXTRA_BODY, "Buka Suite Pro → Backup AES-256 lalu simpan file terenkripsi ke Google Drive atau Email Admin.")
            putExtra(EXTRA_NOTIF_ID, REQ_BACKUP)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_BACKUP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (intervalDays <= 0) {
            am.cancel(pi)
            return
        }
        val intervalMs = AlarmManager.INTERVAL_DAY * intervalDays.coerceIn(1, 90)
        val firstTrigger = System.currentTimeMillis() + intervalMs
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, firstTrigger, intervalMs, pi)
    }
}

class SchoolReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(SchoolReminderHelper.EXTRA_TITLE) ?: "SIM Sekolah"
        val body = intent.getStringExtra(SchoolReminderHelper.EXTRA_BODY) ?: "Ada agenda sekolah yang perlu dicek."
        val id = intent.getIntExtra(SchoolReminderHelper.EXTRA_NOTIF_ID, 4001)
        if (intent.action == WakaTeachingAlarmHelper.ACTION_SNOOZE_5) {
            WakaTeachingAlarmHelper.scheduleSnooze5Minutes(context, title, body, id)
            return
        }
        if (intent.getBooleanExtra("is_teaching_alarm", false)) {
            WakaTeachingAlarmHelper.showAlarmNow(context, title, body, id)
        } else {
            SchoolReminderHelper.showNotificationNow(context, title, body, id)
        }
    }
}
