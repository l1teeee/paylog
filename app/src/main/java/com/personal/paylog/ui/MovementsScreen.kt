package com.personal.paylog.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.PeriodRange
import com.personal.paylog.domain.formatAmount
import com.personal.paylog.domain.formatWholeNumber
import com.personal.paylog.ui.components.CircleAction
import com.personal.paylog.ui.components.EmptyState
import com.personal.paylog.ui.components.HeroCard
import com.personal.paylog.ui.components.PaymentRow
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii
import com.personal.paylog.ui.theme.Spacing
import java.time.Duration

@Composable
fun MovementsScreen(
    state: SpendingUiState,
    pendingCount: Int,
    onOpenPending: () -> Unit,
    onExport: () -> Unit,
    onSelectRange: (PeriodRange) -> Unit,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onOpenPayment: (Payment) -> Unit,
    onRequestDelete: (Payment) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) return
    val locale = LocalConfiguration.current.locales[0]
    val zone = state.now.zone
    var searchOpen by rememberSaveable { mutableStateOf(state.query.isNotEmpty()) }
    // Not saved: after rotation or a tab change the keyboard opens only when the user asks for it.
    var focusSearch by remember { mutableStateOf(false) }
    val query = rememberTextFieldState(state.query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(query) {
        snapshotFlow { query.text.toString() }.collect { currentOnQueryChange(it) }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.Screen, end = Spacing.Screen, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                ScreenTopBar(pendingCount, onOpenPending, onExport)
                HeroCard(
                    label = state.range.longLabel().uppercase(locale) +
                        if (state.currencies.size > 1) " · ${state.summary.currency}" else "",
                    value = formatWholeNumber(state.summary.totalMinor, state.summary.currency, locale),
                    caption = "${state.summary.count} ${if (state.summary.count == 1) "pago" else "pagos"}",
                    change = formatChange(state.summary.changePercent, locale),
                )
                MovementsActions(
                    searchOpen = searchOpen,
                    onSearch = {
                        searchOpen = !searchOpen
                        focusSearch = searchOpen
                        if (!searchOpen) query.clearText()
                    },
                    onAdd = onAdd,
                    onExport = onExport,
                )
                AnimatedVisibility(visible = searchOpen) {
                    SearchField(query, focus = focusSearch, onFocused = { focusSearch = false })
                }
            }
        }
        item {
            MovementsHeader(state.range, onSelectRange)
        }
        if (state.payments.isEmpty()) {
            item {
                EmptyState(
                    if (state.query.isBlank()) "Sin movimientos en este período"
                    else "Sin resultados para \"${state.query}\"",
                )
            }
        } else {
            items(state.payments, key = { it.id }) { payment ->
                val day = formatDay(payment.paidAt, zone, locale, state.now.toLocalDate())
                val age = Duration.between(payment.paidAt, state.now.toInstant())
                PaymentRow(
                    merchant = payment.merchant,
                    detail = payment.cardLabel?.takeIf { it.isNotBlank() }?.let { "$it · $day" } ?: day,
                    amount = formatAmount(payment.amountMinor, payment.currency, locale),
                    source = payment.source.label(),
                    highlighted = !age.isNegative && age <= Duration.ofMinutes(10),
                    onClick = { onOpenPayment(payment) },
                    onLongClick = { onRequestDelete(payment) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun MovementsActions(searchOpen: Boolean, onSearch: () -> Unit, onAdd: () -> Unit, onExport: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        CircleAction(
            icon = Icons.Rounded.Search,
            contentDescription = if (searchOpen) "Cerrar búsqueda" else "Buscar",
            onClick = onSearch,
            active = searchOpen,
        )
        CircleAction(Icons.Rounded.Add, "Agregar pago", onAdd)
        CircleAction(Icons.Rounded.KeyboardArrowDown, "Exportar CSV", onExport)
    }
}

@Composable
private fun SearchField(state: TextFieldState, focus: Boolean, onFocused: () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focus) {
        if (focus) {
            focusRequester.requestFocus()
            onFocused()
        }
    }
    BasicTextField(
        state = state,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
            .background(Palette.Surface, RoundedCornerShape(Radii.Row)).padding(16.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Palette.TextPrimary),
        cursorBrush = SolidColor(Palette.Lime),
        lineLimits = TextFieldLineLimits.SingleLine,
        decorator = { inner ->
            Box {
                if (state.text.isEmpty()) {
                    Text(
                        "Buscar comercio, tarjeta o nota",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.TextSecondary,
                    )
                }
                inner()
            }
        },
    )
}

@Composable
private fun MovementsHeader(range: PeriodRange, onSelectRange: (PeriodRange) -> Unit) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Movimientos", style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
        Box {
            Row(
                modifier = Modifier.heightIn(min = 48.dp)
                    .clickable(onClickLabel = "Cambiar período", role = Role.DropdownList) { menuOpen = true },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    range.longLabel(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.TextSecondary,
                )
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Palette.TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                PeriodRange.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.longLabel()) },
                        onClick = {
                            onSelectRange(option)
                            menuOpen = false
                        },
                    )
                }
            }
        }
    }
}
