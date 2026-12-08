package com.critetiontech.ctvitalio.digidoctor

import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.utils.Patient

/**
 * Features merged in from the Digi Doctor app. They talk to Digi Doctor's own HIS server, not to
 * Vitalio's, and are switched on for one client only.
 */
object DigiDoctorConfig {

    /** The only client that sees the Digi Doctor features. */
    const val CLIENT_ID = 2344

    /** Digi Doctor's HIS server (same URL as the Flutter app's `eraBaseUrl`). No valid HTTPS yet. */
    const val HIS_BASE_URL = "http://hisapi.digidoctor.in/api/"

    /** Basic-auth pair the Digi Doctor app sends to the HIS server (`HttpApp` in app_util.dart). */
    internal const val HIS_USERNAME = "H!\$\$erV!Ce"
    internal const val HIS_PASSWORD = "0785C700-B96C-44DA-A3A7-AD76C58A9FBC"

    fun isEnabledFor(patient: Patient?): Boolean = patient?.clientId == CLIENT_ID

    /**
     * Vitalio modules this client does not get, whatever Remote Config says: the voice assistant,
     * appointments, AI lab report upload ("Reports") and Vitalio's own prescriptions (Digi Doctor's
     * HIS prescriptions replace them). Applied by `rememberFeatureFlags`, so home, drawer and routes all follow.
     */
    fun hiddenFeatures(patient: Patient?): Set<AppFeature> =
        if (isEnabledFor(patient)) {
            setOf(AppFeature.VOICE_ASSISTANT, AppFeature.APPOINTMENTS, AppFeature.LAB_REPORTS, AppFeature.PRESCRIPTIONS)
        } else {
            emptySet()
        }

    /**
     * The id the HIS server knows the patient by: the logged-in patient's UHID. Gson can leave
     * [Patient.uhId] null despite its type, hence the null-safe read.
     */
    fun hisPid(patient: Patient?): String = patient?.uhId?.trim().orEmpty()
}
