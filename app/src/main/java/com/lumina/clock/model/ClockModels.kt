package com.lumina.clock.model

import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.util.Locale

data class AlarmItem(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    /** ISO-8601 day values: 1 = Monday .. 7 = Sunday. Empty = one-time alarm. */
    val repeatDays: Set<Int> = emptySet(),
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5
) {
    fun formattedTime(): String = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

    fun repeatSummary(): String {
        if (repeatDays.isEmpty()) return "Uma vez"
        if (repeatDays.size == 7) return "Todos os dias"
        val weekdays = setOf(1, 2, 3, 4, 5)
        val weekend = setOf(6, 7)
        if (repeatDays == weekdays) return "Seg a Sex"
        if (repeatDays == weekend) return "Fim de semana"
        val labels = mapOf(
            1 to "Seg", 2 to "Ter", 3 to "Qua",
            4 to "Qui", 5 to "Sex", 6 to "Sáb", 7 to "Dom"
        )
        return repeatDays.sorted().mapNotNull { labels[it] }.joinToString(", ")
    }

    /**
     * Calculates the next trigger epoch millis from [now].
     */
    fun nextTriggerMillis(now: ZonedDateTime = ZonedDateTime.now()): Long {
        var candidate = now
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)

        if (!candidate.isAfter(now)) {
            candidate = candidate.plusDays(1)
        }

        if (repeatDays.isNotEmpty()) {
            var guard = 0
            while (candidate.dayOfWeek.value !in repeatDays && guard < 8) {
                candidate = candidate.plusDays(1)
                guard++
            }
        }
        return candidate.toInstant().toEpochMilli()
    }
}

data class WorldCity(
    val zoneId: String,
    val name: String,
    val country: String
)

object WorldCityCatalog {
    val defaults = listOf(
        WorldCity("America/New_York", "Nova York", "EUA"),
        WorldCity("Europe/London", "Londres", "Reino Unido"),
        WorldCity("Asia/Tokyo", "Tóquio", "Japão")
    )

    val allCities = listOf(
        WorldCity("America/Sao_Paulo", "São Paulo", "Brasil"),
        WorldCity("America/New_York", "Nova York", "EUA"),
        WorldCity("America/Los_Angeles", "Los Angeles", "EUA"),
        WorldCity("America/Argentina/Buenos_Aires", "Buenos Aires", "Argentina"),
        WorldCity("Europe/Lisbon", "Lisboa", "Portugal"),
        WorldCity("Europe/London", "Londres", "Reino Unido"),
        WorldCity("Europe/Paris", "Paris", "França"),
        WorldCity("Europe/Berlin", "Berlim", "Alemanha"),
        WorldCity("Europe/Madrid", "Madri", "Espanha"),
        WorldCity("Asia/Dubai", "Dubai", "Emirados Árabes"),
        WorldCity("Asia/Tokyo", "Tóquio", "Japão"),
        WorldCity("Asia/Seoul", "Seul", "Coreia do Sul"),
        WorldCity("Asia/Singapore", "Singapura", "Singapura"),
        WorldCity("Australia/Sydney", "Sydney", "Austrália"),
        WorldCity("Pacific/Auckland", "Auckland", "Nova Zelândia")
    )

    fun formatOffsetFromLocal(zoneId: String, nowLocal: ZonedDateTime = ZonedDateTime.now()): String {
        val targetZone = java.time.ZoneId.of(zoneId)
        val targetNow = nowLocal.withZoneSameInstant(targetZone)
        val diffSeconds = targetNow.offset.totalSeconds - nowLocal.offset.totalSeconds
        val diffHours = diffSeconds / 3600
        val diffMins = (kotlin.math.abs(diffSeconds) % 3600) / 60

        val dayLabel = when {
            targetNow.toLocalDate().isAfter(nowLocal.toLocalDate()) -> "Amanhã"
            targetNow.toLocalDate().isBefore(nowLocal.toLocalDate()) -> "Ontem"
            else -> "Hoje"
        }

        if (diffSeconds == 0) return "$dayLabel · Mesmo fuso"
        val sign = if (diffSeconds > 0) "+" else "-"
        val absH = kotlin.math.abs(diffHours)
        val offsetStr = if (diffMins == 0) "${sign}${absH}h" else "${sign}${absH}h${diffMins}m"
        return "$dayLabel · $offsetStr"
    }
}

data class TimerItem(
    val id: Long,
    val label: String,
    val totalDurationMillis: Long,
    val remainingMillis: Long,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val endElapsedRealtimeMillis: Long = 0L
) {
    val progress: Float
        get() = if (totalDurationMillis <= 0L) 0f
        else (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
}

data class StopwatchLap(
    val number: Int,
    val lapMillis: Long,
    val totalMillis: Long
)

data class StopwatchState(
    val isRunning: Boolean = false,
    val accumulatedMillis: Long = 0L,
    val startedElapsedRealtimeMillis: Long = 0L,
    val laps: List<StopwatchLap> = emptyList()
) {
    fun currentElapsedMillis(nowElapsedRealtime: Long): Long {
        return if (isRunning) {
            accumulatedMillis + (nowElapsedRealtime - startedElapsedRealtimeMillis).coerceAtLeast(0L)
        } else {
            accumulatedMillis
        }
    }
}

object TimeFormatter {
    fun formatCountdown(millis: Long): String {
        val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    fun formatStopwatch(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val centis = (safe % 1000) / 10
        val totalSeconds = safe / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d.%02d", hours, minutes, seconds, centis)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d.%02d", minutes, seconds, centis)
        }
    }

    fun dayOfWeekShortPt(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "segunda"
        DayOfWeek.TUESDAY -> "terça"
        DayOfWeek.WEDNESDAY -> "quarta"
        DayOfWeek.THURSDAY -> "quinta"
        DayOfWeek.FRIDAY -> "sexta"
        DayOfWeek.SATURDAY -> "sábado"
        DayOfWeek.SUNDAY -> "domingo"
    }
}
