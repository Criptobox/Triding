package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiProviderType
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Distinct, offline-safe vector brand emblems for every stock, ETF, crypto,
 * and new radar project so every asset row and detail card carries its recognizable mark.
 */
@Composable
fun AssetBrandLogo(
    symbol: String,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val key = symbol.uppercase()
    val cornerShape = if (key in setOf("BTC", "ETH", "SOL", "ORN", "NVY", "HCN")) CircleShape else RoundedCornerShape(12.dp)

    val bgBrush = when (key) {
        "NVDA" -> Brush.linearGradient(listOf(Color(0xFF1A2E0E), Color(0xFF0E180A)))
        "TSLA" -> Brush.linearGradient(listOf(Color(0xFF3A0F14), Color(0xFF1E080B)))
        "AAPL" -> Brush.linearGradient(listOf(Color(0xFF2B2F36), Color(0xFF15181D)))
        "MSFT" -> Brush.linearGradient(listOf(Color(0xFF1D2330), Color(0xFF10141C)))
        "SPY" -> Brush.linearGradient(listOf(Color(0xFF0D2B22), Color(0xFF071A15)))
        "QQQ" -> Brush.linearGradient(listOf(Color(0xFF112640), Color(0xFF0A1629)))
        "BTC" -> Brush.linearGradient(listOf(Color(0xFFF7931A), Color(0xFFD97706)))
        "ETH" -> Brush.linearGradient(listOf(Color(0xFF627EEA), Color(0xFF3B4CA8)))
        "SOL" -> Brush.linearGradient(listOf(Color(0xFF141821), Color(0xFF0D1017)))
        "ORN" -> Brush.linearGradient(listOf(Color(0xFF0F2B4D), Color(0xFF091A30)))
        "NVY" -> Brush.linearGradient(listOf(Color(0xFF3B240A), Color(0xFF1F1205)))
        "HCN" -> Brush.linearGradient(listOf(Color(0xFF3A1D0D), Color(0xFF1F0F06)))
        else -> Brush.linearGradient(listOf(Color(0xFF222732), Color(0xFF141820)))
    }

    val borderColor = when (key) {
        "NVDA" -> Color(0xFF76B900).copy(alpha = 0.65f)
        "TSLA" -> Color(0xFFE31937).copy(alpha = 0.65f)
        "AAPL" -> Color(0xFFD1D5DB).copy(alpha = 0.45f)
        "MSFT" -> Color(0xFF00A4EF).copy(alpha = 0.55f)
        "SPY" -> Color(0xFF10D97B).copy(alpha = 0.55f)
        "QQQ" -> Color(0xFF38BDF8).copy(alpha = 0.55f)
        "BTC" -> Color(0xFFFFC16B).copy(alpha = 0.7f)
        "ETH" -> Color(0xFFA5B4FC).copy(alpha = 0.7f)
        "SOL" -> Color(0xFF14F195).copy(alpha = 0.65f)
        "ORN" -> Color(0xFF38BDF8).copy(alpha = 0.65f)
        "NVY" -> Color(0xFFFBBF24).copy(alpha = 0.65f)
        "HCN" -> Color(0xFFFB923C).copy(alpha = 0.65f)
        else -> Color(0xFF4B5563).copy(alpha = 0.5f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(cornerShape)
            .background(bgBrush)
            .border(1.2.dp, borderColor, cornerShape),
        contentAlignment = Alignment.Center
    ) {
        when (key) {
            "NVDA" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.18f)) {
                val w = this.size.width
                val h = this.size.height
                val green = Color(0xFF76B900)
                val eyeOuter = Path().apply {
                    moveTo(0f, h * 0.52f)
                    cubicTo(w * 0.25f, h * 0.08f, w * 0.85f, h * 0.12f, w, h * 0.48f)
                    cubicTo(w * 0.78f, h * 0.86f, w * 0.22f, h * 0.88f, 0f, h * 0.52f)
                    close()
                }
                drawPath(eyeOuter, color = green, style = Stroke(width = w * 0.13f))
                val spiral = Path().apply {
                    moveTo(w * 0.25f, h * 0.52f)
                    cubicTo(w * 0.36f, h * 0.28f, w * 0.72f, h * 0.30f, w * 0.74f, h * 0.54f)
                    cubicTo(w * 0.75f, h * 0.68f, w * 0.52f, h * 0.72f, w * 0.48f, h * 0.54f)
                }
                drawPath(spiral, color = green, style = Stroke(width = w * 0.11f, cap = StrokeCap.Round))
            }

            "TSLA" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.20f)) {
                val w = this.size.width
                val h = this.size.height
                val red = Color(0xFFE31937)
                // Top curved wing
                val topArc = Path().apply {
                    moveTo(0f, h * 0.22f)
                    quadraticTo(w * 0.5f, h * 0.02f, w, h * 0.22f)
                }
                drawPath(topArc, color = red, style = Stroke(width = w * 0.11f, cap = StrokeCap.Round))
                // Sleek T body
                val tPath = Path().apply {
                    moveTo(w * 0.10f, h * 0.36f)
                    quadraticTo(w * 0.5f, h * 0.22f, w * 0.90f, h * 0.36f)
                    lineTo(w * 0.72f, h * 0.45f)
                    lineTo(w * 0.58f, h * 0.40f)
                    lineTo(w * 0.50f, h * 0.96f)
                    lineTo(w * 0.42f, h * 0.40f)
                    lineTo(w * 0.28f, h * 0.45f)
                    close()
                }
                drawPath(tPath, color = red)
            }

            "AAPL" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.21f)) {
                val w = this.size.width
                val h = this.size.height
                val silver = Color(0xFFE5E7EB)
                // Leaf
                val leaf = Path().apply {
                    moveTo(w * 0.52f, h * 0.22f)
                    quadraticTo(w * 0.58f, h * 0.02f, w * 0.74f, h * 0.04f)
                    quadraticTo(w * 0.72f, h * 0.20f, w * 0.52f, h * 0.22f)
                    close()
                }
                drawPath(leaf, color = silver)
                // Apple silhouette
                drawCircle(color = silver, radius = w * 0.29f, center = Offset(w * 0.36f, h * 0.54f))
                drawCircle(color = silver, radius = w * 0.29f, center = Offset(w * 0.64f, h * 0.54f))
                drawOval(color = silver, topLeft = Offset(w * 0.18f, h * 0.50f), size = Size(w * 0.64f, h * 0.46f))
                // Subtle bite cutout matching background
                drawCircle(color = Color(0xFF1A1D22), radius = w * 0.17f, center = Offset(w * 0.93f, h * 0.52f))
            }

            "MSFT" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.23f)) {
                val w = this.size.width
                val gap = w * 0.09f
                val cell = (w - gap) / 2f
                drawRoundRect(Color(0xFFF25022), Offset(0f, 0f), Size(cell, cell), CornerRadius(2f, 2f))
                drawRoundRect(Color(0xFF7FBA00), Offset(cell + gap, 0f), Size(cell, cell), CornerRadius(2f, 2f))
                drawRoundRect(Color(0xFF00A4EF), Offset(0f, cell + gap), Size(cell, cell), CornerRadius(2f, 2f))
                drawRoundRect(Color(0xFFFFB900), Offset(cell + gap, cell + gap), Size(cell, cell), CornerRadius(2f, 2f))
            }

            "SPY" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.20f)) {
                val w = this.size.width
                val h = this.size.height
                // Rising S&P 500 bars inside shield frame
                val emerald = Color(0xFF10D97B)
                val gold = Color(0xFFF59E0B)
                drawRoundRect(emerald, Offset(w * 0.06f, h * 0.62f), Size(w * 0.22f, h * 0.30f), CornerRadius(3f, 3f))
                drawRoundRect(emerald, Offset(w * 0.38f, h * 0.40f), Size(w * 0.22f, h * 0.52f), CornerRadius(3f, 3f))
                drawRoundRect(gold, Offset(w * 0.70f, h * 0.18f), Size(w * 0.22f, h * 0.74f), CornerRadius(3f, 3f))
            }

            "QQQ" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.20f)) {
                val w = this.size.width
                val h = this.size.height
                val cyan = Color(0xFF38BDF8)
                drawCircle(color = cyan, radius = w * 0.36f, center = Offset(w * 0.48f, h * 0.46f), style = Stroke(width = w * 0.16f))
                drawLine(color = Color(0xFF818CF8), start = Offset(w * 0.58f, h * 0.60f), end = Offset(w * 0.90f, h * 0.90f), strokeWidth = w * 0.16f, cap = StrokeCap.Round)
            }

            "BTC" -> Text(
                text = "₿",
                color = Color.White,
                fontSize = (size.value * 0.52f).sp,
                fontWeight = FontWeight.ExtraBold
            )

            "ETH" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.20f)) {
                val w = this.size.width
                val h = this.size.height
                val top = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(w * 0.86f, h * 0.52f)
                    lineTo(w * 0.5f, h * 0.66f)
                    lineTo(w * 0.14f, h * 0.52f)
                    close()
                }
                val bottom = Path().apply {
                    moveTo(w * 0.5f, h * 0.74f)
                    lineTo(w * 0.84f, h * 0.59f)
                    lineTo(w * 0.5f, h)
                    lineTo(w * 0.16f, h * 0.59f)
                    close()
                }
                drawPath(top, color = Color.White.copy(alpha = 0.96f))
                drawPath(bottom, color = Color.White.copy(alpha = 0.78f))
            }

            "SOL" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.21f)) {
                val w = this.size.width
                val h = this.size.height
                val solGrad = Brush.horizontalGradient(listOf(Color(0xFF00FFA3), Color(0xFF03E1FF), Color(0xFFDC1FFF)))
                for (i in 0..2) {
                    val y = h * (0.14f + i * 0.29f)
                    val slant = if (i == 1) -w * 0.10f else w * 0.10f
                    val p = Path().apply {
                        moveTo(w * 0.16f + slant.coerceAtLeast(0f), y)
                        lineTo(w * 0.92f + slant.coerceAtMost(0f), y)
                        lineTo(w * 0.84f - slant.coerceAtLeast(0f), y + h * 0.18f)
                        lineTo(w * 0.08f - slant.coerceAtMost(0f), y + h * 0.18f)
                        close()
                    }
                    drawPath(p, brush = solGrad)
                }
            }

            "ORN" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.20f)) {
                val w = this.size.width
                val c = Offset(w / 2f, w / 2f)
                drawCircle(color = Color(0xFF38BDF8), radius = w * 0.36f, center = c, style = Stroke(width = w * 0.12f))
                drawCircle(color = Color(0xFF7DD3FC), radius = w * 0.14f, center = c)
                drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.80f, w * 0.24f))
            }

            "NVY" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.20f)) {
                val w = this.size.width
                val diamond = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(w * 0.92f, w * 0.5f)
                    lineTo(w * 0.5f, w)
                    lineTo(w * 0.08f, w * 0.5f)
                    close()
                }
                drawPath(diamond, color = Color(0xFFFBBF24), style = Stroke(width = w * 0.14f))
                drawCircle(color = Color(0xFFFDE68A), radius = w * 0.15f, center = Offset(w * 0.5f, w * 0.5f))
            }

            "HCN" -> Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.20f)) {
                val w = this.size.width
                val c = Offset(w / 2f, w / 2f)
                val sun = Color(0xFFFB923C)
                drawCircle(color = sun, radius = w * 0.22f, center = c)
                for (angle in 0 until 360 step 60) {
                    val rad = Math.toRadians(angle.toDouble())
                    val sx = (c.x + kotlin.math.cos(rad) * w * 0.31f).toFloat()
                    val sy = (c.y + kotlin.math.sin(rad) * w * 0.31f).toFloat()
                    val ex = (c.x + kotlin.math.cos(rad) * w * 0.45f).toFloat()
                    val ey = (c.y + kotlin.math.sin(rad) * w * 0.45f).toFloat()
                    drawLine(sun, Offset(sx, sy), Offset(ex, ey), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                }
            }

            else -> Text(
                text = key.take(2),
                color = Color.White,
                fontFamily = JetBrainsMonoFamily,
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}


/**
 * Offline vector brand emblems for each supported AI provider
 * so Settings chips and status cards display recognizable logos with zero network calls.
 */
@Composable
fun AiProviderLogo(
    providerType: AiProviderType,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (providerType) {
            AiProviderType.GEMINI -> {
                val star = Path().apply {
                    moveTo(w * 0.5f, h * 0.06f)
                    quadraticTo(w * 0.56f, h * 0.44f, w * 0.94f, h * 0.5f)
                    quadraticTo(w * 0.56f, h * 0.56f, w * 0.5f, h * 0.94f)
                    quadraticTo(w * 0.44f, h * 0.56f, w * 0.06f, h * 0.5f)
                    quadraticTo(w * 0.44f, h * 0.44f, w * 0.5f, h * 0.06f)
                    close()
                }
                drawPath(
                    path = star,
                    brush = Brush.linearGradient(listOf(Color(0xFF4B8DFF), Color(0xFFA855F7)))
                )
            }
            AiProviderType.OPENROUTER -> {
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.80f)
                    lineTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.84f, h * 0.80f)
                }
                drawPath(path, Color(0xFFF59E0B), style = Stroke(width = w * 0.13f, cap = StrokeCap.Round))
                drawLine(Color(0xFFF59E0B), Offset(w * 0.30f, h * 0.58f), Offset(w * 0.70f, h * 0.58f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
            }
            AiProviderType.GROQ -> {
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.08f)
                    lineTo(w * 0.18f, h * 0.56f)
                    lineTo(w * 0.48f, h * 0.56f)
                    lineTo(w * 0.42f, h * 0.92f)
                    lineTo(w * 0.82f, h * 0.44f)
                    lineTo(w * 0.52f, h * 0.44f)
                    close()
                }
                drawPath(bolt, Color(0xFFF97316))
            }
            AiProviderType.OPENCODE_ZEN -> {
                drawCircle(Color(0xFF38BDF8), radius = w * 0.38f, style = Stroke(width = w * 0.13f))
                drawLine(Color(0xFF38BDF8), Offset(w * 0.30f, h * 0.50f), Offset(w * 0.70f, h * 0.50f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
            }
            AiProviderType.CEREBRAS -> {
                drawArc(Color(0xFFFF5263), startAngle = 20f, sweepAngle = 300f, useCenter = false, style = Stroke(width = w * 0.13f, cap = StrokeCap.Round))
                drawCircle(Color(0xFFFF5263), radius = w * 0.16f)
            }
            AiProviderType.NVIDIA -> {
                val eye = Path().apply {
                    moveTo(w * 0.10f, h * 0.52f)
                    cubicTo(w * 0.30f, h * 0.16f, w * 0.70f, h * 0.16f, w * 0.90f, h * 0.52f)
                    cubicTo(w * 0.70f, h * 0.84f, w * 0.30f, h * 0.84f, w * 0.10f, h * 0.52f)
                    close()
                }
                drawPath(eye, Color(0xFF84CC16), style = Stroke(width = w * 0.12f))
                drawCircle(Color(0xFF84CC16), radius = w * 0.14f)
            }
            AiProviderType.CUSTOM -> {
                drawCircle(Color(0xFFA78BFA), radius = w * 0.18f)
                drawLine(Color(0xFFA78BFA), Offset(w * 0.5f, h * 0.10f), Offset(w * 0.5f, h * 0.28f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(Color(0xFFA78BFA), Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h * 0.90f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(Color(0xFFA78BFA), Offset(w * 0.10f, h * 0.5f), Offset(w * 0.28f, h * 0.5f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(Color(0xFFA78BFA), Offset(w * 0.72f, h * 0.5f), Offset(w * 0.90f, h * 0.5f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
            }
        }
    }
}
