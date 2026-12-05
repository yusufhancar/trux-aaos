package com.trux.vehiclemonitor

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

class VehicleMonitorService : Service() {

    override fun onCreate() {
        super.onCreate()
        Log.i(MonitorApp.TAG, "Monitor service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(MonitorApp.TAG, "Monitor service running")
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
