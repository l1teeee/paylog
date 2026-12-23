package com.personal.paylog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.personal.paylog.ui.theme.Palette
import kotlin.math.roundToInt
import kotlin.random.Random

object TicketShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = with(density) {
        val desiredWidth = 10.dp.toPx()
        val toothHeight = 6.dp.toPx().coerceAtMost(size.height / 2f)
        val count = (size.width / desiredWidth).roundToInt().coerceAtLeast(1)
        val step = size.width / count
        val halfStep = step / 2f
        val path = Path().apply {
            moveTo(0f, toothHeight)
            for (index in 0 until count) {
                lineTo(index * step + halfStep, 0f)
                lineTo((index + 1) * step, toothHeight)
            }
            lineTo(size.width, size.height - toothHeight)
            for (index in count - 1 downTo 0) {
                lineTo(index * step + halfStep, size.height)
                lineTo(index * step, size.height - toothHeight)
            }
            close()
        }
        Outline.Generic(path)
    }
}

@Composable
fun TicketPaper(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(TicketShape)
            .background(Palette.Paper)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        content = content,
    )
}

@Composable
fun TicketDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        val dash = 4.dp.toPx()
        drawLine(
            color = Palette.OnPastelSecondary.copy(alpha = 0.5f),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f),
        )
    }
}

@Composable
fun TicketBarcode(
    seed: Long,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
    ) {
        val random = Random(seed)
        val unit = 1.dp.toPx()
        var x = 0f
        var drawBar = true
        while (x < size.width) {
            val width = random.nextInt(1, 4) * unit
            if (drawBar && x + width <= size.width) {
                drawRect(
                    color = Palette.OnPastel,
                    topLeft = Offset(x, 0f),
                    size = Size(width, size.height),
                )
            }
            x += width
            drawBar = !drawBar
        }
    }
}
