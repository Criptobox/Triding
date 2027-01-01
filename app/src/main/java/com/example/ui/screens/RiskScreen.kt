package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.RiskAuditEntity
import com.example.data.model.RiskLimits
import com.example.ui.components.ExposureGauge
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NumericDisplayStyle
import java.util.Locale

@Composable
fun RiskScreen(
    exposurePct: Double,
    limits: RiskLimits,
    auditLogs: List<RiskAuditEntity>,
    onUpdateLimits: (RiskLimits) -> Unit,
    onToggleTradingPaused: () -> Unit,
    onBack: () -> Unit
) {
    var draft by remember(limits) { mutableStateOf(limits) }
    val inSafeRange = !limits.tradingPaused && exposurePct <= limits.maxExposurePct

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = "Gestión de Riesgo",
            subtitle = "Motor independiente con poder de veto",
            onBack = onBack,
            leadingLogo = {
                SectionLogoBadge(icon = Icons.Default.Shield, accent = AmberPrimary, size = 34.dp)
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Exposure Gauge (Mockup #9)
            item {
                ObsidianCard(
                    borderColor = if (inSafeRange) EmeraldBull.copy(alpha = 0.4f) else CoralBear.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExposureGauge(
                            exposurePct = exposurePct,
                            limitPct = limits.maxExposurePct,
                            modifier = Modifier.size(190.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Riesgo",
                                    tint = if (inSafeRange) EmeraldBull else CoralBear,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.0f%%", exposurePct)}",
                                    style = NumericDisplayStyle,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Exposición",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(
                            text = if (limits.tradingPaused) "Trading detenido manualmente" else if (inSafeRange) "Todo en rango de seguridad" else "Exposición elevada",
                            color = if (inSafeRange) EmeraldBull else CoralBear,
                            containerColor = if (inSafeRange) EmeraldContainer else CoralContainer
                        )
                    }
                }
            }

            // Key Limits Readout + Sliders
            item {
                ObsidianCard {
                    Text(
                        text = "Límites operativos (sin apalancamiento)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    RiskSliderRow(
                        label = "Límite por operación",
                        valueText = String.format(Locale.US, "%.1f%%", draft.maxRiskPerTradePct),
                        value = draft.maxRiskPerTradePct.toFloat(),
                        range = 0.5f..5.0f,
                        onChange = { draft = draft.copy(maxRiskPerTradePct = it.toDouble()) }
                    )
                    RiskSliderRow(
                        label = "Drawdown máximo",
                        valueText = String.format(Locale.US, "%.0f%%", draft.maxDrawdownPct),
                        value = draft.maxDrawdownPct.toFloat(),
                        range = 5.0f..25.0f,
                        onChange = { draft = draft.copy(maxDrawdownPct = it.toDouble()) }
                    )
                    RiskSliderRow(
                        label = "Stop Loss por defecto",
                        valueText = String.format(Locale.US, "-%.1f%%", draft.defaultStopLossPct),
                        value = draft.defaultStopLossPct.toFloat(),
                        range = 1.0f..8.0f,
                        onChange = { draft = draft.copy(defaultStopLossPct = it.toDouble()) }
                    )
                    RiskSliderRow(
                        label = "Take Profit por defecto",
                        valueText = String.format(Locale.US, "+%.1f%%", draft.defaultTakeProfitPct),
                        value = draft.defaultTakeProfitPct.toFloat(),
                        range = 2.0f..20.0f,
                        onChange = { draft = draft.copy(defaultTakeProfitPct = it.toDouble()) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onUpdateLimits(draft) },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color(0xFF1A1100)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_risk_limits_button")
                    ) {
                        Text("Guardar límites", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Kill Switch
            item {
                Button(
                    onClick = onToggleTradingPaused,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (limits.tradingPaused) EmeraldBull else CoralBear,
                        contentColor = if (limits.tradingPaused) Color(0xFF022112) else Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("risk_kill_switch_button")
                ) {
                    Text(
                        text = if (limits.tradingPaused) "Reanudar Simulación" else "Detener Trading (Interruptor General)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Audit Rejection Log
            item {
                Text(
                    text = "Registro de auditoría y bloqueos",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(auditLogs, key = { it.id }) { log ->
                val isApproved = log.action == "APPROVED"
                val color = if (isApproved) EmeraldBull else if (log.action == "BLOCKED") CoralBear else AmberPrimary
                val bg = if (isApproved) EmeraldContainer else if (log.action == "BLOCKED") CoralContainer else AmberContainer
                ObsidianCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isApproved) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                            contentDescription = log.action,
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = log.symbol,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(text = log.action, color = color, containerColor = bg)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = log.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun RiskSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = AmberPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AmberPrimary,
                activeTrackColor = AmberPrimary
            )
        )
    }
}
