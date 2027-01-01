package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AgentId
import com.example.data.model.GlobalIndexQuote
import com.example.data.model.MarketSegment
import com.example.data.model.UpdateCheckState
import com.example.data.remote.LiveQuote
import com.example.data.seed.MarketSeedData
import com.example.notifications.AlertNotificationHelper
import com.example.ui.components.AgentAvatar
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.ChangeBadge
import com.example.ui.components.MarketSegmentSelector
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.SimulationBadge
import com.example.ui.components.SparklineChart
import com.example.ui.components.formatSignedPct
import com.example.ui.components.formatQuoteTime
import com.example.ui.components.formatUsdExact
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBlueInfo
import com.example.ui.viewmodel.DashboardSummary
import java.util.Locale

@Composable
fun DashboardScreen(
    summary: DashboardSummary,
    activeSegment: MarketSegment,
    globalIndices: List<GlobalIndexQuote>,
    tradingPaused: Boolean,
    noOpportunityMode: Boolean,
    updateState: UpdateCheckState,
    onSelectSegment: (MarketSegment) -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenCouncil: () -> Unit,
    onOpenScenarios: () -> Unit,
    onOpenRisk: () -> Unit,
    onOpenPaperTrading: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenRadar: () -> Unit,
    onOpenSettings: () -> Unit,
    activeCouncilAgent: AgentId? = null,
    councilLoading: Boolean = false,
    onScanAlerts: (android.content.Context) -> Int = { 0 },
    liveQuotes: Map<String, LiveQuote> = emptyMap(),
    livePricesError: String? = null
) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val count = onScanAlerts(context)
            Toast.makeText(context, "$count alerta(s) enviadas", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Permiso de notificaciones denegado", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sleek Single-Line Header (Mockup #1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogoMark(size = 38.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Trading Intel",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !AlertNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val count = onScanAlerts(context)
                            Toast.makeText(context, "$count alerta(s) enviadas", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("dashboard_alerts_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Escanear alertas de mercado y noticias",
                        tint = AmberPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                SimulationBadge()
            }
        }

        // JiHu Update Available Banner (only when detected)
        if (updateState is UpdateCheckState.UpdateAvailable) {
            item {
                ObsidianCard(
                    borderColor = AmberPrimary.copy(alpha = 0.65f),
                    glowColor = AmberPrimary,
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("dashboard_update_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdateAlt,
                            contentDescription = "Actualización disponible",
                            tint = AmberPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Actualización JiHu ${updateState.release.tagName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Toca para ver notas y abrir descarga",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Ir a actualizaciones",
                            tint = AmberPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Acciones | Cripto Selector
        item {
            MarketSegmentSelector(
                selected = activeSegment,
                onSelect = onSelectSegment
            )
        }

        // Hero Card: Cartera Simulada (Mockup #1 crisp layout)
        item {
            val isPos = summary.portfolioReturnPct >= 0
            val heroAccent = if (isPos) EmeraldBull else CoralBear
            ObsidianCard(
                borderColor = if (tradingPaused) CoralBear.copy(alpha = 0.6f) else heroAccent.copy(alpha = 0.30f),
                glowColor = if (tradingPaused) CoralBear else heroAccent,
                onClick = onOpenPaperTrading,
                modifier = Modifier.testTag("portfolio_hero_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cartera Simulada",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (tradingPaused) "PAUSADA" else "Exp. ${String.format(Locale.US, "%.0f%%", summary.exposurePct)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tradingPaused) CoralBear else AmberPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatUsdExact(summary.portfolioValue),
                            style = NumericDisplayStyle.copy(fontSize = 26.sp),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ChangeBadge(changePct = summary.portfolioReturnPct)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    SparklineChart(
                        values = MarketSeedData.portfolioHistoryStocks,
                        lineColor = heroAccent,
                        modifier = Modifier
                            .width(108.dp)
                            .height(50.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Efectivo: ${formatUsdExact(summary.cashAvailable)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeSegment == MarketSegment.CRYPTO) "Corte 00:00 UTC" else "Solo largos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Mercado Global (Mockup #1: 3 clean equal-height mini quotes, zero wrap/overflow)
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mercado Global",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = if (liveQuotes.isEmpty()) "Ejemplo · sin conexión"
                        else "BTC real · índices ejemplo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (livePricesError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = livePricesError,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralBear
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    globalIndices.forEach { quote ->
                        // BTC con precio real si cargó; S&P/NASDAQ quedan ejemplo marcado.
                        val btcLive = if (quote.name == "BTC") liveQuotes["BTC"] else null
                        val shownChange = btcLive?.changePct ?: quote.changePct
                        val color = if (shownChange >= 0) EmeraldBull else CoralBear
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurfaceElevated)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = quote.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (btcLive != null) formatUsdExact(btcLive.price)
                                else quote.value,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatSignedPct(shownChange) +
                                    if (btcLive != null) {
                                        " · CoinGecko " + formatQuoteTime(btcLive.fetchedAtMillis)
                                    } else {
                                        " · ejemplo"
                                    },
                                style = MaterialTheme.typography.labelSmall,
                                color = color,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Estado de Agentes N, A, M, E with distinct live role animations!
        item {
            ObsidianCard(
                onClick = onOpenCouncil,
                modifier = Modifier.testTag("agents_status_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estado de Agentes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (councilLoading) "Analizando…" else "Ver debate",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AgentId.entries.forEach { id ->
                        AgentAvatar(
                            agentId = id,
                            size = 54.dp,
                            isWorking = activeCouncilAgent == id,
                            showLabel = true,
                            showTaskText = activeCouncilAgent == id,
                            onClick = onOpenCouncil
                        )
                    }
                }
            }
        }

        // Oportunidades Hoy CTA (Mockup #1)
        item {
            ObsidianCard(
                borderColor = AmberPrimary.copy(alpha = 0.42f),
                glowColor = AmberPrimary,
                onClick = onOpenOpportunities,
                modifier = Modifier.testTag("opportunities_today_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Oportunidades Hoy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (noOpportunityMode || summary.opportunitiesToday == 0) {
                            Text(
                                text = "Hoy no hay nada recomendable",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmberPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "${summary.opportunitiesToday} candidatos filtrados",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(AmberPrimary, Color(0xFFEA580C)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Abrir Oportunidades",
                            tint = Color(0xFF1A1100),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Clean Uniform Grid for All Modules
        item {
            Text(
                text = "Módulos del Sistema",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    QuickModuleTile(
                        title = "Escenarios",
                        subtitle = "Monte Carlo",
                        icon = Icons.Default.Analytics,
                        accent = EmeraldBull,
                        onClick = onOpenScenarios,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    QuickModuleTile(
                        title = "Riesgo",
                        subtitle = "Límites y veto",
                        icon = Icons.Default.Shield,
                        accent = AmberPrimary,
                        onClick = onOpenRisk,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    QuickModuleTile(
                        title = "Operaciones",
                        subtitle = "Paper Trading",
                        icon = Icons.Default.ReceiptLong,
                        accent = SlateBlueInfo,
                        onClick = onOpenPaperTrading,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    QuickModuleTile(
                        title = "Historial",
                        subtitle = "Calibración",
                        icon = Icons.Default.History,
                        accent = EmeraldBull,
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    QuickModuleTile(
                        title = "Noticias",
                        subtitle = "Fuentes",
                        icon = Icons.Default.Newspaper,
                        accent = AmberPrimary,
                        onClick = onOpenNews,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    QuickModuleTile(
                        title = "Radar",
                        subtitle = "Investigación",
                        icon = Icons.Default.Radar,
                        accent = CoralBear,
                        onClick = onOpenRadar,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionLogoBadge(
            icon = icon,
            accent = accent,
            size = 36.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
