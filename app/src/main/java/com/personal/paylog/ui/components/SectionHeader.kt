package com.personal.paylog.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.personal.paylog.ui.theme.Palette

@Composable
fun SectionHeader(
    title: String,
    actionText: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Palette.TextPrimary,
        )
        if (actionText != null) {
            val actionModifier = if (onAction != null) {
                Modifier.clickable(onClick = onAction)
            } else {
                Modifier
            }
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = Palette.TextSecondary,
                modifier = actionModifier,
            )
        }
    }
}
