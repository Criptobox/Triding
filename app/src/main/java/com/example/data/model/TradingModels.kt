package com.example.data.model

enum class MarketSegment(val label: String) {
    STOCKS("Acciones"),
    CRYPTO("Cripto")
}

enum class AssetCategory(val label: String, val segment: MarketSegment) {
    STOCK("Acciones", MarketSegment.STOCKS),
    ETF("ETF", MarketSegment.STOCKS),
    CRYPTO("Cripto", MarketSegment.CRYPTO)
}

enum class Timeframe(val label: String, val candleCount: Int) {
    D1("1D", 24),
    W1("1S", 28),
    M1("1M", 30),
    M3("3M", 36),
    Y1("1A", 40)
}

enum class AgentId(
    val code: String,
    val displayName: String,
    val roleTitle: String
) {
    N("N", "Nexo", "Noticias e Investigación"),
    A("A", "Atlas", "Análisis Cuantitativo"),
    M("M", "Muro", "Tesis Bajista y Riesgo"),
    E("E", "Estela", "Tesis Alcista y Escenarios")
}

enum class SentimentPolarity(val label: String) {
    POSITIVE("Positivo"),
    NEUTRAL("Neutro"),
    NEGATIVE("Negativo")
}

enum class SourceTier(val label: String) {
    OFFICIAL("Comunicado Oficial"),
    REGULATORY("Regulador"),
    MEDIA("Medio Reconocido"),
    COMMUNITY("Comunidad / Señal")
}

enum class DecisionVerdict(val label: String) {
    SIMULATE("Operar en simulación"),
    WATCH("Vigilar"),
    DISCARD("Descartar"),
    NO_OPPORTUNITY("No hay oportunidad")
}

enum class StrategyType(
    val label: String,
    val hypothesis: String,
    val takeProfitPct: Double,
    val stopLossPct: Double,
    val maxLookback: Int
) {
    TREND_RSI(
        label = "Tendencia + RSI",
        hypothesis = "Explota persistencia de momentum tras retrocesos moderados (RSI 38–58) sobre media móvil de 20 sesiones. Se refuta si no supera a mantener el activo tras comisiones y deslizamiento.",
        takeProfitPct = 10.0,
        stopLossPct = 2.0,
        maxLookback = 20
    ),
    BREAKOUT_VOL(
        label = "Ruptura con Volumen",
        hypothesis = "Captura escapes de rango apoyados en volumen > 1.3x media. Riesgo de falsas rupturas y gaps en apertura; requiere ejecución pesimista en backtest.",
        takeProfitPct = 8.0,
        stopLossPct = 2.5,
        maxLookback = 14
    ),
    MEAN_REVERSION(
        label = "Reversión a la Media",
        hypothesis = "Busca rebotes tras sobreventa extrema en activos de alta liquidez sin catalizador fundamental negativo. Se invalida si la tendencia estructural rompe soporte.",
        takeProfitPct = 5.0,
        stopLossPct = 2.0,
        maxLookback = 10
    )
}

data class CandlePoint(
    val label: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class MarketAsset(
    val symbol: String,
    val name: String,
    val category: AssetCategory,
    val price: Double,
    val changePct: Double,
    val volumeDisplay: String,
    val supportLevel: Double,
    val resistanceLevel: Double,
    val opportunityScore: Int,
    val convictionLabel: String,
    val selectionReason: String,
    val liquidityNote: String,
    val sparkline: List<Double>,
    val updatedAt: String,
    val volatilityAnnualPct: Double,
    val sector: String,
    val peRatio: String? = null,
    val dividendYield: String? = null,
    val marketCap: String
)

data class GlobalIndexQuote(
    val name: String,
    val value: String,
    val changePct: Double,
    val segment: MarketSegment
)

data class NewsItem(
    val id: String,
    val assetSymbol: String,
    val source: String,
    val publishedAgo: String,
    val eventDate: String,
    val title: String,
    val summary: String,
    val polarity: SentimentPolarity,
    val tier: SourceTier,
    val isVerifiedFact: Boolean,
    val sourceUrl: String
)

data class AgentOpinion(
    val agentId: AgentId,
    val headline: String,
    val summary: String,
    val keyPoints: List<String>,
    val invalidationCondition: String,
    val confidenceLabel: String,
    val isBullish: Boolean?
)

data class CouncilReport(
    val assetSymbol: String,
    val generatedAt: String,
    val verdict: DecisionVerdict,
    val coordinatorConclusion: String,
    val contradictions: List<String>,
    val opinions: List<AgentOpinion>,
    val requiresFirebaseNotice: Boolean,
    val changeMindTrigger: String
)

data class ScenarioDetail(
    val label: String,
    val probabilityPct: Int,
    val rangeLow: Double,
    val rangeHigh: Double,
    val catalyst: String,
    val invalidation: String
)

data class ScenarioReport(
    val assetSymbol: String,
    val horizonDays: Int,
    val referencePrice: Double,
    val bullish: ScenarioDetail,
    val bearish: ScenarioDetail,
    val sideways: ScenarioDetail,
    val tpBeforeSlProbabilityPct: Double,
    val targetTpPct: Double,
    val targetSlPct: Double,
    val isCalibrated: Boolean,
    val sampleSize: Int,
    val note: String
)

data class SimulationResult(
    val strategy: StrategyType,
    val assetSymbol: String,
    val totalReturnPct: Double,
    val benchmarkReturnPct: Double,
    val maxDrawdownPct: Double,
    val sharpeRatio: Double,
    val winRatePct: Double,
    val tradeCount: Int,
    val expectancyPct: Double,
    val estimatedCostsPct: Double,
    val equityCurve: List<Double>,
    val benchmarkCurve: List<Double>,
    val passedAbandonmentGate: Boolean,
    val gateExplanation: String,
    val randomWalkBreakevenPct: Double,
    val monteCarloTpFirstPct: Double,
    val sma20: Double,
    val rsi14: Double
)

data class RiskLimits(
    val maxRiskPerTradePct: Double = 2.0,
    val maxDailyLossPct: Double = 4.0,
    val maxDrawdownPct: Double = 10.0,
    val maxExposurePct: Double = 60.0,
    val defaultStopLossPct: Double = 2.0,
    val defaultTakeProfitPct: Double = 10.0,
    val slippageBps: Double = 15.0,
    val commissionPct: Double = 0.10,
    val startingCapital: Double = 10000.0,
    val tradingPaused: Boolean = false
)

data class RiskCheckResult(
    val approved: Boolean,
    val reasons: List<String>,
    val recommendedQty: Double,
    val estimatedCost: Double,
    val maxLossAmount: Double,
    val potentialGainAmount: Double,
    val riskRewardRatio: Double,
    val exposureAfterPct: Double
)

data class RadarProject(
    val id: String,
    val name: String,
    val symbol: String,
    val category: String,
    val launchDate: String,
    val verdict: DecisionVerdict,
    val auditStatus: String,
    val liquidityStatus: String,
    val contractAddress: String,
    val warnings: List<String>,
    val missingData: List<String>
)

data class JiHuConfig(
    val instanceUrl: String = "https://jihulab.com",
    val projectPath: String = "tu-usuario/trading-intelligence",
    val autoCheckOnStart: Boolean = false,
    val lastCheckedAt: String = "Nunca",
    val lastKnownTag: String = ""
)

data class JiHuReleaseInfo(
    val tagName: String,
    val name: String,
    val description: String,
    val releasedAt: String,
    val webUrl: String,
    val apkDownloadUrl: String?,
    val isNewerThanInstalled: Boolean
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String, val latestTag: String, val checkedAt: String) : UpdateCheckState
    data class UpdateAvailable(val currentVersion: String, val release: JiHuReleaseInfo) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}
