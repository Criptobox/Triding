package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MarketAsset
import com.example.data.model.SimulationResult
import com.example.data.model.StrategyType
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.DualEquityChart
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.SimulationBadge
import com.example.ui.components.formatSignedPct
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBlueInfo
import java.util.Locale

@Composable
fun SimulatorScreen(
    assets: List<MarketAsset>,
    selectedSymbol: String,
    selectedStrategy: StrategyType,
    result: SimulationResult?,
    comparisonResults: List<SimulationResult> = emptyList(),
    onSelectAsset: (String) -> Unit,
    onSelectStrategy: (StrategyType) -> Unit,
    onRunSimulation: () -> Unit,
    onOpenRisk: () -> Unit,
    onOpenPaperTrading: () -> Unit,
    onOpenOptionsSim: () -> Unit = {}
) {
    var compareAll by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("simulator_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLogoBadge(
                        icon = Icons.Default.BarChart,
                        accent = EmeraldBull,
                        size = 38.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simulador / Backtest",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Ejecución pesimista con costes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                SimulationBadge()
            }
        }

        // Quick access tabs to Risk (#9) and Paper Trading (#10)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenPaperTrading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_paper_trading_button")
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paper Trading")
                }
                OutlinedButton(
                    onClick = onOpenRisk,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_risk_button")
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Riesgo")
                }
            }
        }

        // Options short-term simulation plan (+30 % / -10 %)
        item {
            ObsidianCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_options_sim_card"),
                glowColor = AmberPrimary,
                onClick = onOpenOptionsSim
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Opciones corto tiempo · Apertura doble +10/−2",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Apertura en las 5 principales, call + put a la vez: " +
                                "+10 % / −2 % en simulación, con diario y estadísticas. " +
                                "También modo direccional +30/−10.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SimulationBadge()
                }
            }
        }

        // Asset chips with AssetBrandLogo
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                assets.take(8).forEach { asset ->
                    val selected = asset.symbol == selectedSymbol
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AmberPrimary else ObsidianSurfaceElevated)
                            .clickable { onSelectAsset(asset.symbol) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssetBrandLogo(symbol = asset.symbol, size = 22.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = asset.symbol,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Strategy selector + hypothesis (Plan Maestro §1.4)
        item {
            ObsidianCard {
                Text(
                    text = "Estrategia e hipótesis de ventaja",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StrategyType.entries.forEach { st ->
                        val active = st == selectedStrategy
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AmberPrimary else ObsidianSurfaceElevated)
                                .clickable { onSelectStrategy(st) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = selectedStrategy.hypothesis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (result != null) {
            // Dual / 3-Strategy Comparison Equity Curve
            item {
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (compareAll) "Comparativa 3 estrategias" else "Curva vs Referencia (${result.assetSymbol})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (compareAll) AmberPrimary else ObsidianSurfaceElevated)
                                .clickable { compareAll = !compareAll }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("compare_strategies_toggle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CompareArrows,
                                contentDescription = "Comparar estrategias",
                                tint = if (compareAll) Color(0xFF1A1100) else AmberPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (compareAll) "3 activas" else "Comparar",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (compareAll) Color(0xFF1A1100) else AmberPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (compareAll && comparisonResults.size >= 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("— ${comparisonResults[0].strategy.label.take(10)}", style = MaterialTheme.typography.labelSmall, color = EmeraldBull, maxLines = 1, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
                            Text("— ${comparisonResults[1].strategy.label.take(10)}", style = MaterialTheme.typography.labelSmall, color = AmberPrimary, maxLines = 1, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
                            Text("— ${comparisonResults[2].strategy.label.take(10)}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEC4899), maxLines = 1, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("— Estrategia", style = MaterialTheme.typography.labelSmall, color = EmeraldBull, maxLines = 1, softWrap = false)
                            Text("-- Referencia", style = MaterialTheme.typography.labelSmall, color = SlateBlueInfo, maxLines = 1, softWrap = false)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    DualEquityChart(
                        strategyCurve = if (compareAll && comparisonResults.size >= 3) comparisonResults[0].equityCurve else result.equityCurve,
                        benchmarkCurve = result.benchmarkCurve,
                        secondaryCurve = if (compareAll && comparisonResults.size >= 3) comparisonResults[1].equityCurve else null,
                        secondaryColor = AmberPrimary,
                        tertiaryCurve = if (compareAll && comparisonResults.size >= 3) comparisonResults[2].equityCurve else null,
                        tertiaryColor = Color(0xFFEC4899),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SimMetric(
                            label = "Rentabilidad",
                            value = formatSignedPct(result.totalReturnPct),
                            color = if (result.totalReturnPct >= 0) EmeraldBull else CoralBear
                        )
                        SimMetric(
                            label = "Máx. Drawdown",
                            value = String.format(Locale.US, "-%.1f%%", result.maxDrawdownPct),
                            color = CoralBear
                        )
                        SimMetric(
                            label = "Sharpe",
                            value = String.format(Locale.US, "%.2f", result.sharpeRatio),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Reproducible Quant Indicators & Random Walk Breakeven
            item {
                ObsidianCard {
                    Text(
                        text = "Indicadores y control de realidad",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuantRow("SMA(20) / RSI(14)", "${String.format(Locale.US, "$%.2f", result.sma20)} / ${String.format(Locale.US, "%.1f", result.rsi14)}")
                    QuantRow("Equilibrio paseo aleatorio (+${result.strategy.takeProfitPct.toInt()}%/-${result.strategy.stopLossPct.toInt()}%)", String.format(Locale.US, "%.1f%% acierto", result.randomWalkBreakevenPct))
                    QuantRow("Monte Carlo TP antes SL (5d)", String.format(Locale.US, "%.1f%%", result.monteCarloTpFirstPct))
                    QuantRow("Costes ida/vuelta aplicados", String.format(Locale.US, "%.2f%%", result.estimatedCostsPct))
                    QuantRow("Referencia pasiva (Buy & Hold)", formatSignedPct(result.benchmarkReturnPct))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = result.gateExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (result.passedAbandonmentGate) EmeraldBull else AmberPrimary
                    )
                }
            }
            if (compareAll && comparisonResults.isNotEmpty()) {
                item {
                    ObsidianCard {
                        Text(
                            text = "Tabla comparativa (${result.assetSymbol})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Estrategia", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                            Text("Ret.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.8f))
                            Text("DD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                            Text("Sharpe", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(color = ObsidianBorder)
                        comparisonResults.forEachIndexed { idx, r ->
                            val rowColor = when (idx) {
                                0 -> EmeraldBull
                                1 -> AmberPrimary
                                else -> Color(0xFFEC4899)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = r.strategy.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rowColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.4f).padding(end = 4.dp)
                                )
                                Text(
                                    text = formatSignedPct(r.totalReturnPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (r.totalReturnPct >= 0) EmeraldBull else CoralBear,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text(
                                    text = String.format(Locale.US, "-%.1f%%", r.maxDrawdownPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = CoralBear,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(0.7f)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f", r.sharpeRatio),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary CTA (Mockup #8)
        item {
            Button(
                onClick = onRunSimulation,
                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color(0xFF1A1100)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("run_simulation_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ejecutar Simulación", fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SimMetric(label: String, value: String, color: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFamily,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun QuantRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFamily,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
