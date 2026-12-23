package com.personal.paylog.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.paylog.PaylogApp
import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.PendingNotification
import com.personal.paylog.data.SettingsStore
import com.personal.paylog.domain.Cadence
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.PaymentDraft
import com.personal.paylog.domain.PaymentSource
import com.personal.paylog.domain.findAmount
import com.personal.paylog.domain.formatAmountInput
import com.personal.paylog.domain.parseAmountInput
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class EditorMode { NEW, EDIT, FROM_PENDING }

/**
 * Text the user types lives in [TextFieldState]s owned by the view model, so keystrokes never round-trip
 * through a flow and survive rotation. A new instance is created for every opened payment.
 */
class EditorFields(amount: String, merchant: String, cardLabel: String = "", note: String = "") {
    val amount = TextFieldState(amount)
    val merchant = TextFieldState(merchant)
    val cardLabel = TextFieldState(cardLabel)
    val note = TextFieldState(note)
}

data class EditorUiState(
    val mode: EditorMode,
    val fields: EditorFields,
    val currency: String,
    val paidAt: ZonedDateTime,
    val source: PaymentSource,
    val cadence: Cadence? = null,
    val amountError: Boolean = false,
    val merchantError: Boolean = false,
    val isSaving: Boolean = false,
    /** Saved or deleted: the sheet animates out and then calls [PaymentEditorViewModel.close]. */
    val isDone: Boolean = false,
)

class PaymentEditorViewModel(
    private val repository: PaymentRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    private val editor = MutableStateFlow<EditorUiState?>(null)
    val state: StateFlow<EditorUiState?> = editor.asStateFlow()
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()
    private var editedId: Long? = null
    private var generation = 0
    private var errorWatch: Job? = null

    fun openNew() {
        openNew(null)
    }

    fun openNewScheduled() {
        openNew(Cadence.MONTHLY)
    }

    private fun openNew(cadence: Cadence?) {
        val request = ++generation
        viewModelScope.launch {
            val currency = settingsStore.settings.first().defaultCurrency
            if (request != generation) return@launch
            show(
                id = null,
                state = EditorUiState(
                    mode = EditorMode.NEW,
                    fields = EditorFields(amount = "", merchant = ""),
                    currency = currency,
                    paidAt = ZonedDateTime.now(),
                    source = PaymentSource.MANUAL,
                    cadence = cadence,
                ),
            )
        }
    }

    fun openPayment(payment: Payment) {
        generation++
        show(
            id = payment.id,
            state = EditorUiState(
                mode = EditorMode.EDIT,
                fields = EditorFields(
                    amount = formatAmountInput(payment.amountMinor, payment.currency),
                    merchant = payment.merchant,
                    cardLabel = payment.cardLabel.orEmpty(),
                    note = payment.note.orEmpty(),
                ),
                currency = payment.currency,
                paidAt = payment.paidAt.atZone(ZoneId.systemDefault()),
                source = payment.source,
            ),
        )
    }

    fun openPending(pending: PendingNotification) {
        val request = ++generation
        viewModelScope.launch {
            val defaultCurrency = settingsStore.settings.first().defaultCurrency
            if (request != generation) return@launch
            val content = pending.content
            val amount = listOf(content.text, content.bigText, content.title).firstNotNullOfOrNull {
                it?.let { text -> findAmount(text, defaultCurrency) }
            }
            val merchant = content.title
                ?.takeIf { it.isNotBlank() && findAmount(it, defaultCurrency) == null }
                .orEmpty()
            show(
                id = pending.id,
                state = EditorUiState(
                    mode = EditorMode.FROM_PENDING,
                    fields = EditorFields(
                        amount = amount?.let { formatAmountInput(it.amountMinor, it.currency) }.orEmpty(),
                        merchant = merchant,
                    ),
                    currency = amount?.currency ?: defaultCurrency,
                    paidAt = pending.postedAt.atZone(ZoneId.systemDefault()),
                    source = PaymentSource.WALLET,
                ),
            )
        }
    }

    fun onCurrencyChange(currency: String) = edit { it.copy(currency = currency, amountError = false) }

    fun onPaidAtChange(paidAt: ZonedDateTime) = edit { it.copy(paidAt = paidAt) }

    fun onCadenceChange(cadence: Cadence?) {
        edit { if (it.mode == EditorMode.NEW) it.copy(cadence = cadence) else it }
    }

    fun save() {
        val current = editor.value ?: return
        if (current.isSaving) return
        val draft = validate(current) ?: return
        val id = editedId
        val request = generation
        editor.value = current.copy(isSaving = true)
        viewModelScope.launch {
            val message = persist(current.mode, id, draft, current.cadence)
            if (generation == request) edit { it.copy(isDone = true) }
            if (message != null) messageChannel.send(message)
        }
    }

    fun delete() {
        val current = editor.value ?: return
        if (current.isSaving || current.mode != EditorMode.EDIT) return
        val id = checkNotNull(editedId)
        val request = generation
        editor.value = current.copy(isSaving = true)
        viewModelScope.launch {
            repository.delete(id)
            if (generation == request) edit { it.copy(isDone = true) }
        }
    }

    fun close() {
        generation++
        errorWatch?.cancel()
        errorWatch = null
        editedId = null
        editor.value = null
    }

    private fun show(id: Long?, state: EditorUiState) {
        errorWatch?.cancel()
        editedId = id
        editor.value = state
        val fields = state.fields
        errorWatch = viewModelScope.launch {
            launch { fields.amount.edits().collect { edit { it.copy(amountError = false) } } }
            launch { fields.merchant.edits().collect { edit { it.copy(merchantError = false) } } }
        }
    }

    private fun edit(change: (EditorUiState) -> EditorUiState) {
        editor.value = editor.value?.let(change)
    }

    private fun validate(current: EditorUiState): PaymentDraft? {
        val fields = current.fields
        val amount = parseAmountInput(fields.amount.text.toString(), current.currency)
        val merchant = fields.merchant.text.toString()
        val merchantError = merchant.isBlank()
        if (amount == null || merchantError) {
            editor.value = current.copy(amountError = amount == null, merchantError = merchantError)
            return null
        }
        return PaymentDraft(
            amountMinor = amount,
            currency = current.currency,
            merchant = merchant.trim(),
            cardLabel = fields.cardLabel.text.toString().trim().ifBlank { null },
            note = fields.note.text.toString().trim().ifBlank { null },
            paidAt = current.paidAt.toInstant(),
        )
    }

    private suspend fun persist(
        mode: EditorMode,
        id: Long?,
        draft: PaymentDraft,
        cadence: Cadence?,
    ): String? = when (mode) {
        EditorMode.NEW -> {
            if (cadence == null) {
                repository.addManual(draft)
            } else {
                repository.addScheduled(draft, cadence, ZonedDateTime.now())
            }
            null
        }
        EditorMode.EDIT -> if (repository.update(checkNotNull(id), draft)) null else "Este pago ya no existe"
        EditorMode.FROM_PENDING -> if (repository.convertPending(checkNotNull(id), draft)) {
            null
        } else {
            "Esta notificación ya fue procesada"
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PaylogApp
                PaymentEditorViewModel(app.repository, app.settingsStore)
            }
        }
    }
}

/** Emits only when the text changes after collection starts; selection moves are ignored. */
private fun TextFieldState.edits(): Flow<String> = snapshotFlow { text.toString() }.drop(1)
