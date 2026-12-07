# Control logic

The current app exercises commands in Demo Mode only. The simulator prioritizes physical emergency stop, hardware fault, app emergency stop, obstacle restriction, STOP input, recent voice movement, and head movement. Voice STOP clears the forward latch. Releasing a fault, clearing an obstacle, or resetting a stop requires a new session and deliberate input.

| Input | Demo behavior |
| --- | --- |
| Head up for 2 seconds | Latches forward |
| Centre | Maintains a latched forward request |
| Left/right for 1.5 seconds | Requests a bounded turn, then returns to the previous latched or idle state |
| Head down for 0.3 seconds | Requests stop and clears the latch |
| Unknown pose or frame loss | Holds while uncertain, clears stale input, and ends the demo session if frames stop |
| Voice | Exact phrases for forward, left, right, stop and emergency stop. Movement with low reported confidence is rejected. |

Front-camera calibration uses a steady face position. The analyzer rejects no-face, multi-face, small-face, and ambiguous combined-angle frames. Rear view is a camera feed for awareness. Switching cameras during an active demo ends the session. Camera analysis stays on the device. Speech prefers the Android on-device recognizer, with the system recognizer as a fallback.

Normal live control remains pending agreement and verification of the independent firmware safety contract.
