package com.smartwheelchair.control.transport

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.EOFException
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

enum class PiLinkPhase { DISCONNECTED, CONNECTING, WAITING_FOR_DATA, RECEIVING, RETRYING }

data class PiLinkState(
    val phase: PiLinkPhase = PiLinkPhase.DISCONNECTED,
    val endpoint: PiEndpoint? = null,
    val telemetry: PiTelemetry? = null,
    val note: String? = null
)

/** Lifecycle methods run on the owner's scope. Only socket I/O runs on Dispatchers.IO. */
class PiConnectionManager(
    private val scope: CoroutineScope,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
    private val retryMillis: Long = 1_000,
    private val staleMillis: Long = 5_000
) {
    private val state = MutableStateFlow(PiLinkState())
    val connection = state.asStateFlow()

    private var monitor: Job? = null
    private var activeSocket: Socket? = null

    fun connect(endpoint: PiEndpoint) {
        disconnect()
        state.value = PiLinkState(PiLinkPhase.CONNECTING, endpoint)
        monitor = scope.launch { monitorEndpoint(endpoint) }
    }

    fun disconnect() {
        monitor?.cancel()
        monitor = null
        activeSocket?.let { runCatching { it.close() } }
        activeSocket = null
        state.value = PiLinkState()
    }

    private suspend fun monitorEndpoint(endpoint: PiEndpoint) {
        var delayMillis = retryMillis
        var receivedTelemetry = false
        while (kotlin.coroutines.coroutineContext.isActive) {
            val socket = Socket()
            activeSocket = socket
            try {
                val reader = openMonitor(socket, endpoint)
                state.value = PiLinkState(PiLinkPhase.WAITING_FOR_DATA, endpoint)
                receive(reader, endpoint) { receivedTelemetry = true }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                if (!kotlin.coroutines.coroutineContext.isActive) return
                state.value = PiLinkState(
                    PiLinkPhase.RETRYING, endpoint, note = "Bridge unavailable. Retrying…"
                )
            } finally {
                runCatching { socket.close() }
                if (activeSocket === socket) activeSocket = null
            }
            if (receivedTelemetry) delayMillis = retryMillis
            delay(delayMillis)
            delayMillis = (delayMillis * 2).coerceAtMost(retryMillis * 8)
            receivedTelemetry = false
            state.value = PiLinkState(PiLinkPhase.CONNECTING, endpoint)
        }
    }

    private suspend fun openMonitor(socket: Socket, endpoint: PiEndpoint): BufferedReader =
        withContext(Dispatchers.IO) {
            socket.soTimeout = (staleMillis * 2).toInt()
            socket.tcpNoDelay = true
            socket.connect(InetSocketAddress(endpoint.host, endpoint.port), 2_500)
            socket.getOutputStream().bufferedWriter(Charsets.UTF_8).apply {
                write(PiProtocol.hello(System.currentTimeMillis()))
                write("\n")
                flush()
            }
            socket.getInputStream().bufferedReader(Charsets.UTF_8)
        }

    private suspend fun receive(
        reader: BufferedReader,
        endpoint: PiEndpoint,
        onSample: () -> Unit
    ) = coroutineScope {
        var lastSample = clock()
        val watchdog = launch {
            while (isActive) {
                delay((staleMillis / 4).coerceAtLeast(20))
                if (clock() - lastSample >= staleMillis) {
                    state.value = PiLinkState(
                        PiLinkPhase.WAITING_FOR_DATA, endpoint, note = "No recent telemetry."
                    )
                }
            }
        }
        try {
            while (isActive) {
                val line = withContext(Dispatchers.IO) { readFrame(reader) }
                val telemetry = PiProtocol.parseTelemetry(line) ?: continue
                lastSample = clock()
                onSample()
                state.value = PiLinkState(PiLinkPhase.RECEIVING, endpoint, telemetry)
            }
        } finally {
            watchdog.cancelAndJoin()
        }
    }

    private fun readFrame(reader: BufferedReader): String {
        val frame = StringBuilder()
        while (frame.length <= PiProtocol.MAX_LINE_LENGTH) {
            val next = reader.read()
            if (next < 0) throw EOFException()
            if (next == '\n'.code) return frame.toString().removeSuffix("\r")
            frame.append(next.toChar())
        }
        throw IOException("Telemetry frame exceeds the line limit")
    }
}
