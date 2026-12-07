package com.smartwheelchair.control.transport

data class PiTelemetry(
    val batteryPercent: Int? = null,
    val leftDistanceCm: Int? = null,
    val centerDistanceCm: Int? = null,
    val rightDistanceCm: Int? = null,
    val movement: String? = null,
    val safetyState: String? = null,
    val esp32Connected: Boolean? = null
)
