package com.critetiontech.ctvitalio.domain.model

import com.critetiontech.ctvitalio.utils.Patient

/**
 * A registered patient that SendLoginOtp returned for the entered mobile/UHID.
 * One mobile number can belong to several patients (family members), so login
 * asks which one to sign in as and verifies the OTP against that patient's UHID.
 */
data class LoginPatient(
    val uhid: String,
    val name: String,
    val email: String = "",
    val clientId: Int? = null,
    /** Full photo URL, or "" when the patient has none. */
    val imageUrl: String = "",
    /** As the server formats it, e.g. "27Y 1M 9D"; "" when unknown. */
    val age: String = "",
    val genderId: Int? = null,
    /** The full profile saved when signing in as, or switching to, this patient; null if the server sent none. */
    val profile: Patient? = null,
)

fun Patient.toLoginPatient() = LoginPatient(
    uhid = uhId,
    name = listOfNotNull(firstName, lastName).joinToString(" ") { it.trim() }.trim(),
    email = emailAddress,
    clientId = clientId,
    imageUrl = imageUrl,
    age = age.trim(),
    genderId = genderId,
    profile = this,
)
