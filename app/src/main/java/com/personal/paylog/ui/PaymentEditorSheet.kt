package com.personal.paylog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.paylog.domain.Cadence
import com.personal.paylog.domain.formatAmountInput
import com.personal.paylog.ui.components.Pill
import com.personal.paylog.ui.components.PillButton
import com.personal.paylog.ui.components.RangeChips
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
private val SheetValues = setOf(SheetValue.Hidden, SheetValue.Expanded)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentEditorSheet(state: EditorUiState, viewModel: PaymentEditorViewModel) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = SheetValues)
    var deleteOpen by rememberSaveable { mutableStateOf(false) }
    if (state.isDone) {
        // Removing the sheet at once would let the second tap of a double tap reach the screen behind it.
        LaunchedEffect(Unit) {
            try {
                sheetState.hide()
            } finally {
                viewModel.close()
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = viewModel::close,
        sheetState = sheetState,
        containerColor = Palette.Surface,
    ) {
        EditorContent(state, viewModel, onDelete = { deleteOpen = true })
    }
    if (deleteOpen) {
        DeleteConfirmDialog(
            onDismiss = { deleteOpen = false },
            onConfirm = {
                deleteOpen = false
                viewModel.delete()
            },
        )
    }
}

@Composable
private fun EditorContent(state: EditorUiState, viewModel: PaymentEditorViewModel, onDelete: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            when (state.mode) {
                EditorMode.NEW -> "Nuevo pago"
                EditorMode.EDIT -> "Editar pago"
                EditorMode.FROM_PENDING -> "Convertir en pago"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = Palette.TextPrimary,
        )
        AmountEditor(state, viewModel::onCurrencyChange)
        EditorField("Comercio", state.fields.merchant, TextFieldLineLimits.SingleLine)
        if (state.merchantError) {
            Text("Escribe el comercio", color = Palette.Pink, style = MaterialTheme.typography.labelMedium)
        }
        EditorField("Tarjeta", state.fields.cardLabel, TextFieldLineLimits.SingleLine)
        EditorField("Nota", state.fields.note, TextFieldLineLimits.Default)
        DateTimeEditor(state.paidAt, viewModel::onPaidAtChange)
        if (state.mode == EditorMode.NEW) {
            CadenceEditor(
                state.cadence,
                state.paidAt.withZoneSameInstant(ZoneId.systemDefault()).toLocalDate(),
                viewModel::onCadenceChange,
            )
        }
        PillButton("Guardar", viewModel::save, Modifier.fillMaxWidth(), enabled = !state.isSaving)
        if (state.mode == EditorMode.EDIT) {
            TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Borrar pago", color = Palette.Pink)
            }
        }
    }
}

@Composable
private fun CadenceEditor(cadence: Cadence?, paidDate: LocalDate, onChange: (Cadence?) -> Unit) {
    val options = listOf(null, Cadence.WEEKLY, Cadence.MONTHLY, Cadence.YEARLY)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Se repite", style = MaterialTheme.typography.labelMedium, color = Palette.TextSecondary)
        RangeChips(listOf("No", "Semana", "Mes", "Año"), options.indexOf(cadence), { onChange(options[it]) })
        if (cadence != null) {
            Text(
                if (paidDate.isAfter(LocalDate.now())) {
                    "paylog lo registrará solo a partir de esa fecha. Úsalo para cobros que Wallet no avisa."
                } else {
                    "paylog lo registrará solo en cada fecha. Úsalo para cobros que Wallet no avisa. " +
                        "Si la fecha ya pasó, también agrega los cobros anteriores, hasta un año atrás."
                },
                style = MaterialTheme.typography.labelMedium,
                color = Palette.TextSecondary,
            )
        }
    }
}

@Composable
private fun DeleteConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.SurfaceRaised,
        titleContentColor = Palette.TextPrimary,
        textContentColor = Palette.TextSecondary,
        title = { Text("Borrar pago") },
        text = { Text("No se puede deshacer.") },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Palette.TextSecondary) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Borrar", color = Palette.Pink) } },
    )
}

@Composable
private fun AmountEditor(state: EditorUiState, onCurrencyChange: (String) -> Unit) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val amountStyle = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Pill(state.currency, onClick = { menuOpen = true }, onClickLabel = "Cambiar moneda")
            CurrencyMenu(menuOpen, { menuOpen = false }) {
                menuOpen = false
                onCurrencyChange(it)
            }
        }
        BasicTextField(
            state = state.fields.amount,
            modifier = Modifier.fillMaxWidth(),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(Palette.Lime),
            textStyle = amountStyle.copy(color = Palette.TextPrimary, textAlign = TextAlign.Center),
            decorator = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (state.fields.amount.text.isEmpty()) {
                        // The hint follows the currency, so currencies without cents do not suggest decimals.
                        Text(formatAmountInput(0, state.currency), style = amountStyle, color = Palette.TextSecondary)
                    }
                    inner()
                }
            },
        )
        if (state.amountError) {
            Text("Escribe un monto válido", color = Palette.Pink, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun EditorField(label: String, state: TextFieldState, lineLimits: TextFieldLineLimits) {
    BasicTextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        lineLimits = lineLimits,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Palette.TextPrimary),
        cursorBrush = SolidColor(Palette.Lime),
        // The label is part of the decorator so screen readers announce it as the field's name.
        decorator = { inner ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.TextSecondary)
                Box(
                    Modifier.fillMaxWidth().background(Palette.SurfaceRaised, RoundedCornerShape(Radii.Square))
                        .padding(14.dp),
                ) {
                    inner()
                }
            }
        },
    )
}

@Composable
private fun DateTimeEditor(paidAt: ZonedDateTime, onChange: (ZonedDateTime) -> Unit) {
    var dateOpen by rememberSaveable { mutableStateOf(false) }
    var timeOpen by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DateTimeBox("Fecha", paidAt.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)), Modifier.weight(1f)) {
            dateOpen = true
        }
        DateTimeBox("Hora", paidAt.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)), Modifier.weight(1f)) {
            timeOpen = true
        }
    }
    if (dateOpen) {
        DateDialog(paidAt, onDismiss = { dateOpen = false }) {
            dateOpen = false
            onChange(it)
        }
    }
    if (timeOpen) {
        TimeDialog(paidAt, onDismiss = { timeOpen = false }) {
            timeOpen = false
            onChange(it)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(paidAt: ZonedDateTime, onDismiss: () -> Unit, onConfirm: (ZonedDateTime) -> Unit) {
    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = paidAt.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = Palette.SurfaceRaised),
        confirmButton = {
            TextButton(onClick = {
                val millis = dateState.selectedDateMillis
                if (millis == null) {
                    onDismiss()
                } else {
                    onConfirm(paidAt.with(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()))
                }
            }) { Text("Aceptar", color = Palette.Lime) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Palette.TextSecondary) } },
    ) { DatePicker(state = dateState) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(paidAt: ZonedDateTime, onDismiss: () -> Unit, onConfirm: (ZonedDateTime) -> Unit) {
    val timeState = rememberTimePickerState(initialHour = paidAt.hour, initialMinute = paidAt.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.SurfaceRaised,
        titleContentColor = Palette.TextPrimary,
        textContentColor = Palette.TextSecondary,
        title = { Text("Hora") },
        text = { TimePicker(state = timeState) },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Palette.TextSecondary) } },
        confirmButton = {
            TextButton(onClick = { onConfirm(paidAt.withHour(timeState.hour).withMinute(timeState.minute)) }) {
                Text("Aceptar", color = Palette.Lime)
            }
        },
    )
}

@Composable
private fun DateTimeBox(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.TextSecondary)
        Text(
            value,
            modifier = Modifier.fillMaxWidth().background(Palette.SurfaceRaised, RoundedCornerShape(Radii.Square))
                .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.TextPrimary,
        )
    }
}
