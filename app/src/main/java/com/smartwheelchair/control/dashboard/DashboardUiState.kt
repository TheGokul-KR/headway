package com.smartwheelchair.control.dashboard

import com.smartwheelchair.control.control.DemoState
import com.smartwheelchair.control.headpose.HeadNeutral
import com.smartwheelchair.control.headpose.HeadPoseResult
import com.smartwheelchair.control.headpose.HeadSensitivity
import com.smartwheelchair.control.transport.PiProtocol
import com.smartwheelchair.control.voice.VoiceResult

enum class AppMode { TELEMETRY, DEMO }

enum class CameraFeed(val title: String) { OFF("Camera off"), FRONT("Front camera"), REAR("Rear camera") }

data class DashboardUiState(
    val mode: AppMode = AppMode.TELEMETRY,
    val savedHost: String = "",
    val savedPort: String = PiProtocol.DEFAULT_PORT.toString(),
    val demo: DemoState = DemoState(),
    val camera: CameraFeed = CameraFeed.FRONT,
    val cameraNote: String = "Opening camera…",
    val pose: HeadPoseResult? = null,
    val neutral: HeadNeutral = HeadNeutral(),
    val sensitivity: HeadSensitivity = HeadSensitivity.BALANCED,
    val canCalibrate: Boolean = false,
    val calibrationNote: String? = null,
    val microphoneEnabled: Boolean = true,
    val voiceState: String = "Microphone paused",
    val lastVoice: VoiceResult? = null
)
