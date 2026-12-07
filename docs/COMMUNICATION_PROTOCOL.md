# Android to Pi telemetry protocol

## Recovered v1

Use one JSON object per line over TCP, encoded as UTF-8. The user enters a Pi address and port. The default is 8765. Use a trusted local network for the legacy unencrypted interface. The phone sends this introduction as soon as a TCP connection opens.

```json
{"type":"hello","device":"android","app":"SmartWheelchair","protocolVersion":1,"timestamp":1710000000000}
```

The `app` value is the legacy bridge identifier. The visible product name is HEADWAY.

Example Pi-to-phone telemetry for illustration:

```json
{"type":"telemetry","protocolVersion":1,"battery":82,"leftDistance":120,"centerDistance":85,"rightDistance":110,"movement":"STOP","safetyState":"CLEAR","esp32Connected":true}
```

| Field | Accepted value |
| --- | --- |
| `type` | The string `telemetry` |
| `protocolVersion` | Integer `1` when present. Older v1 frames may omit the field. |
| `leftDistance`, `centerDistance`, `rightDistance` | Optional nonnegative integer centimetres |
| `battery` | Optional integer percentage from 0 to 100 |
| `movement` | Optional `STOP`, `FORWARD`, `LEFT`, `RIGHT`, or `REVERSE`, as reported by the peer |
| `safetyState` | Optional `CLEAR`, `STOP`, `OBSTACLE`, `EMERGENCY_STOP`, or `COMMUNICATION_FAULT` |
| `esp32Connected` | Optional JSON Boolean |

Absent and invalid readings appear as unknown. Frames without any usable fields are ignored. The receiver limits frames to 4,096 characters. After five seconds without valid telemetry the app clears the displayed snapshot. Socket failures trigger capped reconnect backoff. A TCP connection and a reported movement field are each separate from confirmation of physical motor state.

## Future movement contract

The recovered v1 transport also documents `control_state` and `control` messages. The current app sends neither message. The bridge and firmware team should agree on peer authorization, protocol version, session acknowledgement, command freshness and sequencing, watchdog, and explicit telemetry for physical emergency stop, sensor faults, motor controller, and stopped state before enabling live movement. The Pi-to-ESP32 UART messages and electrical interface remain pending.

The [recovered v1 reference](../PI_BRIDGE_PROTOCOL.md) is retained for historical compatibility.
