package com.shakelab.app.model

import kotlin.math.sqrt

enum class InputSource(val label: String) {
    HARDWARE("THẬT"),
    MOCK("GIẢ LẬP")
}

enum class IntensityPreset(
    val label: String,
    val minG: Float,
    val maxG: Float
) {
    LIGHT("Nhẹ (1.5-2.0G)", 1.55f, 1.95f),
    MEDIUM("Vừa (2.5-3.0G)", 2.55f, 2.95f),
    HARD("Mạnh (>3.5G)", 3.60f, 4.60f)
}

data class AccelSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val source: InputSource,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val gForce: Float
        get() {
            val gX = x / GRAVITY_EARTH
            val gY = y / GRAVITY_EARTH
            val gZ = z / GRAVITY_EARTH
            return sqrt(gX * gX + gY * gY + gZ * gZ)
        }

    companion object {
        const val GRAVITY_EARTH = 9.80665f
    }
}

data class ShakeEvent(
    val id: Int,
    val timestampMs: Long,
    val timestampFormatted: String,
    val source: InputSource,
    val gForce: Float
)

data class ShakeConfig(
    val hardwareSensorEnabled: Boolean = true,
    val thresholdG: Float = 2.5f,
    val debounceMs: Long = 500L,
    val loopFrequencyHz: Int = 3,
    val intensityPreset: IntensityPreset = IntensityPreset.MEDIUM,
    val hapticEnabled: Boolean = true
)
