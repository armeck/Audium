package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.audiumDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "audium_preferences",
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WIFI_AUTO_DOWNLOAD = booleanPreferencesKey("wifi_auto_download")
        val AUTO_DELETE_PLAYED = booleanPreferencesKey("auto_delete_played")
        val DEFAULT_SPEED = floatPreferencesKey("default_playback_speed")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
    }

    val preferences: Flow<AudiumPreferences> = context.audiumDataStore.data.map { prefs ->
        AudiumPreferences(
            wifiAutoDownloadEnabled = prefs[Keys.WIFI_AUTO_DOWNLOAD] ?: false,
            autoDeletePlayedDownloads = prefs[Keys.AUTO_DELETE_PLAYED] ?: true,
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            keepScreenAwakeInPlayer = prefs[Keys.KEEP_SCREEN_AWAKE] ?: false,
        )
    }

    suspend fun getPreferencesOnce(): AudiumPreferences = preferences.first()

    suspend fun setWifiAutoDownload(enabled: Boolean) {
        context.audiumDataStore.edit { it[Keys.WIFI_AUTO_DOWNLOAD] = enabled }
    }

    suspend fun setAutoDeletePlayed(enabled: Boolean) {
        context.audiumDataStore.edit { it[Keys.AUTO_DELETE_PLAYED] = enabled }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.audiumDataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.audiumDataStore.edit { it[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }
}
