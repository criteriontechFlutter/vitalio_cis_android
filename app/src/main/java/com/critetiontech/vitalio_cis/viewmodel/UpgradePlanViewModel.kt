package com.critetiontech.ctvitalio.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.config.ApiConfig
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.networking.RetrofitInstance
import com.critetiontech.ctvitalio.utils.AppGson
import com.critetiontech.ctvitalio.utils.Patient
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

// ─── API models ───────────────────────────────────────────────────────────────

/** One row of api/SubscriptionPlan/GetAllSubscriptionPlans. */
data class PlanOption(
    val planId: Int = 0,
    val planName: String? = null,
    val subHeading: String? = null,
    val shortDescription: String? = null,
    val planCategory: Int? = null,
    /** e.g. "Tier 02" */
    val planTier: String? = null,
    /** Newline-separated feature list, used when [features] is empty. */
    val featuresDescription: String? = null,
    val planStatus: Boolean? = null,
    val pricing: List<PlanPricing>? = null,
    val offers: List<PlanOffer>? = null,
    val features: List<PlanFeature>? = null,
) {
    val enabledPricing: List<PlanPricing> get() = pricing.orEmpty().filter { it.isEnabled != false }

    /** Feature names to list on the card: the structured list, else the description's lines. */
    val featureLines: List<String>
        get() = features.orEmpty().filter { it.isActive != false }.mapNotNull { f ->
            f.featureName?.trim()?.takeIf { it.isNotEmpty() }?.let { name ->
                when {
                    f.accessType.equals("Limited", ignoreCase = true) && (f.usageLimit ?: 0) > 0 -> "$name (Cap ${f.usageLimit}/Mo)"
                    else -> name
                }
            }
        }.ifEmpty {
            featuresDescription.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        }

    /** "TIER 02 (Smart Monitoring)" */
    val displayName: String
        get() {
            val tier = planTier?.trim()?.uppercase().orEmpty()
            val name = planName?.trim()?.lowercase()?.split(" ")
                ?.joinToString(" ") { w -> w.replaceFirstChar { it.titlecase(Locale.ROOT) } }.orEmpty()
            return when {
                tier.isNotEmpty() && name.isNotEmpty() -> "$tier ($name)"
                else -> tier.ifEmpty { name }
            }
        }
}

data class PlanPricing(
    val pricingId: Int = 0,
    val billingCycleMonths: Int? = null,
    /** "Monthly", "Quarterly", … */
    val cycleName: String? = null,
    val price: Double? = null,
    val discountPercent: Double? = null,
    val discountPrice: Double? = null,
    val discountPeriodMonths: Int? = null,
    val isEnabled: Boolean? = null,
) {
    val listPrice: Double get() = price ?: discountPrice ?: 0.0
    /** What the patient pays for this cycle. */
    val payable: Double get() = discountPrice?.takeIf { it > 0 } ?: listPrice
    val months: Int get() = (billingCycleMonths ?: 1).coerceAtLeast(1)
}

data class PlanOffer(
    val offerId: Int = 0,
    val offerName: String? = null,
    val offerBenefit: String? = null,
)

data class PlanFeature(
    val featureId: Int? = null,
    val featureName: String? = null,
    val accessType: String? = null,
    val usageLimit: Int? = null,
    val isActive: Boolean? = null,
)

/** One row of api/FeatureAddOn/GetAllFeatureAddOn. */
data class AddOnOption(
    val id: Int = 0,
    val name: String? = null,
    val description: String? = null,
    val pricePerMonth: Double? = null,
    val clinicCount: Int? = null,
)

/** One row of api/PaymentModeMaster/GetPaymentModeMaster (service 4119): a payment choice on Confirm & Pay. */
data class PaymentMode(
    val id: Int = 0,
    val paymentMethodName: String? = null,
    val status: Boolean? = null,
) {
    /** What the name says the mode is, for its icon and subtitle. */
    val kind: PaymentKind
        get() {
            val n = paymentMethodName.orEmpty().lowercase(Locale.ROOT)
            return when {
                "upi" in n -> PaymentKind.UPI
                "card" in n -> PaymentKind.CARD
                "net" in n || "online" in n || "bank" in n -> PaymentKind.ONLINE
                "cheque" in n || "check" in n -> PaymentKind.CHEQUE
                "cash" in n -> PaymentKind.CASH
                else -> PaymentKind.OTHER
            }
        }
}

enum class PaymentKind { UPI, CARD, ONLINE, CHEQUE, CASH, OTHER }

// ─── UI state ─────────────────────────────────────────────────────────────────

enum class UpgradeStep { CHOOSE, CONFIRM, DONE }

data class UpgradePlanUiState(
    /** Renewing the current plan: straight to Confirm & Pay, titled "Renew Plan". */
    val renew: Boolean = false,
    val loading: Boolean = true,
    val loadError: Boolean = false,
    val plans: List<PlanOption> = emptyList(),
    val addOns: List<AddOnOption> = emptyList(),
    /** planId of the patient's current plan, when it could be matched. */
    val currentPlanId: Int? = null,
    val selectedPlanId: Int? = null,
    val selectedPricingId: Int? = null,
    val selectedAddOnIds: Set<Int> = emptySet(),
    val step: UpgradeStep = UpgradeStep.CHOOSE,
    /** From PaymentModeMaster; empty until loaded, or when that call failed. */
    val paymentModes: List<PaymentMode> = emptyList(),
    val paymentModesLoading: Boolean = false,
    val paymentModesError: Boolean = false,
    val selectedPaymentModeId: Int? = null,
    /** Masked mobile shown under UPI, e.g. 848*****24. */
    val maskedMobile: String? = null,
    val submitting: Boolean = false,
    /** Message shown on Confirm & Pay when the upgrade or the bill failed. */
    val submitError: String? = null,
) {
    val selectedPlan: PlanOption? get() = plans.firstOrNull { it.planId == selectedPlanId }
    val selectedPricing: PlanPricing?
        get() = selectedPlan?.enabledPricing?.let { list -> list.firstOrNull { it.pricingId == selectedPricingId } ?: list.firstOrNull() }
    val selectedAddOns: List<AddOnOption> get() = addOns.filter { it.id in selectedAddOnIds }

    val months: Int get() = selectedPricing?.months ?: 1
    val planListPrice: Double get() = selectedPricing?.listPrice ?: 0.0
    val planPayable: Double get() = selectedPricing?.payable ?: 0.0
    /** Add-ons are priced per month, billed for the whole cycle (as the web billing page does). */
    val addOnTotal: Double get() = selectedAddOns.sumOf { it.pricePerMonth ?: 0.0 } * months
    val discount: Double get() = (planListPrice - planPayable).coerceAtLeast(0.0)
    val subtotal: Double get() = planListPrice + addOnTotal
    val taxes: Double get() = 0.0
    val total: Double get() = planPayable + addOnTotal + taxes

    val selectedPaymentMode: PaymentMode? get() = paymentModes.firstOrNull { it.id == selectedPaymentModeId }

    /** Continue needs a plan, and (unless renewing) something to change: another plan or an add-on. */
    val canContinue: Boolean
        get() = selectedPlan != null && selectedPricing != null &&
            (renew || selectedPlanId != currentPlanId || selectedAddOnIds.isNotEmpty())
}

/**
 * Upgrade Plan → Confirm & Pay → done, or (renew mode) straight to Confirm & Pay for the current
 * plan. On pay: api/PatientRegistration/UpgradePatientPlan, then, once that succeeds,
 * Billing/AddBill (billing service, port 4088) for the amount.
 */
class UpgradePlanViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val renew: Boolean = savedStateHandle.get<String>(MODE_ARG) == MODE_RENEW

    private val _state = MutableStateFlow(UpgradePlanUiState(renew = renew))
    val state: StateFlow<UpgradePlanUiState> = _state.asStateFlow()

    private val api by lazy { RetrofitInstance.createApiService(ApiConfig.MODULE_4082, includeAuthHeader = true) }
    private val billingApi by lazy { RetrofitInstance.createApiService(ApiConfig.MODULE_4088, includeAuthHeader = true) }

    /** Set once UpgradePatientPlan has succeeded, so a retry only re-sends the bill. */
    private var upgradedPlanId: Int? = null

    init { load() }

    fun load() {
        loadPaymentModes()
        viewModelScope.launch {
            _state.update { it.copy(loading = true, loadError = false) }
            try {
                val plansCall = async { getList("api/SubscriptionPlan/GetAllSubscriptionPlans", Array<PlanOption>::class.java) }
                val addOnsCall = async { runCatching { getList("api/FeatureAddOn/GetAllFeatureAddOn", Array<AddOnOption>::class.java) }.getOrDefault(emptyList()) }
                val current = async { runCatching { currentSubscription() }.getOrNull() }
                val plans = plansCall.await()
                    .filter { it.planStatus != false && it.planId > 0 && it.enabledPricing.isNotEmpty() }
                    .sortedWith(compareBy({ it.planCategory ?: Int.MAX_VALUE }, { it.planTier.orEmpty() }, { it.planId }))
                val sub = current.await()
                // The server's planId; name + tier only for an older response without it.
                val currentPlanId = sub?.let { cur ->
                    plans.firstOrNull { it.planId == cur.planId && cur.planId > 0 }?.planId
                        ?: plans.firstOrNull { p ->
                            p.planName.equals(cur.planName?.trim(), ignoreCase = true) &&
                                (cur.planTier.isNullOrBlank() || p.planTier.equals(cur.planTier.trim(), ignoreCase = true))
                        }?.planId
                }
                // Renew: the current plan, at the price it was taken at. Upgrade: the plan after
                // the current one (a real upgrade), else the current one.
                val preselectId = if (renew) currentPlanId else currentPlanId?.let { nextAfter(plans, it) ?: it }
                val preselect = plans.firstOrNull { it.planId == preselectId } ?: plans.firstOrNull().takeUnless { renew }
                val pricing = preselect?.enabledPricing?.let { list ->
                    (if (renew) list.firstOrNull { it.listPrice == sub?.pricePerMonth || it.payable == sub?.pricePerMonth } else null)
                        ?: list.firstOrNull()
                }
                if (renew && preselect == null) throw IllegalStateException("Current plan not found among the plans")
                _state.update {
                    it.copy(
                        loading = false,
                        plans = plans,
                        addOns = addOnsCall.await().filter { a -> a.id > 0 && !a.name.isNullOrBlank() },
                        currentPlanId = currentPlanId,
                        selectedPlanId = preselect?.planId,
                        selectedPricingId = pricing?.pricingId,
                        step = if (renew) UpgradeStep.CONFIRM else it.step,
                        maskedMobile = maskMobile(AppDependencies.prefs.getPatient()?.mobileNo),
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "load failed", e)
                _state.update { it.copy(loading = false, loadError = true) }
            }
        }
    }

    fun selectPlan(planId: Int) = _state.update { s ->
        if (s.selectedPlanId == planId) s
        else s.copy(selectedPlanId = planId, selectedPricingId = s.plans.firstOrNull { it.planId == planId }?.enabledPricing?.firstOrNull()?.pricingId)
    }

    fun selectPricing(pricingId: Int) = _state.update { it.copy(selectedPricingId = pricingId) }

    fun toggleAddOn(id: Int) = _state.update { s ->
        s.copy(selectedAddOnIds = if (id in s.selectedAddOnIds) s.selectedAddOnIds - id else s.selectedAddOnIds + id)
    }

    fun selectPaymentMode(id: Int) = _state.update { it.copy(selectedPaymentModeId = id) }

    /** PaymentModeMaster for the patient's client; UPI is preselected when there is one. */
    fun loadPaymentModes() {
        val clientId = AppDependencies.prefs.getPatient()?.clientId ?: return
        viewModelScope.launch {
            _state.update { it.copy(paymentModesLoading = true, paymentModesError = false) }
            try {
                val modes = getList(
                    "api/PaymentModeMaster/GetPaymentModeMaster",
                    Array<PaymentMode>::class.java,
                    baseUrl = ApiConfig.MODULE_4119,
                    params = mapOf("clientId" to clientId),
                ).filter { it.id > 0 && it.status != false && !it.paymentMethodName.isNullOrBlank() }
                    // UPI first, as in the design; the server's order otherwise.
                    .sortedBy { if (it.kind == PaymentKind.UPI) 0 else 1 }
                _state.update { s ->
                    val keep = s.selectedPaymentModeId?.takeIf { id -> modes.any { it.id == id } }
                    s.copy(
                        paymentModesLoading = false,
                        paymentModes = modes,
                        selectedPaymentModeId = keep ?: (modes.firstOrNull { it.kind == PaymentKind.UPI } ?: modes.firstOrNull())?.id,
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "payment modes failed", e)
                _state.update { it.copy(paymentModesLoading = false, paymentModesError = true) }
            }
        }
    }

    fun toConfirm() = _state.update { if (it.canContinue) it.copy(step = UpgradeStep.CONFIRM, submitError = null) else it }

    /** Back from Confirm & Pay; false when the screen itself should close. */
    fun back(): Boolean {
        val s = _state.value
        if (s.step == UpgradeStep.CONFIRM && !s.submitting && !renew) {
            // Once the plan has been upgraded, going back would let a different plan be billed.
            if (upgradedPlanId != null) return false
            _state.update { it.copy(step = UpgradeStep.CHOOSE, submitError = null) }
            return true
        }
        return false
    }

    fun pay() {
        val s = _state.value
        if (s.submitting) return
        val plan = s.selectedPlan ?: return
        val pricing = s.selectedPricing ?: return
        val paymentMode = s.selectedPaymentMode ?: return
        val patient = AppDependencies.prefs.getPatient()
        if (patient == null || patient.pid <= 0 || patient.clientId <= 0) {
            _state.update { it.copy(submitError = "Session expired. Please log in again.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, submitError = null) }
            try {
                if (upgradedPlanId != plan.planId) {
                    upgradePlan(patient, plan.planId, s.selectedAddOnIds)
                    upgradedPlanId = plan.planId
                }
                addBill(patient, s, pricing, paymentMode)
                _state.update { it.copy(submitting = false, step = UpgradeStep.DONE) }
                // Paid: unlock the app as soon as the server shows the plan active.
                SubscriptionGate.refresh(force = true)
            } catch (e: Exception) {
                Log.e(TAG, "pay failed", e)
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please try again."
                _state.update {
                    it.copy(
                        submitting = false,
                        submitError = if (upgradedPlanId != null) "Your plan was upgraded, but the bill couldn't be saved: $msg" else msg,
                    )
                }
            }
        }
    }

    // ─── API calls ────────────────────────────────────────────────────────────

    private suspend fun <T> getList(
        path: String,
        type: Class<Array<T>>,
        baseUrl: String = ApiConfig.MODULE_4082,
        params: Map<String, Any> = emptyMap(),
    ): List<T> {
        val response = api.dynamicGet(url = "$baseUrl$path", params = params)
        val json = response.parseJson() ?: throw Exception("HTTP ${response.code()} on $path")
        if (json.status() == 0) throw Exception(json.message() ?: "Failed: $path")
        val value = json.get("responseValue")?.takeIf { it.isJsonArray } ?: return emptyList()
        return AppGson.fromJson(value, type).toList()
    }

    /** The patient's plan as My Subscription shows it (served from the same cache). */
    private suspend fun currentSubscription(): SubscriptionDetails? {
        val patient = AppDependencies.prefs.getPatient() ?: return null
        val body = fetchCached(
            cacheKey = "subscription_${patient.pid}",
            path = "api/PatientRegistration/GetSubscriptionDetailsByPid",
            params = mapOf("pid" to patient.pid, "ClientId" to patient.clientId),
            emptyBody = """{"status":1,"responseValue":[]}""",
        ) ?: return null
        val value = JsonParser.parseString(body).asJsonObject.get("responseValue")?.takeIf { it.isJsonArray } ?: return null
        val plans = AppGson.fromJson(value, Array<SubscriptionDetails>::class.java).toList()
        return plans.firstOrNull { it.isActive } ?: plans.firstOrNull()
    }

    /** POST api/PatientRegistration/UpgradePatientPlan — query parameters, no body. */
    private suspend fun upgradePlan(patient: Patient, planId: Int, addOnIds: Set<Int>) {
        val addOnJson = AppGson.toJson(addOnIds.map { mapOf("addOnId" to it) })
        val params = mapOf<String, Any>(
            "pid" to patient.pid,
            "packageId" to planId,
            "addOnjson" to java.net.URLEncoder.encode(addOnJson, "UTF-8"),
            "clientId" to patient.clientId,
        )
        val response = api.queryDynamicRawPost(url = "${ApiConfig.MODULE_4082}$UPGRADE_PATH", params = params)
        val json = response.parseJson()
        if (!response.isSuccessful || json?.status() != 1) {
            throw Exception(json?.message()?.takeUnless { it.equals("failure", true) } ?: "Couldn't upgrade the plan (HTTP ${response.code()})")
        }
    }

    /** POST Billing/AddBill on the billing service, for the plan and add-ons just upgraded to. */
    private suspend fun addBill(patient: Patient, s: UpgradePlanUiState, pricing: PlanPricing, paymentMode: PaymentMode) {
        val total = s.total
        val today = LocalDate.now()
        val jsonData = listOf(
            linkedMapOf(
                "id" to 1,
                "categoryId" to BILL_CATEGORY_ID,
                "itemId" to BILL_ITEM_ID,
                "itemCharge" to total,
                "itemQuantity" to 1,
                "totalAmount" to String.format(Locale.US, "%.2f", total),
                "consultationFeeId" to 0,
            )
        )
        val copayment = linkedMapOf(
            "paymentModeId" to paymentMode.id.toString(),
            "paymentTransactionNumber" to "",
            "amount" to total,
            "UserId" to patient.pid,
            "ClientId" to patient.clientId,
            "isPartial" to "1",
        )
        val body = linkedMapOf<String, Any>(
            "jsonData" to AppGson.toJson(jsonData),
            "jsonCopayment" to AppGson.toJson(copayment),
            "UserId" to patient.pid,
            "ClientId" to patient.clientId,
            "uhid" to patient.uhId.orEmpty(),
            "pmid" to 0,
            "deptId" to 0,
            "crNo" to patient.crNo.orEmpty(),
            "totalAmount" to s.subtotal,
            "totalPaybleAmount" to total,
            "totalDiscount" to s.discount,
            "totalPaidAmount" to total,
            "totalBalanceAmount" to 0,
            "discountRemark" to "",
            // Same subscription fields as the web billing page (SubcriptionBilling.jsx).
            "isFromSubscription" to true,
            "packageId" to (s.selectedPlanId ?: 0),
            "addonJsons" to AppGson.toJson(s.selectedAddOnIds.map { mapOf("addOnId" to it) }),
            "doctorId" to 0,
            "fromDate" to today.toString(),
            "toDate" to today.plusMonths(pricing.months.toLong()).toString(),
        )
        val response = billingApi.dynamicRawPost(url = "${ApiConfig.MODULE_4088}$ADD_BILL_PATH", body = body)
        val json = response.parseJson()
        if (!response.isSuccessful || json?.status() != 1) {
            throw Exception(json?.message()?.takeUnless { it.equals("failure", true) } ?: "HTTP ${response.code()}")
        }
    }

    private fun retrofit2.Response<okhttp3.ResponseBody>.parseJson(): JsonObject? {
        val text = (if (isSuccessful) body() else errorBody())?.string()
        return text?.let { runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull() }
    }

    private fun JsonObject.status(): Int? =
        get("status")?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asInt }.getOrNull() }

    private fun JsonObject.message(): String? =
        get("message")?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }

    companion object {
        /** Route argument: [MODE_RENEW] renews the current plan; anything else is an upgrade. */
        const val MODE_ARG = "mode"
        const val MODE_RENEW = "renew"
        private const val TAG = "UpgradePlanVM"
        private const val UPGRADE_PATH = "api/PatientRegistration/UpgradePatientPlan"
        private const val ADD_BILL_PATH = "api/Billing/AddBill"
        /** The subscription-upgrade bill item, as given for this flow. */
        private const val BILL_CATEGORY_ID = 1005
        private const val BILL_ITEM_ID = 1994

        /** The plan listed right after [planId], to preselect a real upgrade. */
        private fun nextAfter(plans: List<PlanOption>, planId: Int): Int? {
            val i = plans.indexOfFirst { it.planId == planId }
            return plans.getOrNull(i + 1)?.planId
        }

        private fun maskMobile(mobile: String?): String? {
            val digits = mobile?.filter { it.isDigit() }?.takeLast(10) ?: return null
            if (digits.length < 6) return null
            return digits.take(3) + "*".repeat(digits.length - 5) + digits.takeLast(2)
        }
    }
}
