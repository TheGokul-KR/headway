package com.smartwheelchair.control.transport

@ConsistentCopyVisibility
data class PiEndpoint private constructor(val host: String, val port: Int) {
    val display: String
        get() = if (':' in host) "[$host]:$port" else "$host:$port"

    companion object {
        private val hostCharacters = Regex("[a-zA-Z0-9.%_:\\-]{1,253}")

        fun parse(host: String, port: String): PiEndpoint? {
            val cleanHost = host.trim().removeSurrounding("[", "]")
            val cleanPort = port.trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            if (!cleanHost.matches(hostCharacters) || cleanHost.count { it == ':' } == 1) return null
            return PiEndpoint(cleanHost, cleanPort)
        }
    }
}
