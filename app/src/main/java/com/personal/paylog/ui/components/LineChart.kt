package com.personal.paylog.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.paylog.ui.theme.Palette
import kotlin.math.abs
import kotlin.math.roundToInt

data class ChartPoint(val value: Long, val valueLabel: String, val timeLabel: String)

private const val AXIS_STEPS = 5
private const val ENTRY_DURATION_MS = 600

private val AxisLabelStyle = TextStyle(
    fontSize = 10.sp,
    color = Palette.TextSecondary,
)

private val TooltipValueStyle = TextStyle(
    fontSize = 13.sp,
    fontWeight = FontWeight.W500,
    color = Palette.OnPastel,
)

private val TooltipTimeStyle = TextStyle(
    fontSize = 10.sp,
    color = Palette.OnPastelSecondary,
)

private class AxisData(
    val allZero: Boolean,
    val maxAxisValue: Long,
    val labels: List<TextLayoutResult?>,
    val maxLabelWidth: Int,
    val labelHalfHeight: Float,
)

private class TooltipLayouts(
    val value: TextLayoutResult,
    val time: TextLayoutResult,
)

private class PlotBounds(
    var left: Float = 0f,
    var right: Float = 0f,
)

@Composable
fun LineChart(
    points: List<ChartPoint>,
    formatAxisValue: (Long) -> String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) {
        Spacer(modifier = modifier.semantics { this.contentDescription = contentDescription })
        return
    }

    val textMeasurer = rememberTextMeasurer()
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val revealProgress = remember { Animatable(0f) }
    val plotBounds = remember { PlotBounds() }

    LaunchedEffect(points) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = ENTRY_DURATION_MS, easing = FastOutSlowInEasing),
        )
    }

    val axisData = remember(points, formatAxisValue, textMeasurer) {
        val maxValue = points.maxOf { it.value.coerceAtLeast(0L) }
        val allZero = maxValue == 0L
        val step = if (allZero) 0L else axisStep(maxValue)
        val labels = List(AXIS_STEPS + 1) { index ->
            if (allZero && index > 0) {
                null
            } else {
                textMeasurer.measure(formatAxisValue(step * index), style = AxisLabelStyle)
            }
        }
        val measured = labels.filterNotNull()
        AxisData(
            allZero = allZero,
            maxAxisValue = step * AXIS_STEPS,
            labels = labels,
            maxLabelWidth = measured.maxOfOrNull { it.size.width } ?: 0,
            labelHalfHeight = (measured.maxOfOrNull { it.size.height } ?: 0) / 2f,
        )
    }

    val tooltipLayouts = remember(points, selectedIndex, textMeasurer) {
        val point = selectedIndex?.let { points.getOrNull(it) } ?: return@remember null
        TooltipLayouts(
            value = textMeasurer.measure(point.valueLabel, style = TooltipValueStyle),
            time = textMeasurer.measure(point.timeLabel, style = TooltipTimeStyle),
        )
    }

    Spacer(
        modifier = modifier
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(points) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchSlop = viewConfiguration.touchSlop
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!change.isConsumed) {
                                val index = nearestIndex(
                                    x = change.position.x,
                                    plotLeft = plotBounds.left,
                                    plotRight = plotBounds.right,
                                    count = points.size,
                                )
                                selectedIndex = if (selectedIndex == index) null else index
                            }
                            break
                        }
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (abs(dy) > touchSlop && abs(dy) > abs(dx)) {
                            break
                        }
                        if (abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                            change.consume()
                            selectedIndex = nearestIndex(
                                x = change.position.x,
                                plotLeft = plotBounds.left,
                                plotRight = plotBounds.right,
                                count = points.size,
                            )
                            while (true) {
                                val dragEvent = awaitPointerEvent()
                                val dragChange = dragEvent.changes.firstOrNull { it.id == down.id } ?: break
                                if (!dragChange.pressed) break
                                dragChange.consume()
                                selectedIndex = nearestIndex(
                                    x = dragChange.position.x,
                                    plotLeft = plotBounds.left,
                                    plotRight = plotBounds.right,
                                    count = points.size,
                                )
                            }
                            break
                        }
                    }
                }
            }
            .drawWithCache {
                val gridStrokeWidth = 1.dp.toPx()
                val gridDashEffect = PathEffect.dashPathEffect(
                    floatArrayOf(3.dp.toPx(), 4.dp.toPx()),
                    0f,
                )
                val lineStrokeWidth = 2.dp.toPx()
                val lineStroke = Stroke(
                    width = lineStrokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val singlePointRadius = 4.dp.toPx()
                val selectedDotRadius = 5.dp.toPx()
                val selectedInnerDotRadius = 2.5.dp.toPx()

                val plotLeft = axisData.maxLabelWidth + 8.dp.toPx()
                val plotRight = (size.width - selectedDotRadius).coerceAtLeast(plotLeft)
                val plotWidth = (plotRight - plotLeft).coerceAtLeast(0f)
                val verticalPad = maxOf(axisData.labelHalfHeight, selectedDotRadius)
                val plotTop = verticalPad
                val plotBottom = (size.height - verticalPad).coerceAtLeast(plotTop)
                val plotHeight = (plotBottom - plotTop).coerceAtLeast(0f)

                plotBounds.left = plotLeft
                plotBounds.right = plotRight

                val offsets = List(points.size) { index ->
                    val x = if (points.size == 1) {
                        plotLeft + plotWidth / 2f
                    } else {
                        plotLeft + plotWidth * index / (points.size - 1)
                    }
                    val y = if (axisData.allZero) {
                        plotBottom
                    } else {
                        val value = points[index].value.coerceAtLeast(0L)
                        plotBottom - (value.toFloat() / axisData.maxAxisValue.toFloat()) * plotHeight
                    }
                    Offset(x, y)
                }

                val linePath = if (offsets.size > 1) buildSmoothPath(offsets) else null
                val singlePoint = if (offsets.size == 1) offsets[0] else null

                onDrawBehind {
                    drawGrid(
                        labels = axisData.labels,
                        plotLeft = plotLeft,
                        plotRight = plotRight,
                        plotTop = plotTop,
                        plotBottom = plotBottom,
                        strokeWidth = gridStrokeWidth,
                        dashEffect = gridDashEffect,
                    )

                    val selectedPoint = selectedIndex?.let { offsets.getOrNull(it) }
                    if (selectedPoint != null) {
                        drawSelectionColumn(
                            point = selectedPoint,
                            plotBottom = plotBottom,
                        )
                    }

                    val progress = revealProgress.value
                    if (progress > 0f) {
                        val clipLeft = if (progress >= 1f) 0f else plotLeft - lineStrokeWidth / 2f
                        val clipRight = if (progress >= 1f) size.width else plotLeft + plotWidth * progress
                        clipRect(left = clipLeft, top = 0f, right = clipRight, bottom = size.height) {
                            drawLineSeries(
                                linePath = linePath,
                                singlePoint = singlePoint,
                                lineStroke = lineStroke,
                                singlePointRadius = singlePointRadius,
                            )
                        }
                    }

                    if (selectedPoint != null) {
                        drawSelectionDot(
                            point = selectedPoint,
                            outerRadius = selectedDotRadius,
                            innerRadius = selectedInnerDotRadius,
                        )
                        if (tooltipLayouts != null) {
                            drawTooltip(
                                point = selectedPoint,
                                layouts = tooltipLayouts,
                                dotRadius = selectedDotRadius,
                            )
                        }
                    }
                }
            },
    )
}

private fun axisStep(maxValue: Long): Long {
    if (maxValue <= 0L) return 1L
    val minStep = maxValue / AXIS_STEPS + if (maxValue % AXIS_STEPS != 0L) 1L else 0L
    var power = 1L
    while (power <= minStep / 10L) {
        power *= 10L
    }
    val candidates = if (power >= 10L) {
        longArrayOf(power, power * 2L, (power / 2L) * 5L, power * 5L)
    } else {
        longArrayOf(1L, 2L, 5L)
    }
    for (candidate in candidates) {
        if (candidate >= minStep) return candidate
    }
    return power * 10L
}

private fun nearestIndex(x: Float, plotLeft: Float, plotRight: Float, count: Int): Int {
    if (count <= 1) return 0
    val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
    val fraction = ((x - plotLeft) / plotWidth).coerceIn(0f, 1f)
    return (fraction * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private fun buildSmoothPath(offsets: List<Offset>): Path {
    val path = Path()
    val first = offsets.first()
    path.moveTo(first.x, first.y)
    for (i in 1 until offsets.size) {
        val prev = offsets[i - 1]
        val curr = offsets[i]
        val midX = (prev.x + curr.x) / 2f
        path.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
    }
    return path
}

private fun DrawScope.drawGrid(
    labels: List<TextLayoutResult?>,
    plotLeft: Float,
    plotRight: Float,
    plotTop: Float,
    plotBottom: Float,
    strokeWidth: Float,
    dashEffect: PathEffect,
) {
    val plotHeight = plotBottom - plotTop
    for (i in 0..AXIS_STEPS) {
        val y = plotBottom - (plotHeight * i / AXIS_STEPS)
        drawLine(
            color = Palette.GridLine,
            start = Offset(plotLeft, y),
            end = Offset(plotRight, y),
            strokeWidth = strokeWidth,
            pathEffect = dashEffect,
        )
        val label = labels[i]
        if (label != null) {
            drawText(
                textLayoutResult = label,
                topLeft = Offset(0f, y - label.size.height / 2f),
            )
        }
    }
}

private fun DrawScope.drawLineSeries(
    linePath: Path?,
    singlePoint: Offset?,
    lineStroke: Stroke,
    singlePointRadius: Float,
) {
    if (linePath != null) {
        drawPath(
            path = linePath,
            color = Palette.TextPrimary,
            style = lineStroke,
        )
    } else if (singlePoint != null) {
        drawCircle(
            color = Palette.TextPrimary,
            radius = singlePointRadius,
            center = singlePoint,
        )
    }
}

private fun DrawScope.drawSelectionColumn(
    point: Offset,
    plotBottom: Float,
) {
    val columnHeight = (plotBottom - point.y).coerceAtLeast(0f)
    if (columnHeight <= 0f) return
    val columnWidth = 16.dp.toPx()
    val cornerRadius = 4.dp.toPx()
    drawRoundRect(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(point.x - columnWidth / 2f, point.y),
        size = Size(columnWidth, columnHeight),
        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
    )
}

private fun DrawScope.drawSelectionDot(
    point: Offset,
    outerRadius: Float,
    innerRadius: Float,
) {
    drawCircle(
        color = Palette.TextPrimary,
        radius = outerRadius,
        center = point,
    )
    drawCircle(
        color = Palette.Background,
        radius = innerRadius,
        center = point,
    )
}

private fun DrawScope.drawTooltip(
    point: Offset,
    layouts: TooltipLayouts,
    dotRadius: Float,
) {
    val paddingH = 10.dp.toPx()
    val paddingV = 6.dp.toPx()
    val lineGap = 2.dp.toPx()
    val cornerRadius = 8.dp.toPx()
    val margin = 8.dp.toPx()

    val hasTime = layouts.time.layoutInput.text.isNotEmpty()
    val contentWidth = maxOf(layouts.value.size.width, if (hasTime) layouts.time.size.width else 0)
    val contentHeight = layouts.value.size.height + if (hasTime) lineGap + layouts.time.size.height else 0f

    val boxWidth = contentWidth + paddingH * 2f
    val boxHeight = contentHeight + paddingV * 2f

    val aboveTop = point.y - dotRadius - margin - boxHeight
    val boxTop = if (aboveTop >= 0f) {
        aboveTop
    } else {
        (point.y + dotRadius + margin).coerceAtMost((size.height - boxHeight).coerceAtLeast(0f))
    }
    val boxLeft = (point.x - boxWidth / 2f).coerceIn(0f, (size.width - boxWidth).coerceAtLeast(0f))

    drawRoundRect(
        color = Palette.Tooltip,
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
    )

    val valueX = boxLeft + (boxWidth - layouts.value.size.width) / 2f
    val valueY = boxTop + paddingV
    drawText(
        textLayoutResult = layouts.value,
        topLeft = Offset(valueX, valueY),
    )
    if (hasTime) {
        val timeX = boxLeft + (boxWidth - layouts.time.size.width) / 2f
        val timeY = valueY + layouts.value.size.height + lineGap
        drawText(
            textLayoutResult = layouts.time,
            topLeft = Offset(timeX, timeY),
        )
    }
}
