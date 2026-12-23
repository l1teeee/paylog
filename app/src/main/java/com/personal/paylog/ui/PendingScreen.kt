package com.personal.paylog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personal.paylog.data.PendingNotification
import com.personal.paylog.ui.components.EmptyState
import com.personal.paylog.ui.components.Pill
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii
import com.personal.paylog.ui.theme.Spacing
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun PendingScreen(
    pending: List<PendingNotification>?,
    onConvert: (PendingNotification) -> Unit,
    onIgnore: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Spacing.Screen, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { PendingHeader() }
        if (pending?.isEmpty() == true) {
            item { EmptyState("No hay nada pendiente") }
        }
        items(pending.orEmpty(), key = { it.id }) { notification ->
            PendingRow(notification, onConvert, onIgnore, Modifier.animateItem())
        }
    }
}

@Composable
private fun PendingHeader() {
    Column {
        Text("Pendientes", style = MaterialTheme.typography.headlineSmall, color = Palette.TextPrimary)
        Text(
            "Notificaciones que necesitan tu revisión.",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.TextSecondary,
        )
    }
}

@Composable
private fun PendingRow(
    notification: PendingNotification,
    onConvert: (PendingNotification) -> Unit,
    onIgnore: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.background(Palette.Surface, RoundedCornerShape(Radii.Row)).padding(14.dp)) {
        if (notification.isPossibleDuplicate) {
            Pill(
                "Posible pago repetido",
                modifier = Modifier.padding(bottom = 8.dp),
                containerColor = Palette.Pink,
                contentColor = Palette.OnPastel,
            )
        }
        Row(verticalAlignment = Alignment.Top) {
            Text(
                notification.content.title?.takeIf { it.isNotBlank() } ?: "Sin título",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = Palette.TextPrimary,
            )
            Text(
                DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                    .format(notification.postedAt.atZone(ZoneId.systemDefault())),
                style = MaterialTheme.typography.labelSmall,
                color = Palette.TextSecondary,
            )
        }
        Text(
            notification.content.text?.takeIf { it.isNotBlank() } ?: notification.content.bigText.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.TextSecondary,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { onIgnore(notification.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Ignorar", color = Palette.TextSecondary, style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = { onConvert(notification) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Convertir en pago", color = Palette.Lime, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
