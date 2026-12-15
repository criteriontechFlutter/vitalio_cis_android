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

/** Whether a reading is within its normal range; the UI shows green, red, or no colour. */
enum class HealthStatus {
    NORMAL, ABNORMAL, UNKNOWN;

    companion object {
        fun of(normal: Boolean) = if (normal) NORMAL else ABNORMAL
    }
}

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

    /** The server's flag; without one, a numeric result is checked against [normalRange]. */
    val status: HealthStatus
        get() = isNormal?.let(HealthStatus::of) ?: rangeStatus(result, normalRange)
}

// No leading minus: in "13-17" the dash separates the bounds
private val number = Regex("""\d+(?:\.\d+)?""")
private val between = Regex("""^[\d.]+\s*(-|–|to)\s*[\d.]+$""")

/**
 * A numeric [result] against a range such as "13 - 17", "4.0 to 11.0", "< 200", "<=5" or "> 60".
 * Anything else (text results, "Negative", ranges by age or sex) is [HealthStatus.UNKNOWN].
 */
fun rangeStatus(result: String, range: String): HealthStatus {
    val value = result.trim().toDoubleOrNull() ?: return HealthStatus.UNKNOWN
    val r = range.trim().lowercase()
    val bounds = number.findAll(r).map { it.value.toDouble() }.toList()
    return when {
        bounds.size == 2 && between.matches(r) ->
            HealthStatus.of(value in bounds[0]..bounds[1])
        bounds.size == 1 && (r.startsWith("<") || r.startsWith("upto") || r.startsWith("up to")) ->
            HealthStatus.of(if (r.startsWith("<=") || !r.startsWith("<")) value <= bounds[0] else value < bounds[0])
        bounds.size == 1 && r.startsWith(">") ->
            HealthStatus.of(if (r.startsWith(">=")) value >= bounds[0] else value > bounds[0])
        else -> HealthStatus.UNKNOWN
    }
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
