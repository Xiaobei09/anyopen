package com.rt334.anyopen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildVersionTest {

    @Test
    fun `version name embeds the mmddhhmm build stamp`() {
        val stamp = BuildConfig.VERSION_NAME.removePrefix("1.0.")
        assertEquals(8, stamp.length)
        assertTrue(stamp.all(Char::isDigit))

        val month = stamp.substring(0, 2).toInt()
        val day = stamp.substring(2, 4).toInt()
        val hour = stamp.substring(4, 6).toInt()
        val minute = stamp.substring(6, 8).toInt()
        assertTrue(month in 1..12)
        assertTrue(day in 1..31)
        assertTrue(hour in 0..23)
        assertTrue(minute in 0..59)

        assertEquals(BuildConfig.VERSION_CODE % 100_000_000, stamp.toInt())
    }
}
