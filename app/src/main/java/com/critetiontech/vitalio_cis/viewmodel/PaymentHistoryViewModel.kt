package com.critetiontech.ctvitalio.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.config.ApiConfig
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.networking.RetrofitInstance
import com.critetiontech.ctvitalio.utils.AppGson
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/** One bill of api/Billing/FetchPreviousBills (billing service, 4088). */
data class PatientBill(
    val billMasterId: Long = 0,
    val billNumber: String? = null,
    /** "2026-12-21T12:07:49.137" */
    val billDateTime: String? = null,
    val billDate: String? = null,
    val totalAmount: Double? = null,
    val totalDiscount: Double? = null,
    val grandTotal: Double? = null,
    val paidAmount: Double? = null,
    val balanceAmount: Double? = null,
    val billItems: List<PatientBillItem>? = null,
    val paymentDetails: List<PatientBillPayment>? = null,
) {
    val dateTime: LocalDateTime?
        get() = runCatching { LocalDateTime.parse(billDateTime?.take(19)) }.getOrNull()
            ?: runCatching { LocalDate.parse(billDate?.take(10)).atStartOfDay() }.getOrNull()

    val amount: Double get() = grandTotal ?: totalAmount ?: 0.0
    val balance: Double get() = balanceAmount ?: 0.0
    val isPaid: Boolean get() = balance <= 0.0

    /** The plan bill item's name when the server sends one. */
    val itemName: String? get() = billItems.orEmpty().firstNotNullOfOrNull { it.itemName?.takeIf(String::isNotBlank) }

    val paymentMethods: String?
        get() = paymentDetails.orEmpty().mapNotNull { it.paymentMethodName?.trim()?.takeIf(String::isNotEmpty) }
            .distinct().joinToString(", ").ifEmpty { null }

    val isSubscription: Boolean get() = billItems.orEmpty().any { it.itemId == SUBSCRIPTION_ITEM_ID }

    companion object {
        /** The bill item subscription upgrades and renewals are billed under (see UpgradePlanViewModel). */
        const val SUBSCRIPTION_ITEM_ID = 1994
    }
}

data class PatientBillItem(
    val billItemId: Long? = null,
    val itemId: Int? = null,
    val itemName: String? = null,
    val itemCharge: Double? = null,
    val itemQuantity: Double? = null,
    val totalAmount: Double? = null,
    val totalDiscount: Double? = null,
)

data class PatientBillPayment(
    val paymentDetailId: Long? = null,
    val paymentModeId: Int? = null,
    val paymentMethodName: String? = null,
    val paymentAmount: Double? = null,
    val paymentTransactionNumber: String? = null,
)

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

    private val api by lazy { RetrofitInstance.createApiService(ApiConfig.MODULE_4088, includeAuthHeader = true) }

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
            try {
                val response = api.dynamicGet(
                    url = "${ApiConfig.MODULE_4088}$PATH",
                    params = mapOf("uhId" to patient.uhId, "clientId" to patient.clientId, "userId" to patient.pid, "pmId" to 0),
                )
                val text = (if (response.isSuccessful) response.body() else response.errorBody())?.string()
                val json = text?.let { runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull() }
                    ?: throw Exception("HTTP ${response.code()}")
                val value = json.get("responseValue")
                val bills = when {
                    value != null && value.isJsonArray -> AppGson.fromJson(value, Array<PatientBill>::class.java).toList()
                    // No bills yet comes back as status 0 / a message, not an empty array.
                    json.get("status")?.asInt == 0 && value?.isJsonPrimitive == true &&
                        value.asString.contains("no record", ignoreCase = true) -> emptyList()
                    json.get("status")?.asInt == 0 -> throw Exception(value?.toString() ?: "failure")
                    else -> emptyList()
                }
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = false,
                        bills = bills.filter(PatientBill::isSubscription)
                            .sortedByDescending { b -> b.dateTime ?: LocalDateTime.MIN },
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "load failed", e)
                // A failed pull-to-refresh keeps the list on screen.
                _state.update { it.copy(loading = false, refreshing = false, error = it.bills.isEmpty()) }
            }
        }
    }

    private companion object {
        const val TAG = "PaymentHistoryVM"
        const val PATH = "api/Billing/FetchPreviousBills"
    }
}
