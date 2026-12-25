package com.example.overlay

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.example.data.BuiltInPresets
import com.example.data.SightPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process state bridge between SightOverlayService and the Jetpack Compose UI.
 */
object SightOverlayController {

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isSightVisible = MutableStateFlow(true)
    val isSightVisible: StateFlow<Boolean> = _isSightVisible.asStateFlow()

    private val _activePreset = MutableStateFlow(BuiltInPresets.defaults()[1])
    val activePreset: StateFlow<SightPreset> = _activePreset.asStateFlow()

    private val _buttonScale = MutableStateFlow(1.0f)
    val buttonScale: StateFlow<Float> = _buttonScale.asStateFlow()

    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun setSightVisible(visible: Boolean) {
        _isSightVisible.value = visible
    }

    fun pushPreset(preset: SightPreset) {
        _activePreset.value = preset
    }

    fun pushButtonScale(scale: Float) {
        _buttonScale.value = scale.coerceIn(0.8f, 1.4f)
    }

    fun startOverlay(context: Context) {
        if (!hasOverlayPermission(context)) return
        val intent = Intent(context, SightOverlayService::class.java).apply {
            action = SightOverlayService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopOverlay(context: Context) {
        val intent = Intent(context, SightOverlayService::class.java).apply {
            action = SightOverlayService.ACTION_STOP
        }
        context.startService(intent)
    }

    fun toggleSight(context: Context) {
        val newState = !_isSightVisible.value
        _isSightVisible.value = newState
        if (_isServiceRunning.value) {
            val intent = Intent(context, SightOverlayService::class.java).apply {
                action = SightOverlayService.ACTION_SET_VISIBLE
                putExtra(SightOverlayService.EXTRA_VISIBLE, newState)
            }
            context.startService(intent)
        }
    }

    fun resetButtonPosition(context: Context) {
        if (_isServiceRunning.value) {
            val intent = Intent(context, SightOverlayService::class.java).apply {
                action = SightOverlayService.ACTION_RESET_BUTTON_POS
            }
            context.startService(intent)
        }
    }
}
