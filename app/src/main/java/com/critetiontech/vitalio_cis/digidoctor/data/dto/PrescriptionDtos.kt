package com.critetiontech.ctvitalio.digidoctor.data.dto

/* The HIS Prescription JSON, field for field. Every field is nullable: the server sends many nulls. */

/** Prescription/GetPatientHistory */
data class PrescriptionVisitsResponse(val patientHistory: List<PrescriptionVisitDto>? = null)

data class PrescriptionVisitDto(
    val id: Long? = null,
    /** "dd/MM/yyyy" */
    val createdDate: String? = null,
    val subDepartmentName: String? = null,
    val specialityName: String? = null,
    /** Comma-joined history, symptoms and diagnoses; parts may be HTML. */
    val details: String? = null,
    val consultantName: String? = null,
)

/** Prescription/GetHistoryDetails */
data class PrescriptionDetailsResponse(
    val vitals: List<PrescriptionVitalsDto>? = null,
    val dietary: List<PrescriptionDietDto>? = null,
    val patientHistory: List<PrescriptionHistoryDto>? = null,
    val prescription: List<PrescriptionDrugDto>? = null,
)

data class PrescriptionVitalsDto(
    val height: String? = null,
    val weight: String? = null,
    val pulse: String? = null,
    val bP_Sys: String? = null,
    val bP_Dias: String? = null,
    val temperature: String? = null,
    val rbs: String? = null,
    val opthalTensionLE: String? = null,
    val opthalTensionRE: String? = null,
)

data class PrescriptionDietDto(
    val recommendedDiet: String? = null,
    val avoidedDiet: String? = null,
    val otherDiet: String? = null,
)

data class PrescriptionHistoryDto(
    val pdmId: Int? = null,
    val details: String? = null,
    /** symptomsDetails, patientHistory, physicalExamination, diagnosisDetails, … */
    val nameMaster: String? = null,
)

data class PrescriptionDrugDto(
    val id: Long? = null,
    val drugName: String? = null,
    val dosageForm: String? = null,
    val doseStrength: String? = null,
    val doseUnit: String? = null,
    val doseFrequency: String? = null,
    val duration: String? = null,
    val remark: String? = null,
)
