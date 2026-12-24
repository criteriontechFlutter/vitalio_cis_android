package com.critetiontech.ctvitalio.digidoctor

import com.critetiontech.ctvitalio.config.ApiConfig
import com.critetiontech.ctvitalio.config.ApiEnvironment
import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.domain.model.LoginPatient
import com.critetiontech.ctvitalio.utils.Patient

/**
 * Features merged in from the Digi Doctor app. They talk to Digi Doctor's own HIS server, not to
 * Vitalio's, and are switched on for one client only.
 */
object DigiDoctorConfig {

    /**
     * The only client that sees the Digi Doctor features: ELMCH, whose id differs per server.
     * Staging has no ELMCH client, so no one there gets them (its 2344 is another clinic).
     */
    val CLIENT_ID: Int = when (ApiConfig.environment) {
        ApiEnvironment.PRODUCTION -> 1346
        ApiEnvironment.LOCAL -> 2344
        ApiEnvironment.STAGING -> 0
    }

    /** Digi Doctor's HIS server (same URL as the Flutter app's `eraBaseUrl`). No valid HTTPS yet. */
    const val HIS_BASE_URL = "http://hisapi.digidoctor.in/api/"

    /** Basic-auth pair the Digi Doctor app sends to the HIS server (`HttpApp` in app_util.dart). */
    internal const val HIS_USERNAME = "H!\$\$erV!Ce"
    internal const val HIS_PASSWORD = "0785C700-B96C-44DA-A3A7-AD76C58A9FBC"

    fun isEnabledFor(patient: Patient?): Boolean = CLIENT_ID > 0 && patient?.clientId == CLIENT_ID

    /**
     * This client signs in with the mobile number only, never the UHID. True when [enteredKey] is
     * one of [patients]' UHIDs (not a mobile number) and that patient belongs to this client.
     */
    fun blocksUhidLogin(enteredKey: String, patients: List<LoginPatient>): Boolean {
        val key = enteredKey.trim()
        if (MOBILE_NUMBER.matches(key)) return false
        return CLIENT_ID > 0 && patients.any { it.clientId == CLIENT_ID && it.uhid.trim().equals(key, ignoreCase = true) }
    }

    /** A 10-digit Indian mobile number, optionally prefixed by +91, 91 or 0. */
    private val MOBILE_NUMBER = Regex("""^(?:\+?91|0)?[6-9]\d{9}$""")

    /**
     * Vitalio modules this client does not get, whatever Remote Config says: the voice assistant,
     * appointments, AI lab report upload ("Reports"), Vitalio's own prescriptions (Digi Doctor's
     * HIS prescriptions replace them), care-team chat, the smart ring, sharing health records,
     * subscriptions and diet. Applied by `rememberFeatureFlags`, so home, drawer, tabs and routes all follow.
     */
    fun hiddenFeatures(patient: Patient?): Set<AppFeature> =
        if (isEnabledFor(patient)) {
            setOf(
                AppFeature.VOICE_ASSISTANT,
                AppFeature.APPOINTMENTS,
                AppFeature.LAB_REPORTS,
                AppFeature.PRESCRIPTIONS,
                AppFeature.CHAT,
                AppFeature.SMART_RING,
                AppFeature.SHARE_HEALTH_RECORDS,
                AppFeature.SUBSCRIPTION,
                AppFeature.DIET,
            )
        } else {
            emptySet()
        }

    /**
     * The id the HIS server knows the patient by: the logged-in patient's UHID. Gson can leave
     * [Patient.uhId] null despite its type, hence the null-safe read.
     */
    fun hisPid(patient: Patient?): String = patient?.uhId?.trim().orEmpty()
}
