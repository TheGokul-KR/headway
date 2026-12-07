# ESP32-S3 controller

**Status:** planned firmware and bench validation.

The ESP32-S3 will read three VL53L1X sensors, validate fresh requests from the Pi, enforce independent movement restrictions, and report status. It is the final movement authority. The physical emergency-stop mechanism remains independent of wireless or phone operation.

Before adding firmware, record the exact board, driver, sensor modules, reviewed schematic, UART contract, watchdog behavior, fault conditions and motor-state feedback. Add an `esp32/` directory when the board toolchain and firmware source are ready.

[Safety design](../SAFETY_DESIGN.md) · [Hardware prerequisites](../HARDWARE_CONNECTION_GUIDE.md)
