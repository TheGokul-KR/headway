# Testing report

## Android 0.3.0 verification

| Check | Result |
| --- | --- |
| Gradle `assembleDebug` | Passed. The APK declares HEADWAY, version 0.3.0, min API 26 and target API 34. |
| APK signature verification | Passed for the debug APK. |
| Gradle `testDebugUnitTest` | 17 passed. Eleven control tests, four protocol tests, and two localhost TCP tests. |
| Gradle `lintDebug` | Passed with 0 errors and 15 warnings. The warnings cover pinned dependency versions, target SDK, backup configuration, and adaptive icon resources. |
| Pixel 7 emulator, Android API 36 | Passed offline device check, Pi address setup, v1 introduction, display of telemetry from a local software fixture, disconnect, demo start, demo emergency stop and reset, and an obstacle-triggered end of session. |

The automated tests cover head dwell timing, forward latch, centre, left/right turn bounds, down STOP, loss of tracking and frames, voice STOP, command priority, emergency override, obstacle stop, stale voice, session exit and restart, invalid telemetry, socket inactivity, clean disconnect and reconnect, and the absence of demo commands on a TCP monitor connection.

Run the same Gradle checks from the root:

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Physical phone camera and microphone quality, real Pi/ESP32 behavior, electrical hardware, and motor response require separate supervised testing.
