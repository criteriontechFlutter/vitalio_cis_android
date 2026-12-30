package com.critetiontech.ctvitalio.domain.repository

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.MedicalDetailsValue
import com.critetiontech.ctvitalio.model.MedicalSummaryItem

/** Past prescriptions. Both calls fall back to the saved copy, so they can be read offline. */
interface MedicalHistoryRepository {
    suspend fun fetchSummaries(uhid: String, clientId: String, userId: String): DomainResult<List<MedicalSummaryItem>>
    suspend fun fetchDetails(pmId: Int, clientId: String, userId: String): DomainResult<MedicalDetailsValue>
}
