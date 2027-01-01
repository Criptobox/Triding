package com.example.domain

import kotlin.math.max

/** Un precio del subyacente en un instante (vela de 1 minuto). */
data class PricePoint(
    val timestampMillis: Long,
    val price: Double
)

enum class LegExitReason(val label: String) {
    TARGET("objetivo"),
    STOP("stop"),
    TIME_CLOSE("cierre 10:30 ET")
}

/** Salida de una pata (call o put) de la apertura doble automática. */
data class LegExit(
    val isCall: Boolean,
    val exitTimestampMillis: Long,
    val reason: LegExitReason,
    /** % de la pata sobre lo invertido en esa pata (+10 objetivo, −2 stop, o el del cierre). */
    val resultPct: Double
)

/** Resultado completo de un principal en la apertura doble automática. */
data class AutoOpeningResult(
    val symbol: String,
    val entryTimestampMillis: Long,
    val entryPrice: Double,
    val callExit: LegExit,
    val putExit: LegExit,
    val investmentPerSymbol: Double,
    /** Neto sobre lo invertido en el principal: (call % + put %) / 2. */
    val netPct: Double,
    val netMoney: Double,
    val outcome: OptionsOutcome,
    /** Características del movimiento para que el piloto aprenda de esta operación. */
    val features: OpeningMoveFeatures,
    val targetPct: Double,
    val stopPct: Double
)

/**
 * Piloto automático de la apertura doble (SOLO simulación, sin broker ni órdenes reales).
 *
 * No hay feed gratuito fiable de primas de opciones, así que la prima se ESTIMA con un
 * modelo simple y declarado (ver constantes). El % de cada pata se deriva del movimiento
 * % del subyacente desde la entrada:
 *
 *   % pata ≈ ± (delta / primaEstimada) × movimiento % del subyacente
 *            − theta acumulado − costo de spread
 *
 * con signo + para el call si el subyacente sube y para el put si baja. Es una
 * aproximación lineal (delta constante, sin gamma ni cambios de volatilidad): sirve para
 * probar la regla +10/−2 de Yan con precios reales del subyacente, pero el resultado NO
 * es el precio real de ninguna opción.
 */
object AutoOpeningEngine {

    /** Delta supuesto de una opción at-the-money. */
    const val DELTA = 0.50

    /**
     * Prima ATM semanal estimada como fracción del precio del subyacente (1,2 %).
     * Ej.: SPY a $600 -> prima estimada ≈ $7.20. Con delta 0,50, un movimiento del
     * subyacente de +0,24 % mueve la prima del call ≈ +10 %.
     */
    const val ESTIMATED_PREMIUM_FRACTION = 0.012

    /** Apalancamiento del modelo: % de prima por cada 1 % que se mueve el subyacente. */
    val LEVERAGE: Double get() = DELTA / ESTIMATED_PREMIUM_FRACTION

    /** Costo de spread al entrar, en % de la prima puesta en la pata (se paga al abrir). */
    const val SPREAD_COST_PCT = 1.0

    /** Theta aproximado: % de la prima que se pierde por hora en una semanal ATM. */
    const val THETA_PCT_PER_HOUR = 1.5

    /** % estimado de una pata dado el movimiento % del subyacente y el tiempo pasado. */
    fun legPct(isCall: Boolean, underlyingMovePct: Double, elapsedMinutes: Double): Double {
        val directional = if (isCall) underlyingMovePct else -underlyingMovePct
        val theta = THETA_PCT_PER_HOUR * max(0.0, elapsedMinutes) / 60.0
        return LEVERAGE * directional - theta - SPREAD_COST_PCT
    }

    /**
     * Simula la apertura doble de un principal sobre el camino de precios por minuto.
     * El primer punto es la entrada (9:35 ET) y el último el cierre forzado (10:30 ET o
     * el último dato disponible). Cada pata sale al tocar +10 % (objetivo) o −2 % (stop),
     * registrados exactos como órdenes límite/stop: con velas de 1 minuto no se ve el
     * camino dentro del minuto, y una orden stop saltaría al tocar el nivel, no al
     * cierre de la vela. Lo que quede abierto se cierra al final al % que lleve.
     *
     * Devuelve null si no hay al menos el punto de entrada con precio válido.
     */
    fun simulate(
        symbol: String,
        points: List<PricePoint>,
        investmentPerSymbol: Double,
        targetPct: Double = OptionsPlan.OPENING_TARGET_PCT,
        stopPct: Double = OptionsPlan.OPENING_STOP_PCT
    ): AutoOpeningResult? {
        val sorted = points.filter { it.price > 0.0 }.sortedBy { it.timestampMillis }
        val entry = sorted.firstOrNull() ?: return null

        var callExit: LegExit? = null
        var putExit: LegExit? = null

        for (point in sorted.drop(1)) {
            if (callExit != null && putExit != null) break
            val movePct = (point.price - entry.price) / entry.price * 100.0
            val elapsed = (point.timestampMillis - entry.timestampMillis) / 60_000.0
            if (callExit == null) {
                callExit = checkExit(true, point.timestampMillis, legPct(true, movePct, elapsed), targetPct, stopPct)
            }
            if (putExit == null) {
                putExit = checkExit(false, point.timestampMillis, legPct(false, movePct, elapsed), targetPct, stopPct)
            }
        }

        // Cierre forzado de lo que siga abierto, al último punto disponible.
        val last = sorted.last()
        val lastMovePct = (last.price - entry.price) / entry.price * 100.0
        val lastElapsed = (last.timestampMillis - entry.timestampMillis) / 60_000.0
        val finalCall = callExit ?: LegExit(
            isCall = true,
            exitTimestampMillis = last.timestampMillis,
            reason = LegExitReason.TIME_CLOSE,
            resultPct = legPct(true, lastMovePct, lastElapsed)
        )
        val finalPut = putExit ?: LegExit(
            isCall = false,
            exitTimestampMillis = last.timestampMillis,
            reason = LegExitReason.TIME_CLOSE,
            resultPct = legPct(false, lastMovePct, lastElapsed)
        )

        val netPct = (finalCall.resultPct + finalPut.resultPct) / 2.0
        val outcome = when {
            (finalCall.reason == LegExitReason.TARGET &&
                finalPut.reason == LegExitReason.STOP) ||
                (finalPut.reason == LegExitReason.TARGET &&
                    finalCall.reason == LegExitReason.STOP) ->
                OptionsOutcome.STRONG_MOVE
            finalCall.reason == LegExitReason.STOP &&
                finalPut.reason == LegExitReason.STOP ->
                OptionsOutcome.WHIPSAW
            else -> OptionsOutcome.THETA_EXIT
        }
        val investment = max(0.0, investmentPerSymbol)
        return AutoOpeningResult(
            symbol = symbol,
            entryTimestampMillis = entry.timestampMillis,
            entryPrice = entry.price,
            callExit = finalCall,
            putExit = finalPut,
            investmentPerSymbol = investment,
            netPct = netPct,
            netMoney = investment * netPct / 100.0,
            outcome = outcome,
            features = moveFeatures(sorted, entry),
            targetPct = targetPct,
            stopPct = stopPct
        )
    }

    private fun checkExit(
        isCall: Boolean,
        timestampMillis: Long,
        pct: Double,
        targetPct: Double,
        stopPct: Double
    ): LegExit? =
        when {
            pct >= targetPct -> LegExit(
                isCall, timestampMillis, LegExitReason.TARGET, targetPct
            )
            pct <= -stopPct -> LegExit(
                isCall, timestampMillis, LegExitReason.STOP, -stopPct
            )
            else -> null
        }

    /** Características del movimiento 9:35→10:30 ET para el aprendizaje del piloto. */
    fun moveFeatures(sorted: List<PricePoint>, entry: PricePoint): OpeningMoveFeatures {
        val moves = sorted.map { (it.price - entry.price) / entry.price * 100.0 }
        val first5 = sorted.filter {
            it.timestampMillis <= entry.timestampMillis + 5 * 60_000L
        }
        val first5Range = if (first5.isEmpty()) 0.0 else
            (first5.maxOf { it.price } - first5.minOf { it.price }) / entry.price * 100.0
        // Camino resumido cada 5 minutos: último punto disponible hasta ese instante.
        val path = (0..55 step 5).map { minute ->
            val limit = entry.timestampMillis + minute * 60_000L
            val point = sorted.lastOrNull { it.timestampMillis <= limit } ?: entry
            (point.price - entry.price) / entry.price * 100.0
        }
        return OpeningMoveFeatures(
            underlyingChangePct = moves.lastOrNull() ?: 0.0,
            maxUpPct = max(0.0, moves.maxOrNull() ?: 0.0),
            maxDownPct = minOf(0.0, moves.minOrNull() ?: 0.0),
            first5RangePct = first5Range,
            pathPctEvery5Min = path
        )
    }

    /**
     * Puntos de la sesión de apertura: desde las 9:35 ET hasta las 10:30 ET del día
     * cuyo inicio (medianoche ET) es [etDayStartMillis].
     */
    fun filterSessionPoints(points: List<PricePoint>, etDayStartMillis: Long): List<PricePoint> {
        val entryMillis = etDayStartMillis + OptionsPlan.OPENING_ENTRY_MINUTES_ET * 60_000L
        val closeMillis = etDayStartMillis + OptionsPlan.OPENING_HARD_CLOSE_MINUTES_ET * 60_000L
        return points
            .filter { it.timestampMillis in entryMillis..closeMillis && it.price > 0.0 }
            .sortedBy { it.timestampMillis }
    }

    /**
     * Principales que aún faltan hoy: los que no tienen ya una entrada de apertura
     * doble (automática o manual) entre [etDayStartMillis] y [etDayEndMillis].
     * Así el piloto nunca duplica el mismo día/símbolo.
     */
    fun missingSymbols(
        trades: List<OptionsSimTrade>,
        etDayStartMillis: Long,
        etDayEndMillis: Long
    ): List<String> {
        val done = trades
            .filter {
                it.mode == OptionsMode.OPENING_DOUBLE &&
                    it.source != OptionsTradeSource.BYBIT_DEMO &&
                    it.timestampMillis in etDayStartMillis until etDayEndMillis
            }
            .map { it.symbol }
            .toSet()
        return OptionsPlan.TOP5_SYMBOLS.filter { it !in done }
    }
}
