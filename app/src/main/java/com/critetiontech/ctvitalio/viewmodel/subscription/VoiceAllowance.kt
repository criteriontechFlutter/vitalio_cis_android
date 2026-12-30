package com.critetiontech.ctvitalio.viewmodel.subscription

import android.util.Log
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.config.FeatureFlags
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.FeatureUsage
import com.critetiontech.ctvitalio.model.SubscriptionDetails
import com.critetiontech.ctvitalio.utils.MyApplication

/**
 * The plan's allowance for voice entries. Tier 1 has "Limited Voice Input" (feature 146), capped
 * by the plan's usage limit; Tier 2 and up have "Voice-Based Patient Engagement" (163), unlimited
 * unless the plan sets a limit. Each voice session that saves data is logged to the backend
 * (ActivityLogs/PatientSubscriptionLogs), which counts the uses (ActivityLogs/GetFeatureUsage).
 *
 * Fails open: no plan loaded, a server error or no network never blocks the mic.
 */
object VoiceAllowance {

    private const val TAG = "VoiceAllowance"
    const val LIMITED_VOICE_FEATURE = 146
    const val VOICE_ENGAGEMENT_FEATURE = 163
    private const val ACTIVITY_TYPE = "VOICE_INPUT"

    /** The plan and the voice feature it bills voice entries to, or null when not subscribed. */
    private suspend fun voicePlan(): Pair<SubscriptionDetails, Int>? {
        if (!FeatureFlags.isEnabled(AppFeature.SUBSCRIPTION)) return null
        val plan = SubscriptionGate.currentPlan
            ?: runCatching { loadSubscription() }.getOrNull().let { SubscriptionGate.currentPlan }
            ?: return null
        if (plan.planId <= 0) return null
        val ids = plan.parsedFeatures.map { it.id }.toSet()
        val featureId = when {
            VOICE_ENGAGEMENT_FEATURE in ids -> VOICE_ENGAGEMENT_FEATURE
            LIMITED_VOICE_FEATURE in ids -> LIMITED_VOICE_FEATURE
            else -> 0
        }
        return plan to featureId
    }

    private suspend fun usage(pid: Int, planId: Int, featureId: Int): FeatureUsage? =
        when (val r = AppDependencies.fetchFeatureUsage()(pid, planId, featureId)) {
            is DomainResult.Success -> r.data
            is DomainResult.Error -> null.also { Log.w(TAG, "usage check failed: ${r.exception.message}") }
        }

    /** Null when the mic may open; otherwise the message to show instead. */
    suspend fun blockedReason(): String? {
        val pid = AppDependencies.prefs.getPatient()?.pid ?: return null
        val (plan, featureId) = voicePlan() ?: return null
        val context = MyApplication.appContext
        if (featureId == 0) return context.getString(R.string.voice_not_in_plan)
        // The plan's own limit for the feature, when the usage API has none yet.
        val planLimit = plan.parsedFeatures.firstOrNull { it.id == featureId }?.usageLimit ?: 0
        val usage = usage(pid, plan.planId, featureId) ?: return null
        val limit = if (usage.limit > 0) usage.limit else planLimit
        val usedUp = usage.exceeded || (limit > 0 && usage.used >= limit)
        return if (usedUp) context.getString(R.string.voice_limit_reached, limit) else null
    }

    /** Logs one voice entry against the plan. */
    suspend fun recordUse() {
        val pid = AppDependencies.prefs.getPatient()?.pid ?: return
        val (plan, featureId) = voicePlan() ?: return
        if (featureId == 0) return
        val usage = usage(pid, plan.planId, featureId)
        val limit = usage?.limit?.takeIf { it > 0 }
            ?: plan.parsedFeatures.firstOrNull { it.id == featureId }?.usageLimit ?: 0
        val exhausted = limit > 0 && (usage?.used ?: 0) + 1 >= limit
        when (val r = AppDependencies.logFeatureUse()(pid, plan.planId, featureId, ACTIVITY_TYPE, exhausted)) {
            is DomainResult.Success -> Log.d(TAG, "voice use logged: feature=$featureId plan=${plan.planId}")
            is DomainResult.Error -> Log.w(TAG, "voice use log failed: ${r.exception.message}")
        }
    }
}
