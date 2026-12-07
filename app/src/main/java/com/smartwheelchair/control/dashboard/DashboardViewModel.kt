package com.smartwheelchair.control.dashboard

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartwheelchair.control.control.DemoScenario
import com.smartwheelchair.control.control.DemoSession
import com.smartwheelchair.control.control.WheelchairCommand
import com.smartwheelchair.control.headpose.HeadNeutral
import com.smartwheelchair.control.headpose.HeadPoseResult
import com.smartwheelchair.control.headpose.HeadPoseState
import com.smartwheelchair.control.headpose.HeadSensitivity
import com.smartwheelchair.control.transport.PiConnectionManager
import com.smartwheelchair.control.transport.PiEndpoint
import com.smartwheelchair.control.transport.PiProtocol
import com.smartwheelchair.control.voice.VoiceResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = app.getSharedPreferences("headway_connection", Application.MODE_PRIVATE)
    private val pi = PiConnectionManager(viewModelScope)
    private val demo = DemoSession()
    private val mutableState = MutableStateFlow(
        DashboardUiState(
            savedHost = settings.getString("host", "").orEmpty(),
            savedPort = settings.getString("port", PiProtocol.DEFAULT_PORT.toString()).orEmpty(),
            sensitivity = HeadSensitivity.entries.firstOrNull {
                it.name == settings.getString("sensitivity", null)
            } ?: HeadSensitivity.BALANCED
        )
    )
    val state = mutableState.asStateFlow()
    val connection = pi.connection

    private var stableSince: Long? = null
    private var poseAt = 0L

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(100)
                val now = SystemClock.elapsedRealtime()
                if (mutableState.value.pose != null && now - poseAt > 900) {
                    mutableState.update { it.copy(pose = null, canCalibrate = false) }
                    stableSince = null
                }
                demo.update(now)
                publishDemo()
            }
        }
    }

    fun selectMode(mode: AppMode) {
        if (mode == mutableState.value.mode) return
        pi.disconnect()
        endDemo()
        mutableState.update { it.copy(mode = mode, lastVoice = null) }
    }

    fun connect(endpoint: PiEndpoint): Boolean {
        if (mutableState.value.mode != AppMode.TELEMETRY) return false
        settings.edit().putString("host", endpoint.host).putString("port", endpoint.port.toString()).apply()
        mutableState.update { it.copy(savedHost = endpoint.host, savedPort = endpoint.port.toString()) }
        pi.connect(endpoint)
        return true
    }

    fun reconnect() {
        val current = mutableState.value
        PiEndpoint.parse(current.savedHost, current.savedPort)?.let { connect(it) }
    }

    fun disconnect() = pi.disconnect()

    fun showCamera(feed: CameraFeed) {
        if (feed == mutableState.value.camera) return
        if (demo.state.active) endDemo("Camera changed. Start a new practice session.")
        stableSince = null
        mutableState.update {
            it.copy(
                camera = feed, cameraNote = if (feed == CameraFeed.OFF) "Camera off" else "Opening camera…",
                pose = null, canCalibrate = false, calibrationNote = null
            )
        }
    }

    fun onCameraNote(note: String) {
        mutableState.update { it.copy(cameraNote = note) }
    }

    fun onHeadPose(pose: HeadPoseResult) {
        val current = mutableState.value
        if (current.camera != CameraFeed.FRONT) return
        val now = SystemClock.elapsedRealtime()
        val previous = current.pose
        poseAt = now
        val valid = pose.state != HeadPoseState.UNKNOWN
        val steady = valid && previous != null && previous.state != HeadPoseState.UNKNOWN &&
            abs(pose.yawDeg - previous.yawDeg) <= 2 &&
            abs(pose.pitchDeg - previous.pitchDeg) <= 2
        stableSince = if (steady) stableSince ?: now else null
        mutableState.update {
            it.copy(pose = pose, canCalibrate = stableSince?.let { start -> now - start >= 500 } == true)
        }
        if (current.mode == AppMode.DEMO) {
            demo.head(pose.state, now)
            publishDemo()
        }
    }

    fun calibrate() {
        val current = mutableState.value
        val pose = current.pose ?: return
        if (!current.canCalibrate || SystemClock.elapsedRealtime() - poseAt > 500) return
        if (demo.state.active) endDemo("Calibrated. Start a new practice session.")
        mutableState.update {
            it.copy(neutral = HeadNeutral(pose.yawDeg, pose.pitchDeg), calibrationNote = "Neutral saved for this run")
        }
    }

    fun setSensitivity(sensitivity: HeadSensitivity) {
        if (sensitivity == mutableState.value.sensitivity) return
        endDemo("Sensitivity changed. Start a new practice session.")
        settings.edit().putString("sensitivity", sensitivity.name).apply()
        mutableState.update { it.copy(sensitivity = sensitivity) }
    }

    fun selectScenario(scenario: DemoScenario) {
        if (mutableState.value.mode != AppMode.DEMO) return
        demo.scenario(scenario, SystemClock.elapsedRealtime())
        publishDemo()
    }

    fun startDemo() {
        if (mutableState.value.mode != AppMode.DEMO) return
        demo.start()
        mutableState.update { it.copy(lastVoice = null) }
        publishDemo()
    }

    fun onVoiceState(status: String) {
        mutableState.update { it.copy(voiceState = status) }
    }

    fun onVoiceResult(result: VoiceResult) {
        val command = result.command ?: return
        if (!mutableState.value.microphoneEnabled) return
        mutableState.update { it.copy(lastVoice = result) }
        if (mutableState.value.mode == AppMode.DEMO && demo.state.active) {
            demo.voice(command, SystemClock.elapsedRealtime())
            publishDemo()
        }
    }

    fun sampleVoice(command: WheelchairCommand) {
        if (mutableState.value.mode != AppMode.DEMO || !demo.state.active) return
        mutableState.update { it.copy(lastVoice = VoiceResult(command, command.label)) }
        demo.voice(command, SystemClock.elapsedRealtime())
        publishDemo()
    }

    fun setMicrophoneEnabled(enabled: Boolean) {
        mutableState.update { it.copy(microphoneEnabled = enabled, lastVoice = null) }
    }

    fun emergencyStop() {
        if (mutableState.value.mode != AppMode.DEMO) return
        demo.emergencyStop(SystemClock.elapsedRealtime())
        publishDemo()
    }

    fun resetDemoStop() {
        if (mutableState.value.mode != AppMode.DEMO) return
        demo.resetEmergencyStop(SystemClock.elapsedRealtime())
        publishDemo()
    }

    fun endDemo(status: String = "Practice session ended") {
        if (!demo.state.active) return
        demo.end(status, SystemClock.elapsedRealtime())
        publishDemo()
    }

    fun leaveDashboard() {
        endDemo()
        stableSince = null
        mutableState.update {
            it.copy(cameraNote = if (it.camera == CameraFeed.OFF) "Camera off" else "Opening camera…",
                pose = null, canCalibrate = false, calibrationNote = null,
                voiceState = "Microphone paused", lastVoice = null)
        }
    }

    private fun publishDemo() {
        mutableState.update { it.copy(demo = demo.state) }
    }

    override fun onCleared() {
        pi.disconnect()
        super.onCleared()
    }
}
