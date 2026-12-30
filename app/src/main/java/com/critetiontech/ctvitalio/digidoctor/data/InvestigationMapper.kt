package com.critetiontech.ctvitalio.digidoctor.data

import com.critetiontech.ctvitalio.digidoctor.data.dto.BillDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.LabParameterDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.LabTestDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.MicrobiologyResultDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.MicrobiologyTestDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.RadiologyResultDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.TrendDto
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabParameter
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTrendPoint
import com.critetiontech.ctvitalio.digidoctor.domain.model.MicrobiologyTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.ReportResult
import com.critetiontech.ctvitalio.utils.AppGson
import com.google.gson.reflect.TypeToken

/** HIS JSON → domain models. Pure Kotlin, so it can be unit tested. */
internal object InvestigationMapper {

    fun bill(dto: BillDto) = InvestigationBill(
        billNo = (dto.billNo ?: dto.labReportNo).orEmpty().trim(),
        collectionDate = dto.collectionDateFormatted.orEmpty(),
        categoryId = dto.categoryID ?: 0,
        categoryName = dto.categoryName.orEmpty(),
        subCategoryId = dto.subCategoryID ?: 0,
        subCategoryName = dto.subCategoryName.orEmpty(),
        itemNames = (dto.itemNames ?: dto.itemName).orEmpty().trim(),
        testCount = dto.testCount ?: 0,
        type = dto.type ?: 1,
    )

    fun labTest(dto: LabTestDto) = LabTest(
        itemId = dto.itemID ?: 0,
        name = dto.itemName.orEmpty(),
        billNo = dto.billNo.orEmpty(),
        collectedAt = dto.collectionDate.orEmpty(),
        testTime = dto.testTime.orEmpty(),
        parameters = decodeArray<LabParameterDto>(dto.subTest).map(::parameter),
    )

    private fun parameter(dto: LabParameterDto) = LabParameter(
        id = dto.id ?: 0,
        name = dto.subTestName.orEmpty(),
        result = dto.result?.trim().orEmpty(),
        unit = dto.unitname.orEmpty(),
        normalRange = dto.normalRange.orEmpty(),
        isNormal = dto.isNormalResult,
        remark = dto.resultRemark.orEmpty(),
    )

    /** Readings whose value isn't a number ("NA", "?", blank) are dropped, oldest first. */
    fun trend(dtos: List<TrendDto>): List<LabTrendPoint> = dtos.mapNotNull { dto ->
        val value = dto.subTestValue?.trim()?.toDoubleOrNull() ?: return@mapNotNull null
        // The server sends 0 / 0 when a test has no normal range.
        val hasRange = (dto.min ?: 0.0) != 0.0 || (dto.max ?: 0.0) != 0.0
        LabTrendPoint(
            value = value,
            min = dto.min.takeIf { hasRange },
            max = dto.max.takeIf { hasRange },
            takenAt = dto.createdDate.orEmpty(),
        )
    }.sortedBy { it.takenAt }

    fun radiologyResult(dto: RadiologyResultDto) = ReportResult(
        itemName = dto.itemName.orEmpty(),
        result = dto.result.orEmpty(),
        remark = dto.resultRemark.orEmpty(),
        billNo = dto.billNo.orEmpty(),
        collectedAt = dto.collectionDate.orEmpty(),
        testTime = dto.testTime.orEmpty(),
    )

    fun microbiologyTest(dto: MicrobiologyTestDto) = MicrobiologyTest(
        itemName = dto.itemName.orEmpty(),
        collectedAt = dto.collectionDate.orEmpty(),
        isCultureSterile = dto.isCultureSterile == 1,
        results = decodeArray<MicrobiologyResultDto>(dto.subTest).map {
            ReportResult(
                itemName = it.subTestName.orEmpty(),
                result = it.result.orEmpty(),
                remark = it.resultRemark.orEmpty(),
                billNo = "",
                collectedAt = dto.collectionDate.orEmpty(),
                testTime = "",
            )
        },
    )

    /** A `subTest` field: a JSON array sent as a string. Anything unreadable is an empty list. */
    private inline fun <reified T> decodeArray(json: String?): List<T> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            AppGson.fromJson<List<T>>(json, object : TypeToken<List<T>>() {}.type)
        }.getOrNull().orEmpty()
    }
}
