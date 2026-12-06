package com.trux.launcher

import android.content.Context
import android.widget.TextView
import com.trux.vehicle.DriveMode
import com.trux.vehicle.SpeedFormat
import com.trux.vehicle.VehiclePropertyListener

/** Binds vehicle speed and drive mode to the home screen card. Main thread only. */
class SpeedCardController(
    private val context: Context,
    private val speedView: TextView,
    private val hintView: TextView,
) {
    private val listener = VehiclePropertyListener(
        context,
        TAG,
        onSpeed = ::showSpeed,
        onDriveMode = ::showDriveMode,
    )

    fun start() {
        listener.start()
    }

    fun stop() {
        listener.stop()
        // Do not keep showing old values while the screen is not listening.
        showSpeed(null)
        showDriveMode(null)
    }

    private fun showSpeed(metersPerSecond: Float?) {
        speedView.text = metersPerSecond?.let(SpeedFormat::toKmh)?.toString() ?: NO_VALUE
    }

    private fun showDriveMode(mode: DriveMode?) {
        hintView.text = mode?.let { context.getString(R.string.drive_mode_label, it.name) }
            ?: context.getString(R.string.speed_hint)
    }

    private companion object {
        const val TAG = "TruxLauncher"
        const val NO_VALUE = "--"
    }
}
