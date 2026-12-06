package com.trux.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VehicleFormatTest {

    @Test
    fun zeroSpeedIsZeroKmh() {
        assertEquals(0, VehicleFormat.toKmh(0f))
    }

    @Test
    fun convertsMetersPerSecondToKmh() {
        assertEquals(36, VehicleFormat.toKmh(10f))
        assertEquals(50, VehicleFormat.toKmh(13.9f))
        assertEquals(100, VehicleFormat.toKmh(27.78f))
    }

    @Test
    fun roundsToNearestKmh() {
        assertEquals(4, VehicleFormat.toKmh(1.1f))   // 3.96
        assertEquals(3, VehicleFormat.toKmh(0.9f))   // 3.24
    }

    @Test
    fun reverseSpeedIsShownAsPositive() {
        assertEquals(18, VehicleFormat.toKmh(-5f))
    }

    @Test
    fun knownDriveModesHaveNames() {
        assertEquals("ECO", VehicleFormat.driveModeName(0))
        assertEquals("NORMAL", VehicleFormat.driveModeName(1))
        assertEquals("SPORT", VehicleFormat.driveModeName(2))
    }

    @Test
    fun unknownDriveModeHasNoName() {
        assertNull(VehicleFormat.driveModeName(3))
        assertNull(VehicleFormat.driveModeName(-1))
    }

    @Test
    fun driveModePropertyIdMatchesVhalLayout() {
        val vendorGroup = 0x20000000
        val globalArea = 0x01000000
        val int32Type = 0x00400000
        assertEquals(vendorGroup or globalArea or int32Type or 0x101, TRUX_DRIVE_MODE)
    }
}
