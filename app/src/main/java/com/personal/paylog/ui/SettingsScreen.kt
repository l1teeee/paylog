package com.personal.paylog.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.personal.paylog.data.PLAY_SERVICES_PACKAGE
import com.personal.paylog.data.WALLET_PACKAGE
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Spacing
import kotlinx.coroutines.delay

private const val CONFIRM_ARM_DELAY_MILLIS = 500L

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenAccessSettings: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onToggleSource: (String, Boolean) -> Unit,
    onExport: () -> Unit,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var currencyOpen by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableIntStateOf(0) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.Screen, vertical = 20.dp),
    ) {
        Text("Ajustes", style = MaterialTheme.typography.headlineSmall, color = Palette.TextPrimary)
        Spacer(Modifier.height(16.dp))
        SettingsRow("Acceso a notificaciones", modifier = Modifier.clickable(onClick = onOpenAccessSettings)) {
            Text(
                if (state.hasAccess == true) "Activo" else "Desactivado",
                color = if (state.hasAccess == true) Palette.Lime else Palette.Pink,
            )
        }
        SwitchRow(
            label = "Avisar de cada pago",
            checked = state.alertsEnabled && state.alertsAllowed,
            onCheckedChange = onToggleAlerts,
            explanation = "Al tocar el aviso se abre el voucher del pago.",
        )
        Box {
            SettingsRow("Moneda principal", modifier = Modifier.clickable { currencyOpen = true }) {
                Text(state.defaultCurrency, color = Palette.TextPrimary)
            }
            CurrencyMenu(currencyOpen, { currencyOpen = false }) {
                currencyOpen = false
                onSelectCurrency(it)
            }
        }
        Text(
            "Leer pagos de",
            modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = Palette.TextSecondary,
        )
        SourceRow("Google Wallet", WALLET_PACKAGE, state, onToggleSource)
        SourceRow(
            "Servicios de Google Play",
            PLAY_SERVICES_PACKAGE,
            state,
            onToggleSource,
            "Algunos teléfonos muestran los pagos de Wallet desde aquí.",
        )
        SettingsRow(
            "Exportar CSV",
            Modifier.clickable(onClick = onExport),
            explanation = "Guarda todos los pagos en un archivo.",
        ) {}
        SettingsRow("Borrar todos los datos", modifier = Modifier.clickable { deleteStep = 1 }, color = Palette.Pink) {}
    }
    if (deleteStep > 0) {
        DeleteDataDialog(deleteStep, onDismiss = { deleteStep = 0 }, onConfirm = {
            if (deleteStep == 1) {
                deleteStep = 2
            } else {
                deleteStep = 0
                onDeleteAll()
            }
        })
    }
}

@Composable
internal fun CurrencyMenu(expanded: Boolean, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        listOf("USD", "EUR", "MXN", "COP", "PEN", "CLP", "ARS", "BRL", "GTQ", "DOP", "CRC", "UYU", "GBP", "CAD")
            .forEach { currency ->
                DropdownMenuItem(text = { Text(currency) }, onClick = { onSelect(currency) })
            }
    }
}

@Composable
private fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    explanation: String? = null,
    color: Color = Palette.TextPrimary,
    control: @Composable () -> Unit,
) {
    Column {
        Row(
            modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = color)
                if (explanation != null) {
                    Text(explanation, style = MaterialTheme.typography.labelMedium, color = Palette.TextSecondary)
                }
            }
            Spacer(Modifier.width(12.dp))
            control()
        }
        HorizontalDivider(color = Palette.Outline, thickness = 1.dp)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    explanation: String? = null,
) {
    SettingsRow(
        label = label,
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        explanation = explanation,
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Palette.Lime,
                checkedThumbColor = Palette.OnPastel,
                uncheckedTrackColor = Palette.SurfaceRaised,
                uncheckedThumbColor = Palette.TextSecondary,
            ),
        )
    }
}

@Composable
private fun SourceRow(
    label: String,
    packageName: String,
    state: SettingsUiState,
    onToggleSource: (String, Boolean) -> Unit,
    explanation: String? = null,
) {
    SwitchRow(
        label = label,
        checked = packageName in state.sourcePackages,
        onCheckedChange = { onToggleSource(packageName, it) },
        explanation = explanation,
    )
}

@Composable
private fun DeleteDataDialog(step: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    // Both confirm buttons sit in the same spot, so a double tap must not pass both steps.
    var armed by remember(step) { mutableStateOf(step == 1) }
    LaunchedEffect(step) {
        delay(CONFIRM_ARM_DELAY_MILLIS)
        armed = true
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.SurfaceRaised,
        titleContentColor = Palette.TextPrimary,
        textContentColor = Palette.TextSecondary,
        title = { Text(if (step == 1) "Borrar todos los datos" else "¿Seguro?") },
        text = {
            Text(
                if (step == 1) "Se borrarán todos los pagos, los pagos recurrentes y las notificaciones guardadas."
                else "Esto no se puede deshacer. Si quieres conservar tus pagos, exporta el CSV antes.",
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Palette.TextSecondary) } },
        confirmButton = {
            TextButton(onClick = { if (armed) onConfirm() }) {
                Text(
                    if (step == 1) "Continuar" else "Borrar todo",
                    color = if (step == 1) Palette.Lime else Palette.Pink,
                )
            }
        },
    )
}
