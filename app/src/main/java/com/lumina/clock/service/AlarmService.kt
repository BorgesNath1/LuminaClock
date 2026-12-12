package com.lumina.clock.service

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.lumina.clock.LuminaClockApp
import com.lumina.clock.ui.alarm.AlarmRingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var fadeJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main)

    private var currentAlarmId: Int = -1
    private var currentLabel: String = ""
    private var currentVibrate: Boolean = true
    private var currentSnoozeMin: Int = 5

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISMISS -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val app = applicationContext as? LuminaClockApp
                app?.alarmScheduler?.scheduleSnooze(
                    alarmId = currentAlarmId.takeIf { it > 0 } ?: 9999,
                    label = currentLabel,
                    vibrate = currentVibrate,
                    snoozeMinutes = currentSnoozeMin
                )
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                currentAlarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1
                currentLabel = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
                currentVibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, true) ?: true
                currentSnoozeMin = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_SNOOZE_MIN, 5) ?: 5

                startForeground(NOTIFICATION_ID, buildAlarmNotification())
                startAudioAndVibration()
                launchFullScreenRingUi()
            }
        }
        return START_STICKY
    }

    private fun buildAlarmNotification() = NotificationCompat.Builder(this, LuminaClockApp.CHANNEL_ALARMS)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(currentLabel.ifBlank { "Despertador Lumina" })
        .setContentText("Toque para silenciar ou ativar soneca")
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setOngoing(true)
        .setAutoCancel(false)
        .setFullScreenIntent(createRingActivityIntent(), true)
        .addAction(
            android.R.drawable.ic_media_pause,
            "Soneca (${currentSnoozeMin}m)",
            createServiceActionIntent(ACTION_SNOOZE, 101)
        )
        .addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Descartar",
            createServiceActionIntent(ACTION_DISMISS, 102)
        )
        .build()

    private fun createRingActivityIntent(): PendingIntent {
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, currentAlarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, currentLabel)
            putExtra(AlarmScheduler.EXTRA_ALARM_SNOOZE_MIN, currentSnoozeMin)
        }
        return PendingIntent.getActivity(
            this,
            200,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createServiceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, AlarmService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun launchFullScreenRingUi() {
        runCatching {
            val intent = Intent(this, AlarmRingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, currentAlarmId)
                putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, currentLabel)
                putExtra(AlarmScheduler.EXTRA_ALARM_SNOOZE_MIN, currentSnoozeMin)
            }
            startActivity(intent)
        }
    }

    private fun startAudioAndVibration() {
        stopAudioAndVibration()
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                setVolume(0.2f, 0.2f)
                start()
            }
            // Gradual volume ramp-up over 12 seconds for gentle wake-up
            fadeJob = serviceScope.launch {
                var vol = 0.2f
                while (vol < 1.0f && mediaPlayer?.isPlaying == true) {
                    delay(1500L)
                    vol = (vol + 0.1f).coerceAtMost(1.0f)
                    runCatching { mediaPlayer?.setVolume(vol, vol) }
                }
            }
        }

        if (currentVibrate) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            val pattern = longArrayOf(0, 500, 300, 500, 800)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun stopAudioAndVibration() {
        fadeJob?.cancel()
        fadeJob = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
    }

    private fun stopAlarmAndSelf() {
        stopAudioAndVibration()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudioAndVibration()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 4101
        const val ACTION_START_RINGING = "com.lumina.clock.ACTION_START_RINGING"
        const val ACTION_SNOOZE = "com.lumina.clock.ACTION_SNOOZE"
        const val ACTION_DISMISS = "com.lumina.clock.ACTION_DISMISS"
    }
}
