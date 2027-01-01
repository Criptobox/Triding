package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PredictionRecordEntity
import com.example.ui.components.AccuracyDrawdownChart
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.ExposureGauge
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatSignedPct
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBlueContainer
import com.example.ui.theme.SlateBlueInfo
import java.util.Locale

@Composable
fun HistoryScreen(
    predictions: List<PredictionRecordEntity>,
    onBuildCsv: () -> String = { "" },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showResultsOnly by remember { mutableStateOf(false) }
    val resolved = remember(predictions) { predictions.filter { it.actualChangePct != null } }
    val hits = remember(resolved) { resolved.count { it.outcomeStatus == "HIT" } }
    val samplePct = if (resolved.isNotEmpty()) (hits.toDouble() / resolved.size) * 100.0 else 0.0
    val maePct = remember(resolved) {
        if (resolved.isEmpty()) 0.0
        else resolved.map { kotlin.math.abs((it.actualChangePct ?: 0.0) - it.predictedChangePct) }.average()
    }
    // Brier Score simplificado: menor es mejor (0.00 = calibración perfecta, 0.25 = azar)
    val brierScore = remember(resolved) {
        if (resolved.isEmpty()) 0.0
        else resolved.map { p ->
            val outcome = if (p.outcomeStatus == "HIT") 1.0 else 0.0
            val prob = (0.5 + (p.predictedChangePct / 40.0)).coerceIn(0.1, 0.9)
            (prob - outcome) * (prob - outcome)
        }.average()
    }

    val displayed = remember(predictions, showResultsOnly) {
        if (showResultsOnly) resolved else predictions
    }

    val (hitSeries, ddSeries) = remember(predictions) {
        val hitList = mutableListOf<Double>()
        val ddList = mutableListOf<Double>()
        var cumHits = 0
        var cumTotal = 0
        var cumDd = 0.0
        predictions.asReversed().forEach { p ->
            if (p.actualChangePct != null) {
                cumTotal++
                if (p.outcomeStatus == "HIT") cumHits++ else cumDd += 2.2
                hitList.add((cumHits.toDouble() / cumTotal) * 100.0)
                ddList.add(cumDd.coerceAtMost(22.0))
            }
        }
        if (hitList.size < 2) {
            listOf(55.0, 62.0, 58.0, 67.0, samplePct) to listOf(2.0, 4.1, 3.8, 5.2, 4.7)
        } else {
            hitList to ddList
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = "Historial y Aprendizaje",
            subtitle = if (resolved.isNotEmpty()) "Acierto ${String.format(Locale.US, "%.0f%%", samplePct)} · MAE ${String.format(Locale.US, "%.2f%%", maePct)}" else "Trazabilidad completa · Exportación CSV",
            onBack = onBack,
            leadingLogo = {
                SectionLogoBadge(icon = Icons.Default.History, accent = EmeraldBull, size = 34.dp)
            },
            trailing = {
                IconButton(
                    onClick = {
                        val csv = onBuildCsv()
                        if (csv.isNotBlank()) {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "Historial Trading Intel CSV")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "Exportar historial CSV"))
                            }
                        }
                    },
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Exportar historial a CSV",
                        tint = AmberPrimary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented Tabs (Mockup #11)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Predicciones" to false, "Resultados" to true).forEach { (label, onlyRes) ->
                        val active = showResultsOnly == onlyRes
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) AmberPrimary else Color.Transparent)
                                .clickable { showResultsOnly = onlyRes },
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

            // Calibration Summary Card (Mockup #11 bottom)
            item {
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExposureGauge(
                            exposurePct = samplePct,
                            limitPct = 100.0,
                            modifier = Modifier.size(92.dp)
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.0f%%", samplePct)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = EmeraldBull,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calibración preliminar (muestra demo)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${resolved.size}/250 obs. · MAE ${String.format(Locale.US, "%.2f%%", maePct)} · Brier ${String.format(Locale.US, "%.3f", brierScore)} (0=óptimo).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Accuracy & Drawdown Trend Chart
            item {
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Evolución: Acierto vs Drawdown",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("— Acierto", style = MaterialTheme.typography.labelSmall, color = EmeraldBull)
                            Text("— DD", style = MaterialTheme.typography.labelSmall, color = CoralBear)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AccuracyDrawdownChart(
                        hitRates = hitSeries,
                        drawdowns = ddSeries,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )
                }
            }

            items(displayed, key = { it.id }) { item ->
                val (icon, color, bg) = when (item.outcomeStatus) {
                    "HIT" -> Triple(Icons.Default.CheckCircle, EmeraldBull, EmeraldContainer)
                    "PARTIAL" -> Triple(Icons.Default.CheckCircle, AmberPrimary, AmberContainer)
                    "DISCARDED" -> Triple(Icons.Default.Cancel, CoralBear, CoralContainer)
                    else -> Triple(Icons.Default.Schedule, SlateBlueInfo, SlateBlueContainer)
                }
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssetBrandLogo(symbol = item.symbol, size = 32.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(imageVector = icon, contentDescription = item.verdict, tint = color, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.symbol,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                            Text(
                                text = "${formatSignedPct(item.predictedChangePct)} → ${item.actualChangePct?.let { formatSignedPct(it) } ?: "Pendiente"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(text = item.verdict, color = color, containerColor = bg)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${item.horizonLabel} · ${item.sourcesSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Versión: ${item.modelVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberPrimary
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
