package com.critetiontech.ctvitalio.digidoctor

import com.critetiontech.ctvitalio.utils.Patient

/**
 * Features merged in from the Digi Doctor app. They talk to Digi Doctor's own HIS server, not to
 * Vitalio's, and are switched on for one client only.
 */
object DigiDoctorConfig {

    /** The only client that sees the Digi Doctor features. */
    const val CLIENT_ID = 1285

    /** Digi Doctor's HIS server (same URL as the Flutter app's `eraBaseUrl`). No valid HTTPS yet. */
    const val HIS_BASE_URL = "http://hisapi.digidoctor.in/api/"

    /** Basic-auth pair the Digi Doctor app sends to the HIS server (`HttpApp` in app_util.dart). */
    internal const val HIS_USERNAME = "H!\$\$erV!Ce"
    internal const val HIS_PASSWORD = "0785C700-B96C-44DA-A3A7-AD76C58A9FBC"

    /**
     * TEMPORARY: the HIS patient id is fixed until Vitalio's login gives us the patient's HIS PID.
     * Replace [hisPid] with the real mapping then.
     */
    private const val FIXED_HIS_PID = "2534595"

    fun isEnabledFor(patient: Patient?): Boolean = patient?.clientId == CLIENT_ID

    @Suppress("UNUSED_PARAMETER")
    fun hisPid(patient: Patient?): String = FIXED_HIS_PID
}
