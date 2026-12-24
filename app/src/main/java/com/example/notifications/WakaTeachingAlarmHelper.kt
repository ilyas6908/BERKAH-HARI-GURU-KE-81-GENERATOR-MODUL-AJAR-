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
import com.example.widget.SimSchoolWidgetProvider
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
    const val ACTION_SNOOZE_5 = "com.example.ACTION_SNOOZE_TEACHING_ALARM_5"
    private const val PREFS = "waka_alarm_boot_prefs"
    private const val BASE_REQ_TEACHING = 6100
    private const val BASE_REQ_BELL = 6500
    private const val MAX_SLOTS = 60
    private const val MAX_BELL_SLOTS = 72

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

    fun saveBootContext(context: Context, userId: String, schoolName: String, teacherName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("user_id", userId)
            .putString("school_name", schoolName)
            .putString("teacher_name", teacherName)
            .apply()
    }

    fun loadBootContext(context: Context): Triple<String, String, String>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val uid = prefs.getString("user_id", "")?.trim().orEmpty()
        if (uid.isEmpty()) return null
        val school = prefs.getString("school_name", "SIM Sekolah").orEmpty()
        val teacher = prefs.getString("teacher_name", "").orEmpty()
        return Triple(uid, school, teacher)
    }

    fun showAlarmNow(context: Context, title: String, body: String, notifId: Int = 6999) {
        if (!SchoolReminderHelper.canPostNotifications(context)) return
        ensureAlarmChannel(context)

        val openClassIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SimSchoolWidgetProvider.EXTRA_LAUNCH_ROUTE, "schedule_attendance")
        }
        val openClassPi = PendingIntent.getActivity(
            context,
            notifId + 1000,
            openClassIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, SchoolReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE_5
            putExtra(SchoolReminderHelper.EXTRA_TITLE, title)
            putExtra(SchoolReminderHelper.EXTRA_BODY, body)
            putExtra(SchoolReminderHelper.EXTRA_NOTIF_ID, notifId)
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            notifId + 2000,
            snoozeIntent,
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
            .setContentIntent(openClassPi)
            .addAction(0, "Masuk Kelas", openClassPi)
            .addAction(0, "Tunda 5 mnt", snoozePi)
            .build()
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.notify(notifId, notif)
    }

    fun scheduleSnooze5Minutes(context: Context, title: String, body: String, notifId: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancel(notifId)
        val intent = Intent(context, SchoolReminderReceiver::class.java).apply {
            putExtra(SchoolReminderHelper.EXTRA_TITLE, title)
            putExtra(SchoolReminderHelper.EXTRA_BODY, body)
            putExtra(SchoolReminderHelper.EXTRA_NOTIF_ID, notifId)
            putExtra("is_teaching_alarm", true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            notifId + 3000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 5 * 60 * 1000L, pi)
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

    fun calendarDayOf(day: DayOfWeekId): Int = when (day) {
        DayOfWeekId.SENIN -> Calendar.MONDAY
        DayOfWeekId.SELASA -> Calendar.TUESDAY
        DayOfWeekId.RABU -> Calendar.WEDNESDAY
        DayOfWeekId.KAMIS -> Calendar.THURSDAY
        DayOfWeekId.JUMAT -> Calendar.FRIDAY
        DayOfWeekId.SABTU -> Calendar.SATURDAY
    }

    fun todayDayId(cal: Calendar = Calendar.getInstance()): DayOfWeekId? = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> DayOfWeekId.SENIN
        Calendar.TUESDAY -> DayOfWeekId.SELASA
        Calendar.WEDNESDAY -> DayOfWeekId.RABU
        Calendar.THURSDAY -> DayOfWeekId.KAMIS
        Calendar.FRIDAY -> DayOfWeekId.JUMAT
        Calendar.SATURDAY -> DayOfWeekId.SABTU
        else -> null
    }

    fun nextClassLabel(snapshot: WakaAcademicSnapshot, teacherName: String): String {
        val target = teacherName.trim()
        if (target.isEmpty() || snapshot.entries.isEmpty()) return "Belum ada jadwal aktif"
        val now = Calendar.getInstance()
        val today = todayDayId(now) ?: return "Hari libur (Minggu)"
        val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val todayEntries = snapshot.entries
            .filter { it.day == today && it.teacherName.trim().equals(target, true) }
            .sortedBy { it.periodNumber }
        val bells = WakaAcademicEngine.bellPeriodsForDay(today, snapshot)
        for (e in todayEntries) {
            val startHm = bells.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == e.periodNumber }?.startHm ?: continue
            val (h, m) = parseHm(startHm)
            val startMins = h * 60 + m
            if (startMins >= nowMins - 10) {
                return "Berikutnya: ${e.className} • ${e.subject} ($startHm)"
            }
        }
        return if (todayEntries.isEmpty()) "Tidak ada jam mengajar hari ini" else "Semua jam mengajar hari ini selesai"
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
        for (req in BASE_REQ_BELL until BASE_REQ_BELL + MAX_BELL_SLOTS) {
            val pi = PendingIntent.getBroadcast(context, req, baseIntent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (pi != null) am.cancel(pi)
        }
    }

    fun scheduleTeachingAlarms(
        context: Context,
        snapshot: WakaAcademicSnapshot,
        teacherName: String,
        schoolName: String,
        userId: String = ""
    ): Int {
        cancelAll(context)
        if (userId.isNotBlank()) saveBootContext(context, userId, schoolName, teacherName)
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

        // Day-specific weekly bell-change reminders (accurate for Normal, Friday, and Ramadan!)
        if (snapshot.bellChangeAlarmEnabled) {
            var bellIdx = 0
            for (d in WakaAcademicEngine.activeDays(snapshot)) {
                val dayBells = WakaAcademicEngine.bellPeriodsForDay(d, snapshot)
                    .filter { it.type == BellPeriodType.PELAJARAN || it.type == BellPeriodType.ISTIRAHAT }
                for (b in dayBells) {
                    if (bellIdx >= MAX_BELL_SLOTS) break
                    val (h, m) = parseHm(b.startHm)
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_WEEK, calendarDayOf(d))
                        set(Calendar.HOUR_OF_DAY, h)
                        set(Calendar.MINUTE, m)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.WEEK_OF_YEAR, 1)
                    }
                    val req = BASE_REQ_BELL + bellIdx
                    val intent = Intent(context, SchoolReminderReceiver::class.java).apply {
                        putExtra(SchoolReminderHelper.EXTRA_TITLE, "🔔 Bel ${d.label}: ${b.label}")
                        putExtra(SchoolReminderHelper.EXTRA_BODY, "${b.timeRange} — $schoolName")
                        putExtra(SchoolReminderHelper.EXTRA_NOTIF_ID, req)
                        putExtra("is_teaching_alarm", true)
                    }
                    val pi = PendingIntent.getBroadcast(context, req, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY * 7, pi)
                    bellIdx++
                    scheduledCount++
                }
            }
        }

        return scheduledCount
    }
}
