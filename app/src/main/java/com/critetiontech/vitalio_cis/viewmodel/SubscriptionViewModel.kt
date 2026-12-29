package com.critetiontech.ctvitalio.viewmodel

import com.critetiontech.ctvitalio.utils.AppGson

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.reminder.SubscriptionRenewalReminder
import com.critetiontech.ctvitalio.utils.MyApplication
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One row of api/PatientRegistration/GetSubscriptionDetailsByPid. */
data class SubscriptionDetails(
    val planId: Int = 0,
    @SerializedName("pId") val pid: Int = 0,
    val clientId: Int = 0,
    val planTier: String? = null,
    val planName: String? = null,
    val pricePerMonth: Double? = null,
    val status: String? = null,
    val renewsInDays: Int? = null,
    val nextRenewalDate: String? = null,
    val planStartDate: String? = null,
    val validityMonths: Int? = null,
    val validityText: String? = null,
    /** JSON array sent as a string, e.g. [{"FeatureName":"Video Consultation","accessType":"Limited","usageLimit":4}]. */
    val features: String? = null,
) {
    val isActive: Boolean get() = status.equals("Active", ignoreCase = true)

    /**
     * The plan has run out: no longer usable, renewing is offered. Besides the server's status,
     * a renewal date already behind us counts, in case the server has not flipped the status yet.
     */
    val isExpired: Boolean
        get() = status?.trim()?.lowercase() in EXPIRED_STATUSES ||
            (renewsInDays ?: 0) < 0 ||
            SubscriptionRenewalReminder.parseRenewalDate(nextRenewalDate)?.isBefore(java.time.LocalDate.now()) == true

    val parsedFeatures: List<SubscriptionFeature>
        get() = try {
            if (features.isNullOrBlank()) emptyList()
            else AppGson.fromJson<List<SubscriptionFeature>>(features, object : TypeToken<List<SubscriptionFeature>>() {}.type)
                ?.filter { !it.featureName.isNullOrBlank() }.orEmpty()
        } catch (e: Exception) {
            emptyList()
        }
}

private val EXPIRED_STATUSES = setOf("expired", "inactive", "ended", "lapsed")

data class SubscriptionFeature(
    /** Feature master id: fixed, the key that opens app modules (see [com.critetiontech.ctvitalio.config.PlanFeatures]). */
    @SerializedName("id", alternate = ["featureId"]) val id: Int = 0,
    @SerializedName("FeatureName", alternate = ["featureName"]) val featureName: String? = null,
    val accessType: String? = null,
    val usageLimit: Int? = null,
    val availability: String? = null,
) {
    val isFull: Boolean get() = accessType.equals("Full", ignoreCase = true)
}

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
        try {
            // Saved copy is shown when offline; "No record found" is cached as an empty list
            val body = fetchCached(
                cacheKey = "subscription_${patient.pid}",
                path = "api/PatientRegistration/GetSubscriptionDetailsByPid",
                params = mapOf("pid" to patient.pid, "ClientId" to patient.clientId),
                emptyBody = """{"status":1,"responseValue":[]}""",
            ) ?: return@run SubscriptionUiState.Error
            val value = JsonParser.parseString(body).asJsonObject.get("responseValue")
            if (value == null || !value.isJsonArray) return@run SubscriptionUiState.Error
            val plans = AppGson.fromJson(value, Array<SubscriptionDetails>::class.java).toList()
            // Prefer the active plan if the server ever sends history alongside it.
            val plan = plans.firstOrNull { it.isActive } ?: plans.firstOrNull()
            SubscriptionRenewalReminder.schedule(
                MyApplication.appContext, plan?.planName, plan?.nextRenewalDate, active = plan?.isActive == true
            )
            if (plan == null) SubscriptionUiState.None else SubscriptionUiState.Loaded(plan)
        } catch (e: Exception) {
            Log.e("SubscriptionVM", "Load failed", e)
            SubscriptionUiState.Error
        }
    }
    SubscriptionGate.publish(patient?.pid ?: 0, result)
    return result
}
