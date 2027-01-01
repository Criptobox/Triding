package com.example

import com.example.domain.AutoOpeningEngine
import com.example.domain.LegExitReason
import com.example.domain.OptionDirection
import com.example.domain.OptionsMode
import com.example.domain.OptionsOutcome
import com.example.domain.OptionsScenario
import com.example.domain.OptionsSimTrade
import com.example.domain.PricePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoOpeningEngineTest {

    private val entryMillis = 1_000_000_000L

    /** Camino por minuto desde la entrada: precios a partir de $100. */
    private fun path(vararg prices: Double): List<PricePoint> =
        prices.mapIndexed { index, price ->
            PricePoint(entryMillis + index * 60_000L, price)
        }

    @Test
    fun bullishStrongMove_callTargetPutStop() {
        // Sube 0,4 % en 10 minutos: el call pasa del +10 % y el put toca el stop.
        val prices = (0..10).map { 100.0 + it * 0.04 }.toDoubleArray()
        val result = AutoOpeningEngine.simulate("SPY", path(*prices), 100.0)

        assertNotNull(result)
        result!!
        assertEquals(LegExitReason.TARGET, result.callExit.reason)
        assertEquals(10.0, result.callExit.resultPct, 0.001)
        assertEquals(LegExitReason.STOP, result.putExit.reason)
        assertEquals(-2.0, result.putExit.resultPct, 0.001)
        assertEquals(OptionsOutcome.STRONG_MOVE, result.outcome)
        // Neto del plan: (+10 - 2) / 2 = +4 % del principal.
        assertEquals(4.0, result.netPct, 0.001)
        assertEquals(result.netPct, result.netMoney, 0.001)
    }

    @Test
    fun bearishStrongMove_putTargetCallStop() {
        val prices = (0..10).map { 100.0 - it * 0.04 }.toDoubleArray()
        val result = AutoOpeningEngine.simulate("QQQ", path(*prices), 100.0)

        assertNotNull(result)
        result!!
        assertEquals(LegExitReason.TARGET, result.putExit.reason)
        assertEquals(10.0, result.putExit.resultPct, 0.001)
        assertEquals(LegExitReason.STOP, result.callExit.reason)
        assertEquals(OptionsOutcome.STRONG_MOVE, result.outcome)
        assertEquals(4.0, result.netPct, 0.001)
    }

    @Test
    fun whipsaw_bothLegsStop() {
        // Sube un poco (sale el put por stop), luego baja por debajo de la entrada
        // sin llegar a que el call hubiera dado objetivo: sale el call por stop.
        val result = AutoOpeningEngine.simulate(
            "AAPL",
            path(100.0, 100.10, 100.05, 99.90, 99.85),
            100.0
        )

        assertNotNull(result)
        result!!
        assertEquals(LegExitReason.STOP, result.putExit.reason)
        assertEquals(LegExitReason.STOP, result.callExit.reason)
        assertEquals(OptionsOutcome.WHIPSAW, result.outcome)
        assertEquals(-2.0, result.netPct, 0.001)
    }

    @Test
    fun flatOpen_timeCloseWithThetaAndSpread() {
        // Precio clavado 55 minutos: ninguna pata toca objetivo ni stop
        // (spread 1 % + theta ~1,4 % no llega al -2 %... con theta de 1,5 %/hora
        // a los 40 min ya suma -2 %: se acepta stop o cierre por tiempo, pero
        // el neto debe ser negativo y sin objetivo).
        val prices = DoubleArray(56) { 100.0 }
        val result = AutoOpeningEngine.simulate("MSFT", path(*prices), 100.0)

        assertNotNull(result)
        result!!
        assertTrue(result.callExit.reason != LegExitReason.TARGET)
        assertTrue(result.putExit.reason != LegExitReason.TARGET)
        assertTrue(result.netPct < 0.0)
        assertTrue(result.netPct >= -2.5)
    }

    @Test
    fun smallMove_timeCloseKeepsLegsOpen() {
        // Sube solo 0,05 % y se queda: el put toca stop, el call sigue abierto
        // hasta el cierre por tiempo con ganancia pequeña.
        val prices = doubleArrayOf(100.0, 100.05, 100.05, 100.05, 100.05, 100.05)
        val result = AutoOpeningEngine.simulate("NVDA", path(*prices), 100.0)

        assertNotNull(result)
        result!!
        assertEquals(LegExitReason.STOP, result.putExit.reason)
        assertEquals(LegExitReason.TIME_CLOSE, result.callExit.reason)
        assertEquals(OptionsOutcome.THETA_EXIT, result.outcome)
    }

    @Test
    fun emptyOrInvalidPath_returnsNull() {
        assertNull(AutoOpeningEngine.simulate("SPY", emptyList(), 100.0))
        assertNull(
            AutoOpeningEngine.simulate("SPY", listOf(PricePoint(entryMillis, 0.0)), 100.0)
        )
    }

    @Test
    fun filterSessionPoints_keeps935To1030() {
        val dayStart = 0L
        val points = listOf(
            PricePoint(9L * 60 * 60_000, 99.0), // 9:00 ET, fuera
            PricePoint((9L * 60 + 35) * 60_000, 100.0), // 9:35 ET, entrada
            PricePoint((10L * 60 + 30) * 60_000, 101.0), // 10:30 ET, cierre
            PricePoint(11L * 60 * 60_000, 102.0) // 11:00 ET, fuera
        )
        val session = AutoOpeningEngine.filterSessionPoints(points, dayStart)
        assertEquals(2, session.size)
        assertEquals(100.0, session.first().price, 0.001)
        assertEquals(101.0, session.last().price, 0.001)
    }

    @Test
    fun missingSymbols_doesNotDuplicateSameDay() {
        val dayStart = 10_000_000L
        val dayEnd = dayStart + 24L * 60 * 60 * 1000
        val trades = listOf(
            openingTrade(dayStart + 1_000, "SPY", automatic = true),
            openingTrade(dayStart + 2_000, "QQQ", automatic = false),
            // De ayer: no cuenta para hoy.
            openingTrade(dayStart - 1_000, "AAPL", automatic = true)
        )
        val missing = AutoOpeningEngine.missingSymbols(trades, dayStart, dayEnd)
        assertEquals(listOf("AAPL", "MSFT", "NVDA"), missing)

        val allDone = listOf("SPY", "QQQ", "AAPL", "MSFT", "NVDA").mapIndexed { i, sym ->
            openingTrade(dayStart + i * 1_000L, sym, automatic = true)
        }
        assertTrue(AutoOpeningEngine.missingSymbols(allDone, dayStart, dayEnd).isEmpty())
    }

    private fun openingTrade(
        timestampMillis: Long,
        symbol: String,
        automatic: Boolean
    ): OptionsSimTrade = OptionsSimTrade(
        timestampMillis = timestampMillis,
        symbol = symbol,
        direction = OptionDirection.BOTH,
        scenario = OptionsScenario.OPENING_DOUBLE,
        investment = 100.0,
        resultPct = -2.0,
        outcome = OptionsOutcome.WHIPSAW,
        mode = OptionsMode.OPENING_DOUBLE,
        automatic = automatic
    )
}
