package com.personal.paylog

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.personal.paylog.alerts.AlertDestination
import com.personal.paylog.alerts.alertDestination
import com.personal.paylog.ui.AppRoot
import com.personal.paylog.ui.ExportViewModel
import com.personal.paylog.ui.MonthsViewModel
import com.personal.paylog.ui.NavigationViewModel
import com.personal.paylog.ui.PaymentEditorViewModel
import com.personal.paylog.ui.PendingViewModel
import com.personal.paylog.ui.SettingsViewModel
import com.personal.paylog.ui.SpendingViewModel
import com.personal.paylog.ui.Tab
import com.personal.paylog.ui.VoucherViewModel
import com.personal.paylog.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    private val navigationViewModel: NavigationViewModel by viewModels { NavigationViewModel.Factory }
    private val spendingViewModel: SpendingViewModel by viewModels { SpendingViewModel.Factory }
    private val monthsViewModel: MonthsViewModel by viewModels { MonthsViewModel.Factory }
    private val editorViewModel: PaymentEditorViewModel by viewModels { PaymentEditorViewModel.Factory }
    private val voucherViewModel: VoucherViewModel by viewModels { VoucherViewModel.Factory }
    private val pendingViewModel: PendingViewModel by viewModels { PendingViewModel.Factory }
    private val settingsViewModel: SettingsViewModel by viewModels { SettingsViewModel.Factory }
    private val exportViewModel: ExportViewModel by viewModels { ExportViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
            // Skip on rotation or recents relaunch so an old alert intent does not reopen the voucher.
            openAlert(intent)
        }
        setContent {
            AppTheme {
                AppRoot(
                    navigationViewModel = navigationViewModel,
                    spendingViewModel = spendingViewModel,
                    monthsViewModel = monthsViewModel,
                    editorViewModel = editorViewModel,
                    voucherViewModel = voucherViewModel,
                    pendingViewModel = pendingViewModel,
                    settingsViewModel = settingsViewModel,
                    exportViewModel = exportViewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openAlert(intent)
    }

    override fun onResume() {
        super.onResume()
        settingsViewModel.refreshAccess()
        spendingViewModel.refreshNow()
        monthsViewModel.refresh()
    }

    private fun openAlert(intent: Intent) {
        when (val destination = intent.alertDestination()) {
            is AlertDestination.Voucher -> voucherViewModel.open(destination.paymentId)
            AlertDestination.Pending -> navigationViewModel.select(Tab.PENDIENTES)
            AlertDestination.Months -> navigationViewModel.select(Tab.MESES)
            null -> Unit
        }
    }
}
