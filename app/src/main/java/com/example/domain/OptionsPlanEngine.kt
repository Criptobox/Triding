package com.example.domain

import kotlin.math.max

/**
 * Plan de opciones a corto tiempo (simulación) acordado con Yan. Dos modos:
 *
 * 1. Apertura doble +10/-2 (idea exacta de Yan, modo por defecto a probar):
 *    en la apertura se entra en las 5 principales a la vez, call + put simultáneos
 *    en cada una, cerrando la pata ganadora al +10 % y la perdedora al -2 %.
 * 2. Direccional +30/-10 (plan ajustado): una sola dirección, objetivo +30 % /
 *    stop -10 % sobre la inversión puesta (ratio 3 a 1).
 *
 * Todo el porcentaje es sobre la inversión puesta en la operación, no sobre la cuenta
 * ni sobre el precio del activo.
 */
object OptionsPlan {
    /** Objetivo de ganancia sobre la inversión puesta (+30 %). */
    const val TARGET_PCT = 30.0

    /** Stop de pérdida sobre la inversión puesta (-10 %). */
    const val STOP_PCT = 10.0

    /** Riesgo máximo por operación como % de la cuenta (1 %). */
    const val RISK_PER_TRADE_PCT = 1.0

    /** Máximo de operaciones simuladas por día. */
    const val MAX_TRADES_PER_DAY = 3

    /** Parar el día tras este número de pérdidas seguidas. */
    const val MAX_CONSECUTIVE_LOSSES = 2

    /** Parar el día al perder este % de la cuenta en el día (-2 %). */
    const val DAILY_LOSS_LIMIT_PCT = 2.0

    /** Salida por tiempo si en estos minutos no se mueve a favor. */
    const val TIME_EXIT_MINUTES = 45

    /** Activos permitidos en el modo direccional: solo índices líquidos. */
    val ALLOWED_SYMBOLS = listOf("SPY", "QQQ")

    // --- Modo apertura doble +10/-2 (idea de Yan) ---

    /** Objetivo de la pata ganadora sobre lo invertido en esa pata (+10 %). */
    const val OPENING_TARGET_PCT = 10.0

    /** Stop de la pata perdedora sobre lo invertido en esa pata (-2 %). */
    const val OPENING_STOP_PCT = 2.0

    /** Las 5 principales: en la apertura se entra en las 5 a la vez, call + put en cada una. */
    val TOP5_SYMBOLS = listOf("SPY", "QQQ", "AAPL", "MSFT", "NVDA")

    /** Entrada a las 9:35 ET (no 9:30, por el spread de apertura), minutos desde medianoche. */
    const val OPENING_ENTRY_MINUTES_ET = 9 * 60 + 35

    /** Todo cerrado dentro de la primera hora: antes de las 10:30 ET. */
    const val OPENING_HARD_CLOSE_MINUTES_ET = 10 * 60 + 30

    /** Máximo de registros de apertura doble por día: uno por principal. */
    const val MAX_OPENING_TRADES_PER_DAY = 5

    /** Lo que va a cada pata: la inversión por principal se reparte mitad call / mitad put. */
    fun openingLegInvestment(investmentPerSymbol: Double): Double =
        max(0.0, investmentPerSymbol) / 2.0

    /**
     * Movimiento fuerte en un principal: una pata +10 %, la otra -2 %.
     * Ej.: $100 por principal -> +$5 (mitad ganadora) -$1 (mitad perdedora) = +$4.
     */
    fun openingStrongMoveMoney(investmentPerSymbol: Double): Double {
        val leg = openingLegInvestment(investmentPerSymbol)
        return leg * OPENING_TARGET_PCT / 100.0 - leg * OPENING_STOP_PCT / 100.0
    }

    /** % neto sobre lo invertido en el principal si hay movimiento fuerte (+4 % con +10/−2). */
    fun openingStrongMovePct(
        targetPct: Double = OPENING_TARGET_PCT,
        stopPct: Double = OPENING_STOP_PCT
    ): Double = (targetPct - stopPct) / 2.0

    /** Latigazo / sin dirección: ambas patas -2 % -> neto -2 % del principal (valor positivo). */
    fun openingWhipsawMoney(investmentPerSymbol: Double): Double =
        max(0.0, investmentPerSymbol) * OPENING_STOP_PCT / 100.0

    /** % neto sobre lo invertido en el principal si hay latigazo (-2 % con stop 2). */
    fun openingWhipsawPct(stopPct: Double = OPENING_STOP_PCT): Double = -stopPct

    /**
     * Inversión máxima por principal en apertura doble: si las 5 dan latigazo se pierde
     * el 2 % de cada una, así que para no pasar del riesgo del 1 % de la cuenta la
     * inversión por principal no debe pasar del 10 % de la cuenta.
     */
    fun openingMaxInvestmentPerSymbol(account: Double): Double {
        if (account <= 0.0) return 0.0
        return riskMoney(account) / (TOP5_SYMBOLS.size * OPENING_STOP_PCT / 100.0)
    }

    /** True si la inversión por principal supera el máximo de la apertura doble. */
    fun openingExceedsRisk(account: Double, investmentPerSymbol: Double): Boolean =
        investmentPerSymbol > openingMaxInvestmentPerSymbol(account) + 0.005

    /** Ventanas de operación, hora de La Habana, en minutos desde medianoche. */
    val WINDOWS_MINUTES = listOf(
        (10 * 60) to (11 * 60 + 30),
        (14 * 60 + 30) to (15 * 60 + 45)
    )

    /** Todo cerrado antes de esta hora (16:00), en minutos desde medianoche. */
    const val HARD_CLOSE_MINUTES = 16 * 60

    const val DELTA_MIN = 0.40
    const val DELTA_MAX = 0.55
    const val EXPIRY_DAYS_MIN = 3
    const val EXPIRY_DAYS_MAX = 7
    const val PREMIUM_MIN = 1.0
    const val PREMIUM_MAX = 3.0

    /** Dinero que se gana si la operación llega al objetivo. */
    fun targetMoney(investment: Double): Double = max(0.0, investment) * TARGET_PCT / 100.0

    /** Dinero que se pierde si la operación toca el stop (valor positivo). */
    fun stopMoney(investment: Double): Double = max(0.0, investment) * STOP_PCT / 100.0

    /** Prima objetivo a partir de la prima de entrada. */
    fun targetPremium(entryPremium: Double): Double =
        max(0.0, entryPremium) * (1.0 + TARGET_PCT / 100.0)

    /** Prima de stop a partir de la prima de entrada. */
    fun stopPremium(entryPremium: Double): Double =
        max(0.0, entryPremium) * (1.0 - STOP_PCT / 100.0)

    /** Riesgo en dinero permitido por operación según el tamaño de la cuenta. */
    fun riskMoney(account: Double): Double = max(0.0, account) * RISK_PER_TRADE_PCT / 100.0

    /**
     * Inversión máxima por operación: riesgo permitido / % de stop.
     * Ej.: cuenta $1,000 -> riesgo $10 -> con stop de 10 % la inversión máxima es $100.
     */
    fun maxInvestment(account: Double): Double {
        if (account <= 0.0) return 0.0
        return riskMoney(account) / (STOP_PCT / 100.0)
    }

    /** True si la inversión puesta supera el máximo que permite el riesgo del 1 %. */
    fun exceedsRisk(account: Double, investment: Double): Boolean =
        investment > maxInvestment(account) + 0.005

    /** True si la hora (minutos desde medianoche, La Habana) cae en una ventana válida. */
    fun isInWindow(minutesOfDay: Int): Boolean =
        WINDOWS_MINUTES.any { (start, end) -> minutesOfDay in start..end }

    /** Winrate mínimo para empatar con el ratio del plan (25 % con +30/-10). */
    fun breakevenWinRatePct(): Double = STOP_PCT / (TARGET_PCT + STOP_PCT) * 100.0

    /** Resumen de entrar en las 5 principales a la vez con la misma inversión por principal. */
    fun openingFiveSummary(investmentPerSymbol: Double): OpeningFiveSummary {
        val perSymbol = max(0.0, investmentPerSymbol)
        return OpeningFiveSummary(
            symbols = TOP5_SYMBOLS,
            investmentPerSymbol = perSymbol,
            legInvestment = openingLegInvestment(perSymbol),
            totalInvestment = perSymbol * TOP5_SYMBOLS.size,
            allStrongMoveMoney = openingStrongMoveMoney(perSymbol) * TOP5_SYMBOLS.size,
            allWhipsawMoney = -openingWhipsawMoney(perSymbol) * TOP5_SYMBOLS.size
        )
    }
}

data class OpeningFiveSummary(
    val symbols: List<String>,
    val investmentPerSymbol: Double,
    val legInvestment: Double,
    val totalInvestment: Double,
    /** Neto si las 5 dan movimiento fuerte (+4 % de cada principal). */
    val allStrongMoveMoney: Double,
    /** Neto si las 5 dan latigazo (-2 % de cada principal, valor negativo). */
    val allWhipsawMoney: Double
)

/** Modo de la operación simulada. El de Yan (apertura doble) es el principal a probar. */
enum class OptionsMode(val label: String) {
    OPENING_DOUBLE("Apertura doble · +10/−2"),
    DIRECTIONAL("Direccional · +30/−10")
}

/** Origen del registro: simulador interno o órdenes en Bybit Demo. */
enum class OptionsTradeSource(val label: String) {
    INTERNAL("Simulador interno"),
    BYBIT_DEMO("Bybit Demo")
}

/** Sentimiento de noticias del día para un principal (estimado por titulares). */
enum class NewsSentiment(val label: String) {
    BULLISH("Alcista"),
    BEARISH("Bajista"),
    NEUTRAL("Neutral")
}

enum class OptionDirection(val label: String) {
    CALL("Call · a la alta"),
    PUT("Put · a la baja"),
    BOTH("Call + Put a la vez")
}

/**
 * Escenarios del plan con su veredicto. Rango y noticia fuerte son NO OPERAR:
 * la pantalla bloquea el registro de operaciones en esos escenarios.
 */
enum class OptionsScenario(
    val label: String,
    val tradable: Boolean,
    val suggestedDirection: OptionDirection?,
    val action: String
) {
    UPTREND(
        label = "Tendencia a la alta",
        tradable = true,
        suggestedDirection = OptionDirection.CALL,
        action = "Call en el retroceso al VWAP o a la EMA, sin perseguir la vela verde."
    ),
    DOWNTREND(
        label = "Tendencia a la baja",
        tradable = true,
        suggestedDirection = OptionDirection.PUT,
        action = "Put en el rebote al VWAP. Misma regla espejo que a la alta."
    ),
    BREAKOUT(
        label = "Ruptura con volumen",
        tradable = true,
        suggestedDirection = null,
        action = "Entrar en la dirección de la ruptura esperando el retesteo del nivel."
    ),
    RANGE(
        label = "Rango / lateral",
        tradable = false,
        suggestedDirection = null,
        action = "NO OPERAR. El precio cruza el VWAP de un lado a otro: pagas spread y theta sin movimiento."
    ),
    NEWS(
        label = "Noticia fuerte / dato",
        tradable = false,
        suggestedDirection = null,
        action = "NO OPERAR 15 min antes ni 15 min después. La prima se infla y luego se desploma."
    ),
    OPENING_DOUBLE(
        label = "Apertura doble (call + put)",
        tradable = true,
        suggestedDirection = OptionDirection.BOTH,
        action = "Entrar 9:35 ET en las 5 principales a la vez, call + put at-the-money " +
            "con vencimiento semanal. Cerrar la pata ganadora al +10 % y la perdedora " +
            "al -2 %, todo cerrado en la primera hora. No operar si hay dato económico " +
            "fuerte en la apertura."
    )
}

enum class OptionsOutcome(val label: String) {
    TARGET("Objetivo +30 %"),
    STOP("Stop -10 %"),
    TIME_EXIT("Salida por tiempo"),
    STRONG_MOVE("Movimiento fuerte (+10/−2)"),
    WHIPSAW("Latigazo / sin dirección (−2 %)"),
    THETA_EXIT("Sin movimiento (theta)"),
    BYBIT_DEMO_ORDER("Órdenes puestas en Bybit Demo")
}

/**
 * Características del movimiento del subyacente en la primera hora, guardadas en cada
 * operación automática para que el piloto aprenda de aciertos y fallos: cambio total
 * 9:35→10:30 ET, máximo a favor (subida) y en contra (bajada) desde la entrada,
 * rango de los primeros 5 minutos y el camino resumido en % cada 5 minutos, que
 * permite re-simular la operación con otros objetivo/stop.
 */
data class OpeningMoveFeatures(
    val underlyingChangePct: Double,
    /** Mayor subida % desde la entrada durante la primera hora (>= 0). */
    val maxUpPct: Double,
    /** Mayor bajada % desde la entrada durante la primera hora (<= 0). */
    val maxDownPct: Double,
    /** Rango (máx − mín) de los primeros 5 minutos, en % del precio de entrada. */
    val first5RangePct: Double,
    /** % del subyacente vs entrada cada 5 minutos (0, 5, 10, …, 55). */
    val pathPctEvery5Min: List<Double>
)

/**
 * Una operación simulada registrada en el diario.
 * [mode] por defecto DIRECTIONAL para que los registros viejos sigan cargando.
 * En apertura doble, [investment] es lo invertido en ese principal (mitad call, mitad put)
 * y [resultPct] es el neto sobre ese principal (+4 % fuerte, -2 % latigazo).
 */
data class OptionsSimTrade(
    val timestampMillis: Long,
    val symbol: String,
    val direction: OptionDirection,
    val scenario: OptionsScenario,
    val investment: Double,
    val resultPct: Double,
    val outcome: OptionsOutcome,
    val mode: OptionsMode = OptionsMode.DIRECTIONAL,
    /** True si lo registró el piloto automático de apertura (simulación). */
    val automatic: Boolean = false,
    /** Bitácora del piloto: entrada, salidas por pata y neto. Vacía en registros manuales. */
    val note: String = "",
    /** Características del movimiento para aprender; null en registros viejos/manuales. */
    val features: OpeningMoveFeatures? = null,
    /** Objetivo/stop por pata con los que se simuló esta operación. */
    val targetPct: Double = OptionsPlan.OPENING_TARGET_PCT,
    val stopPct: Double = OptionsPlan.OPENING_STOP_PCT,
    /** Sentimiento de noticias de ese principal ese día; null si no se revisó. */
    val newsSentiment: NewsSentiment? = null,
    /** Bybit Demo si la operación se puso como orden demo; interno si no. */
    val source: OptionsTradeSource = OptionsTradeSource.INTERNAL
) {
    val resultMoney: Double get() = investment * resultPct / 100.0
    val isWin: Boolean get() = resultPct > 0.0
}

data class OptionsSimStats(
    val totalTrades: Int,
    val wins: Int,
    val losses: Int,
    val winRatePct: Double,
    val netMoney: Double,
    val expectancyPerTrade: Double,
    val currentStreak: Int,
    val tradesToday: Int,
    val consecutiveLossesToday: Int,
    val netTodayMoney: Double,
    val dailyLimitReached: Boolean,
    val dailyLimitReason: String?,
    val openingTradesToday: Int = 0,
    val directionalTradesToday: Int = 0,
    /** Límite del día solo para apertura doble (5 principales o -2 % de la cuenta). */
    val openingDailyLimitReached: Boolean = false,
    val openingDailyLimitReason: String? = null,
    /** Límite del día solo para el modo direccional (3 operaciones, 2 pérdidas, -2 %). */
    val directionalDailyLimitReached: Boolean = false,
    val directionalDailyLimitReason: String? = null
)

object OptionsSimStatsEngine {

    /**
     * Estadísticas del diario. [dayStartMillis] es el inicio del día local de hoy;
     * las operaciones con timestamp >= ese valor cuentan como de hoy.
     */
    fun compute(
        trades: List<OptionsSimTrade>,
        account: Double,
        dayStartMillis: Long
    ): OptionsSimStats {
        // Las órdenes de Bybit Demo se cuentan aparte: no mezclan su neto
        // (desconocido hasta cerrar) con las estadísticas del simulador.
        val sorted = trades
            .filter { it.source != OptionsTradeSource.BYBIT_DEMO }
            .sortedBy { it.timestampMillis }
        val wins = sorted.count { it.isWin }
        val losses = sorted.count { it.resultPct < 0.0 }
        val net = sorted.sumOf { it.resultMoney }
        val expectancy = if (sorted.isEmpty()) 0.0 else net / sorted.size
        val winRate = if (sorted.isEmpty()) 0.0 else wins * 100.0 / sorted.size

        // Racha actual: positiva si son ganancias seguidas, negativa si son pérdidas.
        var streak = 0
        for (trade in sorted.asReversed()) {
            when {
                trade.resultPct > 0.0 -> if (streak >= 0) streak++ else break
                trade.resultPct < 0.0 -> if (streak <= 0) streak-- else break
                else -> break
            }
        }

        val today = sorted.filter { it.timestampMillis >= dayStartMillis }
        val todayOpening = today.filter { it.mode == OptionsMode.OPENING_DOUBLE }
        val todayDirectional = today.filter { it.mode == OptionsMode.DIRECTIONAL }
        // Las pérdidas seguidas solo cuentan en el modo direccional: en apertura doble
        // se entra en las 5 a la vez y los resultados se registran después.
        var consecutiveLossesToday = 0
        for (trade in todayDirectional.asReversed()) {
            if (trade.resultPct < 0.0) consecutiveLossesToday++ else break
        }
        val netToday = today.sumOf { it.resultMoney }
        val dailyLossLimitMoney = max(0.0, account) * OptionsPlan.DAILY_LOSS_LIMIT_PCT / 100.0
        val dailyLossReached = account > 0.0 && netToday <= -dailyLossLimitMoney
        val dailyLossReason =
            "Límite de pérdida del día (-${OptionsPlan.DAILY_LOSS_LIMIT_PCT.toInt()} % de la cuenta) alcanzado."

        val openingReason = when {
            todayOpening.size >= OptionsPlan.MAX_OPENING_TRADES_PER_DAY ->
                "Apertura de hoy completa: ya están registradas las " +
                    "${OptionsPlan.MAX_OPENING_TRADES_PER_DAY} principales."
            dailyLossReached -> dailyLossReason
            else -> null
        }
        val directionalReason = when {
            todayDirectional.size >= OptionsPlan.MAX_TRADES_PER_DAY ->
                "Máximo de ${OptionsPlan.MAX_TRADES_PER_DAY} operaciones direccionales del día alcanzado."
            consecutiveLossesToday >= OptionsPlan.MAX_CONSECUTIVE_LOSSES ->
                "${OptionsPlan.MAX_CONSECUTIVE_LOSSES} pérdidas seguidas hoy: parar el día."
            dailyLossReached -> dailyLossReason
            else -> null
        }
        val reason = openingReason ?: directionalReason

        return OptionsSimStats(
            totalTrades = sorted.size,
            wins = wins,
            losses = losses,
            winRatePct = winRate,
            netMoney = net,
            expectancyPerTrade = expectancy,
            currentStreak = streak,
            tradesToday = today.size,
            consecutiveLossesToday = consecutiveLossesToday,
            netTodayMoney = netToday,
            dailyLimitReached = reason != null,
            dailyLimitReason = reason,
            openingTradesToday = todayOpening.size,
            directionalTradesToday = todayDirectional.size,
            openingDailyLimitReached = openingReason != null,
            openingDailyLimitReason = openingReason,
            directionalDailyLimitReached = directionalReason != null,
            directionalDailyLimitReason = directionalReason
        )
    }

    /** Estadísticas solo de un modo, para leer cada prueba por separado. */
    fun computeForMode(
        trades: List<OptionsSimTrade>,
        mode: OptionsMode,
        account: Double,
        dayStartMillis: Long
    ): OptionsSimStats = compute(trades.filter { it.mode == mode }, account, dayStartMillis)
}
