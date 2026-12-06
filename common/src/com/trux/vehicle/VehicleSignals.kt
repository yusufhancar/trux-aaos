package com.trux.vehicle

import kotlin.math.abs
import kotlin.math.roundToInt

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

object SpeedFormat {

    private const val KMH_PER_MPS = 3.6f

    /**
     * PERF_VEHICLE_SPEED is in m/s and negative while reversing. Returns absolute km/h,
     * or null when the input is not a finite number.
     */
    fun toKmh(metersPerSecond: Float): Int? =
        if (metersPerSecond.isFinite()) (abs(metersPerSecond) * KMH_PER_MPS).roundToInt() else null
}
