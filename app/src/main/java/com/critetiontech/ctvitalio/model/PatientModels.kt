package com.critetiontech.ctvitalio.model

data class PatientResponse(
    val status: Int,
    val message: String,
    val responseValue: List<Patient>
)

/**
 * VerifyOTP's patient. Text fields are nullable on purpose: Gson writes a JSON null straight into the
 * field (ignoring Kotlin's non-null type and the default), so a non-null String here would crash login
 * for any patient with, say, no height or email on file.
 */
data class VerifyOtpPatient(
    val pid: Int = 0,
    val pmId: Int = 0,
    val uhId: String? = "",
    val firstName: String? = "",
    val lastName: String? = null,
    val profileURL: String? = null,
    val mobileNo: String? = "",
    val emailId: String? = "",
    val address: String? = "",
    val loginDateTime: String? = "",
    val age: String? = "",
    val ageType: String? = "",
    val dob: String? = "",
    val genderId: Int = 0,
    val cityId: Int = 0,
    val stateId: Int = 0,
    val clientId: Int = 0,
    val height: String? = "",
    val weight: String? = "",
    val bloodGroupId: Int = 0,
    val joinedOn: String? = "",
    val lastVisitDate: String? = null,
    val patientStatus: String? = null,
    val crNo: String? = null      // CR Number — used by PatientOPDAllHistory API
)

data class VerifyOtpResponse(
    val status: Int = 0,
    val message: String = "",
    val responseValue: VerifyOtpPatient? = null
)

data class Patient(
    val pid: Int,
    val uhId: String,
    val firstName: String,
    val lastName: String?,
    val dob: String,
    val genderId: Int,
    val countryCallingCode: String,
    val mobileNo: String,
    val emailAddress: String,
    val age: String,
    val guardianRelationId: Int,
    val guardianName: String,
    val countryId: Int,
    val stateId: Int,
    val cityId: Int,
    val address: String,
    val imageUrl: String,
    val bloodGroupId: Int,
    val zip: String,
    val isActive: Boolean,
    val clientId: Int,
    val departmentName: String?,
    val cityName: String,
    val stateName: String,
    val countryName: String,
    val genderName: String,
    val guardianRelationName: String?,
    val bloodGroupName: String?,
    val crNo: String? = null,  // CR Number — required by PatientOPDAllHistory API
    // Nullable: patients saved before these existed come back from Gson with null
    val height: String? = null, // as the login API sends it, e.g. "176.00/cm"
    val weight: String? = null  // e.g. "76.00/kg"
)

data class EmployeeGoal(
    val pid: Int,
    val vmId: Int,
    val vitalName: String,
    val targetValue: Int,
    val unit: String
)
