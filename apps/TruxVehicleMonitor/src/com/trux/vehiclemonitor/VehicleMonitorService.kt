package com.trux.vehiclemonitor

import android.app.Service
import android.car.Car
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.content.Intent
import android.os.IBinder
import android.util.Log

class VehicleMonitorService : Service() {

    private var car: Car? = null
    private var propertyManager: CarPropertyManager? = null
    private var lastSpeed: Float? = null

    private val callback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(value: CarPropertyValue<*>) {
            when (value.propertyId) {
                VehiclePropertyIds.PERF_VEHICLE_SPEED -> {
                    // Continuous property: events arrive at the requested rate even if unchanged.
                    val speed = value.value as Float
                    if (speed != lastSpeed) {
                        lastSpeed = speed
                        Log.i(MonitorApp.TAG, "Speed: $speed m/s")
                    }
                }
                TRUX_DRIVE_MODE ->
                    Log.i(MonitorApp.TAG, "Drive mode: ${DriveMode.fromValue(value.value as Int)}")
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            Log.w(MonitorApp.TAG, "Property error: 0x${Integer.toHexString(propertyId)}")
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(MonitorApp.TAG, "Monitor service created")
        car = Car.createCar(this, null, Car.CAR_WAIT_TIMEOUT_WAIT_FOREVER) { connectedCar, ready ->
            if (ready) subscribe(connectedCar) else propertyManager = null
        }
    }

    private fun subscribe(connectedCar: Car) {
        val manager = connectedCar.getCarManager(Car.PROPERTY_SERVICE) as CarPropertyManager
        manager.registerCallback(callback, VehiclePropertyIds.PERF_VEHICLE_SPEED, 1f)
        manager.registerCallback(callback, TRUX_DRIVE_MODE, CarPropertyManager.SENSOR_RATE_ONCHANGE)
        propertyManager = manager
        Log.i(MonitorApp.TAG, "Subscribed to speed and drive mode")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(MonitorApp.TAG, "Monitor service running")
        return START_STICKY
    }

    override fun onDestroy() {
        propertyManager?.unregisterCallback(callback)
        car?.disconnect()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
