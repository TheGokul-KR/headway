# HEADWAY 11

**Android companion for a head- and voice-controlled wheelchair**

HEADWAY is the Android application for a powered-wheelchair engineering project. Its dashboard brings wheelchair status, camera views, on-device head-pose analysis, and Raspberry Pi connection setup into one place. The dashboard opens without a hardware connection, so you can check the phone and configure the bridge at your own pace.

<img src="docs/assets/headway-dashboard.png" alt="HEADWAY Android dashboard showing wheelchair connection and status" width="340">

## Dashboard and hardware

- **Wheelchair status** shows obstacle distances, battery level, and the ESP32-S3 connection when the bridge reports them.
- **Camera and head pose** offers front-camera analysis, neutral-position calibration, and a rear-camera view.
- **Voice input** shows recognized commands on phones with Android's on-device speech recognition.
- **Raspberry Pi setup** saves the local bridge address and port. The app reconnects after a dropped connection and clears stale readings.

Android connects to the Raspberry Pi 4 over Wi-Fi. The planned Pi-to-ESP32-S3 link uses UART, with the ESP32-S3 making the final movement decision. The current Android build receives v1 telemetry. Powered movement remains disabled pending integration and verification of the Pi bridge, ESP32-S3 firmware, and physical safety system. [System architecture](docs/SYSTEM_ARCHITECTURE.md)

## Run the Android app

Install Android Studio, JDK 17, Android SDK Platform 34, and Build Tools 34.0.0. Open this directory in Android Studio and run the **app** configuration on an Android 8.0+ phone or emulator. The project uses Kotlin, Jetpack Compose, CameraX, ML Kit, Android Speech Recognition, coroutines, and Java TCP sockets.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

On Windows, use `gradlew.bat` in place of `./gradlew`. The debug APK is generated under `app/build/outputs/apk/debug/`. [Android setup and troubleshooting](docs/ANDROID_SETUP_GUIDE.md)

## Camera and microphone permissions

During **Device check**, allow the camera and microphone to use those inputs. When the dashboard is open in the foreground, HEADWAY starts the front camera and listens for commands if Android's on-device speech recognizer is available. You can open the dashboard without granting either permission.

Open settings, leave the dashboard, or put the app in the background to pause capture. The app remembers your camera lens and input on/off choices for the current run. Automatic speech recognition stays on the phone, and HEADWAY stores and uploads no audio. Recognized commands appear as feedback in the dashboard.

## Connect a Pi telemetry bridge

1. Connect the phone and Pi to the same local network.
2. From the dashboard, open **Raspberry Pi setup** and enter the bridge host and TCP port. The v1 default is `8765`.
3. Select **Save and connect**. The dashboard shows readings as the bridge sends valid telemetry. [V1 protocol](docs/COMMUNICATION_PROTOCOL.md)

## Practice without hardware

Open **Practice** from the dashboard and start a session. Use sample commands or try head movement with the front camera and neutral calibration. If automatic listening is unavailable and the phone has a speech service, **Speak a command** can start a single recognition request. Choose a blocked path, sensor fault, bridge outage, or physical-stop scenario to see how the app responds. Practice uses simulated readings and runs with the Pi connection closed.

## Project map

| Location | Contents |
| --- | --- |
| `app/` | Android application, resources, and JVM tests |
| `docs/components/` | [Android companion](docs/components/android.md), [Raspberry Pi bridge](docs/components/raspberry-pi.md), and [ESP32-S3 controller](docs/components/esp32-s3.md) |
| `docs/` | Architecture, protocol, hardware prerequisites, control logic, safety, and testing |
| `.github/workflows/` | Android build, test, and lint workflow |

The Raspberry Pi and ESP32-S3 pages record the planned interfaces and the details needed for hardware integration.

[Architecture](docs/SYSTEM_ARCHITECTURE.md) · [Hardware prerequisites](docs/HARDWARE_CONNECTION_GUIDE.md) · [Safety design](docs/SAFETY_DESIGN.md) · [Testing](docs/TESTING_REPORT.md) · [Known issues](docs/KNOWN_ISSUES.md) · [Source recovery](docs/PROJECT_RECOVERY_REPORT.md)
0011
