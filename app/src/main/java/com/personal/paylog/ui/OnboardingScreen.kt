package com.personal.paylog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personal.paylog.ui.components.PillButton
import com.personal.paylog.ui.theme.Palette

@Composable
fun OnboardingScreen(
    onOpenAccessSettings: () -> Unit,
    onOpenAppDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().background(Palette.Background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text("paylog", style = MaterialTheme.typography.displayLarge, color = Palette.TextPrimary)
        Spacer(Modifier.height(24.dp))
        OnboardingDescription()
        Spacer(Modifier.height(32.dp))
        PillButton("Dar acceso", onOpenAccessSettings, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Text(
            "Si Android bloquea el permiso, abre la información de la app, toca el menú de arriba y elige " +
                "\"Permitir ajustes restringidos\".",
            style = MaterialTheme.typography.labelMedium,
            color = Palette.TextSecondary,
        )
        TextButton(onClick = onOpenAppDetails, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Abrir información de la app", color = Palette.Lime)
        }
    }
}

@Composable
private fun OnboardingDescription() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            "Registra cada pago que haces con Google Wallet leyendo su notificación.",
            "Solo guarda notificaciones de pago. Ignora las demás.",
            "Todo queda en este teléfono. La app no tiene acceso a internet.",
        ).forEach { text ->
            Text(text, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary)
        }
    }
}
