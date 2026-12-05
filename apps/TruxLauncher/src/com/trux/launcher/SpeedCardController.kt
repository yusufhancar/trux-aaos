package com.trux.launcher

import android.car.Car
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.TextView

class SpeedCardController(
    private val context: Context,
    private val speedView: TextView,
    private val hintView: TextView,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var car: Car? = null
    private var propertyManager: CarPropertyManager? = null

    private val callback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(value: CarPropertyValue<*>) {
            mainHandler.post { render(value) }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) = Unit
    }

    fun start() {
        car = Car.createCar(context, mainHandler, Car.CAR_WAIT_TIMEOUT_DO_NOT_WAIT) { connectedCar, ready ->
            if (ready) subscribe(connectedCar) else propertyManager = null
        }
    }

    fun stop() {
        propertyManager?.unregisterCallback(callback)
        propertyManager = null
        car?.disconnect()
        car = null
    }

    private fun subscribe(connectedCar: Car) {
        val manager = connectedCar.getCarManager(Car.PROPERTY_SERVICE) as CarPropertyManager
        manager.registerCallback(callback, VehiclePropertyIds.PERF_VEHICLE_SPEED, 1f)
        manager.registerCallback(callback, TRUX_DRIVE_MODE, CarPropertyManager.SENSOR_RATE_ONCHANGE)
        propertyManager = manager
    }

    private fun render(value: CarPropertyValue<*>) {
        when (value.propertyId) {
            VehiclePropertyIds.PERF_VEHICLE_SPEED ->
                speedView.text = VehicleFormat.toKmh(value.value as Float).toString()
            TRUX_DRIVE_MODE ->
                VehicleFormat.driveModeName(value.value as Int)?.let {
                    hintView.text = context.getString(R.string.drive_mode_label, it)
                }
        }
    }
}
