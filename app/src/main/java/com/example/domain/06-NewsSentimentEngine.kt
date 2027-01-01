package com.example.domain

/** Un titular de noticias de un principal. */
data class NewsHeadline(
    val title: String,
    val publishedMillis: Long = 0L,
    val link: String = ""
)

/** Clasificación de un titular: sentimiento, fuerza y evento fuerte si lo hay. */
data class HeadlineClassification(
    val sentiment: NewsSentiment,
    /** Positivo alcista, negativo bajista; magnitud = señales encontradas. */
    val score: Int,
    /** Evento fuerte detectado (earnings, Fed, CPI…), o null. */
    val strongEvent: String?,
    /** True si el evento es macro (Fed/CPI/empleo): según el plan, no operar. */
    val isMacroStrong: Boolean
)

/** Resumen de noticias del día para un principal. */
data class SymbolNewsSummary(
    val symbol: String,
    val sentiment: NewsSentiment,
    val bullishCount: Int,
    val bearishCount: Int,
    val neutralCount: Int,
    val headlines: List<NewsHeadline>,
    val strongEvents: List<String>,
    val hasMacroStrong: Boolean
)

/**
 * Radar de noticias: sentimiento estimado por palabras clave sobre titulares en
 * inglés (Yahoo Finance). Es una estimación simple para estar al tanto de qué
 * mueve el precio a la alta o a la baja, NO análisis profesional: un titular
 * puede ser irónico, viejo o ya estar descontado por el mercado.
 */
object NewsSentimentEngine {

    private val BULLISH_WORDS = setOf(
        "beat", "beats", "surge", "surges", "surged", "upgrade", "upgraded",
        "record", "growth", "buy", "raises", "raised", "strong", "rally",
        "rallies", "jump", "jumps", "soar", "soars", "gain", "gains",
        "outperform", "bullish", "profit", "profits", "boost", "boosts",
        "win", "wins", "approval", "approved", "breakthrough", "high"
    )

    private val BEARISH_WORDS = setOf(
        "miss", "misses", "missed", "drop", "drops", "dropped", "downgrade",
        "downgraded", "lawsuit", "cut", "cuts", "weak", "fall", "falls",
        "fell", "warning", "warns", "probe", "investigation", "sell",
        "bearish", "loss", "losses", "decline", "declines", "slump",
        "layoffs", "recall", "delay", "delays", "risk", "risks", "low"
    )

    /** Frases con señal clara que una sola palabra no captura. */
    private val BULLISH_PHRASES = listOf(
        "price target raised", "raises guidance", "raises forecast",
        "better than expected", "record high", "all-time high"
    )

    private val BEARISH_PHRASES = listOf(
        "price target cut", "cuts guidance", "lowers guidance",
        "worse than expected", "record low", "profit warning"
    )

    /** Eventos fuertes: etiqueta -> (palabras clave, es macro). */
    private val STRONG_EVENTS: List<Triple<String, List<String>, Boolean>> = listOf(
        Triple("Resultados (earnings)", listOf("earnings", "quarterly results"), false),
        Triple("Guidance de la empresa", listOf("guidance", "outlook"), false),
        Triple("Fed / FOMC", listOf("federal reserve", "fomc", "powell", "rate cut", "rate hike"), true),
        Triple("CPI / inflación", listOf("cpi", "inflation", "consumer prices"), true),
        Triple("Empleo (jobs)", listOf("jobs report", "payroll", "unemployment", "jobless"), true)
    )

    fun classifyHeadline(title: String): HeadlineClassification {
        val lower = title.lowercase()
        val words = lower.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }.toSet()
        var score = 0
        score += words.count { it in BULLISH_WORDS }
        score -= words.count { it in BEARISH_WORDS }
        score += BULLISH_PHRASES.count { lower.contains(it) } * 2
        score -= BEARISH_PHRASES.count { lower.contains(it) } * 2

        var strongEvent: String? = null
        var macro = false
        for ((label, keywords, isMacro) in STRONG_EVENTS) {
            if (keywords.any { lower.contains(it) }) {
                strongEvent = label
                macro = isMacro
                break
            }
        }
        val sentiment = when {
            score > 0 -> NewsSentiment.BULLISH
            score < 0 -> NewsSentiment.BEARISH
            else -> NewsSentiment.NEUTRAL
        }
        return HeadlineClassification(sentiment, score, strongEvent, macro)
    }

    /** Sentimiento del día de un principal a partir de sus titulares recientes. */
    fun summarize(symbol: String, headlines: List<NewsHeadline>): SymbolNewsSummary {
        val classified = headlines.map { it to classifyHeadline(it.title) }
        val bullish = classified.count { it.second.sentiment == NewsSentiment.BULLISH }
        val bearish = classified.count { it.second.sentiment == NewsSentiment.BEARISH }
        val neutral = classified.size - bullish - bearish
        val totalScore = classified.sumOf { it.second.score }
        val sentiment = when {
            totalScore > 0 && bullish >= bearish -> NewsSentiment.BULLISH
            totalScore < 0 && bearish >= bullish -> NewsSentiment.BEARISH
            else -> NewsSentiment.NEUTRAL
        }
        return SymbolNewsSummary(
            symbol = symbol,
            sentiment = sentiment,
            bullishCount = bullish,
            bearishCount = bearish,
            neutralCount = neutral,
            headlines = headlines.take(3),
            strongEvents = classified.mapNotNull { it.second.strongEvent }.distinct(),
            hasMacroStrong = classified.any { it.second.isMacroStrong }
        )
    }
}
