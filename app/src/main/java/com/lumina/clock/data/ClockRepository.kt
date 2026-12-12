package com.lumina.clock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lumina.clock.model.AlarmItem
import com.lumina.clock.model.WorldCity
import com.lumina.clock.model.WorldCityCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.clockDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumina_clock_prefs")

class ClockRepository(private val context: Context) {

    private object Keys {
        val ALARMS_JSON = stringPreferencesKey("alarms_json")
        val WORLD_CITIES_JSON = stringPreferencesKey("world_cities_json")
    }

    val alarmsFlow: Flow<List<AlarmItem>> = context.clockDataStore.data.map { prefs ->
        val raw = prefs[Keys.ALARMS_JSON]
        if (raw == null) {
            defaultAlarms()
        } else {
            decodeAlarms(raw)
        }
    }

    val worldCitiesFlow: Flow<List<WorldCity>> = context.clockDataStore.data.map { prefs ->
        val raw = prefs[Keys.WORLD_CITIES_JSON]
        if (raw == null) {
            WorldCityCatalog.defaults
        } else {
            decodeWorldCities(raw)
        }
    }

    suspend fun getAlarmsSnapshot(): List<AlarmItem> = alarmsFlow.first()

    suspend fun saveAlarms(alarms: List<AlarmItem>) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.ALARMS_JSON] = encodeAlarms(alarms)
        }
    }

    suspend fun upsertAlarm(alarm: AlarmItem): List<AlarmItem> {
        val current = getAlarmsSnapshot().toMutableList()
        val idx = current.indexOfFirst { it.id == alarm.id }
        if (idx >= 0) {
            current[idx] = alarm
        } else {
            current.add(alarm)
        }
        val sorted = current.sortedWith(compareBy<AlarmItem> { it.hour }.thenBy { it.minute })
        saveAlarms(sorted)
        return sorted
    }

    suspend fun deleteAlarm(alarmId: Int): List<AlarmItem> {
        val updated = getAlarmsSnapshot().filterNot { it.id == alarmId }
        saveAlarms(updated)
        return updated
    }

    suspend fun addWorldCity(city: WorldCity) {
        val current = worldCitiesFlow.first()
        if (current.any { it.zoneId == city.zoneId }) return
        saveWorldCities(current + city)
    }

    suspend fun removeWorldCity(zoneId: String) {
        val updated = worldCitiesFlow.first().filterNot { it.zoneId == zoneId }
        saveWorldCities(updated)
    }

    private suspend fun saveWorldCities(cities: List<WorldCity>) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.WORLD_CITIES_JSON] = encodeWorldCities(cities)
        }
    }

    private fun defaultAlarms(): List<AlarmItem> = listOf(
        AlarmItem(
            id = 1001,
            hour = 7,
            minute = 0,
            label = "Acordar",
            enabled = false,
            repeatDays = setOf(1, 2, 3, 4, 5)
        ),
        AlarmItem(
            id = 1002,
            hour = 8,
            minute = 30,
            label = "Fim de semana",
            enabled = false,
            repeatDays = setOf(6, 7)
        )
    )

    private fun encodeAlarms(alarms: List<AlarmItem>): String {
        val arr = JSONArray()
        alarms.forEach { a ->
            val obj = JSONObject()
            obj.put("id", a.id)
            obj.put("hour", a.hour)
            obj.put("minute", a.minute)
            obj.put("label", a.label)
            obj.put("enabled", a.enabled)
            obj.put("vibrate", a.vibrate)
            obj.put("snoozeMinutes", a.snoozeMinutes)
            val days = JSONArray()
            a.repeatDays.sorted().forEach { days.put(it) }
            obj.put("repeatDays", days)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeAlarms(raw: String): List<AlarmItem> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val daysArr = obj.optJSONArray("repeatDays") ?: JSONArray()
                    val days = mutableSetOf<Int>()
                    for (j in 0 until daysArr.length()) {
                        days.add(daysArr.getInt(j))
                    }
                    add(
                        AlarmItem(
                            id = obj.getInt("id"),
                            hour = obj.getInt("hour"),
                            minute = obj.getInt("minute"),
                            label = obj.optString("label", ""),
                            enabled = obj.optBoolean("enabled", false),
                            repeatDays = days,
                            vibrate = obj.optBoolean("vibrate", true),
                            snoozeMinutes = obj.optInt("snoozeMinutes", 5)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun encodeWorldCities(cities: List<WorldCity>): String {
        val arr = JSONArray()
        cities.forEach { c ->
            arr.put(
                JSONObject()
                    .put("zoneId", c.zoneId)
                    .put("name", c.name)
                    .put("country", c.country)
            )
        }
        return arr.toString()
    }

    private fun decodeWorldCities(raw: String): List<WorldCity> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        WorldCity(
                            zoneId = obj.getString("zoneId"),
                            name = obj.getString("name"),
                            country = obj.getString("country")
                        )
                    )
                }
            }
        }.getOrElse { WorldCityCatalog.defaults }
    }
}
