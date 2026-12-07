# Safety design

The Android release supports a telemetry monitor and an isolated simulator. The live connection has no movement writer. The demo STOP and emergency-stop actions affect only the simulated session. The UI displays unavailable data as unknown, clears expired telemetry, and identifies movement received from v1 as reported feedback.

The intended hardware design keeps the motor power path and physical emergency stop independent of the phone. Firmware must verify hardware readiness, fault states, fresh authorized commands, and safe stop before releasing movement. It must stop safely when communication is lost and require deliberate new input after a reset. A network acknowledgement alone cannot prove a physical stop.

Review the hardware and testing plan with the project supervisor and hardware team before energized bench testing. Use the Android simulator for demonstrations until the actual bridge, firmware, and independent safety hardware have been checked.
