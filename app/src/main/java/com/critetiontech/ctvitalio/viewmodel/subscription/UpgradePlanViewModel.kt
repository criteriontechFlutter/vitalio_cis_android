package com.critetiontech.ctvitalio.viewmodel.subscription

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.AddOnOption
import com.critetiontech.ctvitalio.model.PaymentKind
import com.critetiontech.ctvitalio.model.PaymentMode
import com.critetiontech.ctvitalio.model.PlanOption
import com.critetiontech.ctvitalio.model.PlanPricing
import com.critetiontech.ctvitalio.model.SubscriptionBill
import com.critetiontech.ctvitalio.model.SubscriptionDetails
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// UI state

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

    /** Set once UpgradePatientPlan has succeeded, so a retry only re-sends the bill. */
    private var upgradedPlanId: Int? = null

    init { load() }

    fun load() {
        loadPaymentModes()
        viewModelScope.launch {
            _state.update { it.copy(loading = true, loadError = false) }
            try {
                val plansCall = async { AppDependencies.fetchSubscriptionPlans()().orThrow() }
                val addOnsCall = async { AppDependencies.fetchPlanAddOns()().orNull().orEmpty() }
                val current = async { currentSubscription() }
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
                val modes = AppDependencies.fetchPaymentModes()(clientId).orThrow()
                    .filter { it.id > 0 && it.status != false && !it.paymentMethodName.isNullOrBlank() }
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
                    AppDependencies.upgradePlan()(patient, plan.planId, s.selectedAddOnIds).orThrow()
                    upgradedPlanId = plan.planId
                }
                AppDependencies.addSubscriptionBill()(patient, s.toBill(plan.planId, pricing, paymentMode)).orThrow()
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

    /** The patient's plan as My Subscription shows it (served from the same cache). */
    private suspend fun currentSubscription(): SubscriptionDetails? {
        val patient = AppDependencies.prefs.getPatient() ?: return null
        return AppDependencies.fetchSubscription()(patient.pid, patient.clientId).orNull()
    }

    private fun UpgradePlanUiState.toBill(planId: Int, pricing: PlanPricing, paymentMode: PaymentMode) = SubscriptionBill(
        planId = planId,
        addOnIds = selectedAddOnIds,
        months = pricing.months,
        paymentModeId = paymentMode.id,
        subtotal = subtotal,
        discount = discount,
        total = total,
    )

    private fun <T> DomainResult<T>.orThrow(): T = when (this) {
        is DomainResult.Success -> data
        is DomainResult.Error -> throw exception
    }

    private fun <T> DomainResult<T>.orNull(): T? = (this as? DomainResult.Success)?.data

    companion object {
        /** Route argument: [MODE_RENEW] renews the current plan; anything else is an upgrade. */
        const val MODE_ARG = "mode"
        const val MODE_RENEW = "renew"
        private const val TAG = "UpgradePlanVM"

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
