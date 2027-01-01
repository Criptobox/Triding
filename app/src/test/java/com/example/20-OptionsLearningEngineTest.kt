package com.example

import com.example.domain.OpeningMoveFeatures
import com.example.domain.OptionDirection
import com.example.domain.OptionsLearningEngine
import com.example.domain.OptionsMode
import com.example.domain.OptionsOutcome
import com.example.domain.OptionsScenario
import com.example.domain.OptionsSimTrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionsLearningEngineTest {

    /**
     * Camino que sube gradual hasta +0,35 % y luego vuelve a cero: con objetivo
     * +12 el call captura más que con +10, y con +15 no llega y sale por stop.
     */
    private fun strongPath(): List<Double> =
        listOf(0.0, 0.15, 0.35, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)

    private fun autoTrade(
        symbol: String,
        resultPct: Double,
        outcome: OptionsOutcome,
        path: List<Double> = strongPath(),
        first5Range: Double = 0.20,
        timestamp: Long = 1_000_000L
    ): OptionsSimTrade = OptionsSimTrade(
        timestampMillis = timestamp,
        symbol = symbol,
        direction = OptionDirection.BOTH,
        scenario = OptionsScenario.OPENING_DOUBLE,
        investment = 100.0,
        resultPct = resultPct,
        outcome = outcome,
        mode = OptionsMode.OPENING_DOUBLE,
        automatic = true,
        features = OpeningMoveFeatures(
            underlyingChangePct = path.last(),
            maxUpPct = path.maxOrNull() ?: 0.0,
            maxDownPct = path.minOrNull() ?: 0.0,
            first5RangePct = first5Range,
            pathPctEvery5Min = path
        )
    )

    @Test
    fun symbolStats_bestAndWorst() {
        val trades = listOf(
            autoTrade("SPY", 4.0, OptionsOutcome.STRONG_MOVE),
            autoTrade("SPY", 4.0, OptionsOutcome.STRONG_MOVE, timestamp = 2_000_000L),
            autoTrade("NVDA", -2.0, OptionsOutcome.WHIPSAW),
            autoTrade("NVDA", -2.0, OptionsOutcome.WHIPSAW, timestamp = 2_000_000L)
        )
        val report = OptionsLearningEngine.analyze(trades)
        assertEquals(4, report.analyzedTrades)
        assertEquals("SPY", report.bestSymbol?.symbol)
        assertEquals("NVDA", report.worstSymbol?.symbol)
        val spy = report.symbolStats.first { it.symbol == "SPY" }
        assertEquals(2, spy.strongMoves)
        assertEquals(8.0, spy.netMoney, 0.001)
        assertEquals(4.0, spy.expectancyPct, 0.001)
    }

    @Test
    fun insufficientSample_noRecommendation() {
        val trades = (1..5).map {
            autoTrade("SPY", 4.0, OptionsOutcome.STRONG_MOVE, timestamp = it * 1_000_000L)
        }
        val report = OptionsLearningEngine.analyze(trades)
        assertNull(report.recommendedTargetPct)
        assertEquals(10, report.missingForRecommendation)
        assertTrue(report.recommendationText.contains("Muestra insuficiente"))
    }

    @Test
    fun clearWinner_recommendsVariantAndOrdersVariants() {
        // 15 operaciones donde +12/−2 captura 1 punto más por operación que +10/−2.
        val symbols = listOf("SPY", "QQQ", "AAPL", "MSFT", "NVDA")
        val trades = (0 until 15).map { i ->
            autoTrade(
                symbols[i % symbols.size], 4.0, OptionsOutcome.STRONG_MOVE,
                timestamp = (i + 1) * 1_000_000L
            )
        }
        val report = OptionsLearningEngine.analyze(trades)
        assertEquals(15, report.analyzedTrades)
        assertEquals(0, report.missingForRecommendation)
        // Variantes ordenadas de mejor a peor; la primera es +12/−2.
        assertEquals(12.0, report.variants.first().targetPct, 0.001)
        assertEquals(2.0, report.variants.first().stopPct, 0.001)
        assertTrue(
            report.variants.zipWithNext().all { (a, b) ->
                a.expectancyPct >= b.expectancyPct
            }
        )
        assertNotNull(report.recommendedTargetPct)
        assertEquals(12.0, report.recommendedTargetPct!!, 0.001)
        assertEquals(2.0, report.recommendedStopPct!!, 0.001)
    }

    @Test
    fun weakSymbol_onlySuggestedWithEnoughTrades() {
        val few = (1..5).map {
            autoTrade("NVDA", -2.0, OptionsOutcome.WHIPSAW, timestamp = it * 1_000_000L)
        }
        assertNull(OptionsLearningEngine.analyze(few).symbolSuggestion)

        val many = (1..10).map {
            autoTrade("NVDA", -2.0, OptionsOutcome.WHIPSAW, timestamp = it * 1_000_000L)
        }
        val suggestion = OptionsLearningEngine.analyze(many).symbolSuggestion
        assertNotNull(suggestion)
        assertTrue(suggestion!!.contains("NVDA"))
    }

    @Test
    fun resimulate_withoutFeatures_returnsNull() {
        val trade = autoTrade("SPY", 4.0, OptionsOutcome.STRONG_MOVE)
            .copy(features = null)
        assertNull(OptionsLearningEngine.resimulateNetPct(trade, 12.0, 2.0))
        // Y las operaciones sin características no cuentan como analizadas.
        val report = OptionsLearningEngine.analyze(listOf(trade))
        assertEquals(0, report.analyzedTrades)
        assertEquals(1, report.totalAutoTrades)
    }
}
