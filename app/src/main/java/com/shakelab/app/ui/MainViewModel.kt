package com.shakelab.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shakelab.app.engine.HardwareSensorSource
import com.shakelab.app.engine.MockShakeGenerator
import com.shakelab.app.engine.ShakeDetectorEngine
import com.shakelab.app.model.IntensityPreset
import com.shakelab.app.model.ShakeConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val engine = ShakeDetectorEngine()

    private val hardwareSource = HardwareSensorSource(application) { sample ->
        if (_config.value.hardwareSensorEnabled) {
            engine.processSample(sample)
        }
    }

    private val mockGenerator = MockShakeGenerator(viewModelScope) { sample ->
        engine.processSample(sample)
    }

    private val _config = MutableStateFlow(ShakeConfig())
    val config: StateFlow<ShakeConfig> = _config.asStateFlow()

    private val _isLoopRunning = MutableStateFlow(false)
    val isLoopRunning: StateFlow<Boolean> = _isLoopRunning.asStateFlow()

    val isHardwareSensorAvailable: Boolean
        get() = hardwareSource.isAvailable

    fun onResumeSensors() {
        if (_config.value.hardwareSensorEnabled) {
            hardwareSource.start()
        }
    }

    fun onPauseSensors() {
        hardwareSource.stop()
    }

    fun setHardwareSensorEnabled(enabled: Boolean) {
        updateConfig { it.copy(hardwareSensorEnabled = enabled) }
        if (enabled) hardwareSource.start() else hardwareSource.stop()
    }

    fun setThresholdG(threshold: Float) {
        updateConfig { it.copy(thresholdG = threshold) }
    }

    fun setDebounceMs(debounceMs: Long) {
        updateConfig { it.copy(debounceMs = debounceMs) }
    }

    fun setLoopFrequencyHz(freqHz: Int) {
        updateConfig { it.copy(loopFrequencyHz = freqHz.coerceIn(1, 15)) }
    }

    fun setIntensityPreset(preset: IntensityPreset) {
        updateConfig { it.copy(intensityPreset = preset) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        updateConfig { it.copy(hapticEnabled = enabled) }
    }

    fun triggerSingleMockShake() {
        mockGenerator.triggerSingleShake(_config.value.intensityPreset)
    }

    fun toggleContinuousLoop() {
        if (_isLoopRunning.value) {
            mockGenerator.stopLoop()
            _isLoopRunning.value = false
        } else {
            mockGenerator.startLoop(
                getPreset = { _config.value.intensityPreset },
                getFrequencyHz = { _config.value.loopFrequencyHz }
            )
            _isLoopRunning.value = true
        }
    }

    fun resetLogs() {
        engine.reset()
    }

    fun buildCsvExport(): String {
        val sb = StringBuilder()
        sb.appendLine("ID,Timestamp,Source,G_Force")
        engine.history.value.reversed().forEach { ev ->
            sb.appendLine(
                "${ev.id},${ev.timestampFormatted},${ev.source.label},${
                    String.format(Locale.US, "%.2f", ev.gForce)
                }"
            )
        }
        return sb.toString()
    }

    private fun updateConfig(transform: (ShakeConfig) -> ShakeConfig) {
        val updated = transform(_config.value)
        _config.value = updated
        engine.config = updated
    }

    override fun onCleared() {
        super.onCleared()
        hardwareSource.stop()
        mockGenerator.stopLoop()
    }
}
