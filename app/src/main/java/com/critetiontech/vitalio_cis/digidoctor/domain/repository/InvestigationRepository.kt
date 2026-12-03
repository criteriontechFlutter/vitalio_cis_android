package com.critetiontech.ctvitalio.digidoctor.domain.repository

import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTrendPoint
import com.critetiontech.ctvitalio.digidoctor.domain.model.MicrobiologyTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.ReportResult
import com.critetiontech.ctvitalio.domain.model.DomainResult

/** Investigation history from Digi Doctor's HIS server. [pid] is the patient's HIS id. */
interface InvestigationRepository {
    /** [months] = -1 for all, else -3 / -6 / -12 (the server's own values). */
    suspend fun labBills(pid: String, months: Int): DomainResult<List<InvestigationBill>>

    suspend fun labTests(pid: String, bill: InvestigationBill): DomainResult<List<LabTest>>

    suspend fun parameterTrend(pid: String, parameterId: Int): DomainResult<List<LabTrendPoint>>

    suspend fun radiologyBills(pid: String): DomainResult<List<InvestigationBill>>

    suspend fun radiologyReport(pid: String, bill: InvestigationBill): DomainResult<List<ReportResult>>

    /** Links to the patient's radiology images in PACS. */
    suspend fun pacsLinks(pid: String): DomainResult<List<String>>

    suspend fun microbiologyBills(pid: String): DomainResult<List<InvestigationBill>>

    suspend fun microbiologyReport(billNo: String): DomainResult<List<MicrobiologyTest>>
}
