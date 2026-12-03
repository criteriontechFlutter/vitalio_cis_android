package com.critetiontech.ctvitalio.digidoctor.data

import com.critetiontech.ctvitalio.digidoctor.data.dto.LabBillsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.LabTestsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.MicrobiologyBillsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.MicrobiologyReportResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.PacsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.RadiologyBillsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.RadiologyReportResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.TrendResponse
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTrendPoint
import com.critetiontech.ctvitalio.digidoctor.domain.model.MicrobiologyTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.ReportResult
import com.critetiontech.ctvitalio.digidoctor.domain.repository.InvestigationRepository
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.networking.ApiService
import com.critetiontech.ctvitalio.utils.AppGson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InvestigationRepositoryImpl internal constructor(
    private val api: ApiService = DigiDoctorHisApi.service,
) : InvestigationRepository {

    override suspend fun labBills(pid: String, months: Int): DomainResult<List<InvestigationBill>> =
        post(LabBillsResponse::class.java, DigiDoctorHisApi.LAB_BILLS, mapOf("month" to months.toString(), "pid" to pid)) {
            it.investigationList.orEmpty().map(InvestigationMapper::bill)
        }

    override suspend fun labTests(pid: String, bill: InvestigationBill): DomainResult<List<LabTest>> =
        post(LabTestsResponse::class.java,
            DigiDoctorHisApi.LAB_TESTS,
            mapOf(
                "PID" to pid,
                "categoryID" to bill.categoryId.toString(),
                "collectionDate" to bill.collectionDate,
                "subCategoryID" to bill.subCategoryId.toString(),
            ),
        ) { res -> res.subTestListDetails.orEmpty().sortedBy { it.displayOrder ?: 0 }.map(InvestigationMapper::labTest) }

    override suspend fun parameterTrend(pid: String, parameterId: Int): DomainResult<List<LabTrendPoint>> =
        post(TrendResponse::class.java,
            DigiDoctorHisApi.PARAMETER_TREND,
            mapOf("PID" to pid, "billNo" to "", "id" to parameterId.toString(), "searchKey" to "Sub"),
        ) { InvestigationMapper.trend(it.graphResult.orEmpty()) }

    override suspend fun radiologyBills(pid: String): DomainResult<List<InvestigationBill>> =
        post(RadiologyBillsResponse::class.java, DigiDoctorHisApi.RADIOLOGY_BILLS, mapOf("PID" to pid)) {
            it.radioDateWiseInvestigationDetails.orEmpty().map(InvestigationMapper::bill)
        }

    override suspend fun radiologyReport(pid: String, bill: InvestigationBill): DomainResult<List<ReportResult>> =
        post(RadiologyReportResponse::class.java,
            DigiDoctorHisApi.RADIOLOGY_REPORT,
            mapOf(
                "collectionDate" to bill.collectionDate,
                "subCategoryID" to bill.subCategoryId.toString(),
                "categoryID" to bill.categoryId.toString(),
                "PID" to pid,
            ),
        ) { it.radioSubcategoryWiseInvestigationDetails.orEmpty().map(InvestigationMapper::radiologyResult) }

    // "userId" is the fixed value the Digi Doctor app sends.
    override suspend fun pacsLinks(pid: String): DomainResult<List<String>> =
        post(PacsResponse::class.java, DigiDoctorHisApi.PACS_URL, mapOf("pid" to pid, "userId" to "1234567")) { res ->
            res.pacsData.orEmpty().mapNotNull { it.pacsURL?.trim()?.takeIf(String::isNotEmpty) }
        }

    override suspend fun microbiologyBills(pid: String): DomainResult<List<InvestigationBill>> =
        post(MicrobiologyBillsResponse::class.java, DigiDoctorHisApi.MICROBIOLOGY_BILLS, mapOf("PID" to pid)) {
            it.microbiologyDateWiseInvestigationDetails.orEmpty().map(InvestigationMapper::bill)
        }

    override suspend fun microbiologyReport(billNo: String): DomainResult<List<MicrobiologyTest>> =
        post(MicrobiologyReportResponse::class.java, DigiDoctorHisApi.MICROBIOLOGY_REPORT, mapOf("billNo" to billNo)) {
            it.microbiologySubCategoryWiseInvestigationDetails.orEmpty().map(InvestigationMapper::microbiologyTest)
        }

    /** POSTs [body] as JSON, parses the reply as [type] and maps it; any failure is an Error. */
    private suspend fun <R : Any, T> post(
        type: Class<R>,
        endpoint: String,
        body: Map<String, Any>,
        map: (R) -> T,
    ): DomainResult<T> = withContext(Dispatchers.IO) {
        try {
            val response = api.dynamicRawPost(url = endpoint, body = body)
            val json = response.body()?.string()
            if (!response.isSuccessful || json.isNullOrBlank()) {
                DomainResult.Error(Exception("HIS ${response.code()} on $endpoint"))
            } else {
                DomainResult.Success(map(AppGson.fromJson(json, type)))
            }
        } catch (e: Exception) {
            DomainResult.Error(e)
        }
    }
}
