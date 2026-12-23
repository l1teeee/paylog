package com.personal.paylog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.personal.paylog.domain.Cadence
import com.personal.paylog.domain.DetectedRecurring
import com.personal.paylog.domain.ScheduledPayment
import com.personal.paylog.domain.formatAmount
import com.personal.paylog.ui.components.EmptyState
import com.personal.paylog.ui.components.Pill
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii
import java.time.LocalDate
import java.util.Locale

@Composable
fun RecurringSection(
    scheduled: List<ScheduledPayment>,
    detected: List<DetectedRecurring>,
    today: LocalDate,
    onAddScheduled: () -> Unit,
    onStopScheduled: (Long) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    var selected by remember { mutableStateOf<ScheduledPayment?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Pagos recurrentes",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = Palette.TextPrimary,
            )
            TextButton(onClick = onAddScheduled) { Text("Agregar", color = Palette.Lime) }
        }
        if (scheduled.isEmpty() && detected.isEmpty()) {
            EmptyState(
                "Aquí verás los pagos que se repiten. Agrega tus suscripciones: Wallet no suele avisar de ellas.",
            )
        }
        scheduled.forEach { payment ->
            RecurringRow(
                merchant = payment.merchant,
                card = payment.cardLabel,
                cadence = payment.cadence,
                amount = formatAmount(payment.amountMinor, payment.currency, locale),
                date = "Próximo: ${formatDate(payment.nextDue, locale, today)}",
                scheduled = true,
                locale = locale,
                onClick = { selected = payment },
            )
        }
        detected.forEach { payment ->
            RecurringRow(
                merchant = payment.merchant,
                card = payment.cardLabel,
                cadence = payment.cadence,
                amount = (if (payment.isAmountVariable) "~" else "") +
                    formatAmount(payment.amountMinor, payment.currency, locale),
                date = "Esperado: ${formatDate(payment.nextExpected, locale, today)}",
                scheduled = false,
                locale = locale,
                onClick = null,
            )
        }
    }
    selected?.let { payment ->
        StopRecurringDialog(
            payment = payment,
            locale = locale,
            onDismiss = { selected = null },
            onConfirm = {
                onStopScheduled(payment.id)
                selected = null
            },
        )
    }
}

@Composable
private fun StopRecurringDialog(
    payment: ScheduledPayment,
    locale: Locale,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.SurfaceRaised,
        titleContentColor = Palette.TextPrimary,
        textContentColor = Palette.TextSecondary,
        title = { Text(payment.merchant) },
        text = {
            Text(
                "Se registra solo ${payment.cadence.label().lowercase(locale)}. " +
                    "Si lo detienes, los pagos ya registrados se conservan.",
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = Palette.TextSecondary) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Dejar de repetir", color = Palette.Pink) } },
    )
}

@Composable
private fun RecurringRow(
    merchant: String,
    card: String?,
    cadence: Cadence,
    amount: String,
    date: String,
    scheduled: Boolean,
    locale: Locale,
    onClick: (() -> Unit)?,
) {
    val click = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    val shape = RoundedCornerShape(Radii.Row)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(Palette.Surface, shape)
            .then(click)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Text(merchant, style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
                val cadenceLabel = cadence.label().lowercase(locale)
                Text(
                    listOfNotNull(card?.takeIf { it.isNotBlank() }, cadenceLabel).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.TextSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(amount, style = MaterialTheme.typography.bodyMedium, color = Palette.TextPrimary)
                Text(date, style = MaterialTheme.typography.labelSmall, color = Palette.TextSecondary)
            }
        }
        Pill(
            if (scheduled) "Programado" else "Detectado",
            containerColor = if (scheduled) Palette.Lavender else Palette.Lime,
            contentColor = Palette.OnPastel,
        )
    }
}
