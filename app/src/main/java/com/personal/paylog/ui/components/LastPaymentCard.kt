package com.personal.paylog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii

private class NotchedCardShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cornerRadiusPx = with(density) { Radii.Card.toPx() }
        val notchRadiusPx = with(density) { 14.dp.toPx() }
        val centerX = size.width / 2f

        val cardPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(cornerRadiusPx),
                ),
            )
        }
        val notchesPath = Path().apply {
            addOval(
                Rect(
                    left = centerX - notchRadiusPx,
                    top = -notchRadiusPx,
                    right = centerX + notchRadiusPx,
                    bottom = notchRadiusPx,
                ),
            )
            addOval(
                Rect(
                    left = centerX - notchRadiusPx,
                    top = size.height - notchRadiusPx,
                    right = centerX + notchRadiusPx,
                    bottom = size.height + notchRadiusPx,
                ),
            )
        }
        return Outline.Generic(
            Path.combine(PathOperation.Difference, cardPath, notchesPath),
        )
    }
}

private val LastPaymentShape = NotchedCardShape()

@Composable
fun LastPaymentCard(
    amount: String,
    merchant: String,
    card: String,
    time: String,
    date: String,
    source: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryValueStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 24.sp,
        fontWeight = FontWeight.W300,
    )
    // Long amounts (COP, ARS) and "p. m." times shrink to fit half the card instead of being cut off.
    val primaryValueSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = primaryValueStyle.fontSize)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(LastPaymentShape)
            .background(Palette.Surface)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        // Grows past the design height with large fonts so the bottom line is never clipped.
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = 124.dp).height(IntrinsicSize.Min)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 18.dp, top = 18.dp, end = 26.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = amount,
                    style = primaryValueStyle,
                    color = Palette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = primaryValueSize,
                )
                Text(
                    text = merchant,
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = card,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.W700,
                    color = Palette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 26.dp, top = 18.dp, end = 18.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = time,
                    style = primaryValueStyle,
                    color = Palette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = primaryValueSize,
                )
                Text(
                    text = date,
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = source,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.W700,
                    color = Palette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .align(Alignment.Center)
                .background(color = Palette.TextPrimary, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = Palette.OnPastel,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
