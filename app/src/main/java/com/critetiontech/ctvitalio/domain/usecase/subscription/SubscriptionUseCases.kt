package com.critetiontech.ctvitalio.domain.usecase.subscription

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.SubscriptionRepository
import com.critetiontech.ctvitalio.model.AddOnOption
import com.critetiontech.ctvitalio.model.FeatureUsage
import com.critetiontech.ctvitalio.model.PatientBill
import com.critetiontech.ctvitalio.model.PaymentMode
import com.critetiontech.ctvitalio.model.PlanOption
import com.critetiontech.ctvitalio.model.SubscriptionBill
import com.critetiontech.ctvitalio.model.SubscriptionDetails
import com.critetiontech.ctvitalio.model.Patient
import java.time.LocalDateTime

class FetchSubscriptionUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(pid: Int, clientId: Int): DomainResult<SubscriptionDetails?> =
        repository.fetchSubscription(pid, clientId)
}

class FetchSubscriptionPlansUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(): DomainResult<List<PlanOption>> = repository.fetchPlans()
}

class FetchPlanAddOnsUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(): DomainResult<List<AddOnOption>> = repository.fetchAddOns()
}

class FetchPaymentModesUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(clientId: Int): DomainResult<List<PaymentMode>> = repository.fetchPaymentModes(clientId)
}

class UpgradePlanUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(patient: Patient, planId: Int, addOnIds: Set<Int>): DomainResult<Unit> =
        repository.upgradePlan(patient, planId, addOnIds)
}

class AddSubscriptionBillUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(patient: Patient, bill: SubscriptionBill): DomainResult<Unit> =
        repository.addBill(patient, bill)
}

/** The patient's subscription bills, newest first. */
class FetchPaymentHistoryUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(uhid: String, clientId: Int, pid: Int): DomainResult<List<PatientBill>> =
        when (val r = repository.fetchBills(uhid, clientId, pid)) {
            is DomainResult.Success -> DomainResult.Success(
                r.data.filter(PatientBill::isSubscription).sortedByDescending { it.dateTime ?: LocalDateTime.MIN }
            )
            is DomainResult.Error -> r
        }
}

class FetchFeatureUsageUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(pid: Int, planId: Int, featureId: Int): DomainResult<FeatureUsage> =
        repository.fetchFeatureUsage(pid, planId, featureId)
}

class LogFeatureUseUseCase(private val repository: SubscriptionRepository) {
    suspend operator fun invoke(pid: Int, planId: Int, featureId: Int, activityType: String, exhausted: Boolean): DomainResult<Unit> =
        repository.logFeatureUse(pid, planId, featureId, activityType, exhausted)
}
