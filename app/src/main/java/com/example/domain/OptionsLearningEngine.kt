package com.example.domain

import kotlin.math.abs

/** Estadísticas de aprendizaje de un principal (solo operaciones automáticas). */
data class SymbolLearningStats(
    val symbol: String,
    val trades: Int,
    /** Aciertos: días de movimiento fuerte. */
    val strongMoves: Int,
    val netMoney: Double,
    /** Expectancy en % neto del principal por operación. */
    val expectancyPct: Double
)

/** Resultado de re-simular el historial con una combinación objetivo/stop. */
data class VariantResult(
    val targetPct: Double,
    val stopPct: Double,
    val trades: Int,
    /** Expectancy en % neto del principal por operación re-simulada. */
    val expectancyPct: Double,
    val isCurrent: Boolean
) {
    val label: String get() = "+${trimNum(targetPct)}/−${trimNum(stopPct)}"
}

private fun trimNum(value: Double): String =
    if (value == value.toInt().toDouble()) value.toInt().toString()
    else value.toString().replace(".", ",")

/** Resultados según el sentimiento de noticias del día. */
data class SentimentLearningStats(
    val sentiment: NewsSentiment,
    val trades: Int,
    val strongMoves: Int,
    val whipsaws: Int,
    val expectancyPct: Double
)

/** Informe de aprendizaje del piloto, listo para mostrar en pantalla. */
data class LearningReport(
    /** Operaciones automáticas con características guardadas (re-simulables). */
    val analyzedTrades: Int,
    val totalAutoTrades: Int,
    val symbolStats: List<SymbolLearningStats>,
    val bestSymbol: SymbolLearningStats?,
    val worstSymbol: SymbolLearningStats?,
    /** Patrón detectado en lenguaje simple, o por qué aún no se puede decir. */
    val patternText: String,
    /** Variantes ordenadas de mejor a peor expectancy. */
    val variants: List<VariantResult>,
    val currentTargetPct: Double,
    val currentStopPct: Double,
    /** Recomendación en lenguaje simple. */
    val recommendationText: String,
    /** Parámetros recomendados si hay cambio claro; null si se mantiene la regla. */
    val recommendedTargetPct: Double?,
    val recommendedStopPct: Double?,
    /** Sugerencia sobre un principal flojo; null si ninguno cumple el freno. */
    val symbolSuggestion: String?,
    /** Operaciones que faltan para la primera recomendación de parámetros. */
    val missingForRecommendation: Int,
    /** Comparación de resultados según sentimiento de noticias. */
    val sentimentStats: List<SentimentLearningStats> = emptyList(),
    val sentimentText: String = ""
)

/**
 * Aprendizaje del piloto automático: aprende de los movimientos, aciertos y fallos
 * guardados, pero con frenos anti-sobreajuste. Con pocas operaciones cualquier
 * «patrón» es ruido, así que:
 *
 * - Solo recomienda cambiar objetivo/stop con al menos [MIN_TRADES_FOR_RECOMMENDATION]
 *   operaciones automáticas re-simulables y una mejora clara de expectancy
 *   (>= [MIN_IMPROVEMENT_PCT_POINTS] puntos % por operación) sobre la regla actual.
 * - Solo sugiere pausar/reducir un principal con al menos [MIN_TRADES_PER_SYMBOL]
 *   operaciones suyas y expectancy claramente negativa.
 * - La recomendación nunca se aplica sola: Yan la acepta o la mantiene en pantalla.
 *
 * La re-simulación usa el camino resumido cada 5 minutos guardado en cada operación,
 * así que es una aproximación (no ve el camino dentro de cada tramo de 5 minutos).
 */
object OptionsLearningEngine {

    const val MIN_TRADES_FOR_RECOMMENDATION = 15
    const val MIN_TRADES_PER_SYMBOL = 10

    /** Mejora mínima de expectancy (puntos % por operación) para recomendar cambio. */
    const val MIN_IMPROVEMENT_PCT_POINTS = 0.5

    /** Expectancy por debajo de esto (con muestra suficiente) marca principal flojo. */
    const val WEAK_SYMBOL_EXPECTANCY_PCT = -1.0

    /** Combinaciones objetivo/stop que se prueban sobre el historial. */
    val VARIANTS: List<Pair<Double, Double>> = listOf(
        8.0 to 2.0,
        10.0 to 2.0,
        12.0 to 2.0,
        10.0 to 3.0,
        15.0 to 3.0,
        10.0 to 1.5
    )

    /**
     * Re-simula una operación guardada con otros objetivo/stop usando su camino
     * resumido cada 5 minutos. Devuelve el neto % del principal, o null si la
     * operación no tiene características guardadas.
     */
    fun resimulateNetPct(
        trade: OptionsSimTrade,
        targetPct: Double,
        stopPct: Double
    ): Double? {
        val features = trade.features ?: return null
        val path = features.pathPctEvery5Min
        if (path.isEmpty()) return null
        var callPct: Double? = null
        var putPct: Double? = null
        for ((index, movePct) in path.withIndex()) {
            if (index == 0) continue
            val elapsed = index * 5.0
            if (callPct == null) {
                val pct = AutoOpeningEngine.legPct(true, movePct, elapsed)
                callPct = when {
                    pct >= targetPct -> targetPct
                    pct <= -stopPct -> -stopPct
                    else -> null
                }
            }
            if (putPct == null) {
                val pct = AutoOpeningEngine.legPct(false, movePct, elapsed)
                putPct = when {
                    pct >= targetPct -> targetPct
                    pct <= -stopPct -> -stopPct
                    else -> null
                }
            }
            if (callPct != null && putPct != null) break
        }
        val lastMove = path.last()
        val lastElapsed = (path.size - 1) * 5.0
        val finalCall = callPct ?: AutoOpeningEngine.legPct(true, lastMove, lastElapsed)
        val finalPut = putPct ?: AutoOpeningEngine.legPct(false, lastMove, lastElapsed)
        return (finalCall + finalPut) / 2.0
    }

    fun analyze(
        trades: List<OptionsSimTrade>,
        currentTargetPct: Double = OptionsPlan.OPENING_TARGET_PCT,
        currentStopPct: Double = OptionsPlan.OPENING_STOP_PCT
    ): LearningReport {
        val auto = trades.filter {
            it.automatic && it.mode == OptionsMode.OPENING_DOUBLE
        }
        val analyzable = auto.filter { it.features != null }

        val symbolStats = OptionsPlan.TOP5_SYMBOLS.map { symbol ->
            val own = auto.filter { it.symbol == symbol }
            SymbolLearningStats(
                symbol = symbol,
                trades = own.size,
                strongMoves = own.count { it.outcome == OptionsOutcome.STRONG_MOVE },
                netMoney = own.sumOf { it.resultMoney },
                expectancyPct = if (own.isEmpty()) 0.0
                else own.sumOf { it.resultPct } / own.size
            )
        }.filter { it.trades > 0 }
        val best = symbolStats.maxByOrNull { it.expectancyPct }
        val worst = symbolStats.minByOrNull { it.expectancyPct }

        val variantPairs = (VARIANTS + (currentTargetPct to currentStopPct)).distinct()
        val variants = variantPairs.map { (target, stop) ->
            val nets = analyzable.mapNotNull { resimulateNetPct(it, target, stop) }
            VariantResult(
                targetPct = target,
                stopPct = stop,
                trades = nets.size,
                expectancyPct = if (nets.isEmpty()) 0.0 else nets.sum() / nets.size,
                isCurrent = target == currentTargetPct && stop == currentStopPct
            )
        }.sortedByDescending { it.expectancyPct }

        val current = variants.firstOrNull { it.isCurrent }
        val top = variants.firstOrNull()
        val missing = maxOf(0, MIN_TRADES_FOR_RECOMMENDATION - analyzable.size)
        val currentLabel = "+${trimNum(currentTargetPct)}/−${trimNum(currentStopPct)}"

        var recommendedTarget: Double? = null
        var recommendedStop: Double? = null
        val recommendationText = when {
            analyzable.size < MIN_TRADES_FOR_RECOMMENDATION ->
                "Muestra insuficiente: van ${analyzable.size} de " +
                    "$MIN_TRADES_FOR_RECOMMENDATION operaciones automáticas. " +
                    "Seguir con $currentLabel hasta juntar la muestra; " +
                    "con menos, cualquier cambio sería sobreajuste al ruido."
            top == null || current == null ->
                "Sin datos re-simulables todavía. Seguir con $currentLabel."
            top.isCurrent ->
                "La regla actual $currentLabel es la mejor de las variantes probadas " +
                    "sobre ${analyzable.size} operaciones. Mantenerla."
            top.expectancyPct - current.expectancyPct < MIN_IMPROVEMENT_PCT_POINTS ->
                "La variante ${top.label} rinde un poco mejor en el historial, " +
                    "pero la mejora no es clara (menos de " +
                    "${trimNum(MIN_IMPROVEMENT_PCT_POINTS)} puntos por operación). " +
                    "Mantener $currentLabel y seguir juntando datos."
            else -> {
                recommendedTarget = top.targetPct
                recommendedStop = top.stopPct
                "Sobre ${analyzable.size} operaciones, la variante ${top.label} " +
                    "mejora la expectancy de " +
                    "${formatPct(current.expectancyPct)} a " +
                    "${formatPct(top.expectancyPct)} por operación. " +
                    "Recomendación: pasar a ${top.label} desde mañana si la aceptas."
            }
        }

        val weak = worst?.takeIf {
            it.trades >= MIN_TRADES_PER_SYMBOL &&
                it.expectancyPct <= WEAK_SYMBOL_EXPECTANCY_PCT
        }
        val symbolSuggestion = weak?.let {
            "${it.symbol} va flojo: ${it.trades} operaciones, expectancy " +
                "${formatPct(it.expectancyPct)} por operación. " +
                "Considera pausarlo o bajar su inversión; el piloto no lo quita solo."
        }

        return LearningReport(
            analyzedTrades = analyzable.size,
            totalAutoTrades = auto.size,
            symbolStats = symbolStats,
            bestSymbol = best,
            worstSymbol = worst,
            patternText = patternText(analyzable),
            variants = variants,
            currentTargetPct = currentTargetPct,
            currentStopPct = currentStopPct,
            recommendationText = recommendationText,
            recommendedTargetPct = recommendedTarget,
            recommendedStopPct = recommendedStop,
            symbolSuggestion = symbolSuggestion,
            missingForRecommendation = missing,
            sentimentStats = sentimentStats(auto),
            sentimentText = sentimentText(auto)
        )
    }

    /**
     * Patrón simple: neto medio cuando el rango de los primeros 5 minutos fue
     * amplio vs estrecho (corte por la mediana). Solo se afirma si hay muestra
     * y la diferencia es clara; si no, se dice que aún no se ve patrón.
     */
    private fun patternText(analyzable: List<OptionsSimTrade>): String {
        if (analyzable.size < MIN_TRADES_FOR_RECOMMENDATION) {
            return "Aún no hay operaciones suficientes para ver patrones " +
                "(${analyzable.size}/$MIN_TRADES_FOR_RECOMMENDATION)."
        }
        val ranges = analyzable.map { it.features!!.first5RangePct }.sorted()
        val median = ranges[ranges.size / 2]
        val wide = analyzable.filter { it.features!!.first5RangePct >= median }
        val narrow = analyzable.filter { it.features!!.first5RangePct < median }
        if (wide.size < 5 || narrow.size < 5) {
            return "Sin patrón claro todavía en el rango de los primeros 5 minutos."
        }
        val wideNet = wide.sumOf { it.resultPct } / wide.size
        val narrowNet = narrow.sumOf { it.resultPct } / narrow.size
        return when {
            abs(wideNet - narrowNet) < MIN_IMPROVEMENT_PCT_POINTS ->
                "El rango de los primeros 5 minutos no separa ganadores de " +
                    "perdedores por ahora (amplio ${formatPct(wideNet)} en " +
                    "${wide.size} ops vs estrecho ${formatPct(narrowNet)} en " +
                    "${narrow.size} ops)."
            wideNet > narrowNet ->
                "Cuando los primeros 5 minutos se mueven amplio, el neto medio es " +
                    "${formatPct(wideNet)} (${wide.size} ops); cuando abren " +
                    "estrechos, ${formatPct(narrowNet)} (${narrow.size} ops). " +
                    "La apertura con movimiento ayuda a la regla."
            else ->
                "Cuando los primeros 5 minutos abren estrechos, el neto medio es " +
                    "${formatPct(narrowNet)} (${narrow.size} ops); cuando se mueven " +
                    "amplio, ${formatPct(wideNet)} (${wide.size} ops). " +
                    "Ojo con las aperturas violentas: dan latigazo."
        }
    }

    fun sentimentStats(auto: List<OptionsSimTrade>): List<SentimentLearningStats> =
        NewsSentiment.entries.map { sentiment ->
            val own = auto.filter { it.newsSentiment == sentiment }
            SentimentLearningStats(
                sentiment = sentiment,
                trades = own.size,
                strongMoves = own.count { it.outcome == OptionsOutcome.STRONG_MOVE },
                whipsaws = own.count { it.outcome == OptionsOutcome.WHIPSAW },
                expectancyPct = if (own.isEmpty()) 0.0
                else own.sumOf { it.resultPct } / own.size
            )
        }.filter { it.trades > 0 }

    /**
     * ¿Anticipan las noticias el movimiento fuerte o el latigazo? Solo se afirma
     * con muestra suficiente en cada grupo; si no, solo conteos.
     */
    fun sentimentText(auto: List<OptionsSimTrade>): String {
        val stats = sentimentStats(auto)
        val withNews = stats.sumOf { it.trades }
        if (withNews == 0) {
            return "Todavía no hay operaciones con sentimiento de noticias guardado."
        }
        val counts = stats.joinToString(" · ") {
            "${it.sentiment.label.lowercase()} ${it.trades} ops " +
                "(${it.strongMoves} fuertes, ${it.whipsaws} latigazos)"
        }
        val enough = withNews >= MIN_TRADES_FOR_RECOMMENDATION &&
            stats.all { it.trades >= 5 }
        if (!enough) {
            return "Noticias vs resultado, solo conteos por ahora " +
                "(muestra insuficiente para concluir): $counts."
        }
        val best = stats.maxByOrNull { it.expectancyPct }
        val worst = stats.minByOrNull { it.expectancyPct }
        return if (best != null && worst != null && best != worst &&
            best.expectancyPct - worst.expectancyPct >= MIN_IMPROVEMENT_PCT_POINTS
        ) {
            "Con noticias ${best.sentiment.label.lowercase()}s el neto medio es " +
                "${formatPct(best.expectancyPct)} (${best.trades} ops) y con " +
                "${worst.sentiment.label.lowercase()}s " +
                "${formatPct(worst.expectancyPct)} (${worst.trades} ops): " +
                "el sentimiento sí parece anticipar algo. Detalle: $counts."
        } else {
            "El sentimiento de noticias no separa resultados por ahora. " +
                "Detalle: $counts."
        }
    }

    private fun formatPct(value: Double): String {
        val sign = if (value >= 0) "+" else "−"
        val rounded = kotlin.math.round(abs(value) * 100.0) / 100.0
        return "$sign${trimNum(rounded)} %"
    }
}
