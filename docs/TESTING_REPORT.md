# Testing report

## Android 0.3.1 verification

| Check | Result |
| --- | --- |
| Gradle `assembleDebug` | Passed. The APK declares HEADWAY, version 0.3.1, min API 26 and target API 34. |
| APK signature verification | Passed for the debug APK. |
| Gradle `testDebugUnitTest` | 17 passed. Eleven control tests, four protocol tests, and two localhost TCP tests. |
| Gradle `lintDebug` | Passed with 0 errors and 15 warnings. The warnings cover pinned dependency versions, target SDK, backup configuration, and adaptive icon resources. |
| Pixel 7 emulator, Android API 36 | Verified the revised offline dashboard and visible camera and microphone permission controls. The README screenshot comes from this run. |
| Foreground capture on the Pixel 7 emulator | With permissions granted, the front camera opened automatically and resumed after returning to the dashboard. Android reported both camera and microphone active in the foreground and inactive after leaving the app. The microphone pause and enable controls worked. |
| Pi setup on the Pixel 7 emulator | Entered the address of a local test bridge and connected. The bridge confirmed the Android v1 introduction, the dashboard displayed fixture telemetry, and Disconnect closed the socket. |
| Practice navigation on the Pixel 7 emulator | Practice opened separately with simulated readings. Android Back returned to the main wheelchair dashboard. |

The automated tests cover head dwell timing, forward latch, centre, left/right turn bounds, down STOP, loss of tracking and frames, voice STOP, command priority, emergency override, obstacle stop, stale voice, session exit and restart, invalid telemetry, socket inactivity, clean disconnect and reconnect, and the absence of demo commands on a TCP monitor connection.

Run the same Gradle checks from the root:

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

The microphone check verified Android's capture state. Speech recognition accuracy on a physical phone, real Pi/ESP32 behavior, electrical hardware, and motor response require separate supervised testing.

The 0.3.0 emulator run verified starting and resetting a simulated session and an obstacle-triggered end of session.
