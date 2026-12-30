package com.critetiontech.ctvitalio.domain.repository

import com.critetiontech.ctvitalio.data.remote.auth.Tokens
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.model.LoginPatient
import com.critetiontech.ctvitalio.model.Patient

interface AuthRepository {
    /** Sends the OTP and returns the registered patients for [mobile]; an empty list means not registered. */
    suspend fun sendOtp(mobile: String): DomainResult<List<LoginPatient>>
    suspend fun verifyOtp(uhid: String, otp: String, deviceToken: String): DomainResult<Patient>
    /** Tells the server that [uhid] signed out on the phone with [deviceToken], and ends the login of [tokens]. */
    suspend fun logout(uhid: String, deviceToken: String, tokens: Tokens?): DomainResult<Unit>
}
