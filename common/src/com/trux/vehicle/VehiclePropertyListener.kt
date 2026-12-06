package com.trux.vehicle

import android.car.Car
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyConfig
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Subscribes to vehicle speed and TRUX_DRIVE_MODE and reports them on the main thread.
 *
 * A null value means the signal is not available: no CarService connection, property not
 * supported, subscription refused, or a value that is not AVAILABLE or has an unexpected type.
 * Call start() and stop() from the main thread. Both are safe to call more than once.
 */
class VehiclePropertyListener(
    private val context: Context,
    private val tag: String,
    private val onSpeed: (Float?) -> Unit,
    private val onDriveMode: (DriveMode?) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var car: Car? = null
    private var propertyManager: CarPropertyManager? = null
    private var active = false

    private val callback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(value: CarPropertyValue<*>) {
            mainHandler.post { if (active) dispatch(value) }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            Log.w(tag, "Error event for ${VehiclePropertyIds.toString(propertyId)}")
            mainHandler.post { if (active) reportUnavailable(propertyId) }
        }
    }

    fun start() {
        if (active) return
        active = true
        // DO_NOT_WAIT keeps the main thread free while CarService starts. The listener is
        // also called with ready = false if CarService dies, and again once it is back.
        car = Car.createCar(context, null, Car.CAR_WAIT_TIMEOUT_DO_NOT_WAIT) { connectedCar, ready ->
            if (!active) return@createCar
            if (ready) subscribeAll(connectedCar) else onDisconnected()
        }
    }

    fun stop() {
        if (!active) return
        active = false
        propertyManager?.unsubscribePropertyEvents(callback)
        propertyManager = null
        car?.disconnect()
        car = null
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun subscribeAll(connectedCar: Car) {
        val manager = connectedCar.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager
        if (manager == null) {
            Log.e(tag, "CarPropertyManager is not available")
            onDisconnected()
            return
        }
        propertyManager = manager
        subscribe(manager, VehiclePropertyIds.PERF_VEHICLE_SPEED, SPEED_RATE_HZ)
        subscribe(manager, TRUX_DRIVE_MODE, CarPropertyManager.SENSOR_RATE_ONCHANGE)
    }

    private fun subscribe(manager: CarPropertyManager, propertyId: Int, requestedRateHz: Float) {
        val name = VehiclePropertyIds.toString(propertyId)
        val config = manager.getCarPropertyConfig(propertyId)
        if (config == null) {
            Log.w(tag, "$name is not supported on this vehicle")
            reportUnavailable(propertyId)
            return
        }
        val rateHz = sampleRate(config, requestedRateHz)
        try {
            if (manager.subscribePropertyEvents(propertyId, rateHz, callback)) {
                Log.i(tag, "Subscribed to $name at $rateHz Hz")
            } else {
                Log.w(tag, "Subscription to $name was refused")
                reportUnavailable(propertyId)
            }
        } catch (e: SecurityException) {
            Log.e(tag, "Missing permission for $name", e)
            reportUnavailable(propertyId)
        } catch (e: IllegalArgumentException) {
            Log.e(tag, "Invalid subscription for $name", e)
            reportUnavailable(propertyId)
        }
    }

    /** Continuous properties only accept rates inside the range in their config. */
    private fun sampleRate(config: CarPropertyConfig<*>, requestedRateHz: Float): Float {
        if (config.changeMode != CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_CONTINUOUS) {
            return requestedRateHz
        }
        val min = config.minSampleRate
        val max = config.maxSampleRate
        return if (max >= min) requestedRateHz.coerceIn(min, max) else requestedRateHz
    }

    private fun dispatch(value: CarPropertyValue<*>) {
        val available = value.propertyStatus == CarPropertyValue.STATUS_AVAILABLE
        when (value.propertyId) {
            VehiclePropertyIds.PERF_VEHICLE_SPEED ->
                onSpeed(if (available) value.value as? Float else null)
            TRUX_DRIVE_MODE ->
                onDriveMode(if (available) (value.value as? Int)?.let(DriveMode::fromValue) else null)
        }
    }

    private fun reportUnavailable(propertyId: Int) {
        when (propertyId) {
            VehiclePropertyIds.PERF_VEHICLE_SPEED -> onSpeed(null)
            TRUX_DRIVE_MODE -> onDriveMode(null)
        }
    }

    private fun onDisconnected() {
        // The old manager belongs to the lost connection; it is not used again.
        propertyManager = null
        onSpeed(null)
        onDriveMode(null)
    }

    private companion object {
        const val SPEED_RATE_HZ = 1f
    }
}
