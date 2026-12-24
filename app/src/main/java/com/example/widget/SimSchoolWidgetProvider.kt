package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class SimSchoolWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        private const val PREFS = "sim_school_widget_prefs"
        const val EXTRA_LAUNCH_ROUTE = "launch_route"

        fun updateWidgetData(
            context: Context,
            schoolName: String,
            todayAttendanceLabel: String,
            latestAnnouncement: String,
            nextClassLabel: String = ""
        ) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit()
                .putString("school_name", schoolName.ifBlank { "SIM Sekolah" })
                .putString("today_att", todayAttendanceLabel)
                .putString("announcement", latestAnnouncement)
                .putString("next_class", nextClassLabel)
                .apply()
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, SimSchoolWidgetProvider::class.java))
            ids.forEach { id -> updateSingleWidget(context, mgr, id) }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val school = prefs.getString("school_name", "SIM Sekolah") ?: "SIM Sekolah"
            val att = prefs.getString("today_att", "Buka aplikasi untuk cek presensi") ?: ""
            val ann = prefs.getString("announcement", "Belum ada pengumuman baru") ?: ""
            val nextClass = prefs.getString("next_class", "Buka aplikasi untuk cek jadwal") ?: ""

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openQrIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_LAUNCH_ROUTE, "student_qr_face_attendance")
            }
            val openQrPi = PendingIntent.getActivity(
                context,
                1002,
                openQrIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_sim_school).apply {
                setTextViewText(R.id.widget_title, "SIM $school")
                setTextViewText(R.id.widget_attendance, att)
                setTextViewText(R.id.widget_next_class, nextClass.ifBlank { "Jadwal belum diatur" })
                setTextViewText(R.id.widget_announcement, ann)
                setOnClickPendingIntent(R.id.widget_root, openAppPi)
                setOnClickPendingIntent(R.id.widget_scan_btn, openQrPi)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
