package com.personal.paylog.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii

@Composable
fun PaymentRow(
    merchant: String,
    detail: String,
    amount: String,
    source: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (highlighted) Palette.Pink else Palette.Surface,
        animationSpec = tween(durationMillis = 300),
        label = "payment_row_background",
    )
    val primaryColor = if (highlighted) Palette.OnPastel else Palette.TextPrimary
    val secondaryColor = if (highlighted) Palette.OnPastelSecondary else Palette.TextSecondary
    val circleBackground = if (highlighted) Palette.OnPastel else Palette.TextPrimary
    val circleContent = if (highlighted) Palette.TextPrimary else Palette.OnPastel
    val initial = merchant.trim().firstOrNull()?.uppercase() ?: "?"
    val amountStyle = MaterialTheme.typography.bodyMedium

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.Row))
            .background(containerColor)
            .combinedClickable(
                onLongClickLabel = "Borrar pago",
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(color = circleBackground, shape = CircleShape)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                color = circleContent,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = merchant,
                style = MaterialTheme.typography.titleMedium,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                style = amountStyle,
                fontWeight = FontWeight.W500,
                color = primaryColor,
                maxLines = 1,
                // Shrinks instead of clipping digits when a large font meets a long amount.
                autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = amountStyle.fontSize),
            )
            Text(
                text = source,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
                maxLines = 1,
            )
        }
    }
}
