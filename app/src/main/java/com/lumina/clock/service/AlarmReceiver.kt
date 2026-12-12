package com.lumina.clock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.lumina.clock.LuminaClockApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER_ALARM) return

        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
        val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, true)
        val snoozeMin = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_SNOOZE_MIN, 5)
        val isRepeating = intent.getBooleanExtra(AlarmScheduler.EXTRA_ALARM_REPEATING, false)

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(AlarmScheduler.EXTRA_ALARM_SNOOZE_MIN, snoozeMin)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Update one-shot alarm to disabled or reschedule repeating alarm
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? LuminaClockApp ?: return@launch
                val alarms = app.repository.getAlarmsSnapshot()
                val target = alarms.find { it.id == alarmId }
                if (target != null) {
                    if (isRepeating && target.enabled) {
                        app.alarmScheduler.schedule(target)
                    } else if (!isRepeating) {
                        val updated = app.repository.upsertAlarm(target.copy(enabled = false))
                        app.alarmScheduler.syncAllAndRefreshWidget(updated)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.lumina.clock.ACTION_TRIGGER_ALARM"
    }
}
