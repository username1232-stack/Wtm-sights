package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sightDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wtm_sight_preferences"
)

data class SightPrefsSnapshot(
    val lastPresetId: Long = 2L, // Panther default amber glows cleanly on dark & daylight
    val buttonOffsetX: Int = 24,
    val buttonOffsetY: Int = 220,
    val buttonScale: Float = 1.0f,
    val sightVisibleOnStart: Boolean = true,
    val backdropMode: BackdropMode = BackdropMode.RANGE
)

class SightPreferences(private val context: Context) {

    private object Keys {
        val LAST_PRESET_ID = longPreferencesKey("last_preset_id")
        val BUTTON_X = intPreferencesKey("button_offset_x")
        val BUTTON_Y = intPreferencesKey("button_offset_y")
        val BUTTON_SCALE = floatPreferencesKey("button_scale")
        val SIGHT_VISIBLE = booleanPreferencesKey("sight_visible")
        val BACKDROP_MODE = stringPreferencesKey("backdrop_mode")
    }

    val snapshot: Flow<SightPrefsSnapshot> = context.sightDataStore.data.map { prefs ->
        SightPrefsSnapshot(
            lastPresetId = prefs[Keys.LAST_PRESET_ID] ?: 2L,
            buttonOffsetX = prefs[Keys.BUTTON_X] ?: 24,
            buttonOffsetY = prefs[Keys.BUTTON_Y] ?: 220,
            buttonScale = prefs[Keys.BUTTON_SCALE] ?: 1.0f,
            sightVisibleOnStart = prefs[Keys.SIGHT_VISIBLE] ?: true,
            backdropMode = runCatching {
                BackdropMode.valueOf(prefs[Keys.BACKDROP_MODE] ?: BackdropMode.RANGE.name)
            }.getOrDefault(BackdropMode.RANGE)
        )
    }

    suspend fun getSnapshot(): SightPrefsSnapshot = snapshot.first()

    suspend fun setLastPresetId(id: Long) {
        context.sightDataStore.edit { it[Keys.LAST_PRESET_ID] = id }
    }

    suspend fun setButtonPosition(x: Int, y: Int) {
        context.sightDataStore.edit {
            it[Keys.BUTTON_X] = x
            it[Keys.BUTTON_Y] = y
        }
    }

    suspend fun setButtonScale(scale: Float) {
        context.sightDataStore.edit { it[Keys.BUTTON_SCALE] = scale.coerceIn(0.8f, 1.4f) }
    }

    suspend fun setSightVisible(visible: Boolean) {
        context.sightDataStore.edit { it[Keys.SIGHT_VISIBLE] = visible }
    }

    suspend fun setBackdropMode(mode: BackdropMode) {
        context.sightDataStore.edit { it[Keys.BACKDROP_MODE] = mode.name }
    }
}
