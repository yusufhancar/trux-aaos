package com.trux.vehiclemonitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DriveModeTest {

    @Test
    fun fromValueMapsKnownValues() {
        assertEquals(DriveMode.ECO, DriveMode.fromValue(0))
        assertEquals(DriveMode.NORMAL, DriveMode.fromValue(1))
        assertEquals(DriveMode.SPORT, DriveMode.fromValue(2))
    }

    @Test
    fun fromValueReturnsNullForUnknown() {
        assertNull(DriveMode.fromValue(7))
    }

    @Test
    fun valuesRoundTrip() {
        DriveMode.entries.forEach { assertEquals(it, DriveMode.fromValue(it.value)) }
    }

    @Test
    fun propertyIdIsSharedWithLauncher() {
        assertEquals(0x21400101, TRUX_DRIVE_MODE)
    }
}
