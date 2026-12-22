package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.beastDataStore by preferencesDataStore(name = "beast_mode_prefs")

data class PendingRunUpload(
    val distanceMeters: Double,
    val durationSec: Long,
    val avgPaceSecPerKm: Double,
    val maxSpeedMps: Double,
    val calories: Double,
    val routeEncoded: String,
    val pointCount: Int,
    val filteredJumps: Int,
)

class BeastPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        val ALARM_HOUR = intPreferencesKey("alarm_hour")
        val ALARM_MINUTE = intPreferencesKey("alarm_minute")
        val ALARM_SOUND = stringPreferencesKey("alarm_sound")
        val ALARM_MESSAGE = stringPreferencesKey("alarm_message")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val PROMO_NOTIFS = booleanPreferencesKey("promo_notifs")
        val PENDING_RUNS = stringPreferencesKey("pending_runs_json")
    }

    val onboardingSeen: Flow<Boolean> = context.beastDataStore.data.map { it[Keys.ONBOARDING_SEEN] ?: false }
    val alarmEnabled: Flow<Boolean> = context.beastDataStore.data.map { it[Keys.ALARM_ENABLED] ?: false }
    val alarmHour: Flow<Int> = context.beastDataStore.data.map { it[Keys.ALARM_HOUR] ?: 4 }
    val alarmMinute: Flow<Int> = context.beastDataStore.data.map { it[Keys.ALARM_MINUTE] ?: 0 }
    val alarmSound: Flow<String> = context.beastDataStore.data.map { it[Keys.ALARM_SOUND] ?: "Default Alarm" }
    val alarmMessage: Flow<String> = context.beastDataStore.data.map {
        it[Keys.ALARM_MESSAGE] ?: "4 AM. Nobody cares about your excuses. Time to train."
    }
    val musicVolume: Flow<Float> = context.beastDataStore.data.map { it[Keys.MUSIC_VOLUME] ?: 0.85f }

    val pendingRuns: Flow<List<PendingRunUpload>> = context.beastDataStore.data.map { prefs ->
        parsePendingRuns(prefs[Keys.PENDING_RUNS] ?: "[]")
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.beastDataStore.edit { it[Keys.ONBOARDING_SEEN] = seen }
    }

    suspend fun saveAlarmSettings(enabled: Boolean, hour: Int, minute: Int, sound: String, message: String) {
        context.beastDataStore.edit {
            it[Keys.ALARM_ENABLED] = enabled
            it[Keys.ALARM_HOUR] = hour.coerceIn(0, 23)
            it[Keys.ALARM_MINUTE] = minute.coerceIn(0, 59)
            it[Keys.ALARM_SOUND] = sound
            it[Keys.ALARM_MESSAGE] = message.take(200)
        }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.beastDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun queuePendingRun(run: PendingRunUpload) {
        context.beastDataStore.edit { prefs ->
            val current = JSONArray(prefs[Keys.PENDING_RUNS] ?: "[]")
            current.put(
                JSONObject().apply {
                    put("distanceMeters", run.distanceMeters)
                    put("durationSec", run.durationSec)
                    put("avgPaceSecPerKm", run.avgPaceSecPerKm)
                    put("maxSpeedMps", run.maxSpeedMps)
                    put("calories", run.calories)
                    put("routeEncoded", run.routeEncoded)
                    put("pointCount", run.pointCount)
                    put("filteredJumps", run.filteredJumps)
                }
            )
            prefs[Keys.PENDING_RUNS] = current.toString()
        }
    }

    suspend fun clearPendingRuns() {
        context.beastDataStore.edit { it[Keys.PENDING_RUNS] = "[]" }
    }

    private fun parsePendingRuns(raw: String): List<PendingRunUpload> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PendingRunUpload(
                distanceMeters = o.optDouble("distanceMeters", 0.0),
                durationSec = o.optLong("durationSec", 1L),
                avgPaceSecPerKm = o.optDouble("avgPaceSecPerKm", 0.0),
                maxSpeedMps = o.optDouble("maxSpeedMps", 0.0),
                calories = o.optDouble("calories", 0.0),
                routeEncoded = o.optString("routeEncoded", ""),
                pointCount = o.optInt("pointCount", 0),
                filteredJumps = o.optInt("filteredJumps", 0),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
