package com.personal.paylog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.personal.paylog.domain.GroupTotal
import com.personal.paylog.domain.MonthTotal
import com.personal.paylog.domain.formatAmount
import com.personal.paylog.domain.formatCompact
import com.personal.paylog.domain.formatWholeNumber
import com.personal.paylog.ui.components.EmptyState
import com.personal.paylog.ui.components.HeroCard
import com.personal.paylog.ui.components.MonthBar
import com.personal.paylog.ui.components.MonthBars
import com.personal.paylog.ui.components.Pill
import com.personal.paylog.ui.components.SectionHeader
import com.personal.paylog.ui.components.ShareRow
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii
import com.personal.paylog.ui.theme.Spacing
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun MonthsScreen(
    state: MonthsUiState,
    onSelectMonth: (YearMonth) -> Unit,
    onNextCurrency: () -> Unit,
    onAddScheduled: () -> Unit,
    onStopScheduled: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) return
    val locale = LocalConfiguration.current.locales[0]
    val detail = state.detail
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var expandedMonths by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val monthKey = detail.month.toString()
    val showAll = monthKey in expandedMonths
    val maxTotal = state.months.maxOfOrNull { it.totalMinor } ?: 0L
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = Spacing.Screen, end = Spacing.Screen, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Meses",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Palette.TextPrimary,
                )
                Pill(
                    state.currency,
                    onClick = if (state.currencies.size > 1) onNextCurrency else null,
                    onClickLabel = "Cambiar moneda",
                )
            }
        }
        item {
            HeroCard(
                label = formatMonth(detail.month, locale).uppercase(locale),
                value = formatWholeNumber(detail.totalMinor, state.currency, locale),
                caption = paymentCount(detail.count),
                change = formatChange(detail.changePercent, locale),
            )
        }
        item {
            MonthBars(
                bars = state.months.map { month ->
                    MonthBar(
                        label = formatShortMonth(month.month, locale),
                        valueLabel = formatCompact(month.totalMinor, state.currency, locale),
                        fraction = fraction(month.totalMinor, maxTotal),
                        description = "${formatMonth(month.month, locale)}: " +
                            "${formatAmount(month.totalMinor, state.currency, locale)}, ${paymentCount(month.count)}",
                    )
                },
                selectedIndex = state.months.indexOfFirst { it.month == detail.month },
                onSelect = { onSelectMonth(state.months[it].month) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (detail.count == 0) {
            item { EmptyState("Sin pagos en este mes") }
        } else {
            item { SectionHeader("Por tarjeta", null, null) }
            items(detail.byCard) { group -> GroupRow(group, detail.totalMinor, state.currency, locale) }
            item { SectionHeader("Por comercio", null, null) }
            items(if (showAll) detail.byMerchant else detail.byMerchant.take(5)) { group ->
                GroupRow(group, detail.totalMinor, state.currency, locale)
            }
            if (detail.byMerchant.size > 5) {
                item {
                    TextButton(onClick = {
                        expandedMonths = if (showAll) expandedMonths - monthKey else expandedMonths + monthKey
                    }) {
                        Text(if (showAll) "Ver menos" else "Ver todos", color = Palette.Lime)
                    }
                }
            }
        }
        item { RecurringSection(state.scheduled, state.detected, state.today, onAddScheduled, onStopScheduled) }
        item { SectionHeader("Todos los meses", null, null) }
        items(state.months, key = { it.month.toString() }) { month ->
            MonthRow(month, month.month == detail.month, state.currency, locale) {
                onSelectMonth(month.month)
                scope.launch { listState.animateScrollToItem(0) }
            }
        }
    }
}

internal fun paymentCount(count: Int): String = "$count ${if (count == 1) "pago" else "pagos"}"

private fun fraction(value: Long, total: Long): Float = if (total > 0) value.toFloat() / total else 0f

@Composable
private fun GroupRow(group: GroupTotal, total: Long, currency: String, locale: Locale) {
    ShareRow(
        label = group.label ?: "Sin tarjeta",
        detail = paymentCount(group.count),
        amount = formatAmount(group.totalMinor, currency, locale),
        fraction = fraction(group.totalMinor, total),
    )
}

@Composable
private fun MonthRow(month: MonthTotal, selected: Boolean, currency: String, locale: Locale, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Radii.Row)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(Palette.Surface, shape)
            .then(if (selected) Modifier.border(2.dp, Palette.Lime, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                formatMonth(month.month, locale),
                style = MaterialTheme.typography.titleMedium,
                color = Palette.TextPrimary,
            )
            Text(paymentCount(month.count), style = MaterialTheme.typography.labelSmall, color = Palette.TextSecondary)
        }
        Text(
            formatAmount(month.totalMinor, currency, locale),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.TextPrimary,
        )
    }
}
