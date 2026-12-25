package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "novatv_player_prefs"
)

data class PlayerPreferences(
    val liveStreamFormat: String = "m3u8", // "m3u8" or "ts"
    val autoFallbackFormat: Boolean = true,
    val preferHardwareDecoder: Boolean = true,
    val defaultUserAgent: String = DEFAULT_IPTV_USER_AGENT,
    val liveGridLayout: Boolean = false
) {
    companion object {
        const val DEFAULT_IPTV_USER_AGENT = "NovaTV/1.0 (Linux; Android) ExoPlayer"
    }
}

class PlayerPreferencesStore(private val context: Context) {
    private object Keys {
        val LIVE_STREAM_FORMAT = stringPreferencesKey("live_stream_format")
        val AUTO_FALLBACK = booleanPreferencesKey("auto_fallback")
        val HARDWARE_DECODER = booleanPreferencesKey("hardware_decoder")
        val DEFAULT_USER_AGENT = stringPreferencesKey("default_user_agent")
        val LIVE_GRID_LAYOUT = booleanPreferencesKey("live_grid_layout")
    }

    val preferences: Flow<PlayerPreferences> = context.playerPrefsDataStore.data.map { prefs ->
        PlayerPreferences(
            liveStreamFormat = prefs[Keys.LIVE_STREAM_FORMAT] ?: "m3u8",
            autoFallbackFormat = prefs[Keys.AUTO_FALLBACK] ?: true,
            preferHardwareDecoder = prefs[Keys.HARDWARE_DECODER] ?: true,
            defaultUserAgent = prefs[Keys.DEFAULT_USER_AGENT]
                ?.takeIf { it.isNotBlank() }
                ?: PlayerPreferences.DEFAULT_IPTV_USER_AGENT,
            liveGridLayout = prefs[Keys.LIVE_GRID_LAYOUT] ?: false
        )
    }

    suspend fun setLiveStreamFormat(format: String) {
        val sanitized = if (format == "ts") "ts" else "m3u8"
        context.playerPrefsDataStore.edit { it[Keys.LIVE_STREAM_FORMAT] = sanitized }
    }

    suspend fun setAutoFallbackFormat(enabled: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.AUTO_FALLBACK] = enabled }
    }

    suspend fun setPreferHardwareDecoder(enabled: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.HARDWARE_DECODER] = enabled }
    }

    suspend fun setDefaultUserAgent(userAgent: String) {
        context.playerPrefsDataStore.edit {
            it[Keys.DEFAULT_USER_AGENT] = userAgent.trim()
                .ifBlank { PlayerPreferences.DEFAULT_IPTV_USER_AGENT }
        }
    }

    suspend fun setLiveGridLayout(grid: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.LIVE_GRID_LAYOUT] = grid }
    }
}
