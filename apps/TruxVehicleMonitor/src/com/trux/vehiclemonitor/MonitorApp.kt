package com.trux.vehiclemonitor

import android.app.Application
import android.content.Intent
import android.os.Process
import android.util.Log

class MonitorApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Started at boot, user=${Process.myUserHandle()}")
        startService(Intent(this, VehicleMonitorService::class.java))
    }

    companion object {
        const val TAG = "TruxVehicleMonitor"
    }
}
