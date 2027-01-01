package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ScenarioDetail
import com.example.data.model.ScenarioReport
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.ObsidianCard
import com.example.ui.components.ScenarioDonutChart
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatUsdExact
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.ObsidianSurfaceElevated
import java.util.Locale

@Composable
fun ScenariosScreen(
    report: ScenarioReport?,
    horizonDays: Int,
    onSelectHorizon: (Int) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = "Escenarios Predictivos",
            subtitle = report?.let { "${it.assetSymbol} · Ref. ${formatUsdExact(it.referencePrice)}" } ?: "",
            onBack = onBack,
            leadingLogo = {
                if (report != null) {
                    AssetBrandLogo(symbol = report.assetSymbol, size = 34.dp)
                } else {
                    SectionLogoBadge(icon = Icons.Default.Analytics, accent = EmeraldBull, size = 34.dp)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Horizon Picker
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 5, 10).forEach { days ->
                        val active = days == horizonDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AmberPrimary else ObsidianSurfaceElevated)
                                .clickable { onSelectHorizon(days) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$days días",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (report != null) {
                // Honest Calibration Warning (Plan Maestro §6.6)
                item {
                    ObsidianCard(borderColor = AmberPrimary.copy(alpha = 0.45f)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Calibración",
                                tint = AmberPrimary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Probabilidad: sin calibración suficiente (${report.sampleSize}/250 obs.)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmberPrimary
                                )
                                Text(
                                    text = report.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Donut Chart + Legend (Mockup #7)
                item {
                    ObsidianCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ScenarioDonutChart(
                                bullishPct = report.bullish.probabilityPct,
                                bearishPct = report.bearish.probabilityPct,
                                sidewaysPct = report.sideways.probabilityPct,
                                modifier = Modifier.size(144.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${report.bullish.probabilityPct}%",
                                        style = NumericDisplayStyle,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "Subida*",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldBull,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DonutLegendItem("Subida", "${report.bullish.probabilityPct}%", EmeraldBull)
                                DonutLegendItem("Caída", "${report.bearish.probabilityPct}%", CoralBear)
                                DonutLegendItem("Lateral", "${report.sideways.probabilityPct}%", Color(0xFF9CA3AF))
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        // Barra visual apilada de probabilidades (Subida / Lateral / Caída)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(report.bullish.probabilityPct.coerceAtLeast(1).toFloat())
                                    .height(10.dp)
                                    .background(EmeraldBull)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(report.sideways.probabilityPct.coerceAtLeast(1).toFloat())
                                    .height(10.dp)
                                    .background(Color(0xFF4B8DFF))
                            )
                            Box(
                                modifier = Modifier
                                    .weight(report.bearish.probabilityPct.coerceAtLeast(1).toFloat())
                                    .height(10.dp)
                                    .background(CoralBear)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianSurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Horizonte: ${report.horizonDays} días · TP ${String.format(Locale.US, "+%.0f%%", report.targetTpPct)} antes de SL ${String.format(Locale.US, "-%.0f%%", report.targetSlPct)}: ${String.format(Locale.US, "%.1f%%", report.tpBeforeSlProbabilityPct)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Estimated Ranges Table
                item {
                    ObsidianCard {
                        Text(
                            text = "Rangos estimados (${report.horizonDays} días)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ScenarioRangeRow(report.bullish, EmeraldBull)
                        Spacer(modifier = Modifier.height(10.dp))
                        ScenarioRangeRow(report.bearish, CoralBear)
                        Spacer(modifier = Modifier.height(10.dp))
                        ScenarioRangeRow(report.sideways, Color(0xFF9CA3AF))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DonutLegendItem(label: String, pct: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = pct,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ScenarioRangeRow(detail: ScenarioDetail, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianSurfaceElevated)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = detail.label,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                maxLines = 1,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = "${com.example.ui.components.formatUsdCompact(detail.rangeLow)} – ${com.example.ui.components.formatUsdCompact(detail.rangeHigh)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = detail.catalyst,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Invalidación: ${detail.invalidation}",
            style = MaterialTheme.typography.labelSmall,
            color = AmberPrimary
        )
    }
}
