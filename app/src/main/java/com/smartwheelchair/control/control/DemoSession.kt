package com.smartwheelchair.control.control

import com.smartwheelchair.control.headpose.HeadCommandArbiter
import com.smartwheelchair.control.headpose.HeadPoseState

enum class DemoScenario(
    val title: String,
    val distances: List<Int?>,
    val zoneNames: List<String>,
    val safety: ControlSafety = ControlSafety(),
    val online: Boolean = true
) {
    CLEAR("Clear path", listOf(125, 140, 118), listOf("Clear", "Clear", "Clear")),
    NEAR("Object nearby", listOf(125, 68, 120), listOf("Clear", "Warning", "Clear")),
    BLOCKED("Path blocked", listOf(103, 29, 115), listOf("Clear", "Obstacle", "Clear"),
        ControlSafety(obstacle = true)),
    FAULT("Sensor fault", listOf(106, null, 128), listOf("Clear", "Unavailable", "Clear"),
        ControlSafety(hardwareFault = true)),
    OFFLINE("Bridge offline", listOf(null, null, null), listOf("Unknown", "Unknown", "Unknown"),
        ControlSafety(hardwareFault = true), online = false),
    PHYSICAL_STOP("Physical stop", listOf(125, 140, 118), listOf("Clear", "Clear", "Clear"),
        ControlSafety(physicalStop = true));

    val permitsControl: Boolean
        get() = safety == ControlSafety()
}

data class DemoState(
    val scenario: DemoScenario = DemoScenario.CLEAR,
    val active: Boolean = false,
    val appStop: Boolean = false,
    val command: WheelchairCommand = WheelchairCommand.HOLD,
    val status: String = "Practice session inactive"
) {
    val canStart: Boolean get() = scenario.permitsControl && !appStop && !active
}

/** In-memory simulation. This type has no Android, socket, or Pi dependency. */
class DemoSession {
    private val head = HeadCommandArbiter()
    private val arbiter = CommandArbiter()
    private var headIntent = WheelchairCommand.HOLD
    private var headFrameAt: Long? = null

    var state = DemoState()
        private set

    fun scenario(scenario: DemoScenario, now: Long) {
        state = state.copy(scenario = scenario)
        if (!scenario.permitsControl) end(scenario.title, now)
        else if (!state.active) end("Start a new practice session", now)
    }

    fun start() {
        if (!state.canStart) return
        clearInput()
        state = state.copy(active = true, command = WheelchairCommand.HOLD, status = "Waiting for input")
    }

    fun head(pose: HeadPoseState, now: Long) {
        if (!state.active) return
        val previousFrame = headFrameAt
        if (previousFrame != null && now - previousFrame >= FRAME_TIMEOUT_MS) {
            end("Camera frames lost", now)
            return
        }
        headFrameAt = now
        val next = head.update(pose, now)
        if (next.command == WheelchairCommand.STOP) arbiter.reset()
        headIntent = next.command
        updateIntent(next.guidance, now)
    }

    fun voice(command: WheelchairCommand, now: Long) {
        if (!state.active) return
        if (command == WheelchairCommand.EMERGENCY_STOP) {
            emergencyStop(now)
            return
        }
        if (command == WheelchairCommand.STOP) {
            head.reset()
            headIntent = WheelchairCommand.HOLD
        }
        arbiter.updateVoice(command, now)
        updateIntent("Voice: ${command.label}", now)
    }

    fun update(now: Long) {
        if (!state.active) return
        val last = headFrameAt
        if (last != null && now - last >= FRAME_TIMEOUT_MS) {
            end("Camera frames lost", now)
        } else {
            updateIntent(state.status, now)
        }
    }

    fun emergencyStop(now: Long) {
        state = state.copy(appStop = true)
        end("Simulated emergency stop active", now)
    }

    fun resetEmergencyStop(now: Long) {
        state = state.copy(appStop = false)
        end("Start a new practice session", now)
    }

    fun end(status: String, now: Long) {
        clearInput()
        val decision = arbiter.decide(WheelchairCommand.STOP, safety(), now)
        state = state.copy(active = false, command = decision, status = status)
    }

    private fun safety(): ControlSafety = state.scenario.safety.copy(appStop = state.appStop)

    private fun updateIntent(status: String, now: Long) {
        state = state.copy(command = arbiter.decide(headIntent, safety(), now), status = status)
    }

    private fun clearInput() {
        head.reset()
        arbiter.reset()
        headIntent = WheelchairCommand.HOLD
        headFrameAt = null
    }

    companion object {
        private const val FRAME_TIMEOUT_MS = 900L
    }
}
