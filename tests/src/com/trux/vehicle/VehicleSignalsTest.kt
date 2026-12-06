package com.trux.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VehicleSignalsTest {

    @Test
    fun zeroSpeedIsZeroKmh() {
        assertEquals(0, SpeedFormat.toKmh(0f))
    }

    @Test
    fun convertsMetersPerSecondToKmh() {
        assertEquals(36, SpeedFormat.toKmh(10f))
        assertEquals(50, SpeedFormat.toKmh(13.9f))
        assertEquals(100, SpeedFormat.toKmh(27.78f))
    }

    @Test
    fun roundsToNearestKmh() {
        assertEquals(4, SpeedFormat.toKmh(1.1f))   // 3.96
        assertEquals(3, SpeedFormat.toKmh(0.9f))   // 3.24
    }

    @Test
    fun reverseSpeedIsShownAsPositive() {
        assertEquals(18, SpeedFormat.toKmh(-5f))
    }

    @Test
    fun invalidSpeedHasNoValue() {
        assertNull(SpeedFormat.toKmh(Float.NaN))
        assertNull(SpeedFormat.toKmh(Float.POSITIVE_INFINITY))
        assertNull(SpeedFormat.toKmh(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun fromValueMapsKnownValues() {
        assertEquals(DriveMode.ECO, DriveMode.fromValue(0))
        assertEquals(DriveMode.NORMAL, DriveMode.fromValue(1))
        assertEquals(DriveMode.SPORT, DriveMode.fromValue(2))
    }

    @Test
    fun fromValueReturnsNullForUnknown() {
        assertNull(DriveMode.fromValue(3))
        assertNull(DriveMode.fromValue(-1))
    }

    @Test
    fun valuesRoundTrip() {
        DriveMode.entries.forEach { assertEquals(it, DriveMode.fromValue(it.value)) }
    }

    @Test
    fun driveModePropertyIdMatchesVhalLayout() {
        val vendorGroup = 0x20000000
        val globalArea = 0x01000000
        val int32Type = 0x00400000
        assertEquals(vendorGroup or globalArea or int32Type or 0x101, TRUX_DRIVE_MODE)
    }
}
