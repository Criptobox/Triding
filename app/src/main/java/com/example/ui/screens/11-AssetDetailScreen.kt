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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.CandlePoint
import com.example.data.model.MarketAsset
import com.example.data.model.NewsItem
import com.example.data.model.Timeframe
import com.example.data.remote.LiveQuote
import com.example.data.seed.MarketSeedData
import com.example.domain.selectDisplayPrice
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.CandlestickChart
import com.example.ui.components.ChangeBadge
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PriceSourceLabel
import com.example.ui.components.SimulationBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatUsdExact
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.ObsidianSurfaceElevated
import java.util.Locale

@Composable
fun AssetDetailScreen(
    asset: MarketAsset,
    timeframe: Timeframe,
    isFavorite: Boolean,
    relatedNews: List<NewsItem>,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenCouncil: () -> Unit,
    onOpenScenarios: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenPaperOrder: () -> Unit,
    onBack: () -> Unit,
    liveQuote: LiveQuote? = null
) {
    val display = selectDisplayPrice(asset.symbol, asset.price, asset.changePct, liveQuote)
    val candles = remember(asset.symbol, timeframe) {
        MarketSeedData.generateCandles(asset, timeframe)
    }
    var selectedCandle by remember(asset.symbol, timeframe) { mutableStateOf<CandlePoint?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = asset.name,
            subtitle = "${asset.symbol} · " + if (display.isLive) "precio real" else asset.updatedAt,
            onBack = onBack,
            leadingLogo = {
                AssetBrandLogo(symbol = asset.symbol, size = 34.dp)
            },
            trailing = {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favorito",
                        tint = if (isFavorite) AmberPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Price Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formatUsdExact(display.price),
                            style = NumericDisplayStyle,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChangeBadge(changePct = display.changePct)
                            Spacer(modifier = Modifier.width(8.dp))
                            PriceSourceLabel(display = display, liveQuote = liveQuote)
                            if (!display.isLive) {
                                Spacer(modifier = Modifier.width(8.dp))
                                SimulationBadge(label = "SIMULADO")
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Cap. ${asset.marketCap}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Volatilidad ${asset.volatilityAnnualPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberPrimary
                        )
                    }
                }
            }

            // Timeframe selector (Mockup #4: 1D 1S 1M 3M 1A)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Timeframe.entries.forEach { tf ->
                        val active = tf == timeframe
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AmberPrimary else ObsidianSurfaceElevated)
                                .clickable { onSelectTimeframe(tf) }
                                .testTag("tf_${tf.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Interactive Candlestick Canvas Chart with OHLCV crosshair readout
            item {
                ObsidianCard {
                    val c = selectedCandle
                    if (c != null) {
                        val isBull = c.close >= c.open
                        val volStr = if (c.volume >= 1_000_000) {
                            String.format(Locale.US, "%.1fM", c.volume / 1_000_000.0)
                        } else {
                            String.format(Locale.US, "%.0fK", c.volume / 1_000.0)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianSurfaceElevated)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ap ${formatUsdExact(c.open)} · Máx ${formatUsdExact(c.high)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Mín ${formatUsdExact(c.low)} · Cie ${formatUsdExact(c.close)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = if (isBull) EmeraldBull else CoralBear,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Vela #${c.label} · Volumen $volStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberPrimary,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = "Toca o arrastra el gráfico para inspeccionar velas (OHLCV)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    CandlestickChart(
                        candles = candles,
                        supportLevel = asset.supportLevel,
                        resistanceLevel = asset.resistanceLevel,
                        onSelectedCandleChange = { selectedCandle = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .testTag("interactive_candlestick_chart")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Soporte: ${formatUsdExact(asset.supportLevel)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBull,
                            fontFamily = JetBrainsMonoFamily
                        )
                        Text(
                            text = "Resistencia: ${formatUsdExact(asset.resistanceLevel)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberPrimary,
                            fontFamily = JetBrainsMonoFamily
                        )
                    }
                }
            }

            // Key Fundamentals & Liquidity Note
            item {
                ObsidianCard {
                    Text(
                        text = "Niveles clave y liquidez",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricMini("Sector", asset.sector, Modifier.weight(1.4f))
                        MetricMini("Volumen", asset.volumeDisplay, Modifier.weight(1f))
                        asset.peRatio?.let { MetricMini("PER", it, Modifier.weight(0.75f)) }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = asset.liquidityNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // News Link Row (Mockup #4)
            item {
                ObsidianCard(onClick = onOpenNews) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Newspaper,
                            contentDescription = "Noticias",
                            tint = AmberPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Noticias y Fuentes (${relatedNews.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Abrir noticias",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCouncil,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Debate")
                    }
                    OutlinedButton(
                        onClick = onOpenScenarios,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Escenarios")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenPaperOrder,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color(0xFF1A1100)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("simulate_order_button")
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simular orden en papel", fontWeight = FontWeight.Bold)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricMini(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
