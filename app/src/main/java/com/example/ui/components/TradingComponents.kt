package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AgentId
import com.example.data.model.MarketSegment
import com.example.data.remote.LiveQuote
import com.example.domain.DisplayPrice
import com.example.ui.theme.AgentAColor
import com.example.ui.theme.AgentEColor
import com.example.ui.theme.AgentMColor
import com.example.ui.theme.AgentNColor
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBlueContainer
import com.example.ui.theme.SlateBlueInfo
import java.util.Locale
import kotlin.math.abs

enum class AgentTaskState(val label: String) {
    IDLE("Listo"),
    SCANNING_NEWS("Buscando…"),
    COMPUTING_QUANT("Calculando…"),
    CHECKING_RISK("Auditando…"),
    PROJECTING_BULL("Proyectando…"),
    SYNTHESIZING("Sintetizando…")
}

fun defaultTaskFor(agentId: AgentId): AgentTaskState = when (agentId) {
    AgentId.N -> AgentTaskState.SCANNING_NEWS
    AgentId.A -> AgentTaskState.COMPUTING_QUANT
    AgentId.M -> AgentTaskState.CHECKING_RISK
    AgentId.E -> AgentTaskState.PROJECTING_BULL
}

fun agentShortLabel(agentId: AgentId): String = when (agentId) {
    AgentId.N -> "Noticias"
    AgentId.A -> "Quant"
    AgentId.M -> "Riesgo"
    AgentId.E -> "Alcista"
}

fun agentColor(agentId: AgentId): Color = when (agentId) {
    AgentId.N -> AgentNColor
    AgentId.A -> AgentAColor
    AgentId.M -> AgentMColor
    AgentId.E -> AgentEColor
}

fun agentDrawable(agentId: AgentId): Int = when (agentId) {
    AgentId.N -> R.drawable.img_agent_n
    AgentId.A -> R.drawable.img_agent_a
    AgentId.M -> R.drawable.img_agent_m
    AgentId.E -> R.drawable.img_agent_e
}

fun formatUsd(value: Double): String {
    return if (abs(value) >= 1000) {
        String.format(Locale.US, "$%,.0f", value)
    } else {
        String.format(Locale.US, "$%,.2f", value)
    }
}

fun formatUsdCompact(value: Double): String {
    return if (abs(value) >= 10000) {
        String.format(Locale.US, "$%,.0f", value)
    } else {
        String.format(Locale.US, "$%,.2f", value)
    }
}

fun formatUsdExact(value: Double): String = String.format(Locale.US, "$%,.2f", value)

fun formatSignedPct(pct: Double): String {
    val sign = if (pct >= 0) "+" else ""
    return String.format(Locale.US, "%s%.2f%%", sign, pct)
}

data class FloatingNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Floating oval capsule bottom navigation bar with crisp frosted slate-indigo tone
 * for strong legibility in both daylight and dark environments.
 */
@Composable
fun FloatingPillBottomBar(
    items: List<FloatingNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = Color.Black,
                    spotColor = AmberPrimary.copy(alpha = 0.25f)
                ),
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFF1E2532), // Crisp slate-graphite: higher contrast in daylight!
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color(0xFF3E4B63),
                        AmberPrimary.copy(alpha = 0.45f),
                        Color(0xFF3E4B63)
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) AmberPrimary else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pill_${item.route}"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) Color(0xFF171000) else Color(0xFFCBD5E1),
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_fg_${item.route}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "nav_scale_${item.route}"
                    )
                    val horizPad by animateDpAsState(
                        targetValue = if (selected) 14.dp else 8.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pad_${item.route}"
                    )

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(46.dp)
                            .clip(RoundedCornerShape(23.dp))
                            .background(pillColor)
                            .clickable { onSelect(item.route) }
                            .padding(horizontal = horizPad)
                            .testTag("nav_${item.route}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionLogoBadge(
    icon: ImageVector,
    accent: Color,
    size: Dp = 36.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ObsidianBorder,
    glowColor: Color? = null,
    contentPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val baseModifier = if (onClick != null) {
        modifier
            .shadow(elevation = 10.dp, shape = shape, ambientColor = Color.Black, spotColor = (glowColor ?: Color.Black).copy(alpha = 0.25f))
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .shadow(elevation = 8.dp, shape = shape, ambientColor = Color.Black, spotColor = (glowColor ?: Color.Black).copy(alpha = 0.18f))
    }

    Surface(
        modifier = baseModifier,
        shape = shape,
        color = ObsidianSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    (glowColor ?: Color.White).copy(alpha = if (glowColor != null) 0.52f else 0.16f),
                    borderColor.copy(alpha = 0.65f)
                )
            )
        ),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        (glowColor ?: Color.White).copy(alpha = if (glowColor != null) 0.13f else 0.05f),
                        Color(0xFF141821).copy(alpha = 0.35f),
                        Color.Transparent
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun SimulationBadge(
    modifier: Modifier = Modifier,
    label: String = "SIMULACIÓN"
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AmberContainer)
            .border(1.dp, AmberPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(AmberPrimary)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AmberPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ChangeBadge(
    changePct: Double,
    modifier: Modifier = Modifier
) {
    val isUp = changePct >= 0
    val color = if (isUp) EmeraldBull else CoralBear
    val bg = if (isUp) EmeraldContainer else CoralContainer
    val icon = if (isUp) Icons.Default.TrendingUp else Icons.Default.TrendingDown

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (isUp) "Subida" else "Bajada",
            tint = color,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = formatSignedPct(changePct),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Hora local HH:mm de una cotización, para la etiqueta de fuente. */
fun formatQuoteTime(millis: Long): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        .format(java.util.Date(millis))

/**
 * Etiqueta de origen del precio: «Yahoo · 10:32» si es real en vivo, o
 * «Ejemplo · sin conexión» si es el precio semilla. Nunca mezcla ambos.
 */
@Composable
fun PriceSourceLabel(
    display: DisplayPrice,
    liveQuote: LiveQuote?,
    modifier: Modifier = Modifier
) {
    val text = if (display.isLive && liveQuote != null) {
        "${display.sourceLabel} · ${formatQuoteTime(liveQuote.fetchedAtMillis)}"
    } else {
        display.sourceLabel
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = if (display.isLive) EmeraldBull
        else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

@Composable
fun MarketSegmentSelector(
    selected: MarketSegment,
    onSelect: (MarketSegment) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(13.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MarketSegment.entries.forEach { segment ->
            val isSelected = segment == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isSelected) AmberPrimary else Color.Transparent)
                    .clickable { onSelect(segment) }
                    .testTag("segment_${segment.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = segment.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Refined role-specific animated avatar:
 * - Idle: grounded and calm (zero jitter/wobble), crisp border & status dot.
 * - Working: smooth spring lift + soft breathing radial halo + rounded sweep ring
 *   and a subtle, role-specific inner overlay (scanner line, quant bars, shield pulse, or rising glow).
 * - Completed: smooth emerald status indicator.
 */
@Composable
fun AgentAvatar(
    agentId: AgentId,
    size: Dp = 56.dp,
    selected: Boolean = false,
    isWorking: Boolean = false,
    isCompleted: Boolean = false,
    showLabel: Boolean = true,
    showTaskText: Boolean = false,
    taskState: AgentTaskState = defaultTaskFor(agentId),
    onClick: (() -> Unit)? = null
) {
    val resId = agentDrawable(agentId)
    val accent = agentColor(agentId)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null

    val infinite = rememberInfiniteTransition(label = "agent_${agentId.code}")

    // Smooth transitions when entering/leaving active state (no abrupt snaps)
    val activeScale by animateFloatAsState(
        targetValue = when {
            isWorking -> 1.07f
            selected -> 1.02f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "scale_${agentId.code}"
    )

    val activeLiftDp by animateDpAsState(
        targetValue = if (isWorking) (-3).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "lift_${agentId.code}"
    )

    val overlayAlpha by animateFloatAsState(
        targetValue = if (isWorking) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "ov_alpha_${agentId.code}"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isWorking -> accent
            isCompleted -> EmeraldBull.copy(alpha = 0.85f)
            selected -> accent.copy(alpha = 0.70f)
            else -> accent.copy(alpha = 0.35f)
        },
        animationSpec = tween(durationMillis = 280),
        label = "border_${agentId.code}"
    )

    // Gentle, continuous animations used ONLY when working
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_${agentId.code}"
    )

    val ringSweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_${agentId.code}"
    )

    val glide by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glide_${agentId.code}"
    )

    val clickableModifier = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = clickableModifier
    ) {
        Box(
            modifier = Modifier.size(size + 12.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft radial glow + clean orbital arc while working
            Canvas(modifier = Modifier.size(size + 12.dp)) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseRadius = this.size.minDimension / 2f
                if (overlayAlpha > 0.01f) {
                    val glowRadius = baseRadius * (0.94f + 0.08f * pulse)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = (0.28f + 0.14f * pulse) * overlayAlpha),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = center
                    )

                    val strokeW = 2.4.dp.toPx()
                    drawArc(
                        color = accent.copy(alpha = 0.22f * overlayAlpha),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW * 0.7f)
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.95f * overlayAlpha),
                        startAngle = ringSweep,
                        sweepAngle = 92f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                } else if (isCompleted) {
                    drawCircle(
                        color = EmeraldBull.copy(alpha = 0.45f),
                        radius = baseRadius - 1.dp.toPx(),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = activeScale
                        scaleY = activeScale
                        translationY = activeLiftDp.toPx()
                    }
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0xFF14161A))
                    .border(
                        width = if (isWorking) 2.dp else 1.2.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(15.dp)
                    )
            ) {
                AsyncImage(
                    model = resId,
                    contentDescription = "Agente ${agentId.displayName} (${agentId.roleTitle})",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size)
                )

                // Subtle role-specific overlay only when working
                if (overlayAlpha > 0.01f) {
                    Canvas(modifier = Modifier.size(size)) {
                        when (agentId) {
                            AgentId.N -> {
                                // Smooth downward scanner beam with soft fade
                                val fade = kotlin.math.sin(glide * Math.PI).toFloat().coerceIn(0f, 1f)
                                val scanY = this.size.height * glide
                                val band = 12.dp.toPx()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            accent.copy(alpha = 0.48f * fade * overlayAlpha),
                                            Color.Transparent
                                        ),
                                        startY = scanY - band,
                                        endY = scanY + band
                                    ),
                                    topLeft = Offset(0f, scanY - band),
                                    size = Size(this.size.width, band * 2f)
                                )
                            }
                            AgentId.A -> {
                                // Clean 3-bar quant pulse at the bottom edge
                                val barW = this.size.width * 0.11f
                                val gap = this.size.width * 0.07f
                                val totalW = barW * 3f + gap * 2f
                                val startX = (this.size.width - totalW) / 2f
                                for (i in 0..2) {
                                    val phase = (glide + i * 0.33f) % 1f
                                    val hFactor = 0.10f + 0.20f * kotlin.math.sin(phase * Math.PI).toFloat()
                                    val barH = this.size.height * hFactor
                                    drawRoundRect(
                                        color = accent.copy(alpha = 0.90f * overlayAlpha),
                                        topLeft = Offset(startX + i * (barW + gap), this.size.height - barH - 4.dp.toPx()),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            }
                            AgentId.M -> {
                                // Calm protective shield vignette pulse (no shaking)
                                drawRect(
                                    color = accent.copy(alpha = (0.08f + 0.10f * pulse) * overlayAlpha)
                                )
                            }
                            AgentId.E -> {
                                // Soft ascending emerald glow wave
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            accent.copy(alpha = (0.14f + 0.14f * pulse) * overlayAlpha)
                                        ),
                                        startY = this.size.height * 0.35f,
                                        endY = this.size.height
                                    )
                                )
                            }
                        }
                    }
                }

                // Role micro-badge icon when working, crisp dot when idle/completed
                if (isWorking) {
                    val badgeIcon = when (agentId) {
                        AgentId.N -> Icons.Default.Search
                        AgentId.A -> Icons.Default.TrendingUp
                        AgentId.M -> Icons.Default.Shield
                        AgentId.E -> Icons.Default.TrendingUp
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xE60D0F13))
                            .border(1.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isCompleted) EmeraldBull else accent.copy(alpha = 0.85f))
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = agentId.code,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = if (showTaskText && isWorking) taskState.label else if (isCompleted) "Hecho" else agentShortLabel(agentId),
                style = MaterialTheme.typography.labelSmall,
                color = if (showTaskText && isWorking) accent else if (isCompleted) EmeraldBull else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun BrandLogoMark(size: Dp = 36.dp) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_launcher_icon) else null
    AsyncImage(
        model = R.drawable.img_launcher_icon,
        contentDescription = "Logo Trading Intelligence",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, AmberPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
    )
}

@Composable
fun FirebaseNoticeBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateBlueContainer)
            .border(1.dp, SlateBlueInfo.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "Aviso de IA",
            tint = SlateBlueInfo,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SubScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    leadingLogo: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Volver",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        if (leadingLogo != null) {
            leadingLogo()
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}
