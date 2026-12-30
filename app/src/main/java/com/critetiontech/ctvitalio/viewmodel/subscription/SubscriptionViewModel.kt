package com.critetiontech.ctvitalio.viewmodel.subscription

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.SubscriptionDetails
import com.critetiontech.ctvitalio.reminder.SubscriptionRenewalReminder
import com.critetiontech.ctvitalio.utils.MyApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SubscriptionUiState {
    data object Loading : SubscriptionUiState
    data object None : SubscriptionUiState
    data object Error : SubscriptionUiState
    data class Loaded(val plan: SubscriptionDetails) : SubscriptionUiState
}

class SubscriptionViewModel : ViewModel() {

    private val _state = MutableStateFlow<SubscriptionUiState>(SubscriptionUiState.Loading)
    val state: StateFlow<SubscriptionUiState> = _state.asStateFlow()

    /** True during a pull-to-refresh, while the current plan stays on screen. */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = SubscriptionUiState.Loading
            _state.value = fetch()
        }
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            val result = fetch()
            if (result !is SubscriptionUiState.Error || _state.value !is SubscriptionUiState.Loaded) _state.value = result
            _refreshing.value = false
        }
    }

    private suspend fun fetch(): SubscriptionUiState = loadSubscription()
}

/**
 * The signed-in patient's plan from GetSubscriptionDetailsByPid (the saved copy when offline).
 * Every load also updates [SubscriptionGate], so the app lock follows what the patient sees.
 */
internal suspend fun loadSubscription(): SubscriptionUiState {
    val patient = AppDependencies.prefs.getPatient()
    val result = run {
        if (patient == null || patient.pid <= 0 || patient.clientId <= 0) return@run SubscriptionUiState.Error
        when (val r = AppDependencies.fetchSubscription()(patient.pid, patient.clientId)) {
            is DomainResult.Success -> {
                val plan = r.data
                SubscriptionRenewalReminder.schedule(
                    MyApplication.appContext, plan?.planName, plan?.nextRenewalDate, active = plan?.isActive == true
                )
                if (plan == null) SubscriptionUiState.None else SubscriptionUiState.Loaded(plan)
            }
            is DomainResult.Error -> {
                Log.e("SubscriptionVM", "Load failed", r.exception)
                SubscriptionUiState.Error
            }
        }
    }
    SubscriptionGate.publish(patient?.pid ?: 0, result)
    return result
}
