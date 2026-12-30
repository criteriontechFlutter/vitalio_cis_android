package com.critetiontech.ctvitalio.domain.repository

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.AddOnOption
import com.critetiontech.ctvitalio.model.FeatureUsage
import com.critetiontech.ctvitalio.model.PatientBill
import com.critetiontech.ctvitalio.model.PaymentMode
import com.critetiontech.ctvitalio.model.PlanOption
import com.critetiontech.ctvitalio.model.SubscriptionBill
import com.critetiontech.ctvitalio.model.SubscriptionDetails
import com.critetiontech.ctvitalio.model.Patient

/** The patient's plan, the plans on sale, paying for them, and the plan's usage limits. */
interface SubscriptionRepository {
    /** The patient's plan (the saved copy when offline); null when they have none. */
    suspend fun fetchSubscription(pid: Int, clientId: Int): DomainResult<SubscriptionDetails?>
    suspend fun fetchPlans(): DomainResult<List<PlanOption>>
    suspend fun fetchAddOns(): DomainResult<List<AddOnOption>>
    suspend fun fetchPaymentModes(clientId: Int): DomainResult<List<PaymentMode>>
    suspend fun upgradePlan(patient: Patient, planId: Int, addOnIds: Set<Int>): DomainResult<Unit>
    suspend fun addBill(patient: Patient, bill: SubscriptionBill): DomainResult<Unit>
    /** Every bill of the patient, not only subscriptions. */
    suspend fun fetchBills(uhid: String, clientId: Int, pid: Int): DomainResult<List<PatientBill>>
    suspend fun fetchFeatureUsage(pid: Int, planId: Int, featureId: Int): DomainResult<FeatureUsage>
    suspend fun logFeatureUse(pid: Int, planId: Int, featureId: Int, activityType: String, exhausted: Boolean): DomainResult<Unit>
}
