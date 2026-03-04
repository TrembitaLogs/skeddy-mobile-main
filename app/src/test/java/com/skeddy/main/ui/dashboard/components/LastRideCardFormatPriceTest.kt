package com.skeddy.main.ui.dashboard.components

import org.junit.Assert.assertEquals
import org.junit.Test

class LastRideCardFormatPriceTest {

    @Test
    fun `formatPrice formats whole dollar amount with two decimals`() {
        assertEquals("25.00", formatPrice(25.0))
    }

    @Test
    fun `formatPrice formats cents correctly`() {
        assertEquals("25.50", formatPrice(25.50))
    }

    @Test
    fun `formatPrice rounds to two decimal places`() {
        assertEquals("25.99", formatPrice(25.994))
        assertEquals("26.00", formatPrice(25.999))
    }

    @Test
    fun `formatPrice handles large amounts`() {
        assertEquals("300.00", formatPrice(300.0))
        assertEquals("1250.75", formatPrice(1250.75))
    }

    @Test
    fun `formatPrice handles small amounts`() {
        assertEquals("10.00", formatPrice(10.0))
        assertEquals("0.50", formatPrice(0.50))
    }

    @Test
    fun `formatPrice uses dot as decimal separator`() {
        val result = formatPrice(25.50)
        assertEquals("25.50", result)
        assert('.' in result) { "Expected dot as decimal separator" }
    }
}
