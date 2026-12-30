package com.critetiontech.ctvitalio.model

import com.google.gson.annotations.SerializedName

// PatientMedicalSummary (prescription list)

data class MedicalSummaryItem(
    @SerializedName("pmID") val pmId: Int = 0,
    val visitDate: String? = null,
    val crNo: String? = null,
    val doctorId: Int = 0,
    val departmentId: Int = 0,
    val diagnosis: String? = null,
    val ipdPatient: String? = null,
    val doctorName: String? = null,
    val departmentName: String? = null,
)

data class MedicalSummaryResponse(
    val status: Int = 0,
    val message: String? = null,
    val responseValue: List<MedicalSummaryItem>? = null,
)

// PatientMedicalDetails (one prescription)

data class MedicalDetailVital(
    val vmId: Int = 0,
    val vitalName: String? = null,
    val vmValue: Double? = null,
    val unit: String? = null,
    val vitalDateTime: String? = null,
)

data class MedicalDetailSymptom(
    val pmID: Int = 0,
    val pdmId: Int = 0,
    val detailsName: String? = null,
    val symptoms: String? = null,
)

data class MedicalDetailMedicine(
    val pmId: Int = 0,
    val drugId: Int = 0,
    val drugName: String? = null,
    val dosageForm: String? = null,
    val dosageStrength: String? = null,
    val doseUnit: String? = null,
    val doseFrequency: String? = null,
    val duration: String? = null,
    val remark: String? = null,
    val medicineStatus: String? = null,
    val isAntibiotic: Boolean = false,
)

data class MedicalDetailInvestigation(
    val id: Int = 0,
    val itemId: Int = 0,
    val isDone: Boolean = false,
    val investigationName: String? = null,
)

data class MedicalDetailAdvice(val otherAdvice: String? = null)
data class MedicalDetailAllergy(val allergies: String? = null)

data class MedicalDetailsValue(
    val vital: List<MedicalDetailVital>? = null,
    val signAndSymptoms: List<MedicalDetailSymptom>? = null,
    val prescription: List<MedicalDetailMedicine>? = null,
    val allergies: List<MedicalDetailAllergy>? = null,
    val otherAdvice: List<MedicalDetailAdvice>? = null,
    val investigation: List<MedicalDetailInvestigation>? = null,
) {
    /** pdmId 4 = "Patient Diagnosis" */
    val diagnosis: String?
        get() = signAndSymptoms?.firstOrNull { it.pdmId == 4 }?.symptoms?.takeIf { it.isNotBlank() }

    val notes: String?
        get() = otherAdvice?.mapNotNull { it.otherAdvice?.trim()?.takeIf { s -> s.isNotEmpty() } }
            ?.joinToString("\n")?.takeIf { it.isNotEmpty() }
}

data class MedicalDetailsResponse(
    val status: Int = 0,
    val message: String? = null,
    val responseValue: MedicalDetailsValue? = null,
)
