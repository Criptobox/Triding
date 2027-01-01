package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CandlePoint
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.SlateBlueInfo
import kotlin.math.max
import kotlin.math.min

@Composable
fun SparklineChart(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    fillGradient: Boolean = true,
    strokeWidth: Dp = 2.dp
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minVal = values.minOrNull() ?: 0.0
        val maxVal = values.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

        val padY = size.height * 0.12f
        val usableH = size.height - padY * 2f
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        values.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalized = ((value - minVal) / range).toFloat()
            val y = padY + (1f - normalized) * usableH
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        if (fillGradient) {
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                )
            )
        }
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun DualEquityChart(
    strategyCurve: List<Double>,
    benchmarkCurve: List<Double>,
    modifier: Modifier = Modifier,
    secondaryCurve: List<Double>? = null,
    secondaryColor: Color = AmberPrimary,
    tertiaryCurve: List<Double>? = null,
    tertiaryColor: Color = Color(0xFFEC4899)
) {
    Canvas(modifier = modifier) {
        if (strategyCurve.size < 2) return@Canvas
        val allValues = buildList {
            addAll(strategyCurve)
            addAll(benchmarkCurve)
            secondaryCurve?.let { addAll(it) }
            tertiaryCurve?.let { addAll(it) }
        }
        val minVal = allValues.minOrNull() ?: 0.0
        val maxVal = allValues.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

        val padY = size.height * 0.10f
        val usableH = size.height - padY * 2f

        for (i in 0..3) {
            val gy = padY + (usableH / 3f) * i
            drawLine(
                color = ObsidianBorder.copy(alpha = 0.65f),
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )
        }

        fun drawCurve(values: List<Double>, color: Color, fill: Boolean, dashed: Boolean, widthDp: Float = 2.4f) {
            val stepX = size.width / (values.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, value ->
                val x = idx * stepX
                val y = padY + (1f - ((value - minVal) / range).toFloat()) * usableH
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            if (fill) {
                fillPath.lineTo(size.width, size.height)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent))
                )
            }
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(
                    width = widthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                )
            )
        }

        if (benchmarkCurve.size >= 2) {
            drawCurve(benchmarkCurve, SlateBlueInfo.copy(alpha = 0.65f), fill = false, dashed = true, widthDp = 1.5f)
        }
        tertiaryCurve?.takeIf { it.size >= 2 }?.let {
            drawCurve(it, tertiaryColor, fill = false, dashed = false, widthDp = 2.0f)
        }
        secondaryCurve?.takeIf { it.size >= 2 }?.let {
            drawCurve(it, secondaryColor, fill = false, dashed = false, widthDp = 2.0f)
        }
        drawCurve(strategyCurve, EmeraldBull, fill = secondaryCurve == null, dashed = false, widthDp = 2.5f)
    }
}

/**
 * Interactive Candlestick Chart: tap or drag horizontally to scrub candles
 * and inspect live OHLCV values with a crosshair reticle.
 */
@Composable
fun CandlestickChart(
    candles: List<CandlePoint>,
    supportLevel: Double,
    resistanceLevel: Double,
    modifier: Modifier = Modifier,
    onSelectedCandleChange: ((CandlePoint?) -> Unit)? = null
) {
    var selectedIdx by remember(candles) { mutableStateOf<Int?>(null) }

    fun updateSelection(x: Float, widthPx: Float) {
        if (candles.isEmpty() || widthPx <= 0f) return
        val idx = ((x / widthPx) * candles.size).toInt().coerceIn(0, candles.lastIndex)
        selectedIdx = idx
        onSelectedCandleChange?.invoke(candles[idx])
    }

    Canvas(
        modifier = modifier
            .pointerInput(candles) {
                detectTapGestures { offset ->
                    val idx = ((offset.x / size.width.toFloat()) * candles.size).toInt().coerceIn(0, candles.lastIndex)
                    val next = if (selectedIdx == idx) null else idx
                    selectedIdx = next
                    onSelectedCandleChange?.invoke(next?.let { candles[it] })
                }
            }
            .pointerInput(candles) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> updateSelection(offset.x, size.width.toFloat()) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        updateSelection(change.position.x, size.width.toFloat())
                    }
                )
            }
    ) {
        if (candles.isEmpty()) return@Canvas
        val minVal = min(candles.minOf { it.low }, supportLevel) * 0.996
        val maxVal = max(candles.maxOf { it.high }, resistanceLevel) * 1.004
        val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

        val chartHeight = size.height * 0.80f
        val volTop = size.height * 0.84f
        val volHeight = size.height * 0.14f
        val maxVol = candles.maxOf { it.volume }.coerceAtLeast(1.0)

        fun yForPrice(p: Double): Float =
            ((1.0 - (p - minVal) / range).toFloat() * chartHeight).coerceIn(0f, chartHeight)

        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        drawLine(
            color = AmberPrimary.copy(alpha = 0.55f),
            start = Offset(0f, yForPrice(resistanceLevel)),
            end = Offset(size.width, yForPrice(resistanceLevel)),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dash
        )
        drawLine(
            color = EmeraldBull.copy(alpha = 0.55f),
            start = Offset(0f, yForPrice(supportLevel)),
            end = Offset(size.width, yForPrice(supportLevel)),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dash
        )

        val slotW = size.width / candles.size
        val bodyW = (slotW * 0.60f).coerceAtLeast(3.dp.toPx())

        candles.forEachIndexed { idx, candle ->
            val centerX = slotW * idx + slotW / 2f
            val isBull = candle.close >= candle.open
            val isSelected = idx == selectedIdx
            val baseColor = if (isBull) EmeraldBull else CoralBear
            val color = if (selectedIdx == null || isSelected) baseColor else baseColor.copy(alpha = 0.42f)

            drawLine(
                color = color,
                start = Offset(centerX, yForPrice(candle.high)),
                end = Offset(centerX, yForPrice(candle.low)),
                strokeWidth = if (isSelected) 2.2.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            val top = yForPrice(max(candle.open, candle.close))
            val bottom = yForPrice(min(candle.open, candle.close))
            val rectH = max(bottom - top, 2.dp.toPx())
            drawRoundRect(
                color = color,
                topLeft = Offset(centerX - bodyW / 2f, top),
                size = Size(bodyW, rectH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )

            val barH = ((candle.volume / maxVol).toFloat() * volHeight).coerceAtLeast(2.dp.toPx())
            drawRect(
                color = color.copy(alpha = if (isSelected) 0.75f else 0.32f),
                topLeft = Offset(centerX - bodyW / 2f, volTop + (volHeight - barH)),
                size = Size(bodyW, barH)
            )
        }

        // Crosshair reticle for scrubbed candle
        selectedIdx?.let { idx ->
            val candle = candles[idx]
            val cx = slotW * idx + slotW / 2f
            val cy = yForPrice(candle.close)
            drawLine(
                color = AmberPrimary.copy(alpha = 0.7f),
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
            drawLine(
                color = AmberPrimary.copy(alpha = 0.7f),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
            drawCircle(color = AmberPrimary, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

@Composable
fun AccuracyDrawdownChart(
    hitRates: List<Double>,
    drawdowns: List<Double>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (hitRates.size < 2) return@Canvas
        val stepX = size.width / (hitRates.size - 1).coerceAtLeast(1)

        // Midline 50%
        drawLine(
            color = ObsidianBorder,
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )

        val hitPath = Path()
        hitRates.forEachIndexed { i, pct ->
            val x = i * stepX
            val y = size.height * (1f - (pct / 100.0).toFloat().coerceIn(0f, 1f))
            if (i == 0) hitPath.moveTo(x, y) else hitPath.lineTo(x, y)
        }
        drawPath(hitPath, color = EmeraldBull, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))

        val ddPath = Path()
        drawdowns.forEachIndexed { i, dd ->
            val x = i * stepX
            val y = size.height * (dd / 25.0).toFloat().coerceIn(0f, 0.95f)
            if (i == 0) ddPath.moveTo(x, y) else ddPath.lineTo(x, y)
        }
        drawPath(ddPath, color = CoralBear, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun ScenarioDonutChart(
    bullishPct: Int,
    bearishPct: Int,
    sidewaysPct: Int,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 16.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val total = (bullishPct + bearishPct + sidewaysPct).coerceAtLeast(1).toFloat()
            val gap = 4f

            val bullSweep = (bullishPct / total) * 360f - gap
            val bearSweep = (bearishPct / total) * 360f - gap
            val sideSweep = (sidewaysPct / total) * 360f - gap

            var startAngle = -90f
            drawArc(
                color = EmeraldBull,
                startAngle = startAngle,
                sweepAngle = bullSweep.coerceAtLeast(2f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            startAngle += (bullishPct / total) * 360f

            drawArc(
                color = CoralBear,
                startAngle = startAngle,
                sweepAngle = bearSweep.coerceAtLeast(2f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            startAngle += (bearishPct / total) * 360f

            drawArc(
                color = Color(0xFF4B5563),
                startAngle = startAngle,
                sweepAngle = sideSweep.coerceAtLeast(2f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        centerContent()
    }
}

@Composable
fun ExposureGauge(
    exposurePct: Double,
    limitPct: Double,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 15.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val sweepTotal = 220f
            val start = 160f

            drawArc(
                color = ObsidianBorder,
                startAngle = start,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val ratio = (exposurePct / limitPct.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
            val color = when {
                ratio >= 0.85f -> CoralBear
                ratio >= 0.60f -> AmberPrimary
                else -> EmeraldBull
            }

            drawArc(
                color = color,
                startAngle = start,
                sweepAngle = sweepTotal * ratio,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        centerContent()
    }
}
