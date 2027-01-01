package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import com.example.data.model.JiHuConfig
import com.example.data.model.MarketSegment
import com.example.data.model.RiskLimits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "trading_intel_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SEGMENT = stringPreferencesKey("active_segment")
        val NO_OPPORTUNITY_MODE = booleanPreferencesKey("no_opportunity_mode")

        val MAX_RISK_PER_TRADE = doublePreferencesKey("max_risk_per_trade_pct")
        val MAX_DAILY_LOSS = doublePreferencesKey("max_daily_loss_pct")
        val MAX_DRAWDOWN = doublePreferencesKey("max_drawdown_pct")
        val MAX_EXPOSURE = doublePreferencesKey("max_exposure_pct")
        val DEFAULT_SL = doublePreferencesKey("default_sl_pct")
        val DEFAULT_TP = doublePreferencesKey("default_tp_pct")
        val SLIPPAGE_BPS = doublePreferencesKey("slippage_bps")
        val COMMISSION_PCT = doublePreferencesKey("commission_pct")
        val STARTING_CAPITAL = doublePreferencesKey("starting_capital")
        val TRADING_PAUSED = booleanPreferencesKey("trading_paused")

        val JIHU_INSTANCE_URL = stringPreferencesKey("jihu_instance_url")
        val JIHU_PROJECT_PATH = stringPreferencesKey("jihu_project_path")
        val JIHU_AUTO_CHECK = booleanPreferencesKey("jihu_auto_check")
        val JIHU_LAST_CHECKED = stringPreferencesKey("jihu_last_checked")
        val JIHU_LAST_TAG = stringPreferencesKey("jihu_last_tag")

        val AI_GEMINI_ENABLED = booleanPreferencesKey("ai_gemini_enabled")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_MODEL_NAME = stringPreferencesKey("ai_model_name")
        val AI_TEMPERATURE = doublePreferencesKey("ai_temperature")
        val AI_SHOW_REASONING = booleanPreferencesKey("ai_show_reasoning")
        val AI_PROVIDER_TYPE = stringPreferencesKey("ai_provider_type")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_AVAILABLE_MODELS = stringPreferencesKey("ai_available_models")
        val AI_AUTO_FAILOVER = booleanPreferencesKey("ai_auto_failover")
    }

    val activeSegment: Flow<MarketSegment> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.SEGMENT]) {
            MarketSegment.CRYPTO.name -> MarketSegment.CRYPTO
            else -> MarketSegment.STOCKS
        }
    }

    val noOpportunityMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NO_OPPORTUNITY_MODE] ?: false
    }

    val riskLimits: Flow<RiskLimits> = context.dataStore.data.map { prefs ->
        RiskLimits(
            maxRiskPerTradePct = prefs[Keys.MAX_RISK_PER_TRADE] ?: 2.0,
            maxDailyLossPct = prefs[Keys.MAX_DAILY_LOSS] ?: 4.0,
            maxDrawdownPct = prefs[Keys.MAX_DRAWDOWN] ?: 10.0,
            maxExposurePct = prefs[Keys.MAX_EXPOSURE] ?: 60.0,
            defaultStopLossPct = prefs[Keys.DEFAULT_SL] ?: 2.0,
            defaultTakeProfitPct = prefs[Keys.DEFAULT_TP] ?: 10.0,
            slippageBps = prefs[Keys.SLIPPAGE_BPS] ?: 15.0,
            commissionPct = prefs[Keys.COMMISSION_PCT] ?: 0.10,
            startingCapital = prefs[Keys.STARTING_CAPITAL] ?: 10000.0,
            tradingPaused = prefs[Keys.TRADING_PAUSED] ?: false
        )
    }

    val jiHuConfig: Flow<JiHuConfig> = context.dataStore.data.map { prefs ->
        JiHuConfig(
            instanceUrl = prefs[Keys.JIHU_INSTANCE_URL] ?: "https://jihulab.com",
            projectPath = prefs[Keys.JIHU_PROJECT_PATH] ?: "tu-usuario/trading-intelligence",
            autoCheckOnStart = prefs[Keys.JIHU_AUTO_CHECK] ?: false,
            lastCheckedAt = prefs[Keys.JIHU_LAST_CHECKED] ?: "Nunca",
            lastKnownTag = prefs[Keys.JIHU_LAST_TAG] ?: ""
        )
    }

    val aiConfig: Flow<AiProviderConfig> = context.dataStore.data.map { prefs ->
        val pType = runCatching {
            AiProviderType.valueOf(prefs[Keys.AI_PROVIDER_TYPE] ?: AiProviderType.GEMINI.name)
        }.getOrDefault(AiProviderType.GEMINI)
        val rawModels = prefs[Keys.AI_AVAILABLE_MODELS].orEmpty()
        val parsedModels = rawModels.split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { pType.defaultModels }
        AiProviderConfig(
            geminiEnabled = prefs[Keys.AI_GEMINI_ENABLED] ?: false,
            providerType = pType,
            baseUrl = (prefs[Keys.AI_BASE_URL] ?: pType.defaultBaseUrl).ifBlank { pType.defaultBaseUrl },
            apiKey = SecureKeyStore.decrypt(prefs[Keys.AI_API_KEY] ?: ""),
            modelName = prefs[Keys.AI_MODEL_NAME] ?: parsedModels.firstOrNull() ?: "gemini-2.5-flash",
            availableModels = parsedModels,
            autoFailover = prefs[Keys.AI_AUTO_FAILOVER] ?: true,
            temperature = prefs[Keys.AI_TEMPERATURE] ?: 0.25,
            showReasoningTrace = prefs[Keys.AI_SHOW_REASONING] ?: true
        )
    }

    suspend fun setActiveSegment(segment: MarketSegment) {
        context.dataStore.edit { it[Keys.SEGMENT] = segment.name }
    }

    suspend fun setNoOpportunityMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NO_OPPORTUNITY_MODE] = enabled }
    }

    suspend fun updateRiskLimits(limits: RiskLimits) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MAX_RISK_PER_TRADE] = limits.maxRiskPerTradePct
            prefs[Keys.MAX_DAILY_LOSS] = limits.maxDailyLossPct
            prefs[Keys.MAX_DRAWDOWN] = limits.maxDrawdownPct
            prefs[Keys.MAX_EXPOSURE] = limits.maxExposurePct
            prefs[Keys.DEFAULT_SL] = limits.defaultStopLossPct
            prefs[Keys.DEFAULT_TP] = limits.defaultTakeProfitPct
            prefs[Keys.SLIPPAGE_BPS] = limits.slippageBps
            prefs[Keys.COMMISSION_PCT] = limits.commissionPct
            prefs[Keys.STARTING_CAPITAL] = limits.startingCapital
            prefs[Keys.TRADING_PAUSED] = limits.tradingPaused
        }
    }

    suspend fun setTradingPaused(paused: Boolean) {
        context.dataStore.edit { it[Keys.TRADING_PAUSED] = paused }
    }

    suspend fun updateJiHuConfig(instanceUrl: String, projectPath: String, autoCheck: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.JIHU_INSTANCE_URL] = instanceUrl.trim().trimEnd('/')
            prefs[Keys.JIHU_PROJECT_PATH] = projectPath.trim().trim('/')
            prefs[Keys.JIHU_AUTO_CHECK] = autoCheck
        }
    }

    suspend fun recordJiHuCheck(checkedAt: String, latestTag: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.JIHU_LAST_CHECKED] = checkedAt
            if (latestTag.isNotBlank()) {
                prefs[Keys.JIHU_LAST_TAG] = latestTag
            }
        }
    }

    suspend fun updateAiConfig(config: AiProviderConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AI_GEMINI_ENABLED] = config.geminiEnabled
            prefs[Keys.AI_PROVIDER_TYPE] = config.providerType.name
            prefs[Keys.AI_BASE_URL] = config.baseUrl.trim().trimEnd('/').ifBlank { config.providerType.defaultBaseUrl }
            prefs[Keys.AI_API_KEY] = SecureKeyStore.encrypt(config.apiKey.trim())
            val safeModels = config.availableModels.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                .ifEmpty { config.providerType.defaultModels }
            prefs[Keys.AI_AVAILABLE_MODELS] = safeModels.joinToString("\n")
            prefs[Keys.AI_MODEL_NAME] = config.modelName.trim().ifBlank { safeModels.first() }
            prefs[Keys.AI_AUTO_FAILOVER] = config.autoFailover
            prefs[Keys.AI_TEMPERATURE] = config.temperature.coerceIn(0.0, 1.0)
            prefs[Keys.AI_SHOW_REASONING] = config.showReasoningTrace
        }
    }
}
