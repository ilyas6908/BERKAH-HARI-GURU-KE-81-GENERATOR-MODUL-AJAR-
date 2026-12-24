package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.WakaAcademicStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Automatically reschedules Waka Akademik teaching & bell-change alarms after device reboot
 * or app update so teachers never miss a class reminder.
 */
class BootAlarmRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val bootCtx = WakaTeachingAlarmHelper.loadBootContext(context) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val (uid, schoolName, teacherName) = bootCtx
                val snapshot = WakaAcademicStore(context.filesDir).load(uid)
                if (snapshot.teachingAlarmEnabled || snapshot.bellChangeAlarmEnabled) {
                    WakaTeachingAlarmHelper.scheduleTeachingAlarms(
                        context = context,
                        snapshot = snapshot,
                        teacherName = snapshot.teachingAlarmTeacherName.ifBlank { teacherName },
                        schoolName = schoolName,
                        userId = uid
                    )
                }
            }
            pending.finish()
        }
    }
}
