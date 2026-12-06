package com.trux.vehiclemonitor

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.trux.vehicle.DriveMode
import com.trux.vehicle.VehiclePropertyListener

class VehicleMonitorService : Service() {

    private lateinit var listener: VehiclePropertyListener
    private var lastSpeed: Float? = null

    override fun onCreate() {
        super.onCreate()
        Log.i(MonitorApp.TAG, "Monitor service created")
        listener = VehiclePropertyListener(
            this,
            MonitorApp.TAG,
            onSpeed = ::onSpeed,
            onDriveMode = ::onDriveMode,
        )
        listener.start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(MonitorApp.TAG, "Monitor service running")
        return START_STICKY
    }

    override fun onDestroy() {
        listener.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun onSpeed(speed: Float?) {
        // Continuous property: events arrive at the sample rate even if the value is unchanged.
        if (speed == lastSpeed) return
        lastSpeed = speed
        Log.i(MonitorApp.TAG, if (speed == null) "Speed: unavailable" else "Speed: $speed m/s")
    }

    private fun onDriveMode(mode: DriveMode?) {
        Log.i(MonitorApp.TAG, "Drive mode: ${mode ?: "unavailable"}")
    }
}
