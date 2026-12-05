
package com.trux.launcher

import kotlin.math.abs
import kotlin.math.roundToInt

/** TRUX_DRIVE_MODE vendor property: VENDOR | GLOBAL | INT32 | 0x101. */
const val TRUX_DRIVE_MODE = 0x21400101

object VehicleFormat {

    /** PERF_VEHICLE_SPEED is in m/s and negative while reversing; the card shows absolute km/h. */
    fun toKmh(metersPerSecond: Float): Int = (abs(metersPerSecond) * 3.6f).roundToInt()

    fun driveModeName(value: Int): String? = when (value) {
        0 -> "ECO"
        1 -> "NORMAL"
        2 -> "SPORT"
        else -> null
    }
}
