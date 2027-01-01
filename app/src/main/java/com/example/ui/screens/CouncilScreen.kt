package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgentId
import com.example.data.model.CouncilChatMessage
import com.example.data.model.CouncilReport
import com.example.data.model.DecisionVerdict
import com.example.data.model.MarketAsset
import com.example.ui.components.AgentAvatar
import com.example.ui.components.AssetBrandLogo
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.agentColor
import com.example.ui.components.defaultTaskFor
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBlueContainer
import com.example.ui.theme.SlateBlueInfo

@Composable
fun CouncilScreen(
    assets: List<MarketAsset>,
    selectedSymbol: String,
    report: CouncilReport?,
    isLoading: Boolean,
    activeAgent: AgentId? = null,
    completedAgents: Set<AgentId> = emptySet(),
    coordinatorActive: Boolean = false,
    stageLabel: String = "",
    stageProgress: Float = 0f,
    onSelectAsset: (String) -> Unit,
    onRefreshCouncil: () -> Unit,
    onOpenScenarios: () -> Unit,
    onOpenNews: () -> Unit,
    chatMessages: List<CouncilChatMessage> = emptyList(),
    isAskingChat: Boolean = false,
    onAskQuestion: ((String) -> Unit)? = null
) {
    // Expandir Atlas (Cuantitativo) por defecto para mostrar datos clave al entrar
    var expandedAgents by remember { mutableStateOf(setOf(AgentId.A)) }
    var questionText by remember { mutableStateOf("") }
    val allExpanded = expandedAgents.size == AgentId.entries.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("council_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLogoBadge(
                    icon = Icons.Default.Forum,
                    accent = AmberPrimary,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Debate de Agentes",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isLoading) stageLabel.ifBlank { "Orquestando N → A → M → E…" } else "Consejo $selectedSymbol · ${report?.engineSource ?: "Motor Local"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLoading) AmberPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefreshCouncil,
                    modifier = Modifier.testTag("refresh_council_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = AmberPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Ejecutar nuevo debate",
                            tint = AmberPrimary
                        )
                    }
                }
            }
        }

        // Mostrar aviso solo cuando no se está usando Gemini IA externo
        if (report == null || report.requiresFirebaseNotice) {
            item {
                FirebaseNoticeBanner(
                    text = stringResource(R.string.notice_ai_firebase),
                    modifier = Modifier.testTag("firebase_ai_notice")
                )
            }
        }

        // Ticker chips: todos los activos disponibles (antes truncado a 8)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                assets.forEach { asset ->
                    val selected = asset.symbol == selectedSymbol
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AmberPrimary else ObsidianSurfaceElevated)
                            .border(1.dp, if (selected) AmberPrimary else ObsidianBorder, RoundedCornerShape(12.dp))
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

        // Sequential Orchestration Stage (N → A → M → E → Coordinador)
        item {
            ObsidianCard(
                borderColor = if (isLoading) AmberPrimary.copy(alpha = 0.55f) else ObsidianBorder,
                glowColor = if (isLoading) AmberPrimary else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AgentId.entries.forEach { agent ->
                        AgentAvatar(
                            agentId = agent,
                            size = 54.dp,
                            selected = activeAgent == agent || !isLoading,
                            isWorking = activeAgent == agent,
                            isCompleted = isLoading && agent in completedAgents,
                            showLabel = true,
                            showTaskText = activeAgent == agent,
                            taskState = defaultTaskFor(agent)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (isLoading) stageProgress.coerceIn(0.05f, 1f) else 1f },
                    color = if (isLoading) AmberPrimary else EmeraldBull,
                    trackColor = ObsidianBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLoading) {
                            stageLabel.ifBlank { "Ejecutando secuencia N → A → M → E…" }
                        } else {
                            "Secuencia N → A → M → E completada"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLoading) AmberPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isLoading && report != null) {
                        TextButton(
                            onClick = {
                                expandedAgents = if (allExpanded) emptySet() else AgentId.entries.toSet()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (allExpanded) "Contraer todo" else "Expandir todo",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberPrimary
                            )
                        }
                    }
                }
            }
        }

        if (report != null) {
            items(report.opinions, key = { it.agentId.name }) { op ->
                val accent = agentColor(op.agentId)
                val (icon, tagColor, tagBg) = when (op.isBullish) {
                    true -> Triple(Icons.Default.ArrowUpward, EmeraldBull, EmeraldContainer)
                    false -> Triple(Icons.Default.ArrowDownward, CoralBear, CoralContainer)
                    null -> Triple(Icons.Default.Analytics, SlateBlueInfo, SlateBlueContainer)
                }
                val isExpanded = op.agentId in expandedAgents
                ObsidianCard(
                    borderColor = accent.copy(alpha = if (activeAgent == op.agentId) 0.9f else 0.42f),
                    glowColor = if (activeAgent == op.agentId) accent else null,
                    onClick = {
                        expandedAgents = if (isExpanded) expandedAgents - op.agentId else expandedAgents + op.agentId
                    },
                    modifier = Modifier.testTag("opinion_card_${op.agentId.code}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AgentAvatar(
                            agentId = op.agentId,
                            size = 40.dp,
                            isWorking = activeAgent == op.agentId,
                            isCompleted = isLoading && op.agentId in completedAgents,
                            showLabel = false,
                            taskState = defaultTaskFor(op.agentId)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = op.headline,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${op.agentId.displayName} · ${op.agentId.roleTitle} · Conf. ${op.confidenceScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tagBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = op.agentId.displayName,
                                tint = tagColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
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
                                text = op.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            op.keyPoints.forEach { pt ->
                                Text(
                                    text = "• $pt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (op.reasoningSteps.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianSurfaceElevated)
                                        .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "Razonamiento paso a paso",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    op.reasoningSteps.forEach { step ->
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Invalidación: ${op.invalidationCondition}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(
                                    text = op.confidenceLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    containerColor = ObsidianSurfaceElevated
                                )
                            }
                        }
                    }
                }
            }

            // Coordinador Conclusión with live synthesis pulse & confidence score
            item {
                val (vColor, vBg) = when (report.verdict) {
                    DecisionVerdict.SIMULATE -> EmeraldBull to EmeraldContainer
                    DecisionVerdict.WATCH -> AmberPrimary to AmberContainer
                    DecisionVerdict.DISCARD -> CoralBear to CoralContainer
                    DecisionVerdict.NO_OPPORTUNITY -> SlateBlueInfo to SlateBlueContainer
                }
                val pulseTransition = rememberInfiniteTransition(label = "coord_pulse")
                val pulseScale by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = if (coordinatorActive) 1.12f else 1f,
                    animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
                    label = "coord_scale"
                )
                ObsidianCard(
                    borderColor = if (coordinatorActive) AmberPrimary else vColor.copy(alpha = 0.55f),
                    glowColor = if (coordinatorActive) AmberPrimary else vColor
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                        ) {
                            BrandLogoMark(size = 28.dp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (coordinatorActive) "Coordinador sintetizando…" else "Coordinador · Conf. ${report.confidenceScore}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = report.engineSource,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = report.verdict.label,
                            color = vColor,
                            containerColor = vBg
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = report.coordinatorConclusion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (report.reasoningSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Síntesis lógica: ${report.reasoningSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (report.contradictions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Contradicciones detectadas:",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberPrimary
                        )
                        report.contradictions.forEach { c ->
                            Text(
                                text = "• $c",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Qué cambiaría la decisión: ${report.changeMindTrigger}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateBlueInfo
                    )
                }
            }
        }

        // Interactive AI Q&A Card
        if (onAskQuestion != null) {
            item {
                ObsidianCard(borderColor = SlateBlueInfo.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Preguntar al Consejo ($selectedSymbol)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    chatMessages.forEach { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (msg.isUser) AmberContainer else ObsidianSurfaceElevated)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = if (msg.isUser) "Tú · ${msg.timestampLabel}" else "${msg.engineLabel.ifBlank { "Consejo IA" }} · ${msg.timestampLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (msg.isUser) AmberPrimary else SlateBlueInfo,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { questionText = it },
                            placeholder = { Text("Ej: ¿Qué pasa si cae bajo soporte?", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberPrimary,
                                unfocusedBorderColor = ObsidianBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (questionText.isNotBlank() && !isAskingChat) {
                                    onAskQuestion(questionText)
                                    questionText = ""
                                }
                            }
                        ) {
                            if (isAskingChat) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = AmberPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Enviar pregunta al consejo",
                                    tint = AmberPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenScenarios,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color(0xFF1A1100)),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_scenarios_button")
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Escenarios", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onOpenNews,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Newspaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Noticias", maxLines = 1, softWrap = false)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
