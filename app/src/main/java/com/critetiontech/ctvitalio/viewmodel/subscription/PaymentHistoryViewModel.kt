package com.critetiontech.ctvitalio.viewmodel.subscription

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.PatientBill
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaymentHistoryUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: Boolean = false,
    /** Subscription bills, newest first. */
    val bills: List<PatientBill> = emptyList(),
)

class PaymentHistoryViewModel : ViewModel() {

    private val _state = MutableStateFlow(PaymentHistoryUiState())
    val state: StateFlow<PaymentHistoryUiState> = _state.asStateFlow()

    init { load() }

    fun load() = fetch(spinner = true)

    fun refresh() {
        if (!_state.value.refreshing) fetch(spinner = false)
    }

    private fun fetch(spinner: Boolean) {
        val patient = AppDependencies.prefs.getPatient()
        if (patient == null || patient.uhId.isNullOrBlank() || patient.clientId <= 0) {
            _state.update { it.copy(loading = false, error = true) }
            return
        }
        viewModelScope.launch {
            _state.update { if (spinner) it.copy(loading = true, error = false) else it.copy(refreshing = true) }
            when (val r = AppDependencies.fetchPaymentHistory()(patient.uhId, patient.clientId, patient.pid)) {
                is DomainResult.Success -> _state.update {
                    it.copy(loading = false, refreshing = false, error = false, bills = r.data)
                }
                is DomainResult.Error -> {
                    Log.e(TAG, "load failed", r.exception)
                    // A failed pull-to-refresh keeps the list on screen.
                    _state.update { it.copy(loading = false, refreshing = false, error = it.bills.isEmpty()) }
                }
            }
        }
    }

    private companion object {
        const val TAG = "PaymentHistoryVM"
    }
}
