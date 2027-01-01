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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PaperOrderEntity
import com.example.data.local.PaperPositionEntity
import com.example.data.model.MarketAsset
import com.example.data.model.RiskCheckResult
import com.example.data.model.RiskLimits
import com.example.data.remote.LiveQuote
import com.example.data.seed.MarketSeedData
import com.example.domain.selectDisplayPrice
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.ChangeBadge
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PriceSourceLabel
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.SimulationBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatUsdExact
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurfaceElevated
import java.util.Locale

@Composable
fun PaperTradingScreen(
    assets: List<MarketAsset>,
    selectedSymbol: String,
    positions: List<PaperPositionEntity>,
    orders: List<PaperOrderEntity>,
    riskLimits: RiskLimits,
    lastFeedback: String?,
    previewRiskCheck: (String, Double, Double, Double) -> RiskCheckResult,
    onSelectAsset: (String) -> Unit,
    onSubmitOrder: (String, Double, Double, Double) -> Unit,
    onClosePosition: (String) -> Unit,
    onToggleTradingPaused: () -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    liveQuotes: Map<String, LiveQuote> = emptyMap()
) {
    var showOrdersTab by remember { mutableStateOf(false) }
    var riskUsd by remember { mutableDoubleStateOf(150.0) }
    val check = remember(selectedSymbol, riskUsd, riskLimits) {
        previewRiskCheck(selectedSymbol, riskUsd, riskLimits.defaultStopLossPct, riskLimits.defaultTakeProfitPct)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = "Operaciones",
            subtitle = "Paper Trading · Sin dinero real",
            onBack = onBack,
            leadingLogo = {
                SectionLogoBadge(icon = Icons.Default.ReceiptLong, accent = com.example.ui.theme.SlateBlueInfo, size = 34.dp)
            },
            trailing = { SimulationBadge(modifier = Modifier.padding(end = 8.dp)) }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!lastFeedback.isNullOrBlank()) {
                item {
                    ObsidianCard(borderColor = AmberPrimary.copy(alpha = 0.6f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = lastFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearFeedback) {
                                Icon(Icons.Default.Close, contentDescription = "Cerrar aviso", tint = AmberPrimary)
                            }
                        }
                    }
                }
            }

            // Segmented Tabs: Posiciones | Órdenes (Mockup #10)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Posiciones (${positions.size})" to false, "Órdenes (${orders.size})" to true).forEach { (label, isOrders) ->
                        val active = showOrdersTab == isOrders
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) AmberPrimary else Color.Transparent)
                                .clickable { showOrdersTab = isOrders },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (!showOrdersTab) {
                // Simulated Order Ticket with Risk Sizing (Plan Maestro §9A)
                item {
                    ObsidianCard(borderColor = AmberPrimary.copy(alpha = 0.35f)) {
                        Text(
                            text = "Nueva orden simulada (tamaño por riesgo)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            assets.take(8).forEach { asset ->
                                val active = asset.symbol == selectedSymbol
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) AmberPrimary else ObsidianSurfaceElevated)
                                        .clickable { onSelectAsset(asset.symbol) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AssetBrandLogo(symbol = asset.symbol, size = 20.dp)
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = asset.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Riesgo máximo en esta operación", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatUsdExact(riskUsd), style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily, color = AmberPrimary)
                        }
                        Slider(
                            value = riskUsd.toFloat(),
                            onValueChange = { riskUsd = it.toDouble() },
                            valueRange = 50f..500f,
                            colors = SliderDefaults.colors(thumbColor = AmberPrimary, activeTrackColor = AmberPrimary)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Cant: ${String.format(Locale.US, "%.2f", check.recommendedQty)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Coste: ${formatUsdExact(check.estimatedCost)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "R/R ${String.format(Locale.US, "%.1f:1", check.riskRewardRatio)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBull,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = if (check.approved) EmeraldBull else CoralBear,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = check.reasons.firstOrNull().orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (check.approved) EmeraldBull else CoralBear
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onSubmitOrder(
                                    selectedSymbol,
                                    riskUsd,
                                    riskLimits.defaultStopLossPct,
                                    riskLimits.defaultTakeProfitPct
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (check.approved) AmberPrimary else CoralBear,
                                contentColor = if (check.approved) Color(0xFF1A1100) else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_paper_order_button")
                        ) {
                            Text(
                                text = if (check.approved) "Enviar orden simulada ($selectedSymbol)" else "Probar veto de riesgo",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Active Positions
                items(positions, key = { it.symbol }) { pos ->
                    val current = MarketSeedData.assetBySymbol(pos.symbol)
                    val liveQuote = liveQuotes[pos.symbol]
                    val display = selectDisplayPrice(
                        pos.symbol, current.price, current.changePct, liveQuote
                    )
                    val mktValue = pos.quantity * display.price
                    val pnlPct = if (pos.avgEntryPrice > 0) ((display.price - pos.avgEntryPrice) / pos.avgEntryPrice) * 100.0 else 0.0
                    ObsidianCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetBrandLogo(symbol = pos.symbol, size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "${pos.name} (${pos.symbol})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", pos.quantity)} uds. · Ent. ${formatUsdExact(pos.avgEntryPrice)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatUsdExact(mktValue),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                ChangeBadge(changePct = pnlPct)
                                PriceSourceLabel(display = display, liveQuote = liveQuote)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SL ${formatUsdExact(pos.stopLossPrice)} · TP ${formatUsdExact(pos.takeProfitPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Cerrar",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralBear,
                                modifier = Modifier
                                    .clickable { onClosePosition(pos.symbol) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    val (sColor, sBg) = when (order.status) {
                        "FILLED_SIM" -> EmeraldBull to EmeraldContainer
                        "REJECTED_RISK" -> CoralBear to CoralContainer
                        else -> AmberPrimary to AmberContainer
                    }
                    ObsidianCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AssetBrandLogo(symbol = order.symbol, size = 28.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${order.side} ${order.symbol}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            StatusPill(text = order.status, color = sColor, containerColor = sBg)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${String.format(Locale.US, "%.2f", order.quantity)} uds. · Ref ${formatUsdExact(order.requestedPrice)} · Comis. ${formatUsdExact(order.feesPaid)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = order.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Kill Switch Button (Mockup #10: Detener Trading)
            item {
                Button(
                    onClick = onToggleTradingPaused,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (riskLimits.tradingPaused) EmeraldBull else CoralBear.copy(alpha = 0.25f),
                        contentColor = if (riskLimits.tradingPaused) Color(0xFF022112) else CoralBear
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("paper_kill_switch_button")
                ) {
                    Text(
                        text = if (riskLimits.tradingPaused) "Reanudar Simulación" else "Detener Trading",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
