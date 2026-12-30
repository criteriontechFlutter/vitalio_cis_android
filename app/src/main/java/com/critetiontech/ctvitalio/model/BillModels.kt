package com.critetiontech.ctvitalio.model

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
        /** The bill item subscription upgrades and renewals are billed under (see SubscriptionRepositoryImpl). */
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
