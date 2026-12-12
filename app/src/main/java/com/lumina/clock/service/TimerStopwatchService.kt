package com.lumina.clock.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.lumina.clock.LuminaClockApp
import com.lumina.clock.MainActivity
import com.lumina.clock.data.RuntimeClockStore
import com.lumina.clock.model.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight Foreground Service that runs ONLY while a timer or stopwatch is actively counting.
 * Automatically stops itself when all timers/stopwatches are paused or finished.
 */
class TimerStopwatchService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALL) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!RuntimeClockStore.hasActiveBackgroundWork()) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(ONGOING_NOTIFICATION_ID, buildOngoingNotification("Contagem ativa"))
        startLoopIfNeeded()
        return START_STICKY
    }

    private fun startLoopIfNeeded() {
        if (tickJob?.isActive == true) return
        val notificationManager = getSystemService(NotificationManager::class.java)

        tickJob = scope.launch {
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                val finishedTimers = RuntimeClockStore.tickTimers(now)
                finishedTimers.forEach { finished ->
                    notifyTimerFinished(notificationManager, finished.id.toInt(), finished.label)
                }

                if (!RuntimeClockStore.hasActiveBackgroundWork()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                val summary = buildSummaryText(now)
                notificationManager?.notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(summary))
                delay(1000L)
            }
        }
    }

    private fun buildSummaryText(now: Long): String {
        val parts = mutableListOf<String>()
        val runningTimers = RuntimeClockStore.timers.value.filter { it.isRunning }
        if (runningTimers.isNotEmpty()) {
            val soonest = runningTimers.minBy { it.remainingMillis }
            parts.add("Timer (${soonest.label}): ${TimeFormatter.formatCountdown(soonest.remainingMillis)}")
        }
        val sw = RuntimeClockStore.stopwatch.value
        if (sw.isRunning) {
            val elapsed = sw.currentElapsedMillis(now)
            val secs = elapsed / 1000
            val mm = secs / 60
            val ss = secs % 60
            parts.add(String.format("Cronômetro: %02d:%02d", mm, ss))
        }
        return parts.joinToString("  •  ").ifBlank { "Em execução" }
    }

    private fun buildOngoingNotification(contentText: String) =
        NotificationCompat.Builder(this, LuminaClockApp.CHANNEL_TIMER_STOPWATCH)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("Lumina Relógio")
            .setContentText(contentText)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    300,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    private fun notifyTimerFinished(manager: NotificationManager?, id: Int, label: String) {
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(this, LuminaClockApp.CHANNEL_TIMER_ALERT)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Timer concluído")
            .setContentText(label.ifBlank { "Seu temporizador chegou a zero!" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(soundUri)
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    301 + id,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

        manager?.notify(TIMER_FINISHED_BASE_ID + id, notification)
    }

    override fun onDestroy() {
        tickJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ONGOING_NOTIFICATION_ID = 4201
        private const val TIMER_FINISHED_BASE_ID = 4300
        const val ACTION_STOP_ALL = "com.lumina.clock.ACTION_STOP_TIMER_SERVICE"

        fun sync(context: Context) {
            val intent = Intent(context, TimerStopwatchService::class.java)
            if (RuntimeClockStore.hasActiveBackgroundWork()) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}
