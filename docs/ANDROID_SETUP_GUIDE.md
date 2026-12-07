# Android setup

1. Install JDK 17 and open the repository root in Android Studio.
2. Install Android SDK Platform 34 and Build Tools 34.0.0. Let Android Studio sync using the committed Gradle wrapper.
3. Run `app` on an Android 8.0+ device or emulator.
4. Open the dashboard even if the Pi is disconnected or permissions are denied. Grant camera access for a preview and microphone access for tap-to-speak.

| Symptom | Check |
| --- | --- |
| Gradle sync fails | Select JDK 17, install SDK Platform 34, and allow Gradle to reach Google Maven, Maven Central, and the Gradle Plugin Portal. |
| Pi unreachable | Check that both devices are on the same local network, the bridge is listening at the configured address, and local networking is permitted. Try the Pi's numeric IP if its hostname fails. |
| Connected without readings | Confirm that the bridge sends valid v1 JSON lines with a trailing newline. |
| Camera or recognition unavailable | Check permissions and device support. Demo sample commands work without a microphone or camera. |
| Head direction looks incorrect | Recalibrate facing straight ahead and verify the direction on the target device while using Demo Mode. |

The project uses Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin and Compose compiler plugin 2.0.21, and Java bytecode target 17. [AGP toolchain compatibility](https://developer.android.com/build/releases/agp-8-7-0-release-notes)
