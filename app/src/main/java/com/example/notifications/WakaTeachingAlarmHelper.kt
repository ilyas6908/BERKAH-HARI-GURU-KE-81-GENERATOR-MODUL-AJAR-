package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.BellPeriodType
import com.example.data.model.DayOfWeekId
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import java.util.Calendar

data class TeachingAlarmRow(
    val requestCode: Int,
    val day: DayOfWeekId,
    val periodLabel: String,
    val classStartHm: String,
    val alarmTriggerHm: String,
    val subject: String,
    val className: String,
    val room: String
)

object WakaTeachingAlarmHelper {
    const val ALARM_CHANNEL_ID = "sim_sekolah_teaching_alarms"
    private const val BASE_REQ_TEACHING = 6100
    private const val BASE_REQ_BELL = 6500
    private const val MAX_SLOTS = 60

    fun ensureAlarmChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val ch = NotificationChannel(
                ALARM_CHANNEL_ID,
                "Alarm Jam Mengajar",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Peringatan sebelum jam mengajar atau pergantian bel pelajaran dimulai"
                enableVibration(true)
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun showAlarmNow(context: Context, title: String, body: String, notifId: Int = 6999) {
        if (!SchoolReminderHelper.canPostNotifications(context)) return
        ensureAlarmChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.notify(notifId, notif)
    }

    private fun parseHm(hm: String): Pair<Int, Int> {
        val parts = hm.trim().replace(".", ":").split(":")
        val h = (parts.getOrNull(0)?.filter(Char::isDigit)?.toIntOrNull() ?: 7).coerceIn(0, 23)
        val m = (parts.getOrNull(1)?.filter(Char::isDigit)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        return h to m
    }

    private fun subtractMinutes(hm: String, minutesBefore: Int): String {
        val (h, m) = parseHm(hm)
        val total = ((h * 60 + m - minutesBefore.coerceIn(1, 60)) + 1440) % 1440
        return "${(total / 60).toString().padStart(2, '0')}:${(total % 60).toString().padStart(2, '0')}"
    }

    private fun calendarDayOf(day: DayOfWeekId): Int = when (day) {
        DayOfWeekId.SENIN -> Calendar.MONDAY
        DayOfWeekId.SELASA -> Calendar.TUESDAY
        DayOfWeekId.RABU -> Calendar.WEDNESDAY
        DayOfWeekId.KAMIS -> Calendar.THURSDAY
        DayOfWeekId.JUMAT -> Calendar.FRIDAY
        DayOfWeekId.SABTU -> Calendar.SATURDAY
    }

    fun buildAlarmTableRows(
        snapshot: WakaAcademicSnapshot,
        teacherName: String,
        minutesBefore: Int
    ): List<TeachingAlarmRow> {
        val target = teacherName.trim()
        if (target.isEmpty()) return emptyList()
        return snapshot.entries
            .filter { it.teacherName.trim().equals(target, ignoreCase = true) }
            .sortedWith(compareBy({ it.day.ordinal }, { it.periodNumber }))
            .take(MAX_SLOTS)
            .mapIndexed { idx, e ->
                val bells = WakaAcademicEngine.bellPeriodsForDay(e.day, snapshot)
                val startHm = bells.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == e.periodNumber }?.startHm ?: "07:00"
                val endP = e.periodNumber + e.jpCount - 1
                TeachingAlarmRow(
                    requestCode = BASE_REQ_TEACHING + idx,
                    day = e.day,
                    periodLabel = if (e.jpCount > 1) "Jam ${e.periodNumber}–$endP" else "Jam ${e.periodNumber}",
                    classStartHm = startHm,
                    alarmTriggerHm = subtractMinutes(startHm, minutesBefore),
                    subject = e.subject,
                    className = e.className,
                    room = e.room
                )
            }
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val baseIntent = Intent(context, SchoolReminderReceiver::class.java)
        for (req in BASE_REQ_TEACHING until BASE_REQ_TEACHING + MAX_SLOTS) {
            val pi = PendingIntent.getBroadcast(context, req, baseIntent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (pi != null) am.cancel(pi)
        }
        for (req in BASE_REQ_BELL until BASE_REQ_BELL + 24) {
            val pi = PendingIntent.getBroadcast(context, req, baseIntent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (pi != null) am.cancel(pi)
        }
    }

    fun scheduleTeachingAlarms(
        context: Context,
        snapshot: WakaAcademicSnapshot,
        teacherName: String,
        schoolName: String
    ): Int {
        cancelAll(context)
        val am = context.getSystemService(AlarmManager::class.java) ?: return 0
        ensureAlarmChannel(context)
        var scheduledCount = 0

        if (snapshot.teachingAlarmEnabled && teacherName.isNotBlank()) {
            val rows = buildAlarmTableRows(snapshot, teacherName, snapshot.teachingAlarmMinutesBefore)
            val mins = snapshot.teachingAlarmMinutesBefore.coerceIn(1, 60)
            rows.forEach { row ->
                val (h, m) = parseHm(row.alarmTriggerHm)
                val cal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_WEEK, calendarDayOf(row.day))
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.WEEK_OF_YEAR, 1)
                }
                val title = "⏰ $mins menit lagi: ${row.subject} (${row.className})"
                val body = "${row.day.label} • ${row.periodLabel} mulai ${row.classStartHm}${if (row.room.isNotBlank()) " di ${row.room}" else ""} — $schoolName"
                val intent = Intent(context, SchoolReminderReceiver::class.java).apply {
                    putExtra(SchoolReminderHelper.EXTRA_TITLE, title)
                    putExtra(SchoolReminderHelper.EXTRA_BODY, body)
                    putExtra(SchoolReminderHelper.EXTRA_NOTIF_ID, row.requestCode)
                    putExtra("is_teaching_alarm", true)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    row.requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY * 7, pi)
                scheduledCount++
            }
        }

        if (snapshot.bellChangeAlarmEnabled) {
            val todayBells = WakaAcademicEngine.bellPeriodsForDay(DayOfWeekId.SENIN, snapshot)
                .filter { it.type == BellPeriodType.PELAJARAN || it.type == BellPeriodType.ISTIRAHAT }
                .take(16)
            todayBells.forEachIndexed { idx, b ->
                val (h, m) = parseHm(b.startHm)
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                }
                val req = BASE_REQ_BELL + idx
                val intent = Intent(context, SchoolReminderReceiver::class.java).apply {
                    putExtra(SchoolReminderHelper.EXTRA_TITLE, "🔔 Bel Sekolah: ${b.label}")
                    putExtra(SchoolReminderHelper.EXTRA_BODY, "${b.timeRange} — $schoolName")
                    putExtra(SchoolReminderHelper.EXTRA_NOTIF_ID, req)
                    putExtra("is_teaching_alarm", true)
                }
                val pi = PendingIntent.getBroadcast(context, req, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
                scheduledCount++
            }
        }

        return scheduledCount
    }
}
