package com.critetiontech.ctvitalio.model

data class ApiResponse(
    val response: List<ResponseData> = emptyList()
)

data class ResponseData(
    val patient_details: PatientDetails = PatientDetails(),
    val report: List<ReportItem> = emptyList(),
    val summary: String = "",
    val status: String = "",
    val recommended_specialty: String = ""
)

data class PatientDetails(
    val patient_name: String = "",
    val sex: String = "",
    val age: String = "",
    val lab_name: String = "",
    val collection_date: String = "",
    val reported_date: String = ""
)

data class ReportItem(
    val test_name: String = "",
    val result: String = "",
    val unit: String? = null,
    val normal_values: String? = null,
    val id: String? = null
)
