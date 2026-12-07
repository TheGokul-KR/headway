package com.smartwheelchair.control

import com.smartwheelchair.control.transport.PiEndpoint
import com.smartwheelchair.control.transport.PiProtocol
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PiProtocolTest {
    @Test fun decodesTheRecoveredV1Telemetry() {
        val frame = """{"type":"telemetry","leftDistance":12,"battery":70,"esp32Connected":false}"""
        val sample = PiProtocol.parseTelemetry(frame)!!
        assertEquals(12, sample.leftDistanceCm)
        assertEquals(70, sample.batteryPercent)
        assertEquals(false, sample.esp32Connected)
        assertNull(sample.rightDistanceCm)
    }

    @Test fun rejectsMalformedUnknownAndOversizedFrames() {
        assertNull(PiProtocol.parseTelemetry("{garbage"))
        assertNull(PiProtocol.parseTelemetry("""{"type":"telemetry","protocolVersion":2,"battery":19}"""))
        assertNull(PiProtocol.parseTelemetry("""{"type":"telemetry","protocolVersion":"1","battery":19}"""))
        assertNull(PiProtocol.parseTelemetry("""{"type":"control","command":"FORWARD"}"""))
        assertNull(PiProtocol.parseTelemetry(" ".repeat(4097)))
        assertNull(PiProtocol.parseTelemetry("""{"type":"telemetry","battery":10} bad"""))
    }

    @Test fun invalidValuesNeverBecomeZeroOrReady() {
        val frame = """{"type":"telemetry","leftDistance":"20","centerDistance":-1,"battery":101,"rightDistance":5,"esp32Connected":"true"}"""
        val sample = PiProtocol.parseTelemetry(frame)!!
        assertEquals(5, sample.rightDistanceCm)
        assertNull(sample.leftDistanceCm)
        assertNull(sample.centerDistanceCm)
        assertNull(sample.esp32Connected)
        assertNull(sample.batteryPercent)
    }

    @Test fun preservesHelloCompatibilityAndValidatesConfiguration() {
        val hello = JSONObject(PiProtocol.hello(50))
        assertEquals("hello", hello.getString("type"))
        assertEquals("SmartWheelchair", hello.getString("app"))
        assertEquals(1, hello.getInt("protocolVersion"))
        assertEquals(50, hello.getInt("timestamp"))
        assertEquals("headway-pi.local:8765", PiEndpoint.parse(" headway-pi.local ", "8765")?.display)
        assertEquals("[::1]:8000", PiEndpoint.parse("[::1]", "8000")?.display)
        assertNull(PiEndpoint.parse("http://example.com", "8765"))
        assertNull(PiEndpoint.parse("headway-pi.local", "70000"))
    }
}
