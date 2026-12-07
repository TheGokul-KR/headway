# Hardware connection prerequisites

| Link | Project design | Details to confirm |
| --- | --- | --- |
| Android ↔ Raspberry Pi 4 | Local Wi-Fi TCP | Pi address, listening port, bridge version, and isolation or authorization plan |
| Raspberry Pi 4 ↔ ESP32-S3 | UART | Exact modules and pins, compatible signal levels, ground reference, UART settings, and protocol review |
| ESP32-S3 ↔ three VL53L1X sensors | Left, centre and right ranging | Module variants, supported supply and signaling levels, addressing or enable strategy, and sensor fault reporting |
| ESP32-S3 ↔ motor driver | Controller inputs and driver feedback where supported | Exact driver and motor models, voltage/current ratings, logic interface, braking behavior, and documented safe defaults |
| Emergency stop and supplies | Independent intervention in the motor-power path | Approved schematic, isolation and protection, safe stop behavior, rated components, and supervised bench evidence |

The team brief specifies Raspberry Pi 4, ESP32-S3, three VL53L1X sensors, and four 12 V DC motors. Board variants, signal levels, motor current, brake details, power distribution, and emergency-stop implementation have not been verified. Use the manufacturers' documentation and the reviewed project schematic to fill these gaps.

[Pi bridge](components/raspberry-pi.md) · [ESP32-S3 controller](components/esp32-s3.md) · [Safety design](SAFETY_DESIGN.md)
