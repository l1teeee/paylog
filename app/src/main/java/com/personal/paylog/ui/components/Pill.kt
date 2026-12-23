package com.personal.paylog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.personal.paylog.ui.theme.Palette

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Palette.SurfaceRaised,
    contentColor: Color = Palette.TextPrimary,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val sizeModifier = if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        modifier = modifier
            .then(sizeModifier)
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .then(clickModifier)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
