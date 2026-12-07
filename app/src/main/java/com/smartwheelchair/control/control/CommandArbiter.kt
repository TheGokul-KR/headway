package com.smartwheelchair.control.control

/** The demonstration uses this decision only for simulated requests. */
class CommandArbiter {
    private var voice = WheelchairCommand.HOLD
    private var voiceAt = 0L

    fun updateVoice(command: WheelchairCommand, now: Long) {
        voice = command
        voiceAt = now
    }

    fun decide(head: WheelchairCommand, safety: ControlSafety, now: Long): WheelchairCommand =
        when {
            safety.physicalStop -> WheelchairCommand.EMERGENCY_STOP
            safety.hardwareFault -> WheelchairCommand.STOP
            safety.appStop -> WheelchairCommand.EMERGENCY_STOP
            safety.obstacle -> WheelchairCommand.STOP
            voice == WheelchairCommand.STOP && voiceIsFresh(now) -> WheelchairCommand.STOP
            head == WheelchairCommand.STOP -> WheelchairCommand.STOP
            voice != WheelchairCommand.HOLD && voiceIsFresh(now) -> voice
            else -> head
        }

    fun reset() {
        voice = WheelchairCommand.HOLD
        voiceAt = 0
    }

    private fun voiceIsFresh(now: Long) = now - voiceAt in 0..900L
}

data class ControlSafety(
    val physicalStop: Boolean = false,
    val hardwareFault: Boolean = false,
    val appStop: Boolean = false,
    val obstacle: Boolean = false
)
