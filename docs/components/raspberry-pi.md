# Raspberry Pi 4 bridge

**Status:** planned implementation. The Android v1 monitor is available.

The bridge will accept the local Android TCP connection, report valid telemetry, and relay approved requests to the ESP32-S3 after the team agrees on the session and UART contract. The current phone sends v1 `hello` and consumes v1 `telemetry`.

To check an existing bridge, put the phone and Pi on the same local network, then enter the Pi address and port in **Raspberry Pi setup**. Receiving telemetry verifies basic message compatibility. A listening socket alone leaves the dashboard waiting for telemetry.

Before adding source, confirm the listening interface, peer authorization, reconnect behavior, UART configuration, and mapping of ESP32 fault and motion feedback. A `pi/` directory can be added when the bridge code is available.

[Phone-to-Pi protocol](../COMMUNICATION_PROTOCOL.md) · [Hardware prerequisites](../HARDWARE_CONNECTION_GUIDE.md)
