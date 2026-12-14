package com.shakelab.app.engine

import com.shakelab.app.model.AccelSample
import com.shakelab.app.model.ShakeConfig
import com.shakelab.app.model.ShakeEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Bộ xử lý trung tâm: Hợp nhất cả dữ liệu từ Cảm biến thật và Bộ phát xung giả lập
 * đi qua chung một thuật toán lọc Ngưỡng G-Force + Thời gian chống dội (Debounce).
 */
class ShakeDetectorEngine {

    private val timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
    private val eventCounter = AtomicInteger(0)

    @Volatile
    private var lastShakeTimestampMs: Long = 0L

    @Volatile
    var config: ShakeConfig = ShakeConfig()

    private val _latestSample = MutableStateFlow(
        AccelSample(0f, 0f, AccelSample.GRAVITY_EARTH, com.shakelab.app.model.InputSource.HARDWARE)
    )
    val latestSample: StateFlow<AccelSample> = _latestSample.asStateFlow()

    private val _shakeEvents = MutableSharedFlow<ShakeEvent>(extraBufferCapacity = 32)
    val shakeEvents: SharedFlow<ShakeEvent> = _shakeEvents.asSharedFlow()

    private val _shakeCount = MutableStateFlow(0)
    val shakeCount: StateFlow<Int> = _shakeCount.asStateFlow()

    private val _history = MutableStateFlow<List<ShakeEvent>>(emptyList())
    val history: StateFlow<List<ShakeEvent>> = _history.asStateFlow()

    fun processSample(sample: AccelSample) {
        _latestSample.value = sample

        val gForce = sample.gForce
        val currentConfig = config
        if (gForce >= currentConfig.thresholdG) {
            val now = sample.timestampMs
            if (now - lastShakeTimestampMs >= currentConfig.debounceMs) {
                lastShakeTimestampMs = now
                val count = eventCounter.incrementAndGet()
                val event = ShakeEvent(
                    id = count,
                    timestampMs = now,
                    timestampFormatted = timeFormatter.format(Date(now)),
                    source = sample.source,
                    gForce = gForce
                )
                _shakeCount.value = count
                // Giữ tối đa 500 bản ghi gần nhất để tối ưu RAM trên máy 4GB
                val updatedList = (listOf(event) + _history.value).take(500)
                _history.value = updatedList
                _shakeEvents.tryEmit(event)
            }
        }
    }

    fun reset() {
        eventCounter.set(0)
        lastShakeTimestampMs = 0L
        _shakeCount.value = 0
        _history.value = emptyList()
    }
}
