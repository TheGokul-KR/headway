# Source recovery

The source baseline came from the extracted SmartWheelchair Phase 6 Android project. Eight unpacked iterations and six ZIPs were compared. Phase 6 preserved the full 43-file Kotlin baseline and five source changes newer than the Phase 6 ZIP. A byte-verified source checkpoint was made before editing. The original Android application had one Compose module and used `com.smartwheelchair.control` as its application ID.

The recovered features were splash, phone compatibility, face enrolment and verification, a dashboard, front and rear camera, head gestures, Android speech, and a local v1 TCP bridge interface. The recovery did not find a Pi bridge implementation, ESP32 project, project Git history, or test sources. It identified an invalid Compose import, unsupported Gradle/Kotlin pairing, blocking socket path, and control state that could arm offline.

HEADWAY retains the Android application ID, front CameraX and ML Kit analysis, rear preview, head and speech input, and the documented v1 telemetry format. The face-identity code is preserved in the recovery checkpoint and removed from the active source. The current repo uses an aligned Gradle toolchain and a fresh local Git history. See [current scope](KNOWN_ISSUES.md) and [test evidence](TESTING_REPORT.md).
