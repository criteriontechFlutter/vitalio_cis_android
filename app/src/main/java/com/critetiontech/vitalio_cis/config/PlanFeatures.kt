package com.critetiontech.ctvitalio.config

/**
 * Which subscription features (master `featureId`s, the same on every server) open each app
 * module. A module opens when the patient's plan has ANY of its features; a module listed here
 * whose features are all missing from the plan is hidden and its pages show "not in your plan".
 *
 * Modules not listed (Appointments, Emergency contacts, FAQ, Feedback, Subscription) are never
 * locked by the plan.
 */
object PlanFeatures {

    // Subscription feature master ids (Vitalio Feature List, Regulatory Triage doc)
    private const val HEALTH_RECORDS = 142          // 1.1 Patient Health Record Creation & Storage
    private const val VITALS_LOGGING = 143          // 1.2 Manual Vitals Logging (vitals, symptom notes)
    private const val MEDICATION = 144              // 1.3 Medication Tracking & Reminders
    private const val SELF_TRACKING = 145           // 1.4 Health Self-Tracking Dashboard
    private const val VOICE_LIMITED = 146           // 1.5 Limited Voice Input for Data Entry
    private const val RX_UPLOAD = 150               // 1.9 Prescription Uploader with AI Parsing
    private const val REPORT_UPLOAD = 151           // 1.10 Investigation Report Uploader with AI Parsing
    private const val MEAL_LOGGING = 153            // 1.12 Meal & Food Logging
    private const val NURSE_MONITORING = 156        // 2.1 Nurse-Supervised Remote Patient Monitoring
    private const val VOICE_UNLIMITED = 163         // 2.8 Unlimited Voice Input for Data Entry
    private const val DEVICE_INTEGRATIONS = 165     // 2.10 Optional Device Integrations (Patient Add-On)
    private const val LAB_ORDERING = 166            // 2.11 E-Lab Test Ordering with Home Collection
    private const val NURSE_24X7 = 167              // 3.1 24x7 Continuous Nurse Monitoring
    private const val WEARABLE_TRACKING = 171       // 3.5 Behavioural & Wellness Tracking (via Compatible Wearables)

    val byModule: Map<AppFeature, Set<Int>> = mapOf(
        AppFeature.VITALS to setOf(VITALS_LOGGING),
        AppFeature.FLUID to setOf(VITALS_LOGGING),
        AppFeature.SYMPTOMS to setOf(VITALS_LOGGING),
        AppFeature.DIET to setOf(MEAL_LOGGING),
        AppFeature.ACTIVITY to setOf(SELF_TRACKING, WEARABLE_TRACKING),
        AppFeature.MEDICINE to setOf(MEDICATION),
        AppFeature.INTERACTION_CHECKER to setOf(MEDICATION),
        AppFeature.VOICE_ASSISTANT to setOf(VOICE_LIMITED, VOICE_UNLIMITED),
        AppFeature.CHAT to setOf(NURSE_MONITORING, NURSE_24X7),
        AppFeature.SMART_RING to setOf(DEVICE_INTEGRATIONS, WEARABLE_TRACKING),
        AppFeature.LAB_REPORTS to setOf(HEALTH_RECORDS, REPORT_UPLOAD, LAB_ORDERING),
        AppFeature.PRESCRIPTIONS to setOf(HEALTH_RECORDS, RX_UPLOAD),
        AppFeature.ALLERGIES to setOf(HEALTH_RECORDS),
        AppFeature.FAMILY_HEALTH_HISTORY to setOf(HEALTH_RECORDS),
        AppFeature.SHARE_HEALTH_RECORDS to setOf(HEALTH_RECORDS),
    )

    /**
     * Whether a plan with [planFeatureIds] opens [module]. Null ids (plan not known yet, or no
     * plan at all) lock nothing, like the expiry lock.
     */
    fun allows(module: AppFeature, planFeatureIds: Set<Int>?): Boolean {
        if (planFeatureIds == null) return true
        val needs = byModule[module] ?: return true
        return needs.any { it in planFeatureIds }
    }
}
