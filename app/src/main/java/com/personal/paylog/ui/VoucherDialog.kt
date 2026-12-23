package com.personal.paylog.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.personal.paylog.data.OriginalNotice
import com.personal.paylog.data.PaymentVoucher
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.formatAmount
import com.personal.paylog.ui.components.PillButton
import com.personal.paylog.ui.components.TicketBarcode
import com.personal.paylog.ui.components.TicketDivider
import com.personal.paylog.ui.components.TicketPaper
import com.personal.paylog.ui.theme.Palette
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val REVEAL_DURATION_MILLIS = 450
private const val BUTTONS_FADE_DURATION_MILLIS = 150

@Composable
fun VoucherDialog(
    voucher: PaymentVoucher,
    onEdit: (Payment) -> Unit,
    onClose: () -> Unit,
) {
    val paymentId = voucher.payment.id
    val currentOnClose by rememberUpdatedState(onClose)
    var revealed by rememberSaveable(paymentId) { mutableStateOf(false) }
    val reveal = remember(paymentId) { Animatable(if (revealed) 1f else 0f) }
    val buttonsAlpha = remember(paymentId) { Animatable(if (revealed) 1f else 0f) }
    LaunchedEffect(paymentId) {
        if (!revealed) {
            reveal.animateTo(1f, tween(REVEAL_DURATION_MILLIS, easing = FastOutSlowInEasing))
            buttonsAlpha.animateTo(1f, tween(BUTTONS_FADE_DURATION_MILLIS))
            revealed = true
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { currentOnClose() }
                }
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures {}
                    }
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TicketPaper(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationY = -24.dp.toPx() * (1f - reveal.value) }
                        .drawWithContent {
                            clipRect(bottom = size.height * reveal.value) {
                                this@drawWithContent.drawContent()
                            }
                        },
                ) {
                    VoucherTicketContent(voucher)
                }
                Spacer(Modifier.height(16.dp))
                VoucherActions(
                    alpha = { buttonsAlpha.value },
                    onEdit = { onEdit(voucher.payment) },
                    onClose = onClose,
                )
            }
        }
    }
}

@Composable
private fun VoucherTicketContent(voucher: PaymentVoucher) {
    val payment = voucher.payment
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val date = remember(payment.paidAt, locale, zone) {
        DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(payment.paidAt.atZone(zone))
    }
    val time = remember(payment.paidAt, locale, zone) {
        formatTime(payment.paidAt, zone, locale)
    }
    val amount = remember(payment.amountMinor, payment.currency, locale) {
        formatAmount(payment.amountMinor, payment.currency, locale)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TicketHeader()
        TicketDivider()
        TicketMerchant(payment.merchant, locale)
        TicketDivider()
        TicketDetails(payment = payment, date = date, time = time)
        TicketDivider()
        TicketTotalRow(amount)
        voucher.notice?.let { notice ->
            TicketNoticeSection(notice)
        }
        TicketDivider()
        TicketFooter(payment.id)
    }
}

@Composable
private fun TicketHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "paylog",
            style = ticketStyle(MaterialTheme.typography.titleMedium),
            color = Palette.OnPastel,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "COMPROBANTE DE PAGO",
            style = ticketStyle(MaterialTheme.typography.labelSmall),
            color = Palette.OnPastel,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TicketMerchant(merchant: String, locale: Locale) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "COMPRA EN",
            style = ticketStyle(MaterialTheme.typography.labelSmall),
            color = Palette.OnPastelSecondary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = merchant.uppercase(locale),
            style = ticketStyle(MaterialTheme.typography.headlineSmall),
            color = Palette.OnPastel,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TicketDetails(
    payment: Payment,
    date: String,
    time: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TicketDetailRow("FECHA", date)
        TicketDetailRow("HORA", time)
        payment.cardLabel?.takeIf { it.isNotBlank() }?.let { card ->
            TicketDetailRow("TARJETA", card)
        }
        TicketDetailRow("ORIGEN", payment.source.label())
        payment.note?.takeIf { it.isNotBlank() }?.let { note ->
            TicketDetailRow("NOTA", note)
        }
    }
}

@Composable
private fun TicketDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = ticketStyle(MaterialTheme.typography.labelMedium),
            color = Palette.OnPastelSecondary,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = ticketStyle(MaterialTheme.typography.bodyMedium),
            color = Palette.OnPastel,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun TicketTotalRow(amount: String) {
    val gapPx = with(LocalDensity.current) { 12.dp.roundToPx() }
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        content = {
            Text(
                text = "TOTAL",
                style = ticketStyle(MaterialTheme.typography.titleMedium),
                color = Palette.OnPastel,
            )
            Text(
                text = amount,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.W600,
                ),
                color = Palette.OnPastel,
                textAlign = TextAlign.End,
            )
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0)
        val label = measurables[0].measure(loose)
        val value = measurables[1].measure(loose)
        if (label.width + gapPx + value.width <= constraints.maxWidth) {
            val height = maxOf(label.height, value.height)
            layout(constraints.maxWidth, height) {
                label.placeRelative(0, (height - label.height) / 2)
                value.placeRelative(constraints.maxWidth - value.width, (height - value.height) / 2)
            }
        } else {
            val height = label.height + value.height
            layout(constraints.maxWidth, height) {
                label.placeRelative(0, 0)
                value.placeRelative(constraints.maxWidth - value.width, label.height)
            }
        }
    }
}

@Composable
private fun TicketNoticeSection(notice: OriginalNotice) {
    val content = notice.content
    val body = content.bigText?.takeIf { it.isNotBlank() } ?: content.text?.takeIf { it.isNotBlank() }
    val lines = listOfNotNull(content.title, body)
        .flatMap { it.lines() }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    TicketDivider()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "AVISO ORIGINAL",
            style = ticketStyle(MaterialTheme.typography.labelSmall),
            color = Palette.OnPastelSecondary,
        )
        lines.forEach { line ->
            Text(
                text = line,
                style = ticketStyle(MaterialTheme.typography.labelMedium),
                color = Palette.OnPastel,
            )
        }
    }
}

@Composable
private fun TicketFooter(paymentId: Long) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TicketBarcode(seed = paymentId)
        Text(
            text = "No. ${paymentId.toString().padStart(6, '0')}",
            style = ticketStyle(MaterialTheme.typography.labelMedium),
            color = Palette.OnPastel,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "No es un comprobante fiscal",
            style = ticketStyle(MaterialTheme.typography.labelSmall),
            color = Palette.OnPastelSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun VoucherActions(
    alpha: () -> Float,
    onEdit: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.graphicsLayer { this.alpha = alpha() },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(
            text = "Editar",
            onClick = onEdit,
        )
        TextButton(
            onClick = onClose,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = "Cerrar",
                color = Palette.TextPrimary,
            )
        }
    }
}

private fun ticketStyle(base: TextStyle): TextStyle = base.copy(fontFamily = FontFamily.Monospace)
