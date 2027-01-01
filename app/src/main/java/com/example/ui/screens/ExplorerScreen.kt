package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.data.model.AssetCategory
import com.example.data.model.MarketAsset
import com.example.data.remote.LiveQuote
import com.example.domain.selectDisplayPrice
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.ChangeBadge
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PriceSourceLabel
import com.example.ui.components.formatQuoteTime
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.SimulationBadge
import com.example.ui.components.SparklineChart
import com.example.ui.components.formatUsd
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated

private enum class ExplorerFilter(val label: String) {
    ALL("Todos"),
    STOCKS("Acciones"),
    ETF("ETF"),
    CRYPTO("Cripto")
}

@Composable
fun ExplorerScreen(
    assets: List<MarketAsset>,
    favoriteSymbols: Set<String>,
    onAssetClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenRadar: () -> Unit,
    liveQuotes: Map<String, LiveQuote> = emptyMap(),
    livePricesLoading: Boolean = false,
    livePricesError: String? = null,
    livePricesUpdatedAtMillis: Long? = null,
    onRefreshLivePrices: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ExplorerFilter.ALL) }

    val filteredAssets = remember(assets, query, filter) {
        assets.filter { asset ->
            val matchFilter = when (filter) {
                ExplorerFilter.ALL -> true
                ExplorerFilter.STOCKS -> asset.category == AssetCategory.STOCK
                ExplorerFilter.ETF -> asset.category == AssetCategory.ETF
                ExplorerFilter.CRYPTO -> asset.category == AssetCategory.CRYPTO
            }
            val q = query.trim()
            val matchQuery = q.isEmpty() ||
                asset.symbol.contains(q, ignoreCase = true) ||
                asset.name.contains(q, ignoreCase = true) ||
                asset.sector.contains(q, ignoreCase = true)
            matchFilter && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explorer_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLogoBadge(
                        icon = Icons.Default.ShowChart,
                        accent = EmeraldBull,
                        size = 38.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Explorador",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                livePricesLoading && liveQuotes.isEmpty() ->
                                    "Cargando precios reales…"
                                liveQuotes.isNotEmpty() && livePricesUpdatedAtMillis != null ->
                                    "Precios reales · actualizado " +
                                        formatQuoteTime(livePricesUpdatedAtMillis)
                                else -> "Sin precios reales todavía"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onRefreshLivePrices) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar precios reales",
                        tint = AmberPrimary
                    )
                }
                SimulationBadge()
            }
        }

        if (livePricesError != null) {
            item {
                Text(
                    text = livePricesError,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralBear
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar activo…", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(13.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedBorderColor = AmberPrimary,
                    unfocusedBorderColor = ObsidianBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explorer_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExplorerFilter.entries.forEach { chip ->
                    val selected = chip == filter
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) AmberPrimary else ObsidianSurfaceElevated)
                            .border(
                                1.dp,
                                if (selected) AmberPrimary else ObsidianBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { filter = chip }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("filter_${chip.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chip.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Equal-height Shortcuts: Ranking | Radar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ObsidianCard(
                    onClick = onOpenOpportunities,
                    borderColor = AmberPrimary.copy(alpha = 0.4f),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = "Ranking",
                            tint = AmberPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Oportunidades",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Ranking priorizado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ObsidianCard(
                    onClick = onOpenRadar,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Radar",
                            tint = CoralBear,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Radar",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Solo investigación",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Responsive overflow-proof Asset Cards (Mockup #2)
        items(filteredAssets, key = { it.symbol }) { asset ->
            val isFav = asset.symbol in favoriteSymbols
            val liveQuote = liveQuotes[asset.symbol]
            val display = selectDisplayPrice(
                asset.symbol, asset.price, asset.changePct, liveQuote
            )
            val lineColor = if (display.changePct >= 0) EmeraldBull else CoralBear
            ObsidianCard(
                onClick = { onAssetClick(asset.symbol) },
                contentPadding = 12.dp,
                modifier = Modifier.testTag("asset_row_${asset.symbol}")
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val showInlineSparkline = maxWidth >= 360.dp
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetBrandLogo(
                                symbol = asset.symbol,
                                size = 40.dp
                            )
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
                                    text = "${asset.symbol} · ${asset.volumeDisplay}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (showInlineSparkline) {
                                Spacer(modifier = Modifier.width(8.dp))
                                SparklineChart(
                                    values = asset.sparkline,
                                    lineColor = lineColor,
                                    fillGradient = false,
                                    modifier = Modifier
                                        .width(46.dp)
                                        .height(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatUsd(display.price),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                ChangeBadge(changePct = display.changePct)
                                Spacer(modifier = Modifier.height(2.dp))
                                PriceSourceLabel(display = display, liveQuote = liveQuote)
                            }
                            IconButton(
                                onClick = { onToggleFavorite(asset.symbol) }
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "Favorito ${asset.symbol}",
                                    tint = if (isFav) AmberPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (!showInlineSparkline) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = asset.sector,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                SparklineChart(
                                    values = asset.sparkline,
                                    lineColor = lineColor,
                                    fillGradient = false,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredAssets.isEmpty()) {
            item {
                ObsidianCard {
                    Text(
                        text = "Sin resultados para \"$query\"",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Prueba con otro ticker o cambia el filtro de categoría.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
