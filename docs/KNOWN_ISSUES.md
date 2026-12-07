# Known issues and next work

- Pi bridge software and ESP32 firmware are pending. Bench-test their real TCP and UART message behavior when available.
- Live movement is disabled. V1 does not establish an acknowledged control session or provide explicit physical stop, motor fault, or watchdog status.
- Device-specific head-pose orientation, lighting, microphone behavior, and speech availability require checking on the planned demo phone.
- V1 has no protocol authentication or encryption. The monitor is intended for a trusted local network and does not send movement.
- The three sensor thresholds in Demo Mode are presentation scenarios. Real thresholds must come from the hardware team and firmware.
- No motor-load, braking, electrical, or human-occupancy testing is represented by the Android tests.
