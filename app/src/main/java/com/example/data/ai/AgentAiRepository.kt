package com.example.data.ai

import com.example.data.model.AgentId
import com.example.data.model.AgentOpinion
import com.example.data.model.AiModelStatus
import com.example.data.model.AiProviderConfig
import com.example.data.model.CouncilReport
import com.example.data.model.DecisionVerdict
import com.example.data.model.MarketAsset
import com.example.data.model.NewsItem
import com.example.data.model.Timeframe
import com.example.data.seed.MarketSeedData
import com.example.domain.QuantEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Single abstraction boundary for multi-agent AI analysis, interactive reasoning,
 * live model discovery, probing, and automatic model failover.
 */
interface AgentAiRepository {
    suspend fun analyzeCouncil(
        asset: MarketAsset,
        news: List<NewsItem>,
        noOpportunityMode: Boolean
    ): CouncilReport

    suspend fun askCouncil(
        asset: MarketAsset,
        report: CouncilReport?,
        question: String,
        news: List<NewsItem>
    ): String

    suspend fun fetchModels(config: AiProviderConfig): Result<List<String>> =
        Result.failure(UnsupportedOperationException("Proveedor local sin catálogo remoto"))

    suspend fun probeModels(
        config: AiProviderConfig,
        models: List<String>
    ): List<AiModelStatus> = emptyList()
}

/**
 * Motor local inteligente que razona sobre indicadores reales calculados en QuantEngine
 * (RSI de Wilder, SMA20, distancia soporte/resistencia, esperanza neta y Kelly fraccional)
 * y genera trazas paso a paso transparentes cuando no hay API externa configurada o todas fallan.
 */
class SmartLocalAgentAiRepository : AgentAiRepository {

    override suspend fun analyzeCouncil(
        asset: MarketAsset,
        news: List<NewsItem>,
        noOpportunityMode: Boolean
    ): CouncilReport {
        val relevantNews = news.filter { it.assetSymbol.equals(asset.symbol, ignoreCase = true) }
        val verifiedCount = relevantNews.count { it.isVerifiedFact }
        val candles = MarketSeedData.generateCandles(asset, Timeframe.Y1)
        val closes = candles.map { it.close }
        val sma20 = QuantEngine.calculateSma(closes, 20)
        val rsi14 = QuantEngine.calculateRsi(closes, 14)
        val distSupPct = QuantEngine.distanceToSupportPct(asset.price, asset.supportLevel)
        val distResPct = QuantEngine.distanceToResistancePct(asset.price, asset.resistanceLevel)
        val breakeven = QuantEngine.randomWalkBreakevenPct(10.0, 2.0)
        val mcTpFirst = QuantEngine.estimateTpBeforeSlMonteCarlo(
            annualVolatilityPct = asset.volatilityAnnualPct,
            takeProfitPct = 10.0,
            stopLossPct = 2.0,
            horizonDays = 5,
            seed = asset.symbol.hashCode()
        )
        val estWinRate = (mcTpFirst / 100.0).coerceIn(0.05, 0.85)
        val netExpectancy = QuantEngine.netExpectancyPct(estWinRate, 10.0, 2.0, 0.50)
        val kellyPct = QuantEngine.fractionalKellyPct(estWinRate, 10.0, 2.0)

        if (noOpportunityMode) {
            return CouncilReport(
                assetSymbol = asset.symbol,
                generatedAt = "Motor Local · Modo Conservador",
                verdict = DecisionVerdict.NO_OPPORTUNITY,
                coordinatorConclusion = "Hoy no hay ventaja clara en ${asset.symbol}. Mantener liquidez ficticia protege el capital frente a costes y ruido.",
                contradictions = listOf(
                    "Los catalizadores carecen de confirmación oficial reciente.",
                    "Con RSI ${f1(rsi14)} y volatilidad ${f1(asset.volatilityAnnualPct)}%, el riesgo de ruido supera la recompensa."
                ),
                opinions = listOf(
                    AgentOpinion(
                        agentId = AgentId.N,
                        headline = "Sin catalizadores verificados",
                        summary = "Filtro de noticias activo: no se aceptan rumores ni señales comunitarias sin respaldo.",
                        keyPoints = listOf("Noticias analizadas: ${relevantNews.size}", "Hechos verificados: $verifiedCount"),
                        invalidationCondition = "Comunicado oficial o reporte trimestral confirmado.",
                        confidenceLabel = "Local · Conservador",
                        isBullish = null,
                        reasoningSteps = listOf(
                            "1. Revisión de ${relevantNews.size} entradas vinculadas a ${asset.symbol}.",
                            "2. Separación estricta entre comunicados oficiales ($verifiedCount) y opinión.",
                            "3. En modo sin oportunidad se exige catalizador binario verificable."
                        ),
                        confidenceScore = 70
                    ),
                    AgentOpinion(
                        agentId = AgentId.A,
                        headline = "Sin ventaja estadística",
                        summary = "Ratio +10%/-2% exige >${f1(breakeven)}% de acierto antes de costes; expectativa neta estimada: ${f1(netExpectancy)}%.",
                        keyPoints = listOf("RSI(14) Wilder: ${f1(rsi14)}", "Prob. MC +10% antes -2%: ${f1(mcTpFirst)}%"),
                        invalidationCondition = "Expectativa neta > +0.5% con volumen > 1.5x.",
                        confidenceLabel = "Cálculo Quant",
                        isBullish = false,
                        reasoningSteps = listOf(
                            "1. Cálculo RSI(14) = ${f1(rsi14)} y SMA(20) = ${fp(sma20)}.",
                            "2. Simulación Monte Carlo (5 días): ${f1(mcTpFirst)}% de tocar TP antes de SL.",
                            "3. Esperanza neta tras 0.50% de costes: ${f1(netExpectancy)}%."
                        ),
                        confidenceScore = 76
                    ),
                    AgentOpinion(
                        agentId = AgentId.M,
                        headline = "Presión de riesgo activa",
                        summary = "Distancia a soporte: ${f1(distSupPct)}%. No abrir exposición sin compresión de volatilidad.",
                        keyPoints = listOf("Volatilidad anual: ${f1(asset.volatilityAnnualPct)}%", "Kelly 1/4 sugerido: ${f1(kellyPct)}%"),
                        invalidationCondition = "Cierre firme sobre resistencia ${fp(asset.resistanceLevel)}.",
                        confidenceLabel = "Local · Riesgo",
                        isBullish = false,
                        reasoningSteps = listOf(
                            "1. Evaluación de riesgo de gap con volatilidad ${f1(asset.volatilityAnnualPct)}%.",
                            "2. Margen hasta soporte ${fp(asset.supportLevel)}: ${f1(distSupPct)}%.",
                            "3. Recomendación defensiva: 0% exposición nueva."
                        ),
                        confidenceScore = 80
                    ),
                    AgentOpinion(
                        agentId = AgentId.E,
                        headline = "Esperar mejor punto",
                        summary = "Preservar liquidez permite entrar cuando el ratio riesgo/beneficio vuelva a ser asimétrico.",
                        keyPoints = listOf("Estado: Vigilar", "Capital preservado"),
                        invalidationCondition = "Confirmación de tendencia + catalizador verificado.",
                        confidenceLabel = "Local · Conservador",
                        isBullish = null,
                        reasoningSteps = listOf(
                            "1. Margen alcista hasta resistencia ${fp(asset.resistanceLevel)}: ${f1(distResPct)}%.",
                            "2. Sin confirmación suficiente para activar tesis alcista.",
                            "3. Postura: esperar."
                        ),
                        confidenceScore = 62
                    )
                ),
                requiresFirebaseNotice = true,
                changeMindTrigger = "Comunicado oficial verificado + ruptura de ${fp(asset.resistanceLevel)} con volumen > 1.5x.",
                engineSource = "Motor Local Inteligente",
                reasoningSummary = "Modo conservador activado: los 4 agentes priorizan preservación de capital.",
                confidenceScore = 74
            )
        }

        val aboveSma = asset.price >= sma20
        val nearSupport = distSupPct in 0.0..4.5
        val rsiHealthy = rsi14 in 38.0..66.0
        val isPositive = asset.changePct >= 0

        val verdict = when {
            asset.volatilityAnnualPct > 70.0 -> DecisionVerdict.DISCARD
            netExpectancy <= -0.35 -> DecisionVerdict.NO_OPPORTUNITY
            aboveSma && rsiHealthy && verifiedCount > 0 && asset.opportunityScore >= 90 -> DecisionVerdict.SIMULATE
            asset.opportunityScore >= 84 || (aboveSma && isPositive) -> DecisionVerdict.WATCH
            else -> DecisionVerdict.NO_OPPORTUNITY
        }

        val coordScore = ((if (aboveSma) 15 else 5) +
            (if (rsiHealthy) 20 else 8) +
            (if (verifiedCount > 0) 20 else 8) +
            (if (netExpectancy > 0) 25 else 10) +
            (if (asset.volatilityAnnualPct <= 50) 15 else 5)).coerceIn(25, 92)

        val contradictions = buildList {
            if (aboveSma && rsi14 > 65) {
                add("Tendencia alcista sobre SMA20 (${fp(sma20)}), pero RSI(14) en ${f1(rsi14)} indica sobrecompra cercana.")
            } else if (!aboveSma && asset.opportunityScore >= 85) {
                add("El escáner puntúa ${asset.opportunityScore}/100, aunque el precio cotiza bajo SMA20 (${fp(sma20)}).")
            }
            add("Ronda 2 (Muro → Estela): el margen hasta resistencia (+${f1(distResPct)}%) puede evaporarse ante un gap con volatilidad ${f1(asset.volatilityAnnualPct)}%.")
            add("Ronda 2 (Estela → Muro): la invalidez objetiva en ${fp(asset.supportLevel)} acota el riesgo si se respeta el stop y el tamaño Kelly 1/4 (${f1(kellyPct)}%).")
            if (verifiedCount == 0) {
                add("No hay hechos verificados recientes; solo contexto técnico/histórico.")
            }
        }

        return CouncilReport(
            assetSymbol = asset.symbol,
            generatedAt = "Motor Local · Indicadores Reales",
            verdict = verdict,
            coordinatorConclusion = when (verdict) {
                DecisionVerdict.DISCARD ->
                    "Descartar ${asset.symbol}: volatilidad anual (${f1(asset.volatilityAnnualPct)}%) supera el umbral prudencial de simulación."
                DecisionVerdict.SIMULATE ->
                    "Escenario favorable para prueba controlada en simulación en ${asset.symbol}: precio sobre SMA20, RSI saludable (${f1(rsi14)}) y catalizador verificado. Respetar límite de riesgo y stop en ${fp(asset.supportLevel)}."
                DecisionVerdict.WATCH ->
                    "Vigilar ${asset.symbol} antes de abrir operación simulada: el contexto muestra interés, pero conviene confirmación de cierre sobre ${fp(asset.resistanceLevel)} o retroceso limpio hacia ${fp(asset.supportLevel)}."
                DecisionVerdict.NO_OPPORTUNITY ->
                    "No hay ventaja neta suficiente hoy en ${asset.symbol}. Esperanza estimada ${f1(netExpectancy)}% tras costes."
            },
            contradictions = contradictions,
            opinions = listOf(
                AgentOpinion(
                    agentId = AgentId.N,
                    headline = "Noticias ($verifiedCount verificadas / ${relevantNews.size} total)",
                    summary = relevantNews.firstOrNull()?.title
                        ?: "Sin titulares locales críticos para ${asset.name}; seguimiento de comunicados oficiales.",
                    keyPoints = listOf(
                        "$verifiedCount hecho(s) verificado(s) frente a ${relevantNews.size - verifiedCount} por confirmar",
                        "Sector: ${asset.sector}"
                    ),
                    invalidationCondition = "Desmentido oficial o cambio en guía trimestral.",
                    confidenceLabel = if (verifiedCount > 0) "Fuente verificada" else "Contexto limitado",
                    isBullish = if (verifiedCount > 0 && isPositive) true else null,
                    reasoningSteps = listOf(
                        "1. Filtrado de ${relevantNews.size} noticias de ${asset.symbol}.",
                        "2. Ponderación de tier de fuente: $verifiedCount verificadas.",
                        "3. Impacto neto en sentimiento: ${if (verifiedCount > 0 && isPositive) "Constructivo" else "Neutro"}."
                    ),
                    confidenceScore = if (verifiedCount > 0) 74 else 48
                ),
                AgentOpinion(
                    agentId = AgentId.A,
                    headline = "Quant · RSI ${f1(rsi14)} · EV ${f1(netExpectancy)}%",
                    summary = "Precio ${if (aboveSma) "sobre" else "bajo"} SMA20 (${fp(sma20)}). Monte Carlo +10%/-2% (5d): ${f1(mcTpFirst)}% (breakeven sin costes: ${f1(breakeven)}%).",
                    keyPoints = listOf(
                        "Expectativa neta est.: ${f1(netExpectancy)}% (costes 0.50%)",
                        "Kelly 1/4 sugerido: ${f1(kellyPct)}% del capital"
                    ),
                    invalidationCondition = "Expectativa neta <= 0 en validación fuera de muestra (250 trades).",
                    confidenceLabel = "Cálculo en código",
                    isBullish = aboveSma && netExpectancy > 0,
                    reasoningSteps = listOf(
                        "1. RSI(14) Wilder = ${f1(rsi14)} (${if (rsiHealthy) "zona óptima" else "zona extrema"}).",
                        "2. SMA(20) = ${fp(sma20)} vs precio ${fp(asset.price)}.",
                        "3. Simulación Monte Carlo de barrera: ${f1(mcTpFirst)}% probabilidad de TP antes de SL.",
                        "4. Fracción de Kelly conservadora (25%): ${f1(kellyPct)}%."
                    ),
                    confidenceScore = if (netExpectancy > 0) 78 else 64
                ),
                AgentOpinion(
                    agentId = AgentId.M,
                    headline = "Riesgo · Vol ${f1(asset.volatilityAnnualPct)}%",
                    summary = if (asset.volatilityAnnualPct > 55) {
                        "Riesgo elevado de latigazo y slippage. Un stop loss puede ejecutarse peor ante gaps de apertura."
                    } else {
                        "Riesgo moderado; vigilar ruptura de soporte ${fp(asset.supportLevel)} (-${f1(distSupPct)}%) y toma de beneficios."
                    },
                    keyPoints = listOf(
                        "Distancia a soporte: ${f1(distSupPct)}%",
                        "Liquidez: ${asset.liquidityNote}"
                    ),
                    invalidationCondition = "Reducción sostenida de volatilidad y cierre sobre ${fp(asset.resistanceLevel)}.",
                    confidenceLabel = "Auditoría Riesgo",
                    isBullish = false,
                    reasoningSteps = listOf(
                        "1. Nivel de volatilidad anualizada: ${f1(asset.volatilityAnnualPct)}%.",
                        "2. Margen hasta soporte inmediato: ${f1(distSupPct)}%.",
                        "3. Alerta de ejecución: aplicar deslizamiento pesimista antes de simular."
                    ),
                    confidenceScore = if (asset.volatilityAnnualPct > 55) 82 else 68
                ),
                AgentOpinion(
                    agentId = AgentId.E,
                    headline = "Tesis Alcista · R/R hacia ${fp(asset.resistanceLevel)}",
                    summary = "Margen potencial hasta resistencia: +${f1(distResPct)}%. ${if (nearSupport) "Proximidad al soporte mejora asimetría de entrada." else "Mejor esperar retroceso hacia soporte."}",
                    keyPoints = listOf(
                        "Objetivo vigilancia: ${fp(asset.resistanceLevel)} (+${f1(distResPct)}%)",
                        "Puntuación de escáner: ${asset.opportunityScore}/100 (${asset.convictionLabel})"
                    ),
                    invalidationCondition = "Cierre diario bajo ${fp(asset.supportLevel)} con volumen creciente.",
                    confidenceLabel = "Escenario Alcista",
                    isBullish = true,
                    reasoningSteps = listOf(
                        "1. Cálculo de distancia a resistencia ${fp(asset.resistanceLevel)}: +${f1(distResPct)}%.",
                        "2. Evaluación de proximidad a soporte: ${if (nearSupport) "Cercano (favorable)" else "Intermedio"}.",
                        "3. Condición de invalidez clara en ${fp(asset.supportLevel)}."
                    ),
                    confidenceScore = if (aboveSma && nearSupport) 76 else 58
                )
            ),
            requiresFirebaseNotice = true,
            changeMindTrigger = "Cierre confirmado sobre ${fp(asset.resistanceLevel)} con volumen > 1.3x y sin alertas regulatorias nuevas.",
            engineSource = "Motor Local Inteligente",
            reasoningSummary = "Debate 2 rondas completado: Ronda 1 (N→A→M→E sobre RSI Wilder, SMA20, Monte Carlo y Kelly 1/4) + Ronda 2 (refutación cruzada Muro ↔ Estela sobre soporte/volatilidad).",
            confidenceScore = coordScore
        )
    }

    override suspend fun askCouncil(
        asset: MarketAsset,
        report: CouncilReport?,
        question: String,
        news: List<NewsItem>
    ): String {
        val candles = MarketSeedData.generateCandles(asset, Timeframe.Y1)
        val closes = candles.map { it.close }
        val sma20 = QuantEngine.calculateSma(closes, 20)
        val rsi14 = QuantEngine.calculateRsi(closes, 14)
        val q = question.lowercase(Locale.getDefault())

        return when {
            q.contains("soporte") || q.contains("cae") || q.contains("baja") || q.contains("stop") ->
                "Muro & Atlas (${asset.symbol}): Si cae hacia ${fp(asset.supportLevel)} (${f1(QuantEngine.distanceToSupportPct(asset.price, asset.supportLevel))}% por debajo del precio actual), un cierre diario por debajo con volumen creciente invalida la tesis alcista. En simulación, evita ampliar la posición y deja actuar el stop loss."
            q.contains("resistencia") || q.contains("sube") || q.contains("objetivo") || q.contains("compra") ->
                "Estela & Coordinador (${asset.symbol}): La resistencia inmediata está en ${fp(asset.resistanceLevel)} (+${f1(QuantEngine.distanceToResistancePct(asset.price, asset.resistanceLevel))}%). Para confirmar ruptura sana, conviene volumen >1.3x y RSI actual (${f1(rsi14)}) por debajo de 72. Veredicto vigente: ${report?.verdict?.label ?: "Vigilar"}."
            q.contains("noticia") || q.contains("catalizador") -> {
                val n = news.firstOrNull { it.assetSymbol.equals(asset.symbol, ignoreCase = true) }
                if (n != null) {
                    "Nexo (${asset.symbol}): El titular más relevante en base local es \"${n.title}\" (${n.source}, ${if (n.isVerifiedFact) "hecho verificado" else "por confirmar"})."
                } else {
                    "Nexo (${asset.symbol}): No hay noticias locales vinculadas actualmente. Sin catalizadores verificados, el Coordinador prioriza cautela."
                }
            }
            else ->
                "Coordinador (${asset.symbol}): Con precio ${fp(asset.price)}, SMA20 ${fp(sma20)}, RSI(14) ${f1(rsi14)} y volatilidad ${f1(asset.volatilityAnnualPct)}%, el veredicto actual es \"${report?.verdict?.label ?: "Vigilar"}\". Configura una API en Ajustes para habilitar razonamiento generativo multi-modelo con failover."
        }
    }

    private fun f1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fp(v: Double): String = String.format(Locale.US, "$%.2f", v)
}

/**
 * Repositorio multi-proveedor real (Gemini nativo + cualquier API compatible con OpenAI /v1:
 * OpenRouter, Groq, OpenCode Zen, Cerebras, NVIDIA o personalizada).
 * Soporta:
 * - Cargar catálogo real de modelos desde GET /models.
 * - Probar qué modelos responden realmente y quedarse SOLO con los que funcionan.
 * - Auto-failover: si un modelo falla (429/5xx/timeout/JSON inválido), brinca automáticamente al siguiente.
 */
class GeminiReasoningAiRepository(
    private val configProvider: () -> AiProviderConfig,
    private val fallback: AgentAiRepository = SmartLocalAgentAiRepository()
) : AgentAiRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .build()

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun isProviderReady(cfg: AiProviderConfig): Boolean {
        if (!cfg.geminiEnabled) return false
        return cfg.apiKey.isNotBlank() || cfg.providerType.allowsAnonymous
    }

    private fun orderedCandidateModels(cfg: AiProviderConfig): List<String> {
        val baseList = (listOf(cfg.modelName) + cfg.availableModels + cfg.providerType.defaultModels)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return if (cfg.autoFailover) baseList else listOfNotNull(baseList.firstOrNull())
    }

    override suspend fun fetchModels(config: AiProviderConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = config.baseUrl.trim().trimEnd('/').ifBlank { config.providerType.defaultBaseUrl }
            val key = config.apiKey.trim()

            val request = if (config.providerType.isGeminiNative) {
                require(key.isNotEmpty()) { "Necesitas una API Key de Gemini para cargar modelos." }
                Request.Builder()
                    .url("$base/models?key=$key")
                    .get()
                    .build()
            } else {
                Request.Builder()
                    .url("$base/models")
                    .apply { if (key.isNotEmpty()) header("Authorization", "Bearer $key") }
                    .get()
                    .build()
            }

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code}: no se pudieron cargar modelos")
                }
                val root = JSONObject(response.body?.string().orEmpty())
                val models = mutableListOf<String>()

                if (config.providerType.isGeminiNative) {
                    val arr = root.optJSONArray("models") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val m = arr.optJSONObject(i) ?: continue
                        val name = m.optString("name").removePrefix("models/")
                        val methods = m.optJSONArray("supportedGenerationMethods")
                        val supportsGen = methods == null || (0 until methods.length()).any {
                            methods.optString(it) == "generateContent"
                        }
                        if (name.isNotBlank() && supportsGen) models.add(name)
                    }
                } else {
                    val arr = root.optJSONArray("data") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val m = arr.optJSONObject(i) ?: continue
                        val id = m.optString("id").trim()
                        if (id.isNotBlank()) models.add(id)
                    }
                }

                // Ordenar poniendo primero modelos gratuitos (:free / free) o ligeros si existen
                val sorted = models.distinct().sortedByDescending { id ->
                    val l = id.lowercase(Locale.US)
                    when {
                        l.contains(":free") || l.contains("-free") -> 3
                        l.contains("flash") || l.contains("instant") || l.contains("mini") -> 2
                        else -> 1
                    }
                }
                require(sorted.isNotEmpty()) { "El catálogo respondió vacío." }
                sorted
            }
        }
    }

    override suspend fun probeModels(
        config: AiProviderConfig,
        models: List<String>
    ): List<AiModelStatus> = withContext(Dispatchers.IO) {
        val candidates = models.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        candidates.map { modelId ->
            val start = System.currentTimeMillis()
            try {
                callModel(
                    cfg = config,
                    modelId = modelId,
                    prompt = "Responde únicamente: OK",
                    expectJson = false,
                    maxTokens = 8,
                    useProbeClient = true
                )
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                AiModelStatus(id = modelId, isWorking = true, latencyMs = latency)
            } catch (e: Exception) {
                AiModelStatus(
                    id = modelId,
                    isWorking = false,
                    latencyMs = System.currentTimeMillis() - start,
                    error = e.message?.take(60) ?: "Error"
                )
            }
        }
    }

    override suspend fun analyzeCouncil(
        asset: MarketAsset,
        news: List<NewsItem>,
        noOpportunityMode: Boolean
    ): CouncilReport {
        val cfg = configProvider()
        if (!isProviderReady(cfg)) {
            return fallback.analyzeCouncil(asset, news, noOpportunityMode)
        }

        val candles = MarketSeedData.generateCandles(asset, Timeframe.Y1)
        val closes = candles.map { it.close }
        val sma20 = QuantEngine.calculateSma(closes, 20)
        val rsi14 = QuantEngine.calculateRsi(closes, 14)
        val breakeven = QuantEngine.randomWalkBreakevenPct(10.0, 2.0)
        val mcTpFirst = QuantEngine.estimateTpBeforeSlMonteCarlo(asset.volatilityAnnualPct, 10.0, 2.0, 5)
        val relevantNews = news.filter { it.assetSymbol.equals(asset.symbol, ignoreCase = true) }
        val newsDigest = if (relevantNews.isEmpty()) {
            "Sin noticias locales recientes."
        } else {
            relevantNews.joinToString("\n") {
                "- [${if (it.isVerifiedFact) "VERIFICADA" else "POR CONFIRMAR"}] ${it.source}: ${it.title}"
            }
        }

        val prompt = """
Actúa como un consejo educativo de trading cuantitativo multiagente (solo simulación, nunca asesoría financiera real).
Debes razonar en español de forma rigurosa, detectar contradicciones entre agentes y devolver ÚNICAMENTE JSON válido (sin markdown ni texto extra).

ACTIVO: ${asset.symbol} (${asset.name})
Sector: ${asset.sector} | Precio: ${asset.price} | Cambio 24h: ${asset.changePct}%
Soporte: ${asset.supportLevel} | Resistencia: ${asset.resistanceLevel}
Volatilidad anual: ${asset.volatilityAnnualPct}% | Puntuación escáner: ${asset.opportunityScore}/100
SMA20: ${String.format(Locale.US, "%.2f", sma20)} | RSI(14) Wilder: ${String.format(Locale.US, "%.1f", rsi14)}
Breakeven aleatorio (+10%/-2%): ${String.format(Locale.US, "%.1f", breakeven)}% | Monte Carlo 5d TP antes SL: ${String.format(Locale.US, "%.1f", mcTpFirst)}%
Modo Sin Oportunidad activo: $noOpportunityMode
Noticias:
$newsDigest

Devuelve exactamente este esquema JSON:
{
  "verdict": "SIMULATE | WATCH | DISCARD | NO_OPPORTUNITY",
  "confidenceScore": 0-100,
  "coordinatorConclusion": "Síntesis clara en 2-3 frases",
  "reasoningSummary": "Cómo ponderó el Coordinador los 4 agentes",
  "contradictions": ["contradicción 1", "contradicción 2"],
  "changeMindTrigger": "Qué evento exacto cambiaría la decisión",
  "opinions": [
    {
      "agentId": "N | A | M | E",
      "headline": "titular corto",
      "summary": "resumen concreto",
      "keyPoints": ["punto 1", "punto 2"],
      "reasoningSteps": ["1. ...", "2. ...", "3. ..."],
      "invalidationCondition": "condición objetiva",
      "confidenceLabel": "etiqueta corta",
      "confidenceScore": 0-100,
      "isBullish": true | false | null
    }
  ]
}
Ejecuta mentalmente un DEBATE EN 2 RONDAS antes de responder:
- Ronda 1: Cada agente (N, A, M, E) emite su tesis inicial con datos numéricos.
- Ronda 2: Muro (riesgo) refuta explícitamente el punto más débil de Estela (alcista), y Estela responde con una condición objetiva de invalidación. Resume esas dos refutaciones dentro de "contradictions" y explica cómo las ponderaste en "reasoningSummary".
Incluye los 4 agentes en orden exacto: N, A, M, E.
        """.trimIndent()

        val candidates = orderedCandidateModels(cfg)
        for ((index, modelId) in candidates.withIndex()) {
            try {
                val raw = callModel(cfg, modelId, prompt, expectJson = true)
                val parsed = parseCouncilJson(raw, asset, "${cfg.providerType.displayName} · $modelId")
                return if (index > 0) {
                    parsed.copy(
                        reasoningSummary = "Failover automático activo (modelo #${index + 1}: $modelId). ${parsed.reasoningSummary}"
                    )
                } else {
                    parsed
                }
            } catch (_: Exception) {
                // Failover silencioso al siguiente modelo disponible
            }
        }
        return fallback.analyzeCouncil(asset, news, noOpportunityMode)
    }

    override suspend fun askCouncil(
        asset: MarketAsset,
        report: CouncilReport?,
        question: String,
        news: List<NewsItem>
    ): String {
        val cfg = configProvider()
        if (!isProviderReady(cfg)) {
            return fallback.askCouncil(asset, report, question, news)
        }

        val prompt = """
Responde como el Coordinador del Consejo de Agentes (Nexo, Atlas, Muro y Estela) en una app educativa de simulación de trading (no dinero real).
Activo: ${asset.symbol} (${asset.name}), Precio: ${asset.price}, Soporte: ${asset.supportLevel}, Resistencia: ${asset.resistanceLevel}, Volatilidad: ${asset.volatilityAnnualPct}%.
Veredicto actual: ${report?.verdict?.label ?: "Sin reporte"}.
Conclusión actual: ${report?.coordinatorConclusion ?: "No disponible"}.
Pregunta del usuario: "$question"

Responde en español en máximo 4 frases claras, indicando qué agente respalda cada punto y qué dato invalidaría tu razonamiento.
        """.trimIndent()

        val candidates = orderedCandidateModels(cfg)
        for (modelId in candidates) {
            try {
                val text = callModel(cfg, modelId, prompt, expectJson = false).trim()
                if (text.isNotBlank()) return text
            } catch (_: Exception) {
                // Intentar siguiente modelo
            }
        }
        return fallback.askCouncil(asset, report, question, news)
    }

    private suspend fun callModel(
        cfg: AiProviderConfig,
        modelId: String,
        prompt: String,
        expectJson: Boolean,
        maxTokens: Int? = null,
        useProbeClient: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val http = if (useProbeClient) probeClient else client
        val base = cfg.baseUrl.trim().trimEnd('/').ifBlank { cfg.providerType.defaultBaseUrl }
        val key = cfg.apiKey.trim()

        if (cfg.providerType.isGeminiNative) {
            val url = "$base/models/$modelId:generateContent?key=$key"
            val generationConfig = JSONObject().apply {
                put("temperature", cfg.temperature.coerceIn(0.0, 1.0))
                if (expectJson) put("responseMimeType", "application/json")
                if (maxTokens != null) put("maxOutputTokens", maxTokens)
            }
            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    )
                )
                put("generationConfig", generationConfig)
            }
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                val root = JSONObject(response.body?.string().orEmpty())
                root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
            }
        } else {
            val url = "$base/chat/completions"
            val payload = JSONObject().apply {
                put("model", modelId)
                put("temperature", cfg.temperature.coerceIn(0.0, 1.0))
                if (maxTokens != null) put("max_tokens", maxTokens)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", prompt)
                    )
                )
                if (expectJson) {
                    put("response_format", JSONObject().put("type", "json_object"))
                }
            }
            val reqBuilder = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
            if (key.isNotEmpty()) {
                reqBuilder.header("Authorization", "Bearer $key")
            }
            http.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                val root = JSONObject(response.body?.string().orEmpty())
                root.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
            }
        }
    }

    private fun parseCouncilJson(raw: String, asset: MarketAsset, engineLabel: String): CouncilReport {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)

        val verdictStr = obj.optString("verdict", "WATCH").uppercase(Locale.US)
        val verdict = when (verdictStr) {
            "SIMULATE" -> DecisionVerdict.SIMULATE
            "DISCARD" -> DecisionVerdict.DISCARD
            "NO_OPPORTUNITY" -> DecisionVerdict.NO_OPPORTUNITY
            else -> DecisionVerdict.WATCH
        }

        val contradictions = mutableListOf<String>()
        obj.optJSONArray("contradictions")?.let { arr ->
            for (i in 0 until arr.length()) contradictions.add(arr.optString(i))
        }

        val opinions = mutableListOf<AgentOpinion>()
        obj.optJSONArray("opinions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val agentId = when (item.optString("agentId").uppercase(Locale.US)) {
                    "N" -> AgentId.N
                    "A" -> AgentId.A
                    "M" -> AgentId.M
                    "E" -> AgentId.E
                    else -> AgentId.entries.getOrElse(i) { AgentId.N }
                }
                val keyPoints = mutableListOf<String>()
                item.optJSONArray("keyPoints")?.let { kp ->
                    for (j in 0 until kp.length()) keyPoints.add(kp.optString(j))
                }
                val reasoningSteps = mutableListOf<String>()
                item.optJSONArray("reasoningSteps")?.let { rs ->
                    for (j in 0 until rs.length()) reasoningSteps.add(rs.optString(j))
                }
                val bullishVal: Boolean? = if (item.isNull("isBullish")) null else item.optBoolean("isBullish")
                opinions.add(
                    AgentOpinion(
                        agentId = agentId,
                        headline = item.optString("headline", agentId.displayName),
                        summary = item.optString("summary", ""),
                        keyPoints = keyPoints,
                        invalidationCondition = item.optString("invalidationCondition", "Cambio de contexto."),
                        confidenceLabel = item.optString("confidenceLabel", "IA"),
                        isBullish = bullishVal,
                        reasoningSteps = reasoningSteps,
                        confidenceScore = item.optInt("confidenceScore", 60).coerceIn(0, 100)
                    )
                )
            }
        }

        require(opinions.isNotEmpty()) { "Respuesta JSON sin opiniones de agentes" }

        return CouncilReport(
            assetSymbol = asset.symbol,
            generatedAt = engineLabel,
            verdict = verdict,
            coordinatorConclusion = obj.optString("coordinatorConclusion", ""),
            contradictions = contradictions,
            opinions = opinions.sortedBy { it.agentId.ordinal },
            requiresFirebaseNotice = false,
            changeMindTrigger = obj.optString("changeMindTrigger", ""),
            engineSource = engineLabel,
            reasoningSummary = obj.optString("reasoningSummary", ""),
            confidenceScore = obj.optInt("confidenceScore", 60).coerceIn(0, 100)
        )
    }
}
