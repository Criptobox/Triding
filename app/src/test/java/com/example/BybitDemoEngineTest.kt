package com.example

import com.example.domain.BybitDemoEngine
import com.example.domain.BybitOptionContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BybitDemoEngineTest {

    @Test
    fun sign_getQuery_knownVector() {
        // HMAC-SHA256("testsecret", ts+apiKey+recvWindow+query) calculado fuera.
        val signature = BybitDemoEngine.sign(
            timestampMillis = 1672214996000L,
            apiKey = "testkey",
            apiSecret = "testsecret",
            payload = "category=option&baseCoin=NVDA"
        )
        assertEquals(
            "71af0b6d7913288e1ca1dc9617e2fa0ca5775d8e670882761691dabf8258ea94",
            signature
        )
    }

    @Test
    fun sign_postJson_knownVector() {
        val signature = BybitDemoEngine.sign(
            timestampMillis = 1672214996000L,
            apiKey = "testkey",
            apiSecret = "testsecret",
            payload = "{\"category\":\"option\"}"
        )
        assertEquals(
            "7d9315ea6b8bca3027f427600a8704220a5a5a1c18575e8523861ae6a769fe47",
            signature
        )
    }

    @Test
    fun parseStrike_fromContractSymbol() {
        assertEquals(150.0, BybitDemoEngine.parseStrike("NVDA-27MAR26-150-C-USDT")!!, 0.001)
        assertEquals(66000.0, BybitDemoEngine.parseStrike("BTC-25JUN27-66000-P-USDT")!!, 0.001)
        assertNull(BybitDemoEngine.parseStrike("NVDA"))
        assertNull(BybitDemoEngine.parseStrike("NVDAUSDT"))
    }

    private fun contract(
        symbol: String,
        type: String,
        strike: Double,
        delivery: Long,
        status: String = "Trading"
    ) = BybitOptionContract(
        symbol = symbol,
        baseCoin = "NVDA",
        optionsType = type,
        strike = strike,
        deliveryTimeMillis = delivery,
        tickSize = 0.01,
        minOrderQty = 0.01,
        qtyStep = 0.01,
        status = status
    )

    @Test
    fun chooseAtmPair_nearestExpiryClosestStrike() {
        val now = 1_000_000L
        val soon = now + 86_400_000L
        val later = now + 7 * 86_400_000L
        val contracts = listOf(
            contract("NVDA-X-140-C-USDT", "Call", 140.0, soon),
            contract("NVDA-X-150-C-USDT", "Call", 150.0, soon),
            contract("NVDA-X-160-C-USDT", "Call", 160.0, soon),
            contract("NVDA-X-150-P-USDT", "Put", 150.0, soon),
            contract("NVDA-Y-152-C-USDT", "Call", 152.0, later),
            contract("NVDA-Y-152-P-USDT", "Put", 152.0, later),
            // Vencido: no debe elegirse aunque el strike sea exacto.
            contract("NVDA-Z-151-C-USDT", "Call", 151.0, now - 1),
            contract("NVDA-Z-151-P-USDT", "Put", 151.0, now - 1)
        )
        val pair = BybitDemoEngine.chooseAtmPair(contracts, "NVDA", 151.0, now)
        assertNotNull(pair)
        pair!!
        assertEquals("NVDA-X-150-C-USDT", pair.call.symbol)
        assertEquals("NVDA-X-150-P-USDT", pair.put.symbol)
        assertEquals(soon, pair.deliveryTimeMillis)
    }

    @Test
    fun chooseAtmPair_noPairOrNoPrice_returnsNull() {
        val now = 1_000_000L
        val onlyCalls = listOf(
            contract("NVDA-X-150-C-USDT", "Call", 150.0, now + 86_400_000L)
        )
        assertNull(BybitDemoEngine.chooseAtmPair(onlyCalls, "NVDA", 151.0, now))
        assertNull(BybitDemoEngine.chooseAtmPair(onlyCalls, "NVDA", 0.0, now))
        assertNull(BybitDemoEngine.chooseAtmPair(emptyList(), "SPY", 500.0, now))
    }

    @Test
    fun qtyForInvestment_floorsToStepAndRespectsMinimum() {
        // $50 por pata a prima $2.30 -> 21.73 contratos -> 21.73 con paso 0.01.
        assertEquals(
            21.73,
            BybitDemoEngine.qtyForInvestment(50.0, 2.30, 0.01, 0.01)!!,
            0.000001
        )
        // Paso entero: 50/2.30 = 21.73 -> 21.
        assertEquals(
            21.0,
            BybitDemoEngine.qtyForInvestment(50.0, 2.30, 1.0, 1.0)!!,
            0.000001
        )
        // No alcanza el lote mínimo: $5 a prima $600 con mínimo 0.01.
        assertNull(BybitDemoEngine.qtyForInvestment(5.0, 600.0, 0.01, 0.01))
        assertNull(BybitDemoEngine.qtyForInvestment(0.0, 2.30, 0.01, 0.01))
        assertNull(BybitDemoEngine.qtyForInvestment(50.0, 0.0, 0.01, 0.01))
    }

    @Test
    fun takeProfitStopLoss_andFormatting() {
        assertEquals(2.53, BybitDemoEngine.takeProfitPrice(2.30, 10.0), 0.000001)
        assertEquals(2.254, BybitDemoEngine.stopLossPrice(2.30, 2.0), 0.000001)
        assertEquals("2.53", BybitDemoEngine.formatDecimal(2.53, 0.01))
        assertEquals("2.25", BybitDemoEngine.formatDecimal(2.254, 0.01))
        assertEquals("21.73", BybitDemoEngine.formatDecimal(21.73, 0.01))
        assertEquals("21", BybitDemoEngine.formatDecimal(21.0, 1.0))
        assertEquals("0.5", BybitDemoEngine.formatDecimal(0.5, 0.001))
    }

    @Test
    fun orderLinkId_uniquePerDaySymbolLegAndShort() {
        val day = 86_400_000L * 20_000
        val call = BybitDemoEngine.orderLinkId(day, "NVDA", isCall = true)
        val put = BybitDemoEngine.orderLinkId(day, "NVDA", isCall = false)
        val nextDay = BybitDemoEngine.orderLinkId(day + 86_400_000L, "NVDA", isCall = true)
        assertTrue(call != put)
        assertTrue(call != nextDay)
        assertTrue(call.length <= 36)
    }
}
