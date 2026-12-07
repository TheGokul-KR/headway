# Smart Wheelchair — Android ↔ Raspberry Pi local bridge

This is the contract for the main prototype. The Android app produces **user intent**. The Raspberry Pi receives it locally and forwards an approved command to the ESP32 only after the Pi-side safety/connection checks agreed by the hardware team.

## Transport

- Local network only; internet is not required.
- Android discovers the Pi using mDNS/NSD service type `_smartwheelchair._tcp.`.
- Default TCP port: `8765`.
- Messages are newline-delimited UTF-8 JSON (one JSON object per line).
- Android currently uses TCP because it is simple to debug and gives a clear connection-loss signal.

## Android → Pi: hello

```json
{"type":"hello","device":"android","app":"SmartWheelchair","protocolVersion":1,"timestamp":1710000000000}
```

The Pi should reply with a telemetry/bridge-ready message if desired.

## Android → Pi: control state

Sent when Control Mode is armed/disarmed.

```json
{"type":"control_state","active":true,"timestamp":1710000000000,"protocolVersion":1}
```

When `active=false`, the Pi should put the wheelchair command path into a safe stopped state.

## Android → Pi: movement intent

```json
{"type":"control","command":"FORWARD","source":"head_voice_arbiter","timestamp":1710000000000,"protocolVersion":1}
```

Allowed commands:

- `FORWARD`
- `REVERSE`
- `LEFT`
- `RIGHT`
- `STOP`
- `EMERGENCY_STOP`

`HOLD` is never transmitted.

### Meaning

These are **intent signals from the phone**, not a command to bypass safety.

The Pi should:

1. Validate that the control session is active.
2. Validate that the Android connection is alive.
3. Apply the Pi-side checks agreed with the hardware team.
4. Forward the approved movement command to ESP32.
5. Let ESP32 perform the final local safety decision using ToF/emergency/watchdog logic.

The Android app must never be treated as the final motor-safety authority.

## Pi → Android: telemetry

Example:

```json
{"type":"telemetry","battery":82,"leftDistance":120,"centerDistance":85,"rightDistance":110,"movement":"FORWARD","safetyState":"CLEAR","esp32Connected":true}
```

Fields are optional except `type`.

Recommended values:

- `movement`: `STOP`, `FORWARD`, `REVERSE`, `LEFT`, `RIGHT`
- `safetyState`: `CLEAR`, `STOP`, `OBSTACLE`, `EMERGENCY_STOP`, `COMMUNICATION_FAULT`, etc.
- `battery`: estimated percentage 0–100
- distances: centimeters

## Safety rule

The phone says **what the user intends**.
The Pi coordinates the bridge.
The ESP32 says **whether it is physically safe to move**.

If the phone/Pi link disappears, the Pi/ESP32 side should use its own watchdog/fail-safe policy and stop the motors.
