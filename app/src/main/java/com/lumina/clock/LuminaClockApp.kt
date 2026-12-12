package com.lumina.clock

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import com.lumina.clock.data.ClockRepository
import com.lumina.clock.service.AlarmScheduler

class LuminaClockApp : Application() {

    lateinit var repository: ClockRepository
        private set

    lateinit var alarmScheduler: AlarmScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ClockRepository(this)
        alarmScheduler = AlarmScheduler(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            "Despertadores",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas de despertador e soneca"
            setSound(
                null,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
            )
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val ongoingChannel = NotificationChannel(
            CHANNEL_TIMER_STOPWATCH,
            "Timer e Cronômetro",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Acompanhamento em segundo plano de timers e cronômetro"
            setShowBadge(false)
        }

        val timerAlertChannel = NotificationChannel(
            CHANNEL_TIMER_ALERT,
            "Timer Concluído",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notificação quando um timer chega a zero"
            enableVibration(true)
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(ongoingChannel)
        manager.createNotificationChannel(timerAlertChannel)
    }

    companion object {
        const val CHANNEL_ALARMS = "lumina_alarms_channel"
        const val CHANNEL_TIMER_STOPWATCH = "lumina_timer_stopwatch_channel"
        const val CHANNEL_TIMER_ALERT = "lumina_timer_alert_channel"
    }
}
