package com.trux.vehiclemonitor

/** TRUX_DRIVE_MODE vendor property: VENDOR | GLOBAL | INT32 | 0x101. */
const val TRUX_DRIVE_MODE = 0x21400101

enum class DriveMode(val value: Int) {
    ECO(0),
    NORMAL(1),
    SPORT(2);

    companion object {
        fun fromValue(value: Int): DriveMode? = entries.firstOrNull { it.value == value }
    }
}
