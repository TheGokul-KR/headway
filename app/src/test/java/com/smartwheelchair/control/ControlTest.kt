package com.smartwheelchair.control

import com.smartwheelchair.control.control.CommandArbiter
import com.smartwheelchair.control.control.ControlSafety
import com.smartwheelchair.control.control.DemoScenario
import com.smartwheelchair.control.control.DemoSession
import com.smartwheelchair.control.control.WheelchairCommand.*
import com.smartwheelchair.control.headpose.HeadCommandArbiter
import com.smartwheelchair.control.headpose.HeadPoseState
import com.smartwheelchair.control.voice.parseVoiceCommand
import org.junit.Assert.*
import org.junit.Test

class ControlTest {
    @Test fun forwardLatchesAfterDwellAndSurvivesCentre() {
        val head = HeadCommandArbiter()
        assertEquals(HOLD, head.update(HeadPoseState.UP, 0).command)
        assertEquals(HOLD, head.update(HeadPoseState.UP, 1_999).command)
        assertEquals(FORWARD, head.update(HeadPoseState.UP, 2_000).command)
        assertEquals(FORWARD, head.update(HeadPoseState.CENTER, 2_010).command)
    }

    @Test fun eachTurnIsTemporaryAndReturnsToForward() {
        val head = HeadCommandArbiter()
        head.update(HeadPoseState.UP, 0)
        head.update(HeadPoseState.UP, 2_000)
        assertEquals(FORWARD, head.update(HeadPoseState.LEFT, 2_100).command)
        assertEquals(LEFT, head.update(HeadPoseState.LEFT, 3_600).command)
        assertEquals(FORWARD, head.update(HeadPoseState.LEFT, 4_100).command)
        head.update(HeadPoseState.CENTER, 4_150)
        head.update(HeadPoseState.RIGHT, 4_200)
        assertEquals(RIGHT, head.update(HeadPoseState.RIGHT, 5_700).command)
        assertEquals(FORWARD, head.update(HeadPoseState.CENTER, 5_900).command)
    }

    @Test fun downStopClearsLatch() {
        val head = HeadCommandArbiter()
        head.update(HeadPoseState.UP, 0)
        head.update(HeadPoseState.UP, 2_000)
        assertEquals(HOLD, head.update(HeadPoseState.DOWN, 2_100).command)
        assertEquals(STOP, head.update(HeadPoseState.DOWN, 2_400).command)
        assertEquals(HOLD, head.update(HeadPoseState.CENTER, 2_500).command)
    }

    @Test fun trackingLossClearsLatch() {
        val head = HeadCommandArbiter()
        head.update(HeadPoseState.UP, 0)
        head.update(HeadPoseState.UP, 2_000)
        assertEquals(HOLD, head.update(HeadPoseState.UNKNOWN, 2_100).command)
        assertEquals(STOP, head.update(HeadPoseState.UNKNOWN, 2_800).command)
        assertEquals(HOLD, head.update(HeadPoseState.CENTER, 2_900).command)
    }

    @Test fun voiceStopClearsForwardLatch() {
        val demo = DemoSession()
        demo.start()
        for (time in 0L..2_000L step 250L) demo.head(HeadPoseState.UP, time)
        assertEquals(FORWARD, demo.state.command)
        demo.voice(STOP, 2_100)
        assertEquals(STOP, demo.state.command)
        demo.head(HeadPoseState.CENTER, 2_500)
        demo.head(HeadPoseState.CENTER, 3_100)
        assertEquals(HOLD, demo.state.command)
    }

    @Test fun hardwareAndEmergencyPriorityWinsBeforeMovement() {
        val arbiter = CommandArbiter()
        arbiter.updateVoice(RIGHT, 0)
        assertEquals(RIGHT, arbiter.decide(FORWARD, ControlSafety(), 100))
        assertEquals(STOP, arbiter.decide(FORWARD, ControlSafety(obstacle = true), 100))
        assertEquals(EMERGENCY_STOP, arbiter.decide(FORWARD, ControlSafety(appStop = true, obstacle = true), 100))
        assertEquals(STOP, arbiter.decide(FORWARD, ControlSafety(hardwareFault = true, appStop = true), 100))
        assertEquals(EMERGENCY_STOP, arbiter.decide(FORWARD, ControlSafety(physicalStop = true, hardwareFault = true), 100))
        arbiter.updateVoice(STOP, 120)
        assertEquals(STOP, arbiter.decide(LEFT, ControlSafety(), 120))
    }

    @Test fun staleVoiceCannotResumeMovement() {
        val arbiter = CommandArbiter()
        arbiter.updateVoice(FORWARD, 0)
        assertEquals(HOLD, arbiter.decide(HOLD, ControlSafety(), 901))
        assertEquals(HOLD, arbiter.decide(HOLD, ControlSafety(), -1))
    }

    @Test fun cameraFrameLossEndsSession() {
        val demo = DemoSession()
        demo.start()
        demo.head(HeadPoseState.UP, 0)
        demo.update(900)
        assertFalse(demo.state.active)
        assertEquals(STOP, demo.state.command)
        demo.head(HeadPoseState.UP, 2_500)
        assertFalse(demo.state.active)
    }

    @Test fun clearingObstacleAndReconnectingRequireExplicitNewSession() {
        val demo = DemoSession()
        demo.start()
        demo.voice(FORWARD, 10)
        demo.scenario(DemoScenario.BLOCKED, 20)
        assertEquals(STOP, demo.state.command)
        assertFalse(demo.state.canStart)
        demo.scenario(DemoScenario.OFFLINE, 30)
        demo.scenario(DemoScenario.CLEAR, 40)
        assertFalse(demo.state.active)
        assertTrue(demo.state.canStart)
        demo.start()
        assertEquals(HOLD, demo.state.command)
    }

    @Test fun emergencyAndExitDiscardCommands() {
        val demo = DemoSession()
        demo.start()
        demo.voice(FORWARD, 10)
        demo.voice(EMERGENCY_STOP, 20)
        assertEquals(EMERGENCY_STOP, demo.state.command)
        assertFalse(demo.state.canStart)
        demo.resetEmergencyStop(30)
        assertFalse(demo.state.active)
        demo.start()
        assertEquals(HOLD, demo.state.command)
        demo.voice(RIGHT, 50)
        demo.end("Exit", 60)
        assertEquals(STOP, demo.state.command)
        assertFalse(demo.state.active)
    }

    @Test fun speechRejectsUnrelatedPhrasesReverseAndLowConfidence() {
        assertNull(parseVoiceCommand("do not go forward", 0.99f))
        assertNull(parseVoiceCommand("reverse", 0.99f))
        assertNull(parseVoiceCommand("left", 0.3f))
        assertEquals(RIGHT, parseVoiceCommand(" Turn   right! ", 0.99f))
        assertEquals(STOP, parseVoiceCommand("Stop", 0.3f))
        assertEquals(EMERGENCY_STOP, parseVoiceCommand("Emergency stop", null))
    }
}
