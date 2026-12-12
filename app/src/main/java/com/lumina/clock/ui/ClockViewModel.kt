package com.lumina.clock.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lumina.clock.LuminaClockApp
import com.lumina.clock.data.RuntimeClockStore
import com.lumina.clock.model.AlarmItem
import com.lumina.clock.model.StopwatchState
import com.lumina.clock.model.TimerItem
import com.lumina.clock.model.WorldCity
import com.lumina.clock.service.TimerStopwatchService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

enum class ClockTab(val title: String) {
    CLOCK("Relógio"),
    ALARM("Despertador"),
    TIMER("Timer"),
    STOPWATCH("Cronômetro")
}

class ClockViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LuminaClockApp
    private val repository = app.repository
    private val scheduler = app.alarmScheduler

    val alarms: StateFlow<List<AlarmItem>> = repository.alarmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val worldCities: StateFlow<List<WorldCity>> = repository.worldCitiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val timers: StateFlow<List<TimerItem>> = RuntimeClockStore.timers
    val stopwatch: StateFlow<StopwatchState> = RuntimeClockStore.stopwatch

    private val _now = MutableStateFlow(ZonedDateTime.now())
    val now: StateFlow<ZonedDateTime> = _now.asStateFlow()

    private val _stopwatchDisplayMillis = MutableStateFlow(0L)
    val stopwatchDisplayMillis: StateFlow<Long> = _stopwatchDisplayMillis.asStateFlow()

    init {
        // 1-second clock & timer UI heartbeat (only while ViewModel is alive)
        viewModelScope.launch {
            while (isActive) {
                _now.value = ZonedDateTime.now()
                if (RuntimeClockStore.timers.value.any { it.isRunning }) {
                    RuntimeClockStore.tickTimers(SystemClock.elapsedRealtime())
                }
                delay(500L)
            }
        }

        // Smooth 30fps stopwatch UI ticker (only active when stopwatch is running)
        viewModelScope.launch {
            while (isActive) {
                val sw = RuntimeClockStore.stopwatch.value
                _stopwatchDisplayMillis.value = sw.currentElapsedMillis(SystemClock.elapsedRealtime())
                delay(if (sw.isRunning) 33L else 250L)
            }
        }
    }

    // --- Alarms ---

    fun toggleAlarm(alarm: AlarmItem, enabled: Boolean) {
        viewModelScope.launch {
            val updated = repository.upsertAlarm(alarm.copy(enabled = enabled))
            scheduler.syncAllAndRefreshWidget(updated)
        }
    }

    fun saveAlarm(
        existingId: Int?,
        hour: Int,
        minute: Int,
        label: String,
        repeatDays: Set<Int>,
        vibrate: Boolean,
        snoozeMinutes: Int
    ) {
        viewModelScope.launch {
            val id = existingId ?: ((System.currentTimeMillis() % 100_000).toInt() + 1000)
            val alarm = AlarmItem(
                id = id,
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59),
                label = label.trim(),
                enabled = true,
                repeatDays = repeatDays,
                vibrate = vibrate,
                snoozeMinutes = snoozeMinutes
            )
            val updated = repository.upsertAlarm(alarm)
            scheduler.syncAllAndRefreshWidget(updated)
        }
    }

    fun deleteAlarm(alarmId: Int) {
        viewModelScope.launch {
            scheduler.cancel(alarmId)
            val updated = repository.deleteAlarm(alarmId)
            scheduler.syncAllAndRefreshWidget(updated)
        }
    }

    // --- World Cities ---

    fun addWorldCity(city: WorldCity) {
        viewModelScope.launch {
            repository.addWorldCity(city)
            com.lumina.clock.widget.LuminaClockWidgetUpdater.refresh(app)
        }
    }

    fun removeWorldCity(zoneId: String) {
        viewModelScope.launch {
            repository.removeWorldCity(zoneId)
            com.lumina.clock.widget.LuminaClockWidgetUpdater.refresh(app)
        }
    }

    // --- Timers ---

    fun startNewTimer(durationMillis: Long, label: String) {
        RuntimeClockStore.addTimer(durationMillis, label, autoStart = true)
        TimerStopwatchService.sync(app)
    }

    fun toggleTimer(id: Long) {
        RuntimeClockStore.toggleTimer(id)
        TimerStopwatchService.sync(app)
    }

    fun addOneMinuteToTimer(id: Long) {
        RuntimeClockStore.addOneMinute(id)
        TimerStopwatchService.sync(app)
    }

    fun resetTimer(id: Long) {
        RuntimeClockStore.resetTimer(id)
        TimerStopwatchService.sync(app)
    }

    fun deleteTimer(id: Long) {
        RuntimeClockStore.deleteTimer(id)
        TimerStopwatchService.sync(app)
    }

    // --- Stopwatch ---

    fun toggleStopwatch() {
        RuntimeClockStore.toggleStopwatch()
        _stopwatchDisplayMillis.value =
            RuntimeClockStore.stopwatch.value.currentElapsedMillis(SystemClock.elapsedRealtime())
        TimerStopwatchService.sync(app)
    }

    fun recordLap() {
        RuntimeClockStore.recordLap()
    }

    fun resetStopwatch() {
        RuntimeClockStore.resetStopwatch()
        _stopwatchDisplayMillis.value = 0L
        TimerStopwatchService.sync(app)
    }
}
