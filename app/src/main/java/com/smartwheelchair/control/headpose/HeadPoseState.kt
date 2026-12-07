package com.smartwheelchair.control.headpose

/** Raw head position, per spec section 6. UNKNOWN also covers "face lost". */
enum class HeadPoseState { CENTER, LEFT, RIGHT, UP, DOWN, UNKNOWN }

/**
 * One analyzed frame's head pose. [yawDeg]/[pitchDeg] are the smoothed angles
 * in degrees — surfaced mainly for on-screen debug/tuning, since the exact
 * thresholds and sign conventions may need adjusting per-device.
 */
data class HeadPoseResult(
    val state: HeadPoseState,
    val yawDeg: Float,
    val pitchDeg: Float
)
