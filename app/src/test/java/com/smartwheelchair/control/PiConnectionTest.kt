package com.smartwheelchair.control

import com.smartwheelchair.control.control.DemoSession
import com.smartwheelchair.control.control.WheelchairCommand
import com.smartwheelchair.control.transport.PiConnectionManager
import com.smartwheelchair.control.transport.PiEndpoint
import com.smartwheelchair.control.transport.PiLinkPhase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException

class PiConnectionTest {
    @Test fun observesRealTcpClearsStaleSamplesAndReconnects() = runBlocking {
        ServerSocket(0, 4, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 4_000
            val dropFirstConnection = CompletableDeferred<Unit>()
            val stopPeer = CompletableDeferred<Unit>()
            val peer = launch(Dispatchers.IO) {
                server.accept().use { socket ->
                    socket.soTimeout = 3_000
                    val line = socket.getInputStream().bufferedReader().readLine()
                    assertEquals("hello", JSONObject(line).getString("type"))
                    socket.getOutputStream().write("""{"type":"telemetry","leftDistance":44}""".plus("\n").toByteArray())
                    dropFirstConnection.await()
                }
                server.accept().use { socket ->
                    socket.soTimeout = 3_000
                    assertEquals("hello", JSONObject(socket.getInputStream().bufferedReader().readLine()).getString("type"))
                    socket.getOutputStream().write("""{"type":"telemetry","rightDistance":91}""".plus("\n").toByteArray())
                    stopPeer.await()
                }
            }
            val manager = PiConnectionManager(this, retryMillis = 75, staleMillis = 600)
            try {
                manager.connect(PiEndpoint.parse("127.0.0.1", server.localPort.toString())!!)
                val first = withTimeout(3_000) { manager.connection.first { it.telemetry?.leftDistanceCm == 44 } }
                assertEquals(PiLinkPhase.RECEIVING, first.phase)
                withTimeout(3_000) {
                    manager.connection.first { it.phase == PiLinkPhase.WAITING_FOR_DATA && it.note != null }
                }
                assertNull(manager.connection.value.telemetry)
                dropFirstConnection.complete(Unit)
                val second = withTimeout(3_000) { manager.connection.first { it.telemetry?.rightDistanceCm == 91 } }
                assertNull(second.telemetry?.leftDistanceCm)
                manager.disconnect()
                assertEquals(PiLinkPhase.DISCONNECTED, manager.connection.value.phase)
                assertNull(manager.connection.value.telemetry)
            } finally {
                manager.disconnect()
                dropFirstConnection.complete(Unit)
                stopPeer.complete(Unit)
                peer.join()
            }
        }
    }

    @Test fun demoCommandsNeverWriteToTheMonitorConnection() = runBlocking {
        ServerSocket(0, 4, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 3_000
            val helloSeen = CompletableDeferred<Unit>()
            val sent = CompletableDeferred<Boolean>()
            val peer = launch(Dispatchers.IO) {
                server.accept().use { socket ->
                    socket.soTimeout = 900
                    val reader = socket.getInputStream().bufferedReader()
                    assertEquals("hello", JSONObject(reader.readLine()).getString("type"))
                    helloSeen.complete(Unit)
                    sent.complete(try { reader.readLine() != null } catch (_: SocketTimeoutException) { false })
                }
            }
            val manager = PiConnectionManager(this, staleMillis = 2_000)
            try {
                manager.connect(PiEndpoint.parse("127.0.0.1", server.localPort.toString())!!)
                withTimeout(3_000) { helloSeen.await() }
                DemoSession().also { demo ->
                    demo.start()
                    demo.voice(WheelchairCommand.FORWARD, 10)
                    demo.voice(WheelchairCommand.EMERGENCY_STOP, 20)
                }
                assertFalse(withTimeout(3_000) { sent.await() })
            } finally {
                manager.disconnect()
                peer.join()
            }
        }
    }
}
