package com.critetiontech.ctvitalio.domain.usecase.report

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.MedicalHistoryRepository
import com.critetiontech.ctvitalio.model.MedicalDetailsValue
import com.critetiontech.ctvitalio.model.MedicalSummaryItem

/** Past prescriptions, newest visit first. */
class FetchMedicalSummariesUseCase(private val repository: MedicalHistoryRepository) {
    suspend operator fun invoke(uhid: String, clientId: String, userId: String): DomainResult<List<MedicalSummaryItem>> =
        when (val r = repository.fetchSummaries(uhid, clientId, userId)) {
            is DomainResult.Success -> DomainResult.Success(r.data.sortedByDescending { it.visitDate.orEmpty() })
            is DomainResult.Error -> r
        }
}

class FetchMedicalDetailsUseCase(private val repository: MedicalHistoryRepository) {
    suspend operator fun invoke(pmId: Int, clientId: String, userId: String): DomainResult<MedicalDetailsValue> =
        repository.fetchDetails(pmId, clientId, userId)
}
