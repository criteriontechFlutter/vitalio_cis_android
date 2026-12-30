package com.critetiontech.ctvitalio.viewmodel.auth

import com.critetiontech.ctvitalio.domain.model.LoginPatient

/**
 * Hands the patients SendLoginOtp returned from the Login screen to the OTP screen.
 * In memory only: if the process dies in between, the OTP screen falls back to
 * verifying with the entered mobile/UHID, which is what the app did before.
 */
object LoginSession {
    @Volatile
    var patients: List<LoginPatient> = emptyList()
}
