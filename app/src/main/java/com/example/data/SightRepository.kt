package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.Flow

class SightRepository(
    private val context: Context,
    private val dao: SightDao,
    val preferences: SightPreferences
) {
    val allPresets: Flow<List<SightPreset>> = dao.observeAllPresets()
    val prefsFlow: Flow<SightPrefsSnapshot> = preferences.snapshot

    suspend fun ensureSeeded() {
        if (dao.getCount() == 0) {
            dao.insertAll(BuiltInPresets.defaults())
        }
    }

    suspend fun getLastUsedPreset(): SightPreset {
        ensureSeeded()
        val lastId = preferences.getSnapshot().lastPresetId
        return dao.getPresetById(lastId) ?: BuiltInPresets.defaults()[1]
    }

    suspend fun saveLastUsedId(id: Long) {
        preferences.setLastPresetId(id)
    }

    suspend fun insertCustomPreset(preset: SightPreset): Long {
        val clean = preset.copy(
            id = 0L,
            isBuiltIn = false,
            updatedAt = System.currentTimeMillis()
        )
        val newId = dao.insert(clean)
        preferences.setLastPresetId(newId)
        return newId
    }

    suspend fun updatePreset(preset: SightPreset) {
        dao.update(preset.copy(updatedAt = System.currentTimeMillis()))
        preferences.setLastPresetId(preset.id)
    }

    suspend fun renamePreset(preset: SightPreset, newName: String) {
        if (preset.isBuiltIn) return
        dao.update(preset.copy(name = newName.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun deletePreset(preset: SightPreset) {
        if (preset.isBuiltIn) return
        dao.deleteCustomById(preset.id)
        ImageStorageHelper.deleteImageFile(preset.imagePath)
    }

    suspend fun importReticleImage(uri: Uri): String? {
        return ImageStorageHelper.importImage(context, uri)
    }

    companion object {
        @Volatile
        private var INSTANCE: SightRepository? = null

        fun getInstance(context: Context): SightRepository {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val db = SightDatabase.getInstance(appContext)
                val prefs = SightPreferences(appContext)
                SightRepository(appContext, db.sightDao(), prefs).also { INSTANCE = it }
            }
        }
    }
}
