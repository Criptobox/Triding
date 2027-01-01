package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.WatchlistEntity
import com.example.data.model.MarketAsset
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatUsd
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated

@Composable
fun OpportunitiesScreen(
    assets: List<MarketAsset>,
    watchlist: List<WatchlistEntity>,
    noOpportunityMode: Boolean,
    onToggleNoOpportunity: (Boolean) -> Unit,
    onAssetClick: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAlertsTab by remember { mutableStateOf(false) }
    var expandedSymbols by remember { mutableStateOf(setOf<String>()) }
    val ranked = remember(assets) { assets.sortedByDescending { it.opportunityScore } }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = "Oportunidades",
            subtitle = "Candidatos priorizados por reglas",
            onBack = onBack,
            leadingLogo = {
                SectionLogoBadge(icon = Icons.Default.TrackChanges, accent = AmberPrimary, size = 34.dp)
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented Tabs: Ranking | Mis Alertas (Mockup #3)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Ranking" to false, "Mis Alertas" to true).forEach { (label, isAlert) ->
                        val active = showAlertsTab == isAlert
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) AmberPrimary else Color.Transparent)
                                .clickable { showAlertsTab = isAlert },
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

            // Honest Default Toggle (Plan Maestro §1.2 & §2.2)
            item {
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Modo conservador: «No hay nada hoy»",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Actívalo para probar cómo el sistema se abstiene sin forzar operaciones.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = noOpportunityMode,
                            onCheckedChange = onToggleNoOpportunity,
                            colors = SwitchDefaults.colors(checkedTrackColor = AmberPrimary),
                            modifier = Modifier.testTag("no_opportunity_switch")
                        )
                    }
                }
            }

            if (!showAlertsTab) {
                if (noOpportunityMode) {
                    item {
                        ObsidianCard(borderColor = AmberPrimary.copy(alpha = 0.5f)) {
                            Icon(
                                imageVector = Icons.Default.PauseCircle,
                                contentDescription = "Sin oportunidad",
                                tint = AmberPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Hoy no hay nada recomendable para operar",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Según el Plan Maestro v2.0, no operar es una decisión válida cuando la evidencia o la relación recompensa/riesgo neta no es suficiente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(ranked, key = { _, item -> item.symbol }) { idx, asset ->
                        val isHigh = asset.opportunityScore >= 90
                        val badgeColor = if (isHigh) EmeraldBull else AmberPrimary
                        val badgeBg = if (isHigh) EmeraldContainer else AmberContainer
                        val isExpanded = asset.symbol in expandedSymbols
                        ObsidianCard(
                            onClick = {
                                expandedSymbols = if (isExpanded) {
                                    expandedSymbols - asset.symbol
                                } else {
                                    expandedSymbols + asset.symbol
                                }
                            },
                            modifier = Modifier.testTag("opp_card_${asset.symbol}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == 0) AmberPrimary else ObsidianSurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (idx == 0) Color(0xFF1A1100) else MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                AssetBrandLogo(symbol = asset.symbol, size = 36.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = asset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${asset.symbol} · ${asset.opportunityScore}/100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                StatusPill(
                                    text = asset.convictionLabel,
                                    color = badgeColor,
                                    containerColor = badgeBg
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isExpanded) "Contraer evidencia" else "Expandir evidencia",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 10.dp)) {
                                    HorizontalDivider(color = ObsidianBorder)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = asset.selectionReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Liquidez: ${asset.liquidityNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { onAssetClick(asset.symbol) },
                                            modifier = Modifier.testTag("opp_open_${asset.symbol}")
                                        ) {
                                            Text("Abrir ficha", color = AmberPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        ObsidianCard(
                            borderColor = AmberPrimary.copy(alpha = 0.45f),
                            glowColor = AmberPrimary
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.TrackChanges,
                                    contentDescription = "Resumen",
                                    tint = AmberPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${ranked.count { it.opportunityScore >= 85 }} oportunidades cumplen filtros iniciales para investigación.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            } else {
                if (watchlist.isEmpty()) {
                    item {
                        ObsidianCard {
                            Text(
                                text = "Aún no tienes alertas guardadas",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Marca un activo con estrella en el Explorador para seguir sus niveles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(watchlist, key = { _, w -> w.symbol }) { _, item ->
                        ObsidianCard(onClick = { onAssetClick(item.symbol) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssetBrandLogo(symbol = item.symbol, size = 36.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = item.symbol,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = item.alertNote.ifBlank { "Seguimiento activo" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                item.alertPriceTarget?.let { target ->
                                    StatusPill(
                                        text = "Nivel ${formatUsd(target)}",
                                        color = AmberPrimary,
                                        containerColor = AmberContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
