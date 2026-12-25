package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackdropMode
import com.example.data.BuiltInPresets
import com.example.data.ReticleStyle
import com.example.data.SightPreset
import com.example.data.SightRepository
import com.example.overlay.SightOverlayController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SightTab {
    SIGHT, EDITOR, PRESETS
}

data class SightUiState(
    val activeTab: SightTab = SightTab.SIGHT,
    val presets: List<SightPreset> = BuiltInPresets.defaults(),
    val activePreset: SightPreset = BuiltInPresets.defaults()[1],
    val editorPreset: SightPreset = BuiltInPresets.defaults()[1],
    val isDirty: Boolean = false,
    val isServiceRunning: Boolean = false,
    val isSightVisible: Boolean = true,
    val hasOverlayPermission: Boolean = false,
    val backdropMode: BackdropMode = BackdropMode.RANGE,
    val buttonScale: Float = 1.0f,
    val isImportingImage: Boolean = false,
    val userMessage: String? = null
) {
    val builtInPresets: List<SightPreset> get() = presets.filter { it.isBuiltIn }
    val customPresets: List<SightPreset> get() = presets.filter { !it.isBuiltIn }
}

private data class LocalUiSlice(
    val activeTab: SightTab = SightTab.SIGHT,
    val activePreset: SightPreset = BuiltInPresets.defaults()[1],
    val editorPreset: SightPreset = BuiltInPresets.defaults()[1],
    val isDirty: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val isImportingImage: Boolean = false,
    val userMessage: String? = null
)

class SightViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SightRepository.getInstance(application)
    private val localSlice = MutableStateFlow(
        LocalUiSlice(hasOverlayPermission = SightOverlayController.hasOverlayPermission(application))
    )

    val uiState: StateFlow<SightUiState> = combine(
        localSlice,
        repository.allPresets,
        repository.prefsFlow,
        SightOverlayController.isServiceRunning,
        SightOverlayController.isSightVisible
    ) { local, presets, prefs, running, visible ->
        SightUiState(
            activeTab = local.activeTab,
            presets = if (presets.isEmpty()) BuiltInPresets.defaults() else presets,
            activePreset = local.activePreset,
            editorPreset = local.editorPreset,
            isDirty = local.isDirty,
            isServiceRunning = running,
            isSightVisible = visible,
            hasOverlayPermission = local.hasOverlayPermission,
            backdropMode = prefs.backdropMode,
            buttonScale = prefs.buttonScale,
            isImportingImage = local.isImportingImage,
            userMessage = local.userMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SightUiState(
            hasOverlayPermission = SightOverlayController.hasOverlayPermission(application)
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val last = repository.getLastUsedPreset()
            val prefs = repository.preferences.getSnapshot()
            SightOverlayController.pushPreset(last)
            SightOverlayController.pushButtonScale(prefs.buttonScale)
            if (!SightOverlayController.isServiceRunning.value) {
                SightOverlayController.setSightVisible(prefs.sightVisibleOnStart)
            }
            localSlice.value = localSlice.value.copy(
                activePreset = last,
                editorPreset = last,
                isDirty = false
            )
        }
    }

    fun selectTab(tab: SightTab) {
        localSlice.value = localSlice.value.copy(activeTab = tab)
    }

    fun refreshOverlayPermission() {
        val granted = SightOverlayController.hasOverlayPermission(getApplication())
        localSlice.value = localSlice.value.copy(hasOverlayPermission = granted)
    }

    fun setBackdropMode(mode: BackdropMode) {
        viewModelScope.launch { repository.preferences.setBackdropMode(mode) }
    }

    fun setButtonScale(scale: Float) {
        val clamped = scale.coerceIn(0.8f, 1.4f)
        SightOverlayController.pushButtonScale(clamped)
        viewModelScope.launch { repository.preferences.setButtonScale(clamped) }
    }

    fun selectPreset(preset: SightPreset, openEditor: Boolean = false) {
        SightOverlayController.pushPreset(preset)
        localSlice.value = localSlice.value.copy(
            activePreset = preset,
            editorPreset = preset,
            isDirty = false,
            activeTab = if (openEditor) SightTab.EDITOR else localSlice.value.activeTab
        )
        viewModelScope.launch {
            repository.saveLastUsedId(preset.id)
        }
    }

    fun updateEditorPreset(transform: (SightPreset) -> SightPreset) {
        val updated = transform(localSlice.value.editorPreset)
        localSlice.value = localSlice.value.copy(
            editorPreset = updated,
            activePreset = updated,
            isDirty = true
        )
        // Push immediately so active floating overlay reflects slider changes in real time
        SightOverlayController.pushPreset(updated)
    }

    fun saveChangesToCurrentPreset() {
        val draft = localSlice.value.editorPreset
        if (draft.isBuiltIn) {
            // Built-ins shouldn't be overwritten directly; caller opens Save As dialog
            return
        }
        viewModelScope.launch {
            repository.updatePreset(draft)
            localSlice.value = localSlice.value.copy(
                activePreset = draft,
                editorPreset = draft,
                isDirty = false,
                userMessage = "Saved “${draft.name}”"
            )
        }
    }

    fun saveAsNewPreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val draft = localSlice.value.editorPreset.copy(name = trimmed)
        viewModelScope.launch {
            val newId = repository.insertCustomPreset(draft)
            val saved = draft.copy(id = newId, isBuiltIn = false)
            SightOverlayController.pushPreset(saved)
            localSlice.value = localSlice.value.copy(
                activePreset = saved,
                editorPreset = saved,
                isDirty = false,
                userMessage = "Created preset “$trimmed”"
            )
        }
    }

    fun duplicatePreset(preset: SightPreset) {
        val copyName = "${preset.name} Copy".take(28)
        viewModelScope.launch {
            val newId = repository.insertCustomPreset(preset.copy(name = copyName))
            val saved = preset.copy(id = newId, name = copyName, isBuiltIn = false)
            SightOverlayController.pushPreset(saved)
            localSlice.value = localSlice.value.copy(
                activePreset = saved,
                editorPreset = saved,
                isDirty = false,
                userMessage = "Duplicated as “$copyName”"
            )
        }
    }

    fun renamePreset(preset: SightPreset, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || preset.isBuiltIn) return
        viewModelScope.launch {
            repository.renamePreset(preset, trimmed)
            val curActive = localSlice.value.activePreset
            val curEditor = localSlice.value.editorPreset
            localSlice.value = localSlice.value.copy(
                activePreset = if (curActive.id == preset.id) curActive.copy(name = trimmed) else curActive,
                editorPreset = if (curEditor.id == preset.id) curEditor.copy(name = trimmed) else curEditor,
                userMessage = "Renamed to “$trimmed”"
            )
        }
    }

    fun deletePreset(preset: SightPreset) {
        if (preset.isBuiltIn) return
        viewModelScope.launch {
            repository.deletePreset(preset)
            if (localSlice.value.activePreset.id == preset.id) {
                val fallback = BuiltInPresets.defaults()[1]
                repository.saveLastUsedId(fallback.id)
                SightOverlayController.pushPreset(fallback)
                localSlice.value = localSlice.value.copy(
                    activePreset = fallback,
                    editorPreset = fallback,
                    isDirty = false,
                    userMessage = "Deleted “${preset.name}”"
                )
            } else {
                localSlice.value = localSlice.value.copy(userMessage = "Deleted “${preset.name}”")
            }
        }
    }

    fun importImage(uri: Uri) {
        localSlice.value = localSlice.value.copy(isImportingImage = true)
        viewModelScope.launch {
            val savedPath = repository.importReticleImage(uri)
            if (savedPath != null) {
                val updated = localSlice.value.editorPreset.copy(
                    style = ReticleStyle.IMAGE.name,
                    imagePath = savedPath,
                    opacity = localSlice.value.editorPreset.opacity.coerceAtLeast(0.75f),
                    showCenterDot = false
                )
                SightOverlayController.pushPreset(updated)
                localSlice.value = localSlice.value.copy(
                    editorPreset = updated,
                    activePreset = updated,
                    isDirty = true,
                    isImportingImage = false,
                    userMessage = "Image imported as active reticle"
                )
            } else {
                localSlice.value = localSlice.value.copy(
                    isImportingImage = false,
                    userMessage = "Could not import selected image. Try PNG, JPG, or WEBP."
                )
            }
        }
    }

    fun clearImportedImage() {
        updateEditorPreset {
            it.copy(
                style = ReticleStyle.PANTHER.name,
                imagePath = null,
                showCenterDot = true
            )
        }
    }

    fun startOverlay() {
        val ctx = getApplication<Application>()
        if (!SightOverlayController.hasOverlayPermission(ctx)) {
            refreshOverlayPermission()
            return
        }
        SightOverlayController.pushPreset(localSlice.value.activePreset)
        SightOverlayController.startOverlay(ctx)
    }

    fun stopOverlay() {
        SightOverlayController.stopOverlay(getApplication())
    }

    fun toggleSightVisibility() {
        SightOverlayController.toggleSight(getApplication())
        viewModelScope.launch {
            repository.preferences.setSightVisible(SightOverlayController.isSightVisible.value)
        }
    }

    fun resetFloatingButtonPosition() {
        SightOverlayController.resetButtonPosition(getApplication())
        localSlice.value = localSlice.value.copy(userMessage = "Toggle button position reset")
    }

    fun startNewCustomSight() {
        val fresh = SightPreset(
            id = 0L,
            name = "Custom Sight",
            style = ReticleStyle.CHEVRON_MIL.name,
            colorArgb = 0xFF39D9FF.toInt(),
            opacity = 0.92f,
            thicknessDp = 1.6f,
            scale = 1.0f,
            showCenterDot = true,
            centerDotSizeDp = 2.4f,
            showRangeMarkings = true,
            showWindageScale = true,
            isBuiltIn = false
        )
        SightOverlayController.pushPreset(fresh)
        localSlice.value = localSlice.value.copy(
            activePreset = fresh,
            editorPreset = fresh,
            isDirty = true,
            activeTab = SightTab.EDITOR
        )
    }

    fun consumeMessage() {
        localSlice.value = localSlice.value.copy(userMessage = null)
    }
}
