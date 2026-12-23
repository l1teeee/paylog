package com.personal.paylog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii

@Composable
fun StatCard(
    value: String,
    label: String,
    icon: ImageVector,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    val valueStyle = MaterialTheme.typography.titleMedium
    Row(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(Radii.Row))
            .background(containerColor)
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .align(Alignment.CenterVertically),
        ) {
            Text(
                text = value,
                style = valueStyle,
                color = Palette.OnPastel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // A daily average such as "$ 45.000,00" shrinks instead of losing digits to the ellipsis.
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = valueStyle.fontSize),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Palette.OnPastelSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Palette.OnPastel,
            modifier = Modifier
                .size(18.dp)
                .align(Alignment.Top),
        )
    }
}
