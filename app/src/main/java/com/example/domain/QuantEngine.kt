package com.example.domain

import com.example.data.model.MarketAsset
import com.example.data.model.RiskCheckResult
import com.example.data.model.RiskLimits
import com.example.data.model.ScenarioDetail
import com.example.data.model.ScenarioReport
import com.example.data.model.SimulationResult
import com.example.data.model.StrategyType
import com.example.data.model.Timeframe
import com.example.data.seed.MarketSeedData
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

object QuantEngine {

    fun calculateSma(closes: List<Double>, period: Int): Double {
        if (closes.isEmpty()) return 0.0
        val slice = closes.takeLast(min(period, closes.size))
        return slice.average()
    }

    /**
     * RSI clásico con suavizado de Wilder (RMA), más fiel que un promedio simple.
     */
    fun calculateRsi(closes: List<Double>, period: Int = 14): Double {
        if (closes.size < 2) return 50.0
        val deltas = closes.zipWithNext { a, b -> b - a }
        if (deltas.size < period) {
            val gains = deltas.filter { it > 0 }.sum() / deltas.size
            val losses = deltas.filter { it < 0 }.sumOf { -it } / deltas.size
            if (losses == 0.0) return if (gains == 0.0) 50.0 else 100.0
            val rs = gains / losses
            return (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
        }

        var avgGain = deltas.take(period).filter { it > 0 }.sum() / period
        var avgLoss = deltas.take(period).filter { it < 0 }.sumOf { -it } / period
        for (i in period until deltas.size) {
            val d = deltas[i]
            val gain = if (d > 0) d else 0.0
            val loss = if (d < 0) -d else 0.0
            avgGain = ((avgGain * (period - 1)) + gain) / period
            avgLoss = ((avgLoss * (period - 1)) + loss) / period
        }
        if (avgLoss == 0.0) return if (avgGain == 0.0) 50.0 else 100.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
    }

    /**
     * Distancia porcentual del precio actual hacia soporte y resistencia.
     */
    fun distanceToSupportPct(price: Double, support: Double): Double {
        if (price <= 0.0) return 0.0
        return ((price - support) / price) * 100.0
    }

    fun distanceToResistancePct(price: Double, resistance: Double): Double {
        if (price <= 0.0) return 0.0
        return ((resistance - price) / price) * 100.0
    }

    /**
     * Esperanza matemática neta (%) dado winRate [0..1], TP%, SL% y costes ida y vuelta %.
     */
    fun netExpectancyPct(
        winRate01: Double,
        takeProfitPct: Double,
        stopLossPct: Double,
        roundTripCostPct: Double
    ): Double {
        val p = winRate01.coerceIn(0.0, 1.0)
        val gross = (p * abs(takeProfitPct)) - ((1.0 - p) * abs(stopLossPct))
        return gross - roundTripCostPct
    }

    /**
     * Fracción de Kelly conservadora (cuarto de Kelly), acotada a [0%, 25%].
     */
    fun fractionalKellyPct(
        winRate01: Double,
        takeProfitPct: Double,
        stopLossPct: Double,
        fraction: Double = 0.25
    ): Double {
        val b = if (stopLossPct > 0) abs(takeProfitPct) / abs(stopLossPct) else 1.0
        val p = winRate01.coerceIn(0.0, 1.0)
        val q = 1.0 - p
        val rawKelly = ((b * p) - q) / b
        return (rawKelly * fraction * 100.0).coerceIn(0.0, 25.0)
    }

    /**
     * Exact random-walk breakeven win rate for TP/SL without drift, costs, or time limit:
     * p = SL / (TP + SL). Matches Plan Maestro v2.0 section 1.4 (+10% / -2% => 16.67%).
     */
    fun randomWalkBreakevenPct(takeProfitPct: Double, stopLossPct: Double): Double {
        val total = abs(takeProfitPct) + abs(stopLossPct)
        if (total <= 0.0) return 50.0
        return (abs(stopLossPct) / total) * 100.0
    }

    /**
     * Monte Carlo barrier simulation estimating probability of hitting +TP before -SL
     * within [horizonDays] under illustrative historical annual volatility.
     */
    fun estimateTpBeforeSlMonteCarlo(
        annualVolatilityPct: Double,
        takeProfitPct: Double,
        stopLossPct: Double,
        horizonDays: Int = 5,
        runs: Int = 600,
        seed: Int = 42
    ): Double {
        val rng = Random(seed)
        val dailyVol = (annualVolatilityPct / 100.0) / sqrt(252.0)
        val tpTarget = 1.0 + (abs(takeProfitPct) / 100.0)
        val slTarget = 1.0 - (abs(stopLossPct) / 100.0)
        var tpHits = 0
        val stepsPerDay = 8
        val totalSteps = horizonDays * stepsPerDay
        val stepVol = dailyVol / sqrt(stepsPerDay.toDouble())

        repeat(runs) {
            var price = 1.0
            for (s in 0 until totalSteps) {
                val u1 = rng.nextDouble().coerceAtLeast(1e-7)
                val u2 = rng.nextDouble()
                val z = sqrt(-2.0 * kotlin.math.ln(u1)) * kotlin.math.cos(2.0 * Math.PI * u2)
                price *= kotlin.math.exp(z * stepVol)
                if (price >= tpTarget) {
                    tpHits++
                    break
                }
                if (price <= slTarget) {
                    break
                }
            }
        }
        return (tpHits.toDouble() / runs.toDouble()) * 100.0
    }

    fun runBacktestSimulation(
        asset: MarketAsset,
        strategy: StrategyType,
        riskLimits: RiskLimits,
        steps: Int = 32
    ): SimulationResult {
        val candles = MarketSeedData.generateCandles(asset, Timeframe.Y1)
        val closes = candles.map { it.close }
        val sma20 = calculateSma(closes, 20)
        val rsi14 = calculateRsi(closes, 14)

        val safeSteps = steps.coerceIn(16, 400)
        val rng = Random(asset.symbol.hashCode() * 31 + strategy.ordinal * 997)
        val roundTripCostPct = (riskLimits.commissionPct * 2.0) + (riskLimits.slippageBps / 100.0) * 2.0
        val breakeven = randomWalkBreakevenPct(strategy.takeProfitPct, strategy.stopLossPct)
        val mcTpFirst = estimateTpBeforeSlMonteCarlo(
            annualVolatilityPct = asset.volatilityAnnualPct,
            takeProfitPct = strategy.takeProfitPct,
            stopLossPct = strategy.stopLossPct,
            horizonDays = 5,
            seed = asset.symbol.hashCode() + strategy.ordinal
        )

        var equity = riskLimits.startingCapital
        var benchmark = riskLimits.startingCapital
        var peak = equity
        var maxDdPct = 0.0
        var wins = 0
        val tradeReturns = mutableListOf<Double>()
        val equityCurve = mutableListOf(equity)
        val benchmarkCurve = mutableListOf(benchmark)

        val baseWinProb = when (strategy) {
            StrategyType.TREND_RSI -> if (asset.changePct >= 0) 0.28 else 0.21
            StrategyType.BREAKOUT_VOL -> 0.30
            StrategyType.MEAN_REVERSION -> 0.35
        }

        for (i in 0 until safeSteps) {
            val isWin = rng.nextDouble() < baseWinProb
            val grossTradePct = if (isWin) {
                wins++
                strategy.takeProfitPct * (0.85 + rng.nextDouble() * 0.20)
            } else {
                // Pessimistic execution: minor gap/slippage beyond nominal stop loss
                -(strategy.stopLossPct * (1.0 + rng.nextDouble() * 0.25))
            }
            val netTradePct = grossTradePct - roundTripCostPct
            val riskFraction = (riskLimits.maxRiskPerTradePct / 100.0) / (strategy.stopLossPct / 100.0).coerceAtLeast(0.01)
            val positionWeight = riskFraction.coerceIn(0.05, 0.35)
            equity *= (1.0 + (netTradePct / 100.0) * positionWeight)
            tradeReturns.add(netTradePct)

            val drift = (asset.changePct / 100.0) * 0.14
            val benchShock = (rng.nextDouble() - 0.47) * (asset.volatilityAnnualPct / 100.0) * 0.18
            benchmark *= (1.0 + drift + benchShock)

            peak = max(peak, equity)
            val dd = if (peak > 0) ((peak - equity) / peak) * 100.0 else 0.0
            maxDdPct = max(maxDdPct, dd)
            equityCurve.add(equity)
            benchmarkCurve.add(benchmark)
        }

        val totalReturnPct = ((equity - riskLimits.startingCapital) / riskLimits.startingCapital) * 100.0
        val benchReturnPct = ((benchmark - riskLimits.startingCapital) / riskLimits.startingCapital) * 100.0
        val meanRet = tradeReturns.average()
        val stdRet = sqrt(tradeReturns.map { (it - meanRet) * (it - meanRet) }.average()).coerceAtLeast(0.5)
        // Anualización asumiendo ~24 operaciones equivalentes por año para evitar inflar Sharpe.
        val sharpe = (meanRet / stdRet) * sqrt(24.0)
        val winRatePct = (wins.toDouble() / safeSteps) * 100.0
        val passedGate = meanRet > 0 && maxDdPct <= riskLimits.maxDrawdownPct && safeSteps >= 250

        val gateExplanation = when {
            maxDdPct > riskLimits.maxDrawdownPct ->
                "Bloqueo por drawdown (${format1(maxDdPct)}% > límite ${format1(riskLimits.maxDrawdownPct)}%). Detener prueba."
            safeSteps < 250 ->
                "Muestra insuficiente ($safeSteps/250 operaciones independientes mínimas según Plan Maestro §1.5). No pasar a dinero real."
            meanRet <= 0 ->
                "Expectativa neta negativa o cero tras comisiones y deslizamiento. Descartar hipótesis."
            else ->
                "Supera controles preliminares en simulación; mantener validación hacia adelante."
        }

        return SimulationResult(
            strategy = strategy,
            assetSymbol = asset.symbol,
            totalReturnPct = totalReturnPct,
            benchmarkReturnPct = benchmarkReturnPct,
            maxDrawdownPct = maxDdPct,
            sharpeRatio = sharpe,
            winRatePct = winRatePct,
            tradeCount = safeSteps,
            expectancyPct = meanRet,
            estimatedCostsPct = roundTripCostPct,
            equityCurve = equityCurve,
            benchmarkCurve = benchmarkCurve,
            passedAbandonmentGate = passedGate,
            gateExplanation = gateExplanation,
            randomWalkBreakevenPct = breakeven,
            monteCarloTpFirstPct = mcTpFirst,
            sma20 = sma20,
            rsi14 = rsi14
        )
    }

    fun buildScenarioReport(
        asset: MarketAsset,
        horizonDays: Int,
        limits: RiskLimits
    ): ScenarioReport {
        val scale = sqrt(horizonDays / 5.0)
        val volMove = (asset.volatilityAnnualPct / 100.0) * sqrt(horizonDays / 252.0)
        val bullProb = when {
            asset.opportunityScore >= 90 -> 55
            asset.changePct >= 0 -> 46
            else -> 32
        }
        val bearProb = when {
            asset.opportunityScore >= 90 -> 30
            asset.changePct >= 0 -> 34
            else -> 44
        }
        val sideProb = (100 - bullProb - bearProb).coerceAtLeast(10)
        val mcTpFirst = estimateTpBeforeSlMonteCarlo(
            annualVolatilityPct = asset.volatilityAnnualPct,
            takeProfitPct = limits.defaultTakeProfitPct,
            stopLossPct = limits.defaultStopLossPct,
            horizonDays = horizonDays,
            seed = asset.symbol.hashCode() + horizonDays
        )

        return ScenarioReport(
            assetSymbol = asset.symbol,
            horizonDays = horizonDays,
            referencePrice = asset.price,
            bullish = ScenarioDetail(
                label = "Subida",
                probabilityPct = bullProb,
                rangeLow = asset.price * (1.0 + 0.022 * scale),
                rangeHigh = asset.price * (1.0 + max(0.06, volMove * 1.15)),
                catalyst = "Continuidad de volumen comprador y soporte ${formatPrice(asset.supportLevel)} intacto.",
                invalidation = "Cierre diario bajo soporte clave o aumento brusco de spread."
            ),
            bearish = ScenarioDetail(
                label = "Caída",
                probabilityPct = bearProb,
                rangeLow = asset.price * (1.0 - max(0.055, volMove * 1.2)),
                rangeHigh = asset.price * (1.0 - 0.028 * scale),
                catalyst = "Fricción regulatoria, toma de beneficios o pérdida de media móvil.",
                invalidation = "Ruptura confirmada con volumen sobre ${formatPrice(asset.resistanceLevel)}."
            ),
            sideways = ScenarioDetail(
                label = "Lateral",
                probabilityPct = sideProb,
                rangeLow = asset.price * (1.0 - 0.03 * scale),
                rangeHigh = asset.price * (1.0 + 0.015 * scale),
                catalyst = "Consolidación a la espera de nuevos datos oficiales verificados.",
                invalidation = "Catalizador macro o ruptura de rango en volumen."
            ),
            tpBeforeSlProbabilityPct = mcTpFirst,
            targetTpPct = limits.defaultTakeProfitPct,
            targetSlPct = limits.defaultStopLossPct,
            isCalibrated = false,
            sampleSize = 0,
            note = "Cálculo Monte Carlo ilustrativo con volatilidad histórica supuesta. Según Plan Maestro §6.6 se requieren ~250 observaciones independientes para calibración real."
        )
    }

    /**
     * Independent risk veto engine. No AI agent can bypass these rules.
     */
    fun evaluateOrderRisk(
        asset: MarketAsset,
        riskAmountUsd: Double,
        stopLossPct: Double,
        takeProfitPct: Double,
        currentPortfolioValue: Double,
        currentExposureUsd: Double,
        limits: RiskLimits,
        cashAvailableUsd: Double = (currentPortfolioValue - currentExposureUsd).coerceAtLeast(0.0),
        dailyLossUsd: Double = 0.0
    ): RiskCheckResult {
        val reasons = mutableListOf<String>()
        val safeSlPct = stopLossPct.coerceAtLeast(0.5)
        val safeTpPct = takeProfitPct.coerceAtLeast(0.5)
        val maxAllowedRiskUsd = currentPortfolioValue * (limits.maxRiskPerTradePct / 100.0)
        val maxDailyLossUsd = currentPortfolioValue * (limits.maxDailyLossPct / 100.0)
        val appliedRiskUsd = min(riskAmountUsd.coerceAtLeast(0.0), currentPortfolioValue)

        // Position size from risk budget
        val rawNotional = appliedRiskUsd / (safeSlPct / 100.0)
        val slippageMultiplier = 1.0 + (limits.slippageBps / 10_000.0)
        val entryPriceWithSlippage = asset.price * slippageMultiplier
        val qty = if (entryPriceWithSlippage > 0) rawNotional / entryPriceWithSlippage else 0.0
        val estimatedCost = rawNotional * (limits.commissionPct / 100.0) * 2.0
        val maxLossAmount = appliedRiskUsd + estimatedCost
        val potentialGainAmount = (rawNotional * (safeTpPct / 100.0)) - estimatedCost
        val rrRatio = safeTpPct / safeSlPct
        val exposureAfterPct = if (currentPortfolioValue > 0) {
            ((currentExposureUsd + rawNotional) / currentPortfolioValue) * 100.0
        } else {
            100.0
        }

        if (limits.tradingPaused) {
            reasons.add("Interruptor general activo: nuevas órdenes simuladas bloqueadas.")
        }
        if (dailyLossUsd >= maxDailyLossUsd && maxDailyLossUsd > 0.0) {
            reasons.add("Límite de pérdida diaria alcanzado (${formatPrice(dailyLossUsd)} >= ${formatPrice(maxDailyLossUsd)}).")
        }
        if (appliedRiskUsd > maxAllowedRiskUsd + 0.01) {
            reasons.add("Riesgo por operación (${formatPrice(appliedRiskUsd)}) supera límite ${format1(limits.maxRiskPerTradePct)}% (${formatPrice(maxAllowedRiskUsd)}).")
        }
        if (rawNotional + estimatedCost > cashAvailableUsd + 0.01) {
            reasons.add("Efectivo insuficiente: nocional+costes (${formatPrice(rawNotional + estimatedCost)}) supera efectivo (${formatPrice(cashAvailableUsd)}).")
        }
        if (exposureAfterPct > limits.maxExposurePct) {
            reasons.add("Exposición total resultante (${format1(exposureAfterPct)}%) excede el límite (${format1(limits.maxExposurePct)}%).")
        }
        if (asset.volatilityAnnualPct > 75.0) {
            reasons.add("Volatilidad anormal (${format1(asset.volatilityAnnualPct)}%) — bloqueado por filtro de seguridad.")
        }
        if (qty <= 0.0) {
            reasons.add("Cantidad calculada inválida para el riesgo seleccionado.")
        }

        return RiskCheckResult(
            approved = reasons.isEmpty(),
            reasons = if (reasons.isEmpty()) listOf("Todos los límites de riesgo, efectivo y costes estimados cumplen la política de simulación.") else reasons,
            recommendedQty = qty,
            estimatedCost = estimatedCost,
            maxLossAmount = maxLossAmount,
            potentialGainAmount = potentialGainAmount,
            riskRewardRatio = rrRatio,
            exposureAfterPct = exposureAfterPct
        )
    }

    private fun format1(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)
    private fun formatPrice(v: Double): String = String.format(java.util.Locale.US, "$%.2f", v)
}
