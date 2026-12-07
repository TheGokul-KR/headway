# System architecture

```mermaid
flowchart LR
    A["Android companion"] <-->|"Wi-Fi / TCP · v1 telemetry today"| B["Raspberry Pi 4 bridge"]
    B <-.->|"UART · planned"| C["ESP32-S3 safety controller"]
    S["Three VL53L1X distance sensors"] -.-> C
    C -.-> D["Motor driver and four 12 V DC motors"]
    A --> E["Isolated Practice workspace"]
```

| Component | Responsibility |
| --- | --- |
| Android | Render device state, parse head and voice input, and manage the Pi monitoring connection. |
| Raspberry Pi 4 | Planned service for local TCP, bridge validation, and UART exchange. |
| ESP32-S3 | Planned controller for sensor acquisition and final restrictions, watchdog, and confirmed motor state. |
| Physical emergency stop | Independent hardware mechanism. The phone cannot reset or override it. |

The app uses an activity-scoped ViewModel, Compose navigation, CameraX lifecycle binding, and a typed telemetry parser. The in-memory simulator has no transport dependency. Opening Practice closes the monitor socket and blocks connection requests until the user returns to the dashboard. The live monitor sends a legacy introduction only and reads telemetry. No firmware or hardware integration is presumed from an open TCP socket.

[Android component](components/android.md) · [Pi component](components/raspberry-pi.md) · [ESP32 component](components/esp32-s3.md)
