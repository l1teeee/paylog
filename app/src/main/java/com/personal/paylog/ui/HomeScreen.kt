package com.personal.paylog.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.PeriodRange
import com.personal.paylog.domain.SpendingSummary
import com.personal.paylog.domain.formatAmount
import com.personal.paylog.domain.formatCompact
import com.personal.paylog.domain.formatWholeNumber
import com.personal.paylog.ui.components.ChartPoint
import com.personal.paylog.ui.components.EmptyState
import com.personal.paylog.ui.components.IconSquare
import com.personal.paylog.ui.components.LastPaymentCard
import com.personal.paylog.ui.components.LineChart
import com.personal.paylog.ui.components.Pill
import com.personal.paylog.ui.components.RangeChips
import com.personal.paylog.ui.components.SectionHeader
import com.personal.paylog.ui.components.StatCard
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Spacing
import java.time.ZonedDateTime
import java.util.Locale

@Composable
internal fun ScreenTopBar(pendingCount: Int, onOpenPending: () -> Unit, onExport: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        IconSquare(Icons.Rounded.Inbox, "Pendientes", onOpenPending, badgeCount = pendingCount)
        IconSquare(Icons.Rounded.IosShare, "Exportar CSV", onExport)
    }
}

@Composable
fun HomeScreen(
    state: SpendingUiState,
    pendingCount: Int,
    onSelectRange: (PeriodRange) -> Unit,
    onNextCurrency: () -> Unit,
    onOpenPending: () -> Unit,
    onExport: () -> Unit,
    onOpenPayment: (Payment) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) return
    val locale = LocalConfiguration.current.locales[0]
    val zone = state.now.zone
    val summary = state.summary
    val points = remember(summary.series, state.range, locale, zone, summary.currency) {
        summary.series.map {
            ChartPoint(
                it.totalMinor,
                formatAmount(it.totalMinor, summary.currency, locale),
                seriesPointLabel(it.start, state.range, zone, locale),
            )
        }
    }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.Screen, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenTopBar(pendingCount, onOpenPending, onExport)
        TotalHeader(state, onNextCurrency, locale)
        SpendingStats(summary, locale)
        LineChart(
            points = points,
            formatAxisValue = { formatCompact(it, summary.currency, locale) },
            contentDescription = "Gasto por período: ${state.range.longLabel()}, total " +
                formatAmount(summary.totalMinor, summary.currency, locale),
            modifier = Modifier.fillMaxWidth().height(180.dp),
        )
        val ranges = PeriodRange.entries
        RangeChips(ranges.map { it.chipLabel() }, ranges.indexOf(state.range), { onSelectRange(ranges[it]) })
        LastPaymentSection(state.lastPayment, state.now, locale, onOpenPayment)
    }
}

@Composable
private fun TotalHeader(state: SpendingUiState, onNextCurrency: () -> Unit, locale: Locale) {
    val summary = state.summary
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Pill(
            summary.currency,
            onClick = if (state.currencies.size > 1) onNextCurrency else null,
            onClickLabel = "Cambiar moneda",
        )
        AnimatedContent(
            targetState = formatWholeNumber(summary.totalMinor, summary.currency, locale),
            transitionSpec = {
                (fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 4 }).togetherWith(
                    fadeOut(tween(250)) + slideOutVertically(tween(250)) { -it / 4 },
                )
            },
            contentAlignment = Alignment.Center,
            label = "total",
        ) { value ->
            BasicText(
                text = value,
                style = MaterialTheme.typography.displayLarge,
                maxLines = 1,
                color = { Palette.TextPrimary },
                autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 60.sp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                formatAmount(summary.previousTotalMinor, summary.currency, locale),
                style = MaterialTheme.typography.labelMedium,
                color = Palette.TextSecondary,
            )
            formatChange(summary.changePercent, locale)?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = Palette.TextPrimary)
            }
        }
    }
}

@Composable
private fun SpendingStats(summary: SpendingSummary, locale: Locale) {
    // Both cards share the taller height when a large font makes them grow.
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(
            value = summary.count.toString(),
            label = "Pagos",
            icon = Icons.Rounded.CreditCard,
            containerColor = Palette.Lavender,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        StatCard(
            value = formatAmount(summary.dailyAverageMinor, summary.currency, locale),
            label = "Promedio diario",
            icon = Icons.Rounded.CalendarToday,
            containerColor = Palette.Lime,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun LastPaymentSection(last: Payment?, now: ZonedDateTime, locale: Locale, onOpenPayment: (Payment) -> Unit) {
    val zone = now.zone
    if (last == null) {
        EmptyState("Paga con Google Wallet y aparecerá aquí")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Último pago", null, null)
            LastPaymentCard(
                amount = formatAmount(last.amountMinor, last.currency, locale),
                merchant = last.merchant,
                card = last.cardLabel?.takeIf { it.isNotBlank() } ?: "Sin tarjeta",
                time = formatTime(last.paidAt, zone, locale),
                date = formatDay(last.paidAt, zone, locale, now.toLocalDate()),
                source = last.source.label(),
                onClick = { onOpenPayment(last) },
            )
        }
    }
}
