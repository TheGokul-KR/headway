package com.smartwheelchair.control.voice

import com.smartwheelchair.control.control.WheelchairCommand

data class VoiceResult(
    val command: WheelchairCommand?,
    val rawText: String,
    val confidence: Float? = null
)

fun parseVoiceCommand(text: String, confidence: Float?): WheelchairCommand? {
    val words = text.trim().lowercase().trimEnd('.', '!', '?').split(Regex("\\s+")).joinToString(" ")
    val command = when (words) {
        "emergency stop" -> WheelchairCommand.EMERGENCY_STOP
        "stop" -> WheelchairCommand.STOP
        "forward", "go forward" -> WheelchairCommand.FORWARD
        "left", "turn left" -> WheelchairCommand.LEFT
        "right", "turn right" -> WheelchairCommand.RIGHT
        else -> return null
    }
    if (confidence != null && confidence < 0.65f &&
        command != WheelchairCommand.STOP && command != WheelchairCommand.EMERGENCY_STOP
    ) return null
    return command
}
