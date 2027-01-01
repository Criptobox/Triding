package com.example.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.seed.MarketSeedData
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.screens.AssetDetailScreen
import com.example.ui.screens.CouncilScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExplorerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.OpportunitiesScreen
import com.example.ui.screens.OptionsSimScreen
import com.example.ui.screens.PaperTradingScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.RiskScreen
import com.example.ui.screens.ScenariosScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SimulatorScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.TradingViewModel

private val bottomTabs = listOf(
    FloatingNavItem(NavRoutes.DASHBOARD, "Inicio", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    FloatingNavItem(NavRoutes.EXPLORER, "Mercado", Icons.Filled.ShowChart, Icons.Outlined.ShowChart),
    FloatingNavItem(NavRoutes.COUNCIL, "Consejo", Icons.Filled.Forum, Icons.Outlined.Forum),
    FloatingNavItem(NavRoutes.SIMULATOR, "Simular", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    FloatingNavItem(NavRoutes.SETTINGS, "Ajustes", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun TradingApp(
    viewModel: TradingViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val activeSegment by viewModel.activeSegment.collectAsStateWithLifecycle()
    val noOpportunityMode by viewModel.noOpportunityMode.collectAsStateWithLifecycle()
    val riskLimits by viewModel.riskLimits.collectAsStateWithLifecycle()
    val jiHuConfig by viewModel.jiHuConfig.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiConfig.collectAsStateWithLifecycle()
    val aiModelStatuses by viewModel.aiModelStatuses.collectAsStateWithLifecycle()
    val aiModelsLoading by viewModel.aiModelsLoading.collectAsStateWithLifecycle()
    val aiProbeRunning by viewModel.aiProbeRunning.collectAsStateWithLifecycle()
    val aiStatusMessage by viewModel.aiStatusMessage.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val positions by viewModel.positions.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val predictions by viewModel.predictions.collectAsStateWithLifecycle()
    val riskLogs by viewModel.riskLogs.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val selectedSymbol by viewModel.selectedSymbol.collectAsStateWithLifecycle()
    val selectedTimeframe by viewModel.selectedTimeframe.collectAsStateWithLifecycle()
    val councilReport by viewModel.councilReport.collectAsStateWithLifecycle()
    val councilLoading by viewModel.councilLoading.collectAsStateWithLifecycle()
    val councilChat by viewModel.councilChat.collectAsStateWithLifecycle()
    val councilAsking by viewModel.councilAsking.collectAsStateWithLifecycle()
    val activeCouncilAgent by viewModel.activeCouncilAgent.collectAsStateWithLifecycle()
    val completedCouncilAgents by viewModel.completedCouncilAgents.collectAsStateWithLifecycle()
    val coordinatorActive by viewModel.coordinatorActive.collectAsStateWithLifecycle()
    val orchestrationStageLabel by viewModel.orchestrationStageLabel.collectAsStateWithLifecycle()
    val orchestrationProgress by viewModel.orchestrationProgress.collectAsStateWithLifecycle()
    val selectedStrategy by viewModel.selectedStrategy.collectAsStateWithLifecycle()
    val simulationResult by viewModel.simulationResult.collectAsStateWithLifecycle()
    val comparisonResults by viewModel.comparisonResults.collectAsStateWithLifecycle()
    val scenarioHorizon by viewModel.scenarioHorizonDays.collectAsStateWithLifecycle()
    val scenarioReport by viewModel.scenarioReport.collectAsStateWithLifecycle()
    val lastOrderFeedback by viewModel.lastOrderFeedback.collectAsStateWithLifecycle()
    val liveQuotes by viewModel.liveQuotes.collectAsStateWithLifecycle()
    val livePricesLoading by viewModel.livePricesLoading.collectAsStateWithLifecycle()
    val livePricesError by viewModel.livePricesError.collectAsStateWithLifecycle()
    val livePricesUpdatedAtMillis by viewModel.livePricesUpdatedAtMillis.collectAsStateWithLifecycle()

    val favoriteSymbols = watchlist.map { it.symbol }.toSet()

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                FloatingPillBottomBar(
                    items = bottomTabs,
                    currentRoute = currentRoute,
                    onSelect = ::navigateTab
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = NavRoutes.DASHBOARD,
                modifier = if (!showBottomBar) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier
            ) {
                composable(NavRoutes.DASHBOARD) {
                    DashboardScreen(
                        summary = summary,
                        activeSegment = activeSegment,
                        globalIndices = viewModel.globalIndices,
                        tradingPaused = riskLimits.tradingPaused,
                        noOpportunityMode = noOpportunityMode,
                        updateState = updateState,
                        onSelectSegment = viewModel::selectSegment,
                        onOpenOpportunities = { navController.navigate(NavRoutes.OPPORTUNITIES) },
                        onOpenCouncil = { navigateTab(NavRoutes.COUNCIL) },
                        onOpenScenarios = { navController.navigate(NavRoutes.SCENARIOS) },
                        onOpenRisk = { navController.navigate(NavRoutes.RISK) },
                        onOpenPaperTrading = { navController.navigate(NavRoutes.PAPER_TRADING) },
                        onOpenHistory = { navController.navigate(NavRoutes.HISTORY) },
                        onOpenNews = { navController.navigate(NavRoutes.NEWS) },
                        onOpenRadar = { navController.navigate(NavRoutes.RADAR) },
                        onOpenSettings = { navigateTab(NavRoutes.SETTINGS) },
                        activeCouncilAgent = activeCouncilAgent,
                        councilLoading = councilLoading,
                        onScanAlerts = viewModel::scanAndPostAlerts,
                        liveQuotes = liveQuotes,
                        livePricesError = livePricesError
                    )
                }

                composable(NavRoutes.EXPLORER) {
                    ExplorerScreen(
                        assets = viewModel.assets,
                        favoriteSymbols = favoriteSymbols,
                        onAssetClick = { symbol ->
                            viewModel.selectAsset(symbol)
                            navController.navigate(NavRoutes.assetDetail(symbol))
                        },
                        onToggleFavorite = viewModel::toggleWatchlist,
                        onOpenOpportunities = { navController.navigate(NavRoutes.OPPORTUNITIES) },
                        onOpenRadar = { navController.navigate(NavRoutes.RADAR) },
                        liveQuotes = liveQuotes,
                        livePricesLoading = livePricesLoading,
                        livePricesError = livePricesError,
                        livePricesUpdatedAtMillis = livePricesUpdatedAtMillis,
                        onRefreshLivePrices = { viewModel.refreshLivePrices(forceRefresh = true) }
                    )
                }

                composable(NavRoutes.COUNCIL) {
                    CouncilScreen(
                        assets = viewModel.assets,
                        selectedSymbol = selectedSymbol,
                        report = councilReport,
                        isLoading = councilLoading,
                        activeAgent = activeCouncilAgent,
                        completedAgents = completedCouncilAgents,
                        coordinatorActive = coordinatorActive,
                        stageLabel = orchestrationStageLabel,
                        stageProgress = orchestrationProgress,
                        onSelectAsset = viewModel::selectAsset,
                        onRefreshCouncil = { viewModel.refreshCouncil(selectedSymbol) },
                        onOpenScenarios = { navController.navigate(NavRoutes.SCENARIOS) },
                        onOpenNews = { navController.navigate(NavRoutes.NEWS) },
                        chatMessages = councilChat,
                        isAskingChat = councilAsking,
                        onAskQuestion = viewModel::askCouncilQuestion
                    )
                }

                composable(NavRoutes.SIMULATOR) {
                    SimulatorScreen(
                        assets = viewModel.assets,
                        selectedSymbol = selectedSymbol,
                        selectedStrategy = selectedStrategy,
                        result = simulationResult,
                        comparisonResults = comparisonResults,
                        onSelectAsset = viewModel::selectAsset,
                        onSelectStrategy = viewModel::selectStrategy,
                        onRunSimulation = { viewModel.runSimulation(selectedSymbol, selectedStrategy) },
                        onOpenRisk = { navController.navigate(NavRoutes.RISK) },
                        onOpenPaperTrading = { navController.navigate(NavRoutes.PAPER_TRADING) },
                        onOpenOptionsSim = { navController.navigate(NavRoutes.OPTIONS_SIM) }
                    )
                }

                composable(NavRoutes.OPTIONS_SIM) {
                    OptionsSimScreen(
                        onBack = { navController.popBackStack() },
                        liveQuotes = liveQuotes
                    )
                }

                composable(NavRoutes.SETTINGS) {
                    SettingsScreen(
                        installedVersionName = viewModel.installedVersionName,
                        installedVersionCode = viewModel.installedVersionCode,
                        jiHuConfig = jiHuConfig,
                        updateState = updateState,
                        onSaveJiHuConfig = viewModel::saveJiHuConfig,
                        onCheckJiHuUpdates = { cfg -> viewModel.checkForJiHuUpdates(cfg) },
                        onTestAlert = viewModel::postTestAlert,
                        onScanAlerts = viewModel::scanAndPostAlerts,
                        onOpenHistory = { navController.navigate(NavRoutes.HISTORY) },
                        onOpenRisk = { navController.navigate(NavRoutes.RISK) },
                        aiConfig = aiConfig,
                        aiModelStatuses = aiModelStatuses,
                        aiModelsLoading = aiModelsLoading,
                        aiProbeRunning = aiProbeRunning,
                        aiStatusMessage = aiStatusMessage,
                        onSaveAiConfig = viewModel::updateAiConfig,
                        onLoadAiModels = viewModel::loadAiModels,
                        onProbeAiModels = { cfg -> viewModel.probeAndKeepWorkingModels(cfg) }
                    )
                }

                composable(NavRoutes.OPPORTUNITIES) {
                    OpportunitiesScreen(
                        assets = viewModel.assets,
                        watchlist = watchlist,
                        noOpportunityMode = noOpportunityMode,
                        onToggleNoOpportunity = viewModel::toggleNoOpportunityMode,
                        onAssetClick = { symbol ->
                            viewModel.selectAsset(symbol)
                            navController.navigate(NavRoutes.assetDetail(symbol))
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.ASSET_DETAIL,
                    arguments = listOf(navArgument("symbol") { type = NavType.StringType })
                ) { entry ->
                    val symbol = entry.arguments?.getString("symbol") ?: "NVDA"
                    val asset = MarketSeedData.assetBySymbol(symbol)
                    val relatedNews = viewModel.allNews.filter { it.assetSymbol.equals(symbol, ignoreCase = true) }
                    AssetDetailScreen(
                        asset = asset,
                        timeframe = selectedTimeframe,
                        isFavorite = symbol in favoriteSymbols,
                        relatedNews = relatedNews,
                        onSelectTimeframe = viewModel::selectTimeframe,
                        onToggleFavorite = { viewModel.toggleWatchlist(symbol) },
                        onOpenCouncil = {
                            viewModel.selectAsset(symbol)
                            navigateTab(NavRoutes.COUNCIL)
                        },
                        onOpenScenarios = {
                            viewModel.selectAsset(symbol)
                            navController.navigate(NavRoutes.SCENARIOS)
                        },
                        onOpenNews = {
                            viewModel.selectAsset(symbol)
                            navController.navigate(NavRoutes.NEWS)
                        },
                        onOpenPaperOrder = {
                            viewModel.selectAsset(symbol)
                            navController.navigate(NavRoutes.PAPER_TRADING)
                        },
                        onBack = { navController.popBackStack() },
                        liveQuote = liveQuotes[symbol]
                    )
                }

                composable(NavRoutes.NEWS) {
                    NewsScreen(
                        news = viewModel.allNews,
                        selectedSymbol = selectedSymbol,
                        onScanAlerts = viewModel::scanAndPostAlerts,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.SCENARIOS) {
                    ScenariosScreen(
                        report = scenarioReport,
                        horizonDays = scenarioHorizon,
                        onSelectHorizon = viewModel::setScenarioHorizon,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.RISK) {
                    RiskScreen(
                        exposurePct = summary.exposurePct,
                        limits = riskLimits,
                        auditLogs = riskLogs,
                        onUpdateLimits = viewModel::updateRiskLimits,
                        onToggleTradingPaused = viewModel::toggleTradingPaused,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.PAPER_TRADING) {
                    PaperTradingScreen(
                        assets = viewModel.assets,
                        selectedSymbol = selectedSymbol,
                        positions = positions,
                        orders = orders,
                        riskLimits = riskLimits,
                        lastFeedback = lastOrderFeedback,
                        previewRiskCheck = viewModel::previewRiskCheck,
                        onSelectAsset = viewModel::selectAsset,
                        onSubmitOrder = viewModel::submitPaperBuyOrder,
                        onClosePosition = viewModel::closePaperPosition,
                        onToggleTradingPaused = viewModel::toggleTradingPaused,
                        onClearFeedback = viewModel::clearOrderFeedback,
                        onBack = { navController.popBackStack() },
                        liveQuotes = liveQuotes
                    )
                }

                composable(NavRoutes.HISTORY) {
                    HistoryScreen(
                        predictions = predictions,
                        onBuildCsv = viewModel::buildPredictionsCsv,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.RADAR) {
                    RadarScreen(
                        projects = viewModel.radarProjects,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
