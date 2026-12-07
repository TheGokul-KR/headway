package com.smartwheelchair.control.headpose

import com.smartwheelchair.control.control.WheelchairCommand
import com.smartwheelchair.control.control.WheelchairCommand.*

data class HeadCommandResult(val command: WheelchairCommand, val guidance: String)

/** Converts stable head-pose transitions into requests for the demo session. */
class HeadCommandArbiter {
    private var pose = HeadPoseState.UNKNOWN
    private var since = 0L
    private var forwardLatched = false

    fun update(state: HeadPoseState, now: Long): HeadCommandResult {
        if (pose != state) {
            pose = state
            since = now
        }
        val elapsed = now - since
        return when (state) {
            HeadPoseState.CENTER -> atRest()
            HeadPoseState.UP -> {
                if (elapsed >= 2_000) forwardLatched = true
                if (forwardLatched) atRest() else HeadCommandResult(HOLD, "Hold up to request forward")
            }
            HeadPoseState.DOWN -> {
                if (elapsed >= 300) {
                    forwardLatched = false
                    HeadCommandResult(STOP, "Stop requested")
                } else HeadCommandResult(HOLD, "Hold down to stop")
            }
            HeadPoseState.LEFT -> turn(LEFT, elapsed)
            HeadPoseState.RIGHT -> turn(RIGHT, elapsed)
            HeadPoseState.UNKNOWN -> {
                if (elapsed >= 700) {
                    forwardLatched = false
                    HeadCommandResult(STOP, "Tracking lost")
                } else HeadCommandResult(HOLD, "Finding a single face")
            }
        }
    }

    fun reset() {
        pose = HeadPoseState.UNKNOWN
        since = 0
        forwardLatched = false
    }

    private fun atRest() = if (forwardLatched) {
        HeadCommandResult(FORWARD, "Forward held")
    } else {
        HeadCommandResult(HOLD, "Neutral")
    }

    private fun turn(direction: WheelchairCommand, elapsed: Long) = when {
        elapsed < 1_500 -> HeadCommandResult(atRest().command, "Hold ${direction.label.lowercase()} to turn")
        elapsed < 2_000 -> HeadCommandResult(direction, "Turn requested")
        else -> atRest()
    }
}
