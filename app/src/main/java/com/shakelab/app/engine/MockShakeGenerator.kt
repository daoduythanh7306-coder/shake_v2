package com.shakelab.app.engine

import com.shakelab.app.model.AccelSample
import com.shakelab.app.model.InputSource
import com.shakelab.app.model.IntensityPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Bộ phát xung giả lập rung lắc (Single Shake & Continuous Loop).
 */
class MockShakeGenerator(
    private val scope: CoroutineScope,
    private val onSample: (AccelSample) -> Unit
) {
    private var loopJob: Job? = null

    val isLooping: Boolean
        get() = loopJob?.isActive == true

    /**
     * Phát ngay 1 đỉnh xung gia tốc (mô phỏng vẩy cổ tay 1 lần),
     * sau đó trả về trạng thái nghỉ (~1.0G) sau 80ms để biểu đồ sóng nhìn rõ đỉnh xung.
     */
    fun triggerSingleShake(preset: IntensityPreset) {
        val sample = buildMockSample(preset)
        onSample(sample)
        scope.launch(Dispatchers.Default) {
            delay(80L)
            if (!isLooping) {
                emitRestingSample()
            }
        }
    }

    /**
     * Bắt đầu vòng lặp phát xung liên tục theo tần số (1 - 15 nhịp/giây).
     */
    fun startLoop(
        getPreset: () -> IntensityPreset,
        getFrequencyHz: () -> Int
    ) {
        stopLoop()
        loopJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val freq = getFrequencyHz().coerceIn(1, 15)
                val periodMs = (1000L / freq).coerceAtLeast(66L)
                val highDuration = (periodMs / 3L).coerceAtLeast(25L)
                val lowDuration = (periodMs - highDuration).coerceAtLeast(25L)

                onSample(buildMockSample(getPreset()))
                delay(highDuration)

                emitRestingSample()
                delay(lowDuration)
            }
        }
    }

    fun stopLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    private fun buildMockSample(preset: IntensityPreset): AccelSample {
        val targetG = preset.minG + Random.nextFloat() * (preset.maxG - preset.minG)
        val totalAccel = targetG * AccelSample.GRAVITY_EARTH

        // Phân bổ vector 3 trục (X, Y, Z) ngẫu nhiên trên mặt cầu bán kính totalAccel
        val theta = Random.nextDouble(0.0, 2.0 * Math.PI)
        val phi = Random.nextDouble(0.2, Math.PI - 0.2)

        val x = (totalAccel * sin(phi) * cos(theta)).toFloat()
        val y = (totalAccel * sin(phi) * sin(theta)).toFloat()
        val z = (totalAccel * cos(phi)).toFloat()

        return AccelSample(
            x = x,
            y = y,
            z = z,
            source = InputSource.MOCK,
            timestampMs = System.currentTimeMillis()
        )
    }

    private fun emitRestingSample() {
        onSample(
            AccelSample(
                x = 0f,
                y = 0f,
                z = AccelSample.GRAVITY_EARTH,
                source = InputSource.MOCK,
                timestampMs = System.currentTimeMillis()
            )
        )
    }
}
