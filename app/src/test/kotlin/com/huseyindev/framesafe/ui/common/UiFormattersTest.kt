package com.huseyindev.framesafe.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class UiFormattersTest {

    @Test
    fun `celsiusToFahrenheit converts 40C to 104F and 0C to 32F`() {
        assertEquals(104.0f, celsiusToFahrenheit(40f), 0.01f)
        assertEquals(32.0f, celsiusToFahrenheit(0f), 0.01f)
    }

    @Test
    fun `formatTempValue respects useFahrenheit flag`() {
        assertEquals("40.0°C", formatTempValue(40f, useFahrenheit = false, locale = Locale.US))
        assertEquals("104.0°F", formatTempValue(40f, useFahrenheit = true, locale = Locale.US))
    }

    @Test
    fun `formatTempDeltaValue scales delta by 9 over 5 without adding 32`() {
        assertEquals("+0.6°C", formatTempDeltaValue(0.6f, useFahrenheit = false, locale = Locale.US))
        assertEquals("+1.1°F", formatTempDeltaValue(0.6f, useFahrenheit = true, locale = Locale.US))
        assertEquals("-1.8°F", formatTempDeltaValue(-1.0f, useFahrenheit = true, locale = Locale.US))
        assertEquals("±0.0°F", formatTempDeltaValue(0.0f, useFahrenheit = true, locale = Locale.US))
        assertEquals("-0.1°F", formatTempDeltaValue(-0.04f, useFahrenheit = true, locale = Locale.US))
        assertEquals("+0.1°F", formatTempDeltaValue(0.04f, useFahrenheit = true, locale = Locale.US))
    }
}
