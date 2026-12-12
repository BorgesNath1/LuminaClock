package com.lumina.clock.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.lumina.clock.MainActivity
import com.lumina.clock.model.AlarmItem
import com.lumina.clock.widget.LuminaClockWidgetUpdater

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(alarm: AlarmItem) {
        if (!alarm.enabled) {
            cancel(alarm.id)
            return
        }
        val triggerAtMillis = alarm.nextTriggerMillis()
        scheduleExactAt(
            alarmId = alarm.id,
            triggerAtMillis = triggerAtMillis,
            label = alarm.label,
            vibrate = alarm.vibrate,
            snoozeMinutes = alarm.snoozeMinutes,
            isRepeating = alarm.repeatDays.isNotEmpty()
        )
    }

    fun scheduleSnooze(alarmId: Int, label: String, vibrate: Boolean, snoozeMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        scheduleExactAt(
            alarmId = alarmId,
            triggerAtMillis = triggerAt,
            label = if (label.isBlank()) "Soneca" else "$label (Soneca)",
            vibrate = vibrate,
            snoozeMinutes = snoozeMinutes,
            isRepeating = false
        )
    }

    private fun scheduleExactAt(
        alarmId: Int,
        triggerAtMillis: Long,
        label: String,
        vibrate: Boolean,
        snoozeMinutes: Int,
        isRepeating: Boolean
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, label)
            putExtra(EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(EXTRA_ALARM_SNOOZE_MIN, snoozeMinutes)
            putExtra(EXTRA_ALARM_REPEATING, isRepeating)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            alarmId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() ?: false
        } else {
            true
        }

        try {
            if (canScheduleExact) {
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager?.setAlarmClock(clockInfo, pendingIntent)
            } else {
                alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancel(alarmId: Int) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    suspend fun syncAllAndRefreshWidget(alarms: List<AlarmItem>) {
        alarms.forEach { alarm ->
            if (alarm.enabled) schedule(alarm) else cancel(alarm.id)
        }
        LuminaClockWidgetUpdater.refresh(context)
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_ALARM_LABEL = "extra_alarm_label"
        const val EXTRA_ALARM_VIBRATE = "extra_alarm_vibrate"
        const val EXTRA_ALARM_SNOOZE_MIN = "extra_alarm_snooze_min"
        const val EXTRA_ALARM_REPEATING = "extra_alarm_repeating"
    }
}
