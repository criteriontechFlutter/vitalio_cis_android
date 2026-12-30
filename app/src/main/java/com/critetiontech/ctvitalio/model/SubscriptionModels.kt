package com.critetiontech.ctvitalio.model

import com.critetiontech.ctvitalio.utils.AppGson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
            parseRenewalDate(nextRenewalDate)?.isBefore(java.time.LocalDate.now()) == true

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

/** The API sends "12 Dec 2026". */
private val RENEWAL_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun parseRenewalDate(raw: String?): LocalDate? =
    raw?.trim()?.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it, RENEWAL_DATE) }.getOrNull() }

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

/** What is billed when a plan is upgraded or renewed. */
data class SubscriptionBill(
    val planId: Int,
    val addOnIds: Set<Int>,
    val months: Int,
    val paymentModeId: Int,
    val subtotal: Double,
    val discount: Double,
    val total: Double,
)

/** How much of a plan feature's allowance is used. */
data class FeatureUsage(val limit: Int, val used: Int, val exceeded: Boolean)
