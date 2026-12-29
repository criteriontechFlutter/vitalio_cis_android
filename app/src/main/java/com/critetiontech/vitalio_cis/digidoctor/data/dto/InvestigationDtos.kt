package com.critetiontech.ctvitalio.digidoctor.data.dto

/*
 * The HIS server's JSON, field for field. Every field is nullable: the server leaves many out.
 * `subTest` fields arrive as a JSON string holding an array, and are decoded in the mapper.
 */

/** Investigation/GetInvestigationBillForDigiDoctor */
data class LabBillsResponse(val investigationList: List<BillDto>? = null)

/** InvestigationSubCategoryWise/GetRadioDateWiseInvestigationDetailsDigiDoctor */
data class RadiologyBillsResponse(val radioDateWiseInvestigationDetails: List<BillDto>? = null)

/** InvestigationSubCategoryWise/GetMicrobiologyInvestigationsDigiDoctor */
data class MicrobiologyBillsResponse(val microbiologyDateWiseInvestigationDetails: List<BillDto>? = null)

/** One list row; lab rows name the bill `billNo`, radiology and microbiology rows `labReportNo`. */
data class BillDto(
    val collectionDateFormatted: String? = null,
    val createdDate: String? = null,
    val subCategoryID: Int? = null,
    val subCategoryName: String? = null,
    val categoryID: Int? = null,
    val categoryName: String? = null,
    val itemNames: String? = null,
    val itemName: String? = null,
    val type: Int? = null,
    val testCount: Int? = null,
    val billNo: String? = null,
    val labReportNo: String? = null,
)

/** InvestigationSubCategoryWise/GetInvestigationDetailsDigiDoctor */
data class LabTestsResponse(val subTestListDetails: List<LabTestDto>? = null)

data class LabTestDto(
    val itemID: Int? = null,
    val itemName: String? = null,
    val testTime: String? = null,
    val collectionDate: String? = null,
    val displayOrder: Int? = null,
    val billNo: String? = null,
    /** JSON string: [LabParameterDto] array. */
    val subTest: String? = null,
)

data class LabParameterDto(
    val id: Int? = null,
    val subTestName: String? = null,
    val finalResultStatus: String? = null,
    val result: String? = null,
    val resultRemark: String? = null,
    val unitname: String? = null,
    val isNormalResult: Boolean? = null,
    val normalRange: String? = null,
)

/** InvestigationSubCategoryWise/GetGraphByTestIdSubCategoryWise */
data class TrendResponse(val graphResult: List<TrendDto>? = null)

data class TrendDto(
    val subTestID: Int? = null,
    val subTestName: String? = null,
    val subTestValue: String? = null,
    val min: Double? = null,
    val max: Double? = null,
    val billDate: String? = null,
    val createdDate: String? = null,
)

/** InvestigationSubCategoryWise/GetRadioSubcategoryWiseInvestigationDetailsDigiDoctor */
data class RadiologyReportResponse(val radioSubcategoryWiseInvestigationDetails: List<RadiologyResultDto>? = null)

data class RadiologyResultDto(
    val id: Int? = null,
    val result: String? = null,
    val resultRemark: String? = null,
    val billNo: String? = null,
    val itemID: Int? = null,
    val itemName: String? = null,
    val testTime: String? = null,
    val collectionDate: String? = null,
)

/** ICUDailyChart/GetPACSURL */
data class PacsResponse(val pacsData: List<PacsDto>? = null)

data class PacsDto(val pacsURL: String? = null)

/** InvestigationSubCategoryWise/GetMicrobiologySubCategoryWiseInvestigationsDigiDoctor */
data class MicrobiologyReportResponse(val microbiologySubCategoryWiseInvestigationDetails: List<MicrobiologyTestDto>? = null)

data class MicrobiologyTestDto(
    val itemID: Int? = null,
    val itemName: String? = null,
    val categoryID: Int? = null,
    val isCultureSterile: Int? = null,
    val collectionDate: String? = null,
    /** JSON string: [MicrobiologyResultDto] array. */
    val subTest: String? = null,
)

data class MicrobiologyResultDto(
    val id: Int? = null,
    val subTestName: String? = null,
    val result: String? = null,
    val resultRemark: String? = null,
)
