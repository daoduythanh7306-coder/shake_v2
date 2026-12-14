package com.shakelab.app.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.shakelab.app.model.AccelSample
import com.shakelab.app.model.InputSource

/**
 * Đọc dữ liệu từ cảm biến gia tốc vật lý (Sensor.TYPE_ACCELEROMETER).
 * Dùng SENSOR_DELAY_GAME (~50Hz) để cân bằng độ mượt và hiệu năng trên OPPO A16.
 */
class HardwareSensorSource(
    context: Context,
    private val onSample: (AccelSample) -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var isListening = false

    val isAvailable: Boolean
        get() = accelerometer != null

    fun start() {
        if (isListening || accelerometer == null) return
        isListening = sensorManager.registerListener(
            this,
            accelerometer,
            SensorManager.SENSOR_DELAY_GAME
        )
    }

    fun stop() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val sample = AccelSample(
            x = event.values[0],
            y = event.values[1],
            z = event.values[2],
            source = InputSource.HARDWARE,
            timestampMs = System.currentTimeMillis()
        )
        onSample(sample)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Không cần xử lý thêm
    }
}
