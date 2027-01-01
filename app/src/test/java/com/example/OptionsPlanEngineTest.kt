package com.example

import com.example.domain.OptionDirection
import com.example.domain.OptionsMode
import com.example.domain.OptionsOutcome
import com.example.domain.OptionsPlan
import com.example.domain.OptionsScenario
import com.example.domain.OptionsSimStatsEngine
import com.example.domain.OptionsSimTrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionsPlanEngineTest {

    @Test
    fun targetAndStop_arePercentOfInvestment() {
        assertEquals(30.0, OptionsPlan.targetMoney(100.0), 0.001)
        assertEquals(10.0, OptionsPlan.stopMoney(100.0), 0.001)
        assertEquals(1.30, OptionsPlan.targetPremium(1.00), 0.001)
        assertEquals(0.90, OptionsPlan.stopPremium(1.00), 0.001)
    }

    @Test
    fun maxInvestment_comesFromOnePercentRisk() {
        // Cuenta $1,000 -> riesgo $10 -> con stop de 10 % la inversión máxima es $100.
        assertEquals(10.0, OptionsPlan.riskMoney(1000.0), 0.001)
        assertEquals(100.0, OptionsPlan.maxInvestment(1000.0), 0.001)
        assertFalse(OptionsPlan.exceedsRisk(1000.0, 100.0))
        assertTrue(OptionsPlan.exceedsRisk(1000.0, 150.0))
    }

    @Test
    fun rangeAndNews_areNotTradable() {
        assertFalse(OptionsScenario.RANGE.tradable)
        assertFalse(OptionsScenario.NEWS.tradable)
        assertTrue(OptionsScenario.UPTREND.tradable)
        assertTrue(OptionsScenario.DOWNTREND.tradable)
        assertTrue(OptionsScenario.BREAKOUT.tradable)
        assertEquals(OptionDirection.CALL, OptionsScenario.UPTREND.suggestedDirection)
        assertEquals(OptionDirection.PUT, OptionsScenario.DOWNTREND.suggestedDirection)
    }

    @Test
    fun windows_matchPlan() {
        assertTrue(OptionsPlan.isInWindow(10 * 60))
        assertTrue(OptionsPlan.isInWindow(11 * 60 + 30))
        assertFalse(OptionsPlan.isInWindow(12 * 60))
        assertTrue(OptionsPlan.isInWindow(14 * 60 + 30))
        assertTrue(OptionsPlan.isInWindow(15 * 60 + 45))
        assertFalse(OptionsPlan.isInWindow(16 * 60))
    }

    @Test
    fun stats_computeWinRateNetAndExpectancy() {
        val dayStart = 1_000_000L
        val trades = listOf(
            trade(dayStart + 1, OptionsPlan.TARGET_PCT, OptionsOutcome.TARGET),
            trade(dayStart + 2, -OptionsPlan.STOP_PCT, OptionsOutcome.STOP),
            trade(dayStart + 3, -OptionsPlan.STOP_PCT, OptionsOutcome.STOP)
        )
        val stats = OptionsSimStatsEngine.compute(trades, account = 1000.0, dayStartMillis = dayStart)

        assertEquals(3, stats.totalTrades)
        assertEquals(1, stats.wins)
        assertEquals(2, stats.losses)
        assertEquals(33.33, stats.winRatePct, 0.01)
        // +$30 - $10 - $10 = +$10 sobre inversiones de $100.
        assertEquals(10.0, stats.netMoney, 0.001)
        assertEquals(10.0 / 3.0, stats.expectancyPerTrade, 0.001)
        assertEquals(-2, stats.currentStreak)
        assertEquals(3, stats.tradesToday)
        assertEquals(2, stats.consecutiveLossesToday)
        assertTrue(stats.dailyLimitReached)
    }

    @Test
    fun stats_emptyJournalIsZero() {
        val stats = OptionsSimStatsEngine.compute(emptyList(), account = 1000.0, dayStartMillis = 0L)
        assertEquals(0, stats.totalTrades)
        assertEquals(0.0, stats.netMoney, 0.001)
        assertFalse(stats.dailyLimitReached)
    }

    @Test
    fun openingDouble_splitsInvestmentHalfCallHalfPut() {
        assertEquals(50.0, OptionsPlan.openingLegInvestment(100.0), 0.001)
        assertEquals(listOf("SPY", "QQQ", "AAPL", "MSFT", "NVDA"), OptionsPlan.TOP5_SYMBOLS)
    }

    @Test
    fun openingDouble_strongMoveIsPlusFourPercent() {
        // $100 por principal: mitad ganadora +10 % = +$5, mitad perdedora -2 % = -$1.
        assertEquals(4.0, OptionsPlan.openingStrongMoveMoney(100.0), 0.001)
        assertEquals(4.0, OptionsPlan.openingStrongMovePct(), 0.001)
    }

    @Test
    fun openingDouble_whipsawIsMinusTwoPercent() {
        assertEquals(2.0, OptionsPlan.openingWhipsawMoney(100.0), 0.001)
        assertEquals(-2.0, OptionsPlan.openingWhipsawPct(), 0.001)
    }

    @Test
    fun openingDouble_fiveSummary() {
        val summary = OptionsPlan.openingFiveSummary(100.0)
        assertEquals(500.0, summary.totalInvestment, 0.001)
        assertEquals(50.0, summary.legInvestment, 0.001)
        // Las 5 con movimiento fuerte: 5 x +$4. Las 5 con latigazo: 5 x -$2.
        assertEquals(20.0, summary.allStrongMoveMoney, 0.001)
        assertEquals(-10.0, summary.allWhipsawMoney, 0.001)
        // Cuenta $1,000: si las 5 dan latigazo no se debe pasar del 1 % ($10),
        // así que máximo $100 por principal.
        assertEquals(100.0, OptionsPlan.openingMaxInvestmentPerSymbol(1000.0), 0.001)
        assertFalse(OptionsPlan.openingExceedsRisk(1000.0, 100.0))
        assertTrue(OptionsPlan.openingExceedsRisk(1000.0, 150.0))
    }

    @Test
    fun stats_canBeReadPerMode() {
        val dayStart = 1_000_000L
        val trades = listOf(
            openingTrade(dayStart + 1, "SPY", OptionsPlan.openingStrongMovePct()),
            openingTrade(dayStart + 2, "QQQ", OptionsPlan.openingWhipsawPct()),
            trade(dayStart + 3, OptionsPlan.TARGET_PCT, OptionsOutcome.TARGET)
        )
        val opening = OptionsSimStatsEngine.computeForMode(
            trades, OptionsMode.OPENING_DOUBLE, account = 1000.0, dayStartMillis = dayStart
        )
        val directional = OptionsSimStatsEngine.computeForMode(
            trades, OptionsMode.DIRECTIONAL, account = 1000.0, dayStartMillis = dayStart
        )
        assertEquals(2, opening.totalTrades)
        assertEquals(1, opening.wins)
        // +$4 - $2 = +$2 sobre $100 por principal.
        assertEquals(2.0, opening.netMoney, 0.001)
        assertEquals(1, directional.totalTrades)
        assertEquals(30.0, directional.netMoney, 0.001)

        // Registrar las 5 principales en un día no bloquea por el máximo direccional de 3,
        // pero la sexta apertura sí llega al límite del modo.
        val fiveOpening = OptionsPlan.TOP5_SYMBOLS.mapIndexed { index, symbol ->
            openingTrade(dayStart + 10 + index, symbol, OptionsPlan.openingWhipsawPct())
        }
        val fiveStats = OptionsSimStatsEngine.compute(
            fiveOpening, account = 1000.0, dayStartMillis = dayStart
        )
        assertEquals(5, fiveStats.openingTradesToday)
        assertTrue(fiveStats.openingDailyLimitReached)
        assertFalse(fiveStats.directionalDailyLimitReached)
    }

    private fun openingTrade(
        timestampMillis: Long,
        symbol: String,
        resultPct: Double
    ): OptionsSimTrade = OptionsSimTrade(
        timestampMillis = timestampMillis,
        symbol = symbol,
        direction = OptionDirection.BOTH,
        scenario = OptionsScenario.OPENING_DOUBLE,
        investment = 100.0,
        resultPct = resultPct,
        outcome = if (resultPct > 0) OptionsOutcome.STRONG_MOVE else OptionsOutcome.WHIPSAW,
        mode = OptionsMode.OPENING_DOUBLE
    )

    private fun trade(
        timestampMillis: Long,
        resultPct: Double,
        outcome: OptionsOutcome
    ): OptionsSimTrade = OptionsSimTrade(
        timestampMillis = timestampMillis,
        symbol = "SPY",
        direction = OptionDirection.CALL,
        scenario = OptionsScenario.UPTREND,
        investment = 100.0,
        resultPct = resultPct,
        outcome = outcome
    )
}
