# HEADWAY

We’re building an Android app for our head- and voice-controlled wheelchair project. **Practice** lets you try the controls without hardware. You can also connect a Raspberry Pi to see live readings. Driving the chair is still in development.

[Download the Android app](https://github.com/TheGokul-KR/headway/releases/tag/v0.3.1)

<img src="docs/assets/headway-dashboard.png" alt="HEADWAY dashboard" width="340">

## Try it

Install the APK, open HEADWAY, and allow the camera and mic if you want to try head movements and voice commands. Tap **Practice** to get started. If you have the Pi bridge running, join the same Wi-Fi and enter its address in **Raspberry Pi setup**.

## Project files

- [Android code](app/) and [build instructions](docs/ANDROID_SETUP_GUIDE.md)
- [Raspberry Pi](docs/components/raspberry-pi.md) and [ESP32-S3](docs/components/esp32-s3.md)
- [How it fits together](docs/SYSTEM_ARCHITECTURE.md) and [what we tested](docs/TESTING_REPORT.md)
