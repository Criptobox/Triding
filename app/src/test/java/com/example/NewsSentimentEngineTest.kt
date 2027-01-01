package com.example

import com.example.domain.NewsHeadline
import com.example.domain.NewsSentiment
import com.example.domain.NewsSentimentEngine
import com.example.domain.OptionDirection
import com.example.domain.OptionsLearningEngine
import com.example.domain.OptionsMode
import com.example.domain.OptionsOutcome
import com.example.domain.OptionsScenario
import com.example.domain.OptionsSimTrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsSentimentEngineTest {

    @Test
    fun bullishHeadline() {
        val result = NewsSentimentEngine.classifyHeadline(
            "Nvidia stock surges after earnings beat and raised guidance"
        )
        assertEquals(NewsSentiment.BULLISH, result.sentiment)
        assertTrue(result.score > 0)
    }

    @Test
    fun bearishHeadline() {
        val result = NewsSentimentEngine.classifyHeadline(
            "Apple shares drop after downgrade and weak demand warning"
        )
        assertEquals(NewsSentiment.BEARISH, result.sentiment)
        assertTrue(result.score < 0)
    }

    @Test
    fun neutralHeadline() {
        val result = NewsSentimentEngine.classifyHeadline(
            "Microsoft announces annual shareholder meeting date"
        )
        assertEquals(NewsSentiment.NEUTRAL, result.sentiment)
        assertEquals(0, result.score)
    }

    @Test
    fun strongEvents_earningsAndMacro() {
        val earnings = NewsSentimentEngine.classifyHeadline(
            "Tesla quarterly results due after the close"
        )
        assertEquals("Resultados (earnings)", earnings.strongEvent)
        assertFalse(earnings.isMacroStrong)

        val fed = NewsSentimentEngine.classifyHeadline(
            "Federal Reserve signals rate cut as inflation cools"
        )
        assertEquals("Fed / FOMC", fed.strongEvent)
        assertTrue(fed.isMacroStrong)

        val cpi = NewsSentimentEngine.classifyHeadline(
            "CPI inflation report beats expectations"
        )
        assertTrue(cpi.isMacroStrong)
    }

    @Test
    fun summarize_countsAndSentiment() {
        val summary = NewsSentimentEngine.summarize(
            "NVDA",
            listOf(
                NewsHeadline("Nvidia surges to record high on strong growth"),
                NewsHeadline("Analyst upgrade: buy Nvidia, price target raised"),
                NewsHeadline("Nvidia announces developer conference")
            )
        )
        assertEquals(NewsSentiment.BULLISH, summary.sentiment)
        assertEquals(2, summary.bullishCount)
        assertEquals(1, summary.neutralCount)
        assertFalse(summary.hasMacroStrong)
    }

    @Test
    fun sentimentComparison_countsWithBrake() {
        fun trade(sentiment: NewsSentiment, pct: Double, outcome: OptionsOutcome) =
            OptionsSimTrade(
                timestampMillis = 1_000_000L,
                symbol = "SPY",
                direction = OptionDirection.BOTH,
                scenario = OptionsScenario.OPENING_DOUBLE,
                investment = 100.0,
                resultPct = pct,
                outcome = outcome,
                mode = OptionsMode.OPENING_DOUBLE,
                automatic = true,
                newsSentiment = sentiment
            )
        val trades = listOf(
            trade(NewsSentiment.BULLISH, 4.0, OptionsOutcome.STRONG_MOVE),
            trade(NewsSentiment.BULLISH, 4.0, OptionsOutcome.STRONG_MOVE),
            trade(NewsSentiment.BEARISH, -2.0, OptionsOutcome.WHIPSAW)
        )
        val stats = OptionsLearningEngine.sentimentStats(trades)
        val bullish = stats.first { it.sentiment == NewsSentiment.BULLISH }
        assertEquals(2, bullish.trades)
        assertEquals(2, bullish.strongMoves)
        assertEquals(4.0, bullish.expectancyPct, 0.001)
        // Muestra insuficiente: solo conteos, sin concluir.
        val text = OptionsLearningEngine.sentimentText(trades)
        assertTrue(text.contains("solo conteos"))
    }
}
