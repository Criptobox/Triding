package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SecureKeyStore
import com.example.data.remote.BybitApiException
import com.example.data.remote.BybitDemoBalance
import com.example.data.remote.BybitDemoClient
import com.example.data.remote.BybitDemoPosition
import com.example.data.remote.LiveQuote
import com.example.data.remote.MarketDataService
import com.example.domain.AutoOpeningEngine
import com.example.domain.AutoOpeningResult
import com.example.domain.BybitAtmPair
import com.example.domain.BybitDemoEngine
import com.example.domain.LegExitReason
import com.example.domain.OptionDirection
import com.example.domain.OpeningMoveFeatures
import com.example.domain.NewsSentiment
import com.example.domain.NewsSentimentEngine
import com.example.domain.OptionsLearningEngine
import com.example.domain.SymbolNewsSummary
import com.example.domain.OptionsMode
import com.example.domain.OptionsOutcome
import com.example.domain.OptionsPlan
import com.example.domain.OptionsScenario
import com.example.domain.OptionsSimStatsEngine
import com.example.domain.OptionsSimTrade
import com.example.domain.OptionsTradeSource
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.SimulationBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatSignedPct
import com.example.ui.components.formatUsdExact
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.launch

private const val PREFS_NAME = "options_sim"
private const val KEY_TRADES = "trades_v1"
private const val KEY_ACCOUNT = "account"
private const val KEY_INVESTMENT = "investment"
private const val KEY_AUTO_ENABLED = "auto_pilot_enabled"
private const val KEY_PILOT_TARGET = "pilot_target_pct"
private const val KEY_PILOT_STOP = "pilot_stop_pct"
private const val KEY_PENDING_TARGET = "pilot_pending_target_pct"
private const val KEY_PENDING_STOP = "pilot_pending_stop_pct"
private const val KEY_PENDING_FROM = "pilot_pending_from_millis"
private const val KEY_LEARNING_LOG = "learning_decision_log"
private const val KEY_LEARNING_SEEN = "learning_recommendation_seen"
private const val KEY_NO_TRADE_DAY = "pilot_no_trade_day_start"
private const val KEY_BYBIT_ENABLED = "bybit_demo_enabled"
private const val KEY_BYBIT_API_KEY_ENC = "bybit_demo_api_key_enc"
private const val KEY_BYBIT_SECRET_ENC = "bybit_demo_secret_enc"

private fun loadTrades(context: Context): List<OptionsSimTrade> {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_TRADES, "") ?: ""
    if (raw.isBlank()) return emptyList()
    return raw.lines().mapNotNull { line ->
        val parts = line.split("|")
        // Formatos: 7 campos sin modo (direccional), 8 con modo, 9 con piloto
        // automático (1/0), 10 con la bitácora, 11 con las características del
        // movimiento (para aprender), 12 con objetivo/stop usados, 13 con
        // sentimiento de noticias y 14 con el origen (interno/Bybit Demo).
        if (parts.size !in 7..14) return@mapNotNull null
        try {
            OptionsSimTrade(
                timestampMillis = parts[0].toLong(),
                symbol = parts[1],
                direction = OptionDirection.valueOf(parts[2]),
                scenario = OptionsScenario.valueOf(parts[3]),
                investment = parts[4].toDouble(),
                resultPct = parts[5].toDouble(),
                outcome = OptionsOutcome.valueOf(parts[6]),
                mode = if (parts.size >= 8) OptionsMode.valueOf(parts[7])
                else OptionsMode.DIRECTIONAL,
                automatic = parts.size >= 9 && parts[8] == "1",
                note = if (parts.size >= 10) parts[9] else "",
                features = if (parts.size >= 11) parseFeatures(parts[10]) else null,
                targetPct = if (parts.size >= 12) {
                    parts[11].split(";").getOrNull(0)?.toDoubleOrNull()
                        ?: OptionsPlan.OPENING_TARGET_PCT
                } else OptionsPlan.OPENING_TARGET_PCT,
                stopPct = if (parts.size >= 12) {
                    parts[11].split(";").getOrNull(1)?.toDoubleOrNull()
                        ?: OptionsPlan.OPENING_STOP_PCT
                } else OptionsPlan.OPENING_STOP_PCT,
                newsSentiment = if (parts.size >= 13 && parts[12].isNotBlank()) {
                    try {
                        NewsSentiment.valueOf(parts[12])
                    } catch (e: Exception) {
                        null
                    }
                } else null,
                source = if (parts.size >= 14 && parts[13].isNotBlank()) {
                    try {
                        OptionsTradeSource.valueOf(parts[13])
                    } catch (e: Exception) {
                        OptionsTradeSource.INTERNAL
                    }
                } else OptionsTradeSource.INTERNAL
            )
        } catch (e: Exception) {
            null
        }
    }
}

private fun parseFeatures(raw: String): OpeningMoveFeatures? {
    if (raw.isBlank()) return null
    val fields = raw.split(";")
    if (fields.size < 5) return null
    return try {
        OpeningMoveFeatures(
            underlyingChangePct = fields[0].toDouble(),
            maxUpPct = fields[1].toDouble(),
            maxDownPct = fields[2].toDouble(),
            first5RangePct = fields[3].toDouble(),
            pathPctEvery5Min = fields[4].split(",")
                .filter { it.isNotBlank() }.map { it.toDouble() }
        )
    } catch (e: Exception) {
        null
    }
}

private fun encodeFeatures(features: OpeningMoveFeatures?): String {
    if (features == null) return ""
    return listOf(
        features.underlyingChangePct.toString(),
        features.maxUpPct.toString(),
        features.maxDownPct.toString(),
        features.first5RangePct.toString(),
        features.pathPctEvery5Min.joinToString(",")
    ).joinToString(";")
}

private fun fmtParam(value: Double): String =
    if (value == value.toInt().toDouble()) value.toInt().toString()
    else value.toString().replace(".", ",")

private fun saveTrades(context: Context, trades: List<OptionsSimTrade>) {
    val raw = trades.joinToString("\n") { trade ->
        listOf(
            trade.timestampMillis.toString(),
            trade.symbol,
            trade.direction.name,
            trade.scenario.name,
            trade.investment.toString(),
            trade.resultPct.toString(),
            trade.outcome.name,
            trade.mode.name,
            if (trade.automatic) "1" else "0",
            trade.note.replace("|", "/").replace("\n", " "),
            encodeFeatures(trade.features),
            "${trade.targetPct};${trade.stopPct}",
            trade.newsSentiment?.name ?: "",
            trade.source.name
        ).joinToString("|")
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_TRADES, raw)
        .apply()
}

private fun startOfTodayMillis(): Long {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

private val ET_ZONE: TimeZone = TimeZone.getTimeZone("America/New_York")

private fun etNow(): Calendar = Calendar.getInstance(ET_ZONE)

private fun etDayStartMillis(calendar: Calendar): Long {
    val day = calendar.clone() as Calendar
    day.set(Calendar.HOUR_OF_DAY, 0)
    day.set(Calendar.MINUTE, 0)
    day.set(Calendar.SECOND, 0)
    day.set(Calendar.MILLISECOND, 0)
    return day.timeInMillis
}

private fun formatEtTime(timestampMillis: Long): String {
    val format = SimpleDateFormat("HH:mm", Locale.US)
    format.timeZone = ET_ZONE
    return format.format(Date(timestampMillis)) + " ET"
}

private fun autoNote(result: AutoOpeningResult): String {
    fun leg(name: String, exit: com.example.domain.LegExit): String =
        "$name ${exit.reason.label} " +
            String.format(Locale.US, "%+.1f %%", exit.resultPct) +
            " a las ${formatEtTime(exit.exitTimestampMillis)}"
    return "Auto · entrada ${formatEtTime(result.entryTimestampMillis)} a " +
        String.format(Locale.US, "$%.2f", result.entryPrice) + " · " +
        leg("Call", result.callExit) + " · " + leg("Put", result.putExit) +
        " · regla +${fmtParam(result.targetPct)}/−${fmtParam(result.stopPct)}" +
        " · neto " + String.format(Locale.US, "%+.2f %%", result.netPct)
}

@Composable
fun OptionsSimScreen(
    onBack: () -> Unit,
    liveQuotes: Map<String, LiveQuote> = emptyMap()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    // Modo principal a probar: la apertura doble +10/-2 de Yan.
    var mode by remember { mutableStateOf(OptionsMode.OPENING_DOUBLE) }
    var symbol by remember { mutableStateOf("SPY") }
    var direction by remember { mutableStateOf(OptionDirection.CALL) }
    var scenario by remember { mutableStateOf(OptionsScenario.UPTREND) }
    var accountText by remember {
        mutableStateOf(prefs.getString(KEY_ACCOUNT, "1000") ?: "1000")
    }
    var investmentText by remember {
        mutableStateOf(prefs.getString(KEY_INVESTMENT, "100") ?: "100")
    }
    var timeExitPctText by remember { mutableStateOf("0") }
    var trades by remember { mutableStateOf(loadTrades(context)) }
    var confirmClear by remember { mutableStateOf(false) }
    var autoEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_AUTO_ENABLED, false))
    }
    var autoRunning by remember { mutableStateOf(false) }
    var autoMessage by remember { mutableStateOf<String?>(null) }
    // Regla activa del piloto (objetivo/stop por pata). La recomendación del
    // aprendizaje solo entra si Yan la acepta, y desde el día siguiente.
    var pilotTarget by remember {
        mutableStateOf(
            prefs.getFloat(KEY_PILOT_TARGET, OptionsPlan.OPENING_TARGET_PCT.toFloat())
                .toDouble()
        )
    }
    var pilotStop by remember {
        mutableStateOf(
            prefs.getFloat(KEY_PILOT_STOP, OptionsPlan.OPENING_STOP_PCT.toFloat())
                .toDouble()
        )
    }
    var pendingTarget by remember {
        mutableStateOf(
            prefs.getFloat(KEY_PENDING_TARGET, -1f).toDouble()
                .takeIf { it > 0.0 }
        )
    }
    var pendingStop by remember {
        mutableStateOf(
            prefs.getFloat(KEY_PENDING_STOP, -1f).toDouble()
                .takeIf { it > 0.0 }
        )
    }
    var newsBySymbol by remember {
        mutableStateOf<Map<String, SymbolNewsSummary>>(emptyMap())
    }
    var newsLoading by remember { mutableStateOf(false) }
    var newsMessage by remember { mutableStateOf<String?>(null) }
    var learningLog by remember {
        mutableStateOf(
            (prefs.getString(KEY_LEARNING_LOG, "") ?: "")
                .lines().filter { it.isNotBlank() }
        )
    }
    // Bybit Demo: interruptor separado del piloto interno. Las claves se
    // guardan cifradas (SecureKeyStore) y solo viajan a api-demo.bybit.com.
    var bybitEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_BYBIT_ENABLED, false))
    }
    var bybitKeysSaved by remember {
        mutableStateOf(
            !prefs.getString(KEY_BYBIT_API_KEY_ENC, "").isNullOrBlank() &&
                !prefs.getString(KEY_BYBIT_SECRET_ENC, "").isNullOrBlank()
        )
    }
    var bybitApiKeyText by remember { mutableStateOf("") }
    var bybitSecretText by remember { mutableStateOf("") }
    var bybitRunning by remember { mutableStateOf(false) }
    var bybitMessage by remember { mutableStateOf<String?>(null) }
    var bybitBalance by remember { mutableStateOf<BybitDemoBalance?>(null) }
    var bybitPositions by remember {
        mutableStateOf<List<BybitDemoPosition>>(emptyList())
    }
    var bybitContractsInfo by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    val scope = rememberCoroutineScope()
    val marketData = remember { MarketDataService() }

    fun bybitClient(): BybitDemoClient = BybitDemoClient(
        apiKey = SecureKeyStore.decrypt(prefs.getString(KEY_BYBIT_API_KEY_ENC, "") ?: ""),
        apiSecret = SecureKeyStore.decrypt(prefs.getString(KEY_BYBIT_SECRET_ENC, "") ?: "")
    )

    val account = accountText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val investment = investmentText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val isOpening = mode == OptionsMode.OPENING_DOUBLE
    val maxInvestment = if (isOpening) {
        OptionsPlan.openingMaxInvestmentPerSymbol(account)
    } else {
        OptionsPlan.maxInvestment(account)
    }
    val overRisk = if (isOpening) {
        OptionsPlan.openingExceedsRisk(account, investment)
    } else {
        OptionsPlan.exceedsRisk(account, investment)
    }
    val dayStart = startOfTodayMillis()
    val stats = OptionsSimStatsEngine.compute(trades, account, dayStart)
    val openingStats = OptionsSimStatsEngine.computeForMode(
        trades, OptionsMode.OPENING_DOUBLE, account, dayStart
    )
    val directionalStats = OptionsSimStatsEngine.computeForMode(
        trades, OptionsMode.DIRECTIONAL, account, dayStart
    )
    val fiveSummary = OptionsPlan.openingFiveSummary(investment)
    val learning = OptionsLearningEngine.analyze(trades, pilotTarget, pilotStop)

    val now = Calendar.getInstance()
    val minutesOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val inWindow = OptionsPlan.isInWindow(minutesOfDay)

    val modeLimitReached = if (isOpening) {
        stats.openingDailyLimitReached
    } else {
        stats.directionalDailyLimitReached
    }
    val modeLimitReason = if (isOpening) {
        stats.openingDailyLimitReason
    } else {
        stats.directionalDailyLimitReason
    }
    val canRegister = investment > 0.0 && !modeLimitReached &&
        (isOpening || scenario.tradable)

    fun register(outcome: OptionsOutcome, resultPct: Double) {
        if (!canRegister) return
        val trade = OptionsSimTrade(
            timestampMillis = System.currentTimeMillis(),
            symbol = symbol,
            direction = if (isOpening) OptionDirection.BOTH else direction,
            scenario = if (isOpening) OptionsScenario.OPENING_DOUBLE else scenario,
            investment = investment,
            resultPct = resultPct,
            outcome = outcome,
            mode = mode
        )
        trades = trades + trade
        saveTrades(context, trades)
        prefs.edit()
            .putString(KEY_ACCOUNT, accountText)
            .putString(KEY_INVESTMENT, investmentText)
            .apply()
        confirmClear = false
    }

    // Piloto automático: reconstruye la apertura de hoy con velas de 1 minuto y
    // registra en el diario lo que falte. No hace falta tener la app abierta a las
    // 9:35 ET; al abrirla después, el piloto pone las operaciones solo.
    fun promotePendingParamsIfDue() {
        val from = prefs.getLong(KEY_PENDING_FROM, 0L)
        val target = pendingTarget
        val stop = pendingStop
        if (target != null && stop != null && from > 0L &&
            etDayStartMillis(etNow()) >= from
        ) {
            pilotTarget = target
            pilotStop = stop
            pendingTarget = null
            pendingStop = null
            prefs.edit()
                .putFloat(KEY_PILOT_TARGET, target.toFloat())
                .putFloat(KEY_PILOT_STOP, stop.toFloat())
                .remove(KEY_PENDING_TARGET)
                .remove(KEY_PENDING_STOP)
                .remove(KEY_PENDING_FROM)
                .apply()
        }
    }

    fun scheduleParamsForTomorrow(target: Double, stop: Double, decision: String) {
        val tomorrowEt = etDayStartMillis(etNow()) + 24L * 60 * 60 * 1000
        pendingTarget = target
        pendingStop = stop
        val entry = "${formatTradeDate(System.currentTimeMillis())} · $decision"
        learningLog = (learningLog + entry).takeLast(20)
        prefs.edit()
            .putFloat(KEY_PENDING_TARGET, target.toFloat())
            .putFloat(KEY_PENDING_STOP, stop.toFloat())
            .putLong(KEY_PENDING_FROM, tomorrowEt)
            .putString(KEY_LEARNING_LOG, learningLog.joinToString("\n"))
            .apply()
    }

    fun logLearningDecision(decision: String) {
        val entry = "${formatTradeDate(System.currentTimeMillis())} · $decision"
        learningLog = (learningLog + entry).takeLast(20)
        prefs.edit()
            .putString(KEY_LEARNING_LOG, learningLog.joinToString("\n"))
            .apply()
    }

    fun fetchNews() {
        if (newsLoading) return
        newsLoading = true
        newsMessage = "Revisando titulares de las 5 principales…"
        scope.launch {
            val summaries = mutableMapOf<String, SymbolNewsSummary>()
            val problems = mutableListOf<String>()
            for (sym in OptionsPlan.TOP5_SYMBOLS) {
                try {
                    val headlines = marketData.fetchNewsHeadlines(sym)
                    summaries[sym] = NewsSentimentEngine.summarize(sym, headlines)
                } catch (e: Exception) {
                    problems.add("$sym: ${e.message}")
                }
            }
            if (summaries.isNotEmpty()) newsBySymbol = summaries
            newsLoading = false
            newsMessage = when {
                problems.isEmpty() -> null
                summaries.isEmpty() ->
                    "No se pudieron traer titulares (${problems.joinToString("; ")}). " +
                        "Sin titulares no se inventa sentimiento."
                else -> "Titulares parciales: ${problems.joinToString("; ")}"
            }
        }
    }

    fun runAutoPilot() {
        if (autoRunning) return
        promotePendingParamsIfDue()
        val et = etNow()
        val dayOfWeek = et.get(Calendar.DAY_OF_WEEK)
        if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
            autoMessage = "Fin de semana: el mercado está cerrado. " +
                "Próxima entrada automática el lunes 9:35 ET."
            return
        }
        val minutesEt = et.get(Calendar.HOUR_OF_DAY) * 60 + et.get(Calendar.MINUTE)
        if (minutesEt < OptionsPlan.OPENING_ENTRY_MINUTES_ET) {
            autoMessage = "Próxima entrada automática hoy 9:35 ET."
            return
        }
        if (investment <= 0.0) {
            autoMessage = "Pon una inversión por principal mayor que 0 para el piloto."
            return
        }
        val dayStartEt = etDayStartMillis(et)
        val dayEndEt = dayStartEt + 24L * 60 * 60 * 1000
        val missing = AutoOpeningEngine.missingSymbols(trades, dayStartEt, dayEndEt)
        if (missing.isEmpty()) {
            autoMessage = "La apertura de hoy ya está registrada en las 5 principales. " +
                "El piloto no duplica."
            return
        }
        val sessionClosed = minutesEt >= OptionsPlan.OPENING_HARD_CLOSE_MINUTES_ET
        autoRunning = true
        autoMessage = "Piloto revisando la apertura de hoy (${missing.joinToString(", ")})…"
        scope.launch {
            // Radar de noticias: si hay evento macro fuerte (Fed/CPI/empleo),
            // según el plan ese día no se opera; queda constancia y no registra.
            val newsProblems = mutableListOf<String>()
            val summaries = mutableMapOf<String, SymbolNewsSummary>()
            for (sym in OptionsPlan.TOP5_SYMBOLS) {
                try {
                    summaries[sym] = NewsSentimentEngine.summarize(
                        sym, marketData.fetchNewsHeadlines(sym)
                    )
                } catch (e: Exception) {
                    newsProblems.add(sym)
                }
            }
            if (summaries.isNotEmpty()) newsBySymbol = summaries
            val macroEvents = summaries.values
                .filter { it.hasMacroStrong }
                .flatMap { it.strongEvents }
                .distinct()
            if (macroEvents.isNotEmpty()) {
                if (prefs.getLong(KEY_NO_TRADE_DAY, 0L) != dayStartEt) {
                    prefs.edit().putLong(KEY_NO_TRADE_DAY, dayStartEt).apply()
                    logLearningDecision(
                        "Día marcado no operar por evento macro fuerte: " +
                            macroEvents.joinToString(", ")
                    )
                }
                autoRunning = false
                autoMessage = "⛔ Hoy no se opera: evento macro fuerte en los " +
                    "titulares (${macroEvents.joinToString(", ")}). Según el plan, " +
                    "con dato económico fuerte en la apertura el piloto no registra."
                return@launch
            }
            val newTrades = mutableListOf<OptionsSimTrade>()
            val problems = mutableListOf<String>()
            var stillOpen = 0
            for (sym in missing) {
                try {
                    val candles = marketData.fetchTodayMinuteCandles(sym)
                    val session = AutoOpeningEngine.filterSessionPoints(candles, dayStartEt)
                    val entryLimit = dayStartEt +
                        (OptionsPlan.OPENING_ENTRY_MINUTES_ET + 5) * 60_000L
                    if (session.isEmpty() || session.first().timestampMillis > entryLimit) {
                        problems.add("$sym: sin velas de la apertura de hoy " +
                            "(mercado cerrado o dato no disponible)")
                        continue
                    }
                    val result = AutoOpeningEngine.simulate(sym, session, investment, pilotTarget, pilotStop)
                    if (result == null) {
                        problems.add("$sym: sin precio válido de entrada")
                        continue
                    }
                    val bothClosed = result.callExit.reason != LegExitReason.TIME_CLOSE &&
                        result.putExit.reason != LegExitReason.TIME_CLOSE
                    if (!sessionClosed && !bothClosed) {
                        // Aún dentro de la primera hora y queda una pata abierta:
                        // no registrar hasta el cierre de las 10:30 ET.
                        stillOpen++
                        continue
                    }
                    newTrades.add(
                        OptionsSimTrade(
                            timestampMillis = result.entryTimestampMillis,
                            symbol = sym,
                            direction = OptionDirection.BOTH,
                            scenario = OptionsScenario.OPENING_DOUBLE,
                            investment = investment,
                            resultPct = result.netPct,
                            outcome = result.outcome,
                            mode = OptionsMode.OPENING_DOUBLE,
                            automatic = true,
                            note = autoNote(result) + (summaries[sym]?.let { summary ->
                                " · noticias ${summary.sentiment.label.lowercase()}s" +
                                    if (summary.strongEvents.isNotEmpty()) {
                                        " (${summary.strongEvents.joinToString(", ")})"
                                    } else ""
                            } ?: " · noticias sin revisar"),
                            features = result.features,
                            targetPct = result.targetPct,
                            stopPct = result.stopPct,
                            newsSentiment = summaries[sym]?.sentiment
                        )
                    )
                } catch (e: Exception) {
                    problems.add("$sym: no se pudieron traer las velas (${e.message})")
                }
            }
            if (newTrades.isNotEmpty()) {
                trades = trades + newTrades
                saveTrades(context, trades)
                prefs.edit()
                    .putString(KEY_ACCOUNT, accountText)
                    .putString(KEY_INVESTMENT, investmentText)
                    .apply()
            }
            autoRunning = false
            autoMessage = buildString {
                if (newTrades.isNotEmpty()) {
                    append("Piloto registró ${newTrades.size} de hoy: ")
                    append(newTrades.joinToString(", ") {
                        "${it.symbol} " + String.format(Locale.US, "%+.2f %%", it.resultPct)
                    })
                    append(". ")
                }
                if (stillOpen > 0) {
                    append("$stillOpen en curso dentro de la primera hora; " +
                        "se registran al cierre 10:30 ET. ")
                }
                if (problems.isNotEmpty()) {
                    append(problems.joinToString(". "))
                }
                if (newsProblems.isNotEmpty()) {
                    append(" Noticias sin revisar en: " +
                        newsProblems.joinToString(", ") + ".")
                }
                if (isEmpty()) append("Sin cambios.")
            }
        }
    }

    // --- Bybit Demo: órdenes demo del piloto en la cuenta demo de Yan ---
    // Endpoint fijo api-demo.bybit.com en el cliente: imposible dinero real.

    fun testBybitConnection() {
        if (bybitRunning) return
        val client = bybitClient()
        if (!client.hasKeys) {
            bybitMessage = "Guarda primero la API Key y el Secret de Bybit Demo."
            return
        }
        bybitRunning = true
        bybitMessage = "Probando conexión con Bybit Demo…"
        scope.launch {
            try {
                bybitBalance = client.fetchBalance()
                bybitPositions = client.fetchPositions()
                bybitMessage = "Conexión OK con Bybit Demo. " +
                    "Posiciones abiertas: ${bybitPositions.size}."
            } catch (e: Exception) {
                bybitMessage = "Error de conexión: ${e.message}"
            }
            bybitRunning = false
        }
    }

    fun refreshBybitPositions() {
        if (bybitRunning) return
        val client = bybitClient()
        if (!client.hasKeys) {
            bybitMessage = "Guarda primero las claves de Bybit Demo."
            return
        }
        bybitRunning = true
        scope.launch {
            try {
                bybitPositions = client.fetchPositions()
                bybitBalance = client.fetchBalance()
                bybitMessage = "Posiciones demo actualizadas: ${bybitPositions.size} abiertas."
            } catch (e: Exception) {
                bybitMessage = "Error al traer posiciones: ${e.message}"
            }
            bybitRunning = false
        }
    }

    fun checkBybitContracts() {
        if (bybitRunning) return
        val client = bybitClient()
        bybitRunning = true
        bybitMessage = "Revisando contratos de opciones en Bybit Demo…"
        scope.launch {
            val info = mutableMapOf<String, String>()
            for (sym in OptionsPlan.TOP5_SYMBOLS) {
                info[sym] = try {
                    val contracts = client.fetchOptionContracts(sym)
                    if (contracts.isEmpty()) {
                        "sin contratos en Bybit"
                    } else {
                        val price = liveQuotes[sym]?.price ?: 0.0
                        val pair = if (price > 0.0) {
                            BybitDemoEngine.chooseAtmPair(
                                contracts, sym, price, System.currentTimeMillis()
                            )
                        } else null
                        when {
                            pair != null ->
                                "${contracts.size} contratos · ATM ${pair.call.symbol} / " +
                                    pair.put.symbol
                            price <= 0.0 ->
                                "${contracts.size} contratos · falta precio real del " +
                                    "subyacente para elegir el ATM"
                            else -> "${contracts.size} contratos · sin par call+put " +
                                "at-the-money disponible"
                        }
                    }
                } catch (e: Exception) {
                    "error: ${e.message}"
                }
            }
            bybitContractsInfo = info
            bybitRunning = false
            bybitMessage = "Contratos revisados en Bybit Demo."
        }
    }

    fun runBybitDemoOrders(manual: Boolean) {
        if (bybitRunning) return
        val client = bybitClient()
        if (!client.hasKeys) {
            bybitMessage = "Guarda primero las claves de Bybit Demo."
            return
        }
        if (investment <= 0.0) {
            bybitMessage = "Pon una inversión por principal mayor que 0."
            return
        }
        val et = etNow()
        val dayOfWeek = et.get(Calendar.DAY_OF_WEEK)
        val minutesEt = et.get(Calendar.HOUR_OF_DAY) * 60 + et.get(Calendar.MINUTE)
        if (!manual) {
            if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) return
            if (minutesEt < OptionsPlan.OPENING_ENTRY_MINUTES_ET ||
                minutesEt >= OptionsPlan.OPENING_HARD_CLOSE_MINUTES_ET
            ) return
        }
        val dayStartEt = etDayStartMillis(et)
        val dayEndEt = dayStartEt + 24L * 60 * 60 * 1000
        val legInvestment = OptionsPlan.openingLegInvestment(investment)
        bybitRunning = true
        bybitMessage = "Poniendo órdenes en Bybit Demo (call + put por principal)…"
        scope.launch {
            // Mismo freno que el piloto interno: evento macro fuerte = no operar.
            val summaries = mutableMapOf<String, SymbolNewsSummary>()
            for (sym in OptionsPlan.TOP5_SYMBOLS) {
                try {
                    summaries[sym] = NewsSentimentEngine.summarize(
                        sym, marketData.fetchNewsHeadlines(sym)
                    )
                } catch (e: Exception) {
                    // Sin titulares no se inventa sentimiento; se sigue y se anota.
                }
            }
            if (summaries.isNotEmpty()) newsBySymbol = summaries
            val macroEvents = summaries.values
                .filter { it.hasMacroStrong }
                .flatMap { it.strongEvents }
                .distinct()
            if (macroEvents.isNotEmpty()) {
                bybitRunning = false
                bybitMessage = "⛔ Hoy no se opera en Bybit Demo: evento macro " +
                    "fuerte (${macroEvents.joinToString(", ")})."
                return@launch
            }

            val openPositions = try {
                client.fetchPositions()
            } catch (e: Exception) {
                bybitRunning = false
                bybitMessage = "No se pudieron revisar las posiciones demo " +
                    "antes de ordenar: ${e.message}. No se puso ninguna orden."
                return@launch
            }
            bybitPositions = openPositions

            val doneToday = trades
                .filter {
                    it.source == OptionsTradeSource.BYBIT_DEMO &&
                        it.timestampMillis in dayStartEt until dayEndEt
                }
                .map { it.symbol }
                .toSet()
            val newTrades = mutableListOf<OptionsSimTrade>()
            val problems = mutableListOf<String>()
            val placed = mutableListOf<String>()
            for (sym in OptionsPlan.TOP5_SYMBOLS) {
                if (sym in doneToday) {
                    problems.add("$sym: ya tiene órdenes demo de hoy, no se duplica")
                    continue
                }
                if (openPositions.any { it.symbol.startsWith("$sym-") }) {
                    problems.add("$sym: ya hay posición demo abierta, no se duplica")
                    continue
                }
                try {
                    val contracts = client.fetchOptionContracts(sym)
                    if (contracts.isEmpty()) {
                        problems.add("$sym: sin contratos de opciones en Bybit")
                        continue
                    }
                    val underlying = liveQuotes[sym]?.price ?: 0.0
                    if (underlying <= 0.0) {
                        problems.add(
                            "$sym: falta precio real del subyacente para elegir el ATM"
                        )
                        continue
                    }
                    val pair: BybitAtmPair? = BybitDemoEngine.chooseAtmPair(
                        contracts, sym, underlying, System.currentTimeMillis()
                    )
                    if (pair == null) {
                        problems.add("$sym: sin par call+put at-the-money disponible")
                        continue
                    }
                    val legNotes = mutableListOf<String>()
                    var investedDemo = 0.0
                    for (contract in listOf(pair.call, pair.put)) {
                        val legName = if (contract.isCall) "Call" else "Put"
                        try {
                            val quote = client.fetchOptionQuote(contract.symbol)
                            val premium = quote.premiumEstimate
                            if (premium <= 0.0) {
                                problems.add(
                                    "$sym $legName: sin prima cotizada para " +
                                        contract.symbol
                                )
                                continue
                            }
                            val qty = BybitDemoEngine.qtyForInvestment(
                                legInvestment, premium,
                                contract.minOrderQty, contract.qtyStep
                            )
                            if (qty == null) {
                                problems.add(
                                    "$sym $legName: la inversión por pata " +
                                        "(${formatUsdExact(legInvestment)}) no alcanza " +
                                        "para el lote mínimo ${contract.minOrderQty} " +
                                        "a prima ${formatUsdExact(premium)}; no se ordena"
                                )
                                continue
                            }
                            val qtyText = BybitDemoEngine.formatDecimal(
                                qty, contract.qtyStep
                            )
                            val tpText = BybitDemoEngine.formatDecimal(
                                BybitDemoEngine.takeProfitPrice(premium, pilotTarget),
                                contract.tickSize
                            )
                            val slText = BybitDemoEngine.formatDecimal(
                                BybitDemoEngine.stopLossPrice(premium, pilotStop),
                                contract.tickSize
                            )
                            val linkId = BybitDemoEngine.orderLinkId(
                                dayStartEt, sym, contract.isCall
                            )
                            var tpSlNote = "TP $tpText / SL $slText"
                            val order = try {
                                client.placeBuyOrder(
                                    contract.symbol, qtyText, linkId, tpText, slText
                                )
                            } catch (e: BybitApiException) {
                                // Si Bybit rechaza el TP/SL, se pone la orden sin
                                // ellos y queda el error exacto en la bitácora;
                                // la posición se puede cerrar a mano en el panel.
                                tpSlNote = "sin TP/SL (Bybit lo rechazó: ${e.message})"
                                client.placeBuyOrder(
                                    contract.symbol, qtyText, "$linkId-r"
                                )
                            }
                            investedDemo += premium * qty
                            legNotes.add(
                                "$legName ${contract.symbol} qty $qtyText a prima " +
                                    "≈${formatUsdExact(premium)} · $tpSlNote · " +
                                    "orderId ${order.orderId}"
                            )
                        } catch (e: Exception) {
                            problems.add("$sym $legName: ${e.message}")
                        }
                    }
                    if (legNotes.isNotEmpty()) {
                        placed.add(sym)
                        newTrades.add(
                            OptionsSimTrade(
                                timestampMillis = System.currentTimeMillis(),
                                symbol = sym,
                                direction = OptionDirection.BOTH,
                                scenario = OptionsScenario.OPENING_DOUBLE,
                                investment = investedDemo,
                                resultPct = 0.0,
                                outcome = OptionsOutcome.BYBIT_DEMO_ORDER,
                                mode = OptionsMode.OPENING_DOUBLE,
                                automatic = false,
                                note = "Bybit Demo · " + legNotes.joinToString(" · ") +
                                    " · regla +${fmtParam(pilotTarget)}" +
                                    "/−${fmtParam(pilotStop)} por pata",
                                targetPct = pilotTarget,
                                stopPct = pilotStop,
                                newsSentiment = summaries[sym]?.sentiment,
                                source = OptionsTradeSource.BYBIT_DEMO
                            )
                        )
                    }
                } catch (e: Exception) {
                    problems.add("$sym: ${e.message}")
                }
            }
            if (newTrades.isNotEmpty()) {
                trades = trades + newTrades
                saveTrades(context, trades)
            }
            try {
                bybitPositions = client.fetchPositions()
                bybitBalance = client.fetchBalance()
            } catch (e: Exception) {
                problems.add("Posiciones sin actualizar: ${e.message}")
            }
            bybitRunning = false
            bybitMessage = buildString {
                if (placed.isNotEmpty()) {
                    append(
                        "Órdenes demo puestas en: ${placed.joinToString(", ")}. " +
                            "Quedan en el diario como Bybit Demo. "
                    )
                }
                if (problems.isNotEmpty()) append(problems.joinToString(". "))
                if (isEmpty()) append("Sin cambios.")
            }
        }
    }

    fun closeBybitPosition(position: BybitDemoPosition) {
        if (bybitRunning) return
        val client = bybitClient()
        if (!client.hasKeys) {
            bybitMessage = "Guarda primero las claves de Bybit Demo."
            return
        }
        bybitRunning = true
        bybitMessage = "Cerrando posición demo ${position.symbol}…"
        scope.launch {
            try {
                val qtyText = BybitDemoEngine.formatDecimal(position.size, 0.000001)
                val order = client.closePosition(
                    position.symbol,
                    qtyText,
                    "ti-close-${System.currentTimeMillis() / 1000}".take(36)
                )
                bybitPositions = client.fetchPositions()
                bybitBalance = client.fetchBalance()
                bybitMessage = "Posición ${position.symbol} cerrada en demo " +
                    "(orderId ${order.orderId})."
            } catch (e: Exception) {
                bybitMessage = "Error al cerrar ${position.symbol}: ${e.message}"
            }
            bybitRunning = false
        }
    }

    LaunchedEffect(autoEnabled) {
        if (autoEnabled) runAutoPilot()
    }

    LaunchedEffect(bybitEnabled) {
        if (bybitEnabled) runBybitDemoOrders(manual = false)
    }

    LaunchedEffect(Unit) {
        fetchNews()
    }

    // Registra cada recomendación nueva del aprendizaje (una vez por firma),
    // para que quede constancia de qué se recomendó y qué decidió Yan.
    LaunchedEffect(learning.recommendedTargetPct, learning.analyzedTrades) {
        val target = learning.recommendedTargetPct
        val stop = learning.recommendedStopPct
        if (target != null && stop != null) {
            val signature = "$target/$stop/${learning.analyzedTrades / 5}"
            if (prefs.getString(KEY_LEARNING_SEEN, "") != signature) {
                prefs.edit().putString(KEY_LEARNING_SEEN, signature).apply()
                logLearningDecision(
                    "Recomendación: pasar a +${fmtParam(target)}/−${fmtParam(stop)} " +
                        "(${learning.analyzedTrades} operaciones analizadas)"
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("options_sim_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SubScreenHeader(
                title = "Opciones corto tiempo",
                subtitle = if (isOpening) {
                    "Apertura doble +10 % / −2 % en las 5 principales"
                } else {
                    "Direccional +30 % / −10 % sobre la inversión"
                },
                onBack = onBack,
                leadingLogo = {
                    SectionLogoBadge(
                        icon = Icons.Default.ShowChart,
                        accent = AmberPrimary,
                        size = 38.dp
                    )
                },
                trailing = { SimulationBadge() }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptionsMode.entries.forEach { option ->
                    SelectorChip(
                        label = option.label,
                        selected = mode == option,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            mode = option
                            if (option == OptionsMode.DIRECTIONAL &&
                                symbol !in OptionsPlan.ALLOWED_SYMBOLS
                            ) {
                                symbol = "SPY"
                            }
                        }
                    )
                }
            }
        }

        if (isOpening) {
            item {
                ObsidianCard(modifier = Modifier.fillMaxWidth(), glowColor = EmeraldBull) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Piloto automático",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pone las operaciones solo al abrir el mercado: " +
                                    "9:35 ET, call + put en las 5 principales, y las " +
                                    "registra en el diario sin que tengas que estar pendiente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = autoEnabled,
                            onCheckedChange = { enabled ->
                                autoEnabled = enabled
                                prefs.edit().putBoolean(KEY_AUTO_ENABLED, enabled).apply()
                                if (!enabled) {
                                    autoMessage = "Piloto apagado. El registro manual sigue igual."
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = AmberPrimary),
                            modifier = Modifier.testTag("options_auto_pilot_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Cómo funciona: no hace falta tener la app abierta a la " +
                            "apertura. Al abrirla en día laborable después de las 9:35 ET, " +
                            "el piloto reconstruye la primera hora con las velas de " +
                            "1 minuto de cada principal y registra lo que falte, sin " +
                            "duplicar si ya está registrado ese día. Si aún no son las " +
                            "9:35 ET, la próxima entrada automática es hoy 9:35 ET " +
                            "(el lunes si es fin de semana).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "⚠️ Simulación con prima estimada por modelo (delta 0,50, " +
                            "prima semanal at-the-money ≈1,2 % del subyacente, theta " +
                            "≈1,5 %/hora y spread ≈1 % al entrar). No son precios reales " +
                            "de opciones ni órdenes reales: el subyacente sí es real, la " +
                            "prima es una estimación para probar la regla +10/−2.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { runAutoPilot() },
                        enabled = !autoRunning,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("options_auto_pilot_run")
                    ) {
                        Text(
                            if (autoRunning) "Piloto revisando…" else "Ejecutar ahora",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (autoMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = autoMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val autoToday = trades.filter {
                        it.automatic &&
                            it.timestampMillis >= etDayStartMillis(etNow())
                    }
                    if (autoToday.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Bitácora del piloto (hoy)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        autoToday.forEach { trade ->
                            Text(
                                text = "• ${trade.symbol}: ${trade.note}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }


        if (isOpening) {
            item {
                ObsidianCard(modifier = Modifier.fillMaxWidth(), glowColor = EmeraldBull) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Órdenes en Bybit Demo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "El piloto pone las órdenes call + put en tu " +
                                    "cuenta Demo de Bybit (dinero simulado, primas " +
                                    "reales de los contratos). Interruptor separado " +
                                    "del simulador interno.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = bybitEnabled,
                            onCheckedChange = { enabled ->
                                bybitEnabled = enabled
                                prefs.edit().putBoolean(KEY_BYBIT_ENABLED, enabled).apply()
                                bybitMessage = if (enabled) {
                                    "Bybit Demo encendido: en la ventana de apertura " +
                                        "(9:35–10:30 ET) pone las órdenes demo solo, " +
                                        "sin duplicar el mismo día."
                                } else {
                                    "Bybit Demo apagado. El simulador interno sigue igual."
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldBull),
                            modifier = Modifier.testTag("options_bybit_demo_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🔒 Solo Demo: la app se conecta fijo a " +
                            "api-demo.bybit.com; es imposible apuntar a dinero real " +
                            "desde aquí. Crea la clave dentro del modo Demo Trading " +
                            "de tu cuenta Bybit, sin permiso de retiros. Las claves " +
                            "se guardan cifradas en tu teléfono y solo viajan a " +
                            "api-demo.bybit.com.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (bybitKeysSaved) {
                        Text(
                            text = "Claves de Bybit Demo guardadas (cifradas). " +
                                "Escribe unas nuevas solo si quieres reemplazarlas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldBull
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = bybitApiKeyText,
                        onValueChange = { bybitApiKeyText = it },
                        label = { Text("API Key (Bybit Demo)", maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface,
                            focusedBorderColor = EmeraldBull,
                            unfocusedBorderColor = ObsidianBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("options_bybit_api_key")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bybitSecretText,
                        onValueChange = { bybitSecretText = it },
                        label = { Text("API Secret (Bybit Demo)", maxLines = 1) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface,
                            focusedBorderColor = EmeraldBull,
                            unfocusedBorderColor = ObsidianBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("options_bybit_secret")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (bybitApiKeyText.isBlank() ||
                                    bybitSecretText.isBlank()
                                ) {
                                    bybitMessage = "Escribe la API Key y el Secret " +
                                        "de Bybit Demo para guardarlos."
                                } else {
                                    prefs.edit()
                                        .putString(
                                            KEY_BYBIT_API_KEY_ENC,
                                            SecureKeyStore.encrypt(bybitApiKeyText)
                                        )
                                        .putString(
                                            KEY_BYBIT_SECRET_ENC,
                                            SecureKeyStore.encrypt(bybitSecretText)
                                        )
                                        .apply()
                                    bybitKeysSaved = true
                                    bybitApiKeyText = ""
                                    bybitSecretText = ""
                                    bybitMessage = "Claves guardadas cifradas. " +
                                        "Prueba la conexión."
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldBull,
                                contentColor = Color(0xFF06281A)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("options_bybit_save_keys")
                        ) {
                            Text("Guardar claves", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                prefs.edit()
                                    .remove(KEY_BYBIT_API_KEY_ENC)
                                    .remove(KEY_BYBIT_SECRET_ENC)
                                    .apply()
                                bybitKeysSaved = false
                                bybitBalance = null
                                bybitPositions = emptyList()
                                bybitMessage = "Claves de Bybit Demo borradas del teléfono."
                            },
                            enabled = bybitKeysSaved,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("options_bybit_delete_keys")
                        ) {
                            Text("Borrar claves")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { testBybitConnection() },
                            enabled = !bybitRunning && bybitKeysSaved,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("options_bybit_test_connection")
                        ) {
                            Text("Probar conexión", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { checkBybitContracts() },
                            enabled = !bybitRunning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("options_bybit_check_contracts")
                        ) {
                            Text("Revisar contratos", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (bybitBalance != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        StatRow(
                            "Balance demo (equity)",
                            formatUsdExact(bybitBalance?.totalEquityUsdt ?: 0.0) + " USDT",
                            valueColor = EmeraldBull
                        )
                        StatRow(
                            "Saldo USDT demo",
                            formatUsdExact(bybitBalance?.usdtWalletBalance ?: 0.0) + " USDT"
                        )
                    }
                    if (bybitContractsInfo.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Contratos en Bybit por principal",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OptionsPlan.TOP5_SYMBOLS.forEach { sym ->
                            Text(
                                text = "• $sym: ${bybitContractsInfo[sym] ?: "sin revisar"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { runBybitDemoOrders(manual = true) },
                        enabled = !bybitRunning && bybitKeysSaved,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldBull,
                            contentColor = Color(0xFF06281A)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("options_bybit_place_orders")
                    ) {
                        Text(
                            if (bybitRunning) "Bybit Demo trabajando…"
                            else "Poner órdenes demo ahora (call + put)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Posiciones demo abiertas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = { refreshBybitPositions() },
                            enabled = !bybitRunning && bybitKeysSaved,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("options_bybit_refresh_positions")
                        ) {
                            Text("Actualizar")
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    if (bybitPositions.isEmpty()) {
                        Text(
                            text = "Sin posiciones demo abiertas (o aún sin revisar).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        bybitPositions.forEach { position ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = position.symbol,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${position.side} · qty ${position.size} · " +
                                            "entrada ${formatUsdExact(position.avgPrice)} · " +
                                            "mark ${formatUsdExact(position.markPrice)} · " +
                                            "PnL ${formatUsdExact(position.unrealisedPnl)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (position.unrealisedPnl >= 0) {
                                            EmeraldBull
                                        } else CoralBear
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { closeBybitPosition(position) },
                                    enabled = !bybitRunning,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Cerrar")
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                    if (bybitMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = bybitMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isOpening) {
            item {
                ObsidianCard(modifier = Modifier.fillMaxWidth(), glowColor = AmberPrimary) {
                    Text(
                        text = "Aprendizaje del piloto",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "El piloto aprende de cada apertura: guarda el movimiento " +
                            "de la primera hora y re-simula el historial con otras " +
                            "reglas. Con freno anti-sobreajuste: no recomienda cambios " +
                            "con menos de ${OptionsLearningEngine.MIN_TRADES_FOR_RECOMMENDATION} " +
                            "operaciones ni por mejoras pequeñas, y nada se aplica " +
                            "sin que lo aceptes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StatRow(
                        "Operaciones analizadas",
                        "${learning.analyzedTrades} automáticas" +
                            if (learning.missingForRecommendation > 0) {
                                " · faltan ${learning.missingForRecommendation} para " +
                                    "la primera recomendación"
                            } else ""
                    )
                    StatRow(
                        "Regla activa del piloto",
                        "+${fmtParam(pilotTarget)}/−${fmtParam(pilotStop)} por pata" +
                            if (pendingTarget != null && pendingStop != null) {
                                " · mañana pasa a +${fmtParam(pendingTarget ?: 0.0)}" +
                                    "/−${fmtParam(pendingStop ?: 0.0)}"
                            } else ""
                    )
                    if (learning.bestSymbol != null && learning.worstSymbol != null) {
                        StatRow(
                            "Mejor principal",
                            "${learning.bestSymbol.symbol} · " +
                                "${learning.bestSymbol.trades} ops · " +
                                "${learning.bestSymbol.strongMoves} fuertes · neto " +
                                formatUsdExact(learning.bestSymbol.netMoney),
                            valueColor = EmeraldBull
                        )
                        StatRow(
                            "Peor principal",
                            "${learning.worstSymbol.symbol} · " +
                                "${learning.worstSymbol.trades} ops · " +
                                "${learning.worstSymbol.strongMoves} fuertes · neto " +
                                formatUsdExact(learning.worstSymbol.netMoney),
                            valueColor = CoralBear
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = learning.patternText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (learning.sentimentText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = learning.sentimentText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (learning.analyzedTrades > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Variantes probadas sobre el historial " +
                                "(expectancy % por operación)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        learning.variants.forEach { variant ->
                            StatRow(
                                variant.label +
                                    if (variant.isCurrent) " · regla actual" else "",
                                String.format(
                                    Locale.US, "%+.2f %%", variant.expectancyPct
                                ),
                                valueColor = if (variant.expectancyPct >= 0) {
                                    EmeraldBull
                                } else CoralBear
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = learning.recommendationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (learning.symbolSuggestion != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "⚠️ ${learning.symbolSuggestion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberPrimary
                        )
                    }
                    val recTarget = learning.recommendedTargetPct
                    val recStop = learning.recommendedStopPct
                    if (recTarget != null && recStop != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    scheduleParamsForTomorrow(
                                        recTarget, recStop,
                                        "Yan aceptó: pasar a +${fmtParam(recTarget)}" +
                                            "/−${fmtParam(recStop)} desde mañana"
                                    )
                                    autoMessage = "Recomendación aceptada: el piloto " +
                                        "usará +${fmtParam(recTarget)}/−${fmtParam(recStop)} " +
                                        "desde mañana."
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBull,
                                    contentColor = Color(0xFF06281A)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("options_learning_apply")
                            ) {
                                Text("Aplicar recomendación", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    logLearningDecision(
                                        "Yan decidió mantener " +
                                            "+${fmtParam(pilotTarget)}/−${fmtParam(pilotStop)}"
                                    )
                                    autoMessage = "Se mantiene la regla " +
                                        "+${fmtParam(pilotTarget)}/−${fmtParam(pilotStop)}."
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("options_learning_keep")
                            ) {
                                Text(
                                    "Mantener +${fmtParam(pilotTarget)}" +
                                        "/−${fmtParam(pilotStop)}"
                                )
                            }
                        }
                    }
                    if (pilotTarget != OptionsPlan.OPENING_TARGET_PCT ||
                        pilotStop != OptionsPlan.OPENING_STOP_PCT ||
                        pendingTarget != null
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                scheduleParamsForTomorrow(
                                    OptionsPlan.OPENING_TARGET_PCT,
                                    OptionsPlan.OPENING_STOP_PCT,
                                    "Yan volvió a la regla original +10/−2 desde mañana"
                                )
                                autoMessage = "El piloto vuelve a +10/−2 desde mañana."
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("options_learning_reset")
                        ) {
                            Text("Volver a +10/−2")
                        }
                    }
                    if (learningLog.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Registro de aprendizaje",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        learningLog.takeLast(5).asReversed().forEach { entry ->
                            Text(
                                text = "• $entry",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }


        if (isOpening) {
            item {
                ObsidianCard(modifier = Modifier.fillMaxWidth(), glowColor = EmeraldBull) {
                    Text(
                        text = "Noticias que mueven",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Titulares recientes de cada principal (Yahoo Finance) y " +
                            "sentimiento estimado por palabras clave: alcista, bajista " +
                            "o neutral. Es una estimación simple para estar al tanto, " +
                            "no análisis profesional. Si hay evento macro fuerte " +
                            "(Fed, CPI, empleo), según el plan ese día no se opera y " +
                            "el piloto lo marca sin registrar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OptionsPlan.TOP5_SYMBOLS.forEach { sym ->
                        val summary = newsBySymbol[sym]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sym,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            if (summary != null) {
                                StatusPill(
                                    text = summary.sentiment.label +
                                        " · ${summary.bullishCount}↑ " +
                                        "${summary.bearishCount}↓ " +
                                        "${summary.neutralCount}—",
                                    color = when (summary.sentiment) {
                                        NewsSentiment.BULLISH -> EmeraldBull
                                        NewsSentiment.BEARISH -> CoralBear
                                        NewsSentiment.NEUTRAL -> AmberPrimary
                                    },
                                    containerColor = when (summary.sentiment) {
                                        NewsSentiment.BULLISH -> EmeraldContainer
                                        NewsSentiment.BEARISH -> AmberContainer
                                        NewsSentiment.NEUTRAL -> AmberContainer
                                    }
                                )
                            } else {
                                Text(
                                    text = if (newsLoading) "revisando…" else "sin datos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (summary != null) {
                            if (summary.strongEvents.isNotEmpty()) {
                                Text(
                                    text = if (summary.hasMacroStrong) {
                                        "⛔ Evento macro fuerte: " +
                                            summary.strongEvents.joinToString(", ") +
                                            " — hoy no operar según el plan."
                                    } else {
                                        "⚠️ Evento fuerte: " +
                                            summary.strongEvents.joinToString(", ")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (summary.hasMacroStrong) {
                                        CoralBear
                                    } else AmberPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            summary.headlines.forEach { headline ->
                                val cls = NewsSentimentEngine
                                    .classifyHeadline(headline.title)
                                Text(
                                    text = when (cls.sentiment) {
                                        NewsSentiment.BULLISH -> "↑ "
                                        NewsSentiment.BEARISH -> "↓ "
                                        NewsSentiment.NEUTRAL -> "— "
                                    } + headline.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = { fetchNews() },
                        enabled = !newsLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("options_news_refresh")
                    ) {
                        Text(
                            if (newsLoading) "Revisando titulares…"
                            else "Actualizar noticias",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (newsMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = newsMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth(), glowColor = AmberPrimary) {
                Text(
                    text = "Regla del plan",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (isOpening) {
                    Text(
                        text = "En la apertura se entra en las 5 principales a la vez " +
                            "(SPY, QQQ, AAPL, MSFT, NVDA), call + put simultáneos en cada una, " +
                            "mitad de la inversión en cada pata. Se cierra la pata ganadora " +
                            "al +10 % y la perdedora al −2 %: si hay movimiento fuerte el neto " +
                            "es +4 % de lo invertido en ese principal; si hay latigazo sin " +
                            "dirección, ambas patas −2 % y el neto es −2 %.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = "Entrar 9:35 ET",
                            color = AmberPrimary,
                            containerColor = AmberContainer
                        )
                        StatusPill(
                            text = "Todo cerrado en la 1.ª hora",
                            color = AmberPrimary,
                            containerColor = AmberContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No entrar a las 9:30 (spread de apertura). Strike at-the-money, " +
                            "vencimiento semanal. No operar si hay dato económico fuerte en " +
                            "la apertura. Ojo: las 5 suelen moverse juntas en la apertura " +
                            "(correlación), así que entrar en las 5 no diversifica tanto " +
                            "como parece: si el mercado da latigazo, pierden las 5 a la vez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Solo SPY y QQQ. Objetivo +30 % y stop −10 % sobre la inversión puesta " +
                            "(ratio 3 a 1, empate acertando 1 de cada 4). Riesgo máximo 1 % de la cuenta " +
                            "por operación, máximo ${OptionsPlan.MAX_TRADES_PER_DAY} operaciones al día y " +
                            "parar tras ${OptionsPlan.MAX_CONSECUTIVE_LOSSES} pérdidas seguidas o " +
                            "−${OptionsPlan.DAILY_LOSS_LIMIT_PCT.toInt()} % del día.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = if (inWindow) "En ventana de operación" else "Fuera de ventana",
                            color = if (inWindow) EmeraldBull else AmberPrimary,
                            containerColor = if (inWindow) EmeraldContainer else AmberContainer
                        )
                        StatusPill(
                            text = "10:00–11:30 · 14:30–15:45",
                            color = AmberPrimary,
                            containerColor = AmberContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Hora de La Habana. Todo cerrado antes de las 16:00. Salida por tiempo a " +
                            "los ${OptionsPlan.TIME_EXIT_MINUTES} min sin movimiento a favor. Delta " +
                            "0.40–0.55, vencimiento 3–7 días, prima $1–$3, spread estrecho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Operación simulada",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (isOpening) {
                    Text(
                        text = "Principal a registrar (se entra en las 5 a la vez, " +
                            "call + put en cada una)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OptionsPlan.TOP5_SYMBOLS.chunked(3).forEach { rowSymbols ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSymbols.forEach { option ->
                                SelectorChip(
                                    label = option,
                                    selected = symbol == option,
                                    modifier = Modifier.weight(1f),
                                    onClick = { symbol = option }
                                )
                            }
                            repeat(3 - rowSymbols.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = OptionsScenario.OPENING_DOUBLE.action,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldBull
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OptionsPlan.ALLOWED_SYMBOLS.forEach { option ->
                            SelectorChip(
                                label = option,
                                selected = symbol == option,
                                modifier = Modifier.weight(1f),
                                onClick = { symbol = option }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(OptionDirection.CALL, OptionDirection.PUT).forEach { option ->
                            SelectorChip(
                                label = option.label,
                                selected = direction == option,
                                modifier = Modifier.weight(1f),
                                onClick = { direction = option }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Escenario",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OptionsScenario.entries
                        .filter { it != OptionsScenario.OPENING_DOUBLE }
                        .chunked(2)
                        .forEach { rowScenarios ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowScenarios.forEach { option ->
                                    SelectorChip(
                                        label = option.label,
                                        selected = scenario == option,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            scenario = option
                                            option.suggestedDirection?.let { direction = it }
                                        }
                                    )
                                }
                                if (rowScenarios.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                    if (scenario.tradable) {
                        Text(
                            text = scenario.action,
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldBull
                        )
                    } else {
                        Text(
                            text = "⛔ ${scenario.action} El registro queda bloqueado en este escenario.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralBear,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoneyField(
                        label = "Cuenta ($)",
                        value = accountText,
                        onValueChange = { accountText = it },
                        modifier = Modifier.weight(1f)
                    )
                    MoneyField(
                        label = if (isOpening) "Inversión por principal ($)" else "Inversión ($)",
                        value = investmentText,
                        onValueChange = { investmentText = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                if (isOpening) {
                    StatRow(
                        "Reparto por principal",
                        "Call ${formatUsdExact(fiveSummary.legInvestment)} · " +
                            "Put ${formatUsdExact(fiveSummary.legInvestment)}"
                    )
                    StatRow(
                        "Movimiento fuerte (una +10 %, otra −2 %)",
                        "+${formatUsdExact(OptionsPlan.openingStrongMoveMoney(investment))} " +
                            "(+${OptionsPlan.openingStrongMovePct(pilotTarget, pilotStop).toInt()} % del principal)",
                        valueColor = EmeraldBull
                    )
                    StatRow(
                        "Latigazo (ambas −2 %)",
                        "−${formatUsdExact(OptionsPlan.openingWhipsawMoney(investment))} " +
                            "(−2 % del principal)",
                        valueColor = CoralBear
                    )
                    StatRow(
                        "Inversión máx. por principal (riesgo 1 %)",
                        formatUsdExact(maxInvestment),
                        valueColor = AmberPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Si se hace en las 5 a la vez: inversión total " +
                            "${formatUsdExact(fiveSummary.totalInvestment)}. Si las 5 dan " +
                            "movimiento fuerte: +${formatUsdExact(fiveSummary.allStrongMoveMoney)}. " +
                            "Si las 5 dan latigazo: ${formatUsdExact(fiveSummary.allWhipsawMoney)}. " +
                            "Las 5 suelen moverse juntas en la apertura (correlación), así que " +
                            "no diversifica tanto como parece.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Objetivo +30 %",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "+${formatUsdExact(OptionsPlan.targetMoney(investment))}",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldBull,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = "Stop −10 %",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "−${formatUsdExact(OptionsPlan.stopMoney(investment))}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoralBear,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = "Inversión máx. (riesgo 1 %)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatUsdExact(maxInvestment),
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (overRisk) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isOpening) {
                            "⚠️ La inversión por principal supera el máximo por riesgo " +
                                "(${formatUsdExact(maxInvestment)}). Si las 5 dan latigazo, " +
                                "la pérdida pasaría del 1 % de la cuenta."
                        } else {
                            "⚠️ La inversión puesta supera el máximo por riesgo " +
                                "(${formatUsdExact(maxInvestment)}). Con esa inversión el stop " +
                                "arriesga más del 1 % de la cuenta."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralBear,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (modeLimitReached) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "⛔ $modeLimitReason No registrar más en este modo hoy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralBear,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Registrar resultado",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (isOpening) {
                                register(
                                    OptionsOutcome.STRONG_MOVE,
                                    OptionsPlan.openingStrongMovePct(pilotTarget, pilotStop)
                                )
                            } else {
                                register(OptionsOutcome.TARGET, OptionsPlan.TARGET_PCT)
                            }
                        },
                        enabled = canRegister,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldBull,
                            contentColor = Color(0xFF06281A)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("options_register_win")
                    ) {
                        Text(
                            if (isOpening) "Movimiento fuerte" else "Ganó +30 %",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            if (isOpening) {
                                register(
                                    OptionsOutcome.WHIPSAW,
                                    OptionsPlan.openingWhipsawPct(pilotStop)
                                )
                            } else {
                                register(OptionsOutcome.STOP, -OptionsPlan.STOP_PCT)
                            }
                        },
                        enabled = canRegister,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralBear,
                            contentColor = Color(0xFF2B0A10)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("options_register_loss")
                    ) {
                        Text(
                            if (isOpening) "Latigazo −${fmtParam(pilotStop)} %" else "Perdió −10 %",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MoneyField(
                        label = if (isOpening) "Sin movimiento / theta (%)" else "Salida por tiempo (%)",
                        value = timeExitPctText,
                        onValueChange = { timeExitPctText = it },
                        modifier = Modifier.weight(1f),
                        allowNegative = true
                    )
                    OutlinedButton(
                        onClick = {
                            val pct = (timeExitPctText.replace(",", ".").toDoubleOrNull() ?: 0.0)
                                .coerceIn(-100.0, 500.0)
                            register(
                                if (isOpening) OptionsOutcome.THETA_EXIT
                                else OptionsOutcome.TIME_EXIT,
                                pct
                            )
                        },
                        enabled = canRegister,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("options_register_time_exit")
                    ) {
                        Text("Registrar salida")
                    }
                }
                if (!isOpening && !scenario.tradable) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Escenario de no operar: cambia el escenario para registrar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralBear
                    )
                }
            }
        }

        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Estadísticas del diario",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (stats.totalTrades == 0 &&
                    trades.none { it.source == OptionsTradeSource.BYBIT_DEMO }
                ) {
                    Text(
                        text = "Todavía no hay operaciones registradas. La prueba es de unos días: " +
                            "registra cada operación simulada y aquí se ve si la regla rinde.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    StatRow("Operaciones", stats.totalTrades.toString())
                    StatRow(
                        "Aciertos",
                        "${stats.wins} de ${stats.totalTrades} · " +
                            String.format(Locale.US, "%.1f %%", stats.winRatePct) +
                            " (empate: ${OptionsPlan.breakevenWinRatePct().toInt()} %)"
                    )
                    StatRow(
                        "Neto total",
                        formatUsdExact(stats.netMoney),
                        valueColor = if (stats.netMoney >= 0) EmeraldBull else CoralBear
                    )
                    StatRow(
                        "Expectancy por operación",
                        formatUsdExact(stats.expectancyPerTrade),
                        valueColor = if (stats.expectancyPerTrade >= 0) EmeraldBull else CoralBear
                    )
                    StatRow(
                        "Apertura doble +10/−2",
                        "${openingStats.totalTrades} reg. · ${openingStats.wins} aciertos · " +
                            "neto ${formatUsdExact(openingStats.netMoney)}",
                        valueColor = if (openingStats.netMoney >= 0) EmeraldBull else CoralBear
                    )
                    StatRow(
                        "Direccional +30/−10",
                        "${directionalStats.totalTrades} reg. · ${directionalStats.wins} aciertos · " +
                            "neto ${formatUsdExact(directionalStats.netMoney)}",
                        valueColor = if (directionalStats.netMoney >= 0) EmeraldBull else CoralBear
                    )
                    val bybitTrades = trades.filter {
                        it.source == OptionsTradeSource.BYBIT_DEMO
                    }
                    StatRow(
                        "Bybit Demo (órdenes)",
                        "${bybitTrades.size} principales · inversión demo " +
                            formatUsdExact(bybitTrades.sumOf { it.investment }) +
                            " · PnL en el panel de posiciones",
                        valueColor = EmeraldBull
                    )
                    StatRow(
                        "Racha actual",
                        when {
                            stats.currentStreak > 0 -> "${stats.currentStreak} ganadas seguidas"
                            stats.currentStreak < 0 -> "${-stats.currentStreak} perdidas seguidas"
                            else -> "Sin racha"
                        }
                    )
                    StatRow(
                        "Hoy",
                        "apertura ${stats.openingTradesToday}/" +
                            "${OptionsPlan.MAX_OPENING_TRADES_PER_DAY} · direccional " +
                            "${stats.directionalTradesToday}/${OptionsPlan.MAX_TRADES_PER_DAY} · " +
                            "neto ${formatUsdExact(stats.netTodayMoney)}"
                    )
                    if (modeLimitReached) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "⛔ $modeLimitReason",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralBear,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Diario",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                if (trades.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            if (confirmClear) {
                                trades = emptyList()
                                saveTrades(context, trades)
                                confirmClear = false
                            } else {
                                confirmClear = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("options_clear_journal")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (confirmClear) "Confirmar borrado" else "Borrar diario")
                    }
                }
            }
        }

        if (trades.isEmpty()) {
            item {
                Text(
                    text = "Sin operaciones todavía.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(trades.asReversed()) { trade ->
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${trade.symbol} · ${trade.direction.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatTradeDate(trade.timestampMillis)} · " +
                                    "${trade.mode.label} · ${trade.outcome.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (trade.automatic) {
                                Text(
                                    text = "🤖 Auto · ${trade.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldBull
                                )
                            }
                            if (trade.source == OptionsTradeSource.BYBIT_DEMO) {
                                Text(
                                    text = "🟡 ${trade.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldBull
                                )
                            }
                            Text(
                                text = if (trade.mode == OptionsMode.OPENING_DOUBLE) {
                                    "Inversión en el principal ${formatUsdExact(trade.investment)} " +
                                        "(call + put)"
                                } else {
                                    "Inversión ${formatUsdExact(trade.investment)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatSignedPct(trade.resultPct),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (trade.resultPct >= 0) EmeraldBull else CoralBear,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatUsdExact(trade.resultMoney),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (trade.resultPct >= 0) EmeraldBull else CoralBear
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Simulación educativa. Sin dinero real: el simulador interno " +
                    "estima la prima y Bybit Demo usa dinero simulado con primas " +
                    "reales de los contratos. " +
                    "Modo principal a probar: apertura doble +10 %/−2 % en las 5 principales " +
                    "(call + put a la vez). El modo direccional +30 %/−10 % queda como " +
                    "comparación. Registra unos días y que los números digan si vale la pena.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectorChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) AmberPrimary else ObsidianSurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MoneyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowNegative: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filtered = input.filter { ch ->
                ch.isDigit() || ch == '.' || ch == ',' || (allowNegative && ch == '-')
            }
            onValueChange(filtered)
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        shape = RoundedCornerShape(13.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ObsidianSurface,
            unfocusedContainerColor = ObsidianSurface,
            focusedBorderColor = AmberPrimary,
            unfocusedBorderColor = ObsidianBorder
        ),
        modifier = modifier
    )
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor ?: MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatTradeDate(timestampMillis: Long): String {
    val format = SimpleDateFormat("dd MMM HH:mm", Locale("es", "ES"))
    return format.format(Date(timestampMillis))
}
