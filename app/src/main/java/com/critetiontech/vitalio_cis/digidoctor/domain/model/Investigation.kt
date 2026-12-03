package com.critetiontech.ctvitalio.digidoctor.domain.model

/** One row of a report list: a bill's tests of one sub-category on one collection date. */
data class InvestigationBill(
    val billNo: String,
    /** "dd/MM/yyyy", as the HIS server sends and expects it back. */
    val collectionDate: String,
    val categoryId: Int,
    val categoryName: String,
    val subCategoryId: Int,
    val subCategoryName: String,
    /** Test names, e.g. "KFT profile, LFT"; may be blank. */
    val itemNames: String,
    val testCount: Int,
    /** 1 = pathology, 2 = microbiology, 3 = radiology report, 4 = radiology images (PACS). */
    val type: Int,
)

/** A test (e.g. CBC) with its parameters, inside a lab report. */
data class LabTest(
    val itemId: Int,
    val name: String,
    val billNo: String,
    /** ISO date-time, e.g. "2025-11-10T10:33:00". */
    val collectedAt: String,
    val testTime: String,
    val parameters: List<LabParameter>,
)

data class LabParameter(
    val id: Int,
    val name: String,
    val result: String,
    val unit: String,
    val normalRange: String,
    /** null when the server did not say. */
    val isNormal: Boolean?,
    val remark: String,
) {
    /** The trend graph only makes sense for a number. */
    val hasNumericResult: Boolean get() = result.trim().toDoubleOrNull() != null
}

/** One past reading of a lab parameter, for its trend graph. */
data class LabTrendPoint(
    val value: Double,
    val min: Double?,
    val max: Double?,
    /** ISO date-time. */
    val takenAt: String,
)

/** A radiology or microbiology result; [result] and [remark] may hold HTML. */
data class ReportResult(
    val itemName: String,
    val result: String,
    val remark: String,
    val billNo: String,
    val collectedAt: String,
    val testTime: String,
)

data class MicrobiologyTest(
    val itemName: String,
    val collectedAt: String,
    val isCultureSterile: Boolean,
    val results: List<ReportResult>,
)
