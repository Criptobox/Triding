package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NewsItem
import com.example.data.model.SentimentPolarity
import com.example.notifications.AlertNotificationHelper
import com.example.ui.components.AssetBrandLogo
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
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated

@Composable
fun NewsScreen(
    news: List<NewsItem>,
    selectedSymbol: String,
    onScanAlerts: (Context) -> Int = { 0 },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAnalysisTab by remember { mutableStateOf(false) }
    var expandedIds by remember { mutableStateOf(setOf<String>()) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val count = onScanAlerts(context)
            Toast.makeText(context, "$count alerta(s) enviadas", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Activa notificaciones para recibir alertas", Toast.LENGTH_SHORT).show()
        }
    }

    val filtered = remember(news, selectedSymbol) {
        val direct = news.filter { it.assetSymbol.equals(selectedSymbol, ignoreCase = true) }
        if (direct.isNotEmpty()) direct + news.filterNot { it.assetSymbol.equals(selectedSymbol, ignoreCase = true) } else news
    }
    val positiveRatio = remember(filtered) {
        if (filtered.isEmpty()) 0f
        else filtered.count { it.polarity == SentimentPolarity.POSITIVE }.toFloat() / filtered.size.toFloat()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenHeader(
            title = "Noticias y Alertas",
            subtitle = "Fuentes separadas de rumores",
            onBack = onBack,
            leadingLogo = {
                SectionLogoBadge(icon = Icons.Default.Newspaper, accent = AmberPrimary, size = 34.dp)
            },
            trailing = {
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
                    modifier = Modifier.testTag("news_alerts_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Activar y escanear alertas",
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
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Noticias" to false, "Análisis" to true).forEach { (label, isAnalysis) ->
                        val active = showAnalysisTab == isAnalysis
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) AmberPrimary else Color.Transparent)
                                .clickable { showAnalysisTab = isAnalysis },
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

            if (!showAnalysisTab) {
                items(filtered, key = { it.id }) { item ->
                    val (polColor, polBg) = when (item.polarity) {
                        SentimentPolarity.POSITIVE -> EmeraldBull to EmeraldContainer
                        SentimentPolarity.NEUTRAL -> AmberPrimary to AmberContainer
                        SentimentPolarity.NEGATIVE -> CoralBear to CoralContainer
                    }
                    val isExpanded = item.id in expandedIds
                    ObsidianCard(
                        onClick = {
                            expandedIds = if (isExpanded) expandedIds - item.id else expandedIds + item.id
                        },
                        modifier = Modifier.testTag("news_card_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetBrandLogo(symbol = item.assetSymbol, size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.assetSymbol} · ${item.source}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.publishedAgo} · Evento: ${item.eventDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            StatusPill(
                                text = item.polarity.label,
                                color = polColor,
                                containerColor = polBg
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "Contraer resumen" else "Expandir resumen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = if (isExpanded) 4 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedVisibility(visible = isExpanded) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                HorizontalDivider(color = ObsidianBorder)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.isVerifiedFact) Icons.Default.Verified else Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = if (item.isVerifiedFact) EmeraldBull else AmberPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (item.isVerifiedFact) "Hecho · ${item.tier.label}" else "Sin confirmar · ${item.tier.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(item.sourceUrl))
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInNew,
                                            contentDescription = "Abrir fuente externa",
                                            tint = AmberPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    ObsidianCard {
                        Text(
                            text = "Calidad y jerarquía de fuentes",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "1. Comunicados oficiales de empresas y proyectos\n2. Reguladores y organismos oficiales (SEC, etc.)\n3. Informes financieros auditados\n4. Medios reconocidos\n5. Comunidades: solo señal de sentimiento, nunca prueba definitiva.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Resumen: ${filtered.count { it.isVerifiedFact }} de ${filtered.size} ítems etiquetados como hechos verificables. El texto externo nunca tiene permisos para ejecutar órdenes ni modificar reglas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberPrimary
                        )
                    }
                }
            }

            // Sentiment Bar (Mockup #5)
            item {
                val pct = (positiveRatio * 100).toInt()
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sentimiento agregado",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$pct% Positivo",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldBull
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(ObsidianBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(positiveRatio.coerceIn(0.05f, 1f))
                                .clip(RoundedCornerShape(5.dp))
                                .background(EmeraldBull)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Solo informativo: el sentimiento no garantiza dirección de precios.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
