package com.personal.paylog.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.paylog.data.PendingNotification
import com.personal.paylog.data.appDetailsIntent
import com.personal.paylog.data.appNotificationSettingsIntent
import com.personal.paylog.data.notificationAccessIntent
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.formatAmount
import com.personal.paylog.ui.components.BottomBar
import com.personal.paylog.ui.components.BottomBarItem
import com.personal.paylog.ui.theme.Palette
import java.time.LocalDate
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

@Composable
internal fun AppRoot(
    navigationViewModel: NavigationViewModel,
    spendingViewModel: SpendingViewModel,
    monthsViewModel: MonthsViewModel,
    editorViewModel: PaymentEditorViewModel,
    voucherViewModel: VoucherViewModel,
    pendingViewModel: PendingViewModel,
    settingsViewModel: SettingsViewModel,
    exportViewModel: ExportViewModel,
) {
    val tab by navigationViewModel.tab.collectAsStateWithLifecycle()
    val spending by spendingViewModel.state.collectAsStateWithLifecycle()
    val months by monthsViewModel.state.collectAsStateWithLifecycle()
    val editor by editorViewModel.state.collectAsStateWithLifecycle()
    val voucher by voucherViewModel.state.collectAsStateWithLifecycle()
    val pending by pendingViewModel.pending.collectAsStateWithLifecycle()
    val settings by settingsViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) exportViewModel.export(uri)
    }
    val initialAlertsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        settingsViewModel.refreshAccess()
        if (!granted) {
            settingsViewModel.setAlertsEnabled(false)
            scope.launch { snackbar.showSnackbar("Puedes activar los avisos en Ajustes") }
        }
    }
    val settingsAlertsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        settingsViewModel.refreshAccess()
        if (!granted) {
            startFirstAvailable(context, appNotificationSettingsIntent(context), appDetailsIntent(context))
        }
    }
    val onExport = { exportLauncher.launch(suggestedFileName(LocalDate.now())) }
    val onAccess = {
        startFirstAvailable(
            context,
            notificationAccessIntent(context),
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            appDetailsIntent(context),
        )
    }
    val onDetails = { startFirstAvailable(context, appDetailsIntent(context)) }
    val onToggleAlerts: (Boolean) -> Unit = { enabled ->
        settingsViewModel.setAlertsEnabled(enabled)
        if (enabled && !settings.alertsAllowed) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                settingsAlertsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startFirstAvailable(context, appNotificationSettingsIntent(context), appDetailsIntent(context))
            }
        }
    }
    LaunchedEffect(editorViewModel, exportViewModel, voucherViewModel) {
        merge(
            editorViewModel.messages,
            exportViewModel.messages,
            voucherViewModel.messages,
        ).collect { snackbar.showSnackbar(it) }
    }

    when (settings.hasAccess) {
        null -> Box(Modifier.fillMaxSize().background(Palette.Background))
        false -> OnboardingScreen(
            onOpenAccessSettings = onAccess,
            onOpenAppDetails = onDetails,
        )
        true -> {
            MainTabs(
                tab = tab,
                spending = spending,
                months = months,
                pending = pending,
                settings = settings,
                spendingViewModel = spendingViewModel,
                monthsViewModel = monthsViewModel,
                editorViewModel = editorViewModel,
                pendingViewModel = pendingViewModel,
                settingsViewModel = settingsViewModel,
                snackbar = snackbar,
                onSelectTab = navigationViewModel::select,
                onOpenPayment = { voucherViewModel.open(it.id) },
                onAccess = onAccess,
                onToggleAlerts = onToggleAlerts,
                onRequestInitialAlerts = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        initialAlertsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onExport = onExport,
            )
            voucher?.let {
                VoucherDialog(
                    voucher = it,
                    onEdit = { payment ->
                        voucherViewModel.close()
                        editorViewModel.openPayment(payment)
                    },
                    onClose = voucherViewModel::close,
                )
            }
            editor?.let {
                // A different payment starts from fresh sheet state instead of reusing open dialogs.
                key(it.fields) {
                    PaymentEditorSheet(
                        state = it,
                        viewModel = editorViewModel,
                    )
                }
            }
        }
    }
}

/** Some builds (Android Go among them) ship without a notification access screen. */
private fun startFirstAvailable(context: Context, vararg intents: Intent) {
    for (intent in intents) {
        try {
            context.startActivity(intent)
            return
        } catch (_: ActivityNotFoundException) {
            continue
        }
    }
}

@Composable
private fun MainTabs(
    tab: Tab,
    spending: SpendingUiState,
    months: MonthsUiState,
    pending: List<PendingNotification>?,
    settings: SettingsUiState,
    spendingViewModel: SpendingViewModel,
    monthsViewModel: MonthsViewModel,
    editorViewModel: PaymentEditorViewModel,
    pendingViewModel: PendingViewModel,
    settingsViewModel: SettingsViewModel,
    snackbar: SnackbarHostState,
    onSelectTab: (Tab) -> Unit,
    onOpenPayment: (Payment) -> Unit,
    onAccess: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onRequestInitialAlerts: () -> Unit,
    onExport: () -> Unit,
) {
    val tabStates = rememberSaveableStateHolder()
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var askedForAlerts by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (askedForAlerts) return@LaunchedEffect
        askedForAlerts = true
        if (settings.alertsEnabled && !settings.alertsAllowed) {
            onRequestInitialAlerts()
        }
    }
    val tabs = listOf(
        BottomBarItem(Icons.AutoMirrored.Rounded.ShowChart, "Inicio"),
        BottomBarItem(Icons.Rounded.AccountBalanceWallet, "Movimientos"),
        BottomBarItem(Icons.Rounded.CalendarMonth, "Meses"),
        BottomBarItem(Icons.Rounded.Inbox, "Pendientes"),
        BottomBarItem(Icons.Rounded.Person, "Ajustes"),
    )
    Scaffold(
        containerColor = Palette.Background,
        bottomBar = { BottomBar(tabs, tab.ordinal, { onSelectTab(Tab.entries[it]) }) },
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(data, containerColor = Palette.SurfaceRaised, contentColor = Palette.TextPrimary)
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = tab,
            modifier = Modifier.padding(padding),
            transitionSpec = {
                val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { direction * it / 12 })
                    .togetherWith(
                        fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) {
                                -direction * it / 12
                            },
                    ).using(SizeTransform(clip = false))
            },
            label = "tabs",
        ) { selected ->
            // Keeps each tab's scroll position and open search while another tab is shown.
            tabStates.SaveableStateProvider(selected) {
                TabContent(
                    selected = selected,
                    spending = spending,
                    months = months,
                    pending = pending,
                    settings = settings,
                    spendingViewModel = spendingViewModel,
                    monthsViewModel = monthsViewModel,
                    editorViewModel = editorViewModel,
                    pendingViewModel = pendingViewModel,
                    settingsViewModel = settingsViewModel,
                    onSelectTab = onSelectTab,
                    onOpenPayment = onOpenPayment,
                    onRequestDelete = { deleteId = it.id },
                    onAccess = onAccess,
                    onToggleAlerts = onToggleAlerts,
                    onExport = onExport,
                )
            }
        }
    }
    val deletePayment = deleteId?.let { id -> spending.payments.firstOrNull { it.id == id } }
    deletePayment?.let { payment ->
        DeletePaymentDialog(
            payment = payment,
            onDismiss = { deleteId = null },
            onConfirm = {
                spendingViewModel.deletePayment(payment.id)
                deleteId = null
            },
        )
    }
}

@Composable
private fun TabContent(
    selected: Tab,
    spending: SpendingUiState,
    months: MonthsUiState,
    pending: List<PendingNotification>?,
    settings: SettingsUiState,
    spendingViewModel: SpendingViewModel,
    monthsViewModel: MonthsViewModel,
    editorViewModel: PaymentEditorViewModel,
    pendingViewModel: PendingViewModel,
    settingsViewModel: SettingsViewModel,
    onSelectTab: (Tab) -> Unit,
    onOpenPayment: (Payment) -> Unit,
    onRequestDelete: (Payment) -> Unit,
    onAccess: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onExport: () -> Unit,
) {
    val pendingCount = pending?.size ?: 0
    when (selected) {
        Tab.INICIO -> HomeScreen(
            state = spending,
            pendingCount = pendingCount,
            onSelectRange = spendingViewModel::selectRange,
            onNextCurrency = spendingViewModel::selectNextCurrency,
            onOpenPending = { onSelectTab(Tab.PENDIENTES) },
            onExport = onExport,
            onOpenPayment = onOpenPayment,
        )
        Tab.MOVIMIENTOS -> MovementsScreen(
            state = spending,
            pendingCount = pendingCount,
            onOpenPending = { onSelectTab(Tab.PENDIENTES) },
            onExport = onExport,
            onSelectRange = spendingViewModel::selectRange,
            onQueryChange = spendingViewModel::setQuery,
            onAdd = editorViewModel::openNew,
            onOpenPayment = onOpenPayment,
            onRequestDelete = onRequestDelete,
        )
        Tab.MESES -> MonthsScreen(
            state = months,
            onSelectMonth = monthsViewModel::selectMonth,
            onNextCurrency = monthsViewModel::selectNextCurrency,
            onAddScheduled = editorViewModel::openNewScheduled,
            onStopScheduled = monthsViewModel::stopScheduled,
        )
        Tab.PENDIENTES -> PendingScreen(
            pending = pending,
            onConvert = editorViewModel::openPending,
            onIgnore = pendingViewModel::ignore,
        )
        Tab.AJUSTES -> SettingsScreen(
            state = settings,
            onOpenAccessSettings = onAccess,
            onToggleAlerts = onToggleAlerts,
            onSelectCurrency = settingsViewModel::setDefaultCurrency,
            onToggleSource = settingsViewModel::setSourceEnabled,
            onExport = onExport,
            onDeleteAll = settingsViewModel::deleteAllData,
        )
    }
}

@Composable
private fun DeletePaymentDialog(payment: Payment, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val amount = formatAmount(payment.amountMinor, payment.currency, locale)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Borrar pago") },
        text = { Text("Se borrará ${payment.merchant} por $amount. No se puede deshacer.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Borrar", color = Palette.Pink) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Palette.TextSecondary) } },
    )
}
