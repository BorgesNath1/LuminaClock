package com.lumina.clock.data

import android.os.SystemClock
import com.lumina.clock.model.StopwatchLap
import com.lumina.clock.model.StopwatchState
import com.lumina.clock.model.TimerItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight in-memory reactive store shared between UI ViewModel and TimerStopwatchService.
 * Uses SystemClock.elapsedRealtime() for zero-drift background timing.
 */
object RuntimeClockStore {

    private val nextTimerId = AtomicLong(1L)

    private val _timers = MutableStateFlow<List<TimerItem>>(emptyList())
    val timers: StateFlow<List<TimerItem>> = _timers.asStateFlow()

    private val _stopwatch = MutableStateFlow(StopwatchState())
    val stopwatch: StateFlow<StopwatchState> = _stopwatch.asStateFlow()

    fun addTimer(durationMillis: Long, label: String, autoStart: Boolean = true): TimerItem {
        val now = SystemClock.elapsedRealtime()
        val safeDuration = durationMillis.coerceAtLeast(1_000L)
        val item = TimerItem(
            id = nextTimerId.getAndIncrement(),
            label = label.ifBlank { "Timer" },
            totalDurationMillis = safeDuration,
            remainingMillis = safeDuration,
            isRunning = autoStart,
            isFinished = false,
            endElapsedRealtimeMillis = if (autoStart) now + safeDuration else 0L
        )
        _timers.update { listOf(item) + it }
        return item
    }

    fun toggleTimer(id: Long) {
        val now = SystemClock.elapsedRealtime()
        _timers.update { list ->
            list.map { t ->
                if (t.id != id) return@map t
                if (t.isFinished) {
                    // Restart from full duration
                    t.copy(
                        remainingMillis = t.totalDurationMillis,
                        isRunning = true,
                        isFinished = false,
                        endElapsedRealtimeMillis = now + t.totalDurationMillis
                    )
                } else if (t.isRunning) {
                    val rem = (t.endElapsedRealtimeMillis - now).coerceAtLeast(0L)
                    t.copy(remainingMillis = rem, isRunning = false, endElapsedRealtimeMillis = 0L)
                } else {
                    val rem = t.remainingMillis.coerceAtLeast(1_000L)
                    t.copy(isRunning = true, endElapsedRealtimeMillis = now + rem)
                }
            }
        }
    }

    fun addOneMinute(id: Long) {
        val now = SystemClock.elapsedRealtime()
        _timers.update { list ->
            list.map { t ->
                if (t.id != id) return@map t
                val extra = 60_000L
                val newTotal = t.totalDurationMillis + extra
                if (t.isRunning) {
                    val newEnd = t.endElapsedRealtimeMillis + extra
                    t.copy(
                        totalDurationMillis = newTotal,
                        endElapsedRealtimeMillis = newEnd,
                        remainingMillis = (newEnd - now).coerceAtLeast(0L),
                        isFinished = false
                    )
                } else {
                    val newRem = t.remainingMillis + extra
                    t.copy(
                        totalDurationMillis = newTotal,
                        remainingMillis = newRem,
                        isFinished = false
                    )
                }
            }
        }
    }

    fun resetTimer(id: Long) {
        _timers.update { list ->
            list.map { t ->
                if (t.id != id) t
                else t.copy(
                    remainingMillis = t.totalDurationMillis,
                    isRunning = false,
                    isFinished = false,
                    endElapsedRealtimeMillis = 0L
                )
            }
        }
    }

    fun deleteTimer(id: Long) {
        _timers.update { list -> list.filterNot { it.id == id } }
    }

    /**
     * Refreshes all running timers against elapsedRealtime.
     * Returns newly finished timers so the service can ring an alert.
     */
    fun tickTimers(nowElapsed: Long = SystemClock.elapsedRealtime()): List<TimerItem> {
        val newlyFinished = mutableListOf<TimerItem>()
        _timers.update { list ->
            list.map { t ->
                if (!t.isRunning) return@map t
                val rem = (t.endElapsedRealtimeMillis - nowElapsed).coerceAtLeast(0L)
                if (rem <= 0L) {
                    val done = t.copy(
                        remainingMillis = 0L,
                        isRunning = false,
                        isFinished = true,
                        endElapsedRealtimeMillis = 0L
                    )
                    newlyFinished.add(done)
                    done
                } else {
                    t.copy(remainingMillis = rem)
                }
            }
        }
        return newlyFinished
    }

    // --- Stopwatch ---

    fun toggleStopwatch() {
        val now = SystemClock.elapsedRealtime()
        _stopwatch.update { s ->
            if (s.isRunning) {
                val elapsed = s.currentElapsedMillis(now)
                s.copy(isRunning = false, accumulatedMillis = elapsed, startedElapsedRealtimeMillis = 0L)
            } else {
                s.copy(isRunning = true, startedElapsedRealtimeMillis = now)
            }
        }
    }

    fun recordLap() {
        val now = SystemClock.elapsedRealtime()
        _stopwatch.update { s ->
            if (!s.isRunning && s.accumulatedMillis == 0L) return@update s
            val total = s.currentElapsedMillis(now)
            val prevTotal = s.laps.firstOrNull()?.totalMillis ?: 0L
            val lapTime = (total - prevTotal).coerceAtLeast(0L)
            val nextNum = s.laps.size + 1
            val lap = StopwatchLap(number = nextNum, lapMillis = lapTime, totalMillis = total)
            s.copy(laps = listOf(lap) + s.laps)
        }
    }

    fun resetStopwatch() {
        _stopwatch.value = StopwatchState()
    }

    fun hasActiveBackgroundWork(): Boolean {
        return _timers.value.any { it.isRunning } || _stopwatch.value.isRunning
    }
}
