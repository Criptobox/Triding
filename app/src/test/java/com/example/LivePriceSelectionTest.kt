package com.example

import com.example.data.remote.LiveQuote
import com.example.domain.selectDisplayPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LivePriceSelectionTest {

    @Test
    fun `con cotizacion real manda el precio en vivo`() {
        val quote = LiveQuote("NVDA", 201.50, 1.25, "Yahoo", 1_000L)
        val display = selectDisplayPrice("NVDA", 148.75, 2.31, quote)
        assertTrue(display.isLive)
        assertEquals(201.50, display.price, 0.001)
        assertEquals(1.25, display.changePct, 0.001)
        assertEquals("Yahoo", display.sourceLabel)
    }

    @Test
    fun `sin cotizacion el semilla se marca como ejemplo`() {
        val display = selectDisplayPrice("NVDA", 148.75, 2.31, null)
        assertFalse(display.isLive)
        assertEquals(148.75, display.price, 0.001)
        assertEquals("Ejemplo · sin conexión", display.sourceLabel)
    }

    @Test
    fun `simbolo inventado nunca se muestra como real`() {
        val quote = LiveQuote("ORN", 9.99, 5.0, "Yahoo", 1_000L)
        val display = selectDisplayPrice("ORN", 3.20, 0.40, quote)
        assertFalse(display.isLive)
        assertEquals(3.20, display.price, 0.001)
    }

    @Test
    fun `cotizacion en cero no sustituye al semilla`() {
        val quote = LiveQuote("BTC", 0.0, 0.0, "CoinGecko", 1_000L)
        val display = selectDisplayPrice("BTC", 104250.0, 2.18, quote)
        assertFalse(display.isLive)
        assertEquals(104250.0, display.price, 0.001)
    }
}
