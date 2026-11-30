package io.github.michael3dprint.mybambuddy.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitsTest {
    @Test
    fun `temperature is whole degrees with a space`() {
        assertEquals("22 °C", formatTemperature(21.9))
        assertEquals("215 °C", formatTemperature(215f))
    }

    @Test
    fun `an unknown or invalid temperature is dashes`() {
        assertEquals("-- °C", formatTemperature(null))
        assertEquals("-- °C", formatTemperature(Double.NaN))
    }

    @Test
    fun `grams left is exact or approximate`() {
        assertEquals("750 g left", formatGramsLeft(750))
        assertEquals("~600 g left", formatGramsLeft(600, approximate = true))
    }
}
