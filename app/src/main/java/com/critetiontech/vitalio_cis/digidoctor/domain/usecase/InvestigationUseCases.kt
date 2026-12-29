package com.critetiontech.ctvitalio.digidoctor.domain.usecase

import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.repository.InvestigationRepository

class FetchLabBillsUseCase(private val repo: InvestigationRepository) {
    suspend operator fun invoke(pid: String, months: Int) = repo.labBills(pid, months)
}

class FetchLabTestsUseCase(private val repo: InvestigationRepository) {
    suspend operator fun invoke(pid: String, bill: InvestigationBill) = repo.labTests(pid, bill)
}

class FetchParameterTrendUseCase(private val repo: InvestigationRepository) {
    suspend operator fun invoke(pid: String, parameterId: Int) = repo.parameterTrend(pid, parameterId)
}

class FetchRadiologyBillsUseCase(private val repo: InvestigationRepository) {
    suspend operator fun invoke(pid: String) = repo.radiologyBills(pid)
}

/** Type 3 bills carry a written report; type 4 bills only point to images in PACS. */
class FetchRadiologyReportUseCase(private val repo: InvestigationRepository) {
    suspend fun report(pid: String, bill: InvestigationBill) = repo.radiologyReport(pid, bill)
    suspend fun images(pid: String) = repo.pacsLinks(pid)
}

class FetchMicrobiologyBillsUseCase(private val repo: InvestigationRepository) {
    suspend operator fun invoke(pid: String) = repo.microbiologyBills(pid)
}

class FetchMicrobiologyReportUseCase(private val repo: InvestigationRepository) {
    suspend operator fun invoke(billNo: String) = repo.microbiologyReport(billNo)
}
