# HEADWAY

**Wheelchair control through head movement and voice**

HEADWAY is the Android companion app for a powered-wheelchair engineering prototype. It analyzes head movements and spoken commands, shows device feedback, and provides a simulation for college demos. The intended hardware path sends requests to a Raspberry Pi 4, which relays them to an ESP32-S3 for the final movement decision.

## What works today

| Area | Status |
| --- | --- |
| Android | Device check, offline dashboard, front/rear camera, neutral calibration, and tap-to-speak demo |
| Pi connection | Configurable local TCP endpoint, v1 telemetry, timeout and reconnection. Live movement is disabled. |
| Demo Mode | Simulated distance, obstacle, fault, connection, and emergency-stop scenarios. No Pi connection. |
| Raspberry Pi 4 | Bridge implementation planned. [Pi component and setup](docs/components/raspberry-pi.md) |
| ESP32-S3 | Firmware and hardware validation planned. [ESP32 component](docs/components/esp32-s3.md) |

## Run the Android app

Install Android Studio, JDK 17, Android SDK Platform 34, and Build Tools 34.0.0. Open this directory in Android Studio and run the **app** configuration on an Android 8.0+ phone or emulator. The project uses Kotlin, Jetpack Compose, CameraX, ML Kit, Android Speech Recognition, coroutines, and Java TCP sockets.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

On Windows, use `gradlew.bat` in place of `./gradlew`. The debug APK is generated under `app/build/outputs/apk/debug/`. [Android setup and troubleshooting](docs/ANDROID_SETUP_GUIDE.md)

## Try the demo

1. Open the dashboard from **Device check**.
2. Select **Demo Mode**, then **Start demo session**.
3. Try a sample command or tap **Speak a command**. To try head pose, enable the front camera before starting the session and calibrate while looking straight ahead.
4. Choose **Path blocked**, **Sensor fault**, **Bridge offline**, or **Physical stop**. Clear the scenario and deliberately start a new session to try movement again.

<img src="docs/assets/demo-dashboard.png" alt="HEADWAY Android dashboard with clearly labelled simulated telemetry and the demo emergency stop" width="320">

## Connect a Pi telemetry bridge

Open **Live telemetry → Set up Raspberry Pi**. Put the phone and Pi on the same local network, enter the bridge host and TCP port, and choose **Save and connect**. Port `8765` is the recovered v1 default. A connected bridge must send valid telemetry before the app shows any sensor values. [V1 protocol](docs/COMMUNICATION_PROTOCOL.md)

## Project map

| Location | Contents |
| --- | --- |
| `app/` | Android application, resources, and JVM tests |
| `docs/components/` | Android, Raspberry Pi, and ESP32 component pages |
| `docs/` | Architecture, protocol, hardware prerequisites, control logic, safety, and testing |
| `.github/workflows/` | Android build, test, and lint workflow |

Future firmware directories can be added when there is actual Pi or ESP32 source. The component pages already document their proposed responsibilities and the details needed to integrate them.

[Architecture](docs/SYSTEM_ARCHITECTURE.md) · [Hardware prerequisites](docs/HARDWARE_CONNECTION_GUIDE.md) · [Safety design](docs/SAFETY_DESIGN.md) · [Testing](docs/TESTING_REPORT.md) · [Known issues](docs/KNOWN_ISSUES.md) · [Source recovery](docs/PROJECT_RECOVERY_REPORT.md)
