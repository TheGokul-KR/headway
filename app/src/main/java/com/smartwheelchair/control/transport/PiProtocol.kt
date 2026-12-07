package com.smartwheelchair.control.transport

import org.json.JSONObject
import org.json.JSONTokener

/** Recovered v1 bridge contract. The published app uses hello and telemetry only. */
object PiProtocol {
    const val VERSION = 1
    const val DEFAULT_PORT = 8765
    const val MAX_LINE_LENGTH = 4096

    fun hello(timestampMillis: Long): String = JSONObject()
        .put("type", "hello")
        .put("device", "android")
        .put("app", "SmartWheelchair")
        .put("protocolVersion", VERSION)
        .put("timestamp", timestampMillis)
        .toString()

    fun parseTelemetry(line: String): PiTelemetry? {
        if (line.length > MAX_LINE_LENGTH) return null
        val json = runCatching {
            val input = JSONTokener(line)
            val message = input.nextValue() as? JSONObject ?: return null
            if (input.nextClean() != '\u0000') return null
            message
        }.getOrNull() ?: return null
        if (json.opt("type") != "telemetry") return null
        if (json.has("protocolVersion") && json.nonNegativeInt("protocolVersion") != VERSION) {
            return null
        }
        val telemetry = PiTelemetry(
            batteryPercent = json.nonNegativeInt("battery")?.takeIf { it <= 100 },
            leftDistanceCm = json.nonNegativeInt("leftDistance"),
            centerDistanceCm = json.nonNegativeInt("centerDistance"),
            rightDistanceCm = json.nonNegativeInt("rightDistance"),
            movement = json.knownState("movement", movements),
            safetyState = json.knownState("safetyState", safetyStates),
            esp32Connected = json.opt("esp32Connected") as? Boolean
        )
        return telemetry.takeUnless { it == PiTelemetry() }
    }

    private fun JSONObject.nonNegativeInt(field: String): Int? = when (val value = opt(field)) {
        is Int -> value.takeIf { it >= 0 }
        is Long -> value.takeIf { it in 0..Int.MAX_VALUE.toLong() }?.toInt()
        else -> null
    }

    private fun JSONObject.knownState(field: String, states: Set<String>): String? =
        (opt(field) as? String)?.trim()?.uppercase()?.takeIf { it in states }

    private val movements = setOf("STOP", "FORWARD", "LEFT", "RIGHT", "REVERSE")
    private val safetyStates = setOf(
        "CLEAR", "STOP", "OBSTACLE", "EMERGENCY_STOP", "COMMUNICATION_FAULT"
    )
}
