package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val SHOWS_GRID_VIEW = booleanPreferencesKey("shows_grid_view")
        val NAV_TAB_ORDER = stringPreferencesKey("nav_tab_order")
        val HIDDEN_NAV_TABS = stringPreferencesKey("hidden_nav_tabs")
    }

    val preferences: Flow<AudiumPreferences> = context.audiumDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val themeMode = rawTheme?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        AudiumPreferences(
            wifiAutoDownloadEnabled = prefs[Keys.WIFI_AUTO_DOWNLOAD] ?: false,
            autoDeletePlayedDownloads = prefs[Keys.AUTO_DELETE_PLAYED] ?: true,
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            keepScreenAwakeInPlayer = prefs[Keys.KEEP_SCREEN_AWAKE] ?: false,
            themeMode = themeMode,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            showsGridView = prefs[Keys.SHOWS_GRID_VIEW] ?: false,
            navTabOrder = NavTab.parseOrder(prefs[Keys.NAV_TAB_ORDER]),
            hiddenNavTabs = NavTab.parseHidden(prefs[Keys.HIDDEN_NAV_TABS]),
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

    suspend fun setThemeMode(mode: ThemeMode) {
        context.audiumDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.audiumDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setShowsGridView(enabled: Boolean) {
        context.audiumDataStore.edit { it[Keys.SHOWS_GRID_VIEW] = enabled }
    }

    suspend fun setNavTabOrder(order: List<NavTab>) {
        val sanitized = (order + NavTab.DEFAULT_ORDER).distinct()
        context.audiumDataStore.edit {
            it[Keys.NAV_TAB_ORDER] = sanitized.joinToString(",") { tab -> tab.name }
        }
    }

    suspend fun setNavTabVisible(tab: NavTab, visible: Boolean) {
        context.audiumDataStore.edit { prefs ->
            val order = NavTab.parseOrder(prefs[Keys.NAV_TAB_ORDER])
            val hidden = NavTab.parseHidden(prefs[Keys.HIDDEN_NAV_TABS]).toMutableSet()
            if (visible) {
                hidden.remove(tab)
            } else {
                val currentlyVisibleCount = order.count { it !in hidden }
                if (currentlyVisibleCount <= NavTab.MIN_VISIBLE_TABS && tab !in hidden) {
                    return@edit
                }
                hidden.add(tab)
            }
            prefs[Keys.HIDDEN_NAV_TABS] = hidden.joinToString(",") { it.name }
        }
    }

    suspend fun resetNavTabs() {
        context.audiumDataStore.edit {
            it.remove(Keys.NAV_TAB_ORDER)
            it.remove(Keys.HIDDEN_NAV_TABS)
        }
    }
}
