package com.smartwheelchair.control.control

enum class WheelchairCommand(val label: String) {
    HOLD("Idle"),
    FORWARD("Forward"),
    LEFT("Left"),
    RIGHT("Right"),
    STOP("Stop"),
    EMERGENCY_STOP("Emergency stop")
}
