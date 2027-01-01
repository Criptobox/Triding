package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ai.AgentAiRepository
import com.example.data.ai.GeminiReasoningAiRepository
import com.example.data.local.PaperOrderEntity
import com.example.data.local.PaperPositionEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.PredictionRecordEntity
import com.example.data.local.RiskAuditEntity
import com.example.data.local.TradingDatabase
import com.example.data.local.WatchlistEntity
import com.example.data.model.AgentId
import com.example.data.model.AiModelStatus
import com.example.data.model.AiProviderConfig
import com.example.data.model.CouncilChatMessage
import com.example.data.model.CouncilReport
import com.example.data.model.GlobalIndexQuote
import com.example.data.model.JiHuConfig
import com.example.data.model.MarketAsset
import com.example.data.model.MarketSegment
import com.example.data.model.NewsItem
import com.example.data.model.RadarProject
import com.example.data.model.RiskCheckResult
import com.example.data.model.RiskLimits
import com.example.data.model.ScenarioReport
import com.example.data.model.SimulationResult
import com.example.data.model.StrategyType
import com.example.data.model.Timeframe
import com.example.data.model.UpdateCheckState
import com.example.data.remote.JiHuUpdateService
import com.example.data.remote.LiveQuote
import com.example.data.remote.MarketDataService
import com.example.data.seed.MarketSeedData
import com.example.domain.QuantEngine
import com.example.notifications.AlertNotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DashboardSummary(
    val portfolioValue: Double = 12450.75,
    val portfolioReturnPct: Double = 8.24,
    val cashAvailable: Double = 8500.0,
    val exposureValue: Double = 2980.0,
    val exposurePct: Double = 24.0,
    val opportunitiesToday: Int = 3
)

class TradingViewModel(application: Application) : AndroidViewModel(application) {

    private val database = TradingDatabase.getInstance(application)
    private val dao = database.tradingDao()
    private val prefs = PreferencesRepository(application)
    private val jiHuService = JiHuUpdateService()
    private val marketDataService = MarketDataService()

    private val _liveQuotes = MutableStateFlow<Map<String, LiveQuote>>(emptyMap())
    val liveQuotes: StateFlow<Map<String, LiveQuote>> = _liveQuotes.asStateFlow()

    private val _livePricesLoading = MutableStateFlow(false)
    val livePricesLoading: StateFlow<Boolean> = _livePricesLoading.asStateFlow()

    private val _livePricesError = MutableStateFlow<String?>(null)
    val livePricesError: StateFlow<String?> = _livePricesError.asStateFlow()

    private val _livePricesUpdatedAtMillis = MutableStateFlow<Long?>(null)
    val livePricesUpdatedAtMillis: StateFlow<Long?> = _livePricesUpdatedAtMillis.asStateFlow()

    val assets: List<MarketAsset> = MarketSeedData.assets
    val globalIndices: List<GlobalIndexQuote> = MarketSeedData.globalIndices
    val allNews: List<NewsItem> = MarketSeedData.newsItems
    val radarProjects: List<RadarProject> = MarketSeedData.radarProjects
    val installedVersionName: String = BuildConfig.VERSION_NAME
    val installedVersionCode: Int = BuildConfig.VERSION_CODE

    val activeSegment: StateFlow<MarketSegment> = prefs.activeSegment
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MarketSegment.STOCKS)

    val noOpportunityMode: StateFlow<Boolean> = prefs.noOpportunityMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val riskLimits: StateFlow<RiskLimits> = prefs.riskLimits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RiskLimits())

    val jiHuConfig: StateFlow<JiHuConfig> = prefs.jiHuConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JiHuConfig())

    val aiConfig: StateFlow<AiProviderConfig> = prefs.aiConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiProviderConfig())

    private val aiRepository: AgentAiRepository = GeminiReasoningAiRepository(
        configProvider = { aiConfig.value }
    )

    val positions: StateFlow<List<PaperPositionEntity>> = dao.observePositions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<PaperOrderEntity>> = dao.observeOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val predictions: StateFlow<List<PredictionRecordEntity>> = dao.observePredictions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val riskLogs: StateFlow<List<RiskAuditEntity>> = dao.observeRiskLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchlist: StateFlow<List<WatchlistEntity>> = dao.observeWatchlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSymbol = MutableStateFlow("NVDA")
    val selectedSymbol: StateFlow<String> = _selectedSymbol.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow(Timeframe.D1)
    val selectedTimeframe: StateFlow<Timeframe> = _selectedTimeframe.asStateFlow()

    private val _councilReport = MutableStateFlow<CouncilReport?>(null)
    val councilReport: StateFlow<CouncilReport?> = _councilReport.asStateFlow()

    private val _councilLoading = MutableStateFlow(false)
    val councilLoading: StateFlow<Boolean> = _councilLoading.asStateFlow()

    private val _councilChat = MutableStateFlow<List<CouncilChatMessage>>(emptyList())
    val councilChat: StateFlow<List<CouncilChatMessage>> = _councilChat.asStateFlow()

    private val _councilAsking = MutableStateFlow(false)
    val councilAsking: StateFlow<Boolean> = _councilAsking.asStateFlow()

    private val _aiModelsLoading = MutableStateFlow(false)
    val aiModelsLoading: StateFlow<Boolean> = _aiModelsLoading.asStateFlow()

    private val _aiProbeRunning = MutableStateFlow(false)
    val aiProbeRunning: StateFlow<Boolean> = _aiProbeRunning.asStateFlow()

    private val _aiModelStatuses = MutableStateFlow<List<AiModelStatus>>(emptyList())
    val aiModelStatuses: StateFlow<List<AiModelStatus>> = _aiModelStatuses.asStateFlow()

    private val _aiStatusMessage = MutableStateFlow<String?>(null)
    val aiStatusMessage: StateFlow<String?> = _aiStatusMessage.asStateFlow()

    private val _activeCouncilAgent = MutableStateFlow<AgentId?>(null)
    val activeCouncilAgent: StateFlow<AgentId?> = _activeCouncilAgent.asStateFlow()

    private val _completedCouncilAgents = MutableStateFlow<Set<AgentId>>(emptySet())
    val completedCouncilAgents: StateFlow<Set<AgentId>> = _completedCouncilAgents.asStateFlow()

    private val _coordinatorActive = MutableStateFlow(false)
    val coordinatorActive: StateFlow<Boolean> = _coordinatorActive.asStateFlow()

    private val _orchestrationStageLabel = MutableStateFlow("")
    val orchestrationStageLabel: StateFlow<String> = _orchestrationStageLabel.asStateFlow()

    private val _orchestrationProgress = MutableStateFlow(0f)
    val orchestrationProgress: StateFlow<Float> = _orchestrationProgress.asStateFlow()

    private var councilJob: Job? = null

    private val _selectedStrategy = MutableStateFlow(StrategyType.TREND_RSI)
    val selectedStrategy: StateFlow<StrategyType> = _selectedStrategy.asStateFlow()

    private val _simulationResult = MutableStateFlow<SimulationResult?>(null)
    val simulationResult: StateFlow<SimulationResult?> = _simulationResult.asStateFlow()

    private val _comparisonResults = MutableStateFlow<List<SimulationResult>>(emptyList())
    val comparisonResults: StateFlow<List<SimulationResult>> = _comparisonResults.asStateFlow()

    private val _scenarioHorizonDays = MutableStateFlow(5)
    val scenarioHorizonDays: StateFlow<Int> = _scenarioHorizonDays.asStateFlow()

    private val _scenarioReport = MutableStateFlow<ScenarioReport?>(null)
    val scenarioReport: StateFlow<ScenarioReport?> = _scenarioReport.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _lastOrderFeedback = MutableStateFlow<String?>(null)
    val lastOrderFeedback: StateFlow<String?> = _lastOrderFeedback.asStateFlow()

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        positions,
        orders,
        riskLimits,
        activeSegment,
        noOpportunityMode
    ) { posList, ordList, limits, segment, noOpp ->
        val segPositions = posList.filter { it.segment == segment.name }
        val exposureVal = segPositions.sumOf { pos ->
            val currentPrice = MarketSeedData.assetBySymbol(pos.symbol).price
            pos.quantity * currentPrice
        }
        val baseCash = if (segment == MarketSegment.STOCKS) limits.startingCapital else 5000.0
        val unrealizedPnl = segPositions.sumOf { pos ->
            val currentPrice = MarketSeedData.assetBySymbol(pos.symbol).price
            (currentPrice - pos.avgEntryPrice) * pos.quantity
        }
        val feesPaid = ordList
            .filter { it.segment == segment.name && it.status == "FILLED_SIM" }
            .sumOf { it.feesPaid }

        val portfolioVal = (baseCash + unrealizedPnl - feesPaid).coerceAtLeast(0.0)
        val returnPct = if (baseCash > 0) ((portfolioVal - baseCash) / baseCash) * 100.0 else 0.0
        val expPct = if (portfolioVal > 0) (exposureVal / portfolioVal) * 100.0 else 0.0
        val opps = if (noOpp) 0 else assets.count { it.category.segment == segment && it.opportunityScore >= 85 }
        DashboardSummary(
            portfolioValue = portfolioVal,
            portfolioReturnPct = returnPct,
            cashAvailable = (portfolioVal - exposureVal).coerceAtLeast(0.0),
            exposureValue = exposureVal,
            exposurePct = expPct.coerceIn(0.0, 100.0),
            opportunitiesToday = opps
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    init {
        // Precios reales al abrir y refresco cada 60 s mientras la app esté abierta.
        viewModelScope.launch {
            while (true) {
                refreshLivePrices()
                delay(60_000L)
            }
        }
        viewModelScope.launch {
            seedDatabaseIfEmpty()
            refreshCouncil(_selectedSymbol.value)
            runSimulation(_selectedSymbol.value, _selectedStrategy.value)
            recalculateScenarios(_selectedSymbol.value, _scenarioHorizonDays.value)
            val cfg = prefs.jiHuConfig.first()
            if (cfg.autoCheckOnStart && !cfg.projectPath.startsWith("tu-usuario")) {
                checkForJiHuUpdates()
            }
        }
    }

    private suspend fun seedDatabaseIfEmpty() {
        if (dao.countPredictions() == 0) {
            dao.insertPredictions(MarketSeedData.initialPredictions)
            MarketSeedData.initialPositions.forEach { dao.upsertPosition(it) }
            MarketSeedData.initialRiskLogs.forEach { dao.insertRiskLog(it) }
            MarketSeedData.initialWatchlist.forEach { dao.upsertWatchlist(it) }
            dao.insertOrder(
                PaperOrderEntity(
                    idempotencyKey = "seed-open-tsla",
                    symbol = "TSLA",
                    segment = MarketSegment.STOCKS.name,
                    side = "BUY",
                    status = "OPEN_PENDING",
                    quantity = 1.05,
                    requestedPrice = 398.40,
                    executedPrice = 0.0,
                    feesPaid = 0.0,
                    stopLossPrice = 390.43,
                    takeProfitPrice = 438.24,
                    origin = "MANUAL",
                    note = "Orden simulada en espera de confirmación de soporte"
                )
            )
        }
    }

    fun selectSegment(segment: MarketSegment) {
        viewModelScope.launch {
            prefs.setActiveSegment(segment)
            val firstInSegment = assets.firstOrNull { it.category.segment == segment }
            if (firstInSegment != null) {
                selectAsset(firstInSegment.symbol)
            }
        }
    }

    fun toggleNoOpportunityMode(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setNoOpportunityMode(enabled)
            refreshCouncil(_selectedSymbol.value)
        }
    }

    fun selectAsset(symbol: String) {
        _selectedSymbol.value = symbol
        _councilChat.value = emptyList()
        refreshCouncil(symbol)
        runSimulation(symbol, _selectedStrategy.value)
        recalculateScenarios(symbol, _scenarioHorizonDays.value)
    }

    fun selectTimeframe(timeframe: Timeframe) {
        _selectedTimeframe.value = timeframe
    }

    fun updateAiConfig(config: AiProviderConfig) {
        viewModelScope.launch {
            prefs.updateAiConfig(config)
            refreshCouncil(_selectedSymbol.value)
        }
    }

    /**
     * Carga todo el catálogo remoto de modelos desde GET /models y luego,
     * si [probeAfterLoad] es true, prueba todos y conserva SOLO los que funcionan.
     */
    fun loadAiModels(config: AiProviderConfig, probeAfterLoad: Boolean = false) {
        viewModelScope.launch {
            _aiModelsLoading.value = true
            _aiStatusMessage.value = "Cargando catálogo de ${config.providerType.displayName}…"
            val result = aiRepository.fetchModels(config)
            result.fold(
                onSuccess = { models ->
                    val updated = config.copy(
                        availableModels = models,
                        modelName = if (config.modelName in models) config.modelName else models.first()
                    )
                    prefs.updateAiConfig(updated)
                    _aiModelStatuses.value = models.map { AiModelStatus(id = it, isWorking = null) }
                    _aiStatusMessage.value = "${models.size} modelo(s) cargados de ${config.providerType.displayName}."
                    _aiModelsLoading.value = false
                    if (probeAfterLoad) {
                        probeAndKeepWorkingModels(updated, models)
                    }
                },
                onFailure = { err ->
                    _aiStatusMessage.value = "No se pudieron cargar modelos: ${err.message ?: "error de red"}"
                    _aiModelsLoading.value = false
                }
            )
        }
    }

    /**
     * Prueba cada modelo en [modelsToTest] contra el proveedor real, ordena por latencia
     * y GUARDA ÚNICAMENTE los que respondieron correctamente.
     */
    fun probeAndKeepWorkingModels(config: AiProviderConfig, modelsToTest: List<String> = config.availableModels) {
        viewModelScope.launch {
            val candidates = modelsToTest.ifEmpty { config.providerType.defaultModels }
            _aiProbeRunning.value = true
            _aiStatusMessage.value = "Probando ${candidates.size} modelo(s) en ${config.providerType.displayName}…"

            val statuses = aiRepository.probeModels(config, candidates)
            _aiModelStatuses.value = statuses
            val working = statuses
                .filter { it.isWorking == true }
                .sortedBy { it.latencyMs ?: Long.MAX_VALUE }

            if (working.isNotEmpty()) {
                val workingIds = working.map { it.id }
                val updated = config.copy(
                    geminiEnabled = true,
                    availableModels = workingIds,
                    modelName = workingIds.first()
                )
                prefs.updateAiConfig(updated)
                val best = working.first()
                _aiStatusMessage.value =
                    "${working.size} de ${statuses.size} modelos funcionan. Guardados solo los activos (principal: ${best.id} · ${best.latencyMs ?: 0} ms)."
            } else {
                _aiStatusMessage.value =
                    "Ninguno de los ${statuses.size} modelos respondió (revisa clave, URL o límite gratuito). Se mantiene el Motor Local."
            }
            _aiProbeRunning.value = false
        }
    }

    fun refreshLivePrices(forceRefresh: Boolean = false) {
        if (_livePricesLoading.value) return
        viewModelScope.launch {
            _livePricesLoading.value = true
            try {
                val symbols = assets.map { it.symbol }
                val result = marketDataService.fetchLiveQuotes(symbols, forceRefresh = forceRefresh)
                if (result.quotes.isNotEmpty()) {
                    // Conserva el último precio real de los símbolos que fallaron.
                    _liveQuotes.value = _liveQuotes.value + result.quotes
                    _livePricesUpdatedAtMillis.value =
                        result.quotes.values.maxOf { it.fetchedAtMillis }
                }
                _livePricesError.value = if (result.errors.isEmpty()) {
                    null
                } else {
                    "Sin precio real en ${result.errors.size} símbolo(s): " +
                        result.errors.take(2).joinToString(" · ")
                }
            } catch (e: Exception) {
                _livePricesError.value =
                    "No se pudieron cargar precios reales: ${e.message ?: "error de red"}"
            } finally {
                _livePricesLoading.value = false
            }
        }
    }

    fun refreshCouncil(symbol: String = _selectedSymbol.value) {
        councilJob?.cancel()
        councilJob = viewModelScope.launch {
            _councilLoading.value = true
            _completedCouncilAgents.value = emptySet()
            _coordinatorActive.value = false
            _orchestrationProgress.value = 0.06f

            val stages = listOf(
                Triple(AgentId.N, "Nexo buscando noticias y comunicados de $symbol…", 0.22f),
                Triple(AgentId.A, "Atlas calculando volatilidad, RSI Wilder y breakeven…", 0.44f),
                Triple(AgentId.M, "Muro auditando riesgos y contradicciones…", 0.66f),
                Triple(AgentId.E, "Estela proyectando escenarios alcistas…", 0.84f)
            )
            val completed = mutableSetOf<AgentId>()
            for ((agent, label, progress) in stages) {
                _activeCouncilAgent.value = agent
                _orchestrationStageLabel.value = label
                _orchestrationProgress.value = progress
                delay(380L)
                completed.add(agent)
                _completedCouncilAgents.value = completed.toSet()
            }

            _activeCouncilAgent.value = null
            _coordinatorActive.value = true
            _orchestrationStageLabel.value = "Coordinador sintetizando veredicto final…"
            _orchestrationProgress.value = 0.94f

            val asset = MarketSeedData.assetBySymbol(symbol)
            val report = aiRepository.analyzeCouncil(
                asset = asset,
                news = allNews,
                noOpportunityMode = noOpportunityMode.value
            )
            _councilReport.value = report
            _coordinatorActive.value = false
            _orchestrationProgress.value = 1f
            _orchestrationStageLabel.value = "Consejo completado ($symbol · ${report.engineSource})"
            _councilLoading.value = false
        }
    }

    fun askCouncilQuestion(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _councilAsking.value) return
        val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val userMsg = CouncilChatMessage(
            id = "u-${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = clean,
            timestampLabel = now
        )
        _councilChat.value = _councilChat.value + userMsg
        viewModelScope.launch {
            _councilAsking.value = true
            val asset = MarketSeedData.assetBySymbol(_selectedSymbol.value)
            val answer = aiRepository.askCouncil(
                asset = asset,
                report = _councilReport.value,
                question = clean,
                news = allNews
            )
            val engineLabel = _councilReport.value?.engineSource ?: "Motor Local Inteligente"
            val aiMsg = CouncilChatMessage(
                id = "a-${UUID.randomUUID().toString().take(8)}",
                isUser = false,
                text = answer,
                engineLabel = engineLabel,
                timestampLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            )
            _councilChat.value = _councilChat.value + aiMsg
            _councilAsking.value = false
        }
    }

    fun selectStrategy(strategy: StrategyType) {
        _selectedStrategy.value = strategy
        runSimulation(_selectedSymbol.value, strategy)
    }

    fun runSimulation(
        symbol: String = _selectedSymbol.value,
        strategy: StrategyType = _selectedStrategy.value
    ) {
        val asset = MarketSeedData.assetBySymbol(symbol)
        val limits = riskLimits.value
        val allResults = StrategyType.entries.map { QuantEngine.runBacktestSimulation(asset, it, limits) }
        _comparisonResults.value = allResults
        _simulationResult.value = allResults.firstOrNull { it.strategy == strategy }
            ?: QuantEngine.runBacktestSimulation(asset, strategy, limits)
    }

    fun setScenarioHorizon(days: Int) {
        _scenarioHorizonDays.value = days
        recalculateScenarios(_selectedSymbol.value, days)
    }

    fun recalculateScenarios(
        symbol: String = _selectedSymbol.value,
        days: Int = _scenarioHorizonDays.value
    ) {
        val asset = MarketSeedData.assetBySymbol(symbol)
        _scenarioReport.value = QuantEngine.buildScenarioReport(asset, days, riskLimits.value)
    }

    fun toggleWatchlist(symbol: String) {
        viewModelScope.launch {
            val exists = watchlist.value.any { it.symbol == symbol }
            if (exists) {
                dao.removeWatchlist(symbol)
            } else {
                val asset = MarketSeedData.assetBySymbol(symbol)
                dao.upsertWatchlist(
                    WatchlistEntity(
                        symbol = symbol,
                        alertPriceTarget = asset.resistanceLevel,
                        alertNote = "Seguimiento manual desde Trading Intel"
                    )
                )
            }
        }
    }

    fun updateRiskLimits(limits: RiskLimits) {
        viewModelScope.launch {
            prefs.updateRiskLimits(limits)
            runSimulation(_selectedSymbol.value, _selectedStrategy.value)
            recalculateScenarios(_selectedSymbol.value, _scenarioHorizonDays.value)
        }
    }

    fun toggleTradingPaused() {
        viewModelScope.launch {
            val newPaused = !riskLimits.value.tradingPaused
            prefs.setTradingPaused(newPaused)
            dao.insertRiskLog(
                RiskAuditEntity(
                    symbol = "SISTEMA",
                    action = "KILL_SWITCH",
                    reason = if (newPaused) "Interruptor general activado: órdenes simuladas bloqueadas." else "Simulación reanudada por el usuario."
                )
            )
        }
    }

    fun previewRiskCheck(
        symbol: String,
        riskAmountUsd: Double,
        stopLossPct: Double,
        takeProfitPct: Double
    ): RiskCheckResult {
        val asset = MarketSeedData.assetBySymbol(symbol)
        val summary = dashboardSummary.value
        return QuantEngine.evaluateOrderRisk(
            asset = asset,
            riskAmountUsd = riskAmountUsd,
            stopLossPct = stopLossPct,
            takeProfitPct = takeProfitPct,
            currentPortfolioValue = summary.portfolioValue,
            currentExposureUsd = summary.exposureValue,
            limits = riskLimits.value,
            cashAvailableUsd = summary.cashAvailable
        )
    }

    fun submitPaperBuyOrder(
        symbol: String,
        riskAmountUsd: Double,
        stopLossPct: Double,
        takeProfitPct: Double
    ) {
        viewModelScope.launch {
            val asset = MarketSeedData.assetBySymbol(symbol)
            val limits = riskLimits.value
            val summary = dashboardSummary.value
            val check = QuantEngine.evaluateOrderRisk(
                asset = asset,
                riskAmountUsd = riskAmountUsd,
                stopLossPct = stopLossPct,
                takeProfitPct = takeProfitPct,
                currentPortfolioValue = summary.portfolioValue,
                currentExposureUsd = summary.exposureValue,
                limits = limits,
                cashAvailableUsd = summary.cashAvailable
            )

            // Clave idempotente determinista en ventana de 5 segundos (sin UUID aleatorio)
            // para bloquear realmente dobles toques accidentales.
            val bucket5s = System.currentTimeMillis() / 5000L
            val riskRounded = String.format(Locale.US, "%.0f", riskAmountUsd)
            val idempotencyKey = "sim-BUY-${symbol}-${riskRounded}-${bucket5s}"
            if (dao.countOrdersByKey(idempotencyKey) > 0) {
                _lastOrderFeedback.value = "Orden duplicada bloqueada (ventana de protección de 5s)."
                return@launch
            }

            if (!check.approved) {
                val reason = check.reasons.joinToString(" ")
                dao.insertOrder(
                    PaperOrderEntity(
                        idempotencyKey = idempotencyKey,
                        symbol = asset.symbol,
                        segment = asset.category.segment.name,
                        side = "BUY",
                        status = "REJECTED_RISK",
                        quantity = check.recommendedQty,
                        requestedPrice = asset.price,
                        executedPrice = 0.0,
                        feesPaid = 0.0,
                        stopLossPrice = asset.price * (1.0 - stopLossPct / 100.0),
                        takeProfitPrice = asset.price * (1.0 + takeProfitPct / 100.0),
                        origin = "MANUAL",
                        note = reason
                    )
                )
                dao.insertRiskLog(
                    RiskAuditEntity(
                        symbol = asset.symbol,
                        action = "BLOCKED",
                        reason = reason
                    )
                )
                _lastOrderFeedback.value = "Bloqueada por motor de riesgo: ${check.reasons.firstOrNull().orEmpty()}"
                return@launch
            }

            val pessimisticPrice = asset.price * (1.0 + limits.slippageBps / 10_000.0)
            val slPrice = pessimisticPrice * (1.0 - stopLossPct / 100.0)
            val tpPrice = pessimisticPrice * (1.0 + takeProfitPct / 100.0)

            dao.insertOrder(
                PaperOrderEntity(
                    idempotencyKey = idempotencyKey,
                    symbol = asset.symbol,
                    segment = asset.category.segment.name,
                    side = "BUY",
                    status = "FILLED_SIM",
                    quantity = check.recommendedQty,
                    requestedPrice = asset.price,
                    executedPrice = pessimisticPrice,
                    feesPaid = check.estimatedCost,
                    stopLossPrice = slPrice,
                    takeProfitPrice = tpPrice,
                    origin = "MANUAL",
                    note = "Ejecución simulada pesimista (incluye deslizamiento y comisión)."
                )
            )

            val existing = positions.value.firstOrNull { it.symbol == asset.symbol }
            val mergedQty = (existing?.quantity ?: 0.0) + check.recommendedQty
            val mergedAvg = if (existing == null) {
                pessimisticPrice
            } else {
                ((existing.quantity * existing.avgEntryPrice) + (check.recommendedQty * pessimisticPrice)) / mergedQty
            }

            dao.upsertPosition(
                PaperPositionEntity(
                    symbol = asset.symbol,
                    name = asset.name,
                    segment = asset.category.segment.name,
                    quantity = mergedQty,
                    avgEntryPrice = mergedAvg,
                    stopLossPrice = slPrice,
                    takeProfitPrice = tpPrice
                )
            )
            dao.insertRiskLog(
                RiskAuditEntity(
                    symbol = asset.symbol,
                    action = "APPROVED",
                    reason = "Orden simulada ejecutada: ${String.format(Locale.US, "%.2f", check.recommendedQty)} uds., riesgo ${String.format(Locale.US, "$%.2f", check.maxLossAmount)}."
                )
            )
            dao.insertPrediction(
                PredictionRecordEntity(
                    symbol = asset.symbol,
                    segment = asset.category.segment.name,
                    horizonLabel = "${_scenarioHorizonDays.value} días",
                    predictedChangePct = takeProfitPct,
                    actualChangePct = null,
                    referencePrice = pessimisticPrice,
                    verdict = "En curso",
                    outcomeStatus = "PENDING",
                    sourcesSummary = "Simulación manual con stop ${String.format(Locale.US, "%.1f", stopLossPct)}%",
                    modelVersion = "Paper Engine v2.1"
                )
            )
            _lastOrderFeedback.value = "Simulación aprobada: ${String.format(Locale.US, "%.2f", check.recommendedQty)} uds. de ${asset.symbol} a ${String.format(Locale.US, "$%.2f", pessimisticPrice)}."
        }
    }

    fun closePaperPosition(symbol: String) {
        viewModelScope.launch {
            val pos = positions.value.firstOrNull { it.symbol == symbol } ?: return@launch
            val asset = MarketSeedData.assetBySymbol(symbol)
            val exitPrice = asset.price * (1.0 - riskLimits.value.slippageBps / 10_000.0)
            val fee = (pos.quantity * exitPrice) * (riskLimits.value.commissionPct / 100.0)
            val grossPnl = (exitPrice - pos.avgEntryPrice) * pos.quantity
            val netPnl = grossPnl - fee
            dao.insertOrder(
                PaperOrderEntity(
                    idempotencyKey = "close-${symbol}-${System.currentTimeMillis() / 5000L}",
                    symbol = symbol,
                    segment = pos.segment,
                    side = "SELL",
                    status = "FILLED_SIM",
                    quantity = pos.quantity,
                    requestedPrice = asset.price,
                    executedPrice = exitPrice,
                    feesPaid = fee,
                    stopLossPrice = pos.stopLossPrice,
                    takeProfitPrice = pos.takeProfitPrice,
                    origin = "MANUAL",
                    note = "Cierre simulado · PnL neto est.: ${String.format(Locale.US, "$%.2f", netPnl)}"
                )
            )
            dao.insertRiskLog(
                RiskAuditEntity(
                    symbol = symbol,
                    action = "POSITION_CLOSED",
                    reason = "Cierre simulado a ${String.format(Locale.US, "$%.2f", exitPrice)} · PnL neto: ${String.format(Locale.US, "$%.2f", netPnl)} (comisión ${String.format(Locale.US, "$%.2f", fee)})."
                )
            )
            // Resolver predicciones pendientes del mismo símbolo para cerrar el ciclo de aprendizaje
            val pending = dao.getPendingPredictionsForSymbol(symbol)
            pending.forEach { pred ->
                val actualPct = if (pred.referencePrice > 0.0) {
                    ((exitPrice - pred.referencePrice) / pred.referencePrice) * 100.0
                } else {
                    0.0
                }
                val isHit = (pred.predictedChangePct >= 0 && actualPct >= 0) ||
                    (pred.predictedChangePct < 0 && actualPct < 0)
                dao.insertPrediction(
                    pred.copy(
                        actualChangePct = actualPct,
                        verdict = if (isHit) "Acierto direccional" else "Fallo direccional",
                        outcomeStatus = if (isHit) "HIT" else "MISS"
                    )
                )
            }
            dao.deletePosition(symbol)
            val resolvedNote = if (pending.isNotEmpty()) " · ${pending.size} predicción(es) calibradas" else ""
            _lastOrderFeedback.value = "Posición $symbol cerrada a ${String.format(Locale.US, "$%.2f", exitPrice)} (PnL neto ${String.format(Locale.US, "$%.2f", netPnl)})$resolvedNote."
        }
    }

    fun clearOrderFeedback() {
        _lastOrderFeedback.value = null
    }

    // --- CSV Export & Local Market Alerts ---

    fun buildPredictionsCsv(): String {
        fun esc(value: String): String = "\"${value.replace("\"", "\"\"")}\""
        val sb = StringBuilder()
        sb.appendLine("Simbolo,Segmento,Horizonte,PrediccionPct,RealPct,PrecioRef,Veredicto,Estado,Fuentes,Modelo")
        predictions.value.forEach { p ->
            sb.appendLine(
                listOf(
                    esc(p.symbol),
                    esc(p.segment),
                    esc(p.horizonLabel),
                    String.format(Locale.US, "%.2f", p.predictedChangePct),
                    p.actualChangePct?.let { String.format(Locale.US, "%.2f", it) } ?: "",
                    String.format(Locale.US, "%.2f", p.referencePrice),
                    esc(p.verdict),
                    esc(p.outcomeStatus),
                    esc(p.sourcesSummary),
                    esc(p.modelVersion)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun scanAndPostAlerts(context: Context): Int {
        if (!AlertNotificationHelper.hasNotificationPermission(context)) return 0
        var posted = 0
        val highImpactNews = allNews.firstOrNull { it.isVerifiedFact }
        if (highImpactNews != null) {
            val ok = AlertNotificationHelper.postAlert(
                context = context,
                notificationId = 1001,
                title = "Noticia verificada: ${highImpactNews.assetSymbol}",
                body = "${highImpactNews.title} (${highImpactNews.source}). Revisa impacto en la app."
            )
            if (ok) posted++
        }

        val watchedSymbols = watchlist.value.map { it.symbol }.toSet()
        val mover = assets
            .filter { it.symbol in watchedSymbols || it.opportunityScore >= 90 }
            .maxByOrNull { kotlin.math.abs(it.changePct) }
        if (mover != null) {
            val sign = if (mover.changePct >= 0) "+" else ""
            val ok = AlertNotificationHelper.postAlert(
                context = context,
                notificationId = 1002,
                title = "Alerta de precio (SIM): ${mover.symbol} $sign${String.format(Locale.US, "%.2f%%", mover.changePct)}",
                body = "Precio ${String.format(Locale.US, "$%.2f", mover.price)} · Soporte ${String.format(Locale.US, "$%.2f", mover.supportLevel)} · Resistencia ${String.format(Locale.US, "$%.2f", mover.resistanceLevel)}."
            )
            if (ok) posted++
        }
        return posted
    }

    fun postTestAlert(context: Context): Boolean {
        return AlertNotificationHelper.postAlert(
            context = context,
            notificationId = 1099,
            title = "Trading Intel · Alerta de prueba",
            body = "Las notificaciones locales están activas para avisarte de noticias y cambios de precio (modo SIMULACIÓN)."
        )
    }

    // --- JiHu (GitLab CN) Release Updater ---

    fun saveJiHuConfig(instanceUrl: String, projectPath: String, autoCheck: Boolean) {
        viewModelScope.launch {
            prefs.updateJiHuConfig(instanceUrl, projectPath, autoCheck)
        }
    }

    fun checkForJiHuUpdates(overrideConfig: JiHuConfig? = null) {
        viewModelScope.launch {
            _updateState.value = UpdateCheckState.Checking
            val cfg = overrideConfig ?: jiHuConfig.value
            val nowLabel = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())

            when (val result = jiHuService.fetchLatestRelease(cfg, installedVersionName)) {
                is JiHuUpdateService.CheckResult.Success -> {
                    prefs.recordJiHuCheck(nowLabel, result.release.tagName)
                    if (result.release.isNewerThanInstalled) {
                        _updateState.value = UpdateCheckState.UpdateAvailable(
                            currentVersion = installedVersionName,
                            release = result.release
                        )
                    } else {
                        _updateState.value = UpdateCheckState.UpToDate(
                            currentVersion = installedVersionName,
                            latestTag = result.release.tagName,
                            checkedAt = nowLabel
                        )
                    }
                }
                is JiHuUpdateService.CheckResult.NoReleases -> {
                    prefs.recordJiHuCheck(nowLabel, "")
                    _updateState.value = UpdateCheckState.Error(
                        "El repositorio respondió, pero aún no tiene releases publicados en JiHu. Crea un tag (p. ej. v1.0.1) y un Release."
                    )
                }
                is JiHuUpdateService.CheckResult.Failure -> {
                    prefs.recordJiHuCheck(nowLabel, "")
                    _updateState.value = UpdateCheckState.Error(result.message)
                }
            }
        }
    }
}
